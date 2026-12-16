package io.github.nk00657.expandedmekanism.common.tile.machine

import io.github.nk00657.expandedmekanism.common.recipe.MeltingRecipe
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
import mekanism.common.capabilities.fluid.BasicFluidTank
import mekanism.common.capabilities.heat.BasicHeatCapacitor
import mekanism.common.capabilities.heat.CachedAmbientTemperature
import mekanism.common.capabilities.holder.fluid.FluidTankHelper
import mekanism.common.capabilities.holder.fluid.IFluidTankHolder
import mekanism.common.capabilities.holder.heat.IHeatCapacitorHolder
import mekanism.common.capabilities.holder.slot.IInventorySlotHolder
import mekanism.common.capabilities.holder.slot.InventorySlotHelper
import mekanism.common.inventory.container.MekanismContainer
import mekanism.common.inventory.container.sync.SyncableInt
import mekanism.common.inventory.slot.InputInventorySlot
import mekanism.common.lib.transmitter.TransmissionType
import mekanism.common.tile.component.TileComponentConfig
import mekanism.common.tile.component.TileComponentEjector
import mekanism.common.tile.prefab.TileEntityConfigurableMachine
import mekanism.common.util.MekanismUtils
import net.minecraft.core.BlockPos
import net.minecraft.nbt.CompoundTag
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.state.BlockState
import net.minecraftforge.fluids.FluidStack

/**
 * 溶融炉（Melting Furnace）のBlockEntity。
 * 金属インゴット・粉などの固体アイテムを高温の熱エネルギーで融解し、液体として出力する汎用機械。
 */
class MeltingFurnaceBlockEntity(
    pos: BlockPos,
    state: BlockState
) : TileEntityConfigurableMachine(ModBlocks.MELTING_FURNACE, pos, state),
    IExpandedHeatMachine by HeatMachineDelegate() {

    companion object {
        // 40: 基本融解所要tick数 (2秒 @ 20TPS)
        const val BASE_TICKS_REQUIRED = 40

        // 16_000: 出力液体タンクの最大容量 (16,000 mB = バケツ16杯分)
        private const val FLUID_TANK_CAPACITY = 16_000

        // 28, 35: GUI上の入力スロット座標(px)
        private const val INPUT_SLOT_X = 28
        private const val INPUT_SLOT_Y = 35
    }

    var operatingTicks: Int = 0
        private set

    var ticksRequired: Int = BASE_TICKS_REQUIRED
        private set

    private var baseTicksRequired: Int = BASE_TICKS_REQUIRED

    lateinit var heatCapacitor: BasicHeatCapacitor
        private set

    lateinit var inputSlot: InputInventorySlot
        private set

    lateinit var outputTank: BasicFluidTank
        private set

    init {
        attachHeatComponent(this)
        configComponent = TileComponentConfig(this, TransmissionType.ITEM, TransmissionType.FLUID)
        configComponent.setupInputConfig(TransmissionType.ITEM, inputSlot)
        configComponent.setupOutputConfig(TransmissionType.FLUID, outputTank, RelativeSide.RIGHT).isEjecting = true

        ejectorComponent = TileComponentEjector(this)
        ejectorComponent.setOutputData(configComponent, TransmissionType.FLUID)
    }

    override fun getInitialHeatCapacitors(
        listener: IContentsListener?,
        ambientTemperature: CachedAmbientTemperature?
    ): IHeatCapacitorHolder {
        return HeatMachineDelegate.createSingleCapacitorHolder(
            directionSupplier = this::getDirection,
            // 20.0: 溶融炉の標準熱容量, 5.0: 隣接熱伝導, 15.0: 断熱性
            heatCapacity = 20.0,
            inverseConduction = 5.0,
            inverseInsulation = 15.0,
            ambientTemperature = ambientTemperature,
            listener = listener
        ) { created ->
            heatCapacitor = created
        }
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
        builder.addSlot(inputSlot)
        return builder.build()
    }

    override fun getInitialFluidTanks(listener: IContentsListener?): IFluidTankHolder {
        val builder = FluidTankHelper.forSideWithConfig(this::getDirection, this::getConfig)
        outputTank = BasicFluidTank.output(FLUID_TANK_CAPACITY, listener)
        builder.addTank(outputTank)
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

        tickHeat(this)

        if (MekanismUtils.canFunction(this)) {
            processMelting()
        } else {
            active = false
        }
    }

    private fun processMelting() {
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

        if (heatCapacitor.temperature < recipe.minTemperature) {
            active = false
            return
        }

        val neededCount = recipe.input.getNeededAmount(inputStack).toInt()
        if (neededCount <= 0 || inputStack.count < neededCount) {
            operatingTicks = 0
            active = false
            return
        }

        val fluidOut = FluidStack(recipe.output, recipe.output.amount)
        val remainder = outputTank.insert(fluidOut, Action.SIMULATE, AutomationType.INTERNAL)
        if (!remainder.isEmpty) {
            active = false
            return
        }

        if (recipe.heatConsumption != 0.0) {
            heatCapacitor.handleHeat(-(recipe.heatConsumption / ticksRequired.toDouble()))
        }
        operatingTicks++
        active = true

        if (operatingTicks >= ticksRequired) {
            operatingTicks = 0
            inputSlot.shrinkStack(neededCount, Action.EXECUTE)
            outputTank.insert(fluidOut, Action.EXECUTE, AutomationType.INTERNAL)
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
        val defaultTemp = MeltingRecipe.Serializer.DEFAULT_MIN_TEMPERATURE
        val currentLevel = level ?: return defaultTemp
        val inputStack = inputSlot.stack
        if (inputStack.isEmpty) return defaultTemp
        return currentLevel.recipeManager
            .getAllRecipesFor(ModRecipes.MELTING_TYPE.get())
            .firstOrNull { it.matchesItemType(inputStack) }
            ?.minTemperature ?: defaultTemp
    }

    private fun hasMatchingRecipe(level: Level, stack: ItemStack): Boolean {
        if (stack.isEmpty) return false
        return level.recipeManager
            .getAllRecipesFor(ModRecipes.MELTING_TYPE.get())
            .any { it.matchesItemType(stack) }
    }

    private fun findRecipe(level: Level, stack: ItemStack): MeltingRecipe? {
        if (stack.isEmpty) return null
        return level.recipeManager
            .getAllRecipesFor(ModRecipes.MELTING_TYPE.get())
            .firstOrNull { it.matches(stack) }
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
