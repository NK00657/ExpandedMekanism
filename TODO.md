# ExpandedMekanism V1 実装タスク（石油化学ライン・基礎QoL）

## 完了済み
- [x] CurseForge プロジェクト枠確保・Alpha審査通過
- [x] 蒸留塔（Distillation Tower）マルチブロックの基本実装

## 進行中・直近タスク（上から順に1つずつ実装）
- [ ] **石油系ガス・流体の追加とDataGen整備**
    - 原油、ナフサ、重質油、メタン、エタン、プロパン、ブタンの登録
    - ガス発電機（Gas-Burning Generator）への燃料登録（JSONレシピ / DataGen出力）
- [ ] **石油精製・熱加工マシンの実装（出力側から逆算）**
    - 熱分解炉（Thermal Cracker / Pyrolyzer）：`IHeatHandler` を用いた温度条件付きレシピ
    - 脱硫装置・油井ポンプ等のライン接続
- [ ] **高分子化学中間素材**
    - 合成ゴム・高性能プラスチックの精製レシピとアイテム追加
- [ ] **既存Mekanism機械のQoL・ファクトリー化（V1対象分）**
    - PRC（加圧反応室）のガスアップグレード対応
    - 化学酸化機（Chemical Oxidizer）のファクトリー化
    - 化学結晶化機（Chemical Crystallizer）のファクトリー化

## 実装しない（明示的除外）
- 他Mod鉱石（黄銅・亜鉛・銀・鉛・ニッケル・アルミ等）の5倍化スラリ対応は `MekanismMoreProcessing` と重複するため実装しない[cite: 1]。