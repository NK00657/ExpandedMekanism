package io.github.nk00657.expandedmekanism.common.tile.machine

import io.github.nk00657.expandedmekanism.common.recipe.ReductionRecipe
import io.github.nk00657.expandedmekanism.common.tile.component.HeatMachineDelegate
import io.github.nk00657.expandedmekanism.common.tile.component.IExpandedHeatMachine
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
import mekanism.common.capabilities.heat.BasicHeatCapacitor
import mekanism.common.capabilities.heat.CachedAmbientTemperature
import mekanism.common.capabilities.holder.chemical.ChemicalTankHelper
import mekanism.common.capabilities.holder.chemical.IChemicalTankHolder
import mekanism.common.capabilities.holder.energy.EnergyContainerHelper
import mekanism.common.capabilities.holder.energy.IEnergyContainerHolder
import mekanism.common.capabilities.holder.fluid.FluidTankHelper
import mekanism.common.capabilities.holder.fluid.IFluidTankHolder
import mekanism.common.capabilities.holder.heat.IHeatCapacitorHolder
import mekanism.common.capabilities.holder.slot.IInventorySlotHolder
import mekanism.common.capabilities.holder.slot.InventorySlotHelper
import mekanism.common.inventory.container.MekanismContainer
import mekanism.common.inventory.container.sync.SyncableInt
import mekanism.common.inventory.slot.EnergyInventorySlot
import mekanism.common.inventory.slot.InputInventorySlot
import mekanism.common.inventory.slot.OutputInventorySlot
import mekanism.common.lib.transmitter.TransmissionType
import mekanism.common.tile.component.TileComponentConfig
import mekanism.common.tile.component.TileComponentEjector
import mekanism.common.tile.component.config.DataType
import mekanism.common.tile.component.config.slot.InventorySlotInfo
import mekanism.common.tile.prefab.TileEntityConfigurableMachine
import mekanism.common.util.MekanismUtils
import net.minecraft.core.BlockPos
import net.minecraft.nbt.CompoundTag
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.state.BlockState
import net.minecraftforge.fluids.FluidStack

/**
 * 還元炉（Reduction Furnace）のBlockEntity。
 * 精製四塩化チタンガスと溶融マグネシウム等を高温・電力下で還元反応させ、スポンジチタンや副生溶融塩を生成する汎用化学還元機械。
 * 材料として搬入された入力ガスタンクは不安定ガス減衰の対象外とし、消費前に分解されないようにする。
 */
class ReductionFurnaceBlockEntity(
    pos: BlockPos,
    state: BlockState
) : TileEntityConfigurableMachine(ModBlocks.REDUCTION_FURNACE, pos, state),
    IExpandedHeatMachine by HeatMachineDelegate() {

    companion object {
        // 100: 基本反応所要tick数 (5秒 @ 20TPS)
        const val BASE_TICKS_REQUIRED = 100

        // 10_000: 入力ガスタンク最大容量(mB)
        private const val GAS_TANK_CAPACITY = 10_000L

        // 16_000: 入出力流体タンク最大容量(mB)
        private const val FLUID_TANK_CAPACITY = 16_000

        // 48, 55: GUI上の任意アイテム入力スロット座標(px)
        private const val INPUT_SLOT_X = 48
        private const val INPUT_SLOT_Y = 55

        // 106, 35: GUI上の出力アイテムスロット座標(px)
        private const val OUTPUT_SLOT_X = 106
        private const val OUTPUT_SLOT_Y = 35

        // 145, 55: GUI上のエネルギースロット座標(px) - 出力流体ゲージ(126..144)と重ならない配置
        private const val ENERGY_SLOT_X = 145
        private const val ENERGY_SLOT_Y = 55
    }

    var operatingTicks: Int = 0
        private set

    var ticksRequired: Int = BASE_TICKS_REQUIRED
        private set

    private var baseTicksRequired: Int = BASE_TICKS_REQUIRED

    lateinit var heatCapacitor: BasicHeatCapacitor
        private set

    lateinit var inputGasTank: IGasTank
        private set

    lateinit var inputFluidTank: BasicFluidTank
        private set

    lateinit var outputFluidTank: BasicFluidTank
        private set

    // ADDED: バイヤー法（ボーキサイト粉末＋塩水等）に対応するための任意入力アイテムスロット
    lateinit var inputSlot: InputInventorySlot
        private set

    lateinit var outputSlot: OutputInventorySlot
        private set

    lateinit var energySlot: EnergyInventorySlot
        private set

    lateinit var energyContainer: MachineEnergyContainer<ReductionFurnaceBlockEntity>
        private set

    init {
        attachHeatComponent(this)
        configComponent = TileComponentConfig(
            this,
            TransmissionType.GAS,
            TransmissionType.FLUID,
            TransmissionType.ITEM,
            TransmissionType.ENERGY
        )
        configComponent.setupInputConfig(TransmissionType.GAS, inputGasTank)
        configComponent.setupIOConfig(TransmissionType.FLUID, inputFluidTank, outputFluidTank, RelativeSide.RIGHT).isEjecting = true

        val itemConfig = configComponent.getConfig(TransmissionType.ITEM)
        if (itemConfig != null) {
            itemConfig.addSlotInfo(DataType.INPUT, InventorySlotInfo(true, false, inputSlot))
            itemConfig.addSlotInfo(DataType.OUTPUT, InventorySlotInfo(false, true, outputSlot))
            itemConfig.addSlotInfo(DataType.ENERGY, InventorySlotInfo(true, true, energySlot))
            itemConfig.fill(DataType.INPUT)
            itemConfig.setDataType(DataType.OUTPUT, RelativeSide.BOTTOM)
            itemConfig.isEjecting = true
        }

        configComponent.setupInputConfig(TransmissionType.ENERGY, energyContainer)

        ejectorComponent = TileComponentEjector(this)
        ejectorComponent.setOutputData(configComponent, TransmissionType.FLUID, TransmissionType.ITEM)
            .setCanTankEject { tank -> tank !== inputFluidTank }
    }

    override fun getInitialHeatCapacitors(
        listener: IContentsListener?,
        ambientTemperature: CachedAmbientTemperature?
    ): IHeatCapacitorHolder {
        return HeatMachineDelegate.createSingleCapacitorHolder(
            directionSupplier = this::getDirection,
            // 20.0: 還元反応炉の標準熱容量, 5.0: 隣接熱伝導, 15.0: 断熱性
            heatCapacity = 20.0,
            inverseConduction = 5.0,
            inverseInsulation = 15.0,
            ambientTemperature = ambientTemperature,
            listener = listener
        ) { created ->
            heatCapacitor = created
        }
    }

    override fun getInitialGasTanks(listener: IContentsListener): IChemicalTankHolder<Gas, GasStack, IGasTank> {
        val builder = ChemicalTankHelper.forSideGasWithConfig(this::getDirection, this::getConfig)
        inputGasTank = ChemicalTankBuilder.GAS.input(
            GAS_TANK_CAPACITY,
            { gas ->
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
                val currentLevel = level ?: return@input true
                hasMatchingFluidRecipe(currentLevel, stack)
            },
            listener
        )
        outputFluidTank = BasicFluidTank.output(FLUID_TANK_CAPACITY, listener)
        builder.addTank(inputFluidTank)
        builder.addTank(outputFluidTank)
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
        inputSlot = InputInventorySlot.at(
            { stack ->
                val currentLevel = level ?: return@at true
                hasMatchingItemRecipe(currentLevel, stack)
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

        // MODIFIED: 還元炉の入力ガスタンク(inputGasTank)は材料（搬入側）のため、
        // UnstableGasHandler.tickDecay の走査対象から除外し、反応消費前に精製四塩化チタン等が分解されるのを防ぐ。

        if (MekanismUtils.canFunction(this)) {
            processReduction()
        } else {
            active = false
        }
    }

    private fun processReduction() {
        val currentLevel = level ?: return
        val itemStack = inputSlot.stack
        val gasStack = inputGasTank.stack
        val fluidStack = inputFluidTank.fluid

        if (gasStack.isEmpty || fluidStack.isEmpty) {
            operatingTicks = 0
            active = false
            return
        }

        val recipe = findRecipe(currentLevel, itemStack, gasStack, fluidStack)
        if (recipe == null) {
            operatingTicks = 0
            active = false
            return
        }

        if (baseTicksRequired != recipe.duration) {
            baseTicksRequired = recipe.duration
            ticksRequired = MekanismUtils.getTicks(this, baseTicksRequired).coerceAtLeast(1)
        }

        if (heatCapacitor.temperature < recipe.minTemperature) {
            active = false
            return
        }

        val itemNeeded = recipe.itemInput?.getNeededAmount(itemStack)?.toInt() ?: 0
        val gasNeeded = recipe.gasInput.getNeededAmount(gasStack)
        val fluidNeeded = recipe.fluidInput.getNeededAmount(fluidStack).toInt()
        if ((recipe.itemInput != null && (itemNeeded <= 0 || itemStack.count < itemNeeded)) ||
            gasNeeded <= 0 || fluidNeeded <= 0 || inputGasTank.stored < gasNeeded || inputFluidTank.fluidAmount < fluidNeeded
        ) {
            operatingTicks = 0
            active = false
            return
        }

        // アイテム出力と流体出力の両方が受け入れ可能か事前シミュレーションする
        val itemOut = recipe.itemOutput.copy()
        if (!itemOut.isEmpty) {
            val itemRem = outputSlot.insertItem(itemOut, Action.SIMULATE, AutomationType.INTERNAL)
            if (!itemRem.isEmpty) {
                active = false
                return
            }
        }

        val fluidOut = if (recipe.fluidOutput.isEmpty) FluidStack.EMPTY else recipe.fluidOutput.copy()
        if (!fluidOut.isEmpty) {
            val fluidRem = outputFluidTank.insert(fluidOut, Action.SIMULATE, AutomationType.INTERNAL)
            if (!fluidRem.isEmpty) {
                active = false
                return
            }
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
            if (itemNeeded > 0) {
                inputSlot.shrinkStack(itemNeeded, Action.EXECUTE)
            }
            inputGasTank.extract(gasNeeded, Action.EXECUTE, AutomationType.INTERNAL)
            inputFluidTank.extract(fluidNeeded, Action.EXECUTE, AutomationType.INTERNAL)
            if (!itemOut.isEmpty) {
                outputSlot.insertItem(itemOut, Action.EXECUTE, AutomationType.INTERNAL)
            }
            if (!fluidOut.isEmpty) {
                outputFluidTank.insert(fluidOut, Action.EXECUTE, AutomationType.INTERNAL)
            }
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
     * GUI表示用に現在の入力に応じた必要温度(K)を返す。
     */
    fun getRequiredTemperature(): Double {
        val defaultTemp = ReductionRecipe.Serializer.DEFAULT_MIN_TEMPERATURE
        val currentLevel = level ?: return defaultTemp
        val itemStack = inputSlot.stack
        val gasStack = inputGasTank.stack
        val fluidStack = inputFluidTank.fluid
        if (!gasStack.isEmpty && !fluidStack.isEmpty) {
            findRecipe(currentLevel, itemStack, gasStack, fluidStack)?.let { return it.minTemperature }
        }
        return defaultTemp
    }

    private fun hasMatchingItemRecipe(level: Level, stack: ItemStack): Boolean {
        if (stack.isEmpty) return false
        return level.recipeManager
            .getAllRecipesFor(ModRecipes.REDUCTION_TYPE.get())
            .any { it.matchesItemType(stack) }
    }

    private fun hasMatchingGasRecipe(level: Level, gas: Gas): Boolean {
        if (gas.isEmptyType) return false
        return level.recipeManager
            .getAllRecipesFor(ModRecipes.REDUCTION_TYPE.get())
            .any { it.matchesGasType(gas) }
    }

    private fun hasMatchingFluidRecipe(level: Level, fluidStack: FluidStack): Boolean {
        if (fluidStack.isEmpty) return false
        return level.recipeManager
            .getAllRecipesFor(ModRecipes.REDUCTION_TYPE.get())
            .any { it.matchesFluidType(fluidStack) }
    }

    private fun findRecipe(level: Level, itemStack: ItemStack, gasStack: GasStack, fluidStack: FluidStack): ReductionRecipe? {
        return level.recipeManager
            .getAllRecipesFor(ModRecipes.REDUCTION_TYPE.get())
            .firstOrNull { it.matches(itemStack, gasStack, fluidStack) }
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
