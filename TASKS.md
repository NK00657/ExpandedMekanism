# タスク: 新鉱石5種（チタン・ニッケル・マグネシウム・ネオジム・タングステン）およびMekanism 5倍化ライン・ワールド生成の実装（チタン特殊精錬対応）

V2の素材基盤として、5種類の鉱石リソース（チタン、ニッケル、マグネシウム、ネオジム、タングステン）と、Mekanism標準の鉱石5倍化処理ライン、およびオーバーワールドでの自然生成（Worldgen）をDataGen中心の設計で実装してください。

**重要仕様（チタンのリアル精錬制限）**:
- チタン（`TITANIUM`）は現実のクロール法＋真空アーク溶解プロセスを採用するため、**かまど（Smelting）・溶鉱炉（Blasting）で鉱石・原石・粉から直接 `titanium_ingot` へ精錬するレシピは絶対に生成しないこと**。
- チタン以外の4鉱石（ニッケル、マグネシウム、ネオジム、タングステン）は通常通りかまど・溶鉱炉でインゴットへ精錬可能とする。

---

## 1. 事前調査（`mekanism-10.4.0.db` 参照）
実装前に必ず以下をDBから確認すること：
1. `mekanism.common.registration.impl.SlurryDeferredRegister` および `SlurryRegistryObject` の登録メソッド（`dirty_<name>` と `clean_<name>` の生成仕様）。
2. `mekanism.api.datagen.recipe.builder.*` の各レシピビルダーのファクトリメソッド引数（`ChemicalDissolutionRecipeBuilder`, `FluidSlurryToSlurryRecipeBuilder`, `ChemicalCrystallizerRecipeBuilder`, `ItemStackChemicalToItemStackRecipeBuilder`, `ItemStackToItemStackRecipeBuilder`）。

---

## 2. リソース一元管理 Enum の設計（`OreResource.kt`）
重複コードを排除するため、5種類のリソース定義を `enum class OreResource` にまとめ、全登録処理とDataGenプロバイダからこの Enum を走査して処理できるようにしてください。

### Enum プロパティと定義する5リソース
各要素に `allowDirectSmelting: Boolean`（直接精錬可否フラグ）を持たせること：
1. `TITANIUM` (`"titanium"`, ja = `"チタン"`, en = `"Titanium"`, tint = `0xB0C4DE`, minY = `-48`, maxY = `24`, veinSize = `5`, veinsPerChunk = `4`, needsDiamond = `true`, **`allowDirectSmelting = false`**)
2. `NICKEL` (`"nickel"`, ja = `"ニッケル"`, en = `"Nickel"`, tint = `0xC8D0B8`, minY = `-16`, maxY = `48`, veinSize = `7`, veinsPerChunk = `6`, needsDiamond = `false`, `allowDirectSmelting = true`)
3. `MAGNESIUM` (`"magnesium"`, ja = `"マグネシウム"`, en = `"Magnesium"`, tint = `0xE6E6FA`, minY = `0`, maxY = `64`, veinSize = `8`, veinsPerChunk = `7`, needsDiamond = `false`, `allowDirectSmelting = true`)
4. `NEODYMIUM` (`"neodymium"`, ja = `"ネオジム"`, en = `"Neodymium"`, tint = `0x9A8FB8`, minY = `-56`, maxY = `8`, veinSize = `4`, veinsPerChunk = `3`, needsDiamond = `true`, `allowDirectSmelting = true`)
5. `TUNGSTEN` (`"tungsten"`, ja = `"タングステン"`, en = `"Tungsten"`, tint = `0x586068`, minY = `-64`, maxY = `0`, veinSize = `4`, veinsPerChunk = `3`, needsDiamond = `true`, `allowDirectSmelting = true`)

---

## 3. 登録要素（ブロック・アイテム・流体・スラリ）

### ① ブロック（各リソースにつき4種 × 5 = 20ブロック）
- `<name>_ore`: 通常鉱石（硬さ `3.0f`, 耐性 `3.0f`, `.requiresCorrectToolForDrops()`）
- `deepslate_<name>_ore`: 深層鉱石（硬さ `4.5f`, 耐性 `3.0f`, `SoundType.DEEPSLATE`, `.requiresCorrectToolForDrops()`）
- `raw_<name>_block`: 原石ブロック（硬さ `5.0f`, 耐性 `6.0f`, `.requiresCorrectToolForDrops()`）
- `<name>_block`: 金属ブロック（硬さ `5.0f`, 耐性 `6.0f`, `.requiresCorrectToolForDrops()`）

### ② アイテム（各リソース8種 × 5 ＝ 40アイテム ＋ チタン専用中間素材）
- 各リソース共通（8種 × 5）:
    - `raw_<name>`（原石）、`<name>_ingot`（インゴット）、`<name>_nugget`（ナゲット）、`<name>_dust`（粉）、`dirty_<name>_dust`（汚れた粉）、`<name>_clump`（塊）、`<name>_shard`（欠片）、`<name>_crystal`（結晶）
- **チタン専用の中間アイテム（後続のクロール法・真空アーク炉で使用）**:
    - `SPONGE_TITANIUM` (`"sponge_titanium"`, `@Translation(ja = "スポンジチタン", en = "Sponge Titanium")`)
    - `MAGNESIUM_CHLORIDE_DUST` (`"magnesium_chloride_dust"`, `@Translation(ja = "塩化マグネシウムの粉", en = "Magnesium Chloride Dust")`)

### ③ 流体・スラリ
- **チタン精錬用流体（`ModFluids.kt`）**:
    - `TITANIUM_TETRACHLORIDE` (`"titanium_tetrachloride"`, `@Translation(ja = "四塩化チタン", en = "Titanium Tetrachloride")`, 淡黄色の液体)
- **鉱石スラリ（`ModSlurries.kt`）**:
    - `SlurryDeferredRegister(ExpandedMekanism.MOD_ID)` を作成し、`ExpandedMekanism.kt` の `init` で `ModSlurries.register(bus)` を呼び出すこと。
    - 全5リソースについて `dirty_<name>_slurry` と `clean_<name>_slurry` を登録すること（チタンも5倍化ラインで `titanium_dust` までは生成できる）。

---

## 4. DataGen 実装仕様

### ① 翻訳・モデル・BlockState・タグ・ルートテーブル
- **翻訳（`ModLanguageProvider.kt`）**: 全ブロック・アイテム・流体（バケツ含む）・スラリの `en_us.json` / `ja_jp.json` を自動生成。
- **モデル・BlockState（`ModBlockStateProvider.kt` / `ModItemModelProvider.kt`）**: 全ブロック・全アイテム（新規バケツ含む）のモデルを生成（未作成テクスチャの `trackGenerated` 回避を含む）。
- **タグ（`ModBlockTagProvider.kt` / `ModItemTagProvider.kt`）**:
    - `MINEABLE_WITH_PICKAXE` および `NEEDS_DIAMOND_TOOL` / `NEEDS_IRON_TOOL` を設定。
    - Forge / Mekanism 共通タグ（`forge:ores/<name>`, `forge:raw_materials/<name>`, `forge:ingots/<name>`, `forge:nuggets/<name>`, `forge:dusts/<name>`, `mekanism:dirty_dusts/<name>`, `mekanism:clumps/<name>`, `mekanism:shards/<name>`, `mekanism:crystals/<name>`）を付与。
- **ルートテーブル（`ModBlockLootTables.kt`）**:
    - 鉱石2種は `createOreDrop(oreBlock, rawItem)`（シルクタッチ＆幸運対応）、原石ブロック・金属ブロックは `dropSelf(block)`。

### ② レシピ（`ModRecipeProvider.kt`）
1. **精錬・ブラスト（Smelting / Blasting）**:
    - **`resource.allowDirectSmelting == true` のリソースのみ**、鉱石・原石・粉 → インゴットの精錬レシピを生成する（**チタンはスキップすること**）。
2. **クラフト圧縮・展開（全5リソース共通）**:
    - インゴット 9個 ⇄ 金属ブロック 1個 / ナゲット 9個 ⇄ インゴット 1個 / 原石 9個 ⇄ 原石ブロック 1個
3. **Mekanism 5倍化ライン全工程（全5リソース共通・チタンも粉までは5倍化可能）**:
    - 化学溶解室（鉱石・原石・原石ブロック＋硫酸 → 汚れたスラリ）
    - 化学洗浄機（汚れたスラリ＋水 → 綺麗なスラリ）
    - 化学結晶化機（綺麗なスラリ → 結晶）
    - 化学注入室（結晶・鉱石・原石＋塩化水素 → 欠片）
    - 化学浄化室（欠片・鉱石・原石＋酸素 → 塊）
    - 粉砕機（塊 → 汚れた粉）
    - 濃縮室（汚れた粉・鉱石・原石 → 粉）
4. **クロール法の先行レシピ（Mekanism既存機械で処理できる部分）**:
    - **PRC（加圧反応室）**: `titanium_dust` 1個 ＋ `TITANIUM_TETRACHLORIDE`（または水/塩酸系前駆）ではなく、次工程の「超高温熱分解炉」実装後に本格的な塩化反応（チタン粉＋石油コークス＋塩素 → 四塩化チタン）を追加するため、ここでは **塩化マグネシウムの再生レシピ（電解分離機またはPRC：`magnesium_chloride_dust` から `magnesium_dust` と塩素ガスを回収）** を登録しておくこと。

### ③ ワールド生成（`ModWorldGenProvider.kt`）
- `DatapackBuiltinEntriesProvider` を継承し、`CONFIGURED_FEATURE`・`PLACED_FEATURE`・`BIOME_MODIFIERS`（`#minecraft:is_overworld` / `UNDERGROUND_ORES`）をDataGen出力すること。

---

## 5. 完了条件・検証手順
1. `./gradlew runData` を実行し、全JSONが正常に生成されること、および **`src/generated/resources/data/expandedmekanism/recipes/` 配下に `titanium_ingot` を直接生成する `smelting` / `blasting` レシピが存在しないこと** を確認すること。
2. `./gradlew compileKotlin` を実行し、コンパイルエラーがゼロであることを確認すること。