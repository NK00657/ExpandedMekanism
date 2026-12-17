package io.github.nk00657.expandedmekanism.common.tile.machine

import io.github.nk00657.expandedmekanism.common.recipe.ChlorinationRecipe
import io.github.nk00657.expandedmekanism.common.tile.component.HeatMachineDelegate
import io.github.nk00657.expandedmekanism.common.tile.component.IExpandedHeatMachine
import io.github.nk00657.expandedmekanism.common.tile.component.UnstableGasHandler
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
import mekanism.common.capabilities.heat.BasicHeatCapacitor
import mekanism.common.capabilities.heat.CachedAmbientTemperature
import mekanism.common.capabilities.holder.chemical.ChemicalTankHelper
import mekanism.common.capabilities.holder.chemical.IChemicalTankHolder
import mekanism.common.capabilities.holder.heat.IHeatCapacitorHolder
import mekanism.common.capabilities.holder.slot.IInventorySlotHolder
import mekanism.common.capabilities.holder.slot.InventorySlotHelper
import mekanism.common.inventory.container.MekanismContainer
import mekanism.common.inventory.container.sync.SyncableInt
import mekanism.common.inventory.slot.InputInventorySlot
import mekanism.common.lib.transmitter.TransmissionType
import mekanism.common.tile.component.TileComponentConfig
import mekanism.common.tile.component.TileComponentEjector
import mekanism.common.tile.component.config.DataType
import mekanism.common.tile.component.config.slot.ChemicalSlotInfo.GasSlotInfo
import mekanism.common.tile.component.config.slot.InventorySlotInfo
import mekanism.common.tile.prefab.TileEntityConfigurableMachine
import mekanism.common.util.MekanismUtils
import net.minecraft.core.BlockPos
import net.minecraft.nbt.CompoundTag
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.state.BlockState

/**
 * 塩化反応炉（Chlorination Reactor）のBlockEntity。
 * 鉱石/粉と炭素源を高温下で塩素ガスと反応させ、不安定ガスである粗四塩化チタンガスと副生ガスを生成する。
 * 出力ガスタンクに対して毎Tick UnstableGasHandler.tickDecay を適用する。
 */
class ChlorinationReactorBlockEntity(
    pos: BlockPos,
    state: BlockState
) : TileEntityConfigurableMachine(ModBlocks.CHLORINATION_REACTOR, pos, state),
    IExpandedHeatMachine by HeatMachineDelegate() {

    companion object {
        // 60: 基本反応時間(tick = 3秒 @ 20TPS)
        const val BASE_TICKS_REQUIRED = 60

        // 10_000: 入出力ガスタンクの最大容量(mB)
        private const val GAS_TANK_CAPACITY = 10_000L

        // 30, 17 / 30, 53: 主入力（鉱石・粉）および補助入力（炭素源）スロットのGUI座標(px)
        // MODIFIED: 出力側3タンク（主出力・副生・専用廃ガス）を収めるためX座標を左へ寄せる
        private const val MAIN_INPUT_SLOT_X = 30
        private const val MAIN_INPUT_SLOT_Y = 17
        private const val CARBON_INPUT_SLOT_X = 30
        private const val CARBON_INPUT_SLOT_Y = 53
    }

    var operatingTicks: Int = 0
        private set

    var ticksRequired: Int = BASE_TICKS_REQUIRED
        private set

    private var baseTicksRequired: Int = BASE_TICKS_REQUIRED

    lateinit var heatCapacitor: BasicHeatCapacitor
        private set

    lateinit var mainInputSlot: InputInventorySlot
        private set

    lateinit var carbonInputSlot: InputInventorySlot
        private set

    lateinit var inputGasTank: IGasTank
        private set

    lateinit var outputGasTank: IGasTank
        private set

    lateinit var byproductGasTank: IGasTank
        private set

    // ADDED: 不安定ガス減衰の副産物（塩化水素等）のみを受け入れる専用廃ガスタンク
    lateinit var decayWasteGasTank: IGasTank
        private set

    init {
        attachHeatComponent(this)
        configComponent = TileComponentConfig(this, TransmissionType.ITEM, TransmissionType.GAS)

        // アイテムは共通INPUT（両スロット対応）と個別INPUT_1 / INPUT_2の両方を設定し、面コンフィグの柔軟性を確保する
        val itemConfig = configComponent.getConfig(TransmissionType.ITEM)
        if (itemConfig != null) {
            itemConfig.addSlotInfo(DataType.INPUT, InventorySlotInfo(true, false, mainInputSlot, carbonInputSlot))
            itemConfig.addSlotInfo(DataType.INPUT_1, InventorySlotInfo(true, false, mainInputSlot))
            itemConfig.addSlotInfo(DataType.INPUT_2, InventorySlotInfo(true, false, carbonInputSlot))
            itemConfig.fill(DataType.INPUT)
            itemConfig.setCanEject(false)
        }

        val gasConfig = configComponent.getConfig(TransmissionType.GAS)
        if (gasConfig != null) {
            gasConfig.addSlotInfo(DataType.INPUT, GasSlotInfo(true, false, inputGasTank))
            gasConfig.addSlotInfo(DataType.OUTPUT_1, GasSlotInfo(false, true, outputGasTank))
            gasConfig.addSlotInfo(DataType.OUTPUT_2, GasSlotInfo(false, true, byproductGasTank))
            // ADDED: 専用廃ガスタンクは EXTRA（黄色）に割り当て、外部からは EXTRACT のみ許可（自動搬出は行わない）
            gasConfig.addSlotInfo(DataType.EXTRA, GasSlotInfo(false, true, decayWasteGasTank))
            gasConfig.fill(DataType.INPUT)
            gasConfig.setDataType(DataType.OUTPUT_1, RelativeSide.RIGHT)
            gasConfig.setDataType(DataType.OUTPUT_2, RelativeSide.LEFT)
            // 背面を専用廃ガスのデフォルト排気面に設定し、レシピ副生タンクと干渉せず引き抜けるようにする
            gasConfig.setDataType(DataType.EXTRA, RelativeSide.BACK)
            gasConfig.isEjecting = true
        }

        ejectorComponent = TileComponentEjector(this)
        ejectorComponent.setOutputData(configComponent, TransmissionType.GAS)
            // MODIFIED: 入力タンクに加え、EXTRA割り当ての専用廃ガスタンクも自動搬出対象から除外する
            .setCanTankEject { tank -> tank !== inputGasTank && tank !== decayWasteGasTank }
    }

    override fun getInitialHeatCapacitors(
        listener: IContentsListener?,
        ambientTemperature: CachedAmbientTemperature?
    ): IHeatCapacitorHolder {
        return HeatMachineDelegate.createSingleCapacitorHolder(
            directionSupplier = this::getDirection,
            // 20.0: 反応熱・吸熱の揺らぎを抑える熱容量, 5.0: 隣接熱伝導, 15.0: 断熱性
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
        mainInputSlot = InputInventorySlot.at(
            { stack ->
                val currentLevel = level ?: return@at true
                hasMatchingMainItem(currentLevel, stack)
            },
            listener,
            MAIN_INPUT_SLOT_X,
            MAIN_INPUT_SLOT_Y
        )
        carbonInputSlot = InputInventorySlot.at(
            { stack ->
                val currentLevel = level ?: return@at true
                hasMatchingExtraItem(currentLevel, stack)
            },
            listener,
            CARBON_INPUT_SLOT_X,
            CARBON_INPUT_SLOT_Y
        )
        builder.addSlot(mainInputSlot)
        builder.addSlot(carbonInputSlot)
        return builder.build()
    }

    override fun getInitialGasTanks(listener: IContentsListener): IChemicalTankHolder<Gas, GasStack, IGasTank> {
        val builder = ChemicalTankHelper.forSideGasWithConfig(this::getDirection, this::getConfig)
        inputGasTank = ChemicalTankBuilder.GAS.input(
            GAS_TANK_CAPACITY,
            { gas ->
                val currentLevel = level ?: return@input true
                hasMatchingGas(currentLevel, gas)
            },
            listener
        )
        outputGasTank = ChemicalTankBuilder.GAS.output(GAS_TANK_CAPACITY, listener)
        byproductGasTank = ChemicalTankBuilder.GAS.output(GAS_TANK_CAPACITY, listener)
        // ADDED: outputタンクは内部挿入(INTERNAL)のみ許可・外部からはEXTRACTのみ許可する設定になる
        decayWasteGasTank = ChemicalTankBuilder.GAS.output(GAS_TANK_CAPACITY, listener)

        builder.addTank(inputGasTank)
        builder.addTank(outputGasTank)
        builder.addTank(byproductGasTank)
        // 後方互換のため既存3タンクの後ろ（インデックス3）に追加する
        builder.addTank(decayWasteGasTank)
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

        // MODIFIED: 出力ガスタンク（粗四塩化チタン等）のみを走査対象とし、
        // 減衰副産物（塩化水素等）はレシピ副生タンクではなく専用廃ガスタンク(decayWasteGasTank)へ分離注入する。
        // 入力ガスタンク(inputGasTank)は材料保護のため走査対象から除外する。
        UnstableGasHandler.tickDecay(
            tile = this,
            sourceTanks = listOf(outputGasTank),
            decayByproductTank = decayWasteGasTank
        )

        if (MekanismUtils.canFunction(this)) {
            processChlorination()
        } else {
            active = false
        }
    }

    private fun processChlorination() {
        val currentLevel = level ?: return
        val mainStack = mainInputSlot.stack
        val extraStack = carbonInputSlot.stack
        val gasStack = inputGasTank.stack

        if (mainStack.isEmpty || extraStack.isEmpty || gasStack.isEmpty) {
            operatingTicks = 0
            active = false
            return
        }

        val recipe = findRecipe(currentLevel, mainStack, extraStack, gasStack)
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

        val mainNeeded = recipe.mainInput.getNeededAmount(mainStack).toInt()
        val extraNeeded = recipe.extraInput.getNeededAmount(extraStack).toInt()
        val gasNeeded = recipe.gasInput.getNeededAmount(gasStack)
        if (mainNeeded <= 0 || extraNeeded <= 0 || gasNeeded <= 0 ||
            mainStack.count < mainNeeded || extraStack.count < extraNeeded || inputGasTank.stored < gasNeeded
        ) {
            operatingTicks = 0
            active = false
            return
        }

        // 主出力ガス・副生ガスの両方が各出力タンクへ収まるか事前シミュレーションする
        val mainOut = recipe.mainGasOutput.copy()
        val mainRem = outputGasTank.insert(mainOut, Action.SIMULATE, AutomationType.INTERNAL)
        if (!mainRem.isEmpty) {
            active = false
            return
        }

        val byproductOut = recipe.byproductGasOutput.copy()
        if (!byproductOut.isEmpty) {
            val byproductRem = byproductGasTank.insert(byproductOut, Action.SIMULATE, AutomationType.INTERNAL)
            if (!byproductRem.isEmpty) {
                active = false
                return
            }
        }

        // 稼働中は所要時間に応じて吸熱消費を分配する
        if (recipe.heatConsumption != 0.0) {
            heatCapacitor.handleHeat(-(recipe.heatConsumption / ticksRequired.toDouble()))
        }
        operatingTicks++
        active = true

        if (operatingTicks >= ticksRequired) {
            operatingTicks = 0
            mainInputSlot.shrinkStack(mainNeeded, Action.EXECUTE)
            carbonInputSlot.shrinkStack(extraNeeded, Action.EXECUTE)
            inputGasTank.extract(gasNeeded, Action.EXECUTE, AutomationType.INTERNAL)
            outputGasTank.insert(mainOut, Action.EXECUTE, AutomationType.INTERNAL)
            if (!byproductOut.isEmpty) {
                byproductGasTank.insert(byproductOut, Action.EXECUTE, AutomationType.INTERNAL)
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
        val defaultTemp = ChlorinationRecipe.Serializer.DEFAULT_MIN_TEMPERATURE
        val currentLevel = level ?: return defaultTemp
        val mainStack = mainInputSlot.stack
        if (mainStack.isEmpty) return defaultTemp
        return currentLevel.recipeManager
            .getAllRecipesFor(ModRecipes.CHLORINATING_TYPE.get())
            .firstOrNull { it.matchesMainItemType(mainStack) }
            ?.minTemperature ?: defaultTemp
    }

    private fun hasMatchingMainItem(level: Level, stack: ItemStack): Boolean {
        if (stack.isEmpty) return false
        return level.recipeManager
            .getAllRecipesFor(ModRecipes.CHLORINATING_TYPE.get())
            .any { it.matchesMainItemType(stack) }
    }

    private fun hasMatchingExtraItem(level: Level, stack: ItemStack): Boolean {
        if (stack.isEmpty) return false
        return level.recipeManager
            .getAllRecipesFor(ModRecipes.CHLORINATING_TYPE.get())
            .any { it.matchesExtraItemType(stack) }
    }

    private fun hasMatchingGas(level: Level, gas: Gas): Boolean {
        if (gas.isEmptyType) return false
        return level.recipeManager
            .getAllRecipesFor(ModRecipes.CHLORINATING_TYPE.get())
            .any { it.matchesGasType(gas) }
    }

    private fun findRecipe(
        level: Level,
        mainStack: ItemStack,
        extraStack: ItemStack,
        gasStack: GasStack
    ): ChlorinationRecipe? {
        return level.recipeManager
            .getAllRecipesFor(ModRecipes.CHLORINATING_TYPE.get())
            .firstOrNull { it.matches(mainStack, extraStack, gasStack) }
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
