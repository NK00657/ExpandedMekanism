package io.github.nk00657.expandedmekanism.common.tile.machine

// ADDED: JSONレシピ読み込み対応のためレシピクラスとModRecipesをインポート
import io.github.nk00657.expandedmekanism.common.recipe.DistillationRecipe
import io.github.nk00657.expandedmekanism.common.tile.component.HeatMachineDelegate
import io.github.nk00657.expandedmekanism.common.tile.component.IExpandedHeatMachine
import io.github.nk00657.expandedmekanism.registry.ModBlocks
// MODIFIED: ハードコードされた流体・アイテム直接参照を廃止し、ModRecipes経由のレシピ参照へ移行
import io.github.nk00657.expandedmekanism.registry.ModRecipes
import mekanism.api.*
import mekanism.common.capabilities.fluid.BasicFluidTank
import mekanism.common.capabilities.heat.BasicHeatCapacitor
import mekanism.common.capabilities.heat.CachedAmbientTemperature
import mekanism.common.capabilities.holder.fluid.FluidTankHelper
import mekanism.common.capabilities.holder.fluid.IFluidTankHolder
import mekanism.common.capabilities.holder.heat.IHeatCapacitorHolder
import mekanism.common.capabilities.holder.slot.IInventorySlotHolder
import mekanism.common.capabilities.holder.slot.InventorySlotHelper
import mekanism.common.inventory.container.MekanismContainer
import mekanism.common.inventory.container.sync.SyncableBoolean
import mekanism.common.inventory.slot.BasicInventorySlot
import mekanism.common.inventory.slot.OutputInventorySlot
import mekanism.common.lib.transmitter.TransmissionType
import mekanism.common.tile.component.TileComponentConfig
import mekanism.common.tile.component.TileComponentEjector
import mekanism.common.tile.prefab.TileEntityConfigurableMachine
import mekanism.common.util.MekanismUtils
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.state.BlockState
import net.minecraftforge.common.capabilities.ForgeCapabilities
import net.minecraftforge.fluids.FluidStack
import net.minecraftforge.fluids.capability.IFluidHandler

/**
 * 熱駆動式の蒸留塔コントローラーBlockEntity。
 * 600K以上で原油を6種の液体へ分留し、700K以上では熱分解により石油コークスを生成する。
 */
class DistillationControllerBlockEntity(
    pos: BlockPos,
    state: BlockState,
) : TileEntityConfigurableMachine(ModBlocks.DISTILLATION_CONTROLLER, pos, state), IExpandedHeatMachine by HeatMachineDelegate() {

    var isFormed: Boolean = false
        private set

    lateinit var outputSlot: BasicInventorySlot
        private set

    private var structureCheckTimer: Int = 0

    private var speedMultiplier: Int = 1

    lateinit var heatCapacitor: BasicHeatCapacitor
        private set
    lateinit var inputTank: BasicFluidTank
        private set
    lateinit var asphaltTank: BasicFluidTank
        private set
    lateinit var heavyOilTank: BasicFluidTank
        private set
    lateinit var lightOilTank: BasicFluidTank
        private set
    lateinit var keroseneTank: BasicFluidTank
        private set
    lateinit var naphthaTank: BasicFluidTank
        private set
    lateinit var gasolineTank: BasicFluidTank
        private set

    private val outputTanksByLevel: List<BasicFluidTank> by lazy {
        listOf(asphaltTank, heavyOilTank, lightOilTank, keroseneTank, naphthaTank, gasolineTank)
    }

    init {

        attachHeatComponent(this)
        configComponent = TileComponentConfig(this, TransmissionType.FLUID, TransmissionType.ITEM)
        configComponent.setupInputConfig(TransmissionType.FLUID, inputTank)
        configComponent.setupOutputConfig(TransmissionType.ITEM, outputSlot, RelativeSide.BOTTOM)

        ejectorComponent = TileComponentEjector(this)
        ejectorComponent.setOutputData(configComponent, TransmissionType.ITEM)
    }

    override fun getInitialInventory(listener: IContentsListener?): IInventorySlotHolder? {
        val builder = InventorySlotHelper.forSideWithConfig(this::getDirection, this::getConfig)
        val slotXPosition = 150
        val slotYPosition = 55

        outputSlot = OutputInventorySlot.at(
            listener,
            slotXPosition,
            slotYPosition
        )
        builder.addSlot(outputSlot)

        return builder.build()
    }

    override fun getInitialHeatCapacitors(
        listener: IContentsListener?,
        ambientTemperature: CachedAmbientTemperature?
    ): IHeatCapacitorHolder? {
        return HeatMachineDelegate.createSingleCapacitorHolder(
            directionSupplier = this::getDirection,
            heatCapacity = 10.0,
            inverseConduction = 5.0,
            inverseInsulation = 10.0,
            ambientTemperature = ambientTemperature,
            listener = listener
        ) { createdCapacitor ->
            heatCapacitor = createdCapacitor
        }
    }

    override fun getInitialFluidTanks(listener: IContentsListener?): IFluidTankHolder? {
        val builder = FluidTankHelper.forSideWithConfig(this::getDirection, this::getConfig)

        val inputCapacity = 20_000
        val outputCapacity = 20_000

        // MODIFIED: 受け入れ可能な流体をハードコードせず、登録済み蒸留レシピの入力条件から判定する
        inputTank = BasicFluidTank.input(
            inputCapacity,
            { stack ->
                // ワールドロード直後はlevelがnullになり得るため、その場合はNBT復元を妨げないよう許可する
                val currentLevel = level ?: return@input true
                hasMatchingRecipe(currentLevel, stack)
            },
            listener
        )
        asphaltTank = BasicFluidTank.output(outputCapacity, listener)
        heavyOilTank = BasicFluidTank.output(outputCapacity, listener)
        lightOilTank = BasicFluidTank.output(outputCapacity, listener)
        keroseneTank = BasicFluidTank.output(outputCapacity, listener)
        naphthaTank = BasicFluidTank.output(outputCapacity, listener)
        gasolineTank = BasicFluidTank.output(outputCapacity, listener)

        builder.addTank(inputTank)
        builder.addTank(asphaltTank)
        builder.addTank(heavyOilTank)
        builder.addTank(lightOilTank)
        builder.addTank(keroseneTank)
        builder.addTank(naphthaTank)
        builder.addTank(gasolineTank)

        return builder.build()
    }

    override fun recalculateUpgrades(upgrade: Upgrade) {
        super.recalculateUpgrades(upgrade)
        if (upgrade == Upgrade.SPEED) {
            // 1: ベース倍率にスピードアップグレードの枚数を加算
            speedMultiplier = 1 + upgradeComponent.getUpgrades(Upgrade.SPEED)
        }
    }

    override fun onUpdateServer() {
        super.onUpdateServer()
        val currentLevel = level ?: return

        tickHeat(this)

        val checkInterval = 20
        if (structureCheckTimer++ >= checkInterval) {
            structureCheckTimer = 0
            isFormed = checkTowerStructure(currentLevel)
        }
        if (!isFormed) {
            active = false
            return
        }
        if (MekanismUtils.canFunction(this)) {
            processDistillation()
        } else {
            active = false
        }
        ejectFluidsPerLevel(currentLevel)
    }

    // MODIFIED: ハードコードされていた分留・コークス生成ロジックをRecipeManagerのJSONレシピ駆動へ変更
    private fun processDistillation() {
        val currentLevel = level ?: return
        val fluidStack = inputTank.fluid
        if (fluidStack.isEmpty) {
            active = false
            return
        }

        // 現在の入力流体と温度帯に一致するレシピを検索（高温しきい値側を優先）
        val recipe = findRecipe(currentLevel, fluidStack, heatCapacitor.temperature)
        if (recipe == null) {
            active = false
            return
        }

        val baseInputAmount = recipe.input.getNeededAmount(fluidStack).toInt()
        val inputNeeded = baseInputAmount * speedMultiplier
        if (baseInputAmount <= 0 || inputTank.fluidAmount < inputNeeded) {
            active = false
            return
        }

        // 各段への出力流体スタックを組み立て、全タンクに空きがあるか事前シミュレーションする
        val scaledFluidOutputs = mutableListOf<Pair<BasicFluidTank, FluidStack>>()
        for ((index, fluidOutput) in recipe.fluidOutputs.withIndex()) {
            if (fluidOutput.isEmpty) continue
            if (index >= outputTanksByLevel.size) {
                active = false
                return
            }
            val targetTank = outputTanksByLevel[index]
            val scaledFluid = FluidStack(fluidOutput, fluidOutput.amount * speedMultiplier)
            val remainder = targetTank.insert(scaledFluid, Action.SIMULATE, AutomationType.INTERNAL)
            if (!remainder.isEmpty) {
                active = false
                return
            }
            scaledFluidOutputs.add(targetTank to scaledFluid)
        }

        // アイテム出力がある場合は、出力スロットへ全量挿入できるか事前シミュレーションする
        val scaledItemOutput = if (!recipe.itemOutput.isEmpty) {
            val resultStack = recipe.itemOutput.copy().apply {
                count = recipe.itemOutput.count * speedMultiplier
            }
            val remainder = outputSlot.insertItem(resultStack, Action.SIMULATE, AutomationType.INTERNAL)
            if (!remainder.isEmpty) {
                active = false
                return
            }
            resultStack
        } else {
            ItemStack.EMPTY
        }

        // 入力の消費と全出力の生成を実行
        inputTank.extract(inputNeeded, Action.EXECUTE, AutomationType.INTERNAL)
        if (recipe.heatConsumption != 0.0) {
            heatCapacitor.handleHeat(-recipe.heatConsumption * speedMultiplier)
        }
        for ((targetTank, scaledFluid) in scaledFluidOutputs) {
            targetTank.insert(scaledFluid, Action.EXECUTE, AutomationType.INTERNAL)
        }
        if (!scaledItemOutput.isEmpty) {
            outputSlot.insertItem(scaledItemOutput, Action.EXECUTE, AutomationType.INTERNAL)
        }

        active = true
    }

    // ADDED: 温度に関係なく、入力タンクへ搬入可能な流体（いずれかの蒸留レシピに一致する流体）かを判定する
    private fun hasMatchingRecipe(level: Level, fluidStack: FluidStack): Boolean {
        if (fluidStack.isEmpty) return false
        return level.recipeManager
            .getAllRecipesFor(ModRecipes.DISTILLATION_TYPE.get())
            .any { recipe -> recipe.matchesFluidType(fluidStack) }
    }

    // ADDED: 現在の入力流体と温度条件に一致するレシピを取得する（境界が重なる場合はより高いminTemperatureを優先）
    private fun findRecipe(level: Level, fluidStack: FluidStack, temperature: Double): DistillationRecipe? {
        if (fluidStack.isEmpty) return null
        return level.recipeManager
            .getAllRecipesFor(ModRecipes.DISTILLATION_TYPE.get())
            .filter { recipe -> recipe.matchesFluidType(fluidStack) && recipe.matchesTemperature(temperature) }
            .maxByOrNull { recipe -> recipe.minTemperature }
    }

    private fun checkTowerStructure(level: Level): Boolean {
        val requireHeight = 6
        for (offsetY in 1..requireHeight) {
            val checkPos = worldPosition.above(offsetY)
            if (!level.getBlockState(checkPos).`is`(ModBlocks.WELL_CASING.block)) {
                return false
            }
        }
        return true
    }

    private fun ejectFluidsPerLevel(level: Level) {
        // 256: 各段から1tickあたりに搬出する最大流量 (256 mB/t)
        val maxEjectRate = 256 * speedMultiplier

        for ((index, tank) in outputTanksByLevel.withIndex()) {
            if (tank.isEmpty) continue

            val levelPos = worldPosition.above(index + 1)

            for (side in Direction.Plane.HORIZONTAL) {
                if (tank.isEmpty) break
                val neighborTile = level.getBlockEntity(levelPos.relative(side)) ?: continue

                neighborTile.getCapability(ForgeCapabilities.FLUID_HANDLER, side.opposite).ifPresent { target ->
                    val toDrain = tank.extract(maxEjectRate, Action.SIMULATE, AutomationType.INTERNAL)
                    if (!toDrain.isEmpty) {
                        val filled = target.fill(toDrain, IFluidHandler.FluidAction.EXECUTE)
                        if (filled > 0) {
                            tank.extract(filled, Action.EXECUTE, AutomationType.INTERNAL)
                        }
                    }
                }
            }
        }
    }

    override fun addContainerTrackers(container: MekanismContainer) {
        super.addContainerTrackers(container)
        container.track(SyncableBoolean.create({ isFormed }, { isFormed = it }))
    }
}