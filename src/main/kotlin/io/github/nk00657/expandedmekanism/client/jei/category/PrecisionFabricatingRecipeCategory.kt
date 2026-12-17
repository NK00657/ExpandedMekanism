package io.github.nk00657.expandedmekanism.client.jei.category

import io.github.nk00657.expandedmekanism.ExpandedMekanism
import io.github.nk00657.expandedmekanism.common.ExpandedLang
import io.github.nk00657.expandedmekanism.common.recipe.PrecisionFabricatingRecipe
import io.github.nk00657.expandedmekanism.registry.ModBlocks
import mekanism.api.math.FloatingLong
import mekanism.client.gui.element.bar.GuiVerticalPowerBar
import mekanism.client.gui.element.progress.ProgressType
import mekanism.client.gui.element.slot.GuiSlot
import mekanism.client.gui.element.slot.SlotType
import mekanism.common.block.attribute.Attribute
import mekanism.common.block.attribute.AttributeEnergy
import mekanism.common.util.MekanismUtils
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder
import mezz.jei.api.gui.ingredient.IRecipeSlotsView
import mezz.jei.api.helpers.IGuiHelper
import mezz.jei.api.recipe.IFocusGroup
import mezz.jei.api.recipe.RecipeIngredientRole
import mezz.jei.api.recipe.RecipeType
import net.minecraft.client.gui.GuiGraphics

/**
 * 真空精密加工機（Precision Fabricator）のJEIレシピカテゴリ。
 * 2x2の4入力スロット・進行矢印・出力スロット・電力バー・真空許容空気量/所要時間/消費電力を表示する。
 */
class PrecisionFabricatingRecipeCategory(
    guiHelper: IGuiHelper
) : BaseExpandedRecipeCategory<PrecisionFabricatingRecipe>(
    guiHelper = guiHelper,
    recipeType = RECIPE_TYPE,
    title = ModBlocks.PRECISION_FABRICATOR.textComponent,
    iconItem = ModBlocks.PRECISION_FABRICATOR,
    width = WIDTH,
    height = HEIGHT
) {
    companion object {
        val RECIPE_TYPE: RecipeType<PrecisionFabricatingRecipe> =
            RecipeType.create(ExpandedMekanism.MOD_ID, "precision_fabricating", PrecisionFabricatingRecipe::class.java)

        // 166x88: 2x2入力スロット + 矢印 + 出力スロット + 電力バー + 下部3行情報が収まるサイズ
        private const val WIDTH = 166
        private const val HEIGHT = 88

        // 2x2入力スロット座標 (px)
        private val INPUT_SLOT_POSITIONS = listOf(
            12 to 12,
            31 to 12,
            12 to 31,
            31 to 31
        )
        private const val PROGRESS_X = 64
        private const val PROGRESS_Y = 26
        private const val OUTPUT_SLOT_X = 112
        private const val OUTPUT_SLOT_Y = 21
        private const val POWER_BAR_X = 152
        private const val POWER_BAR_Y = 6

        private const val TEXT_X = 6
        private const val AIR_TEXT_Y = 56
        private const val DURATION_TEXT_Y = 66
        private const val ENERGY_TEXT_Y = 76
        private const val TICKS_PER_SECOND = 20.0
    }

    private val inputSlots: List<GuiSlot> = INPUT_SLOT_POSITIONS.map { (x, y) ->
        addSlot(SlotType.INPUT, x, y)
    }
    private val outputSlot: GuiSlot = addSlot(SlotType.OUTPUT, OUTPUT_SLOT_X, OUTPUT_SLOT_Y)

    init {
        addSimpleProgress(ProgressType.RIGHT, PROGRESS_X, PROGRESS_Y)
        addElement(GuiVerticalPowerBar(this, FULL_BAR, POWER_BAR_X, POWER_BAR_Y))
    }

    override fun setRecipe(builder: IRecipeLayoutBuilder, recipe: PrecisionFabricatingRecipe, focusGroup: IFocusGroup) {
        // レシピの入力数（1〜4個）に応じて各スロットへ材料を割り当てる
        for (i in inputSlots.indices) {
            val ingredient = recipe.inputs.getOrNull(i)
            if (ingredient != null) {
                initItem(builder, RecipeIngredientRole.INPUT, inputSlots[i], ingredient.representations)
            }
        }
        initItem(builder, RecipeIngredientRole.OUTPUT, outputSlot, listOf(recipe.output))
    }

    override fun drawExtraInfo(
        recipe: PrecisionFabricatingRecipe,
        recipeSlotsView: IRecipeSlotsView,
        guiGraphics: GuiGraphics
    ) {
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

        val baseEnergyPerTick = Attribute.get(ModBlocks.PRECISION_FABRICATOR.block, AttributeEnergy::class.java)?.usage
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
