package io.github.nk00657.expandedmekanism.common.tile.machine

import io.github.nk00657.expandedmekanism.common.recipe.ThermalCrackingRecipe
import io.github.nk00657.expandedmekanism.common.tile.component.HeatMachineDelegate
import io.github.nk00657.expandedmekanism.common.tile.component.IExpandedHeatMachine
import io.github.nk00657.expandedmekanism.registry.ModBlocks
import io.github.nk00657.expandedmekanism.registry.ModFluids
import io.github.nk00657.expandedmekanism.registry.ModGases
import io.github.nk00657.expandedmekanism.registry.ModRecipes
import mekanism.api.*
import mekanism.api.chemical.ChemicalTankBuilder
import mekanism.api.chemical.gas.Gas
import mekanism.api.chemical.gas.GasStack
import mekanism.api.chemical.gas.IGasTank
import mekanism.common.capabilities.fluid.BasicFluidTank
import mekanism.common.capabilities.heat.BasicHeatCapacitor
import mekanism.common.capabilities.heat.CachedAmbientTemperature
import mekanism.common.capabilities.holder.chemical.ChemicalTankHelper
import mekanism.common.capabilities.holder.chemical.IChemicalTankHolder
import mekanism.common.capabilities.holder.fluid.FluidTankHelper
import mekanism.common.capabilities.holder.fluid.IFluidTankHolder
import mekanism.common.capabilities.holder.heat.IHeatCapacitorHolder
import mekanism.common.lib.transmitter.TransmissionType
import mekanism.common.tile.component.TileComponentConfig
import mekanism.common.tile.component.TileComponentEjector
import mekanism.common.tile.component.config.DataType
import mekanism.common.tile.component.config.slot.ChemicalSlotInfo.GasSlotInfo
import mekanism.common.tile.prefab.TileEntityConfigurableMachine
import mekanism.common.util.MekanismUtils
import net.minecraft.core.BlockPos
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.material.Fluid
import net.minecraftforge.fluids.FluidStack
import kotlin.math.pow

/**
 * 熱分解クラッカーの内部レシピ定義用データクラス。
 *
 * @property minTemperature 分解反応が開始する最低温度(K)
 * @property fluidInputAmount 1回の処理で消費する液体量(mB)
 * @property outputGas1 出力タンク1（左）へ生成されるガス
 * @property outputAmount1 出力ガス1の生成量(mB)
 * @property outputGas2 出力タンク2（右）へ生成されるガス
 * @property outputAmount2 出力ガス2の生成量(mB)
 * @property heatConsumption 吸熱反応によって1回の処理で消費する熱量
 */
data class CrackingRecipe(
    val minTemperature: Double,
    val fluidInputAmount: Int,
    val outputGas1: Gas,
    val outputAmount1: Long,
    val outputGas2: Gas,
    val outputAmount2: Long,
    val heatConsumption: Double
)

/**
 * 熱分解クラッカー（Thermal Cracker）のTileEntityクラス。
 * ナフサ・軽油・重油を高温で熱分解し、2種類の可燃性炭化水素ガスへ変換して左右の面から自動搬出する。
 */
class ThermalCrackerBlockEntity(
    pos: BlockPos,
    state: BlockState
) : TileEntityConfigurableMachine(ModBlocks.THERMAL_CRACKER, pos, state),
    IExpandedHeatMachine by HeatMachineDelegate() {

    private var speedMultiplier: Int = 1

    lateinit var heatCapacitor: BasicHeatCapacitor
        private set

    lateinit var inputTank: BasicFluidTank
        private set

    lateinit var leftGasTank: IGasTank
        private set
    lateinit var rightGasTank: IGasTank
        private set

    init {
        attachHeatComponent(this)
        configComponent = TileComponentConfig(this, TransmissionType.FLUID, TransmissionType.GAS)
        configComponent.setupInputConfig(TransmissionType.FLUID, inputTank)

        val gasConfig = configComponent.getConfig(TransmissionType.GAS)
        if (gasConfig != null) {
            gasConfig.addSlotInfo(DataType.OUTPUT_1, GasSlotInfo(false, true, leftGasTank))
            gasConfig.addSlotInfo(DataType.OUTPUT_2, GasSlotInfo(false, true, rightGasTank))
            gasConfig.setDataType(DataType.OUTPUT_1, RelativeSide.LEFT)
            gasConfig.setDataType(DataType.OUTPUT_2, RelativeSide.RIGHT)
            gasConfig.isEjecting = true
        }

        ejectorComponent = TileComponentEjector(this)
        ejectorComponent.setOutputData(configComponent, TransmissionType.GAS)
    }

    override fun getInitialHeatCapacitors(
        listener: IContentsListener?,
        ambientTemperature: CachedAmbientTemperature?
    ): IHeatCapacitorHolder {
        return HeatMachineDelegate.createSingleCapacitorHolder(
            directionSupplier = this::getDirection,
            heatCapacity = 20.0,
            inverseConduction = 5.0,
            inverseInsulation = 15.0,
            ambientTemperature = ambientTemperature,
            listener = listener
        ) { created ->
            heatCapacitor = created
        }
    }

    override fun getInitialFluidTanks(listener: IContentsListener?): IFluidTankHolder {
        val builder = FluidTankHelper.forSideWithConfig(this::getDirection, this::getConfig)
        val inputCapacity = 16_000
        inputTank = BasicFluidTank.input(
            inputCapacity,
            { stack ->
                val currentLevel = level ?: return@input true
                findRecipe(currentLevel, stack) != null
            },
            listener
        )
        builder.addTank(inputTank)
        return builder.build()
    }

    override fun getInitialGasTanks(listener: IContentsListener): IChemicalTankHolder<Gas, GasStack, IGasTank> {
        val builder = ChemicalTankHelper.forSideGasWithConfig(this::getDirection, this::getConfig)
        val gasTankCapacity = 10_000L
        leftGasTank = ChemicalTankBuilder.GAS.output(gasTankCapacity, listener)
        rightGasTank = ChemicalTankBuilder.GAS.output(gasTankCapacity, listener)

        builder.addTank(leftGasTank)
        builder.addTank(rightGasTank)
        return builder.build()
    }

    override fun recalculateUpgrades(upgrade: Upgrade) {
        super.recalculateUpgrades(upgrade)
        if (upgrade == Upgrade.SPEED) {
            speedMultiplier = 2.0.pow(upgradeComponent.getUpgrades(Upgrade.SPEED).toDouble()).toInt()
        }
    }

    override fun onUpdateServer() {
        super.onUpdateServer()

        tickHeat(this)

        if (MekanismUtils.canFunction(this)) {
            processCracking()
        } else {
            active = false
        }
    }

    private fun processCracking() {
        val currentLevel = level ?: return
        val fluidStack = inputTank.fluid
        if (fluidStack.isEmpty) {
            active = false
            return
        }

        val recipe = findRecipe(currentLevel, fluidStack)
        if (recipe == null) {
            active = false
            return
        }

        if (heatCapacitor.temperature < recipe.minTemperature) {
            active = false
            return
        }

        val baseInputAmount = recipe.input.getNeededAmount(fluidStack).toInt()
        val inputNeeded = baseInputAmount * speedMultiplier
        if (baseInputAmount <= 0 || inputTank.fluidAmount < inputNeeded) {
            active = false
            return
        }

        val gasOut1 = GasStack(recipe.leftGasOutput, recipe.leftGasOutput.amount * speedMultiplier)
        val gasOut2 = GasStack(recipe.rightGasOutput, recipe.rightGasOutput.amount * speedMultiplier)

        val rem1 = leftGasTank.insert(gasOut1, Action.SIMULATE, AutomationType.INTERNAL)
        val rem2 = rightGasTank.insert(gasOut2, Action.SIMULATE, AutomationType.INTERNAL)

        if (rem1.isEmpty && rem2.isEmpty) {
            inputTank.extract(inputNeeded, Action.EXECUTE, AutomationType.INTERNAL)
            heatCapacitor.handleHeat(-recipe.heatConsumption * speedMultiplier)
            leftGasTank.insert(gasOut1, Action.EXECUTE, AutomationType.INTERNAL)
            rightGasTank.insert(gasOut2, Action.EXECUTE, AutomationType.INTERNAL)
            active = true
        } else {
            active = false
        }
    }

    fun getRequiredTemperature(): Double {
        // 800.0: 入力が空または該当レシピがないときのデフォルト最低温度(K)
        val defaultMinTemp = 800.0
        val currentLevel = level ?: return defaultMinTemp
        if (inputTank.isEmpty) return defaultMinTemp
        return findRecipe(currentLevel, inputTank.fluid)?.minTemperature ?: defaultMinTemp
    }

    private fun findRecipe(level: Level, fluidStack: FluidStack): ThermalCrackingRecipe? {
        if (fluidStack.isEmpty) return null
        return level.recipeManager
            .getAllRecipesFor(ModRecipes.THERMAL_CRACKING_TYPE.get())
            .firstOrNull { recipe -> recipe.matchesFluidType(fluidStack) }
    }
}