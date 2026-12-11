# Mekanism 10.4.0 × Kotlin for Forge DataGen 逆引きチートシート

> 本ドキュメントは **ExtendedMekanism** リポジトリの既存実装（`dategen/*`, `ModGases`, `ModFluids`, `ModBlocks`, `ThermalCrackingRecipe`）および Mekanism `1.20.1-10.4.0.14` の `mekanism.api.datagen.*` 実シグネチャに基づく逆引きリファレンスです。

---

## 目次
1. [DataGen 全体構成と実行方法](#1-datagen-全体構成と実行方法)
2. [逆引き早見表](#2-逆引き早見表)
3. [翻訳ファイル自動生成（`ModLanguageProvider` / `@Translation`）](#3-翻訳ファイル自動生成modlanguageprovider--translation)
4. [ブロックステート・モデル・アイテムモデル（流体・バケツ対応）](#4-ブロックステートモデルアイテムモデル流体バケツ対応)
5. [タグ生成（ブロックタグ ＆ Mekanism ケミカルタグ）](#5-タグ生成ブロックタグ--mekanism-ケミカルタグ)
6. [Mekanism レシピ DataGen（`IngredientCreatorAccess` と組み込みビルダー一覧）](#6-mekanism-レシピ-datageningredientcreatoraccess-と組み込みビルダー一覧)
7. [カスタム Mekanism レシピビルダーの自作（`ThermalCrackingRecipeBuilder` パターン）](#7-カスタム-mekanism-レシピビルダーの自作thermalcrackingrecipebuilder-パターン)
8. [ハマりポイント・注意点](#8-ハマりポイント注意点)

---

## 1. DataGen 全体構成と実行方法

### 1.1 `build.gradle` と出力先
- DataGen 出力先: `src/generated/resources/`（`sourceSets.main.resources { srcDir 'src/generated/resources' }` で自動取り込み）
- 既存リソース参照元: `src/main/resources/`

### 1.2 実行・検証コマンド（`AGENTS.md` 規約）
AI エージェントおよび開発時の検証では直接 `./gradlew` を叩かず、検証スクリプトを実行します：
```powershell
powershell -File scripts/verify-ai.ps1 -IncludeDataGen
```

### 1.3 エントリポイント（`dategen/DataGenerators.kt`）
> **注意（`AGENTS.md` 規約）:** パッケージ名 `dategen` およびメソッド名 `gatherDate` は既存仕様の綴りであり、リファクタリング・修正禁止です。

```kotlin
package io.github.nk00657.expandedmekanism.dategen

import io.github.nk00657.expandedmekanism.ExpandedMekanism
import net.minecraftforge.data.event.GatherDataEvent
import net.minecraftforge.eventbus.api.SubscribeEvent
import net.minecraftforge.fml.common.Mod

@Mod.EventBusSubscriber(modid = ExpandedMekanism.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
object DataGenerators {

    @SubscribeEvent
    fun gatherDate(event: GatherDataEvent) {
        val generator = event.generator
        val packOutput = generator.packOutput
        val existingFileHelper = event.existingFileHelper
        val lookupProvider = event.lookupProvider

        val includeClient = event.includeClient()
        generator.addProvider(includeClient, ModBlockStateProvider(packOutput, existingFileHelper))
        generator.addProvider(includeClient, ModItemModelProvider(packOutput, existingFileHelper))
        generator.addProvider(includeClient, ModLanguageProvider(packOutput, "en_us"))
        generator.addProvider(includeClient, ModLanguageProvider(packOutput, "ja_jp"))

        val includeServer = event.includeServer()
        generator.addProvider(includeServer, ModRecipeProvider(packOutput))
        generator.addProvider(includeServer, ModBlockTagProvider(packOutput, lookupProvider, existingFileHelper))
    }
}
```

---

## 2. 逆引き早見表

| 生成したいリソース | 出力先（`src/generated/resources/` 配下） | 使用するクラス・仕組み |
|---|---|---|
| **翻訳 JSON (`en_us` / `ja_jp`)** | `assets/expandedmekanism/lang/*.json` | `ModLanguageProvider` + `@Translation` |
| **ブロックステート / ブロックモデル** | `assets/expandedmekanism/blockstates/*.json`<br>`assets/expandedmekanism/models/block/*.json` | `ModBlockStateProvider` (`BlockStateProvider`) |
| **液体バケツ・アイテムモデル** | `assets/expandedmekanism/models/item/*.json` | `ModItemModelProvider` (`DynamicFluidContainerModelBuilder`) |
| **ブロックタグ（ピッケル適正等）** | `data/minecraft/tags/blocks/...` | `ModBlockTagProvider` (`BlockTagsProvider`) |
| **ケミカルタグ（ガス・スラリー等）** | `data/<namespace>/tags/mekanism/gas/*.json` 等 | `ChemicalTagsProvider.GasTagsProvider` 等 |
| **Mekanism 既存機械のレシピ** | `data/expandedmekanism/recipes/**/*.json` | `ModRecipeProvider` + `mekanism.api.datagen.recipe.builder.*` |
| **自作機械のレシピ（熱分解炉等）** | `data/expandedmekanism/recipes/**/*.json` | `MekanismRecipeBuilder` 継承クラス |

---

## 3. 翻訳ファイル自動生成（`ModLanguageProvider` / `@Translation`）

### 3.1 `@Translation` アノテーション（`dategen/Translation.kt`）
各レジストリクラス（`ModBlocks`, `ModItems`, `ModFluids`, `ModGases`）のフィールドに付与します。

```kotlin
@Target(AnnotationTarget.FIELD)
@Retention(AnnotationRetention.RUNTIME)
annotation class Translation(
    val ja: String,
    val en: String = "",
    val descJa: String = "",   // Shift + N 説明文（ブロック用）
    val descEn: String = "",   // Shift + N 説明文（ブロック用）
    val bucketJa: String = ""  // 省略時は「{ja}入りバケツ」を自動生成
)
```

### 3.2 生成される翻訳キー規則（Mekanism 10.4.0 / Forge 準拠）
`ModLanguageProvider` が自動生成するキー一覧（実際の出力 `ja_jp.json` / `Chemical.java` 準拠）：

| 対象 | 翻訳キー規則 | 備考 |
|---|---|---|
| **クリエイティブタブ** | `itemGroup.expandedmekanism`<br>`itemGroup.expandedmekanism.main` | ハードコードで `"Expanded Mekanism"` を登録 |
| **ブロック** | `block.expandedmekanism.<path>` | `@Translation` 無しは `toTitleCase(path)` へフォールバック |
| **機械説明文（Shift+N）** | `description.expandedmekanism.<path>` | `ModBlockTypes` の `ILangEntry` キーと一致させること |
| **通常アイテム** | `item.expandedmekanism.<path>` | `@Translation` 無しは `toTitleCase(path)` へフォールバック |
| **流体（液体本体・ブロック・バケツ）** | `fluid.expandedmekanism.<path>`<br>`block.expandedmekanism.<path>`<br>`item.expandedmekanism.<path>_bucket` | 3種セットで自動生成。<br>英語バケツ名は `"{en} Bucket"`、日本語は `bucketJa` 未指定なら `"{ja}入りバケツ"` |
| **ガス (`Gas`)** | `gas.expandedmekanism.<path>` | `Gas.getDefaultTranslationKey()` が `Util.makeDescriptionId("gas", registryName)` を使用。<br>**注意:** `ModLanguageProvider` は `gasAnnotations` のみ走査するため `@Translation` 必須 |
| **その他ケミカル** | `infuse_type.<modid>.<path>`<br>`pigment.<modid>.<path>`<br>`slurry.<modid>.<path>` | 今後追加する場合は `ModLanguageProvider` に対応処理を追加する |

---

## 4. ブロックステート・モデル・アイテムモデル（流体・バケツ対応）

### 4.1 テクスチャ未作成時の回避テクニック（`ExistingFileHelper`）
`BlockStateProvider` / `ItemModelProvider` は参照先 `.png` が `src/main/resources` に無いと DataGen 時に例外で落ちます。開発中に仮モデルを先に生成したい場合は `existingFileHelper.trackGenerated(...)` で登録します：

```kotlin
private fun allowMissingBlockTexture(name: String) {
    exFileHelper.trackGenerated(
        modLoc("block/$name"),
        PackType.CLIENT_RESOURCES,
        ".png",
        "textures"
    )
}
```

### 4.2 流体ブロックのモデル登録（`ModBlockStateProvider.kt`）
`FluidDeferredRegister` が生成した `LiquidBlock` には、パーティクルテクスチャを指定した簡易モデルを割り当てます。

```kotlin
ModFluids.FLUIDS.allFluids.forEach { fluidRO ->
    val fluidBlock = fluidRO.block
    val fluidName = ForgeRegistries.BLOCKS.getKey(fluidBlock)?.path ?: return@forEach
    val model = models().getBuilder("block/fluid/$fluidName")
        .texture("particle", mcLoc("block/water_still"))
    getVariantBuilder(fluidBlock).partialState().setModels(ConfiguredModel(model))
}
```

### 4.3 液体バケツの動的モデル登録（`ModItemModelProvider.kt`）
Forge の `DynamicFluidContainerModelBuilder` を使うと、各液体カラーのバケツモデルを自動生成できます（クライアント側の着色は `ClientRegistrationUtil.registerBucketColorHandler` が担当）。

```kotlin
import net.minecraft.resources.ResourceLocation
import net.minecraftforge.client.model.generators.ItemModelProvider
import net.minecraftforge.client.model.generators.loaders.DynamicFluidContainerModelBuilder
import net.minecraftforge.registries.ForgeRegistries

ModFluids.FLUIDS.allFluids.forEach { fluidRO ->
    val bucket = fluidRO.bucket
    val bucketPath = ForgeRegistries.ITEMS.getKey(bucket)?.path ?: return@forEach
    withExistingParent(bucketPath, ResourceLocation("forge", "item/bucket"))
        .customLoader { parent, helper ->
            DynamicFluidContainerModelBuilder.begin(parent, helper)
        }
        .fluid(fluidRO.stillFluid)
}
```
生成例（`crude_oil_bucket.json`）：
```json
{
  "parent": "forge:item/bucket",
  "fluid": "expandedmekanism:crude_oil",
  "loader": "forge:fluid_container"
}
```

---

## 5. タグ生成（ブロックタグ ＆ Mekanism ケミカルタグ）

### 5.1 ブロックタグ（`ModBlockTagProvider.kt`）
```kotlin
import io.github.nk00657.expandedmekanism.ExpandedMekanism
import io.github.nk00657.expandedmekanism.registry.ModBlocks
import net.minecraft.core.HolderLookup
import net.minecraft.data.PackOutput
import net.minecraft.tags.BlockTags
import net.minecraftforge.common.data.BlockTagsProvider
import net.minecraftforge.common.data.ExistingFileHelper
import java.util.concurrent.CompletableFuture

class ModBlockTagProvider(
    output: PackOutput,
    lookupProvider: CompletableFuture<HolderLookup.Provider>,
    existingFileHelper: ExistingFileHelper?
) : BlockTagsProvider(output, lookupProvider, ExpandedMekanism.MOD_ID, existingFileHelper) {
    override fun addTags(provider: HolderLookup.Provider) {
        val pickaxeTag = tag(BlockTags.MINEABLE_WITH_PICKAXE)
        ModBlocks.BLOCKS.allBlocks.forEach { blockProvider ->
            pickaxeTag.add(blockProvider.block)
        }
    }
}
```

### 5.2 Mekanism ケミカルタグ（`ChemicalTagsProvider`）
Mekanism API（`mekanism.api.datagen.tag.ChemicalTagsProvider`）には4種族の抽象プロバイダが用意されています：
- `ChemicalTagsProvider.GasTagsProvider`
- `ChemicalTagsProvider.InfuseTypeTagsProvider`
- `ChemicalTagsProvider.PigmentTagsProvider`
- `ChemicalTagsProvider.SlurryTagsProvider`

コンストラクタ（すべて同一シグネチャ）：
`(packOutput: PackOutput, lookupProvider: CompletableFuture<HolderLookup.Provider>, modid: String, existingFileHelper: ExistingFileHelper?)`

Kotlin 実装例（ガス用タグ生成）：
```kotlin
import io.github.nk00657.expandedmekanism.ExpandedMekanism
import io.github.nk00657.expandedmekanism.registry.ModGases
import mekanism.api.MekanismAPI
import mekanism.api.chemical.gas.Gas
import mekanism.api.datagen.tag.ChemicalTagsProvider
import net.minecraft.core.HolderLookup
import net.minecraft.data.PackOutput
import net.minecraft.tags.TagKey
import net.minecraftforge.common.data.ExistingFileHelper
import java.util.concurrent.CompletableFuture

class ModGasTagProvider(
    output: PackOutput,
    lookupProvider: CompletableFuture<HolderLookup.Provider>,
    existingFileHelper: ExistingFileHelper?
) : ChemicalTagsProvider.GasTagsProvider(output, lookupProvider, ExpandedMekanism.MOD_ID, existingFileHelper) {

    companion object {
        val HYDROCARBON_FUEL: TagKey<Gas> =
            TagKey.create(MekanismAPI.GAS_REGISTRY_NAME, ExpandedMekanism.rl("hydrocarbon_fuel"))
    }

    override fun addTags(provider: HolderLookup.Provider) {
        tag(HYDROCARBON_FUEL).add(
            ModGases.METHANE.get(),
            ModGases.ETHANE.get(),
            ModGases.PROPANE.get(),
            ModGases.BUTANE.get()
        )
    }
}
```

---

## 6. Mekanism レシピ DataGen（`IngredientCreatorAccess` と組み込みビルダー一覧）

### 6.1 正確な import（レシピ DataGen 共通）
```kotlin
import mekanism.api.datagen.recipe.builder.*
import mekanism.api.math.FloatingLong
import mekanism.api.recipes.ingredients.creator.IngredientCreatorAccess
import net.minecraft.data.PackOutput
import net.minecraft.data.recipes.FinishedRecipe
import net.minecraft.data.recipes.RecipeProvider
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.item.ItemStack
import net.minecraftforge.fluids.FluidStack
import java.util.function.Consumer
```

### 6.2 `IngredientCreatorAccess`（入力材料の作成）
`mekanism.api.recipes.ingredients.creator.IngredientCreatorAccess` から各入力型のクリエイタを取得します：

| メソッド | 返り値型 | 主な `.from(...)` シグネチャ | 使用例 |
|---|---|---|---|
| `IngredientCreatorAccess.item()` | `IItemStackIngredientCreator` | `from(ItemLike)`<br>`from(ItemLike, int)`<br>`from(ItemStack)`<br>`from(TagKey<Item>)`<br>`from(TagKey<Item>, int)`<br>`from(Ingredient, int)` | `IngredientCreatorAccess.item().from(Items.COAL, 2)`<br>`IngredientCreatorAccess.item().from(ItemTags.COALS, 1)` |
| `IngredientCreatorAccess.fluid()` | `IFluidStackIngredientCreator` | `from(IFluidProvider, int)`<br>`from(Fluid, int)`<br>`from(FluidStack)`<br>`from(TagKey<Fluid>, int)` | `IngredientCreatorAccess.fluid().from(ModFluids.NAPHTHA.stillFluid, 10)`<br>`IngredientCreatorAccess.fluid().from(ModFluids.NAPHTHA, 10)` |
| `IngredientCreatorAccess.gas()` | `IChemicalStackIngredientCreator<Gas, GasStack, GasStackIngredient>` | `from(IChemicalProvider<Gas>, long)`<br>`from(Gas, int)`<br>`from(GasStack)`<br>`from(TagKey<Gas>, long)` | `IngredientCreatorAccess.gas().from(ModGases.GASOLINE.get(), 1)`<br>`IngredientCreatorAccess.gas().from(ModGases.GASOLINE, 1L)` |
| `IngredientCreatorAccess.infusion()` | `IChemicalStackIngredientCreator<InfuseType, ...>` | 同上（`InfuseType` / `InfusionStack`） | `IngredientCreatorAccess.infusion().from(MekanismInfuseTypes.CARBON, 10L)` |
| `IngredientCreatorAccess.pigment()` | `IChemicalStackIngredientCreator<Pigment, ...>` | 同上（`Pigment` / `PigmentStack`） | `IngredientCreatorAccess.pigment().from(...)` |
| `IngredientCreatorAccess.slurry()` | `IChemicalStackIngredientCreator<Slurry, ...>` | 同上（`Slurry` / `SlurryStack`） | `IngredientCreatorAccess.slurry().from(...)` |

- **複数候補（OR条件）をまとめる場合:** `createMulti(vararg ingredients)` を使用します。

### 6.3 Mekanism 10.4.0 組み込みレシピビルダー逆引きリファレンス
すべて `mekanism.api.datagen.recipe.builder` パッケージに属し、`MekanismRecipeBuilder` を継承しています。

#### ① 回転凝縮機（Rotary Condensentrator）— `RotaryRecipeBuilder`
| ファクトリメソッド | 説明 |
|---|---|
| `RotaryRecipeBuilder.rotary(fluidInput, gasOutput)` | 液体 → ガスのみ（`FluidStackIngredient`, `GasStack`） |
| `RotaryRecipeBuilder.rotary(gasInput, fluidOutput)` | ガス → 液体のみ（`GasStackIngredient`, `FluidStack`） |
| `RotaryRecipeBuilder.rotary(fluidInput, gasInput, gasOutput, fluidOutput)` | 双方向変換（推奨） |

```kotlin
RotaryRecipeBuilder.rotary(
    IngredientCreatorAccess.fluid().from(ModFluids.GASOLINE.stillFluid, 1),
    IngredientCreatorAccess.gas().from(ModGases.GASOLINE.get(), 1),
    ModGases.GASOLINE.getStack(1),
    FluidStack(ModFluids.GASOLINE.stillFluid, 1)
).build(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "rotary/gasoline"))
```

#### ② 加圧反応室（PRC: Pressurized Reaction Chamber）— `PressurizedReactionRecipeBuilder`
| ファクトリメソッド | 説明 |
|---|---|
| `PressurizedReactionRecipeBuilder.reaction(inputSolid, inputFluid, inputGas, duration, outputItem)` | アイテムのみ出力 |
| `PressurizedReactionRecipeBuilder.reaction(inputSolid, inputFluid, inputGas, duration, outputGas)` | ガスのみ出力 |
| `PressurizedReactionRecipeBuilder.reaction(inputSolid, inputFluid, inputGas, duration, outputItem, outputGas)` | アイテム＋ガス両方出力 |
| `.energyRequired(FloatingLong)` | 追加必要エネルギーを設定（デフォルト `FloatingLong.ZERO`） |

#### ③ 1アイテム → 1ケミカル系 — `ItemStackToChemicalRecipeBuilder`
| ファクトリメソッド | 対応機械 / 用途 | 出力型 |
|---|---|---|
| `ItemStackToChemicalRecipeBuilder.oxidizing(input, output)` | **化学酸化機**（Chemical Oxidizer） | `GasStack` |
| `ItemStackToChemicalRecipeBuilder.gasConversion(input, output)` | 機械のガス変換スロット用 | `GasStack` |
| `ItemStackToChemicalRecipeBuilder.infusionConversion(input, output)` | 冶金吹込機などの注入変換スロット用 | `InfusionStack` |
| `ItemStackToChemicalRecipeBuilder.pigmentExtracting(input, output)` | 顔料抽出機 | `PigmentStack` |

#### ④ ケミカル → アイテム（化学結晶化機）— `ChemicalCrystallizerRecipeBuilder`
- `ChemicalCrystallizerRecipeBuilder.crystallizing(input: ChemicalStackIngredient<?, ?>, output: ItemStack)`
  - `GasStackIngredient` / `InfusionStackIngredient` / `PigmentStackIngredient` / `SlurryStackIngredient` いずれも渡せます（`ChemicalType` は自動判定）。
  - `build(consumer)`（出力アイテム名でID生成）も利用可能。

#### ⑤ 1アイテム + 1ケミカル → 1アイテム系 — `ItemStackChemicalToItemStackRecipeBuilder`
| ファクトリメソッド | 対応機械 | ケミカル入力型 |
|---|---|---|
| `compressing(itemInput, gasInput, output)` | オスミウム圧縮機 | `GasStackIngredient` |
| `purifying(itemInput, gasInput, output)` | 浄化室 | `GasStackIngredient` |
| `injecting(itemInput, gasInput, output)` | 化学注入機 | `GasStackIngredient` |
| `metallurgicInfusing(itemInput, infusionInput, output)` | 冶金吹込機 | `InfusionStackIngredient` |
| `painting(itemInput, pigmentInput, output)` | 塗装機 | `PigmentStackIngredient` |

#### ⑥ その他すべてのビルダー一覧
| ビルダー名 | ファクトリメソッド（引数概要） | 対応機械 |
|---|---|---|
| `ChemicalChemicalToChemicalRecipeBuilder` | `chemicalInfusing(leftGasInput, rightGasInput, gasOutput)`<br>`pigmentMixing(leftPigmentInput, rightPigmentInput, pigmentOutput)` | 化学混成機 / 顔料混合機 |
| `GasToGasRecipeBuilder` | `activating(gasInput, gasOutput)`<br>`centrifuging(gasInput, gasOutput)` | 太陽中性子活性化機 / 同位体遠心分離機 |
| `FluidToFluidRecipeBuilder` | `evaporating(fluidInput, fluidOutput)` | 熱蒸発プラント |
| `ElectrolysisRecipeBuilder` | `separating(fluidInput, leftGasOutput, rightGasOutput)`<br>任意: `.energyMultiplier(FloatingLong)`（>= 1.0） | 電解分離機 |
| `ItemStackToItemStackRecipeBuilder` | `crushing(itemInput, itemOutput)`<br>`enriching(itemInput, itemOutput)`<br>`smelting(itemInput, itemOutput)` | 粉砕機 / 濃縮室 / 通電精錬機 |
| `ChemicalDissolutionRecipeBuilder` | `dissolution(itemInput, gasInput, chemicalOutput)` | 化学溶解室 |
| `FluidSlurryToSlurryRecipeBuilder` | `washing(fluidInput, slurryInput, slurryOutput)` | 化学洗浄機 |
| `CombinerRecipeBuilder` | `combining(mainItemInput, extraItemInput, itemOutput)` | 結合機 |
| `SawmillRecipeBuilder` | `sawing(input, mainOutput)`<br>`sawing(input, secondaryOutput, secondaryChance)`<br>`sawing(input, mainOutput, secondaryOutput, secondaryChance)` | 精密製材機 |
| `ItemStackToEnergyRecipeBuilder` | `energyConversion(itemInput, floatingLongOutput)` | エネルギー変換スロット |
| `NucleosynthesizingRecipeBuilder` | `nucleosynthesizing(itemInput, gasInput, itemOutput, duration)` | 反陽子核合成機 |

### 6.4 共通の条件・アンロック進捗・ビルドメソッド（`MekanismRecipeBuilder`）
- `.addCriterion(name, criterion)` / `.addCriterion(RecipeCriterion)` — レシピ解放進捗の条件追加
- `.addCondition(ICondition)` — Forge 条件（例: `ModLoadedCondition`）追加
- `.build(consumer, ResourceLocation)` — 指定したIDでレシピ出力（例: `ResourceLocation(ExpandedMekanism.MOD_ID, "rotary/gasoline")`）
- `.build(consumer)` — `ChemicalCrystallizerRecipeBuilder`, `CombinerRecipeBuilder`, `ItemStackChemicalToItemStackRecipeBuilder`, `ItemStackToItemStackRecipeBuilder`, `NucleosynthesizingRecipeBuilder` にのみ用意された省略版（出力アイテムのレジストリ名を使用）。

---

## 7. カスタム Mekanism レシピビルダーの自作（`ThermalCrackingRecipeBuilder` パターン）

独自機械（熱分解クラッカー、脱硫装置など）のレシピ DataGen を作る際は、`MekanismRecipeBuilder<BUILDER>` を継承します。

### 7.1 正確な import
```kotlin
import com.google.gson.JsonObject
import io.github.nk00657.expandedmekanism.ExpandedMekanism
import io.github.nk00657.expandedmekanism.common.recipe.ThermalCrackingRecipe
import mekanism.api.JsonConstants
import mekanism.api.SerializerHelper
import mekanism.api.chemical.gas.GasStack
import mekanism.api.datagen.recipe.MekanismRecipeBuilder
import mekanism.api.recipes.ingredients.FluidStackIngredient
import net.minecraft.resources.ResourceLocation
```

### 7.2 実装テンプレート（`dategen/ThermalCrackingRecipeBuilder.kt`）
- コンストラクタで `super(ResourceLocation(ExpandedMekanism.MOD_ID, "<serializer_id>"))` を呼び出す（`ModRecipes` に登録したシリアライザ名と一致させる）。
- `JsonConstants` と `SerializerHelper` を使って `Recipe` 側の `Serializer.fromJson` とキー名を揃える。

```kotlin
class ThermalCrackingRecipeBuilder(
    private val input: FluidStackIngredient,
    private val leftGasOutput: GasStack,
    private val rightGasOutput: GasStack,
    private val minTemperature: Double,
    private val heatConsumption: Double
) : MekanismRecipeBuilder<ThermalCrackingRecipeBuilder>(
    ResourceLocation(ExpandedMekanism.MOD_ID, "thermal_cracking")
) {
    override fun getResult(id: ResourceLocation): RecipeResult {
        return object : RecipeResult(id) {
            override fun serializeRecipeData(json: JsonObject) {
                json.add(JsonConstants.INPUT, input.serialize())
                json.add(JsonConstants.LEFT_GAS_OUTPUT, SerializerHelper.serializeGasStack(leftGasOutput))
                json.add(JsonConstants.RIGHT_GAS_OUTPUT, SerializerHelper.serializeGasStack(rightGasOutput))
                json.addProperty(ThermalCrackingRecipe.Serializer.KEY_MIN_TEMPERATURE, minTemperature)
                json.addProperty(ThermalCrackingRecipe.Serializer.KEY_HEAT_CONSUMPTION, heatConsumption)
            }
        }
    }

    companion object {
        fun cracking(
            input: FluidStackIngredient,
            leftGasOutput: GasStack,
            rightGasOutput: GasStack,
            minTemperature: Double,
            heatConsumption: Double
        ): ThermalCrackingRecipeBuilder {
            require(!leftGasOutput.isEmpty && !rightGasOutput.isEmpty) {
                "Thermal cracking recipe requires non-empty gas outputs."
            }
            return ThermalCrackingRecipeBuilder(input, leftGasOutput, rightGasOutput, minTemperature, heatConsumption)
        }
    }
}
```

### 7.3 `SerializerHelper` の主なシリアライズヘルパー（`mekanism.api.SerializerHelper`）
- `SerializerHelper.serializeItemStack(ItemStack)` / `getItemStack(json, key)`
- `SerializerHelper.serializeFluidStack(FluidStack)` / `getFluidStack(json, key)`
- `SerializerHelper.serializeGasStack(GasStack)` / `getGasStack(json, key)`
- `SerializerHelper.serializeInfusionStack(InfusionStack)` / `getInfusionStack(json, key)`
- `SerializerHelper.serializePigmentStack(PigmentStack)` / `getPigmentStack(json, key)`
- `SerializerHelper.serializeSlurryStack(SlurryStack)` / `getSlurryStack(json, key)`
- `SerializerHelper.serializeBoxedChemicalStack(BoxedChemicalStack)` / `getBoxedChemicalStack(json, key)`

---

## 8. ハマりポイント・注意点

1. **出力がガス・液体のみのビルダーでは `build(consumer)` の1引数版が存在しない**
   - `RotaryRecipeBuilder`, `PressurizedReactionRecipeBuilder`, `ItemStackToChemicalRecipeBuilder`, `GasToGasRecipeBuilder`, `FluidToFluidRecipeBuilder`, `ElectrolysisRecipeBuilder`, `ThermalCrackingRecipeBuilder` 等では必ず `build(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "カテゴリ/レシピ名"))` を呼び出します。
2. **ガスの翻訳は `@Translation` 必須**
   - `ModLanguageProvider` はブロック・アイテム・流体についてはレジストリ全件を走査してフォールバック生成しますが、ガスは `gasAnnotations`（`@Translation` が付いた `ModGases` のフィールドのみ）を走査します。ガスを追加したら必ず `@Translation(ja = "...", en = "...")` を付与してください。
3. **レシピの `input`（`Ingredient`）と `output`（`Stack`）の型の違い**
   - 入力側には `IngredientCreatorAccess.<type>().from(...)` を使い、出力側には `ModGases.XXX.getStack(10L)` や `FluidStack(ModFluids.XXX.stillFluid, 10)` / `ModFluids.XXX.getFluidStack(10)` を使います。
4. **`ModFluids.XXX` は `IFluidProvider` を実装している**
   - `IngredientCreatorAccess.fluid().from(ModFluids.NAPHTHA, 10)` と `IngredientCreatorAccess.fluid().from(ModFluids.NAPHTHA.stillFluid, 10)` のどちらもコンパイル可能です（前者は内部で `provider.getFluidStack(amount)` に委譲されます）。
5. **`ExistingFileHelper` によるテクスチャ欠損エラー**
   - 仮実装のブロック・アイテムを DataGen に通す際は、`ModBlockStateProvider` / `ModItemModelProvider` で `existingFileHelper.trackGenerated(...)` を忘れると `Missing texture` エラーで DataGen が停止します。
