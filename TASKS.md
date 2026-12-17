# タスク：T6「超越（Transcendent）」基盤（極限合金・超越制御回路・拡張筐体・真空精密加工機）の実装

## 目的
T5（究極）までの冶金吹込機ルートから脱却し、V2の真空システム（`AirDuct` / `AirVent`）と既存素材（チタン・エアロゲル・炭化タングステン・ネオジム磁石）を統合するT6基盤を実装する。

## 実装要件

### 1. 新規アイテム・ブロックの登録
- **アイテム（`ModItems`）**:
  - `extreme_alloy`（極限合金）：T6〜の基本合金
  - `transcendent_control_circuit`（超越制御回路）：T6制御回路
- **ブロック（`ModBlocks`）**:
  - `expanded_casing`（拡張筐体）：T6〜T8共通の機械筐体ブロック
- **新規機械（`ModBlocks` / `ModBlockEntities` / GUI / Container / Recipe / JEI）**:
  - `precision_fabricator`（真空精密加工機）

### 2. 真空精密加工機（`precision_fabricator`）の仕様
- **入力スロット**: 最大 **4スロット**（回路＋複数中間素材を組み合わせる精密加工用）
- **出力スロット**: 1スロット
- **真空条件（`IAirDuctHandler`）**:
  - 内部空気タンク（容量例：`10,000 mB`）を持ち、Mekanism標準の `GAS_HANDLER` には非公開とする。
  - 空気残量が閾値（例：`50 mB`）以下のときのみ加工が進行する。稼働中に閾値を超えた場合は進行を一時停止またはリセットする。
- **電力・アップグレード**:
  - 基準消費電力と電力バッファを設定し、Mekanism標準の `Upgrade.SPEED` / `Upgrade.ENERGY` に対応する。
- **カスタムJSONレシピタイプ**: `precision_fabricating`（`ingredients` 配列で1〜4個の `Ingredient`、出力 `ItemStack`、必要時間・消費電力を定義）。

### 3. レシピの実装（JSON DataGen）
- **極限合金（`extreme_alloy`）**:
  - 機械：`VacuumArcFurnace`（真空アーク溶解炉）
  - 材料：`titanium_ingot` ＋ `mekanism:alloy_atomic` ＋ `neodymium_ingot`（または `#forge:ingots/neodymium`）
- **超越制御回路（`transcendent_control_circuit`）**:
  - 機械：`PrecisionFabricator`（真空精密加工機）
  - 材料：`mekanism:ultimate_control_circuit` ＋ `aerogel` ＋ `extreme_alloy` ＋ `tungsten_carbide`
- **拡張筐体（`expanded_casing`）**:
  - 機械：通常の作業台レシピ（`ShapedRecipe`）
  - 材料案：外枠に `extreme_alloy`、四隅に `tungsten_carbide`、中央に `mekanism:steel_casing`（または `neodymium_magnet` 等を組み込んだT6らしい構成）
