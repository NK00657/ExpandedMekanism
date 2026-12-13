package io.github.nk00657.expandedmekanism.registry

import io.github.nk00657.expandedmekanism.ExpandedMekanism
import io.github.nk00657.expandedmekanism.common.tile.machine.DistillationControllerBlockEntity
import io.github.nk00657.expandedmekanism.common.tile.machine.OilPumpJackBlockEntity
// ADDED: 重合反応槽のContainerType登録のためインポート
import io.github.nk00657.expandedmekanism.common.tile.machine.PolymerizerBlockEntity
import io.github.nk00657.expandedmekanism.common.tile.machine.ThermalCrackerBlockEntity
import mekanism.common.inventory.container.tile.MekanismTileContainer
import mekanism.common.registration.impl.ContainerTypeDeferredRegister
import mekanism.common.registration.impl.ContainerTypeRegistryObject
import net.minecraftforge.eventbus.api.IEventBus

object ModContainerTypes {

    val CONTAINER_TYPES: ContainerTypeDeferredRegister =
        ContainerTypeDeferredRegister(ExpandedMekanism.MOD_ID)

    val OIL_PUMPJACK: ContainerTypeRegistryObject<MekanismTileContainer<OilPumpJackBlockEntity>> =
        CONTAINER_TYPES.register(ModBlocks.OIL_PUMPJACK, OilPumpJackBlockEntity::class.java)

    val DISTILLATION_CONTROLLER: ContainerTypeRegistryObject<MekanismTileContainer<DistillationControllerBlockEntity>> =
        CONTAINER_TYPES.register(ModBlocks.DISTILLATION_CONTROLLER, DistillationControllerBlockEntity::class.java)

    val THERMAL_CRACKER: ContainerTypeRegistryObject<MekanismTileContainer<ThermalCrackerBlockEntity>> =
        CONTAINER_TYPES.register(ModBlocks.THERMAL_CRACKER, ThermalCrackerBlockEntity::class.java)

    // ADDED: 重合反応槽（Polymerizer）のContainerTypeを登録
    val POLYMERIZER: ContainerTypeRegistryObject<MekanismTileContainer<PolymerizerBlockEntity>> =
        CONTAINER_TYPES.register(ModBlocks.POLYMERIZER, PolymerizerBlockEntity::class.java)


    fun register(bus: IEventBus) {
        CONTAINER_TYPES.register(bus)
    }
}