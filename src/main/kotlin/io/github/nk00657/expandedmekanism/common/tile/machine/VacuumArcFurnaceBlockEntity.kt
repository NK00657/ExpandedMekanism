package io.github.nk00657.expandedmekanism.common.tile.machine

import io.github.nk00657.expandedmekanism.common.capabilities.IAirDuctHandler
import io.github.nk00657.expandedmekanism.common.capabilities.ModCapabilities
import io.github.nk00657.expandedmekanism.common.recipe.VacuumArcRecipe
import io.github.nk00657.expandedmekanism.common.tile.component.HeatMachineDelegate
import io.github.nk00657.expandedmekanism.common.tile.component.IExpandedHeatMachine
import io.github.nk00657.expandedmekanism.registry.ModBlocks
import io.github.nk00657.expandedmekanism.registry.ModRecipes
import mekanism.api.Action
import mekanism.api.AutomationType
import mekanism.api.IContentsListener
import mekanism.api.NBTConstants
import mekanism.api.Upgrade
import mekanism.common.capabilities.energy.MachineEnergyContainer
import mekanism.common.capabilities.heat.BasicHeatCapacitor
import mekanism.common.capabilities.heat.CachedAmbientTemperature
import mekanism.common.capabilities.holder.energy.EnergyContainerHelper
import mekanism.common.capabilities.holder.energy.IEnergyContainerHolder
import mekanism.common.capabilities.holder.heat.IHeatCapacitorHolder
import mekanism.common.capabilities.holder.slot.IInventorySlotHolder
import mekanism.common.capabilities.holder.slot.InventorySlotHelper
import mekanism.common.capabilities.resolver.BasicCapabilityResolver
import mekanism.common.inventory.container.MekanismContainer
import mekanism.common.inventory.container.sync.SyncableInt
import mekanism.common.inventory.container.sync.SyncableLong
import mekanism.common.inventory.slot.EnergyInventorySlot
import mekanism.common.inventory.slot.InputInventorySlot
import mekanism.common.inventory.slot.OutputInventorySlot
import mekanism.common.lib.transmitter.TransmissionType
import mekanism.common.tile.component.TileComponentConfig
import mekanism.common.tile.component.TileComponentEjector
import mekanism.common.tile.prefab.TileEntityConfigurableMachine
import mekanism.common.util.MekanismUtils
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.nbt.CompoundTag
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.state.BlockState

/**
 * 真空アーク溶解炉（Vacuum Arc Furnace）のBlockEntity。
 * 内部空気タンク（10,000 mB）を持ち、IAirDuctHandler経由でのみ排気可能（標準GAS_HANDLERには非公開）。
 * 空気残量が閾値以下かつ超高温・十分な電力が揃った状態でのみスポンジチタン等の真空溶解を行い、
 * 稼働中に真空条件が崩れた場合は進行をリセットする。
 */
class VacuumArcFurnaceBlockEntity(
    pos: BlockPos,
    state: BlockState
) : TileEntityConfigurableMachine(ModBlocks.VACUUM_ARC_FURNACE, pos, state),
    IExpandedHeatMachine by HeatMachineDelegate() {

    companion object {
        // 120: 基本精錬時間(tick = 6秒 @ 20TPS)
        const val BASE_TICKS_REQUIRED = 120

        // 10_000: 内部空気タンク最大容量(mB) - 設置直後は大気で満たされている
        const val AIR_CAPACITY = 10_000L

        // 50: デフォルト真空許容上限(mB)
        const val DEFAULT_VACUUM_THRESHOLD = 50L

        // 2: 毎Tickの微少な大気流入量(mB/t) - 排気ダクトを接続していないと真空が徐々に破れる
        private const val AIR_LEAK_PER_TICK = 20L

        private const val NBT_AIR_STORED = "airStored"

        // 28, 35 / 116, 35 / 143, 55: GUI上の入力・出力・エネルギースロット座標(px)
        private const val INPUT_SLOT_X = 28
        private const val INPUT_SLOT_Y = 35
        private const val OUTPUT_SLOT_X = 116
        private const val OUTPUT_SLOT_Y = 35
        private const val ENERGY_SLOT_X = 143
        private const val ENERGY_SLOT_Y = 55
    }

    var operatingTicks: Int = 0
        private set

    var ticksRequired: Int = BASE_TICKS_REQUIRED
        private set

    private var baseTicksRequired: Int = BASE_TICKS_REQUIRED

    // 初期状態は満タン（10,000 mB）とし、設置後にAirDuctで真空引きする必要がある
    var airStored: Long = AIR_CAPACITY
        private set

    lateinit var heatCapacitor: BasicHeatCapacitor
        private set

    lateinit var inputSlot: InputInventorySlot
        private set

    lateinit var outputSlot: OutputInventorySlot
        private set

    lateinit var energySlot: EnergyInventorySlot
        private set

    lateinit var energyContainer: MachineEnergyContainer<VacuumArcFurnaceBlockEntity>
        private set

    // AirDuct専用Capabilityハンドラ（MekanismのGAS_HANDLERは登録しないため汎用パイプは接続不可）
    private val airDuctHandler = object : IAirDuctHandler {
        override fun getAirStored(): Long = airStored

        override fun getAirCapacity(): Long = AIR_CAPACITY

        override fun insertAir(amount: Long, action: Action): Long {
            if (amount <= 0L) return 0L
            val freeSpace = AIR_CAPACITY - airStored
            val accepted = minOf(amount, freeSpace)
            if (accepted > 0L && action.execute()) {
                airStored += accepted
                setChanged()
            }
            return accepted
        }

        override fun extractAir(amount: Long, action: Action): Long {
            if (amount <= 0L) return 0L
            val extracted = minOf(amount, airStored)
            if (extracted > 0L && action.execute()) {
                airStored -= extracted
                setChanged()
            }
            return extracted
        }

        override fun canConnectAirDuct(side: Direction): Boolean = true
    }

    init {
        attachHeatComponent(this)
        // MekanismのCapabilityCacheへIAirDuctHandlerを登録（自動無効化・復元に対応）
        addCapabilityResolver(BasicCapabilityResolver.constant(ModCapabilities.AIR_DUCT_HANDLER, airDuctHandler))

        configComponent = TileComponentConfig(this, TransmissionType.ITEM, TransmissionType.ENERGY)
        configComponent.setupItemIOConfig(inputSlot, outputSlot, energySlot)
        configComponent.setupInputConfig(TransmissionType.ENERGY, energyContainer)

        ejectorComponent = TileComponentEjector(this)
        ejectorComponent.setOutputData(configComponent, TransmissionType.ITEM)
    }

    override fun getInitialHeatCapacitors(
        listener: IContentsListener?,
        ambientTemperature: CachedAmbientTemperature?
    ): IHeatCapacitorHolder {
        return HeatMachineDelegate.createSingleCapacitorHolder(
            directionSupplier = this::getDirection,
            // 50.0: 超高温を保持しやすい大型熱容量, 5.0: 隣接熱伝導, 50.0: 真空断熱構造を反映した高断熱係数
            heatCapacity = 50.0,
            inverseConduction = 5.0,
            inverseInsulation = 50.0,
            ambientTemperature = ambientTemperature,
            listener = listener
        ) { created ->
            heatCapacitor = created
        }
    }

    override fun getInitialEnergyContainers(listener: IContentsListener): IEnergyContainerHolder {
        val builder = EnergyContainerHelper.forSideWithConfig(this::getDirection, this::getConfig)
        energyContainer = MachineEnergyContainer.input(this, listener)
        builder.addContainer(energyContainer)
        return builder.build()
    }

    override fun getInitialInventory(listener: IContentsListener?): IInventorySlotHolder {
        val builder = InventorySlotHelper.forSideWithConfig(this::getDirection, this::getConfig)
        inputSlot = InputInventorySlot.at(
            { stack ->
                val currentLevel = level ?: return@at true
                hasMatchingRecipe(currentLevel, stack)
            },
            listener,
            INPUT_SLOT_X,
            INPUT_SLOT_Y
        )
        outputSlot = OutputInventorySlot.at(listener, OUTPUT_SLOT_X, OUTPUT_SLOT_Y)
        energySlot = EnergyInventorySlot.fillOrConvert(energyContainer, this::getLevel, listener, ENERGY_SLOT_X, ENERGY_SLOT_Y)
        builder.addSlot(inputSlot)
        builder.addSlot(outputSlot)
        builder.addSlot(energySlot)
        return builder.build()
    }

    override fun recalculateUpgrades(upgrade: Upgrade) {
        super.recalculateUpgrades(upgrade)
        if (upgrade == Upgrade.SPEED) {
            ticksRequired = MekanismUtils.getTicks(this, baseTicksRequired).coerceAtLeast(1)
        }
    }

    override fun onUpdateServer() {
        super.onUpdateServer()
        energySlot.fillContainerOrConvert()

        tickHeat(this)

        // 微小な大気流入により、持続的な排気を行わない場合は徐々に真空状態が失われる
        if (airStored < AIR_CAPACITY) {
            airStored = minOf(AIR_CAPACITY, airStored + AIR_LEAK_PER_TICK)
            setChanged()
        }

        if (MekanismUtils.canFunction(this)) {
            processVacuumArc()
        } else {
            active = false
        }
    }

    private fun processVacuumArc() {
        val currentLevel = level ?: return
        val inputStack = inputSlot.stack
        if (inputStack.isEmpty) {
            operatingTicks = 0
            active = false
            return
        }

        val recipe = findRecipe(currentLevel, inputStack)
        if (recipe == null) {
            operatingTicks = 0
            active = false
            return
        }

        if (baseTicksRequired != recipe.duration) {
            baseTicksRequired = recipe.duration
            ticksRequired = MekanismUtils.getTicks(this, baseTicksRequired).coerceAtLeast(1)
        }

        // 真空条件チェック：空気残量が許容上限を超えている場合は進行をリセットする
        if (airStored > recipe.maxAir) {
            operatingTicks = 0
            active = false
            return
        }

        val neededCount = recipe.input.getNeededAmount(inputStack).toInt()
        if (neededCount <= 0 || inputStack.count < neededCount) {
            operatingTicks = 0
            active = false
            return
        }

        val resultStack = recipe.output.copy()
        val remainder = outputSlot.insertItem(resultStack, Action.SIMULATE, AutomationType.INTERNAL)
        if (!remainder.isEmpty) {
            active = false
            return
        }

        if (heatCapacitor.temperature < recipe.minTemperature) {
            active = false
            return
        }

        val energyNeeded = energyContainer.energyPerTick.multiply(recipe.energyMultiplier)
        if (energyContainer.energy.smallerThan(energyNeeded)) {
            active = false
            return
        }

        energyContainer.extract(energyNeeded, Action.EXECUTE, AutomationType.INTERNAL)
        if (recipe.heatConsumption != 0.0) {
            heatCapacitor.handleHeat(-(recipe.heatConsumption / ticksRequired.toDouble()))
        }
        operatingTicks++
        active = true

        if (operatingTicks >= ticksRequired) {
            operatingTicks = 0
            inputSlot.shrinkStack(neededCount, Action.EXECUTE)
            outputSlot.insertItem(resultStack, Action.EXECUTE, AutomationType.INTERNAL)
            markForSave()
        }
    }

    /**
     * GUIの進行矢印向けに 0.0〜1.0 の進捗率を返す。
     */
    fun getScaledProgress(): Double {
        if (ticksRequired <= 0) return 0.0
        return (operatingTicks / ticksRequired.toDouble()).coerceIn(0.0, 1.0)
    }

    /**
     * GUI表示用に現在入力に応じた必要温度(K)を返す。
     */
    fun getRequiredTemperature(): Double {
        val defaultTemp = VacuumArcRecipe.Serializer.DEFAULT_MIN_TEMPERATURE
        val currentLevel = level ?: return defaultTemp
        val inputStack = inputSlot.stack
        if (inputStack.isEmpty) return defaultTemp
        return currentLevel.recipeManager
            .getAllRecipesFor(ModRecipes.VACUUM_ARC_TYPE.get())
            .firstOrNull { it.matchesItemType(inputStack) }
            ?.minTemperature ?: defaultTemp
    }

    /**
     * GUI表示用に現在入力に応じた許容空気上限(mB)を返す。
     */
    fun getRequiredMaxAir(): Long {
        val defaultMaxAir = DEFAULT_VACUUM_THRESHOLD
        val currentLevel = level ?: return defaultMaxAir
        val inputStack = inputSlot.stack
        if (inputStack.isEmpty) return defaultMaxAir
        return currentLevel.recipeManager
            .getAllRecipesFor(ModRecipes.VACUUM_ARC_TYPE.get())
            .firstOrNull { it.matchesItemType(inputStack) }
            ?.maxAir ?: defaultMaxAir
    }

    /**
     * 現在の空気残量が真空許容条件を満たしているかを返す。
     */
    fun isVacuumReady(): Boolean = airStored <= getRequiredMaxAir()

    private fun hasMatchingRecipe(level: Level, stack: ItemStack): Boolean {
        if (stack.isEmpty) return false
        return level.recipeManager
            .getAllRecipesFor(ModRecipes.VACUUM_ARC_TYPE.get())
            .any { it.matchesItemType(stack) }
    }

    private fun findRecipe(level: Level, stack: ItemStack): VacuumArcRecipe? {
        if (stack.isEmpty) return null
        return level.recipeManager
            .getAllRecipesFor(ModRecipes.VACUUM_ARC_TYPE.get())
            .firstOrNull { it.matches(stack) }
    }

    override fun load(nbt: CompoundTag) {
        super.load(nbt)
        operatingTicks = nbt.getInt(NBTConstants.PROGRESS)
        if (nbt.contains(NBT_AIR_STORED)) {
            airStored = nbt.getLong(NBT_AIR_STORED).coerceIn(0L, AIR_CAPACITY)
        }
    }

    override fun saveAdditional(nbtTags: CompoundTag) {
        super.saveAdditional(nbtTags)
        nbtTags.putInt(NBTConstants.PROGRESS, operatingTicks)
        nbtTags.putLong(NBT_AIR_STORED, airStored)
    }

    override fun addContainerTrackers(container: MekanismContainer) {
        super.addContainerTrackers(container)
        container.track(SyncableInt.create({ operatingTicks }, { operatingTicks = it }))
        container.track(SyncableInt.create({ ticksRequired }, { ticksRequired = it }))
        container.track(SyncableLong.create({ airStored }, { airStored = it }))
    }
}
