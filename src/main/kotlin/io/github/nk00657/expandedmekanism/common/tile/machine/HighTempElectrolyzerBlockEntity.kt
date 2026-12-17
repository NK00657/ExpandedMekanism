package io.github.nk00657.expandedmekanism.common.tile.machine

import io.github.nk00657.expandedmekanism.common.recipe.HighTempElectrolysisRecipe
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
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.state.BlockState
import net.minecraftforge.fluids.FluidStack

/**
 * 高温電解槽（High-Temperature Electrolyzer）のBlockEntity。
 * アイテム最大2枠＋触媒/補助1枠・流体1枠・ガス1枠を入力として受け取り、
 * `IHeatHandler` による目標温度条件および高電力供給下で電解を行い、
 * アイテム・流体・ガスを柔軟に出力する汎用電解機械。
 */
class HighTempElectrolyzerBlockEntity(
    pos: BlockPos,
    state: BlockState
) : TileEntityConfigurableMachine(ModBlocks.HIGH_TEMP_ELECTROLYZER, pos, state),
    IExpandedHeatMachine by HeatMachineDelegate() {

    companion object {
        // 100: 基本電解所要tick数 (5秒 @ 20TPS)
        const val BASE_TICKS_REQUIRED = 100

        // 16_000: 入出力液体タンクの最大容量 (16,000 mB = バケツ16杯分)
        private const val FLUID_TANK_CAPACITY = 16_000

        // 10_000: 入出力ガスタンクの最大容量 (10,000 mB)
        private const val GAS_TANK_CAPACITY = 10_000L

        // 28, 16 / 28, 36: GUI左側の主入力アイテム2スロット座標(px)
        private const val INPUT_SLOT_X = 28
        private val MAIN_INPUT_SLOT_YS = intArrayOf(16, 36)

        // 28, 56: GUI左側の触媒/補助アイテムスロット座標(px)
        private const val CATALYST_SLOT_X = 28
        private const val CATALYST_SLOT_Y = 56

        // 104, 35: GUI右側の出力アイテムスロット座標(px)
        private const val OUTPUT_SLOT_X = 104
        private const val OUTPUT_SLOT_Y = 35

        // 145, 55: GUI右端寄りのエネルギースロット座標(px)
        private const val ENERGY_SLOT_X = 145
        private const val ENERGY_SLOT_Y = 55
    }

    var operatingTicks: Int = 0
        private set

    var ticksRequired: Int = BASE_TICKS_REQUIRED
        private set

    private var baseTicksRequired: Int = BASE_TICKS_REQUIRED

    // 稼働中に別レシピへ切り替わった場合の進捗リセット判定用ID
    private var activeRecipeId: ResourceLocation? = null

    lateinit var heatCapacitor: BasicHeatCapacitor
        private set

    lateinit var inputSlots: List<InputInventorySlot>
        private set

    lateinit var catalystSlot: InputInventorySlot
        private set

    lateinit var outputSlot: OutputInventorySlot
        private set

    lateinit var energySlot: EnergyInventorySlot
        private set

    lateinit var inputFluidTank: BasicFluidTank
        private set

    lateinit var outputFluidTank: BasicFluidTank
        private set

    lateinit var inputGasTank: IGasTank
        private set

    lateinit var outputGasTank: IGasTank
        private set

    lateinit var energyContainer: MachineEnergyContainer<HighTempElectrolyzerBlockEntity>
        private set

    init {
        attachHeatComponent(this)
        configComponent = TileComponentConfig(
            this,
            TransmissionType.ITEM,
            TransmissionType.FLUID,
            TransmissionType.GAS,
            TransmissionType.ENERGY
        )

        val itemConfig = configComponent.getConfig(TransmissionType.ITEM)
        if (itemConfig != null) {
            itemConfig.addSlotInfo(DataType.INPUT, InventorySlotInfo(true, false, inputSlots[0], inputSlots[1], catalystSlot))
            itemConfig.addSlotInfo(DataType.INPUT_1, InventorySlotInfo(true, false, inputSlots[0], inputSlots[1]))
            itemConfig.addSlotInfo(DataType.EXTRA, InventorySlotInfo(true, false, catalystSlot))
            itemConfig.addSlotInfo(DataType.OUTPUT, InventorySlotInfo(false, true, outputSlot))
            itemConfig.addSlotInfo(DataType.ENERGY, InventorySlotInfo(true, true, energySlot))
            itemConfig.fill(DataType.INPUT)
            itemConfig.setDataType(DataType.EXTRA, RelativeSide.TOP)
            itemConfig.setDataType(DataType.OUTPUT, RelativeSide.RIGHT)
            itemConfig.setDataType(DataType.ENERGY, RelativeSide.BACK)
            itemConfig.isEjecting = true
        }

        configComponent.setupIOConfig(TransmissionType.FLUID, inputFluidTank, outputFluidTank, RelativeSide.RIGHT).isEjecting = true
        configComponent.setupIOConfig(TransmissionType.GAS, inputGasTank, outputGasTank, RelativeSide.RIGHT).isEjecting = true
        configComponent.setupInputConfig(TransmissionType.ENERGY, energyContainer)

        ejectorComponent = TileComponentEjector(this)
        ejectorComponent.setOutputData(
            configComponent,
            TransmissionType.ITEM,
            TransmissionType.FLUID,
            TransmissionType.GAS
        ).setCanTankEject { tank -> tank !== inputFluidTank && tank !== inputGasTank }
    }

    override fun getInitialHeatCapacitors(
        listener: IContentsListener?,
        ambientTemperature: CachedAmbientTemperature?
    ): IHeatCapacitorHolder {
        return HeatMachineDelegate.createSingleCapacitorHolder(
            directionSupplier = this::getDirection,
            // 30.0: 1,250K超の溶融塩電解浴を安定維持するための高熱容量, 5.0: 隣接熱伝導, 25.0: 耐火断熱構造の断熱係数
            heatCapacity = 30.0,
            inverseConduction = 5.0,
            inverseInsulation = 25.0,
            ambientTemperature = ambientTemperature,
            listener = listener
        ) { created ->
            heatCapacitor = created
        }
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
        outputGasTank = ChemicalTankBuilder.GAS.output(GAS_TANK_CAPACITY, listener)
        builder.addTank(inputGasTank)
        builder.addTank(outputGasTank)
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
        inputSlots = MAIN_INPUT_SLOT_YS.map { slotY ->
            InputInventorySlot.at(
                { stack ->
                    val currentLevel = level ?: return@at true
                    hasMatchingMainItemRecipe(currentLevel, stack)
                },
                listener,
                INPUT_SLOT_X,
                slotY
            )
        }
        catalystSlot = InputInventorySlot.at(
            { stack ->
                val currentLevel = level ?: return@at true
                hasMatchingCatalystRecipe(currentLevel, stack)
            },
            listener,
            CATALYST_SLOT_X,
            CATALYST_SLOT_Y
        )
        outputSlot = OutputInventorySlot.at(listener, OUTPUT_SLOT_X, OUTPUT_SLOT_Y)
        energySlot = EnergyInventorySlot.fillOrConvert(
            energyContainer,
            this::getLevel,
            listener,
            ENERGY_SLOT_X,
            ENERGY_SLOT_Y
        )

        inputSlots.forEach { builder.addSlot(it) }
        builder.addSlot(catalystSlot)
        builder.addSlot(outputSlot)
        builder.addSlot(energySlot)
        return builder.build()
    }

    override fun recalculateUpgrades(upgrade: Upgrade) {
        super.recalculateUpgrades(upgrade)
        if (upgrade == Upgrade.SPEED) {
            // 1: アップグレード最大装着時でも0tickにならないよう下限を1tickに保証
            ticksRequired = MekanismUtils.getTicks(this, baseTicksRequired).coerceAtLeast(1)
        }
    }

    override fun onUpdateServer() {
        super.onUpdateServer()
        energySlot.fillContainerOrConvert()

        tickHeat(this)

        if (MekanismUtils.canFunction(this)) {
            processElectrolysis()
        } else {
            active = false
        }
    }

    private fun processElectrolysis() {
        val currentLevel = level ?: return
        val mainStacks = inputSlots.map { it.stack }
        val catalystStack = catalystSlot.stack
        val fluidStack = inputFluidTank.fluid
        val gasStack = inputGasTank.stack

        if (mainStacks.all { it.isEmpty } && catalystStack.isEmpty && fluidStack.isEmpty && gasStack.isEmpty) {
            operatingTicks = 0
            activeRecipeId = null
            active = false
            return
        }

        val match = findRecipeMatch(currentLevel, mainStacks, catalystStack, fluidStack, gasStack)
        if (match == null) {
            operatingTicks = 0
            activeRecipeId = null
            active = false
            return
        }

        val (recipe, mainConsumptions) = match
        if (activeRecipeId != recipe.id) {
            operatingTicks = 0
            activeRecipeId = recipe.id
        }

        if (baseTicksRequired != recipe.duration) {
            baseTicksRequired = recipe.duration
            ticksRequired = MekanismUtils.getTicks(this, baseTicksRequired).coerceAtLeast(1)
        }

        // 必要温度未達時は進捗を保持して待機する
        if (heatCapacitor.temperature < recipe.minTemperature) {
            active = false
            return
        }

        // 全出力（アイテム・流体・ガス）の空き容量を事前シミュレーションする
        val itemOut = if (recipe.itemOutput.isEmpty) ItemStack.EMPTY else recipe.itemOutput.copy()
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

        val gasOut = if (recipe.gasOutput.isEmpty) GasStack.EMPTY else recipe.gasOutput.copy()
        if (!gasOut.isEmpty) {
            val gasRem = outputGasTank.insert(gasOut, Action.SIMULATE, AutomationType.INTERNAL)
            if (!gasRem.isEmpty) {
                active = false
                return
            }
        }

        // 必要電力（基準消費電力 × アップグレード補正 × レシピ倍率）をチェックする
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

            // 主入力アイテムを消費
            for (i in inputSlots.indices) {
                val needed = mainConsumptions[i]
                if (needed > 0) {
                    inputSlots[i].shrinkStack(needed, Action.EXECUTE)
                }
            }

            // 触媒スロットは指定確率（catalystConsumeChance）に応じて消費する（0.0なら非消費）
            val catalystInput = recipe.catalystInput
            if (catalystInput != null && recipe.catalystConsumeChance > 0.0) {
                val catalystNeeded = catalystInput.getNeededAmount(catalystStack).toInt()
                if (catalystNeeded > 0 &&
                    (recipe.catalystConsumeChance >= 1.0 || currentLevel.random.nextDouble() < recipe.catalystConsumeChance)
                ) {
                    catalystSlot.shrinkStack(catalystNeeded, Action.EXECUTE)
                }
            }

            // 流体・ガス入力を消費
            recipe.fluidInput?.let { fluidIng ->
                val fluidNeeded = fluidIng.getNeededAmount(fluidStack).toInt()
                if (fluidNeeded > 0) {
                    inputFluidTank.extract(fluidNeeded, Action.EXECUTE, AutomationType.INTERNAL)
                }
            }
            recipe.gasInput?.let { gasIng ->
                val gasNeeded = gasIng.getNeededAmount(gasStack)
                if (gasNeeded > 0L) {
                    inputGasTank.extract(gasNeeded, Action.EXECUTE, AutomationType.INTERNAL)
                }
            }

            // 全出力を挿入
            if (!itemOut.isEmpty) {
                outputSlot.insertItem(itemOut, Action.EXECUTE, AutomationType.INTERNAL)
            }
            if (!fluidOut.isEmpty) {
                outputFluidTank.insert(fluidOut, Action.EXECUTE, AutomationType.INTERNAL)
            }
            if (!gasOut.isEmpty) {
                outputGasTank.insert(gasOut, Action.EXECUTE, AutomationType.INTERNAL)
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
     * GUI表示用に現在入力に応じた必要温度(K)を返す。
     */
    fun getRequiredTemperature(): Double {
        val defaultTemp = HighTempElectrolysisRecipe.Serializer.DEFAULT_MIN_TEMPERATURE
        val currentLevel = level ?: return defaultTemp
        val mainStacks = inputSlots.map { it.stack }
        val catalystStack = catalystSlot.stack
        val fluidStack = inputFluidTank.fluid
        val gasStack = inputGasTank.stack

        return currentLevel.recipeManager
            .getAllRecipesFor(ModRecipes.HIGH_TEMP_ELECTROLYSIS_TYPE.get())
            .sortedByDescending { it.inputSpecificityScore }
            .firstOrNull { it.matchesDisplayPartial(mainStacks, catalystStack, fluidStack, gasStack) }
            ?.minTemperature ?: defaultTemp
    }

    private fun hasMatchingMainItemRecipe(level: Level, stack: ItemStack): Boolean {
        if (stack.isEmpty) return false
        return level.recipeManager
            .getAllRecipesFor(ModRecipes.HIGH_TEMP_ELECTROLYSIS_TYPE.get())
            .any { it.matchesMainItemType(stack) }
    }

    private fun hasMatchingCatalystRecipe(level: Level, stack: ItemStack): Boolean {
        if (stack.isEmpty) return false
        return level.recipeManager
            .getAllRecipesFor(ModRecipes.HIGH_TEMP_ELECTROLYSIS_TYPE.get())
            .any { it.matchesCatalystItemType(stack) }
    }

    private fun hasMatchingFluidRecipe(level: Level, fluidStack: FluidStack): Boolean {
        if (fluidStack.isEmpty) return false
        return level.recipeManager
            .getAllRecipesFor(ModRecipes.HIGH_TEMP_ELECTROLYSIS_TYPE.get())
            .any { it.matchesFluidType(fluidStack) }
    }

    private fun hasMatchingGasRecipe(level: Level, gas: Gas): Boolean {
        if (gas.isEmptyType) return false
        return level.recipeManager
            .getAllRecipesFor(ModRecipes.HIGH_TEMP_ELECTROLYSIS_TYPE.get())
            .any { it.matchesGasType(gas) }
    }

    private fun findRecipeMatch(
        level: Level,
        mainStacks: List<ItemStack>,
        catalystStack: ItemStack,
        fluidStack: FluidStack,
        gasStack: GasStack
    ): Pair<HighTempElectrolysisRecipe, IntArray>? {
        val recipes = level.recipeManager
            .getAllRecipesFor(ModRecipes.HIGH_TEMP_ELECTROLYSIS_TYPE.get())
            .sortedByDescending { it.inputSpecificityScore }
        for (recipe in recipes) {
            val consumption = recipe.matchWithConsumption(mainStacks, catalystStack, fluidStack, gasStack) ?: continue
            return recipe to consumption
        }
        return null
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
