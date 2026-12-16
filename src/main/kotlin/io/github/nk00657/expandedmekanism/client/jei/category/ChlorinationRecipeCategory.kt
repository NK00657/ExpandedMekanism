package io.github.nk00657.expandedmekanism.client.jei.category

import io.github.nk00657.expandedmekanism.ExpandedMekanism
import io.github.nk00657.expandedmekanism.common.ExpandedLang
import io.github.nk00657.expandedmekanism.common.recipe.ChlorinationRecipe
import io.github.nk00657.expandedmekanism.registry.ModBlocks
import mekanism.client.gui.element.gauge.GaugeType
import mekanism.client.gui.element.gauge.GuiGasGauge
import mekanism.client.gui.element.gauge.GuiGauge
import mekanism.client.gui.element.progress.ProgressType
import mekanism.client.gui.element.slot.GuiSlot
import mekanism.client.gui.element.slot.SlotType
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

/**
 * 塩化反応炉（Chlorination Reactor）のJEIレシピカテゴリ。
 * 塩素ガス入力・2アイテム入力（鉱石/粉＋炭素源）・主生成ガスおよび副生ガス出力・必要温度/所要時間を表示する。
 */
class ChlorinationRecipeCategory(
    guiHelper: IGuiHelper
) : BaseExpandedRecipeCategory<ChlorinationRecipe>(
    guiHelper = guiHelper,
    recipeType = RECIPE_TYPE,
    title = ModBlocks.CHLORINATION_REACTOR.textComponent,
    iconItem = ModBlocks.CHLORINATION_REACTOR,
    width = WIDTH,
    height = HEIGHT
) {
    companion object {
        val RECIPE_TYPE: RecipeType<ChlorinationRecipe> =
            RecipeType.create(ExpandedMekanism.MOD_ID, "chlorinating", ChlorinationRecipe::class.java)

        // 166x88: 入力ガス1本 + アイテム2枠 + 矢印 + 出力ガス2本 + 下部2行テキストが収まるサイズ
        private const val WIDTH = 166
        private const val HEIGHT = 88

        private const val INPUT_GAS_X = 6
        private const val GAUGE_Y = 4
        private const val MAIN_INPUT_X = 28
        private const val MAIN_INPUT_Y = 8
        private const val EXTRA_INPUT_X = 28
        private const val EXTRA_INPUT_Y = 44
        private const val PROGRESS_X = 60
        private const val PROGRESS_Y = 30
        private const val OUTPUT_GAS_X = 114
        private const val BYPRODUCT_GAS_X = 138

        private const val TEXT_X = 6
        private const val TEMP_TEXT_Y = 68
        private const val DURATION_TEXT_Y = 78
        private const val TICKS_PER_SECOND = 20.0
        private const val BYPRODUCT_SLOT_NAME = "byproductGas"
    }

    private val inputGasGauge: GuiGauge<*> =
        addElement(GuiGasGauge.getDummy(GaugeType.STANDARD.with(DataType.INPUT), this, INPUT_GAS_X, GAUGE_Y))

    private val mainInputSlot: GuiSlot = addSlot(SlotType.INPUT, MAIN_INPUT_X, MAIN_INPUT_Y)
    private val extraInputSlot: GuiSlot = addSlot(SlotType.EXTRA, EXTRA_INPUT_X, EXTRA_INPUT_Y)

    private val outputGasGauge: GuiGauge<*> =
        addElement(GuiGasGauge.getDummy(GaugeType.STANDARD.with(DataType.OUTPUT_1), this, OUTPUT_GAS_X, GAUGE_Y))

    private val byproductGasGauge: GuiGauge<*> =
        addElement(GuiGasGauge.getDummy(GaugeType.STANDARD.with(DataType.OUTPUT_2), this, BYPRODUCT_GAS_X, GAUGE_Y))

    init {
        addSimpleProgress(ProgressType.RIGHT, PROGRESS_X, PROGRESS_Y)
    }

    override fun setRecipe(builder: IRecipeLayoutBuilder, recipe: ChlorinationRecipe, focusGroup: IFocusGroup) {
        initGas(builder, RecipeIngredientRole.INPUT, inputGasGauge, recipe.gasInput.representations)
        initItem(builder, RecipeIngredientRole.INPUT, mainInputSlot, recipe.mainInput.representations)
        initItem(builder, RecipeIngredientRole.INPUT, extraInputSlot, recipe.extraInput.representations)
        initGas(builder, RecipeIngredientRole.OUTPUT, outputGasGauge, listOf(recipe.mainGasOutput))
        if (!recipe.byproductGasOutput.isEmpty) {
            initGas(builder, RecipeIngredientRole.OUTPUT, byproductGasGauge, listOf(recipe.byproductGasOutput))
                .setSlotName(BYPRODUCT_SLOT_NAME)
        }
    }

    override fun renderElements(
        recipe: ChlorinationRecipe,
        recipeSlotsView: IRecipeSlotsView,
        guiGraphics: GuiGraphics,
        mouseX: Int,
        mouseY: Int
    ) {
        super.renderElements(recipe, recipeSlotsView, guiGraphics, mouseX, mouseY)
        if (recipeSlotsView.findSlotByName(BYPRODUCT_SLOT_NAME).isEmpty) {
            byproductGasGauge.drawBarOverlay(guiGraphics)
        }
    }

    override fun drawExtraInfo(recipe: ChlorinationRecipe, recipeSlotsView: IRecipeSlotsView, guiGraphics: GuiGraphics) {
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
    }
}
