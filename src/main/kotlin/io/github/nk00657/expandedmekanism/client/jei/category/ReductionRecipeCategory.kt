package io.github.nk00657.expandedmekanism.client.jei.category

import io.github.nk00657.expandedmekanism.ExpandedMekanism
import io.github.nk00657.expandedmekanism.common.ExpandedLang
import io.github.nk00657.expandedmekanism.common.recipe.ReductionRecipe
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

/**
 * 還元炉（Reduction Furnace）のJEIレシピカテゴリ。
 * ガス入力・流体入力・出力アイテム・出力流体・電力バー・必要温度および消費電力を表示する。
 */
class ReductionRecipeCategory(
    guiHelper: IGuiHelper
) : BaseExpandedRecipeCategory<ReductionRecipe>(
    guiHelper = guiHelper,
    recipeType = RECIPE_TYPE,
    title = ModBlocks.REDUCTION_FURNACE.textComponent,
    iconItem = ModBlocks.REDUCTION_FURNACE,
    width = WIDTH,
    height = HEIGHT
) {
    companion object {
        val RECIPE_TYPE: RecipeType<ReductionRecipe> =
            RecipeType.create(ExpandedMekanism.MOD_ID, "reduction", ReductionRecipe::class.java)

        // 176x98: 入力ゲージ2本 + 矢印 + 出力枠/ゲージ + 電力バー + 下部3行テキストが収まるサイズ
        private const val WIDTH = 176
        private const val HEIGHT = 98

        private const val INPUT_GAS_X = 6
        private const val INPUT_FLUID_X = 26
        private const val GAUGE_Y = 4
        private const val INPUT_SLOT_X = 48
        private const val INPUT_SLOT_Y = 25
        private const val PROGRESS_X = 70
        private const val PROGRESS_Y = 30
        private const val OUTPUT_SLOT_X = 106
        private const val OUTPUT_SLOT_Y = 25
        private const val OUTPUT_FLUID_X = 128
        private const val POWER_BAR_X = 156
        private const val POWER_BAR_Y = 6

        private const val TEXT_X = 6
        private const val TEMP_TEXT_Y = 67
        private const val DURATION_TEXT_Y = 77
        private const val ENERGY_TEXT_Y = 87
        private const val TICKS_PER_SECOND = 20.0
        private const val OUTPUT_FLUID_SLOT_NAME = "outputFluid"
    }

    private val inputGasGauge: GuiGauge<*> =
        addElement(GuiGasGauge.getDummy(GaugeType.STANDARD.with(DataType.INPUT), this, INPUT_GAS_X, GAUGE_Y))

    private val inputFluidGauge: GuiGauge<*> =
        addElement(GuiFluidGauge.getDummy(GaugeType.STANDARD.with(DataType.INPUT), this, INPUT_FLUID_X, GAUGE_Y))

    private val inputSlot: GuiSlot = addSlot(SlotType.INPUT, INPUT_SLOT_X, INPUT_SLOT_Y)

    private val outputSlot: GuiSlot = addSlot(SlotType.OUTPUT, OUTPUT_SLOT_X, OUTPUT_SLOT_Y)

    private val outputFluidGauge: GuiGauge<*> =
        addElement(GuiFluidGauge.getDummy(GaugeType.STANDARD.with(DataType.OUTPUT), this, OUTPUT_FLUID_X, GAUGE_Y))

    init {
        addSimpleProgress(ProgressType.RIGHT, PROGRESS_X, PROGRESS_Y)
        addElement(GuiVerticalPowerBar(this, FULL_BAR, POWER_BAR_X, POWER_BAR_Y))
    }

    override fun setRecipe(builder: IRecipeLayoutBuilder, recipe: ReductionRecipe, focusGroup: IFocusGroup) {
        initGas(builder, RecipeIngredientRole.INPUT, inputGasGauge, recipe.gasInput.representations)
        initFluid(builder, RecipeIngredientRole.INPUT, inputFluidGauge, recipe.fluidInput.representations)
        recipe.itemInput?.let { itemIng ->
            initItem(builder, RecipeIngredientRole.INPUT, inputSlot, itemIng.representations)
        }
        if (!recipe.itemOutput.isEmpty) {
            initItem(builder, RecipeIngredientRole.OUTPUT, outputSlot, listOf(recipe.itemOutput))
        }
        if (!recipe.fluidOutput.isEmpty) {
            initFluid(builder, RecipeIngredientRole.OUTPUT, outputFluidGauge, listOf(recipe.fluidOutput))
                .setSlotName(OUTPUT_FLUID_SLOT_NAME)
        }
    }

    override fun renderElements(
        recipe: ReductionRecipe,
        recipeSlotsView: IRecipeSlotsView,
        guiGraphics: GuiGraphics,
        mouseX: Int,
        mouseY: Int
    ) {
        super.renderElements(recipe, recipeSlotsView, guiGraphics, mouseX, mouseY)
        if (recipeSlotsView.findSlotByName(OUTPUT_FLUID_SLOT_NAME).isEmpty) {
            outputFluidGauge.drawBarOverlay(guiGraphics)
        }
    }

    override fun drawExtraInfo(recipe: ReductionRecipe, recipeSlotsView: IRecipeSlotsView, guiGraphics: GuiGraphics) {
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

        val baseEnergyPerTick = Attribute.get(ModBlocks.REDUCTION_FURNACE.block, AttributeEnergy::class.java)?.usage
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
