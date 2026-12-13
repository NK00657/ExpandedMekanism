package io.github.nk00657.expandedmekanism.dategen

import io.github.nk00657.expandedmekanism.ExpandedMekanism
// ADDED: 鉱石5種・ブロック・スラリー参照のためOreResource/ModBlocks/ModSlurriesとMekanism 5倍化レシピビルダー群をインポート
import io.github.nk00657.expandedmekanism.common.resource.OreResource
import io.github.nk00657.expandedmekanism.registry.ModBlocks
import io.github.nk00657.expandedmekanism.registry.ModFluids
import io.github.nk00657.expandedmekanism.registry.ModGases
// ADDED: 蒸留塔レシピのアイテム出力(PETROLEUM_COKE)参照のためModItemsとItemStackをインポート
import io.github.nk00657.expandedmekanism.registry.ModItems
import io.github.nk00657.expandedmekanism.registry.ModSlurries
import mekanism.api.chemical.slurry.SlurryStack
import mekanism.api.datagen.recipe.builder.ChemicalCrystallizerRecipeBuilder
import mekanism.api.datagen.recipe.builder.ChemicalDissolutionRecipeBuilder
import mekanism.api.datagen.recipe.builder.FluidSlurryToSlurryRecipeBuilder
import mekanism.api.datagen.recipe.builder.ItemStackChemicalToItemStackRecipeBuilder
import mekanism.api.datagen.recipe.builder.ItemStackToItemStackRecipeBuilder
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
import net.minecraft.data.recipes.ShapelessRecipeBuilder
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder
import net.minecraft.resources.ResourceLocation
import net.minecraft.tags.FluidTags
import net.minecraft.tags.ItemTags
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.crafting.Ingredient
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
        // ADDED: 新鉱石5種の精錬（チタン除外）・圧縮クラフト・Mekanism 5倍化・塩化マグネシウム再生レシピを追加
        buildOreSmeltingAndCraftingRecipes(consumer)
        buildOreProcessingRecipes(consumer)
        buildKrollPrecursorRecipes(consumer)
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

    // ADDED: 新鉱石5種の精錬・ブラスト（チタンは除外）と圧縮・展開クラフトレシピを生成
    private fun buildOreSmeltingAndCraftingRecipes(consumer: Consumer<FinishedRecipe>) {
        OreResource.entries.forEach { resource ->
            val name = resource.registryName
            val oreBlock = ModBlocks.ORES.getValue(resource).block
            val rawBlock = ModBlocks.RAW_BLOCKS.getValue(resource).block
            val storageBlock = ModBlocks.STORAGE_BLOCKS.getValue(resource).block
            val rawOre = ModItems.RAW_ORES.getValue(resource).get()
            val ingot = ModItems.INGOTS.getValue(resource).get()
            val nugget = ModItems.NUGGETS.getValue(resource).get()
            val dust = ModItems.DUSTS.getValue(resource).get()

            // 1. 直接精錬（allowDirectSmelting == true のみ、TITANIUMはクロール法専用のため生成しない）
            if (resource.allowDirectSmelting) {
                // 0.7f: 鉱石・原石の標準経験値, 0.35f: 粉の標準経験値
                // 200: かまど標準精錬tick, 100: 溶鉱炉標準精錬tick
                addSmeltingAndBlasting(
                    consumer = consumer,
                    input = Ingredient.of(resource.oreTag),
                    output = ingot,
                    experience = 0.7f,
                    unlockName = "has_${name}_ore",
                    unlockItem = oreBlock,
                    recipeSuffix = "${name}_ingot_from_ore"
                )
                addSmeltingAndBlasting(
                    consumer = consumer,
                    input = Ingredient.of(resource.rawMaterialTag),
                    output = ingot,
                    experience = 0.7f,
                    unlockName = "has_raw_${name}",
                    unlockItem = rawOre,
                    recipeSuffix = "${name}_ingot_from_raw"
                )
                addSmeltingAndBlasting(
                    consumer = consumer,
                    input = Ingredient.of(resource.dustTag),
                    output = ingot,
                    experience = 0.35f,
                    unlockName = "has_${name}_dust",
                    unlockItem = dust,
                    recipeSuffix = "${name}_ingot_from_dust"
                )
            }

            // 2. 圧縮・展開クラフト（全5リソース共通）
            // インゴット 9個 ⇄ 金属ブロック 1個
            ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, storageBlock)
                .pattern("###")
                .pattern("###")
                .pattern("###")
                .define('#', resource.ingotTag)
                .unlockedBy("has_${name}_ingot", has(ingot))
                .save(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "crafting/${name}_block_from_ingots"))

            ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ingot, 9)
                .requires(resource.storageBlockTag)
                .unlockedBy("has_${name}_block", has(storageBlock))
                .save(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "crafting/${name}_ingot_from_block"))

            // ナゲット 9個 ⇄ インゴット 1個
            ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ingot)
                .pattern("###")
                .pattern("###")
                .pattern("###")
                .define('#', resource.nuggetTag)
                .unlockedBy("has_${name}_nugget", has(nugget))
                .save(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "crafting/${name}_ingot_from_nuggets"))

            ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, nugget, 9)
                .requires(resource.ingotTag)
                .unlockedBy("has_${name}_ingot", has(ingot))
                .save(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "crafting/${name}_nugget_from_ingot"))

            // 原石 9個 ⇄ 原石ブロック 1個
            ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, rawBlock)
                .pattern("###")
                .pattern("###")
                .pattern("###")
                .define('#', resource.rawMaterialTag)
                .unlockedBy("has_raw_${name}", has(rawOre))
                .save(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "crafting/raw_${name}_block_from_raw"))

            ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, rawOre, 9)
                .requires(resource.rawStorageBlockTag)
                .unlockedBy("has_raw_${name}_block", has(rawBlock))
                .save(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "crafting/raw_${name}_from_block"))
        }
    }

    private fun addSmeltingAndBlasting(
        consumer: Consumer<FinishedRecipe>,
        input: Ingredient,
        output: net.minecraft.world.level.ItemLike,
        experience: Float,
        unlockName: String,
        unlockItem: net.minecraft.world.level.ItemLike,
        recipeSuffix: String
    ) {
        // 200: バニラかまど標準時間(10秒)
        SimpleCookingRecipeBuilder.smelting(input, RecipeCategory.MISC, output, experience, 200)
            .unlockedBy(unlockName, has(unlockItem))
            .save(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "smelting/$recipeSuffix"))

        // 100: バニラ溶鉱炉標準時間(5秒)
        SimpleCookingRecipeBuilder.blasting(input, RecipeCategory.MISC, output, experience, 100)
            .unlockedBy(unlockName, has(unlockItem))
            .save(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "blasting/$recipeSuffix"))
    }

    // ADDED: Mekanism 標準 5倍化ライン全工程のレシピを生成（全5リソース共通、数値はMekanism標準比率に準拠）
    private fun buildOreProcessingRecipes(consumer: Consumer<FinishedRecipe>) {
        val itemCreator = IngredientCreatorAccess.item()
        val fluidCreator = IngredientCreatorAccess.fluid()
        val gasCreator = IngredientCreatorAccess.gas()
        val slurryCreator = IngredientCreatorAccess.slurry()

        OreResource.entries.forEach { resource ->
            val name = resource.registryName
            val slurryRO = ModSlurries.ORE_SLURRIES.getValue(resource)
            val dirtySlurry = slurryRO.dirtySlurry
            val cleanSlurry = slurryRO.cleanSlurry

            val crystal = ModItems.CRYSTALS.getValue(resource).get()
            val shard = ModItems.SHARDS.getValue(resource).get()
            val clump = ModItems.CLUMPS.getValue(resource).get()
            val dirtyDust = ModItems.DIRTY_DUSTS.getValue(resource).get()
            val dust = ModItems.DUSTS.getValue(resource).get()

            // ① 化学溶解室（鉱石・原石・原石ブロック ＋ 硫酸 → 汚れたスラリ）
            // 1L硫酸＋鉱石1 → 1000mB、1L硫酸＋原石3 → 2000mB、2L硫酸＋原石ブロック1 → 6000mB
            ChemicalDissolutionRecipeBuilder.dissolution(
                itemCreator.from(resource.oreTag, 1),
                gasCreator.from(MekanismGases.SULFURIC_ACID, 1L),
                SlurryStack(dirtySlurry, 1000L)
            ).build(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "processing/$name/slurry/dirty/from_ore"))

            ChemicalDissolutionRecipeBuilder.dissolution(
                itemCreator.from(resource.rawMaterialTag, 3),
                gasCreator.from(MekanismGases.SULFURIC_ACID, 1L),
                SlurryStack(dirtySlurry, 2000L)
            ).build(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "processing/$name/slurry/dirty/from_raw_ore"))

            ChemicalDissolutionRecipeBuilder.dissolution(
                itemCreator.from(resource.rawStorageBlockTag, 1),
                gasCreator.from(MekanismGases.SULFURIC_ACID, 2L),
                SlurryStack(dirtySlurry, 6000L)
            ).build(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "processing/$name/slurry/dirty/from_raw_block"))

            // ② 化学洗浄機（汚れたスラリ 1mB ＋ 水 5mB → 綺麗なスラリ 1mB）
            FluidSlurryToSlurryRecipeBuilder.washing(
                fluidCreator.from(FluidTags.WATER, 5),
                slurryCreator.from(dirtySlurry, 1L),
                SlurryStack(cleanSlurry, 1L)
            ).build(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "processing/$name/slurry/clean"))

            // ③ 化学結晶化機（綺麗なスラリ 200mB → 結晶 1個）
            ChemicalCrystallizerRecipeBuilder.crystallizing(
                slurryCreator.from(cleanSlurry, 200L),
                ItemStack(crystal, 1)
            ).build(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "processing/$name/crystal/from_slurry"))

            // ④ 化学注入室（結晶・鉱石・原石・原石ブロック ＋ 塩化水素 → 欠片）
            ItemStackChemicalToItemStackRecipeBuilder.injecting(
                itemCreator.from(resource.crystalTag, 1),
                gasCreator.from(MekanismGases.HYDROGEN_CHLORIDE, 1L),
                ItemStack(shard, 1)
            ).build(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "processing/$name/shard/from_crystal"))

            ItemStackChemicalToItemStackRecipeBuilder.injecting(
                itemCreator.from(resource.oreTag, 1),
                gasCreator.from(MekanismGases.HYDROGEN_CHLORIDE, 1L),
                ItemStack(shard, 4)
            ).build(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "processing/$name/shard/from_ore"))

            ItemStackChemicalToItemStackRecipeBuilder.injecting(
                itemCreator.from(resource.rawMaterialTag, 3),
                gasCreator.from(MekanismGases.HYDROGEN_CHLORIDE, 1L),
                ItemStack(shard, 8)
            ).build(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "processing/$name/shard/from_raw_ore"))

            ItemStackChemicalToItemStackRecipeBuilder.injecting(
                itemCreator.from(resource.rawStorageBlockTag, 1),
                gasCreator.from(MekanismGases.HYDROGEN_CHLORIDE, 2L),
                ItemStack(shard, 24)
            ).build(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "processing/$name/shard/from_raw_block"))

            // ⑤ 化学浄化室（欠片・鉱石・原石・原石ブロック ＋ 酸素 → 塊）
            ItemStackChemicalToItemStackRecipeBuilder.purifying(
                itemCreator.from(resource.shardTag, 1),
                gasCreator.from(MekanismGases.OXYGEN, 1L),
                ItemStack(clump, 1)
            ).build(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "processing/$name/clump/from_shard"))

            ItemStackChemicalToItemStackRecipeBuilder.purifying(
                itemCreator.from(resource.oreTag, 1),
                gasCreator.from(MekanismGases.OXYGEN, 1L),
                ItemStack(clump, 3)
            ).build(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "processing/$name/clump/from_ore"))

            ItemStackChemicalToItemStackRecipeBuilder.purifying(
                itemCreator.from(resource.rawMaterialTag, 1),
                gasCreator.from(MekanismGases.OXYGEN, 1L),
                ItemStack(clump, 2)
            ).build(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "processing/$name/clump/from_raw_ore"))

            ItemStackChemicalToItemStackRecipeBuilder.purifying(
                itemCreator.from(resource.rawStorageBlockTag, 1),
                gasCreator.from(MekanismGases.OXYGEN, 2L),
                ItemStack(clump, 18)
            ).build(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "processing/$name/clump/from_raw_block"))

            // ⑥ 粉砕機（塊 → 汚れた粉、インゴット → 粉）
            ItemStackToItemStackRecipeBuilder.crushing(
                itemCreator.from(resource.clumpTag, 1),
                ItemStack(dirtyDust, 1)
            ).build(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "processing/$name/dirty_dust/from_clump"))

            ItemStackToItemStackRecipeBuilder.crushing(
                itemCreator.from(resource.ingotTag, 1),
                ItemStack(dust, 1)
            ).build(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "processing/$name/dust/from_ingot"))

            // ⑦ 濃縮室（汚れた粉・鉱石・原石・原石ブロック → 粉）
            ItemStackToItemStackRecipeBuilder.enriching(
                itemCreator.from(resource.dirtyDustTag, 1),
                ItemStack(dust, 1)
            ).build(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "processing/$name/dust/from_dirty_dust"))

            ItemStackToItemStackRecipeBuilder.enriching(
                itemCreator.from(resource.oreTag, 1),
                ItemStack(dust, 2)
            ).build(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "processing/$name/dust/from_ore"))

            ItemStackToItemStackRecipeBuilder.enriching(
                itemCreator.from(resource.rawMaterialTag, 3),
                ItemStack(dust, 4)
            ).build(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "processing/$name/dust/from_raw_ore"))

            ItemStackToItemStackRecipeBuilder.enriching(
                itemCreator.from(resource.rawStorageBlockTag, 1),
                ItemStack(dust, 12)
            ).build(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "processing/$name/dust/from_raw_block"))
        }
    }

    // ADDED: クロール法先行レシピとして、塩化マグネシウムからマグネシウム粉と塩素ガスを再生するPRCレシピを登録
    private fun buildKrollPrecursorRecipes(consumer: Consumer<FinishedRecipe>) {
        val magnesiumDust = ModItems.DUSTS.getValue(OreResource.MAGNESIUM).get()
        // 1: 塩化マグネシウム粉の消費数, 100: 水・酸素消費量(mB)および反応時間(tick), 200: 塩素ガス回収量(mB)
        PressurizedReactionRecipeBuilder.reaction(
            IngredientCreatorAccess.item().from(ModItems.MAGNESIUM_CHLORIDE_DUST.get(), 1),
            IngredientCreatorAccess.fluid().from(FluidTags.WATER, 100),
            IngredientCreatorAccess.gas().from(MekanismGases.OXYGEN.get(), 100L),
            100,
            ItemStack(magnesiumDust, 1),
            MekanismGases.CHLORINE.getStack(200L)
        ).build(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "reaction/magnesium_chloride_recovery"))
    }
}