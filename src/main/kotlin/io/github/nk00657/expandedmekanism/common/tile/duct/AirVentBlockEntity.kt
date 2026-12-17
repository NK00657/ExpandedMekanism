package io.github.nk00657.expandedmekanism.common.tile.duct

import io.github.nk00657.expandedmekanism.common.capabilities.IAirDuctHandler
import io.github.nk00657.expandedmekanism.common.capabilities.ModCapabilities
import io.github.nk00657.expandedmekanism.registry.ModBlocks
import mekanism.api.Action
import mekanism.api.AutomationType
import mekanism.api.IContentsListener
import mekanism.api.Upgrade
import mekanism.api.math.FloatingLong
import mekanism.api.math.MathUtils
import mekanism.common.capabilities.Capabilities
import mekanism.common.capabilities.energy.MachineEnergyContainer
import mekanism.common.capabilities.holder.energy.EnergyContainerHelper
import mekanism.common.capabilities.holder.energy.IEnergyContainerHolder
import mekanism.common.capabilities.holder.slot.IInventorySlotHolder
import mekanism.common.capabilities.holder.slot.InventorySlotHelper
import mekanism.common.capabilities.resolver.BasicCapabilityResolver
import mekanism.common.config.MekanismConfig
import mekanism.common.inventory.container.MekanismContainer
import mekanism.common.inventory.container.sync.SyncableEnum
import mekanism.common.inventory.container.sync.SyncableFloatingLong
import mekanism.common.inventory.container.sync.SyncableLong
import mekanism.common.inventory.slot.EnergyInventorySlot
import mekanism.common.tile.base.TileEntityMekanism
import mekanism.common.util.MekanismUtils
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.nbt.CompoundTag
import net.minecraft.world.level.block.state.BlockState
import kotlin.math.pow
import kotlin.math.roundToLong

/**
 * 排気ベント（Air Vent）のBlockEntity。
 * TileEntityMekanismを継承し、内部空気バッファ（10,000 mB）・電力消費（基本 200 FE/t）・
 * 1tickあたりの排気レート上限（基本 100 mB/t）およびSPEED/ENERGYアップグレードに対応する。
 * Mekanism標準のGAS_HANDLERは一切公開せず、IAirDuctHandler経由でのみ空気を受け入れる。
 */
class AirVentBlockEntity(
    pos: BlockPos,
    state: BlockState
) : TileEntityMekanism(ModBlocks.AIR_VENT, pos, state) {

    /** 稼働状態（GUI表示用） */
    enum class VentStatus {
        ACTIVE,
        NO_POWER,
        IDLE;

        companion object {
            fun byIndexStatic(index: Int): VentStatus = entries.getOrElse(index) { IDLE }
        }
    }

    /** 内部空気バッファの現在貯蔵量（mB） */
    var airStored: Long = 0L
        private set

    /** これまで排気・破棄した空気の累計量（mB） */
    var totalVentedAir: Long = 0L
        private set

    /** SPEEDアップグレード反映後の1tickあたり最大排気レート（mB/t） */
    var maxExhaustRate: Long = BASE_EXHAUST_RATE
        private set

    /** 直近tickの実際の排気レート（mB/t） */
    var lastExhaustRate: Long = 0L
        private set

    /** 直近tickの実際の消費電力（Mekanism内部単位 J/t） */
    var lastEnergyUsed: FloatingLong = FloatingLong.ZERO
        private set

    /** 現在の稼働状態 */
    var ventStatus: VentStatus = VentStatus.IDLE
        private set

    lateinit var energyContainer: MachineEnergyContainer<AirVentBlockEntity>
        private set

    lateinit var energySlot: EnergyInventorySlot
        private set

    // AirDuct専用Capabilityハンドラ（標準GAS_HANDLERは登録せず汎用パイプを遮断する）
    private val airDuctHandler = object : IAirDuctHandler {
        override fun getAirStored(): Long = airStored

        override fun getAirCapacity(): Long = CAPACITY

        override fun insertAir(amount: Long, action: Action): Long {
            if (amount <= 0L) return 0L
            val freeSpace = CAPACITY - airStored
            val accepted = minOf(amount, freeSpace)
            if (accepted > 0L && action.execute()) {
                airStored += accepted
                markForSave()
                markDirtyComparator()
            }
            return accepted
        }

        override fun extractAir(amount: Long, action: Action): Long = 0L

        override fun canConnectAirDuct(side: Direction): Boolean = true
    }

    init {
        addCapabilityResolver(BasicCapabilityResolver.constant(ModCapabilities.AIR_DUCT_HANDLER, airDuctHandler))
        addCapabilityResolver(BasicCapabilityResolver.constant(Capabilities.CONFIG_CARD, this))
    }

    override fun getInitialEnergyContainers(listener: IContentsListener): IEnergyContainerHolder {
        val builder = EnergyContainerHelper.forSide(this::getDirection)
        energyContainer = MachineEnergyContainer.input(this, listener)
        builder.addContainer(energyContainer)
        return builder.build()
    }

    override fun getInitialInventory(listener: IContentsListener): IInventorySlotHolder {
        val builder = InventorySlotHelper.forSide(this::getDirection)
        energySlot = EnergyInventorySlot.fillOrConvert(
            energyContainer,
            this::getLevel,
            listener,
            ENERGY_SLOT_X,
            ENERGY_SLOT_Y
        )
        builder.addSlot(energySlot)
        return builder.build()
    }

    override fun recalculateUpgrades(upgrade: Upgrade) {
        super.recalculateUpgrades(upgrade)
        if (upgrade == Upgrade.SPEED) {
            // SPEEDアップグレード0枚で1倍(100 mB/t)、最大8枚でmaxUpgradeMultiplier倍(既定10倍 = 1,000 mB/t)
            val speedUpgrades = upgradeComponent.getUpgrades(Upgrade.SPEED)
            val multiplier = MekanismConfig.general.maxUpgradeMultiplier.get().toDouble().pow(
                speedUpgrades / Upgrade.SPEED.max.toDouble()
            )
            maxExhaustRate = (BASE_EXHAUST_RATE * multiplier).roundToLong().coerceAtLeast(1L)
        }
    }

    override fun onUpdateServer() {
        super.onUpdateServer()
        energySlot.fillContainerOrConvert()

        // レッドストーン制御で無効、または内部空気バッファが空の場合は待機状態（Idle）
        if (!MekanismUtils.canFunction(this) || airStored <= 0L) {
            lastExhaustRate = 0L
            lastEnergyUsed = FloatingLong.ZERO
            ventStatus = VentStatus.IDLE
            active = false
            return
        }

        val toExhaust = minOf(airStored, maxExhaustRate)
        // 排気量に比例して消費電力を算出（小流量維持時の過剰消費を抑えつつ、最大排気時に規定電力を要求する）
        val ratio = toExhaust.toDouble() / maxExhaustRate.toDouble()
        val energyNeeded = energyContainer.energyPerTick.multiply(ratio)

        if (energyContainer.energy.smallerThan(energyNeeded)) {
            lastExhaustRate = 0L
            lastEnergyUsed = FloatingLong.ZERO
            ventStatus = VentStatus.NO_POWER
            active = false
            return
        }

        energyContainer.extract(energyNeeded, Action.EXECUTE, AutomationType.INTERNAL)
        airStored -= toExhaust
        totalVentedAir += toExhaust
        lastExhaustRate = toExhaust
        lastEnergyUsed = energyNeeded
        ventStatus = VentStatus.ACTIVE
        active = true
        markForSave()
        markDirtyComparator()
    }

    override fun getRedstoneLevel(): Int {
        if (!supportsComparator() || airStored <= 0L) return 0
        // 15: レッドストーンコンパレータ最大信号レベル
        return MathUtils.clampToInt(Math.round(airStored * 15.0 / CAPACITY)).coerceIn(1, 15)
    }

    override fun saveAdditional(nbtTags: CompoundTag) {
        super.saveAdditional(nbtTags)
        nbtTags.putLong(NBT_AIR_STORED, airStored)
        nbtTags.putLong(NBT_TOTAL_VENTED, totalVentedAir)
    }

    override fun load(nbt: CompoundTag) {
        super.load(nbt)
        airStored = nbt.getLong(NBT_AIR_STORED).coerceIn(0L, CAPACITY)
        totalVentedAir = nbt.getLong(NBT_TOTAL_VENTED).coerceAtLeast(0L)
    }

    override fun addContainerTrackers(container: MekanismContainer) {
        super.addContainerTrackers(container)
        container.track(SyncableLong.create({ airStored }, { airStored = it }))
        container.track(SyncableLong.create({ totalVentedAir }, { totalVentedAir = it }))
        container.track(SyncableLong.create({ maxExhaustRate }, { maxExhaustRate = it }))
        container.track(SyncableLong.create({ lastExhaustRate }, { lastExhaustRate = it }))
        container.track(SyncableFloatingLong.create({ lastEnergyUsed }, { lastEnergyUsed = it }))
        container.track(
            SyncableEnum.create(
                VentStatus::byIndexStatic,
                VentStatus.IDLE,
                { ventStatus },
                { ventStatus = it }
            )
        )
    }

    companion object {
        // 10,000: 内部空気バッファ容量（mB）
        const val CAPACITY: Long = 10_000L

        // 100: 基準最大排気レート（mB/t）
        const val BASE_EXHAUST_RATE: Long = 100L

        // 16, 35: GUI上の充電・エネルギー変換スロット座標（px）
        private const val ENERGY_SLOT_X = 16
        private const val ENERGY_SLOT_Y = 35

        private const val NBT_AIR_STORED = "airStored"
        private const val NBT_TOTAL_VENTED = "totalVentedAir"
    }
}
