# タスク: 重合反応槽（Polymerizer）および高分子化学ラインの実装

既存の `ThermalCracker`（熱分解クラッカー）のアーキテクチャおよびプロジェクト規約に準拠し、蒸留塔・クラッカーで精製した液体・ガスから高分子素材を生産する機械 **「重合反応槽（Polymerizer）」** と関連アイテム・JSONレシピ一式を実装してください。

---

## 1. プロジェクト共通規約（厳守）
- **対象環境**: Minecraft 1.20.1 / Forge 47.4.0 / Mekanism 10.4.0.14 / Kotlin
- **ベースパッケージ**: `io.github.nk00657.expandedmekanism`
- **コードコメント規約**:
    - マジックナンバーとなる数値には必ずコメントで意図・単位（mB, tick, J/t, px座標など）を明記すること。
    - 名前から動作や意図が即座に推測できない変数・関数・クラスにはKDocまたはコメントで意図を記述すること。
- **登録・DataGen規約**:
    - 機械ブロックは自作Blockクラスを作らず、`BlockTileBuilder`（`BlockTypeTile`）＋ `BlockTileModel` ＋ `ItemBlockMachine` の組み合わせで登録すること。
    - 翻訳は手動で `lang/*.json` を編集せず、登録フィールドに `@Translation` アノテーションを付与し、`runData` で `en_us.json` / `ja_jp.json` を自動生成すること。
    - クリエイティブタブ（`ModCreativeTabs`）に新規アイテム・ブロックが自動表示されることを確認すること。

---

## 2. 追加アイテム仕様（`ModItems.kt`）
以下の4アイテムを `ModItems.ITEMS` に登録し、`@Translation` アノテーションを付与してください。

1. `SYNTHETIC_RUBBER` (`"synthetic_rubber"`)
    - `@Translation(ja = "合成ゴム", en = "Synthetic Rubber")`
2. `HIGH_PERFORMANCE_PLASTIC` (`"high_performance_plastic"`)
    - `@Translation(ja = "高性能プラスチック", en = "High-Performance Plastic")`
3. `THERMAL_INSULATION` (`"thermal_insulation"`)
    - `@Translation(ja = "断熱材", en = "Thermal Insulation")`
4. `HIGH_PRESSURE_PACKING` (`"high_pressure_packing"`)
    - `@Translation(ja = "高圧パッキン", en = "High-Pressure Packing")`

※ `ModItemModelProvider` でこれら4アイテムの標準2Dアイテムモデル（未作成テクスチャの `ExistingFileHelper.trackGenerated` 回避処理を含む）も生成するようにしてください。

---

## 3. カスタムJSONレシピ仕様（`PolymerizingRecipe`）
`ThermalCrackingRecipe` と同様に、`MekanismRecipe` を継承したカスタムレシピシステムを実装してください。

- **クラス・登録**:
    - レシピクラス: `common/recipe/PolymerizingRecipe.kt`
    - レシピタイプID: `expandedmekanism:polymerizing`（`ModRecipes.POLYMERIZING_TYPE` / `POLYMERIZING_SERIALIZER`）
    - DataGenビルダー: `PolymerizingRecipeBuilder.kt`（`MekanismRecipeBuilder` を継承）
- **JSONスキーマ**:
    - `fluidInput`: `FluidStackIngredient`（入力液体と消費量）
    - `gasInput`: `GasStackIngredient`（入力ガスと消費量）
    - `output`: `ItemStack`（出力アイテムと個数）
    - `duration`: `Int`（基本所要tick数、省略時デフォルト `100`）
    - `energyMultiplier`: `FloatingLong`（エネルギー消費倍率、省略時デフォルト `1.0`）
- **DataGen（`ModRecipeProvider.kt`）で生成する初期レシピ**:
    1. `polymerizing/synthetic_rubber`:
        - 液体入力: `ModFluids.HEAVY_OIL.stillFluid` 100 mB
        - ガス入力: `ModGases.BUTANE.get()` 50 mB
        - 出力: `ModItems.SYNTHETIC_RUBBER` 2個 / `duration`: 100
    2. `polymerizing/high_performance_plastic_from_naphtha`:
        - 液体入力: `ModFluids.NAPHTHA.stillFluid` 100 mB
        - ガス入力: `MekanismGases.ETHENE.get()` 50 mB
        - 出力: `ModItems.HIGH_PERFORMANCE_PLASTIC` 2個 / `duration`: 100
    3. `polymerizing/high_performance_plastic_from_light_oil`:
        - 液体入力: `ModFluids.LIGHT_OIL.stillFluid` 100 mB
        - ガス入力: `ModGases.PROPANE.get()` 50 mB
        - 出力: `ModItems.HIGH_PERFORMANCE_PLASTIC` 1個 / `duration`: 100
    4. **作業台クラフトレシピ（ShapedRecipe）**:
        - `THERMAL_INSULATION`（断熱材）: 合成ゴム ＋ 高性能プラスチック ＋ 羊毛（または砂利/ガラス等）を組み合わせたレシピ
        - `HIGH_PRESSURE_PACKING`（高圧パッキン）: 合成ゴム ＋ 高性能プラスチック ＋ Mekanismの鋼鉄インゴット（`MekanismTags.Items.INGOTS_STEEL`）を組み合わせたレシピ

---

## 4. 重合反応槽（`Polymerizer`）機械仕様

### ① 登録情報
- **レジストリ名**: `"polymerizer"`
- **翻訳アノテーション**:
    - `ja = "重合反応槽"`, `en = "Polymerizer"`
    - `descJa = "液体とガスを触媒反応で重合させ、合成ゴムや高性能プラスチックを精製する機械。"`
    - `descEn = "Polymerizes fluids and gases to produce synthetic rubber and high-performance plastics."`
- **エネルギー設定（`ModBlockTypes`）**:
    - 基本消費電力: `200.0` J/t
    - 最大蓄電容量: `80_000.0` J
- **対応アップグレード**: `Upgrade.SPEED`, `Upgrade.ENERGY`, `Upgrade.MUFFLING`

### ② BlockEntity（`PolymerizerBlockEntity.kt`）
- **継承**: `TileEntityConfigurableMachine`
- **内部タンク・コンテナ・スロット**:
    - `inputFluidTank`: `BasicFluidTank.input(16_000, ...)`（`RecipeManager` 上の `POLYMERIZING_TYPE` のいずれかの `fluidInput.testType(stack)` に一致する液体のみ受け入れ。`level == null` 時は `true`）
    - `inputGasTank`: `ChemicalTankBuilder.GAS.input(10_000L, ...)`（`RecipeManager` 上の `POLYMERIZING_TYPE` のいずれかの `gasInput.testType(gas)` に一致するガスのみ受け入れ。`level == null` 時は `true`）
    - `outputSlot`: `OutputInventorySlot.at(listener, 116, 35)`
    - `energySlot`: `EnergyInventorySlot.fillOrConvert(energyContainer, this::getLevel, listener, 143, 35)`（任意・余裕があれば配置）
    - `energyContainer`: `MachineEnergyContainer.input(this, listener)`
- **サイドコンフィグ & 自動搬出**:
    - 対応タイプ: `TransmissionType.FLUID`, `TransmissionType.GAS`, `TransmissionType.ITEM`, `TransmissionType.ENERGY`
    - `FLUID`: `setupInputConfig`
    - `GAS`: `setupInputConfig`
    - `ENERGY`: `setupInputConfig`
    - `ITEM`: `setupOutputConfig(TransmissionType.ITEM, outputSlot, RelativeSide.RIGHT)` ＋ `TileComponentEjector` で自動搬出有効化
- **稼働ロジック**:
    - `operatingTicks`（現在進捗）と `ticksRequired`（必要tick、基本100tickを `MekanismUtils.getTicks(this, BASE_TICKS_REQUIRED)` でスピードアップグレード反映）を持つ。
    - `inputFluidTank` と `inputGasTank` の両方に一致する `PolymerizingRecipe` を検索。
    - 電力（`energyContainer.energyPerTick`）と入力量・出力スロット空き容量を満たす場合、毎tick電力を消費して `operatingTicks` を進め、`ticksRequired` に到達したら液体・ガスを消費して `outputSlot` にアイテムを生成する。
    - `addContainerTrackers` で `operatingTicks` と `ticksRequired` を `SyncableInt` でクライアントへ同期する。

### ③ GUI（`GuiPolymerizer.kt`）
- **継承**: `GuiConfigurableTile<PolymerizerBlockEntity, MekanismTileContainer<PolymerizerBlockEntity>>`
- **レイアウト（重なり禁止）**:
    - `dynamicSlots = true`
    - 液体入力ゲージ（`GuiFluidGauge` / `STANDARD`）: `X = 18, Y = 13`
    - ガス入力ゲージ（`GuiGasGauge` / `STANDARD`）: `X = 40, Y = 13`
    - 進行矢印（`GuiProgress` / `ProgressType.RIGHT`）: `X = 68, Y = 38`（進捗率 `operatingTicks / ticksRequired.toDouble()` を表示）
    - 出力スロット（`outputSlot`）: `X = 116, Y = 35`
    - エネルギーバー（`GuiVerticalPowerBar`）: `X = 164, Y = 15`
    - エネルギータブ（`GuiEnergyTab`）: `GuiEnergyTab(this, tile.energyContainer)`
- `ClientRegistration.kt` に `MenuScreens.register(ModContainerTypes.POLYMERIZER.get(), ::GuiPolymerizer)` を追加。
- `ModBlockStateProvider.kt` に `polymerizer` のBlockState/モデル生成を追加。

