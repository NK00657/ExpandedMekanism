package io.github.nk00657.expandedmekanism.dategen

// ADDED: 鉱石5種・ブロック・スラリー参照のためOreResource/ModBlocks/ModSlurriesとMekanism 5倍化レシピビルダー群をインポート
// ADDED: 蒸留塔レシピのアイテム出力(PETROLEUM_COKE)参照のためModItemsとItemStackをインポート
// ADDED: 重合レシピのETHENE参照と鋼鉄インゴットタグ参照のためMekanismGases/MekanismTagsをインポート
// ADDED: 作業台クラフトレシピ生成のためRecipeCategoryとShapedRecipeBuilderをインポート
import io.github.nk00657.expandedmekanism.ExpandedMekanism
import io.github.nk00657.expandedmekanism.common.resource.OreResource
import io.github.nk00657.expandedmekanism.registry.*
import mekanism.api.chemical.slurry.SlurryStack
import mekanism.api.datagen.recipe.builder.*
import mekanism.api.math.FloatingLong
import mekanism.api.recipes.ingredients.creator.IngredientCreatorAccess
import mekanism.common.registries.MekanismBlocks
import mekanism.common.registries.MekanismGases
import mekanism.common.registries.MekanismItems
import mekanism.common.tags.MekanismTags
import net.minecraft.data.PackOutput
import net.minecraft.data.recipes.*
import net.minecraft.resources.ResourceLocation
import net.minecraft.tags.FluidTags
import net.minecraft.tags.ItemTags
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.item.crafting.Ingredient
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.material.Fluids
import net.minecraftforge.common.Tags
import net.minecraftforge.fluids.FluidStack
import java.util.function.Consumer

@Suppress("DEPRECATION")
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
        // ADDED: V2チタン精錬ライン（塩化・蒸留・溶融・還元・真空アーク・凝縮・回収・機械クラフト）を追加
        buildTitaniumLineRecipes(consumer)
        // ADDED: T6向け中間素材3種（炭化タングステン・ネオジム磁石・エアロゲル）のレシピを追加
        buildTranscendentIntermediateRecipes(consumer)
        // ADDED: T6「超越（Transcendent）」基盤レシピ（極限合金・超越制御回路・拡張筐体）を追加
        buildTranscendentFoundationRecipes(consumer)
        // ADDED: 高温電解槽（ホール・エルー法 / 塩化マグネシウム電解回収）およびアルミニウム精錬レシピを追加
        buildHighTempElectrolysisAndAluminumRecipes(consumer)
        buildMachineCraftingRecipes(consumer)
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

        // ADDED: 液体粗四塩化チタンの蒸留精製レシピ（液体精製四塩化チタン＋精製不純物スラグ）
        // 100: 粗TiCl4消費量(mB), 90: 精製TiCl4生成量(mB), 1: 精製不純物スラグ副生数
        // 420.0: TiCl4の沸点(409.5K)をわずかに上回る蒸留温度(K), 40.0: 消費熱量(J)
        DistillationRecipeBuilder.distilling(
            input = IngredientCreatorAccess.fluid().from(ModFluids.LIQUID_CRUDE_TITANIUM_TETRACHLORIDE.stillFluid, 100),
            fluidOutputs = listOf(
                FluidStack(ModFluids.LIQUID_PURIFIED_TITANIUM_TETRACHLORIDE.stillFluid, 90)
            ),
            itemOutput = ItemStack(ModItems.IMPURITY_SLAG.get(), 1),
            minTemperature = 420.0,
            heatConsumption = 40.0
        ).build(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "distillation/crude_titanium_tetrachloride"))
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

        // ADDED: 粗四塩化チタンおよび精製四塩化チタンのガス ⇄ 液体 双方向変換レシピ
        RotaryRecipeBuilder.rotary(
            IngredientCreatorAccess.fluid().from(ModFluids.LIQUID_CRUDE_TITANIUM_TETRACHLORIDE.stillFluid, 1),
            IngredientCreatorAccess.gas().from(ModGases.CRUDE_TITANIUM_TETRACHLORIDE.get(), 1),
            ModGases.CRUDE_TITANIUM_TETRACHLORIDE.getStack(1),
            FluidStack(ModFluids.LIQUID_CRUDE_TITANIUM_TETRACHLORIDE.stillFluid, 1)
        ).build(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "rotary/crude_titanium_tetrachloride"))

        RotaryRecipeBuilder.rotary(
            IngredientCreatorAccess.fluid().from(ModFluids.LIQUID_PURIFIED_TITANIUM_TETRACHLORIDE.stillFluid, 1),
            IngredientCreatorAccess.gas().from(ModGases.PURIFIED_TITANIUM_TETRACHLORIDE.get(), 1),
            ModGases.PURIFIED_TITANIUM_TETRACHLORIDE.getStack(1),
            FluidStack(ModFluids.LIQUID_PURIFIED_TITANIUM_TETRACHLORIDE.stillFluid, 1)
        ).build(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "rotary/purified_titanium_tetrachloride"))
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

        // ADDED: 溶融塩化マグネシウムからマグネシウム粉と塩素ガスを直接還元回収するクローズドループPRCレシピ
        // 200: 溶融MgCl2消費量(mB), 100: 酸素消費量(mB)および反応時間(tick), 2: マグネシウム粉回収数, 200: 塩素ガス回収量(mB)
        PressurizedReactionRecipeBuilder.reaction(
            IngredientCreatorAccess.item().from(ItemTags.COALS, 1),
            IngredientCreatorAccess.fluid().from(ModFluids.MOLTEN_MAGNESIUM_CHLORIDE.stillFluid, 200),
            IngredientCreatorAccess.gas().from(MekanismGases.OXYGEN.get(), 100L),
            100,
            ItemStack(magnesiumDust, 2),
            MekanismGases.CHLORINE.getStack(200L)
        ).energyRequired(FloatingLong.createConst(500.0))
            .build(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "reaction/molten_magnesium_chloride_recovery"))

        // ADDED: 塩水（Brine）＋塩からマグネシウム粉と塩素ガスを抽出する入手ルートPRCレシピ
        // 200: 塩水消費量(mB), 100: 水素消費量(mB)および反応時間(tick), 1: マグネシウム粉生成数, 100: 塩素ガス副生量(mB)
        PressurizedReactionRecipeBuilder.reaction(
            IngredientCreatorAccess.item().from(MekanismItems.SALT.get(), 1),
            IngredientCreatorAccess.fluid().from(MekanismTags.Fluids.BRINE, 200),
            IngredientCreatorAccess.gas().from(MekanismGases.HYDROGEN.get(), 100L),
            100,
            ItemStack(magnesiumDust, 1),
            MekanismGases.CHLORINE.getStack(100L)
        ).energyRequired(FloatingLong.createConst(300.0))
            .build(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "reaction/magnesium_from_brine"))
    }

    // ADDED: V2チタン精錬ライン（塩化反応炉・溶融炉・還元炉・真空アーク溶解炉）のレシピを一括生成
    private fun buildTitaniumLineRecipes(consumer: Consumer<FinishedRecipe>) {
        val itemCreator = IngredientCreatorAccess.item()
        val fluidCreator = IngredientCreatorAccess.fluid()
        val gasCreator = IngredientCreatorAccess.gas()

        val petroleumCoke = ModItems.PETROLEUM_COKE?.get()
            ?: error("PETROLEUM_COKE item is not registered.")
        // 炭素源として石炭・木炭タグまたは石油コークスを受け入れる
        val carbonSource = itemCreator.createMulti(
            itemCreator.from(ItemTags.COALS, 1),
            itemCreator.from(petroleumCoke, 1)
        )

        // 1. 塩化反応炉（チタン粉・チタン原石 ＋ 炭素源 ＋ 塩素 → 粗四塩化チタンガス ＋ 一酸化炭素）
        // 200: 塩素消費・粗TiCl4生成・CO副生量(mB), 900.0/950.0: 必要反応温度(K), 60/80: 基本処理時間(tick)
        ChlorinationRecipeBuilder.chlorinating(
            mainInput = itemCreator.from(OreResource.TITANIUM.dustTag, 1),
            extraInput = carbonSource,
            gasInput = gasCreator.from(MekanismGases.CHLORINE.get(), 200L),
            mainGasOutput = ModGases.CRUDE_TITANIUM_TETRACHLORIDE.getStack(200L),
            byproductGasOutput = ModGases.CARBON_MONOXIDE.getStack(200L),
            minTemperature = 900.0,
            heatConsumption = 100.0,
            duration = 60
        ).build(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "chlorinating/crude_ticl4_from_dust"))

        ChlorinationRecipeBuilder.chlorinating(
            mainInput = itemCreator.from(OreResource.TITANIUM.rawMaterialTag, 1),
            extraInput = carbonSource,
            gasInput = gasCreator.from(MekanismGases.CHLORINE.get(), 200L),
            mainGasOutput = ModGases.CRUDE_TITANIUM_TETRACHLORIDE.getStack(200L),
            byproductGasOutput = ModGases.CARBON_MONOXIDE.getStack(200L),
            minTemperature = 950.0,
            heatConsumption = 120.0,
            duration = 80
        ).build(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "chlorinating/crude_ticl4_from_raw"))

        // 2. 溶融炉（マグネシウムインゴット/粉 → 溶融マグネシウム、塩化マグネシウム粉 → 溶融塩化マグネシウム）
        // 100: 1個あたりの溶融流体生成量(mB), 923.0/987.0: マグネシウム(923K)/塩化マグネシウム(987K)の融点基準
        MeltingRecipeBuilder.melting(
            input = itemCreator.from(OreResource.MAGNESIUM.ingotTag, 1),
            output = FluidStack(ModFluids.MOLTEN_MAGNESIUM.stillFluid, 100),
            minTemperature = 923.0,
            heatConsumption = 100.0,
            duration = 40
        ).build(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "melting/molten_magnesium_from_ingot"))

        MeltingRecipeBuilder.melting(
            input = itemCreator.from(OreResource.MAGNESIUM.dustTag, 1),
            output = FluidStack(ModFluids.MOLTEN_MAGNESIUM.stillFluid, 100),
            minTemperature = 923.0,
            heatConsumption = 90.0,
            duration = 30
        ).build(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "melting/molten_magnesium_from_dust"))

        MeltingRecipeBuilder.melting(
            input = itemCreator.from(ModItems.MAGNESIUM_CHLORIDE_DUST.get(), 1),
            output = FluidStack(ModFluids.MOLTEN_MAGNESIUM_CHLORIDE.stillFluid, 100),
            minTemperature = 987.0,
            heatConsumption = 110.0,
            duration = 40
        ).build(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "melting/molten_magnesium_chloride"))

        // 3. 還元炉（クロール法：精製四塩化チタンガス 200mB ＋ 溶融マグネシウム 200mB → スポンジチタン 1 ＋ 溶融塩化マグネシウム 200mB）
        // 800.0: クロール法還元温度(K), 100: 処理所要時間(5秒)
        ReductionRecipeBuilder.reducing(
            gasInput = gasCreator.from(ModGases.PURIFIED_TITANIUM_TETRACHLORIDE.get(), 200L),
            fluidInput = fluidCreator.from(ModFluids.MOLTEN_MAGNESIUM.stillFluid, 200),
            itemOutput = ItemStack(ModItems.SPONGE_TITANIUM.get(), 1),
            fluidOutput = FluidStack(ModFluids.MOLTEN_MAGNESIUM_CHLORIDE.stillFluid, 200),
            minTemperature = 800.0,
            heatConsumption = 50.0,
            duration = 100
        ).build(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "reduction/sponge_titanium"))

        // 4. 真空アーク溶解炉（スポンジチタン → チタンインゴット）
        // 1600.0: 真空アーク溶解温度(K), 50L: 許容空気残量上限(mB), 200.0: 消費熱量(J), 120: 基本精錬時間(6秒)
        val titaniumIngot = ModItems.INGOTS.getValue(OreResource.TITANIUM).get()
        VacuumArcRecipeBuilder.vacuumArc(
            input = itemCreator.from(ModItems.SPONGE_TITANIUM.get(), 1),
            output = ItemStack(titaniumIngot, 1),
            minTemperature = 1600.0,
            maxAir = 50L,
            heatConsumption = 200.0,
            duration = 120
        ).build(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "vacuum_arc_melting/titanium_ingot"))
    }

    // ADDED: T6「超越（Transcendent）」向け中間素材3種（炭化タングステン・ネオジム磁石・エアロゲル）のレシピを生成
    private fun buildTranscendentIntermediateRecipes(consumer: Consumer<FinishedRecipe>) {
        val itemCreator = IngredientCreatorAccess.item()
        val fluidCreator = IngredientCreatorAccess.fluid()
        val gasCreator = IngredientCreatorAccess.gas()

        val petroleumCoke = ModItems.PETROLEUM_COKE?.get()
            ?: error("PETROLEUM_COKE item is not registered.")

        // 1. 炭化タングステン（真空アーク溶解炉：タングステン粉 ＋ 石油コークス → 炭化タングステン）
        // 1800.0: 超硬合金焼結温度(K), 50L: 許容空気残量上限(mB), 250.0: 消費熱量(J), 140: 基本精錬時間(7秒)
        VacuumArcRecipeBuilder.vacuumArc(
            inputs = listOf(
                itemCreator.from(OreResource.TUNGSTEN.dustTag, 1),
                itemCreator.from(petroleumCoke, 1)
            ),
            output = ItemStack(ModItems.TUNGSTEN_CARBIDE.get(), 1),
            minTemperature = 1800.0,
            maxAir = 50L,
            heatConsumption = 250.0,
            duration = 140
        ).build(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "vacuum_arc_melting/tungsten_carbide"))

        // 2. ネオジム磁石（真空アーク溶解炉：ネオジムインゴット/粉 ＋ 鋼鉄インゴット → ネオジム磁石）
        // 1400.0: 磁性合金焼結温度(K), 50L: 許容空気残量上限(mB), 180.0: 消費熱量(J), 120: 基本精錬時間(6秒)
        val neodymiumSource = itemCreator.createMulti(
            itemCreator.from(OreResource.NEODYMIUM.ingotTag, 1),
            itemCreator.from(OreResource.NEODYMIUM.dustTag, 1)
        )
        VacuumArcRecipeBuilder.vacuumArc(
            inputs = listOf(
                neodymiumSource,
                itemCreator.from(MekanismTags.Items.INGOTS_STEEL, 1)
            ),
            output = ItemStack(ModItems.NEODYMIUM_MAGNET.get(), 1),
            minTemperature = 1400.0,
            maxAir = 50L,
            heatConsumption = 180.0,
            duration = 120
        ).build(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "vacuum_arc_melting/neodymium_magnet"))

        // 3. エアロゲル（加圧反応室(PRC)：砂 ＋ ナフサ ＋ エタンガス → エアロゲル）
        // 200: 溶媒ナフサ消費量(mB), 100: 超臨界抽出用エタンガス消費量(mB)および反応時間(5秒), 1000.0: 追加消費電力(J)
        PressurizedReactionRecipeBuilder.reaction(
            itemCreator.from(Tags.Items.SAND, 1),
            fluidCreator.from(ModFluids.NAPHTHA.stillFluid, 200),
            gasCreator.from(ModGases.ETHANE.get(), 100L),
            100,
            ItemStack(ModItems.AEROGEL.get(), 1)
        ).energyRequired(FloatingLong.createConst(1000.0))
            .build(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "reaction/aerogel"))
    }

    // ADDED: T6「超越（Transcendent）」基盤（極限合金・超越制御回路・拡張筐体）のレシピを生成
    private fun buildTranscendentFoundationRecipes(consumer: Consumer<FinishedRecipe>) {
        val itemCreator = IngredientCreatorAccess.item()

        // 1. 極限合金（真空アーク溶解炉：チタンインゴット ＋ アルミニウムインゴット ＋ 原子合金 → 極限合金）
        // 2000.0: T6合金溶解温度(K), 50L: 許容空気残量上限(mB), 300.0: 消費熱量(J), 160: 基本精錬時間(8秒)
        val aluminumIngotTag = ItemTags.create(ResourceLocation("forge", "ingots/aluminum"))
        VacuumArcRecipeBuilder.vacuumArc(
            inputs = listOf(
                itemCreator.from(OreResource.TITANIUM.ingotTag, 1),
                itemCreator.from(aluminumIngotTag, 1),
                itemCreator.from(MekanismTags.Items.ALLOYS_ATOMIC, 1)
            ),
            output = ItemStack(ModItems.EXTREME_ALLOY.get(), 1),
            minTemperature = 2000.0,
            maxAir = 50L,
            heatConsumption = 300.0,
            duration = 160
        ).build(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "vacuum_arc_melting/extreme_alloy"))

        // 2. 超越制御回路（真空精密加工機：究極制御回路 ＋ エアロゲル ＋ 極限合金 ＋ 炭化タングステン → 超越制御回路）
        // 50L: 許容空気残量上限(mB), 200: 基本加工時間(10秒 @ 20TPS), 1.0: 基本電力倍率
        PrecisionFabricatingRecipeBuilder.fabricating(
            inputs = listOf(
                itemCreator.from(MekanismTags.Items.CIRCUITS_ULTIMATE, 1),
                itemCreator.from(ModItems.AEROGEL.get(), 1),
                itemCreator.from(ModItems.EXTREME_ALLOY.get(), 1),
                itemCreator.from(ModItems.TUNGSTEN_CARBIDE.get(), 1)
            ),
            output = ItemStack(ModItems.TRANSCENDENT_CONTROL_CIRCUIT.get(), 1),
            maxAir = 50L,
            duration = 200,
            energyMultiplier = FloatingLong.ONE
        ).build(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "precision_fabricating/transcendent_control_circuit"))

        // 3. 拡張筐体（作業台：四隅に炭化タングステン、外枠に極限合金、中央に鋼鉄製筐体）
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.EXPANDED_CASING.asItem(), 1)
            .pattern("TET")
            .pattern("ECE")
            .pattern("TET")
            .define('T', ModItems.TUNGSTEN_CARBIDE.get())
            .define('E', ModItems.EXTREME_ALLOY.get())
            .define('C', MekanismBlocks.STEEL_CASING.asItem())
            .unlockedBy("has_extreme_alloy", has(ModItems.EXTREME_ALLOY.get()))
            .save(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "crafting/expanded_casing"))
    }

    // ADDED: V2新規機械4種および空気ダクト・排気ベントの作業台クラフトレシピを生成
    private fun buildMachineCraftingRecipes(consumer: Consumer<FinishedRecipe>) {
        // 空気ダクト x8
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.AIR_DUCT.asItem(), 8)
            .pattern(" S ")
            .pattern("PBP")
            .pattern(" S ")
            .define('S', MekanismTags.Items.INGOTS_STEEL)
            .define('P', ModItems.HIGH_PRESSURE_PACKING.get())
            .define('B', Blocks.IRON_BARS)
            .unlockedBy("has_high_pressure_packing", has(ModItems.HIGH_PRESSURE_PACKING.get()))
            .save(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "crafting/air_duct"))

        // 排気ベント x1
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.AIR_VENT.asItem(), 1)
            .pattern("SBS")
            .pattern("BCB")
            .pattern("SBS")
            .define('S', MekanismTags.Items.INGOTS_STEEL)
            .define('B', Blocks.IRON_BARS)
            .define('C', MekanismBlocks.STEEL_CASING.asItem())
            .unlockedBy("has_air_duct", has(ModBlocks.AIR_DUCT.asItem()))
            .save(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "crafting/air_vent"))

        // 塩化反応炉 x1
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.CHLORINATION_REACTOR.asItem(), 1)
            .pattern("ACA")
            .pattern("IHI")
            .pattern("ASA")
            .define('A', MekanismTags.Items.ALLOYS_INFUSED)
            .define('C', MekanismTags.Items.CIRCUITS_ADVANCED)
            .define('I', ModItems.THERMAL_INSULATION.get())
            .define('H', MekanismBlocks.STEEL_CASING.asItem())
            .define('S', MekanismTags.Items.INGOTS_STEEL)
            .unlockedBy("has_thermal_insulation", has(ModItems.THERMAL_INSULATION.get()))
            .save(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "crafting/chlorination_reactor"))

        // 溶融炉 x1
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.MELTING_FURNACE.asItem(), 1)
            .pattern("IBI")
            .pattern("SCS")
            .pattern("IAI")
            .define('I', ModItems.THERMAL_INSULATION.get())
            .define('B', Blocks.BLAST_FURNACE)
            .define('S', MekanismTags.Items.INGOTS_STEEL)
            .define('C', MekanismBlocks.STEEL_CASING.asItem())
            .define('A', MekanismTags.Items.CIRCUITS_BASIC)
            .unlockedBy("has_thermal_insulation", has(ModItems.THERMAL_INSULATION.get()))
            .save(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "crafting/melting_furnace"))

        // 還元炉 x1
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.REDUCTION_FURNACE.asItem(), 1)
            .pattern("PCP")
            .pattern("AHA")
            .pattern("ISI")
            .define('P', ModItems.HIGH_PRESSURE_PACKING.get())
            .define('C', MekanismTags.Items.CIRCUITS_ELITE)
            .define('A', MekanismTags.Items.ALLOYS_REINFORCED)
            .define('H', MekanismBlocks.STEEL_CASING.asItem())
            .define('I', ModItems.THERMAL_INSULATION.get())
            .define('S', MekanismTags.Items.INGOTS_STEEL)
            .unlockedBy("has_high_pressure_packing", has(ModItems.HIGH_PRESSURE_PACKING.get()))
            .save(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "crafting/reduction_furnace"))

        // 真空アーク溶解炉 x1
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.VACUUM_ARC_FURNACE.asItem(), 1)
            .pattern("ECE")
            .pattern("PHP")
            .pattern("ITI")
            .define('E', MekanismTags.Items.ALLOYS_ATOMIC)
            .define('C', MekanismTags.Items.CIRCUITS_ULTIMATE)
            .define('P', ModItems.HIGH_PRESSURE_PACKING.get())
            .define('H', MekanismBlocks.STEEL_CASING.asItem())
            .define('I', ModItems.THERMAL_INSULATION.get())
            .define('T', ModBlocks.AIR_DUCT.asItem())
            .unlockedBy("has_sponge_titanium", has(ModItems.SPONGE_TITANIUM.get()))
            .save(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "crafting/vacuum_arc_furnace"))

        // ADDED: 真空精密加工機 x1（拡張筐体＋極限合金＋究極制御回路＋ネオジム磁石＋高圧パッキン＋空気ダクト）
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.PRECISION_FABRICATOR.asItem(), 1)
            .pattern("ECE")
            .pattern("MHM")
            .pattern("PTP")
            .define('E', ModItems.EXTREME_ALLOY.get())
            .define('C', MekanismTags.Items.CIRCUITS_ULTIMATE)
            .define('M', ModItems.NEODYMIUM_MAGNET.get())
            .define('H', ModBlocks.EXPANDED_CASING.asItem())
            .define('P', ModItems.HIGH_PRESSURE_PACKING.get())
            .define('T', ModBlocks.AIR_DUCT.asItem())
            .unlockedBy("has_expanded_casing", has(ModBlocks.EXPANDED_CASING.asItem()))
            .save(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "crafting/precision_fabricator"))

        // ADDED: 高温電解槽 x1（電解分離機＋鋼鉄製筐体＋断熱材＋強化合金＋エリート制御回路）
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.HIGH_TEMP_ELECTROLYZER.asItem(), 1)
            .pattern("ACA")
            .pattern("IHI")
            .pattern("SES")
            .define('A', MekanismTags.Items.ALLOYS_REINFORCED)
            .define('C', MekanismTags.Items.CIRCUITS_ELITE)
            .define('I', ModItems.THERMAL_INSULATION.get())
            .define('H', MekanismBlocks.STEEL_CASING.asItem())
            .define('S', MekanismTags.Items.INGOTS_STEEL)
            .define('E', MekanismBlocks.ELECTROLYTIC_SEPARATOR.asItem())
            .unlockedBy("has_thermal_insulation", has(ModItems.THERMAL_INSULATION.get()))
            .save(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "crafting/high_temp_electrolyzer"))
    }

    // ADDED: ボーキサイト〜バイヤー法〜高温電解槽（ホール・エルー法／塩化マグネシウム電解回収）〜アルミニウム加工レシピを生成
    private fun buildHighTempElectrolysisAndAluminumRecipes(consumer: Consumer<FinishedRecipe>) {
        val itemCreator = IngredientCreatorAccess.item()
        val fluidCreator = IngredientCreatorAccess.fluid()
        val gasCreator = IngredientCreatorAccess.gas()

        val bauxiteOreTag = ItemTags.create(ResourceLocation("forge", "ores/bauxite"))
        val bauxiteDustTag = ItemTags.create(ResourceLocation("forge", "dusts/bauxite"))
        val aluminaTag = ItemTags.create(ResourceLocation("forge", "dusts/alumina"))
        val cryoliteTag = ItemTags.create(ResourceLocation("forge", "dusts/cryolite"))
        val aluminumIngotTag = ItemTags.create(ResourceLocation("forge", "ingots/aluminum"))
        val aluminumNuggetTag = ItemTags.create(ResourceLocation("forge", "nuggets/aluminum"))
        val aluminumDustTag = ItemTags.create(ResourceLocation("forge", "dusts/aluminum"))

        val petroleumCoke = ModItems.PETROLEUM_COKE?.get()
            ?: error("PETROLEUM_COKE item is not registered.")
        val carbonAnode = itemCreator.createMulti(
            itemCreator.from(ItemTags.COALS, 1),
            itemCreator.from(petroleumCoke, 1)
        )

        // 0. ボーキサイト鉱石の粉砕・濃縮処理（鉱石 1 → ボーキサイトの粉 2）
        ItemStackToItemStackRecipeBuilder.enriching(
            itemCreator.from(bauxiteOreTag, 1),
            ItemStack(ModItems.BAUXITE_DUST.get(), 2)
        ).build(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "processing/bauxite/dust/from_ore_enriching"))

        ItemStackToItemStackRecipeBuilder.crushing(
            itemCreator.from(bauxiteOreTag, 1),
            ItemStack(ModItems.BAUXITE_DUST.get(), 2)
        ).build(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "processing/bauxite/dust/from_ore_crushing"))

        // 1-a. バイヤー法 Step 1（アルカリ浸出：還元炉）
        // ボーキサイトの粉 x2 ＋ 塩水 200mB ＋ 酸素 100mB → アルミン酸ナトリウム溶液 200mB ＋ 赤泥 x1
        // 450.0: 約177℃(バイヤー法の加圧アルカリ浸出温度帯), 60.0: 消費熱量(J), 80: 所要tick数(4秒)
        ReductionRecipeBuilder.reducing(
            itemInput = itemCreator.from(bauxiteDustTag, 2),
            gasInput = gasCreator.from(MekanismGases.OXYGEN.get(), 100L),
            fluidInput = fluidCreator.from(MekanismTags.Fluids.BRINE, 200),
            itemOutput = ItemStack(ModItems.RED_MUD.get(), 1),
            fluidOutput = FluidStack(ModFluids.SODIUM_ALUMINATE_SOLUTION.stillFluid, 200),
            minTemperature = 450.0,
            heatConsumption = 60.0,
            duration = 80
        ).build(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "reduction/sodium_aluminate_solution"))

        // 1-b. バイヤー法 Step 2（水酸化アルミニウム析出：還元炉）
        // アルミン酸ナトリウム溶液 200mB ＋ 水素 50mB → 水酸化アルミニウム x2 ＋ 水 100mB
        // 350.0: 約77℃(バイヤー法の析出温度帯), 30.0: 消費熱量(J), 80: 所要tick数(4秒)
        ReductionRecipeBuilder.reducing(
            gasInput = gasCreator.from(MekanismGases.HYDROGEN.get(), 50L),
            fluidInput = fluidCreator.from(ModFluids.SODIUM_ALUMINATE_SOLUTION.stillFluid, 200),
            itemOutput = ItemStack(ModItems.ALUMINUM_HYDROXIDE.get(), 2),
            fluidOutput = FluidStack(Fluids.WATER, 100),
            minTemperature = 350.0,
            heatConsumption = 30.0,
            duration = 80
        ).build(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "reduction/aluminum_hydroxide"))

        // 1-c. バイヤー法 Step 3（焙焼：かまど・溶鉱炉・通電精錬機で水酸化アルミニウム → アルミナ）
        addSmeltingAndBlasting(
            consumer = consumer,
            input = Ingredient.of(ModItems.ALUMINUM_HYDROXIDE.get()),
            output = ModItems.ALUMINA.get(),
            experience = 0.35f,
            unlockName = "has_aluminum_hydroxide",
            unlockItem = ModItems.ALUMINUM_HYDROXIDE.get(),
            recipeSuffix = "alumina_from_hydroxide"
        )

        // 1-d. 副産物「赤泥」の再資源化（酸化鉄抽出・粘土回収）
        ItemStackToItemStackRecipeBuilder.crushing(
            itemCreator.from(ModItems.RED_MUD.get(), 2),
            ItemStack(Items.IRON_NUGGET, 4)
        ).build(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "processing/red_mud/iron_nugget"))

        ItemStackToItemStackRecipeBuilder.enriching(
            itemCreator.from(ModItems.RED_MUD.get(), 1),
            ItemStack(Items.CLAY_BALL, 2)
        ).build(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "processing/red_mud/clay_ball"))

        // 2. 氷晶石生成（PRC: 雪ブロック x1 ＋ 塩水 200mB ＋ 塩化水素 100mB → 氷晶石 x2）
        // 100: 処理tick数(5秒), 400.0: 追加電力(J)
        PressurizedReactionRecipeBuilder.reaction(
            itemCreator.from(Items.SNOW_BLOCK, 1),
            fluidCreator.from(MekanismTags.Fluids.BRINE, 200),
            gasCreator.from(MekanismGases.HYDROGEN_CHLORIDE.get(), 100L),
            100,
            ItemStack(ModItems.CRYOLITE.get(), 2)
        ).energyRequired(FloatingLong.createConst(400.0))
            .build(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "reaction/cryolite"))

        // 3. ホール・エルー法（高温電解槽: アルミナ x2 ＋ 炭素陽極 x1 ＋ [触媒]氷晶石 x1(消費率5%) → 溶融アルミニウム 200mB ＋ 一酸化炭素 200mB）
        // 1250.0: ホール・エルー法電解温度(約977℃ = 1,250K), 200.0: 消費熱量(J), 120: 基本所要時間(6秒), 1.5: 高電力倍率(2,400 J/t)
        HighTempElectrolysisRecipeBuilder.electrolyzing(
            itemInputs = listOf(
                itemCreator.from(aluminaTag, 2),
                carbonAnode
            ),
            catalystInput = itemCreator.from(cryoliteTag, 1),
            catalystConsumeChance = 0.05,
            fluidOutput = FluidStack(ModFluids.MOLTEN_ALUMINUM.stillFluid, 200),
            gasOutput = ModGases.CARBON_MONOXIDE.getStack(200L),
            minTemperature = 1250.0,
            heatConsumption = 200.0,
            duration = 120,
            energyMultiplier = FloatingLong.createConst(1.5)
        ).build(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "high_temp_electrolysis/hall_heroult_aluminum"))

        // 4. 塩化マグネシウムの電解回収（高温電解槽: 溶融塩化マグネシウム 200mB → マグネシウムの粉 x2 ＋ 塩素 200mB）
        // 1000.0: 溶融塩化マグネシウム電解温度(K), 120.0: 消費熱量(J), 100: 基本所要時間(5秒)
        val magnesiumDust = ModItems.DUSTS.getValue(OreResource.MAGNESIUM).get()
        HighTempElectrolysisRecipeBuilder.electrolyzing(
            fluidInput = fluidCreator.from(ModFluids.MOLTEN_MAGNESIUM_CHLORIDE.stillFluid, 200),
            itemOutput = ItemStack(magnesiumDust, 2),
            gasOutput = MekanismGases.CHLORINE.getStack(200L),
            minTemperature = 1000.0,
            heatConsumption = 120.0,
            duration = 100,
            energyMultiplier = FloatingLong.ONE
        ).build(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "high_temp_electrolysis/magnesium_chloride_recovery"))

        // 5. 溶融アルミニウムの急冷凝固（PRC: 雪玉 x1 ＋ 溶融アルミニウム 100mB ＋ 酸素 20mB → アルミニウムインゴット x1）
        // 40: 冷却所要時間(2秒), 200.0: 追加電力(J)
        PressurizedReactionRecipeBuilder.reaction(
            itemCreator.from(Items.SNOWBALL, 1),
            fluidCreator.from(ModFluids.MOLTEN_ALUMINUM.stillFluid, 100),
            gasCreator.from(MekanismGases.OXYGEN.get(), 20L),
            40,
            ItemStack(ModItems.ALUMINUM_INGOT.get(), 1)
        ).energyRequired(FloatingLong.createConst(200.0))
            .build(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "reaction/aluminum_ingot_casting"))

        // 6. 溶融アルミニウムバケツの手動水冷クラフト（1000mB = インゴット10個、バケツ2個はクラフト残余で自動返却）
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.ALUMINUM_INGOT.get(), 10)
            .requires(ModFluids.MOLTEN_ALUMINUM.bucket)
            .requires(Items.WATER_BUCKET)
            .unlockedBy("has_molten_aluminum_bucket", has(ModFluids.MOLTEN_ALUMINUM.bucket))
            .save(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "crafting/aluminum_ingot_from_bucket"))

        // 7. アルミニウムインゴット・ナゲット・粉の溶融・粉砕・精錬・圧縮展開変換
        // 933.0: アルミニウムの融点(約660℃ = 933K)
        MeltingRecipeBuilder.melting(
            input = itemCreator.from(aluminumIngotTag, 1),
            output = FluidStack(ModFluids.MOLTEN_ALUMINUM.stillFluid, 100),
            minTemperature = 933.0,
            heatConsumption = 80.0,
            duration = 40
        ).build(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "melting/molten_aluminum_from_ingot"))

        MeltingRecipeBuilder.melting(
            input = itemCreator.from(aluminumDustTag, 1),
            output = FluidStack(ModFluids.MOLTEN_ALUMINUM.stillFluid, 100),
            minTemperature = 933.0,
            heatConsumption = 70.0,
            duration = 30
        ).build(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "melting/molten_aluminum_from_dust"))

        ItemStackToItemStackRecipeBuilder.crushing(
            itemCreator.from(aluminumIngotTag, 1),
            ItemStack(ModItems.ALUMINUM_DUST.get(), 1)
        ).build(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "processing/aluminum/dust/from_ingot"))

        addSmeltingAndBlasting(
            consumer = consumer,
            input = Ingredient.of(aluminumDustTag),
            output = ModItems.ALUMINUM_INGOT.get(),
            experience = 0.35f,
            unlockName = "has_aluminum_dust",
            unlockItem = ModItems.ALUMINUM_DUST.get(),
            recipeSuffix = "aluminum_ingot_from_dust"
        )

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.ALUMINUM_INGOT.get())
            .pattern("###")
            .pattern("###")
            .pattern("###")
            .define('#', aluminumNuggetTag)
            .unlockedBy("has_aluminum_nugget", has(ModItems.ALUMINUM_NUGGET.get()))
            .save(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "crafting/aluminum_ingot_from_nuggets"))

        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.ALUMINUM_NUGGET.get(), 9)
            .requires(aluminumIngotTag)
            .unlockedBy("has_aluminum_ingot", has(ModItems.ALUMINUM_INGOT.get()))
            .save(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "crafting/aluminum_nugget_from_ingot"))
    }
}