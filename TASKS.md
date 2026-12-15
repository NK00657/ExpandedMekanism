# タスク: 新鉱石5種および関連アイテム・ブロックへのMekanism共通グレースケールテクスチャ適用とカラーティント実装

現在ミッシングテクスチャになっている新鉱石5種（`OreResource`：チタン・ニッケル・マグネシウム・ネオジム・タングステン）の全アイテム（各8種）および全ブロック（各4種）について、Mekanism本体の共通グレースケールテクスチャを参照し、`OreResource.tint` で自動着色されるように実装してください。

---

## 1. 事前調査（Mekanism 10.4.0.14 のアセット・クラス確認）
Mekanism本体のJAR（または `mekanism-10.4.0.db`）から以下のクラス・アセットパスを確認し、実在する正確なテクスチャパスを使用すること：
1. `mekanism.client.model.MekanismItemModelProvider`（インゴット・ナゲット・粉・汚れた粉・塊・欠片・結晶・原石に指定している `mekanism:item/...` の正確なテクスチャパス）
2. `mekanism.client.state.MekanismBlockStateProvider`（鉱石・深層鉱石・原石ブロック・金属ブロックのモデル構造と `mekanism:block/...` の正確なテクスチャパス）
3. `mekanism.client.render.MekanismColors`（`RegisterColorHandlersEvent.Item` / `Block` でのティント登録方法と `tintIndex` の扱い）

---

## 2. DataGen モデル・BlockState の修正

### ① `ModItemModelProvider.kt`
- `OreResource.entries` を走査し、各リソースの8アイテム（`raw_<name>`, `<name>_ingot`, `<name>_nugget`, `<name>_dust`, `dirty_<name>_dust`, `<name>_clump`, `<name>_shard`, `<name>_crystal`）について、Mekanism本体の対応するグレースケールテクスチャ（`mekanism:item/...`）を `layer0` に指定した `item/generated` モデルを生成すること。
- 外部Mod（`mekanism`）のテクスチャを参照する際は、`ExistingFileHelper` でエラーにならないよう `ResourcePackType.CLIENT_RESOURCES` または `trackGenerated` を適切に扱うこと。

### ② `ModBlockStateProvider.kt`
- `OreResource.entries` を走査し、各リソースの4ブロックについて以下を生成すること：
    - **金属ブロック（`<name>_block`）・原石ブロック（`raw_<name>_block`）**: Mekanismのグレースケール貯蔵ブロックテクスチャ（`mekanism:block/...`）を使用したモデルを生成。
    - **通常鉱石（`<name>_ore`）・深層鉱石（`deepslate_<name>_ore`）**:
        - 石（`minecraft:block/stone`）または深層岩（`minecraft:block/deepslate`）をベース（`tintindex` なし）とし、その上にMekanismのグレースケール鉱脈オーバーレイテクスチャを **`tintindex: 1`** で重ねた2層ブロックモデルを生成すること（石部分まで着色されないようにするため）。

---

## 3. クライアント側カラーティント登録（`ClientColorRegistration.kt` 等）
- `@Mod.EventBusSubscriber(modid = ExpandedMekanism.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = [Dist.CLIENT])` で以下を登録すること：
    1. **`RegisterColorHandlersEvent.Item`**:
        - 全5リソースの8アイテム、および4ブロックのBlockItemに対して `resource.tint` を返す `ItemColor` を登録する。
    2. **`RegisterColorHandlersEvent.Block`**:
        - 全5リソースの4ブロックに対して `BlockColor` を登録する。
        - 鉱石ブロック（`<name>_ore`, `deepslate_<name>_ore`）は `tintIndex == 1` のときのみ `resource.tint` を返し、それ以外は `-1`（`0xFFFFFF`）を返すこと。
        - 金属ブロック・原石ブロックは `resource.tint` を返すこと。

---

## 4. 検証手順
1. `./gradlew runData` を実行し、`src/generated/resources/assets/expandedmekanism/models/` 配下のモデルJSONに `mekanism:item/...` および `mekanism:block/...` が正しく出力されていることを確認すること。
2. `./gradlew compileKotlin` を実行し、コンパイルエラーがないことを確認すること。