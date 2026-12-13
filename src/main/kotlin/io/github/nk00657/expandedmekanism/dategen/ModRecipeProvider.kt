package io.github.nk00657.expandedmekanism.dategen

import io.github.nk00657.expandedmekanism.ExpandedMekanism
import io.github.nk00657.expandedmekanism.registry.ModFluids
import io.github.nk00657.expandedmekanism.registry.ModGases
// ADDED: 蒸留塔レシピのアイテム出力(PETROLEUM_COKE)参照のためModItemsとItemStackをインポート
import io.github.nk00657.expandedmekanism.registry.ModItems
import mekanism.api.datagen.recipe.builder.PressurizedReactionRecipeBuilder
import mekanism.api.datagen.recipe.builder.RotaryRecipeBuilder
import mekanism.api.recipes.ingredients.creator.IngredientCreatorAccess
// ADDED: 重合レシピのETHENE参照と鋼鉄インゴットタグ参照のためMekanismGases/MekanismTagsをインポート
import mekanism.common.registries.MekanismGases
import mekanism.common.tags.MekanismTags
import net.minecraft.data.PackOutput
import net.minecraft.data.recipes.FinishedRecipe
// ADDED: 作業台クラフトレシピ生成のためRecipeCategoryとShapedRecipeBuilderをインポート
import net.minecraft.data.recipes.RecipeCategory
import net.minecraft.data.recipes.RecipeProvider
import net.minecraft.data.recipes.ShapedRecipeBuilder
import net.minecraft.resources.ResourceLocation
import net.minecraft.tags.ItemTags
import net.minecraft.world.item.ItemStack
import net.minecraftforge.fluids.FluidStack
import java.util.function.Consumer

class ModRecipeProvider(
    output: PackOutput
) : RecipeProvider(output){
    override fun buildRecipes(consumer: Consumer<FinishedRecipe>) {
        // ADDED: 蒸留塔のDataGenレシピ生成を追加
        buildDistillationRecipes(consumer)
        buildThermalCrackingRecipes(consumer)
        buildRotaryRecipes(consumer)
        // ADDED: 重合反応槽および高分子中間素材のクラフトレシピ生成を追加
        buildPolymerizingRecipes(consumer)
        buildCraftingRecipes(consumer)
    }

    // ADDED: 蒸留塔（Distillation Controller）向けの標準分留・高温コークス化レシピを生成
    private fun buildDistillationRecipes(consumer: Consumer<FinishedRecipe>) {
        // 10: 1回あたりの原油消費量(mB), 1: アスファルト生成量(mB), 2: その他各留分の生成量(mB)
        // 600.0..700.0: 通常分留が行われる温度帯(K)
        DistillationRecipeBuilder.distilling(
            input = IngredientCreatorAccess.fluid().from(ModFluids.CRUDE_OIL.stillFluid, 10),
            fluidOutputs = listOf(
                FluidStack(ModFluids.ASPHALT.stillFluid, 1),
                FluidStack(ModFluids.HEAVY_OIL.stillFluid, 2),
                FluidStack(ModFluids.LIGHT_OIL.stillFluid, 2),
                FluidStack(ModFluids.KEROSENE.stillFluid, 2),
                FluidStack(ModFluids.NAPHTHA.stillFluid, 2),
                FluidStack(ModFluids.GASOLINE.stillFluid, 2)
            ),
            minTemperature = 600.0,
            maxTemperature = 700.0
        ).build(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "distillation/crude_oil"))

        // 700.0: 高温熱分解により石油コークスが生成される最低温度(K)、1: 生成個数
        val petroleumCoke = ModItems.PETROLEUM_COKE?.get()
            ?: error("PETROLEUM_COKE item is not registered.")
        DistillationRecipeBuilder.distilling(
            input = IngredientCreatorAccess.fluid().from(ModFluids.CRUDE_OIL.stillFluid, 10),
            itemOutput = ItemStack(petroleumCoke, 1),
            minTemperature = 700.0
        ).build(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "distillation/crude_oil_coke"))
    }

    private fun buildThermalCrackingRecipes(consumer: Consumer<FinishedRecipe>){
        ThermalCrackingRecipeBuilder.cracking(
            input = IngredientCreatorAccess.fluid().from(ModFluids.NAPHTHA.stillFluid, 10),
            leftGasOutput = ModGases.METHANE.getStack(10L),
            rightGasOutput = ModGases.ETHANE.getStack(10L),
            minTemperature = 800.0,
            heatConsumption = 50.0
        ).build(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "thermal_cracking/naphtha"))
        ThermalCrackingRecipeBuilder.cracking(
            input = IngredientCreatorAccess.fluid().from(ModFluids.LIGHT_OIL.stillFluid, 10),
            leftGasOutput = ModGases.ETHANE.getStack(10L),
            rightGasOutput = ModGases.PROPANE.getStack(10L),
            minTemperature = 900.0,
            heatConsumption = 100.0
        ).build(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "thermal_cracking/light_oil"))
        ThermalCrackingRecipeBuilder.cracking(
            input = IngredientCreatorAccess.fluid().from(ModFluids.HEAVY_OIL.stillFluid, 10),
            leftGasOutput = ModGases.PROPANE.getStack(10L),
            rightGasOutput = ModGases.BUTANE.getStack(10L),
            minTemperature = 1000.0,
            heatConsumption = 150.0
        ).build(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "thermal_cracking/heavy_oil"))
    }
    private fun buildRotaryRecipes(consumer: Consumer<FinishedRecipe>){
        RotaryRecipeBuilder.rotary(
            IngredientCreatorAccess.fluid().from(ModFluids.GASOLINE.stillFluid, 1),
            IngredientCreatorAccess.gas().from(ModGases.GASOLINE.get(), 1),
            ModGases.GASOLINE.getStack(1),
            FluidStack(ModFluids.GASOLINE.stillFluid, 1)
        ).build(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "rotary/gasoline"))
    }

    // ADDED: 重合反応槽（Polymerizer）用の初期レシピ3種を生成
    private fun buildPolymerizingRecipes(consumer: Consumer<FinishedRecipe>) {
        // 100: 重油消費量(mB), 50: ブタンガス消費量(mB), 2: 合成ゴム生成数, 100: 基本処理tick数
        PolymerizingRecipeBuilder.polymerizing(
            fluidInput = IngredientCreatorAccess.fluid().from(ModFluids.HEAVY_OIL.stillFluid, 100),
            gasInput = IngredientCreatorAccess.gas().from(ModGases.BUTANE.get(), 50L),
            output = ItemStack(ModItems.SYNTHETIC_RUBBER.get(), 2),
            duration = 100
        ).build(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "polymerizing/synthetic_rubber"))

        // 100: ナフサ消費量(mB), 50: エチレンガス消費量(mB), 2: 高性能プラスチック生成数, 100: 基本処理tick数
        PolymerizingRecipeBuilder.polymerizing(
            fluidInput = IngredientCreatorAccess.fluid().from(ModFluids.NAPHTHA.stillFluid, 100),
            gasInput = IngredientCreatorAccess.gas().from(MekanismGases.ETHENE.get(), 50L),
            output = ItemStack(ModItems.HIGH_PERFORMANCE_PLASTIC.get(), 2),
            duration = 100
        ).build(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "polymerizing/high_performance_plastic_from_naphtha"))

        // 100: 軽油消費量(mB), 50: プロパンガス消費量(mB), 1: 高性能プラスチック生成数, 100: 基本処理tick数
        PolymerizingRecipeBuilder.polymerizing(
            fluidInput = IngredientCreatorAccess.fluid().from(ModFluids.LIGHT_OIL.stillFluid, 100),
            gasInput = IngredientCreatorAccess.gas().from(ModGases.PROPANE.get(), 50L),
            output = ItemStack(ModItems.HIGH_PERFORMANCE_PLASTIC.get(), 1),
            duration = 100
        ).build(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "polymerizing/high_performance_plastic_from_light_oil"))
    }

    // ADDED: 高分子化学中間素材の作業台クラフトレシピ（断熱材・高圧パッキン）を生成
    private fun buildCraftingRecipes(consumer: Consumer<FinishedRecipe>) {
        // 2: 1回のクラフトでの断熱材生成数
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.THERMAL_INSULATION.get(), 2)
            .pattern("PPP")
            .pattern("RWR")
            .pattern("PPP")
            .define('P', ModItems.HIGH_PERFORMANCE_PLASTIC.get())
            .define('R', ModItems.SYNTHETIC_RUBBER.get())
            .define('W', ItemTags.WOOL)
            .unlockedBy("has_synthetic_rubber", has(ModItems.SYNTHETIC_RUBBER.get()))
            .unlockedBy("has_high_performance_plastic", has(ModItems.HIGH_PERFORMANCE_PLASTIC.get()))
            .save(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "thermal_insulation"))

        // 2: 1回のクラフトでの高圧パッキン生成数
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.HIGH_PRESSURE_PACKING.get(), 2)
            .pattern("RPR")
            .pattern("PSP")
            .pattern("RPR")
            .define('R', ModItems.SYNTHETIC_RUBBER.get())
            .define('P', ModItems.HIGH_PERFORMANCE_PLASTIC.get())
            .define('S', MekanismTags.Items.INGOTS_STEEL)
            .unlockedBy("has_synthetic_rubber", has(ModItems.SYNTHETIC_RUBBER.get()))
            .unlockedBy("has_high_performance_plastic", has(ModItems.HIGH_PERFORMANCE_PLASTIC.get()))
            .save(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "high_pressure_packing"))
    }
}