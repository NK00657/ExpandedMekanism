# タスク：V2 不安定中間体システム「Tick減衰ガス（UnstableGas）」の実装

## 目的
AE2（ME倉庫）やRS（Refined Storage）のスタック割れ・NBT汚染を引き起こさないよう、NBTを一切使わずに「タンク内に溜め込むほど毎Tick減衰・分解する不安定ガス」の共通コンポーネントを実装し、V2チタン精錬（四塩化チタン）および以降の素粒子・反物質工程の基盤とする。

## 実装要件

### 1. 不安定ガス属性またはレジストリの定義
- パッケージ：`io.github.nk00657.expandedmekanism.common.chemical`
- 不安定ガスの定義クラス／レジストリ（例：`UnstableGasRegistry` または専用の `ChemicalAttribute` である `UnstableGasAttribute`）を作成する。
- パラメータ設計：
  - `baseDecayRate: Double`（基本減衰確率／Tickあたりの基準減衰係数）
  - `byproductGas: Supplier<Gas>?`（減衰時に副生する廃ガス。不要な場合は `null`）
  - `heatPerDecay: Double`（減衰1mBあたりに発生する廃熱量。不要な場合は `0.0`）
- 初期登録ガス：
  - `ModGases.TITANIUM_TETRACHLORIDE`（四塩化チタン：チタン精錬の最初の不安定中間体、淡黄色 `0xFFF4B8`）を登録し、減衰時の副産物として `ModGases.HYDROGEN_CHLORIDE`（塩化水素ガス、またはバニラMekanismの `MekanismGases.HYDROGEN_CHLORIDE`）を微量生成するように設定する。

### 2. 汎用減衰コンポーネント（UnstableGasHandler）の実装
- パッケージ：`io.github.nk00657.expandedmekanism.common.tile.component`
- `ExpandedTileEntity`（または対象機械の `tickServer`）から1行で呼び出せる汎用ヘルパー／コンポーネント `UnstableGasHandler.tickDecay(...)` を実装する。
- **減衰アルゴリズム（貯蔵率比例・NBTゼロ）**：
  - 対象機械が保持する全 `IChemicalTank` を走査し、格納されている `Gas` が不安定ガス属性を持っているか判定する。
  - タンク内の貯蔵率 `ratio = stored.toDouble() / capacity.toDouble()` を算出する。
  - 貯蔵率が低い（パイプ直結で即座に次工程へ流れている）状態では減衰を極小に抑え、タンク内に大量に溜め込むほど急激に減衰するカーブ（例：`decayChance = baseDecayRate * (ratio * ratio)` または線形＋確率判定）で `shrinkStack` する。
  - 減衰が発生した分だけ、設定された `byproductGas`（出力用廃ガスタンクがある場合）の追加、および `IHeatHandler` への廃熱加算を行う。