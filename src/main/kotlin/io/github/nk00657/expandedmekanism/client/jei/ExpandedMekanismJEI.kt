package io.github.nk00657.expandedmekanism.client.jei

import io.github.nk00657.expandedmekanism.ExpandedMekanism
import io.github.nk00657.expandedmekanism.client.gui.GuiChlorinationReactor
import io.github.nk00657.expandedmekanism.client.gui.GuiDistillationController
// ADDED: 高温電解槽のJEI連携のためGuiHighTempElectrolyzerとHighTempElectrolysisRecipeCategoryをインポート
import io.github.nk00657.expandedmekanism.client.gui.GuiHighTempElectrolyzer
import io.github.nk00657.expandedmekanism.client.gui.GuiMeltingFurnace
import io.github.nk00657.expandedmekanism.client.gui.GuiPolymerizer
// ADDED: T6真空精密加工機のJEI連携のためGuiPrecisionFabricatorとPrecisionFabricatingRecipeCategoryをインポート
import io.github.nk00657.expandedmekanism.client.gui.GuiPrecisionFabricator
import io.github.nk00657.expandedmekanism.client.gui.GuiReductionFurnace
import io.github.nk00657.expandedmekanism.client.gui.GuiThermalCracker
import io.github.nk00657.expandedmekanism.client.gui.GuiVacuumArcFurnace
import io.github.nk00657.expandedmekanism.client.jei.category.ChlorinationRecipeCategory
import io.github.nk00657.expandedmekanism.client.jei.category.DistillationRecipeCategory
import io.github.nk00657.expandedmekanism.client.jei.category.HighTempElectrolysisRecipeCategory
import io.github.nk00657.expandedmekanism.client.jei.category.MeltingRecipeCategory
import io.github.nk00657.expandedmekanism.client.jei.category.PolymerizingRecipeCategory
import io.github.nk00657.expandedmekanism.client.jei.category.PrecisionFabricatingRecipeCategory
import io.github.nk00657.expandedmekanism.client.jei.category.ReductionRecipeCategory
import io.github.nk00657.expandedmekanism.client.jei.category.ThermalCrackingRecipeCategory
import io.github.nk00657.expandedmekanism.client.jei.category.VacuumArcRecipeCategory
import io.github.nk00657.expandedmekanism.registry.ModBlocks
import io.github.nk00657.expandedmekanism.registry.ModItems
import io.github.nk00657.expandedmekanism.registry.ModRecipes
import mekanism.api.providers.IItemProvider
import mekanism.client.jei.MekanismJEI
import mezz.jei.api.IModPlugin
import mezz.jei.api.JeiPlugin
import mezz.jei.api.registration.IGuiHandlerRegistration
import mezz.jei.api.registration.IRecipeCatalystRegistration
import mezz.jei.api.registration.IRecipeCategoryRegistration
import mezz.jei.api.registration.IRecipeRegistration
import mezz.jei.api.registration.ISubtypeRegistration
import net.minecraft.client.Minecraft
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.item.ItemStack

/**
 * ExpandedMekanism用のJEIプラグインエントリポイント。
 * 独自機械のレシピカテゴリ・レシピ本体・触媒ブロック・NBTサブタイプ・GUIクリック領域をJEIへ登録する。
 */
@JeiPlugin
class ExpandedMekanismJEI : IModPlugin {

    companion object {
        // 57, 60, 32, 8: GuiThermalCracker上の進行矢印 (ProgressType.RIGHT) の位置とサイズ
        private const val THERMAL_CRACKER_ARROW_X = 57
        private const val THERMAL_CRACKER_ARROW_Y = 60
        private const val PROGRESS_RIGHT_WIDTH = 32
        private const val PROGRESS_RIGHT_HEIGHT = 8

        // 36, 16, 74, 38: GuiThermalCracker上の中央情報スクリーンの位置とサイズ
        private const val THERMAL_CRACKER_SCREEN_X = 36
        private const val THERMAL_CRACKER_SCREEN_Y = 16
        private const val THERMAL_CRACKER_SCREEN_WIDTH = 74
        private const val THERMAL_CRACKER_SCREEN_HEIGHT = 38

        // 68, 38: GuiPolymerizer上の進行矢印 (ProgressType.RIGHT) の位置
        private const val POLYMERIZER_ARROW_X = 68
        private const val POLYMERIZER_ARROW_Y = 38

        // 145, 13, 24, 36: GuiDistillationController上の情報スクリーンの位置とサイズ
        private const val DISTILLATION_SCREEN_X = 145
        private const val DISTILLATION_SCREEN_Y = 13
        private const val DISTILLATION_SCREEN_WIDTH = 24
        private const val DISTILLATION_SCREEN_HEIGHT = 36

        // ADDED: V2チタン精錬ライン用4機械のGUIクリック領域座標 (px)
        private const val CHLORINATION_ARROW_X = 70
        private const val CHLORINATION_ARROW_Y = 54
        private const val MELTING_ARROW_X = 72
        private const val MELTING_ARROW_Y = 56
        private const val REDUCTION_ARROW_X = 69
        private const val REDUCTION_ARROW_Y = 58
        private const val VACUUM_ARC_ARROW_X = 65
        private const val VACUUM_ARC_ARROW_Y = 58
        // ADDED: 真空精密加工機の進行矢印座標 (px)
        private const val PRECISION_FABRICATOR_ARROW_X = 68
        private const val PRECISION_FABRICATOR_ARROW_Y = 58
        // ADDED: 高温電解槽の進行矢印・中央温度スクリーン座標 (px)
        private const val HIGH_TEMP_ELECTROLYZER_ARROW_X = 59
        private const val HIGH_TEMP_ELECTROLYZER_ARROW_Y = 54
        private const val HIGH_TEMP_ELECTROLYZER_SCREEN_X = 49
        private const val HIGH_TEMP_ELECTROLYZER_SCREEN_Y = 16
        private const val HIGH_TEMP_ELECTROLYZER_SCREEN_WIDTH = 52
        private const val HIGH_TEMP_ELECTROLYZER_SCREEN_HEIGHT = 30
    }

    override fun getPluginUid(): ResourceLocation = ExpandedMekanism.rl("jei_plugin")

    override fun registerItemSubtypes(registry: ISubtypeRegistration) {
        // ブロックアイテム（蓄電量・タンク内容物・アップグレード等を保持する機械類）へMekanism標準のNBTサブタイプ識別を適用
        MekanismJEI.registerItemSubtypes(registry, ModBlocks.BLOCKS.allBlocks)

        // ModItems配下のアイテムも同様にMekanism標準のサブタイプ登録ヘルパーへ渡す
        val itemProviders = ModItems.ITEMS.entries.mapNotNull { entry ->
            entry.orElse(null)?.let { item -> IItemProvider { item } }
        }
        if (itemProviders.isNotEmpty()) {
            MekanismJEI.registerItemSubtypes(registry, itemProviders)
        }
    }

    override fun registerCategories(registry: IRecipeCategoryRegistration) {
        val guiHelper = registry.jeiHelpers.guiHelper
        registry.addRecipeCategories(
            DistillationRecipeCategory(guiHelper),
            ThermalCrackingRecipeCategory(guiHelper),
            PolymerizingRecipeCategory(guiHelper),
            // ADDED: V2チタン精錬ライン用4カテゴリを登録
            ChlorinationRecipeCategory(guiHelper),
            MeltingRecipeCategory(guiHelper),
            ReductionRecipeCategory(guiHelper),
            VacuumArcRecipeCategory(guiHelper),
            // ADDED: T6真空精密加工機カテゴリを登録
            PrecisionFabricatingRecipeCategory(guiHelper),
            // ADDED: 高温電解槽カテゴリを登録
            HighTempElectrolysisRecipeCategory(guiHelper)
        )
    }

    override fun registerRecipes(registration: IRecipeRegistration) {
        val recipeManager = Minecraft.getInstance().level?.recipeManager ?: return

        registration.addRecipes(
            DistillationRecipeCategory.RECIPE_TYPE,
            recipeManager.getAllRecipesFor(ModRecipes.DISTILLATION_TYPE.get())
        )
        registration.addRecipes(
            ThermalCrackingRecipeCategory.RECIPE_TYPE,
            recipeManager.getAllRecipesFor(ModRecipes.THERMAL_CRACKING_TYPE.get())
        )
        registration.addRecipes(
            PolymerizingRecipeCategory.RECIPE_TYPE,
            recipeManager.getAllRecipesFor(ModRecipes.POLYMERIZING_TYPE.get())
        )
        // ADDED: V2チタン精錬ライン用4レシピタイプを登録
        registration.addRecipes(
            ChlorinationRecipeCategory.RECIPE_TYPE,
            recipeManager.getAllRecipesFor(ModRecipes.CHLORINATING_TYPE.get())
        )
        registration.addRecipes(
            MeltingRecipeCategory.RECIPE_TYPE,
            recipeManager.getAllRecipesFor(ModRecipes.MELTING_TYPE.get())
        )
        registration.addRecipes(
            ReductionRecipeCategory.RECIPE_TYPE,
            recipeManager.getAllRecipesFor(ModRecipes.REDUCTION_TYPE.get())
        )
        registration.addRecipes(
            VacuumArcRecipeCategory.RECIPE_TYPE,
            recipeManager.getAllRecipesFor(ModRecipes.VACUUM_ARC_TYPE.get())
        )
        // ADDED: T6真空精密加工機レシピを登録
        registration.addRecipes(
            PrecisionFabricatingRecipeCategory.RECIPE_TYPE,
            recipeManager.getAllRecipesFor(ModRecipes.PRECISION_FABRICATING_TYPE.get())
        )
        // ADDED: 高温電解槽レシピを登録
        registration.addRecipes(
            HighTempElectrolysisRecipeCategory.RECIPE_TYPE,
            recipeManager.getAllRecipesFor(ModRecipes.HIGH_TEMP_ELECTROLYSIS_TYPE.get())
        )
    }

    override fun registerRecipeCatalysts(registration: IRecipeCatalystRegistration) {
        // 蒸留塔: コントローラー本体と塔筐体ブロック (WELL_CASING) の双方を触媒として紐付ける
        registration.addRecipeCatalyst(
            ItemStack(ModBlocks.DISTILLATION_CONTROLLER.asItem()),
            DistillationRecipeCategory.RECIPE_TYPE
        )
        registration.addRecipeCatalyst(
            ItemStack(ModBlocks.WELL_CASING.asItem()),
            DistillationRecipeCategory.RECIPE_TYPE
        )

        registration.addRecipeCatalyst(
            ItemStack(ModBlocks.THERMAL_CRACKER.asItem()),
            ThermalCrackingRecipeCategory.RECIPE_TYPE
        )
        registration.addRecipeCatalyst(
            ItemStack(ModBlocks.POLYMERIZER.asItem()),
            PolymerizingRecipeCategory.RECIPE_TYPE
        )
        // ADDED: V2チタン精錬ライン用4機械を各レシピカテゴリの触媒として紐付け
        registration.addRecipeCatalyst(
            ItemStack(ModBlocks.CHLORINATION_REACTOR.asItem()),
            ChlorinationRecipeCategory.RECIPE_TYPE
        )
        registration.addRecipeCatalyst(
            ItemStack(ModBlocks.MELTING_FURNACE.asItem()),
            MeltingRecipeCategory.RECIPE_TYPE
        )
        registration.addRecipeCatalyst(
            ItemStack(ModBlocks.REDUCTION_FURNACE.asItem()),
            ReductionRecipeCategory.RECIPE_TYPE
        )
        registration.addRecipeCatalyst(
            ItemStack(ModBlocks.VACUUM_ARC_FURNACE.asItem()),
            VacuumArcRecipeCategory.RECIPE_TYPE
        )
        // ADDED: 真空精密加工機を触媒として紐付け
        registration.addRecipeCatalyst(
            ItemStack(ModBlocks.PRECISION_FABRICATOR.asItem()),
            PrecisionFabricatingRecipeCategory.RECIPE_TYPE
        )
        // ADDED: 高温電解槽を触媒として紐付け
        registration.addRecipeCatalyst(
            ItemStack(ModBlocks.HIGH_TEMP_ELECTROLYZER.asItem()),
            HighTempElectrolysisRecipeCategory.RECIPE_TYPE
        )
    }

    override fun registerGuiHandlers(registration: IGuiHandlerRegistration) {
        // 熱分解クラッカー: 進行矢印および中央温度スクリーンのクリックでレシピ一覧を開く
        registration.addRecipeClickArea(
            GuiThermalCracker::class.java,
            THERMAL_CRACKER_ARROW_X,
            THERMAL_CRACKER_ARROW_Y,
            PROGRESS_RIGHT_WIDTH,
            PROGRESS_RIGHT_HEIGHT,
            ThermalCrackingRecipeCategory.RECIPE_TYPE
        )
        registration.addRecipeClickArea(
            GuiThermalCracker::class.java,
            THERMAL_CRACKER_SCREEN_X,
            THERMAL_CRACKER_SCREEN_Y,
            THERMAL_CRACKER_SCREEN_WIDTH,
            THERMAL_CRACKER_SCREEN_HEIGHT,
            ThermalCrackingRecipeCategory.RECIPE_TYPE
        )

        // 重合反応槽: 進行矢印のクリックでレシピ一覧を開く
        registration.addRecipeClickArea(
            GuiPolymerizer::class.java,
            POLYMERIZER_ARROW_X,
            POLYMERIZER_ARROW_Y,
            PROGRESS_RIGHT_WIDTH,
            PROGRESS_RIGHT_HEIGHT,
            PolymerizingRecipeCategory.RECIPE_TYPE
        )

        // 蒸留塔: 右側状態スクリーンのクリックでレシピ一覧を開く
        registration.addRecipeClickArea(
            GuiDistillationController::class.java,
            DISTILLATION_SCREEN_X,
            DISTILLATION_SCREEN_Y,
            DISTILLATION_SCREEN_WIDTH,
            DISTILLATION_SCREEN_HEIGHT,
            DistillationRecipeCategory.RECIPE_TYPE
        )

        // ADDED: V2チタン精錬ライン用4機械の進行矢印クリック領域を登録
        registration.addRecipeClickArea(
            GuiChlorinationReactor::class.java,
            CHLORINATION_ARROW_X,
            CHLORINATION_ARROW_Y,
            PROGRESS_RIGHT_WIDTH,
            PROGRESS_RIGHT_HEIGHT,
            ChlorinationRecipeCategory.RECIPE_TYPE
        )
        registration.addRecipeClickArea(
            GuiMeltingFurnace::class.java,
            MELTING_ARROW_X,
            MELTING_ARROW_Y,
            PROGRESS_RIGHT_WIDTH,
            PROGRESS_RIGHT_HEIGHT,
            MeltingRecipeCategory.RECIPE_TYPE
        )
        registration.addRecipeClickArea(
            GuiReductionFurnace::class.java,
            REDUCTION_ARROW_X,
            REDUCTION_ARROW_Y,
            PROGRESS_RIGHT_WIDTH,
            PROGRESS_RIGHT_HEIGHT,
            ReductionRecipeCategory.RECIPE_TYPE
        )
        registration.addRecipeClickArea(
            GuiVacuumArcFurnace::class.java,
            VACUUM_ARC_ARROW_X,
            VACUUM_ARC_ARROW_Y,
            PROGRESS_RIGHT_WIDTH,
            PROGRESS_RIGHT_HEIGHT,
            VacuumArcRecipeCategory.RECIPE_TYPE
        )
        // ADDED: 真空精密加工機の進行矢印クリック領域を登録
        registration.addRecipeClickArea(
            GuiPrecisionFabricator::class.java,
            PRECISION_FABRICATOR_ARROW_X,
            PRECISION_FABRICATOR_ARROW_Y,
            PROGRESS_RIGHT_WIDTH,
            PROGRESS_RIGHT_HEIGHT,
            PrecisionFabricatingRecipeCategory.RECIPE_TYPE
        )
        // ADDED: 高温電解槽の進行矢印および中央温度スクリーンクリック領域を登録
        registration.addRecipeClickArea(
            GuiHighTempElectrolyzer::class.java,
            HIGH_TEMP_ELECTROLYZER_ARROW_X,
            HIGH_TEMP_ELECTROLYZER_ARROW_Y,
            PROGRESS_RIGHT_WIDTH,
            PROGRESS_RIGHT_HEIGHT,
            HighTempElectrolysisRecipeCategory.RECIPE_TYPE
        )
        registration.addRecipeClickArea(
            GuiHighTempElectrolyzer::class.java,
            HIGH_TEMP_ELECTROLYZER_SCREEN_X,
            HIGH_TEMP_ELECTROLYZER_SCREEN_Y,
            HIGH_TEMP_ELECTROLYZER_SCREEN_WIDTH,
            HIGH_TEMP_ELECTROLYZER_SCREEN_HEIGHT,
            HighTempElectrolysisRecipeCategory.RECIPE_TYPE
        )
    }
}
