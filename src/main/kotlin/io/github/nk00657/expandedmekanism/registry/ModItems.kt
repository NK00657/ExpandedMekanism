package io.github.nk00657.expandedmekanism.registry

import io.github.nk00657.expandedmekanism.ExpandedMekanism
// ADDED: 鉱石5種の一括アイテム登録のためOreResourceをインポート
import io.github.nk00657.expandedmekanism.common.resource.OreResource
// ADDED: 翻訳アノテーション付与のためTranslationをインポート
import io.github.nk00657.expandedmekanism.dategen.Translation
import net.minecraft.world.item.Item
import net.minecraftforge.eventbus.api.IEventBus
import net.minecraftforge.registries.DeferredRegister
import net.minecraftforge.registries.ForgeRegistries
import net.minecraftforge.registries.RegistryObject

object ModItems {
    val ITEMS: DeferredRegister<Item> = DeferredRegister.create(ForgeRegistries.ITEMS, ExpandedMekanism.MOD_ID)

     val PETROLEUM_COKE: RegistryObject<Item?>? = ITEMS.register("petroleum_coke"){
        Item(Item.Properties())
     }

    // ADDED: 高分子化学ライン用アイテム4種（合成ゴム・高性能プラスチック・断熱材・高圧パッキン）を登録
    @Translation(ja = "合成ゴム", en = "Synthetic Rubber")
    val SYNTHETIC_RUBBER: RegistryObject<Item> = ITEMS.register("synthetic_rubber") {
        Item(Item.Properties())
    }

    @Translation(ja = "高性能プラスチック", en = "High-Performance Plastic")
    val HIGH_PERFORMANCE_PLASTIC: RegistryObject<Item> = ITEMS.register("high_performance_plastic") {
        Item(Item.Properties())
    }

    @Translation(ja = "断熱材", en = "Thermal Insulation")
    val THERMAL_INSULATION: RegistryObject<Item> = ITEMS.register("thermal_insulation") {
        Item(Item.Properties())
    }

    @Translation(ja = "高圧パッキン", en = "High-Pressure Packing")
    val HIGH_PRESSURE_PACKING: RegistryObject<Item> = ITEMS.register("high_pressure_packing") {
        Item(Item.Properties())
    }

    // ADDED: チタン精錬（クロール法＋真空アーク炉）用中間素材アイテム
    @Translation(ja = "スポンジチタン", en = "Sponge Titanium")
    val SPONGE_TITANIUM: RegistryObject<Item> = ITEMS.register("sponge_titanium") {
        Item(Item.Properties())
    }

    @Translation(ja = "塩化マグネシウムの粉", en = "Magnesium Chloride Dust")
    val MAGNESIUM_CHLORIDE_DUST: RegistryObject<Item> = ITEMS.register("magnesium_chloride_dust") {
        Item(Item.Properties())
    }

    // ADDED: 粗四塩化チタンの蒸留精製で分離される不純物スラグ
    @Translation(ja = "精製不純物スラグ", en = "Impurity Slag")
    val IMPURITY_SLAG: RegistryObject<Item> = ITEMS.register("impurity_slag") {
        Item(Item.Properties())
    }

    // ADDED: T6「超越（Transcendent）」向け中間素材3種（炭化タングステン・ネオジム磁石・エアロゲル）を登録
    @Translation(ja = "炭化タングステン", en = "Tungsten Carbide")
    val TUNGSTEN_CARBIDE: RegistryObject<Item> = ITEMS.register("tungsten_carbide") {
        Item(Item.Properties())
    }

    @Translation(ja = "ネオジム磁石", en = "Neodymium Magnet")
    val NEODYMIUM_MAGNET: RegistryObject<Item> = ITEMS.register("neodymium_magnet") {
        Item(Item.Properties())
    }

    @Translation(ja = "エアロゲル", en = "Aerogel")
    val AEROGEL: RegistryObject<Item> = ITEMS.register("aerogel") {
        Item(Item.Properties())
    }

    // ADDED: T6「超越（Transcendent）」基盤アイテム2種（極限合金・超越制御回路）を登録
    @Translation(ja = "極限合金", en = "Extreme Alloy")
    val EXTREME_ALLOY: RegistryObject<Item> = ITEMS.register("extreme_alloy") {
        Item(Item.Properties())
    }

    @Translation(ja = "超越制御回路", en = "Transcendent Control Circuit")
    val TRANSCENDENT_CONTROL_CIRCUIT: RegistryObject<Item> = ITEMS.register("transcendent_control_circuit") {
        Item(Item.Properties())
    }

    // ADDED: ホール・エルー法およびアルミニウム精錬ライン向けアイテム4種を登録
    @Translation(ja = "アルミナ", en = "Alumina")
    val ALUMINA: RegistryObject<Item> = ITEMS.register("alumina") {
        Item(Item.Properties())
    }

    @Translation(ja = "氷晶石", en = "Cryolite")
    val CRYOLITE: RegistryObject<Item> = ITEMS.register("cryolite") {
        Item(Item.Properties())
    }

    @Translation(ja = "アルミニウムインゴット", en = "Aluminum Ingot")
    val ALUMINUM_INGOT: RegistryObject<Item> = ITEMS.register("aluminum_ingot") {
        Item(Item.Properties())
    }

    @Translation(ja = "アルミニウムの粉", en = "Aluminum Dust")
    val ALUMINUM_DUST: RegistryObject<Item> = ITEMS.register("aluminum_dust") {
        Item(Item.Properties())
    }

    // ADDED: ボーキサイト精錬（バイヤー法）およびアルミニウム加工用アイテム4種を追加
    @Translation(ja = "ボーキサイトの粉", en = "Bauxite Dust")
    val BAUXITE_DUST: RegistryObject<Item> = ITEMS.register("bauxite_dust") {
        Item(Item.Properties())
    }

    @Translation(ja = "赤泥", en = "Red Mud")
    val RED_MUD: RegistryObject<Item> = ITEMS.register("red_mud") {
        Item(Item.Properties())
    }

    @Translation(ja = "水酸化アルミニウム", en = "Aluminum Hydroxide")
    val ALUMINUM_HYDROXIDE: RegistryObject<Item> = ITEMS.register("aluminum_hydroxide") {
        Item(Item.Properties())
    }

    @Translation(ja = "アルミニウム塊", en = "Aluminum Nugget")
    val ALUMINUM_NUGGET: RegistryObject<Item> = ITEMS.register("aluminum_nugget") {
        Item(Item.Properties())
    }

    // ADDED: 5種鉱石共通の8アイテム群をOreResource走査で一括登録（計40アイテム）
    val RAW_ORES: Map<OreResource, RegistryObject<Item>> = registerPerOre { "raw_${it.registryName}" }
    val INGOTS: Map<OreResource, RegistryObject<Item>> = registerPerOre { "${it.registryName}_ingot" }
    val NUGGETS: Map<OreResource, RegistryObject<Item>> = registerPerOre { "${it.registryName}_nugget" }
    val DUSTS: Map<OreResource, RegistryObject<Item>> = registerPerOre { "${it.registryName}_dust" }
    val DIRTY_DUSTS: Map<OreResource, RegistryObject<Item>> = registerPerOre { "dirty_${it.registryName}_dust" }
    val CLUMPS: Map<OreResource, RegistryObject<Item>> = registerPerOre { "${it.registryName}_clump" }
    val SHARDS: Map<OreResource, RegistryObject<Item>> = registerPerOre { "${it.registryName}_shard" }
    val CRYSTALS: Map<OreResource, RegistryObject<Item>> = registerPerOre { "${it.registryName}_crystal" }

    // OreResourceごとの一括アイテム登録ヘルパー
    private fun registerPerOre(nameProvider: (OreResource) -> String): Map<OreResource, RegistryObject<Item>> {
        return OreResource.entries.associateWith { resource ->
            ITEMS.register(nameProvider(resource)) { Item(Item.Properties()) }
        }
    }

    // ADDED: OreResource経由で登録されたアイテムかを判定するためのセット（翻訳重複防止に使用）
    val ORE_RESOURCE_ITEMS: Set<RegistryObject<Item>> by lazy {
        (RAW_ORES.values + INGOTS.values + NUGGETS.values + DUSTS.values +
            DIRTY_DUSTS.values + CLUMPS.values + SHARDS.values + CRYSTALS.values).toSet()
    }

    fun register(bus: IEventBus) {
        ITEMS.register(bus)
    }
}