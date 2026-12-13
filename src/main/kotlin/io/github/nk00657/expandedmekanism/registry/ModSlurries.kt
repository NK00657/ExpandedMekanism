package io.github.nk00657.expandedmekanism.registry

import io.github.nk00657.expandedmekanism.ExpandedMekanism
import io.github.nk00657.expandedmekanism.common.resource.OreResource
import mekanism.api.chemical.slurry.Slurry
import mekanism.common.registration.impl.SlurryDeferredRegister
import mekanism.common.registration.impl.SlurryRegistryObject
import net.minecraftforge.eventbus.api.IEventBus

/**
 * 新鉱石5種（OreResource）の Mekanism 5倍化ライン用スラリー（dirty_<name> / clean_<name>）を登録するオブジェクト。
 */
object ModSlurries {
    val SLURRIES: SlurryDeferredRegister = SlurryDeferredRegister(ExpandedMekanism.MOD_ID)

    // SlurryDeferredRegister.register(name) により dirty_<name> と clean_<name> の両方が自動登録される
    val ORE_SLURRIES: Map<OreResource, SlurryRegistryObject<Slurry, Slurry>> =
        OreResource.entries.associateWith { resource ->
            SLURRIES.register(resource.registryName) { builder ->
                builder.tint(resource.tint).ore(resource.oreTag)
            }
        }

    fun register(bus: IEventBus) {
        SLURRIES.register(bus)
    }
}
