# タスク：V2 チタン精錬ライン（クロール法＋蒸留精製＋真空アーク溶解）の実装

## 目的
V1の蒸留塔（DistillationController）および新設の汎用機械（溶融炉・還元炉）・専用機械（塩化反応炉・真空アーク溶解炉）を組み合わせ、不安定ガス減衰（UnstableGasHandler）と真空配管（AirDuct）を活用したリアルなチタン精錬ラインを実装する。

## 実装要件

### 1. 新規物質・アイテムの登録
- **ガス（`ModGases`）**:
  - `crude_titanium_tetrachloride`（粗四塩化チタンガス）：不安定ガス（`UnstableGas`）として登録。減衰時に塩化水素ガスを副生。
  - `purified_titanium_tetrachloride`（精製四塩化チタンガス）：不安定ガスとして登録（粗製よりやや減衰率が低い）。
- **流体（`ModFluids`）**:
  - `liquid_crude_titanium_tetrachloride`（液体粗四塩化チタン）
  - `liquid_purified_titanium_tetrachloride`（液体精製四塩化チタン）
  - `molten_magnesium`（溶融マグネシウム）
  - `molten_magnesium_chloride`（溶融塩化マグネシウム / 副産物）
- **アイテム（`ModItems`）**:
  - `titanium_sponge`（スポンジチタン）
  - `titanium_ingot` / `titanium_dust` / `titanium_nugget`（チタンインゴット類）
  - `magnesium_ingot` / `magnesium_dust`（マグネシウム類 ※既存鉱石・塩水処理等から入手可能にする）
  - `impurity_slag`（精製不純物スラグ：蒸留副産物）

### 2. 新規機械の実装（4種）
1. **塩化反応炉（`chlorination_reactor` / `ChlorinationReactorBlockEntity`）**
  - 入力：アイテム（鉱石/粉＋炭素源）＋ ガス（塩素）＋ 熱（`IHeatHandler`）
  - 出力：ガス（粗四塩化チタンガス）＋ 副生ガス（一酸化炭素または廃ガス）
  - 出力タンクに `UnstableGasHandler.tickDecay(...)` を適用すること。
2. **溶融炉（`melting_furnace` / `MeltingFurnaceBlockEntity`）**
  - 汎用的な高温融解機械。
  - 入力：アイテム（マグネシウムインゴット等）＋ 熱（`IHeatHandler`）
  - 出力：流体（溶融マグネシウム等）
3. **還元炉（`reduction_furnace` / `ReductionFurnaceBlockEntity`）**
  - 汎用的な化学還元機械（今後の他レシピにも拡張可能なカスタムJSONレシピタイプ `reduction` を定義）。
  - 入力：ガス（精製四塩化チタンガス）＋ 流体（溶融マグネシウム）＋ 電力/熱
  - 出力：アイテム（スポンジチタン）＋ 流体（溶融塩化マグネシウム）
  - 入力ガスタンクに `UnstableGasHandler.tickDecay(...)` を適用すること。
4. **真空アーク溶解炉（`vacuum_arc_furnace` / `VacuumArcFurnaceBlockEntity`）**
  - 入力：アイテム（スポンジチタン）＋ 電力 ＋ 超高温熱（`IHeatHandler`）
  - **真空条件**：内部空気タンク（容量例 `10,000 mB`、初期状態は満タンまたは徐々に大気が流入する設定）を持ち、`IAirDuctHandler` 経由でのみ排気可能とする（標準 `GAS_HANDLER` には非公開）。
  - 空気残量が閾値（例：`50 mB`）以下かつ目標温度以上のときのみ精錬が進行し、`titanium_ingot` を出力する。稼働中に空気残量が閾値を超えた場合は進行リセット（またはスラグ化）。

### 3. 既存機械・蒸留塔とのレシピ接続（JSONレシピ DataGen）
- 回転式凝縮機（Mekanism標準）のレシピ：
  - `crude_titanium_tetrachloride`（ガス） $\leftrightarrow$ `liquid_crude_titanium_tetrachloride`（流体）
  - `purified_titanium_tetrachloride`（ガス） $\leftrightarrow$ `liquid_purified_titanium_tetrachloride`（流体）
- 蒸留塔（既存の `DistillationController` のレシピ）に追加：
  - `liquid_crude_titanium_tetrachloride` $\rightarrow$ `liquid_purified_titanium_tetrachloride` ＋ `impurity_slag`
- クローズドループ回収レシピ：
  - `molten_magnesium_chloride` を電解分離（または既存機械加工）して `magnesium_dust` と `chlorine` ガスへ還元回収できるレシピを追加する。

