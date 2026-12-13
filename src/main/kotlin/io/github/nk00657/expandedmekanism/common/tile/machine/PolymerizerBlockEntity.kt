package io.github.nk00657.expandedmekanism.common.tile.machine

import io.github.nk00657.expandedmekanism.common.recipe.PolymerizingRecipe
import io.github.nk00657.expandedmekanism.registry.ModBlocks
import io.github.nk00657.expandedmekanism.registry.ModRecipes
import mekanism.api.Action
import mekanism.api.AutomationType
import mekanism.api.IContentsListener
import mekanism.api.NBTConstants
import mekanism.api.RelativeSide
import mekanism.api.Upgrade
import mekanism.api.chemical.ChemicalTankBuilder
import mekanism.api.chemical.gas.Gas
import mekanism.api.chemical.gas.GasStack
import mekanism.api.chemical.gas.IGasTank
import mekanism.common.capabilities.energy.MachineEnergyContainer
import mekanism.common.capabilities.fluid.BasicFluidTank
import mekanism.common.capabilities.holder.chemical.ChemicalTankHelper
import mekanism.common.capabilities.holder.chemical.IChemicalTankHolder
import mekanism.common.capabilities.holder.energy.EnergyContainerHelper
import mekanism.common.capabilities.holder.energy.IEnergyContainerHolder
import mekanism.common.capabilities.holder.fluid.FluidTankHelper
import mekanism.common.capabilities.holder.fluid.IFluidTankHolder
import mekanism.common.capabilities.holder.slot.IInventorySlotHolder
import mekanism.common.capabilities.holder.slot.InventorySlotHelper
import mekanism.common.inventory.container.MekanismContainer
import mekanism.common.inventory.container.sync.SyncableInt
import mekanism.common.inventory.slot.EnergyInventorySlot
import mekanism.common.inventory.slot.OutputInventorySlot
import mekanism.common.lib.transmitter.TransmissionType
import mekanism.common.tile.component.TileComponentConfig
import mekanism.common.tile.component.TileComponentEjector
import mekanism.common.tile.prefab.TileEntityConfigurableMachine
import mekanism.common.util.MekanismUtils
import net.minecraft.core.BlockPos
import net.minecraft.nbt.CompoundTag
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.state.BlockState
import net.minecraftforge.fluids.FluidStack

/**
 * 重合反応槽（Polymerizer）のTileEntityクラス。
 * 液体とガスを電力駆動の触媒反応で重合させ、合成ゴムや高性能プラスチックなどのアイテムを生産する。
 */
class PolymerizerBlockEntity(
    pos: BlockPos,
    state: BlockState
) : TileEntityConfigurableMachine(ModBlocks.POLYMERIZER, pos, state) {

    companion object {
        // 100: 基本処理所要tick数 (5秒 @ 20TPS)
        const val BASE_TICKS_REQUIRED = 100

        // 16_000: 入力液体タンクの最大容量 (16,000 mB = バケツ16杯分)
        private const val FLUID_TANK_CAPACITY = 16_000

        // 10_000: 入力ガスタンクの最大容量 (10,000 mB)
        private const val GAS_TANK_CAPACITY = 10_000L

        // 116, 35: GUI上の出力スロットの座標 (px)
        private const val OUTPUT_SLOT_X = 116
        private const val OUTPUT_SLOT_Y = 35

        // 143, 35: GUI上のエネルギースロットの座標 (px)
        private const val ENERGY_SLOT_X = 143
        private const val ENERGY_SLOT_Y = 35
    }

    // 現在の反応進捗(tick)
    var operatingTicks: Int = 0
        private set

    // スピードアップグレード反映後の必要tick数
    var ticksRequired: Int = BASE_TICKS_REQUIRED
        private set

    // 現在参照しているレシピの基本所要tick数
    private var baseTicksRequired: Int = BASE_TICKS_REQUIRED

    lateinit var inputFluidTank: BasicFluidTank
        private set

    lateinit var inputGasTank: IGasTank
        private set

    lateinit var outputSlot: OutputInventorySlot
        private set

    lateinit var energySlot: EnergyInventorySlot
        private set

    lateinit var energyContainer: MachineEnergyContainer<PolymerizerBlockEntity>
        private set

    init {
        configComponent = TileComponentConfig(
            this,
            TransmissionType.FLUID,
            TransmissionType.GAS,
            TransmissionType.ITEM,
            TransmissionType.ENERGY
        )
        configComponent.setupInputConfig(TransmissionType.FLUID, inputFluidTank)
        configComponent.setupInputConfig(TransmissionType.GAS, inputGasTank)
        configComponent.setupInputConfig(TransmissionType.ENERGY, energyContainer)
        // 右面へアイテム出力を初期割り当てし、自動搬出を有効化する
        configComponent.setupOutputConfig(TransmissionType.ITEM, outputSlot, RelativeSide.RIGHT).isEjecting = true

        ejectorComponent = TileComponentEjector(this)
        ejectorComponent.setOutputData(configComponent, TransmissionType.ITEM)
    }

    override fun getInitialGasTanks(listener: IContentsListener): IChemicalTankHolder<Gas, GasStack, IGasTank> {
        val builder = ChemicalTankHelper.forSideGasWithConfig(this::getDirection, this::getConfig)
        inputGasTank = ChemicalTankBuilder.GAS.input(
            GAS_TANK_CAPACITY,
            { gas ->
                // ワールドロード直後はlevelがnullになり得るため、NBT復元を妨げないよう許可する
                val currentLevel = level ?: return@input true
                hasMatchingGasRecipe(currentLevel, gas)
            },
            listener
        )
        builder.addTank(inputGasTank)
        return builder.build()
    }

    override fun getInitialFluidTanks(listener: IContentsListener?): IFluidTankHolder {
        val builder = FluidTankHelper.forSideWithConfig(this::getDirection, this::getConfig)
        inputFluidTank = BasicFluidTank.input(
            FLUID_TANK_CAPACITY,
            { stack ->
                // ワールドロード直後はlevelがnullになり得るため、NBT復元を妨げないよう許可する
                val currentLevel = level ?: return@input true
                hasMatchingFluidRecipe(currentLevel, stack)
            },
            listener
        )
        builder.addTank(inputFluidTank)
        return builder.build()
    }

    override fun getInitialEnergyContainers(listener: IContentsListener): IEnergyContainerHolder {
        val builder = EnergyContainerHelper.forSideWithConfig(this::getDirection, this::getConfig)
        energyContainer = MachineEnergyContainer.input(this, listener)
        builder.addContainer(energyContainer)
        return builder.build()
    }

    override fun getInitialInventory(listener: IContentsListener?): IInventorySlotHolder {
        val builder = InventorySlotHelper.forSideWithConfig(this::getDirection, this::getConfig)
        outputSlot = OutputInventorySlot.at(listener, OUTPUT_SLOT_X, OUTPUT_SLOT_Y)
        energySlot = EnergyInventorySlot.fillOrConvert(energyContainer, this::getLevel, listener, ENERGY_SLOT_X, ENERGY_SLOT_Y)
        builder.addSlot(outputSlot)
        builder.addSlot(energySlot)
        return builder.build()
    }

    override fun recalculateUpgrades(upgrade: Upgrade) {
        super.recalculateUpgrades(upgrade)
        if (upgrade == Upgrade.SPEED) {
            // 1: 8枚以上のアップグレード等で0tickにならないよう下限を1tickに保証
            ticksRequired = MekanismUtils.getTicks(this, baseTicksRequired).coerceAtLeast(1)
        }
    }

    override fun onUpdateServer() {
        super.onUpdateServer()
        energySlot.fillContainerOrConvert()

        if (MekanismUtils.canFunction(this)) {
            processPolymerizing()
        } else {
            active = false
        }
    }

    /**
     * 毎tickの重合反応処理。
     * 入力液体・入力ガス・出力スロット空き・電力を確認し、進捗を進めて完了時にアイテムを生成する。
     */
    private fun processPolymerizing() {
        val currentLevel = level ?: return
        val fluidStack = inputFluidTank.fluid
        val gasStack = inputGasTank.stack

        if (fluidStack.isEmpty || gasStack.isEmpty) {
            operatingTicks = 0
            active = false
            return
        }

        val recipe = findRecipe(currentLevel, fluidStack, gasStack)
        if (recipe == null) {
            operatingTicks = 0
            active = false
            return
        }

        // レシピ固有の所要時間が変わった場合はスピードアップグレードを加味した必要tick数を再計算する
        if (baseTicksRequired != recipe.duration) {
            baseTicksRequired = recipe.duration
            ticksRequired = MekanismUtils.getTicks(this, baseTicksRequired).coerceAtLeast(1)
        }

        val fluidNeeded = recipe.fluidInput.getNeededAmount(fluidStack).toInt()
        val gasNeeded = recipe.gasInput.getNeededAmount(gasStack)
        if (fluidNeeded <= 0 || gasNeeded <= 0 || inputFluidTank.fluidAmount < fluidNeeded || inputGasTank.stored < gasNeeded) {
            operatingTicks = 0
            active = false
            return
        }

        // 出力スロットに全量を挿入できるか事前シミュレーションする
        val outputResult = recipe.output.copy()
        val remainder = outputSlot.insertItem(outputResult, Action.SIMULATE, AutomationType.INTERNAL)
        if (!remainder.isEmpty) {
            active = false
            return
        }

        // 1tickあたりの必要電力を満たしているか確認する（電力不足時は進捗を保持して待機）
        val energyNeeded = energyContainer.energyPerTick.multiply(recipe.energyMultiplier)
        if (energyContainer.energy.smallerThan(energyNeeded)) {
            active = false
            return
        }

        energyContainer.extract(energyNeeded, Action.EXECUTE, AutomationType.INTERNAL)
        operatingTicks++
        active = true

        if (operatingTicks >= ticksRequired) {
            operatingTicks = 0
            inputFluidTank.extract(fluidNeeded, Action.EXECUTE, AutomationType.INTERNAL)
            inputGasTank.extract(gasNeeded, Action.EXECUTE, AutomationType.INTERNAL)
            outputSlot.insertItem(outputResult, Action.EXECUTE, AutomationType.INTERNAL)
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

    private fun hasMatchingFluidRecipe(level: Level, fluidStack: FluidStack): Boolean {
        if (fluidStack.isEmpty) return false
        return level.recipeManager
            .getAllRecipesFor(ModRecipes.POLYMERIZING_TYPE.get())
            .any { recipe -> recipe.matchesFluidType(fluidStack) }
    }

    private fun hasMatchingGasRecipe(level: Level, gas: Gas): Boolean {
        if (gas.isEmptyType) return false
        return level.recipeManager
            .getAllRecipesFor(ModRecipes.POLYMERIZING_TYPE.get())
            .any { recipe -> recipe.matchesGasType(gas) }
    }

    private fun findRecipe(level: Level, fluidStack: FluidStack, gasStack: GasStack): PolymerizingRecipe? {
        if (fluidStack.isEmpty || gasStack.isEmpty) return null
        return level.recipeManager
            .getAllRecipesFor(ModRecipes.POLYMERIZING_TYPE.get())
            .firstOrNull { recipe -> recipe.matches(fluidStack, gasStack) }
    }

    override fun load(nbt: CompoundTag) {
        super.load(nbt)
        operatingTicks = nbt.getInt(NBTConstants.PROGRESS)
    }

    override fun saveAdditional(nbtTags: CompoundTag) {
        super.saveAdditional(nbtTags)
        nbtTags.putInt(NBTConstants.PROGRESS, operatingTicks)
    }

    override fun addContainerTrackers(container: MekanismContainer) {
        super.addContainerTrackers(container)
        container.track(SyncableInt.create({ operatingTicks }, { operatingTicks = it }))
        container.track(SyncableInt.create({ ticksRequired }, { ticksRequired = it }))
    }
}
