# タスク: PRC（加圧反応室）へのガスアップグレード（Upgrade.GAS）対応 Mixin の実装

Mekanism 10.4.0.14 の加圧反応室（Pressurized Reaction Chamber / PRC）に対し、ガスアップグレード（`Upgrade.GAS`）の挿入許可およびガス消費量削減効果を適用する Mixin を実装してください。

---

## 1. 事前調査（`mekanism-10.4.0.db` および逆コンパイル参照）
実装前に、必ず対象バージョンの Mekanism 10.4.0.14 のクラス構造を確認すること：
1. `mekanism.common.registries.MekanismBlockTypes` における `PRESSURIZED_REACTION_CHAMBER` の定義（`withSupportedUpgrades` の引数・初期化タイミング）。
2. `mekanism.common.tile.machine.TileEntityPressurizedReactionChamber` における以下の実装：
    - `recalculateUpgrades(Upgrade)` のオーバーライド有無
    - `CachedRecipe`（`PressurizedReactionCachedRecipe`）の生成箇所およびガス消費量（`setRequiredGas` / `gasPerTick` 等）の計算メソッド
    - Mekanism本体の他のガスアップグレード対応機械（`TileEntityChemicalDissolutionChamber` や `TileEntityChemicalInjectionChamber` 等）における `MekanismUtils.getGasPerTickMeanMultiplier` の標準的な適用パターン

---

## 2. Mixin 実装要件（重要: Mixin クラスは必ず Java で記述すること）
- **配置パッケージ**: `io.github.nk00657.expandedmekanism.mixin`（Javaソースディレクトリ `src/main/java/...` 配下）
- **Mixin 設定ファイル**: `src/main/resources/expandedmekanism.mixins.json` の `"mixins"` 配列へ新規作成した Mixin クラス名を登録すること（`refmap` や `compatibilityLevel` 等の既存設定は維持すること）。

### ① `Upgrade.GAS` のサポート追加（`MixinMekanismBlockTypes` 等）
- `MekanismBlockTypes.PRESSURIZED_REACTION_CHAMBER` の `BlockTypeTile` に対し、アップグレードスロットへ `Upgrade.GAS` を挿入・認識できるようにする。
- 実装方法の例（調査結果に合わせて安全な方を選択）：
    - `MekanismBlockTypes` の静的初期化ブロック末尾（`@Inject(method = "<clinit>", at = @At("TAIL"))`）で `PRESSURIZED_REACTION_CHAMBER.get(AttributeUpgradeSupport.class)` からサポートアップグレード集合を取得し、`Upgrade.GAS` を追加する。
    - または `AttributeUpgradeSupport#getSupportedUpgrades` 側で対象ブロックタイプを判定して `Upgrade.GAS` を含める。

### ② ガス消費量へのアップグレード倍率反映（`MixinTileEntityPressurizedReactionChamber`）
- `TileEntityPressurizedReactionChamber` にて、搭載されている `Upgrade.GAS` の枚数に応じたガス消費量軽減（`MekanismUtils.getGasPerTickMeanMultiplier(this)` または `MekanismUtils.getGasPerTickMean(this, baseUsage)`）が実際に機能するようにする。
- **確認すべき挙動**:
    1. `recalculateUpgrades(Upgrade)` で `Upgrade.GAS` が変更された際、ガス消費倍率（またはキャッシュレシピ側の消費量計算）が即座に再計算されること。
    2. スピードアップグレード（`Upgrade.SPEED`）とガスアップグレード（`Upgrade.GAS`）を併用した場合でも、Mekanismの標準的な化学機械（化学溶解室・化学注入室等）と同じ計算式でガス消費量が軽減されること。
    3. PRCのGUI上のアップグレードタブ（`GuiUpgradeWindow`）で `Gas Upgrade` が有効アイテムとして表示・挿入でき、1回のレシピ完了で消費されるガス量が確実に減少すること。

---

## 3. 検証手順
1. Mixin クラスおよび `expandedmekanism.mixins.json` の編集後、`./gradlew compileJava compileKotlin` を実行し、Mixin アノテーションプロセッサ（`refmap` 生成）およびコンパイルがエラー・警告なしで通ることを確認すること。
2. 可能であれば `./gradlew runClient` で起動し、PRCのアップグレードスロットにガスアップグレード（最大8枚）を挿入して稼働させ、レシピ実行時のガス消費量が減少することを実機確認すること。