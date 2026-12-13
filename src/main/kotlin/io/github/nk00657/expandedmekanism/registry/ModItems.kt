package io.github.nk00657.expandedmekanism.registry

import io.github.nk00657.expandedmekanism.ExpandedMekanism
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

    fun register(bus: IEventBus) {
        ITEMS.register(bus)
    }
}