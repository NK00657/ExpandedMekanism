package io.github.nk00657.expandedmekanism.client.jei.category

import io.github.nk00657.expandedmekanism.ExpandedMekanism
import io.github.nk00657.expandedmekanism.common.ExpandedLang
import io.github.nk00657.expandedmekanism.common.recipe.DistillationRecipe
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
import net.minecraft.network.chat.Component

/**
 * 蒸留塔（Distillation Controller）のJEIレシピカテゴリ。
 * 原油入力1枠・最大6段の液体出力ゲージ・副産物アイテム出力スロット・必要温度帯を表示する。
 */
class DistillationRecipeCategory(
    guiHelper: IGuiHelper
) : BaseExpandedRecipeCategory<DistillationRecipe>(
    guiHelper = guiHelper,
    recipeType = RECIPE_TYPE,
    title = ModBlocks.DISTILLATION_CONTROLLER.textComponent,
    iconItem = ModBlocks.DISTILLATION_CONTROLLER,
    width = WIDTH,
    height = HEIGHT
) {
    companion object {
        // JEIレシピ種別識別子
        val RECIPE_TYPE: RecipeType<DistillationRecipe> =
            RecipeType.create(ExpandedMekanism.MOD_ID, "distillation", DistillationRecipe::class.java)

        // 178x78: 入力1本 + 矢印 + 出力6本 + アイテム出力1枠 + 下部温度ラベルが収まるカテゴリサイズ
        private const val WIDTH = 178
        private const val HEIGHT = 78

        // 2, 4: 左端の入力液体ゲージ座標 (外枠18x60 -> 内側16x58)
        private const val INPUT_GAUGE_X = 2
        private const val GAUGE_Y = 4

        // 21, 27: 進行矢印 (TALL_RIGHT: 20x15) の座標
        private const val PROGRESS_X = 21
        private const val PROGRESS_Y = 27

        // 42, 19: 出力6段ゲージの開始X座標および各段の間隔 (px)
        private const val OUTPUT_GAUGE_START_X = 42
        private const val OUTPUT_GAUGE_SPACING_X = 19

        // 158, 25: 副産物アイテム出力スロット座標 (外枠18x18 -> 内側16x16)
        private const val ITEM_OUTPUT_X = 158
        private const val ITEM_OUTPUT_Y = 25

        // 4, 67: 下部テキスト（必要温度・消費熱量）の描画位置
        private const val TEXT_X = 4
        private const val TEXT_Y = 67

        private const val OUTPUT_SLOT_PREFIX = "outputFluid"
    }

    private val inputGauge: GuiGauge<*> =
        addElement(GuiFluidGauge.getDummy(GaugeType.STANDARD.with(DataType.INPUT), this, INPUT_GAUGE_X, GAUGE_Y))

    private val outputGauges: List<GuiGauge<*>> =
        List(DistillationRecipe.Serializer.MAX_FLUID_OUTPUT_COUNT) { index ->
            addElement(
                GuiFluidGauge.getDummy(
                    GaugeType.STANDARD.with(DataType.OUTPUT),
                    this,
                    OUTPUT_GAUGE_START_X + index * OUTPUT_GAUGE_SPACING_X,
                    GAUGE_Y
                )
            )
        }

    private val outputItemSlot: GuiSlot = addSlot(SlotType.OUTPUT, ITEM_OUTPUT_X, ITEM_OUTPUT_Y)

    init {
        addSimpleProgress(ProgressType.TALL_RIGHT, PROGRESS_X, PROGRESS_Y)
    }

    override fun setRecipe(builder: IRecipeLayoutBuilder, recipe: DistillationRecipe, focusGroup: IFocusGroup) {
        initFluid(builder, RecipeIngredientRole.INPUT, inputGauge, recipe.input.representations)

        for ((index, gauge) in outputGauges.withIndex()) {
            val fluidOutput = recipe.fluidOutputs.getOrNull(index)
            if (fluidOutput != null && !fluidOutput.isEmpty) {
                initFluid(builder, RecipeIngredientRole.OUTPUT, gauge, listOf(fluidOutput))
                    .setSlotName("$OUTPUT_SLOT_PREFIX$index")
            }
        }

        if (!recipe.itemOutput.isEmpty) {
            initItem(builder, RecipeIngredientRole.OUTPUT, outputItemSlot, listOf(recipe.itemOutput))
        }
    }

    override fun renderElements(
        recipe: DistillationRecipe,
        recipeSlotsView: IRecipeSlotsView,
        guiGraphics: GuiGraphics,
        mouseX: Int,
        mouseY: Int
    ) {
        super.renderElements(recipe, recipeSlotsView, guiGraphics, mouseX, mouseY)
        // 空の流体出力ゲージにも目盛り線オーバーレイを描画し、未使用段を視覚的に統一する
        for ((index, gauge) in outputGauges.withIndex()) {
            if (recipeSlotsView.findSlotByName("$OUTPUT_SLOT_PREFIX$index").isEmpty) {
                gauge.drawBarOverlay(guiGraphics)
            }
        }
    }

    override fun drawExtraInfo(recipe: DistillationRecipe, recipeSlotsView: IRecipeSlotsView, guiGraphics: GuiGraphics) {
        val minTempText = MekanismUtils.getTemperatureDisplay(recipe.minTemperature, TemperatureUnit.KELVIN, true)
        val tempComponent: Component = if (recipe.maxTemperature != null) {
            val maxTempText = MekanismUtils.getTemperatureDisplay(recipe.maxTemperature, TemperatureUnit.KELVIN, true)
            ExpandedLang.JEI_TEMPERATURE_RANGE.translate(minTempText, maxTempText)
        } else {
            ExpandedLang.JEI_TEMPERATURE_MIN.translate(minTempText)
        }
        guiGraphics.drawString(font, tempComponent, TEXT_X, TEXT_Y, TEXT_COLOR_DARK, false)
    }
}
