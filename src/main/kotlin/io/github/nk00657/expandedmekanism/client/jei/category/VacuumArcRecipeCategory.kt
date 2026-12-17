package io.github.nk00657.expandedmekanism.client.jei.category

import io.github.nk00657.expandedmekanism.ExpandedMekanism
import io.github.nk00657.expandedmekanism.common.ExpandedLang
import io.github.nk00657.expandedmekanism.common.recipe.VacuumArcRecipe
import io.github.nk00657.expandedmekanism.registry.ModBlocks
import mekanism.api.math.FloatingLong
import mekanism.client.gui.element.bar.GuiVerticalPowerBar
import mekanism.client.gui.element.progress.ProgressType
import mekanism.client.gui.element.slot.GuiSlot
import mekanism.client.gui.element.slot.SlotType
import mekanism.common.block.attribute.Attribute
import mekanism.common.block.attribute.AttributeEnergy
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
 * 真空アーク溶解炉（Vacuum Arc Furnace）のJEIレシピカテゴリ。
 * 入力アイテム・出力アイテム・電力バー・必要温度・真空許容空気量・所要時間/消費電力を表示する。
 */
class VacuumArcRecipeCategory(
    guiHelper: IGuiHelper
) : BaseExpandedRecipeCategory<VacuumArcRecipe>(
    guiHelper = guiHelper,
    recipeType = RECIPE_TYPE,
    title = ModBlocks.VACUUM_ARC_FURNACE.textComponent,
    iconItem = ModBlocks.VACUUM_ARC_FURNACE,
    width = WIDTH,
    height = HEIGHT
) {
    companion object {
        val RECIPE_TYPE: RecipeType<VacuumArcRecipe> =
            RecipeType.create(ExpandedMekanism.MOD_ID, "vacuum_arc_melting", VacuumArcRecipe::class.java)

        // 166x98: 入力スロット3枠 + 矢印 + 出力スロット + 電力バー + 下部4行情報が収まるサイズ
        private const val WIDTH = 166
        private const val HEIGHT = 98

        // MODIFIED: 入力スロットを横並び3枠(x=6, 25, 44)に配置し、矢印・出力スロットを右側へ調整
        private val INPUT_SLOT_XS = intArrayOf(6, 25, 44)
        private const val INPUT_SLOT_Y = 20
        private const val PROGRESS_X = 72
        private const val PROGRESS_Y = 25
        private const val OUTPUT_SLOT_X = 114
        private const val OUTPUT_SLOT_Y = 20
        private const val POWER_BAR_X = 152
        private const val POWER_BAR_Y = 6

        private const val TEXT_X = 6
        private const val TEMP_TEXT_Y = 56
        private const val AIR_TEXT_Y = 66
        private const val DURATION_TEXT_Y = 76
        private const val ENERGY_TEXT_Y = 86
        private const val TICKS_PER_SECOND = 20.0
    }

    // MODIFIED: 最大3スロット入力に対応したJEIスロット枠を登録
    private val inputSlots: List<GuiSlot> = INPUT_SLOT_XS.map { x ->
        addSlot(SlotType.INPUT, x, INPUT_SLOT_Y)
    }
    private val outputSlot: GuiSlot = addSlot(SlotType.OUTPUT, OUTPUT_SLOT_X, OUTPUT_SLOT_Y)

    init {
        addSimpleProgress(ProgressType.RIGHT, PROGRESS_X, PROGRESS_Y)
        addElement(GuiVerticalPowerBar(this, FULL_BAR, POWER_BAR_X, POWER_BAR_Y))
    }

    override fun setRecipe(builder: IRecipeLayoutBuilder, recipe: VacuumArcRecipe, focusGroup: IFocusGroup) {
        // レシピの入力数（1〜3個）に応じて各スロットへ材料を割り当てる
        for (i in inputSlots.indices) {
            val ingredient = recipe.inputs.getOrNull(i)
            if (ingredient != null) {
                initItem(builder, RecipeIngredientRole.INPUT, inputSlots[i], ingredient.representations)
            }
        }
        initItem(builder, RecipeIngredientRole.OUTPUT, outputSlot, listOf(recipe.output))
    }

    override fun drawExtraInfo(recipe: VacuumArcRecipe, recipeSlotsView: IRecipeSlotsView, guiGraphics: GuiGraphics) {
        val minTempText = MekanismUtils.getTemperatureDisplay(recipe.minTemperature, TemperatureUnit.KELVIN, true)
        guiGraphics.drawString(
            font,
            ExpandedLang.JEI_TEMPERATURE_MIN.translate(minTempText),
            TEXT_X,
            TEMP_TEXT_Y,
            TEXT_COLOR_DARK,
            false
        )

        guiGraphics.drawString(
            font,
            ExpandedLang.JEI_MAX_AIR.translate(recipe.maxAir),
            TEXT_X,
            AIR_TEXT_Y,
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

        val baseEnergyPerTick = Attribute.get(ModBlocks.VACUUM_ARC_FURNACE.block, AttributeEnergy::class.java)?.usage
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
    }
}
