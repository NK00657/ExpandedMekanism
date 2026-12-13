# タスク: JEI（Just Enough Items）連携の実装

`ModRecipes` に登録されている全カスタムJSONレシピ（蒸留塔、熱分解クラッカー、重合反応槽、その他JSON化済みの全レシピタイプ）をJEI上で閲覧できるようにするため、JEIプラグインおよび各レシピカテゴリを実装してください。

---

## 1. 実装方針・Mekanism JEI APIの利用ルール
- **プラグインエントリポイント**:
    - `client/jei/ExpandedMekanismJEI.kt` に `@JeiPlugin` アノテーションを付与し、`IModPlugin` を実装すること。
    - `getPluginUid()` は `ExpandedMekanism.rl("jei_plugin")` を返すこと。
- **IngredientTypeの使い分け**:
    - アイテム: `VanillaTypes.ITEM_STACK`
    - 液体（`FluidStack`）: `ForgeTypes.FLUID_STACK`（`.setFluidRenderer(capacity, false, width, height)` でゲージ描画サイズを指定）
    - ガス（`GasStack`）: **`MekanismJEI.TYPE_GAS`**（Mekanism本体が登録済みのガス用IngredientTypeを使用し、`.setCustomRenderer(MekanismJEI.TYPE_GAS, ChemicalStackRenderer(capacity, width, height))` でゲージ描画サイズを指定すること）
- **レシピ取得元**:
    - `registerRecipes(registration: IRecipeRegistration)` 内では、`Minecraft.getInstance().level?.recipeManager` から各 `ModRecipes` の `RecipeType` に紐づく全レシピを取得して登録すること。
- **ItemSubtypeの登録**:
    - `registerItemSubtypes` で `MekanismJEI.registerItemSubtypes(registry, ModBlocks.BLOCKS.allBlocks)` および `ModItems` に対してMekanism標準のNBTサブタイプ（蓄電量・タンク内容物・アップグレード等の識別）を登録すること。

---

## 2. 実装するJEIレシピカテゴリ（`client/jei/category/` 配下）
`ModRecipes` に登録されているカスタムレシピごとに `IRecipeCategory<T>` を実装してください（`BaseRecipeCategory` は `MekanismJEIRecipeType` を要求するため、標準の `IRecipeCategory<T>` を直接実装すること）。

### ① 共通ベース（任意・推奨: `BaseExpandedRecipeCategory.kt`）
- 背景サイズ（`IDrawable`）は `guiHelper.createBlankDrawable(width, height)` で作成し、`draw()` 内でスロット枠やゲージ枠・進行矢印・必要温度や消費熱量などの付随テキストを描画する。
- アイコンは `guiHelper.createDrawableIngredient(VanillaTypes.ITEM_STACK, ItemStack(対象ブロック))` で設定する。

### ② 各機械のカテゴリ仕様
1. **蒸留塔（`DistillationRecipeCategory`）**
    - **触媒（Catalyst）**: `ModBlocks.DISTILLATION_CONTROLLER`（および筐体ブロック）
    - **スロット配置**:
        - `INPUT`: 原油入力ゲージ（左端、縦長 `16x58`）
        - `OUTPUT`: 最大6種の液体出力ゲージ（右側に横並び、各 `16x58`）＋副産物アイテム（石油コークス等）がある場合は出力スロット `16x16`
    - **テキスト情報**: 必要温度（例: `600K` / `700K`）を `draw()` 内で描画。

2. **熱分解クラッカー（`ThermalCrackingRecipeCategory`）**
    - **触媒（Catalyst）**: `ModBlocks.THERMAL_CRACKER`
    - **スロット配置**:
        - `INPUT`: 入力液体ゲージ（左側、`16x58`）
        - `OUTPUT`（左ガス）: `MekanismJEI.TYPE_GAS`（右側1本目、`16x58`）
        - `OUTPUT`（右ガス）: `MekanismJEI.TYPE_GAS`（右側2本目、`16x58`）
    - **テキスト情報**: `recipe.minTemperature`（必要温度 K）および `recipe.heatConsumption`（消費熱量）を `draw()` 内で描画。

3. **重合反応槽（`PolymerizingRecipeCategory`）**
    - **触媒（Catalyst）**: `ModBlocks.POLYMERIZER`
    - **スロット配置**:
        - `INPUT`（液体）: 入力液体ゲージ（左1本目、`16x58`）
        - `INPUT`（ガス）: `MekanismJEI.TYPE_GAS`（左2本目、`16x58`）
        - `OUTPUT`（アイテム）: 出力アイテムスロット（右側、`16x16`）
    - **テキスト情報**: 所要時間（`duration` tick）および消費電力情報を `draw()` 内で描画。

4. **その他 `ModRecipes` に追加済みのJSONレシピがある場合**
    - `ModRecipes.kt` を確認し、上記3つ以外にもカスタム `RecipeType`（例：灯油ヒーター用レシピ等）が存在する場合は、同様の形式で `IRecipeCategory` と `registerRecipeCatalysts` / `registerRecipes` を追加すること。

---

## 3. 機械GUIからのクリック連携（`registerGuiHandlers`）
各機械のGUI画面（`GuiThermalCracker`, `GuiPolymerizer`, `GuiDistillationController` 等）の進行矢印・中央スクリーン付近をクリックした際に、該当機械のJEIレシピカテゴリが開くように `IGuiContainerHandler` を登録してください。

- `registration.addRecipeClickArea(GuiThermalCracker::class.java, x, y, width, height, ThermalCrackingRecipeCategory.RECIPE_TYPE)` の形式で各GUIの矢印／スクリーン座標に合わせて登録すること。

---

## 4. 検証手順
1. 実装完了後、`./gradlew compileKotlin` を実行してコンパイルエラー・型不一致（特に `MekanismJEI.TYPE_GAS` と `ChemicalStackRenderer` のジェネリクス周り）がないことを確認すること。
2. 可能であれば `./gradlew runClient` で起動し、JEI検索欄から原油・ナフサ・合成ゴム・各ガス（メタン・エタン・プロパン・ブタン）のレシピおよび用途検索（Rキー / Uキー）が正常に表示・機能することを確認すること。