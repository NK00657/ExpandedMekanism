# AGENTS.md - プロジェクト憲法・開発規約

## 0. 絶対禁止事項（Hard Constraints — 最重要）
- **プロジェクト名・Mod名・Mod ID・パッケージ名の不一致を絶対に修正・統一しないこと。**
    - ディレクトリ名 / プロジェクト名（`ExtendedMekanism`）と、実際のMod名・Mod ID・パッケージルートが一致していないのは初期構築時からの仕様である。
    - `settings.gradle` / `gradle.properties` / `mods.toml` / リソースパス（`assets/<mod_id>/`, `data/<mod_id>/`）の値をそのまま正とし、「表記を揃える」リファクタリングは一切禁止する。
- **既存のスペルミス・タイポを絶対に勝手に修正しないこと。**
    - 既存の変数名・関数名・クラス名・パッケージ名・レジストリID・リソースロケーションに含まれるタイポはすべて意図的な仕様（後方互換性・ワールドデータ維持のため）である。既存の識別子は一字一句そのまま維持すること。
- **リクエスト範囲外のコードや定数を勝手に変更しないこと。**

---

## 1. 行動前チェックリスト（Required Reading）
コードの提案・作成・編集を行う前に、必ず以下の順序で確認を行うこと：
1. 本ファイル（`AGENTS.md`）および `TODO.md` を読む。
2. `git status --short --branch` を確認し、既存の未コミット変更を壊さないこと。
3. Minecraft / Forge / Mekanism のAPIを記憶や推測で書かず、必ずリポジトリ内の既存実装や依存キャッシュ内の実シグネチャを確認すること。
4. 直接 `./gradlew` や `.\gradlew` を実行しないこと。


---

## 2. プロジェクト概要（Project Identity）
※以下は変更不可の基準値（実ファイルの定義と一致させること）：
- **Project Directory / Root Name:** `ExtendedMekanism`
- **Mod Display Name:** `Expanded Mekanism`
- **Mod ID:** `expandedmekanism`
- **Package Root:** `src/main/kotlin/io.github.nk00657.expandedmekanism`
- **Toolchain:** Minecraft `1.20.1` / Forge / Mekanism / Kotlin (Kotlin for Forge) / JEI

---

## 3. 現在の開発スコープ（V1限定）
- 現在の実装ターゲットは **V1（石油化学コンビナート ＆ 基礎QoL）** のみ（詳細は `TODO.md` を参照）。
- **スコープ外（実装禁止）：**
    - V2以降の構想（線形加速器、ダークマター、D-D/D-He3核融合、T6〜T8ティア、新鉱石・合金）は現在実装しない。
    - 他Mod鉱石（黄銅・亜鉛・銀・鉛・ニッケル・アルミ等）の5倍化スラリ対応は実装対象外（没）。

---

## 4. コーディング規約・DataGenルール
- **コメント規約：**
    - マジックナンバーとなる数値には、必ずコメントでその値の意図・根拠を記述すること。
    - 名前から動作や役割が推測できない変数・関数・クラスには、動作と意図をコメントで記述すること。
    - 既存のコードに変更を加えた場合は、`// MODIFIED:` や `// ADDED:` 等のコメントを用いて変更点を明確にマークすること。
- **DataGen駆動：**
    - レシピ・言語ファイル（翻訳キー）・タグ・ルートテーブル等はハードコードせず、DataGenプロバイダ経由で生成・管理すること。
    - 既存の蒸留塔（Distillation Tower）や登録クラスの実装パターンに倣い、`DeferredRegister` の登録順とDataGenの参照整合性を保つこと。
- **Project固有ルール:**
    - 新規機械は必ず `BlockTypeTile（BlockTileBuilder）＋ BlockTileModel ＋ ItemBlockMachine` を使用し、自作Blockクラスは作らない。
    - 熱を扱う機械は必ず `IExpandedHeatMachine by HeatMachineDelegate()` を委譲し、`HeatMachineDelegate.createSingleCapacitorHolder` を使う。
    - ブロック・アイテム・流体・ガスを追加する際は手動で `lang/*.json` を編集せず、必ず `@Translation` アノテーションを付与すること。

---

## 5. 検証ハーネス（自己修正ループ）
- コードを作成・編集した後は、必ず以下の検証スクリプトを実行してコンパイル・型チェックを行うこと：
    - 通常時：`powershell -File scripts/verify-ai.ps1`
    - DataGen関連の変更時：`powershell -File scripts/verify-ai.ps1 -IncludeDataGen`
- `VERIFY_FAILED` が返った場合は、圧縮エラーログを読んで原因箇所のみを修正し再検証すること。
- **リトライ上限：** 同じエラーで **3回** 連続失敗した場合は推測での修正を打ち切り、エラー内容と調査結果を報告して人間の判断を仰ぐこと。
- `verify-ai.ps1` や `Gradle` コマンドを実行して 5〜10分以上ログ出力の更新が止まったまま応答が返らない場合は、ハングとみなしてコマンドを打ち切り、残存プロセスを確認した上で 1 回だけ再実行する

## 6. 外部ライブラリ及びAPIの使用
- MekanismのAPIを使用する場合は、必ず公式ドキュメントや既存の実装例を参照し、推測での使用は避けること。
- また、`docs\api_refs\...`に記載されているAPIの使用例や注意点を確認し、適切な方法で実装すること。
- Mekanism の仕様を確認する際は推測で書かず `mod-api-ref` の `search_api` と `get_class_source` を優先的に引くこと:
  - クラス・メソッド・定数のシグネチャ検索：`search_api`（`layer` は `api` / `prefab` / `representative` で絞り込み可能）
  - 抽象基底クラスや代表機械（酸化機・加圧反応室・抵抗加熱器・蒸発塔）の実装全文確認：`get_class_source`
  - JEI 連携（`IModPlugin` / `IRecipeCategory` 等）の実装時は `library: "jei-1.20.1"` と `library: "mekanism-10.4.0"`（`MekanismJEI` / `BaseRecipeCategory`）の両方を参照すること。
  - DataGen・汎用テクスチャパス・モデル生成：`library: "mekanism-datagen-10.4.0"`

注釈:もし矛盾するような指示があった場合には、必ずこの `AGENTS.md` の内容を優先すること。