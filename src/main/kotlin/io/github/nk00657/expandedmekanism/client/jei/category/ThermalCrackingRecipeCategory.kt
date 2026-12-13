package io.github.nk00657.expandedmekanism.client.jei.category

import io.github.nk00657.expandedmekanism.ExpandedMekanism
import io.github.nk00657.expandedmekanism.common.ExpandedLang
import io.github.nk00657.expandedmekanism.common.recipe.ThermalCrackingRecipe
import io.github.nk00657.expandedmekanism.registry.ModBlocks
import mekanism.client.gui.element.GuiInnerScreen
import mekanism.client.gui.element.gauge.GaugeType
import mekanism.client.gui.element.gauge.GuiFluidGauge
import mekanism.client.gui.element.gauge.GuiGasGauge
import mekanism.client.gui.element.gauge.GuiGauge
import mekanism.client.gui.element.progress.ProgressType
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
 * 熱分解クラッカー（Thermal Cracker）のJEIレシピカテゴリ。
 * 液体入力1枠・ガス出力2枠（左右タンク）・必要温度および消費熱量を表示する。
 */
class ThermalCrackingRecipeCategory(
    guiHelper: IGuiHelper
) : BaseExpandedRecipeCategory<ThermalCrackingRecipe>(
    guiHelper = guiHelper,
    recipeType = RECIPE_TYPE,
    title = ModBlocks.THERMAL_CRACKER.textComponent,
    iconItem = ModBlocks.THERMAL_CRACKER,
    width = WIDTH,
    height = HEIGHT
) {
    companion object {
        // JEIレシピ種別識別子
        val RECIPE_TYPE: RecipeType<ThermalCrackingRecipe> =
            RecipeType.create(ExpandedMekanism.MOD_ID, "thermal_cracking", ThermalCrackingRecipe::class.java)

        // 166x70: 入力ゲージ + 中央情報スクリーン/矢印 + 出力ガスゲージ2本が収まるカテゴリサイズ
        private const val WIDTH = 166
        private const val HEIGHT = 70

        // 6, 5: 液体入力ゲージ座標 (外枠18x60 -> 内側16x58)
        private const val INPUT_GAUGE_X = 6
        private const val GAUGE_Y = 5

        // 30, 8, 76, 36: 必要温度・消費熱量を表示する中央スクリーンの位置とサイズ
        private const val SCREEN_X = 30
        private const val SCREEN_Y = 8
        private const val SCREEN_WIDTH = 76
        private const val SCREEN_HEIGHT = 36

        // 52, 50: 進行矢印 (RIGHT: 32x8) の座標
        private const val PROGRESS_X = 52
        private const val PROGRESS_Y = 50

        // 112, 138: 出力ガスゲージ1・2のX座標 (外枠18x60 -> 内側16x58)
        private const val LEFT_GAS_GAUGE_X = 112
        private const val RIGHT_GAS_GAUGE_X = 138
    }

    private val inputGauge: GuiGauge<*> =
        addElement(GuiFluidGauge.getDummy(GaugeType.STANDARD.with(DataType.INPUT), this, INPUT_GAUGE_X, GAUGE_Y))

    private val leftGasGauge: GuiGauge<*> =
        addElement(GuiGasGauge.getDummy(GaugeType.STANDARD.with(DataType.OUTPUT_1), this, LEFT_GAS_GAUGE_X, GAUGE_Y))

    private val rightGasGauge: GuiGauge<*> =
        addElement(GuiGasGauge.getDummy(GaugeType.STANDARD.with(DataType.OUTPUT_2), this, RIGHT_GAS_GAUGE_X, GAUGE_Y))

    // draw()実行中のみ現在のレシピを参照できるよう保持し、GuiInnerScreenのSupplierから値を読む
    private var currentRecipe: ThermalCrackingRecipe? = null

    init {
        addElement(
            GuiInnerScreen(this, SCREEN_X, SCREEN_Y, SCREEN_WIDTH, SCREEN_HEIGHT) {
                val recipe = currentRecipe ?: return@GuiInnerScreen emptyList()
                val minTempText = MekanismUtils.getTemperatureDisplay(recipe.minTemperature, TemperatureUnit.KELVIN, true)
                val heatText = String.format("%.1f", recipe.heatConsumption)
                listOf(
                    ExpandedLang.JEI_TEMPERATURE_MIN.translate(minTempText),
                    ExpandedLang.JEI_HEAT_CONSUMPTION.translate(heatText)
                )
            }
        )
        addSimpleProgress(ProgressType.RIGHT, PROGRESS_X, PROGRESS_Y)
    }

    override fun setRecipe(builder: IRecipeLayoutBuilder, recipe: ThermalCrackingRecipe, focusGroup: IFocusGroup) {
        initFluid(builder, RecipeIngredientRole.INPUT, inputGauge, recipe.input.representations)
        initGas(builder, RecipeIngredientRole.OUTPUT, leftGasGauge, listOf(recipe.leftGasOutput))
        initGas(builder, RecipeIngredientRole.OUTPUT, rightGasGauge, listOf(recipe.rightGasOutput))
    }

    override fun draw(
        recipe: ThermalCrackingRecipe,
        recipeSlotsView: IRecipeSlotsView,
        guiGraphics: GuiGraphics,
        mouseX: Double,
        mouseY: Double
    ) {
        currentRecipe = recipe
        try {
            super.draw(recipe, recipeSlotsView, guiGraphics, mouseX, mouseY)
        } finally {
            currentRecipe = null
        }
    }
}
