package io.github.nk00657.expandedmekanism.client.jei.category

import io.github.nk00657.expandedmekanism.ExpandedMekanism
import io.github.nk00657.expandedmekanism.common.ExpandedLang
import io.github.nk00657.expandedmekanism.common.recipe.PolymerizingRecipe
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
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder
import mezz.jei.api.gui.ingredient.IRecipeSlotsView
import mezz.jei.api.helpers.IGuiHelper
import mezz.jei.api.recipe.IFocusGroup
import mezz.jei.api.recipe.RecipeIngredientRole
import mezz.jei.api.recipe.RecipeType
import net.minecraft.client.gui.GuiGraphics

/**
 * 重合反応槽（Polymerizer）のJEIレシピカテゴリ。
 * 液体入力・ガス入力・アイテム出力・電力バー・所要時間および消費電力情報を表示する。
 */
class PolymerizingRecipeCategory(
    guiHelper: IGuiHelper
) : BaseExpandedRecipeCategory<PolymerizingRecipe>(
    guiHelper = guiHelper,
    recipeType = RECIPE_TYPE,
    title = ModBlocks.POLYMERIZER.textComponent,
    iconItem = ModBlocks.POLYMERIZER,
    width = WIDTH,
    height = HEIGHT
) {
    companion object {
        // JEIレシピ種別識別子
        val RECIPE_TYPE: RecipeType<PolymerizingRecipe> =
            RecipeType.create(ExpandedMekanism.MOD_ID, "polymerizing", PolymerizingRecipe::class.java)

        // 168x88: 入力ゲージ2本 + 矢印 + 出力スロット + 電力バー + 下部2行テキストが収まるサイズ
        private const val WIDTH = 168
        private const val HEIGHT = 88

        // 6, 28, 4: 入力液体ゲージ・入力ガスゲージ座標 (外枠18x60 -> 内側16x58)
        private const val FLUID_GAUGE_X = 6
        private const val GAS_GAUGE_X = 28
        private const val GAUGE_Y = 4

        // 58, 30: 反応進捗矢印 (RIGHT: 32x8) の座標
        private const val PROGRESS_X = 58
        private const val PROGRESS_Y = 30

        // 102, 25: 出力アイテムスロット座標 (外枠18x18 -> 内側16x16)
        private const val OUTPUT_SLOT_X = 102
        private const val OUTPUT_SLOT_Y = 25

        // 156, 6: 右端の垂直エネルギーバー座標
        private const val POWER_BAR_X = 156
        private const val POWER_BAR_Y = 6

        // 6, 68, 78: 下部テキスト（所要時間・消費電力）の描画位置
        private const val TEXT_X = 6
        private const val DURATION_TEXT_Y = 68
        private const val ENERGY_TEXT_Y = 78

        // 20.0: Minecraft標準の1秒あたりtick数 (TPS)
        private const val TICKS_PER_SECOND = 20.0
    }

    private val inputFluidGauge: GuiGauge<*> =
        addElement(GuiFluidGauge.getDummy(GaugeType.STANDARD.with(DataType.INPUT), this, FLUID_GAUGE_X, GAUGE_Y))

    private val inputGasGauge: GuiGauge<*> =
        addElement(GuiGasGauge.getDummy(GaugeType.STANDARD.with(DataType.INPUT), this, GAS_GAUGE_X, GAUGE_Y))

    private val outputSlot: GuiSlot = addSlot(SlotType.OUTPUT, OUTPUT_SLOT_X, OUTPUT_SLOT_Y)

    init {
        addSimpleProgress(ProgressType.RIGHT, PROGRESS_X, PROGRESS_Y)
        addElement(GuiVerticalPowerBar(this, FULL_BAR, POWER_BAR_X, POWER_BAR_Y))
    }

    override fun setRecipe(builder: IRecipeLayoutBuilder, recipe: PolymerizingRecipe, focusGroup: IFocusGroup) {
        initFluid(builder, RecipeIngredientRole.INPUT, inputFluidGauge, recipe.fluidInput.representations)
        initGas(builder, RecipeIngredientRole.INPUT, inputGasGauge, recipe.gasInput.representations)
        initItem(builder, RecipeIngredientRole.OUTPUT, outputSlot, listOf(recipe.output))
    }

    override fun drawExtraInfo(recipe: PolymerizingRecipe, recipeSlotsView: IRecipeSlotsView, guiGraphics: GuiGraphics) {
        val secondsText = String.format("%.1f", recipe.duration / TICKS_PER_SECOND)
        val durationComponent = ExpandedLang.JEI_DURATION.translate(recipe.duration, secondsText)
        guiGraphics.drawString(font, durationComponent, TEXT_X, DURATION_TEXT_Y, TEXT_COLOR_DARK, false)

        // BlockTypeのAttributeEnergyから基本消費電力を取得し、レシピの倍率と所要時間を乗算する
        val baseEnergyPerTick = Attribute.get(ModBlocks.POLYMERIZER.block, AttributeEnergy::class.java)?.usage
            ?: FloatingLong.ZERO
        val energyPerTick = baseEnergyPerTick.multiply(recipe.energyMultiplier)
        val totalEnergy = energyPerTick.multiply(recipe.duration.toLong())

        val energyComponent = ExpandedLang.JEI_ENERGY_USAGE.translate(
            MekanismUtils.getEnergyDisplayShort(energyPerTick),
            MekanismUtils.getEnergyDisplayShort(totalEnergy)
        )
        guiGraphics.drawString(font, energyComponent, TEXT_X, ENERGY_TEXT_Y, TEXT_COLOR_DARK, false)
    }
}
