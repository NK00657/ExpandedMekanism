package io.github.nk00657.expandedmekanism.client.jei.category

import io.github.nk00657.expandedmekanism.ExpandedMekanism
import io.github.nk00657.expandedmekanism.common.ExpandedLang
import io.github.nk00657.expandedmekanism.common.recipe.HighTempElectrolysisRecipe
import io.github.nk00657.expandedmekanism.registry.ModBlocks
import mekanism.api.math.FloatingLong
import mekanism.client.gui.element.bar.GuiVerticalPowerBar
import mekanism.client.gui.element.gauge.GaugeType
import mekanism.client.gui.element.gauge.GuiFluidGauge
import mekanism.client.gui.element.gauge.GuiGasGauge
import mekanism.client.gui.element.gauge.GuiGauge
import mekanism.client.gui.element.progress.ProgressType
import mekanism.client.gui.element.slot.GuiSlot
import mekanism.client.gui.element.slot.SlotType
import mekanism.common.block.attribute.Attribute
import mekanism.common.block.attribute.AttributeEnergy
import mekanism.common.tile.component.config.DataType
import mekanism.common.util.MekanismUtils
import mekanism.common.util.UnitDisplayUtils.TemperatureUnit
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder
import mezz.jei.api.gui.ingredient.IRecipeSlotsView
import mezz.jei.api.helpers.IGuiHelper
import mezz.jei.api.recipe.IFocusGroup
import mezz.jei.api.recipe.RecipeIngredientRole
import mezz.jei.api.recipe.RecipeType
import net.minecraft.client.gui.GuiGraphics
import kotlin.math.roundToInt

/**
 * 高温電解槽（High-Temperature Electrolyzer）のJEIレシピカテゴリ。
 * 主アイテム最大2枠・触媒1枠・入力流体/ガス・出力アイテム/流体/ガス・電力バー・
 * 必要温度・消費電力・所要時間・触媒消費率を表示する。
 */
class HighTempElectrolysisRecipeCategory(
    guiHelper: IGuiHelper
) : BaseExpandedRecipeCategory<HighTempElectrolysisRecipe>(
    guiHelper = guiHelper,
    recipeType = RECIPE_TYPE,
    title = ModBlocks.HIGH_TEMP_ELECTROLYZER.textComponent,
    iconItem = ModBlocks.HIGH_TEMP_ELECTROLYZER,
    width = WIDTH,
    height = HEIGHT
) {
    companion object {
        val RECIPE_TYPE: RecipeType<HighTempElectrolysisRecipe> =
            RecipeType.create(ExpandedMekanism.MOD_ID, "high_temp_electrolysis", HighTempElectrolysisRecipe::class.java)

        // 176x110: 入出力スロット・2段小型ゲージ・電力バー＋下部最大4行テキストが収まるサイズ
        private const val WIDTH = 176
        private const val HEIGHT = 110

        private const val INPUT_GAUGE_X = 6
        private const val FLUID_GAUGE_Y = 4
        private const val GAS_GAUGE_Y = 36

        private const val INPUT_SLOT_X = 28
        private val MAIN_INPUT_SLOT_YS = intArrayOf(5, 24)
        private const val CATALYST_SLOT_Y = 45

        private const val PROGRESS_X = 58
        private const val PROGRESS_Y = 28

        private const val OUTPUT_SLOT_X = 98
        private const val OUTPUT_SLOT_Y = 23

        private const val OUTPUT_GAUGE_X = 122

        private const val POWER_BAR_X = 156
        private const val POWER_BAR_Y = 6

        private const val TEXT_X = 6
        private const val TEMP_TEXT_Y = 70
        private const val DURATION_TEXT_Y = 80
        private const val ENERGY_TEXT_Y = 90
        private const val CATALYST_TEXT_Y = 100
        private const val TICKS_PER_SECOND = 20.0

        private const val INPUT_FLUID_SLOT_NAME = "inputFluid"
        private const val INPUT_GAS_SLOT_NAME = "inputGas"
        private const val OUTPUT_FLUID_SLOT_NAME = "outputFluid"
        private const val OUTPUT_GAS_SLOT_NAME = "outputGas"
    }

    private val inputFluidGauge: GuiGauge<*> =
        addElement(GuiFluidGauge.getDummy(GaugeType.SMALL.with(DataType.INPUT), this, INPUT_GAUGE_X, FLUID_GAUGE_Y))

    private val inputGasGauge: GuiGauge<*> =
        addElement(GuiGasGauge.getDummy(GaugeType.SMALL.with(DataType.INPUT), this, INPUT_GAUGE_X, GAS_GAUGE_Y))

    private val mainInputSlots: List<GuiSlot> = MAIN_INPUT_SLOT_YS.map { y ->
        addSlot(SlotType.INPUT, INPUT_SLOT_X, y)
    }

    private val catalystSlot: GuiSlot = addSlot(SlotType.EXTRA, INPUT_SLOT_X, CATALYST_SLOT_Y)

    private val outputSlot: GuiSlot = addSlot(SlotType.OUTPUT, OUTPUT_SLOT_X, OUTPUT_SLOT_Y)

    private val outputFluidGauge: GuiGauge<*> =
        addElement(GuiFluidGauge.getDummy(GaugeType.SMALL.with(DataType.OUTPUT), this, OUTPUT_GAUGE_X, FLUID_GAUGE_Y))

    private val outputGasGauge: GuiGauge<*> =
        addElement(GuiGasGauge.getDummy(GaugeType.SMALL.with(DataType.OUTPUT), this, OUTPUT_GAUGE_X, GAS_GAUGE_Y))

    init {
        addSimpleProgress(ProgressType.RIGHT, PROGRESS_X, PROGRESS_Y)
        addElement(GuiVerticalPowerBar(this, FULL_BAR, POWER_BAR_X, POWER_BAR_Y))
    }

    override fun setRecipe(builder: IRecipeLayoutBuilder, recipe: HighTempElectrolysisRecipe, focusGroup: IFocusGroup) {
        for (i in mainInputSlots.indices) {
            val ingredient = recipe.itemInputs.getOrNull(i)
            if (ingredient != null) {
                initItem(builder, RecipeIngredientRole.INPUT, mainInputSlots[i], ingredient.representations)
            }
        }
        recipe.catalystInput?.let { catalyst ->
            initItem(builder, RecipeIngredientRole.INPUT, catalystSlot, catalyst.representations)
        }
        recipe.fluidInput?.let { fluidIng ->
            initFluid(builder, RecipeIngredientRole.INPUT, inputFluidGauge, fluidIng.representations)
                .setSlotName(INPUT_FLUID_SLOT_NAME)
        }
        recipe.gasInput?.let { gasIng ->
            initGas(builder, RecipeIngredientRole.INPUT, inputGasGauge, gasIng.representations)
                .setSlotName(INPUT_GAS_SLOT_NAME)
        }

        if (!recipe.itemOutput.isEmpty) {
            initItem(builder, RecipeIngredientRole.OUTPUT, outputSlot, listOf(recipe.itemOutput))
        }
        if (!recipe.fluidOutput.isEmpty) {
            initFluid(builder, RecipeIngredientRole.OUTPUT, outputFluidGauge, listOf(recipe.fluidOutput))
                .setSlotName(OUTPUT_FLUID_SLOT_NAME)
        }
        if (!recipe.gasOutput.isEmpty) {
            initGas(builder, RecipeIngredientRole.OUTPUT, outputGasGauge, listOf(recipe.gasOutput))
                .setSlotName(OUTPUT_GAS_SLOT_NAME)
        }
    }

    override fun renderElements(
        recipe: HighTempElectrolysisRecipe,
        recipeSlotsView: IRecipeSlotsView,
        guiGraphics: GuiGraphics,
        mouseX: Int,
        mouseY: Int
    ) {
        super.renderElements(recipe, recipeSlotsView, guiGraphics, mouseX, mouseY)
        if (recipeSlotsView.findSlotByName(INPUT_FLUID_SLOT_NAME).isEmpty) {
            inputFluidGauge.drawBarOverlay(guiGraphics)
        }
        if (recipeSlotsView.findSlotByName(INPUT_GAS_SLOT_NAME).isEmpty) {
            inputGasGauge.drawBarOverlay(guiGraphics)
        }
        if (recipeSlotsView.findSlotByName(OUTPUT_FLUID_SLOT_NAME).isEmpty) {
            outputFluidGauge.drawBarOverlay(guiGraphics)
        }
        if (recipeSlotsView.findSlotByName(OUTPUT_GAS_SLOT_NAME).isEmpty) {
            outputGasGauge.drawBarOverlay(guiGraphics)
        }
    }

    override fun drawExtraInfo(
        recipe: HighTempElectrolysisRecipe,
        recipeSlotsView: IRecipeSlotsView,
        guiGraphics: GuiGraphics
    ) {
        val minTempText = MekanismUtils.getTemperatureDisplay(recipe.minTemperature, TemperatureUnit.KELVIN, true)
        guiGraphics.drawString(
            font,
            ExpandedLang.JEI_TEMPERATURE_MIN.translate(minTempText),
            TEXT_X,
            TEMP_TEXT_Y,
            TEXT_COLOR_DARK,
            false
        )

        val secondsText = String.format("%.1f", recipe.duration / TICKS_PER_SECOND)
        guiGraphics.drawString(
            font,
            ExpandedLang.JEI_DURATION.translate(recipe.duration, secondsText),
            TEXT_X,
            DURATION_TEXT_Y,
            TEXT_COLOR_DARK,
            false
        )

        val baseEnergyPerTick = Attribute.get(ModBlocks.HIGH_TEMP_ELECTROLYZER.block, AttributeEnergy::class.java)?.usage
            ?: FloatingLong.ZERO
        val energyPerTick = baseEnergyPerTick.multiply(recipe.energyMultiplier)
        val totalEnergy = energyPerTick.multiply(recipe.duration.toLong())
        guiGraphics.drawString(
            font,
            ExpandedLang.JEI_ENERGY_USAGE.translate(
                MekanismUtils.getEnergyDisplayShort(energyPerTick),
                MekanismUtils.getEnergyDisplayShort(totalEnergy)
            ),
            TEXT_X,
            ENERGY_TEXT_Y,
            TEXT_COLOR_DARK,
            false
        )

        if (recipe.catalystInput != null) {
            val catalystComponent = if (recipe.catalystConsumeChance <= 0.0) {
                ExpandedLang.JEI_CATALYST_NO_CONSUME.translate()
            } else {
                val percent = (recipe.catalystConsumeChance * 100.0).roundToInt()
                ExpandedLang.JEI_CATALYST_CHANCE.translate(percent)
            }
            guiGraphics.drawString(
                font,
                catalystComponent,
                TEXT_X,
                CATALYST_TEXT_Y,
                TEXT_COLOR_DARK,
                false
            )
        }
    }
}
