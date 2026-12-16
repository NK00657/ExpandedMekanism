# タスク：V2 圧力（減圧）システム基盤「空気ガス」および「AirDuct（専用ダクト）」の実装

## 目的
Mekanism標準の加圧チューブ（PressurizedTube）や他Modの汎用パイプでは接続・輸送できない「空気（Air）」専用インフラを構築し、真空アーク炉などの減圧（真空引き）ギミックの基盤とする。

## 実装要件

### 1. 空気ガス（ModGases.AIR）の登録
- `registry/ModGases.kt` に `AIR` ガスを登録する（淡い水色・半透明 tint、例: `0xCCE8FF`）。
- 既存の `ChemicalOxidizer` や `GasBurningGenerator` 等の汎用レシピには混ぜない。

### 2. 専用Capability：IAirDuctHandler の定義
- パッケージ：`io.github.nk00657.expandedmekanism.common.capabilities`
- 既存の `Capabilities.GAS_HANDLER`（`IGasHandler`）とは完全に分離した独自Capability `AIR_DUCT_HANDLER` を登録する。
- メソッド設計（最小構成）：
    - `fun getAirStored(): Long`
    - `fun getAirCapacity(): Long`
    - `fun insertAir(amount: Long, action: Action): Long`（受け入れた量を返す）
    - `fun extractAir(amount: Long, action: Action): Long`（抽出した量を返す）
    - `fun canConnectAirDuct(side: Direction): Boolean`
- **重要（既存パイプ遮断）**：真空引き対象となる機械の内部空気タンクは、Mekanism標準の `getGasTanks()` には一切公開しないこと。これによりバニラの加圧チューブや他Modパイプからの接続・抜き取りを物理的に遮断する。

### 3. AirDuct（専用ダクトブロック・BlockEntity）の実装
- 登録名：`air_duct`（`ModBlocks` / `ModItems` / `ModBlockEntities` に登録）
- ブロック形状（VoxelShape）：
    - 中心コア（6x6x6）＋ 隣接ブロックの `AIR_DUCT_HANDLER` Capability（`canConnectAirDuct(side.opposite) == true`）を検知した方向へ伸びるアーム（6x6x5）を動的に接続・描画する。
    - Mekanismの `PressurizedTube` クラスは継承せず、独立した `BaseEntityBlock` + `BlockEntity` として軽量実装する。
- 輸送ロジック（`tickServer`）：
    - 各ダクトが内部バッファ（容量例：`10,000 mB`）を持ち、隣接する `AIR_DUCT_HANDLER` と空気量を平準化（Equalize）する。
    - コンフィギュレーター（Mekanismの `IConfigurable` またはレンチ右クリック）で各面のモード（`NORMAL` / `PULL` / `PUSH` / `NONE`）を切り替え可能にする。
        - `PULL` 面：隣接する機械（真空アーク炉など）から強制的に空気を吸い出す（減圧・真空引き動作）。
        - `PUSH` 面：隣接する排気ベント・空気分留設備・ダクトへ空気を送り出す。

### 4. 簡易排気ベント（AirVentBlock）または確認用デバイス
- 吸い出した空気を大気中に逃がす終端ブロック `air_vent`（`AIR_DUCT_HANDLER` を持ち、`insertAir` された空気を即座に破棄・消滅させるブロック）も合わせて実装し、単体で「機械 $\rightarrow$ AirDuct（PULL） $\rightarrow$ AirVent」の減圧ループがテストできるようにする。

### 5.