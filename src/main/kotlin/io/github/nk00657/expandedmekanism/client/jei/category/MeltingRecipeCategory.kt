package io.github.nk00657.expandedmekanism.client.jei.category

import io.github.nk00657.expandedmekanism.ExpandedMekanism
import io.github.nk00657.expandedmekanism.common.ExpandedLang
import io.github.nk00657.expandedmekanism.common.recipe.MeltingRecipe
import io.github.nk00657.expandedmekanism.registry.ModBlocks
import mekanism.client.gui.element.gauge.GaugeType
import mekanism.client.gui.element.gauge.GuiFluidGauge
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
 * 溶融炉（Melting Furnace）のJEIレシピカテゴリ。
 * 入力アイテム・進行矢印・出力流体ゲージ・必要温度および所要時間を表示する。
 */
class MeltingRecipeCategory(
    guiHelper: IGuiHelper
) : BaseExpandedRecipeCategory<MeltingRecipe>(
    guiHelper = guiHelper,
    recipeType = RECIPE_TYPE,
    title = ModBlocks.MELTING_FURNACE.textComponent,
    iconItem = ModBlocks.MELTING_FURNACE,
    width = WIDTH,
    height = HEIGHT
) {
    companion object {
        val RECIPE_TYPE: RecipeType<MeltingRecipe> =
            RecipeType.create(ExpandedMekanism.MOD_ID, "melting", MeltingRecipe::class.java)

        // 144x88: 入力スロット + 矢印 + 出力流体ゲージ + 下部2行テキストが収まるサイズ
        private const val WIDTH = 144
        private const val HEIGHT = 88

        private const val INPUT_SLOT_X = 16
        private const val INPUT_SLOT_Y = 25
        private const val PROGRESS_X = 56
        private const val PROGRESS_Y = 30
        private const val OUTPUT_GAUGE_X = 110
        private const val GAUGE_Y = 4

        private const val TEXT_X = 6
        private const val TEMP_TEXT_Y = 68
        private const val DURATION_TEXT_Y = 78
        private const val TICKS_PER_SECOND = 20.0
    }

    private val inputSlot: GuiSlot = addSlot(SlotType.INPUT, INPUT_SLOT_X, INPUT_SLOT_Y)
    private val outputGauge: GuiGauge<*> =
        addElement(GuiFluidGauge.getDummy(GaugeType.STANDARD.with(DataType.OUTPUT), this, OUTPUT_GAUGE_X, GAUGE_Y))

    init {
        addSimpleProgress(ProgressType.RIGHT, PROGRESS_X, PROGRESS_Y)
    }

    override fun setRecipe(builder: IRecipeLayoutBuilder, recipe: MeltingRecipe, focusGroup: IFocusGroup) {
        initItem(builder, RecipeIngredientRole.INPUT, inputSlot, recipe.input.representations)
        initFluid(builder, RecipeIngredientRole.OUTPUT, outputGauge, listOf(recipe.output))
    }

    override fun drawExtraInfo(recipe: MeltingRecipe, recipeSlotsView: IRecipeSlotsView, guiGraphics: GuiGraphics) {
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
