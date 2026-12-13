package io.github.nk00657.expandedmekanism.client.jei.category

import mekanism.api.chemical.gas.GasStack
import mekanism.api.recipes.MekanismRecipe
import mekanism.client.gui.IGuiWrapper
import mekanism.client.gui.element.GuiTexturedElement
import mekanism.client.gui.element.bar.GuiBar.IBarInfoHandler
import mekanism.client.gui.element.gauge.GaugeOverlay
import mekanism.client.gui.element.gauge.GuiGauge
import mekanism.client.gui.element.progress.GuiProgress
import mekanism.client.gui.element.progress.IProgressInfoHandler
import mekanism.client.gui.element.progress.ProgressType
import mekanism.client.gui.element.slot.GuiSlot
import mekanism.client.gui.element.slot.SlotType
import mekanism.client.jei.ChemicalStackRenderer
import mekanism.client.jei.MekanismJEI
import mezz.jei.api.constants.VanillaTypes
import mezz.jei.api.forge.ForgeTypes
import mezz.jei.api.gui.ITickTimer
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder
import mezz.jei.api.gui.builder.IRecipeSlotBuilder
import mezz.jei.api.gui.drawable.IDrawable
import mezz.jei.api.gui.ingredient.IRecipeSlotsView
import mezz.jei.api.helpers.IGuiHelper
import mezz.jei.api.recipe.RecipeIngredientRole
import mezz.jei.api.recipe.RecipeType
import mezz.jei.api.recipe.category.IRecipeCategory
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.Font
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.ItemLike
import net.minecraftforge.fluids.FluidStack
import net.minecraftforge.fluids.FluidType
import java.util.EnumMap

/**
 * ExpandedMekanismのカスタムJSONレシピ向けJEIレシピカテゴリの共通基底クラス。
 * Mekanism本体のBaseRecipeCategoryがMekanismJEIRecipeTypeを要求するため、
 * JEI標準のIRecipeCategoryとMekanismのIGuiWrapperを直接実装し、
 * スロット・液体/ガスゲージ・進行矢印の描画とスロット登録を共通化する。
 */
abstract class BaseExpandedRecipeCategory<T : MekanismRecipe>(
    protected val guiHelper: IGuiHelper,
    private val recipeType: RecipeType<T>,
    private val title: Component,
    iconItem: ItemLike,
    width: Int,
    height: Int
) : IRecipeCategory<T>, IGuiWrapper {

    companion object {
        // 20: JEI上のアニメーション進行矢印が1周する基準tick数 (1秒 @ 20TPS)
        private const val PROGRESS_CYCLE_TICKS = 20

        // 200: MekanismのGuiElementフォアグラウンド描画時に使用するZオフセット値
        private const val FOREGROUND_Z_OFFSET = 200

        // 0x404040: Minecraft/JEI標準の暗いグレーテキスト色
        @JvmStatic
        protected val TEXT_COLOR_DARK = 0x404040

        // 満タン表示用の固定バー情報ハンドラ (1.0 = 100%)
        @JvmStatic
        protected val FULL_BAR: IBarInfoHandler = IBarInfoHandler { 1.0 }
    }

    private val background: IDrawable = guiHelper.createBlankDrawable(width, height)
    private val icon: IDrawable = guiHelper.createDrawableIngredient(VanillaTypes.ITEM_STACK, ItemStack(iconItem))
    private val guiElements = mutableListOf<GuiTexturedElement>()
    private val overlayLookup = EnumMap<GaugeOverlay, IDrawable>(GaugeOverlay::class.java)
    private var progressTimer: ITickTimer? = null

    override fun getRecipeType(): RecipeType<T> = recipeType

    override fun getTitle(): Component = title

    @Suppress("OVERRIDE_DEPRECATION")
    override fun getBackground(): IDrawable = background

    override fun getIcon(): IDrawable = icon

    override fun getWidth(): Int = background.width

    override fun getHeight(): Int = background.height

    override fun getLeft(): Int = 0

    override fun getTop(): Int = 0

    override fun getFont(): Font = Minecraft.getInstance().font

    override fun getRegistryName(recipe: T): ResourceLocation = recipe.id

    /**
     * Mekanism製GUIウィジェット（ゲージ・スロット・進行矢印・スクリーン等）をカテゴリへ登録する。
     */
    protected fun <E : GuiTexturedElement> addElement(element: E): E {
        guiElements.add(element)
        return element
    }

    /**
     * 指定座標（外枠左上基準）にアイテムスロット枠を追加する。
     */
    protected fun addSlot(type: SlotType, x: Int, y: Int): GuiSlot {
        return addElement(GuiSlot(type, this, x, y))
    }

    /**
     * JEIのTickTimerと連動してループアニメーションする進行矢印を追加する。
     */
    protected fun addSimpleProgress(type: ProgressType, x: Int, y: Int): GuiProgress {
        return addElement(GuiProgress(getSimpleProgressTimer(), type, this, x, y))
    }

    private fun getSimpleProgressTimer(): IProgressInfoHandler {
        val timer = progressTimer ?: guiHelper.createTickTimer(PROGRESS_CYCLE_TICKS, PROGRESS_CYCLE_TICKS, false).also {
            progressTimer = it
        }
        return IProgressInfoHandler { timer.value / PROGRESS_CYCLE_TICKS.toDouble() }
    }

    /**
     * アイテム入出力スロットをJEIレイアウトに登録する（外枠1px分を内側にオフセットして16x16領域に合わせる）。
     */
    protected fun initItem(
        builder: IRecipeLayoutBuilder,
        role: RecipeIngredientRole,
        slot: GuiSlot,
        stacks: List<ItemStack>
    ): IRecipeSlotBuilder {
        // 1: GuiSlot外枠ボーダー幅(1px)のオフセット
        return builder.addSlot(role, slot.relativeX + 1, slot.relativeY + 1)
            .addItemStacks(stacks)
    }

    /**
     * 液体ゲージをJEIレイアウトに登録し、GaugeOverlayの目盛り線と16x58の流体レンダラーを設定する。
     */
    protected fun initFluid(
        builder: IRecipeLayoutBuilder,
        role: RecipeIngredientRole,
        gauge: GuiGauge<*>,
        stacks: List<FluidStack>
    ): IRecipeSlotBuilder {
        // 2: 左右・上下の枠線合計幅(各1px)を差し引いて内側描画サイズ(16x58)を算出
        val innerWidth = gauge.width - 2
        val innerHeight = gauge.height - 2
        val maxAmount = stacks
            .asSequence()
            .filter { !it.isEmpty && it.amount > 0 }
            .maxOfOrNull { it.amount }
            ?: FluidType.BUCKET_VOLUME

        // 1: ゲージ外枠ボーダー幅(1px)のオフセット
        return builder.addSlot(role, gauge.relativeX + 1, gauge.relativeY + 1)
            .addIngredients(ForgeTypes.FLUID_STACK, stacks)
            .setFluidRenderer(maxAmount.toLong(), false, innerWidth, innerHeight)
            .setOverlay(getOverlay(gauge), 0, 0)
    }

    /**
     * ガスゲージをJEIレイアウトに登録し、MekanismJEI.TYPE_GAS と ChemicalStackRenderer を設定する。
     */
    protected fun initGas(
        builder: IRecipeLayoutBuilder,
        role: RecipeIngredientRole,
        gauge: GuiGauge<*>,
        stacks: List<GasStack>
    ): IRecipeSlotBuilder {
        // 2: 左右・上下の枠線合計幅(各1px)を差し引いて内側描画サイズ(16x58)を算出
        val innerWidth = gauge.width - 2
        val innerHeight = gauge.height - 2
        val maxAmount = stacks
            .asSequence()
            .filter { !it.isEmpty && it.amount > 0 }
            .maxOfOrNull { it.amount }
            ?: FluidType.BUCKET_VOLUME.toLong()

        // 1: ゲージ外枠ボーダー幅(1px)のオフセット
        return builder.addSlot(role, gauge.relativeX + 1, gauge.relativeY + 1)
            .addIngredients(MekanismJEI.TYPE_GAS, stacks)
            .setCustomRenderer(MekanismJEI.TYPE_GAS, ChemicalStackRenderer(maxAmount, innerWidth, innerHeight))
            .setOverlay(getOverlay(gauge), 0, 0)
    }

    private fun getOverlay(gauge: GuiGauge<*>): IDrawable {
        return overlayLookup.computeIfAbsent(gauge.gaugeOverlay) { overlay ->
            guiHelper.drawableBuilder(overlay.barOverlay, 0, 0, overlay.width, overlay.height)
                .setTextureSize(overlay.width, overlay.height)
                .build()
        }
    }

    override fun draw(
        recipe: T,
        recipeSlotsView: IRecipeSlotsView,
        guiGraphics: GuiGraphics,
        mouseX: Double,
        mouseY: Double
    ) {
        renderElements(recipe, recipeSlotsView, guiGraphics, mouseX.toInt(), mouseY.toInt())
        drawExtraInfo(recipe, recipeSlotsView, guiGraphics)
    }

    /**
     * 登録された全GuiTexturedElementの背景と前景をMekanismの描画順に従ってレンダリングする。
     */
    protected open fun renderElements(
        recipe: T,
        recipeSlotsView: IRecipeSlotsView,
        guiGraphics: GuiGraphics,
        mouseX: Int,
        mouseY: Int
    ) {
        val pose = guiGraphics.pose()
        for (element in guiElements) {
            element.renderShifted(guiGraphics, mouseX, mouseY, 0f)
        }
        for (element in guiElements) {
            element.onDrawBackground(guiGraphics, mouseX, mouseY, 0f)
        }
        for (element in guiElements) {
            pose.pushPose()
            element.onRenderForeground(guiGraphics, mouseX, mouseY, FOREGROUND_Z_OFFSET, FOREGROUND_Z_OFFSET)
            pose.popPose()
        }
    }

    /**
     * サブクラスが必要温度や消費熱量・時間・電力などの追加テキストを描画するためのフックメソッド。
     */
    protected open fun drawExtraInfo(
        recipe: T,
        recipeSlotsView: IRecipeSlotsView,
        guiGraphics: GuiGraphics
    ) {
    }
}
