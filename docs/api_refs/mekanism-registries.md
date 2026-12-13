# Mekanism 10.4.0 × Kotlin for Forge レジストリ登録 逆引きチートシート

> 本ドキュメントは **ExtendedMekanism** リポジトリの既存実装（`ModGases`, `ModFluids`, `ModBlocks`, `ModBlockTypes`, `ModBlockEntities`, `ModContainerTypes`, `ModItems`, `ModCreativeTabs`, `ModRecipes`, `ExpandedMekanism`, `ClientRegistration`）および Mekanism `1.20.1-10.4.0.14` / Kotlin for Forge `4.11.0` の実シグネチャに基づく逆引きリファレンスです。

---

## 目次
1. [プロジェクト前提と Kotlin for Forge 基本構成](#1-プロジェクト前提と-kotlin-for-forge-基本構成)
2. [逆引き早見表](#2-逆引き早見表)
3. [ガス登録（`GasDeferredRegister` / `GasAttributes`）](#3-ガス登録gasdeferredregister--gasattributes)
4. [その他のケミカル登録（InfuseType / Pigment / Slurry）](#4-その他のケミカル登録infusetype--pigment--slurry)
5. [流体登録（`FluidDeferredRegister` / クライアント着色）](#5-流体登録fluiddeferredregister--クライアント着色)
6. [ブロック・機械・BlockEntity・ContainerType・BlockType 登録](#6-ブロック機械blockentitycontainertypeblocktype-登録)
7. [アイテム・クリエイティブタブ・レシピ登録](#7-アイテムクリエイティブタブレシピ登録)
8. [ハマりポイント・Kotlin 特有の注意点](#8-ハマりポイントkotlin-特有の注意点)

---

## 1. プロジェクト前提と Kotlin for Forge 基本構成

### 1.1 ツールチェーン基準値（`gradle.properties` / `mods.toml`）
- **Minecraft:** `1.20.1`
- **Forge:** `47.4.0`（`loaderVersion="[4,)"`）
- **Mekanism:** `1.20.1-10.4.0.14`
- **Kotlin:** `1.9.22`
- **Kotlin for Forge:** `4.11.0`（`modLoader="kotlinforforge"`）
- **Mod ID:** `expandedmekanism`（パッケージルート: `io.github.nk00657.expandedmekanism`）

> **注意（`AGENTS.md` 規約）:** 既存の識別子・パッケージ名・タイポ（`dategen` など）は後方互換性・規約上の仕様であり変更禁止です。

### 1.2 Mod エントリポイントとイベントバス
Kotlin for Forge では `thedarkcolour.kotlinforforge.forge.MOD_BUS`（および `FORGE_BUS`）を利用します。

```kotlin
import io.github.nk00657.expandedmekanism.common.event.ModFuelTweaks
import io.github.nk00657.expandedmekanism.registry.*
import net.minecraft.resources.ResourceLocation
import net.minecraftforge.fml.common.Mod
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent
import thedarkcolour.kotlinforforge.forge.MOD_BUS
import java.util.function.Consumer

@Mod(ExpandedMekanism.MOD_ID)
class ExpandedMekanism {
    companion object {
        const val MOD_ID: String = "expandedmekanism"
        @Suppress("DEPRECATION")
        fun rl(path: String) = ResourceLocation(MOD_ID, path)
    }

    init {
        val bus = MOD_BUS

        ModBlocks.register(bus)
        ModItems.ITEMS.register(bus)
        ModBlockEntities.register(bus)
        ModFluids.register(bus)
        ModGases.register(bus)
        ModCreativeTabs.register(bus)
        ModContainerTypes.register(bus)
        ModRecipes.register(bus)

        // セットアップイベント例（Consumer明示でオーバーロード曖昧さを回避）
        bus.addListener(Consumer<FMLCommonSetupEvent> { event ->
            event.enqueueWork {
                ModFuelTweaks.nerfEthylene()
            }
        })
    }
}
```

### 1.3 Kotlin for Forge 主要ヘルパー（`kfflib-4.11.0` 確認済み）
| 機能 | 正確な import | 用途 |
|---|---|---|
| Mod イベントバス | `thedarkcolour.kotlinforforge.forge.MOD_BUS` | `DeferredRegister` やライフサイクルイベント登録 |
| Forge イベントバス | `thedarkcolour.kotlinforforge.forge.FORGE_BUS` | ゲームプレイ中イベント登録 |
| 委譲プロパティ登録 | `thedarkcolour.kotlinforforge.forge.registerObject` | Forge標準 `DeferredRegister<V>` で `val ITEM by ITEMS.registerObject("id") { ... }` と書ける |
| サイド限定実行 | `thedarkcolour.kotlinforforge.forge.runWhenOn` / `runForDist` | クライアント・サーバー分岐 |

---

## 2. 逆引き早見表

| 登録したいもの | DeferredRegister クラス | 返り値型（RegistryObject） | 主な実装パッケージ |
|---|---|---|---|
| **ガス (`Gas`)** | `GasDeferredRegister` | `GasRegistryObject<Gas>` | `mekanism.common.registration.impl` |
| **注入物質 (`InfuseType`)** | `InfuseTypeDeferredRegister` | `InfuseTypeRegistryObject<InfuseType>` | `mekanism.common.registration.impl` |
| **顔料 (`Pigment`)** | `PigmentDeferredRegister` | `PigmentRegistryObject<Pigment>` | `mekanism.common.registration.impl` |
| **スラリー (`Slurry`)** | `SlurryDeferredRegister` | `SlurryRegistryObject<Slurry, Slurry>` | `mekanism.common.registration.impl` |
| **流体一式（FluidType+液体+Block+バケツ）** | `FluidDeferredRegister` | `FluidRegistryObject<MekanismFluidType, Source, Flowing, LiquidBlock, BucketItem>` | `mekanism.common.registration.impl` |
| **ブロック + BlockItem 一式** | `BlockDeferredRegister` | `BlockRegistryObject<BLOCK, ITEM>` | `mekanism.common.registration.impl` |
| **アイテム（本Modパターン）** | `DeferredRegister.create(ForgeRegistries.ITEMS, ...)` | `RegistryObject<Item?>?` | `net.minecraftforge.registries` |
| **アイテム（Mekanismラッパー）** | `ItemDeferredRegister` | `ItemRegistryObject<ITEM>` | `mekanism.common.registration.impl` |
| **BlockEntity (`BlockEntityType`)** | `TileEntityTypeDeferredRegister` | `TileEntityTypeRegistryObject<BE>` | `mekanism.common.registration.impl` |
| **GUI コンテナ (`MenuType`)** | `ContainerTypeDeferredRegister` | `ContainerTypeRegistryObject<CONTAINER>` | `mekanism.common.registration.impl` |
| **クリエイティブタブ** | `DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ...)` / `CreativeTabDeferredRegister` | `RegistryObject<CreativeModeTab>` / `CreativeTabRegistryObject` | Forge / `mekanism.common.registration.impl` |
| **レシピタイプ / シリアライザ** | `DeferredRegister` (`ForgeRegistries.RECIPE_TYPES` 等) / `RecipeTypeDeferredRegister` / `RecipeSerializerDeferredRegister` | `RegistryObject<...>` | Forge / `mekanism.common.registration.impl` |

---

## 3. ガス登録（`GasDeferredRegister` / `GasAttributes`）

### 3.1 正確な import
```kotlin
import io.github.nk00657.expandedmekanism.ExpandedMekanism
import io.github.nk00657.expandedmekanism.dategen.Translation
import mekanism.api.chemical.gas.Gas
import mekanism.api.chemical.gas.GasBuilder
import mekanism.api.chemical.gas.attribute.GasAttributes
import mekanism.api.math.FloatingLong
import mekanism.common.registration.impl.GasDeferredRegister
import mekanism.common.registration.impl.GasRegistryObject
import net.minecraftforge.eventbus.api.IEventBus
```

### 3.2 基本登録例（`ModGases.kt` パターン）
`GasDeferredRegister.register(name, color, vararg attributes)` は内部で `GasBuilder.builder().tint(color)` を生成し、`attributes` をすべて付与して `Gas` を登録します。
※ `color` はアルファ無しの **RGB 24bit（`0xRRGGBB`）** を指定します。

```kotlin
object ModGases {
    val GASES: GasDeferredRegister = GasDeferredRegister(ExpandedMekanism.MOD_ID)

    // 数値を FloatingLong に変換するプロジェクト共通拡張プロパティ
    inline val Number.floatingLong: FloatingLong
        get() = FloatingLong.create(this.toDouble())

    // 翻訳DataGen（ModLanguageProvider）のため、ガスには必ず @Translation を付与する
    @Translation(ja = "LPG", en = "LPG")
    val LPG: GasRegistryObject<Gas> =
        GASES.register("lpg", 0xABABAB, GasAttributes.Fuel(80, 8000.floatingLong))

    @Translation(ja = "ガソリン", en = "Gasoline")
    val GASOLINE: GasRegistryObject<Gas> =
        GASES.register("gasoline", 0xF0E050, GasAttributes.Fuel(5, 100000.floatingLong))

    fun register(bus: IEventBus) {
        GASES.register(bus)
    }
}
```

### 3.3 カスタムテクスチャや `GasBuilder` を直接使う登録
```kotlin
val CUSTOM_GAS: GasRegistryObject<Gas> = GASES.register("custom_gas") {
    Gas(
        GasBuilder.builder(ExpandedMekanism.rl("liquid/custom_gas"))
            .tint(0x33AAFF)
            .with(GasAttributes.Fuel(20, FloatingLong.createConst(12000.0)))
    )
}
```

### 3.4 `GasAttributes`（Mekanism 10.4.0 実シグネチャ）
`mekanism.api.chemical.gas.attribute.GasAttributes` には以下の属性が定義されています：

| 属性クラス | コンストラクタ引数 | 用途・備考 |
|---|---|---|
| `GasAttributes.Fuel` | `(burnTicks: Int, energyDensity: FloatingLong)`<br>または `(burnTicks: IntSupplier, energyDensity: FloatingLongSupplier)` | **ガス発電機（Gas-Burning Generator）燃料設定**。<br>1 mBあたりの燃焼tick数（>0）と総エネルギー密度（>0）を指定。 |
| `GasAttributes.Radiation` | `(radioactivity: Double)` | 放射性ガス。単位は `Sv/h`（>0）。コンテナ検証対象になる。 |
| `GasAttributes.CooledCoolant` | `(heatedGas: IGasProvider, thermalEnthalpy: Double, conductivity: Double)` | 核分裂炉冷却材（低温側）。`conductivity` は `0 < c <= 1`。 |
| `GasAttributes.HeatedCoolant` | `(cooledGas: IGasProvider, thermalEnthalpy: Double, conductivity: Double)` | 核分裂炉冷却材（高温側）。 |

> **ガス登録だけでガス発電機に対応:** Mekanism 10.4.0 では、ガスに `GasAttributes.Fuel` を付与するだけでガス発電機（Gas-Burning Generator）の燃料として自動認識されます（専用レシピJSONは不要）。

### 3.5 `GasRegistryObject` と `FloatingLong` の使い方
- `ModGases.LPG.get()` / `ModGases.LPG.chemical` → `Gas` インスタンスを取得（`IGasProvider` を実装）
- `ModGases.LPG.getStack(10L)` → `GasStack(gas, 10L)` を生成（引数は `Long`）
- `ModGases.LPG.internalRegistryName` → レジストリのパス文字列（例: `"lpg"`）
- `FloatingLong.create(double)` / `FloatingLong.create(long)` → 可変（mutable）な `FloatingLong`
- `FloatingLong.createConst(double)` → 不変定数用（`ModBlockTypes` のエネルギー設定などに推奨）

---

## 4. その他のケミカル登録（InfuseType / Pigment / Slurry）

いずれも `WrappedDeferredRegister` を継承しており、`register(bus)` で MOD バスへ登録します。

| 種別 | Register クラス (`mekanism.common.registration.impl`) | 登録メソッド例 |
|---|---|---|
| **InfuseType** | `InfuseTypeDeferredRegister` | `INFUSE_TYPES.register("name", 0xRRGGBB)`<br>`INFUSE_TYPES.register("name", textureRl, barColor)` |
| **Pigment** | `PigmentDeferredRegister` | `PIGMENTS.register("name", 0xRRGGBB)`<br>`PIGMENTS.register("name", textureRl)` |
| **Slurry** | `SlurryDeferredRegister` | `SLURRIES.register("base_name") { builder -> builder.tint(0xRRGGBB).ore(oreTagKey) }` |

> `SlurryDeferredRegister.register("base_name", ...)` を呼ぶと、自動的に `dirty_base_name` と `clean_base_name` の2つが登録され、`SlurryRegistryObject<Slurry, Slurry>` が返ります。
> （※ `TODO.md` 通り V1 では他Mod鉱石の5倍化スラリー対応は実装対象外です。）

---

## 5. 流体登録（`FluidDeferredRegister` / クライアント着色）

### 5.1 正確な import
```kotlin
import io.github.nk00657.expandedmekanism.ExpandedMekanism
import io.github.nk00657.expandedmekanism.dategen.Translation
import mekanism.common.registration.impl.FluidDeferredRegister
import net.minecraft.sounds.SoundEvents
import net.minecraftforge.common.SoundActions
import net.minecraftforge.eventbus.api.IEventBus
```

### 5.2 登録手順と仕組み（`ModFluids.kt` パターン）
`FluidDeferredRegister` は内部で `Block`, `Fluid`, `FluidType`, `Item` の4つの `DeferredRegister` を保持し、1回の `register(...)` で以下を一括登録します：
- FluidType: `<modid>:<name>`（翻訳キーは `block.<modid>.<name>` に自動設定）
- Still Fluid: `<modid>:<name>`
- Flowing Fluid: `<modid>:flowing_<name>`
- LiquidBlock: `<modid>:<name>`（色相に近い `MapColor` を自動選択）
- BucketItem: `<modid>:<name>_bucket`

```kotlin
object ModFluids {
    val FLUIDS: FluidDeferredRegister = FluidDeferredRegister(ExpandedMekanism.MOD_ID)

    @Translation(ja = "原油", en = "Crude Oil")
    val CRUDE_OIL = FLUIDS.register(
        "crude_oil",
        { properties ->
            properties
                .density(800)
                .viscosity(1000)
                .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
                .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)
        },
        { renderProperties ->
            // Kotlin では 0xFFxxxxxx が Long 扱いになるため .toInt() が必須
            renderProperties.tint(0xFF1E1E1E.toInt())
        }
    )

    fun register(bus: IEventBus) {
        FLUIDS.register(bus)
    }
}
```

### 5.3 `FluidRegistryObject` の主なアクセス方法（Kotlin プロパティ構文）
`FluidRegistryObject` は `IFluidProvider` を実装しています：
- `ModFluids.CRUDE_OIL.stillFluid`（Java: `getStillFluid()`）
- `ModFluids.CRUDE_OIL.flowingFluid`（Java: `getFlowingFluid()`）
- `ModFluids.CRUDE_OIL.block`（Java: `getBlock()`）
- `ModFluids.CRUDE_OIL.bucket`（Java: `getBucket()`）
- `ModFluids.CRUDE_OIL.fluidType`（Java: `getFluidType()`）
- `ModFluids.CRUDE_OIL.getFluidStack(1000)` → `FluidStack` を生成

### 5.4 クライアント側のバケツ着色登録（`client/event/ClientRegistration.kt`）
`FluidDeferredRegister` で `tint(...)` を指定した液体バケツに色を反映させるには、クライアントの `RegisterColorHandlersEvent.Item` で `ClientRegistrationUtil.registerBucketColorHandler` を呼び出します。

```kotlin
import io.github.nk00657.expandedmekanism.ExpandedMekanism
import io.github.nk00657.expandedmekanism.registry.ModFluids
import mekanism.client.ClientRegistrationUtil
import net.minecraftforge.api.distmarker.Dist
import net.minecraftforge.client.event.RegisterColorHandlersEvent
import net.minecraftforge.eventbus.api.SubscribeEvent
import net.minecraftforge.fml.common.Mod

@Mod.EventBusSubscriber(modid = ExpandedMekanism.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = [Dist.CLIENT])
object ClientRegistration {
    @SubscribeEvent
    fun registerItemColorHandlers(event: RegisterColorHandlersEvent.Item) {
        ClientRegistrationUtil.registerBucketColorHandler(event, ModFluids.FLUIDS)
    }
}
```

---

## 6. ブロック・機械・BlockEntity・ContainerType・BlockType 登録

蒸留塔（`DISTILLATION_CONTROLLER`）や熱分解クラッカー（`THERMAL_CRACKER`）などの Mekanism 準拠機械を登録する際は、**4つの登録オブジェクト**（`BlockType` / `Block` / `BlockEntityType` / `MenuType`）を相互参照します。

### 6.1 相互参照と遅延評価（Supplier）のルール
- `ModBlockTypes` は `{ ModBlockEntities.XXX }` や `{ ModContainerTypes.XXX }` を**ラムダ（`Supplier`）**で受け取ります。
- `ModBlocks` は `ModBlockTypes.XXX` を直接渡します。
- `ModBlockEntities` と `ModContainerTypes` は `ModBlocks.XXX` を渡します。
- 各レジストリの登録時（`init`）にはまだオブジェクト生成が走らないため、循環参照エラーを起こさずに解決されます。

### 6.2 Step 1: 翻訳キー（`ExpandedLang.kt` または `@Translation`）
`BlockTypeBuilder.createBlock(..., description: ILangEntry)` には説明文の `ILangEntry`（`description.<modid>.<path>`）が必要です。

```kotlin
// 方法A: ExpandedLang (ILangEntry 実装 enum) を使うパターン
enum class ExpandedLang(type: String, path: String) : ILangEntry {
    DESCRIPTION_OIL_PUMPJACK("description", "oil_pumpjack"),
    DESCRIPTION_KEROSENE_HEATER("description", "kerosene_heater"),
    DESCRIPTION_WELL_CASING("description", "well_casing");

    private val key: String = Util.makeDescriptionId(type, ExpandedMekanism.rl(path))
    override fun getTranslationKey(): String = key
}

// 方法B: ModBlockTypes 内で SAM 変換を使い、翻訳自体は ModBlocks の @Translation に任せるパターン
// ILangEntry { "description.expandedmekanism.thermal_cracker" }
```

### 6.3 Step 2: `BlockType` / `BlockTypeTile` 定義（`ModBlockTypes.kt`）
```kotlin
import io.github.nk00657.expandedmekanism.common.ExpandedLang
import io.github.nk00657.expandedmekanism.common.tile.machine.DistillationControllerBlockEntity
import mekanism.api.Upgrade
import mekanism.api.math.FloatingLong
import mekanism.api.text.ILangEntry
import mekanism.common.block.attribute.AttributeStateFacing
import mekanism.common.block.attribute.Attributes
import mekanism.common.content.blocktype.BlockType
import mekanism.common.content.blocktype.BlockType.BlockTypeBuilder
import mekanism.common.content.blocktype.BlockTypeTile
import mekanism.common.content.blocktype.BlockTypeTile.BlockTileBuilder
import java.util.EnumSet

object ModBlockTypes {
    private val PUMPJACK_ENERGY_USAGE: FloatingLong = FloatingLong.createConst(1_000.0)
    private val PUMPJACK_ENERGY_STORAGE: FloatingLong = FloatingLong.createConst(100_000.0)

    // 1. 通常の装飾・構造ブロック用 BlockType
    val WELL_CASING: BlockType = BlockTypeBuilder
        .createBlock(ExpandedLang.DESCRIPTION_WELL_CASING)
        .build()

    // 2. 機械（BlockEntity付き）用 BlockTypeTile
    // Kotlin ではジェネリック型推論の都合上 @Suppress("UNCHECKED_CAST") + as BlockTypeTile<T> を明記する
    @Suppress("UNCHECKED_CAST")
    val DISTILLATION_CONTROLLER: BlockTypeTile<DistillationControllerBlockEntity> = BlockTileBuilder
        .createBlock(
            { ModBlockEntities.DISTILLATION_CONTROLLER },
            ILangEntry { "description.expandedmekanism.distillation_controller" }
        )
        .withGui { ModContainerTypes.DISTILLATION_CONTROLLER }
        // 電力駆動機械の場合は .withEnergyConfig({ USAGE }, { STORAGE }) を追加
        .with(
            Attributes.ACTIVE_LIGHT,
            AttributeStateFacing(),
            Attributes.INVENTORY,
            Attributes.SECURITY,
            Attributes.REDSTONE,
            Attributes.COMPARATOR
        )
        .withSupportedUpgrades(EnumSet.of(Upgrade.SPEED, Upgrade.MUFFLING))
        .build() as BlockTypeTile<DistillationControllerBlockEntity>
}
```

### 6.4 Step 3: ブロック登録（`ModBlocks.kt`）
```kotlin
import io.github.nk00657.expandedmekanism.ExpandedMekanism
import io.github.nk00657.expandedmekanism.common.tile.machine.DistillationControllerBlockEntity
import io.github.nk00657.expandedmekanism.dategen.Translation
import mekanism.common.block.prefab.BlockBase
import mekanism.common.block.prefab.BlockTile
import mekanism.common.content.blocktype.BlockType
import mekanism.common.content.blocktype.BlockTypeTile
import mekanism.common.item.block.ItemBlockTooltip
import mekanism.common.item.block.machine.ItemBlockMachine
import mekanism.common.registration.impl.BlockDeferredRegister
import mekanism.common.registration.impl.BlockRegistryObject
import net.minecraft.world.item.Item
import net.minecraftforge.eventbus.api.IEventBus

object ModBlocks {
    val BLOCKS: BlockDeferredRegister = BlockDeferredRegister(ExpandedMekanism.MOD_ID)

    // 構造ブロック（BlockBase + ItemBlockTooltip）
    val WELL_CASING: BlockRegistryObject<BlockBase<BlockType>, ItemBlockTooltip<BlockBase<BlockType>>> =
        BLOCKS.register(
            "well_casing",
            { BlockBase(ModBlockTypes.WELL_CASING) { props -> props.strength(3.5f, 9.0f).requiresCorrectToolForDrops() } },
            { block -> ItemBlockTooltip(block, Item.Properties()) }
        )

    // 機械ブロック（BlockTile.BlockTileModel + ::ItemBlockMachine）
    @Translation(
        ja = "蒸留塔コントローラー",
        descJa = "...",
        descEn = "..."
    )
    val DISTILLATION_CONTROLLER: BlockRegistryObject<
        BlockTile.BlockTileModel<DistillationControllerBlockEntity, BlockTypeTile<DistillationControllerBlockEntity>>,
        ItemBlockMachine
    > = BLOCKS.register(
        "distillation_controller",
        {
            BlockTile.BlockTileModel(ModBlockTypes.DISTILLATION_CONTROLLER) { props ->
                props.strength(4.0f, 12.0f).requiresCorrectToolForDrops()
            }
        },
        ::ItemBlockMachine
    )

    fun register(bus: IEventBus) {
        BLOCKS.register(bus)
    }
}
```
- `ModBlocks.DISTILLATION_CONTROLLER.block` で `Block` を取得、`asItem()` で `ItemBlockMachine` を取得できます（`IBlockProvider` 実装）。

### 6.5 Step 4: BlockEntity 登録（`ModBlockEntities.kt`）
`TileEntityTypeDeferredRegister.register(block, factory)` は、`TileEntityMekanism` を継承するクラス向けに `clientTicker(TileEntityMekanism::tickClient)` と `serverTicker(TileEntityMekanism::tickServer)` を自動設定します。

```kotlin
import io.github.nk00657.expandedmekanism.ExpandedMekanism
import io.github.nk00657.expandedmekanism.common.tile.machine.DistillationControllerBlockEntity
import mekanism.common.registration.impl.TileEntityTypeDeferredRegister
import mekanism.common.registration.impl.TileEntityTypeRegistryObject
import net.minecraftforge.eventbus.api.IEventBus

object ModBlockEntities {
    val BLOCK_ENTITIES: TileEntityTypeDeferredRegister =
        TileEntityTypeDeferredRegister(ExpandedMekanism.MOD_ID)

    val DISTILLATION_CONTROLLER: TileEntityTypeRegistryObject<DistillationControllerBlockEntity> =
        BLOCK_ENTITIES.register(ModBlocks.DISTILLATION_CONTROLLER, ::DistillationControllerBlockEntity)

    fun register(bus: IEventBus) {
        BLOCK_ENTITIES.register(bus)
    }
}
```
> もし `TileEntityMekanism` を継承しない独自 `BlockEntity` の場合は `BLOCK_ENTITIES.builder(block, ::MyBE).serverTicker(...).build()` を使用します。

### 6.6 Step 5: ContainerType 登録（`ModContainerTypes.kt`）& GUI 紐付け（`client/ClientRegistration.kt`）
```kotlin
// ModContainerTypes.kt
import io.github.nk00657.expandedmekanism.ExpandedMekanism
import io.github.nk00657.expandedmekanism.common.tile.machine.DistillationControllerBlockEntity
import mekanism.common.inventory.container.tile.MekanismTileContainer
import mekanism.common.registration.impl.ContainerTypeDeferredRegister
import mekanism.common.registration.impl.ContainerTypeRegistryObject
import net.minecraftforge.eventbus.api.IEventBus

object ModContainerTypes {
    val CONTAINER_TYPES: ContainerTypeDeferredRegister =
        ContainerTypeDeferredRegister(ExpandedMekanism.MOD_ID)

    val DISTILLATION_CONTROLLER: ContainerTypeRegistryObject<MekanismTileContainer<DistillationControllerBlockEntity>> =
        CONTAINER_TYPES.register(ModBlocks.DISTILLATION_CONTROLLER, DistillationControllerBlockEntity::class.java)

    fun register(bus: IEventBus) {
        CONTAINER_TYPES.register(bus)
    }
}
```
インベントリスロットのオフセット変更やアーマーサイドバーが必要な場合は `CONTAINER_TYPES.custom(block, TileClass).offset(x, y).build()` が使えます。

クライアント側 GUI 登録（`client/ClientRegistration.kt`）：
```kotlin
import net.minecraft.client.gui.screens.MenuScreens
import net.minecraftforge.api.distmarker.Dist
import net.minecraftforge.eventbus.api.SubscribeEvent
import net.minecraftforge.fml.common.Mod
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent

@Mod.EventBusSubscriber(modid = ExpandedMekanism.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = [Dist.CLIENT])
object ClientRegistration {
    @SubscribeEvent
    fun onClientSetup(event: FMLClientSetupEvent) {
        event.enqueueWork {
            MenuScreens.register(ModContainerTypes.DISTILLATION_CONTROLLER.get(), ::GuiDistillationController)
        }
    }
}
```

---

## 7. アイテム・クリエイティブタブ・レシピ登録

### 7.1 アイテム登録（`ModItems.kt`）
本リポジトリでは Forge 標準の `DeferredRegister` を使用しています（`ItemDeferredRegister` を使う場合は `IItemProvider` が自動実装され、`ITEMS.allItems` も利用可能になります）。

```kotlin
import io.github.nk00657.expandedmekanism.ExpandedMekanism
import net.minecraft.world.item.Item
import net.minecraftforge.eventbus.api.IEventBus
import net.minecraftforge.registries.DeferredRegister
import net.minecraftforge.registries.ForgeRegistries
import net.minecraftforge.registries.RegistryObject

object ModItems {
    val ITEMS: DeferredRegister<Item> = DeferredRegister.create(ForgeRegistries.ITEMS, ExpandedMekanism.MOD_ID)

    val PETROLEUM_COKE: RegistryObject<Item?>? = ITEMS.register("petroleum_coke") {
        Item(Item.Properties())
    }

    fun register(bus: IEventBus) {
        ITEMS.register(bus)
    }
}
```

### 7.2 クリエイティブタブ登録（`ModCreativeTabs.kt`）
`ModFluids.FLUIDS.allFluids`、`ModBlocks.BLOCKS.allBlocks`、`ModItems.ITEMS.entries` を走査して自動登録するパターン：

```kotlin
import net.minecraft.core.registries.Registries
import net.minecraft.network.chat.Component
import net.minecraft.world.item.CreativeModeTab
import net.minecraft.world.item.ItemStack
import net.minecraftforge.registries.DeferredRegister
import net.minecraftforge.registries.RegistryObject

object ModCreativeTabs {
    val TABS: DeferredRegister<CreativeModeTab> =
        DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ExpandedMekanism.MOD_ID)

    val MAIN_TAB: RegistryObject<CreativeModeTab> = TABS.register("main") {
        CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.${ExpandedMekanism.MOD_ID}"))
            .icon { ItemStack(ModFluids.CRUDE_OIL.bucket) }
            .displayItems { _, output ->
                ModFluids.FLUIDS.allFluids.forEach { output.accept(it.bucket) }
                ModBlocks.BLOCKS.allBlocks.forEach { output.accept(it) }
                ModItems.ITEMS.entries.forEach { output.accept(it.get()) }
            }
            .build()
    }

    fun register(bus: IEventBus) {
        TABS.register(bus)
    }
}
```

### 7.3 カスタムレシピの登録（`ModRecipes.kt`）
```kotlin
import io.github.nk00657.expandedmekanism.ExpandedMekanism
import io.github.nk00657.expandedmekanism.common.recipe.ThermalCrackingRecipe
import net.minecraft.world.item.crafting.RecipeSerializer
import net.minecraft.world.item.crafting.RecipeType
import net.minecraftforge.eventbus.api.IEventBus
import net.minecraftforge.registries.DeferredRegister
import net.minecraftforge.registries.ForgeRegistries
import net.minecraftforge.registries.RegistryObject

object ModRecipes {
    val RECIPE_TYPES: DeferredRegister<RecipeType<*>> =
        DeferredRegister.create(ForgeRegistries.RECIPE_TYPES, ExpandedMekanism.MOD_ID)

    val RECIPE_SERIALIZERS: DeferredRegister<RecipeSerializer<*>> =
        DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, ExpandedMekanism.MOD_ID)

    val THERMAL_CRACKING_TYPE: RegistryObject<RecipeType<ThermalCrackingRecipe>> =
        RECIPE_TYPES.register("thermal_cracking") {
            object : RecipeType<ThermalCrackingRecipe> {
                override fun toString(): String = "${ExpandedMekanism.MOD_ID}:thermal_cracking"
            }
        }

    val THERMAL_CRACKING_SERIALIZER: RegistryObject<RecipeSerializer<ThermalCrackingRecipe>> =
        RECIPE_SERIALIZERS.register("thermal_cracking") { ThermalCrackingRecipe.Serializer }

    fun register(bus: IEventBus) {
        RECIPE_TYPES.register(bus)
        RECIPE_SERIALIZERS.register(bus)
    }
}
```

---

## 8. ハマりポイント・Kotlin 特有の注意点

1. **ARGB カラーリテラルの `.toInt()` 忘れ**
   - `FluidDeferredRegister` の `tint(...)` は `Int` を受け取ります。Kotlin では `0xFF1E1E1E`（最上位ビットが 1）が `Long` になるため、必ず `0xFF1E1E1E.toInt()` とします。
   - 一方、`GasDeferredRegister` の `tint` は RGB（`0xF0E050` などアルファ無し `Int`）を渡します。
2. **`bus.addListener` のラムダ曖昧さ回避**
   - `MOD_BUS.addListener { event: ... -> ... }` が型推論で曖昧になる場合は `Consumer<FMLCommonSetupEvent> { ... }` のように SAM 型を明示します。
3. **`BlockTileBuilder.build()` のキャスト**
   - Kotlin からは `BlockTileBuilder` のジェネリック型が `BlockTypeTile<TILE>` として厳密に解決されない箇所があるため、`@Suppress("UNCHECKED_CAST")` と `as BlockTypeTile<MyBlockEntity>` を明記します（`ModBlockTypes.kt` 参照）。
4. **`RegistryObject` と `WrappedRegistryObject` の違い**
   - Forge 標準の `RegistryObject<T>` の ID パスは `ro.id.path`、Mekanism の `WrappedRegistryObject<T>`（`GasRegistryObject`, `BlockRegistryObject` 等）は `ro.internalRegistryName` です。
   - `ModFluids.CRUDE_OIL`（`FluidRegistryObject`）は `WrappedRegistryObject` ではないため、パス取得には `ForgeRegistries.BLOCKS.getKey(fluidRO.block)?.path` などを用います。
5. **ガス登録と DataGen（`@Translation`）の連動**
   - `ModLanguageProvider` は `ModGases` 内の `@Translation` アノテーション付きフィールドをリフレクションで走査して翻訳を生成します。ガス追加時に `@Translation` を付け忘れると翻訳キーが生成されません（詳細は `docs/api_refs/mekanism-datagen.md` 参照）。
