package io.github.nk00657.expandedmekanism.registry

import io.github.nk00657.expandedmekanism.ExpandedMekanism
import io.github.nk00657.expandedmekanism.common.tile.duct.AirVentBlockEntity
import io.github.nk00657.expandedmekanism.common.tile.machine.ChlorinationReactorBlockEntity
import io.github.nk00657.expandedmekanism.common.tile.machine.DistillationControllerBlockEntity
// ADDED: 高温電解槽のContainerType登録のためインポート
import io.github.nk00657.expandedmekanism.common.tile.machine.HighTempElectrolyzerBlockEntity
import io.github.nk00657.expandedmekanism.common.tile.machine.MeltingFurnaceBlockEntity
import io.github.nk00657.expandedmekanism.common.tile.machine.OilPumpJackBlockEntity
// ADDED: 重合反応槽のContainerType登録のためインポート
import io.github.nk00657.expandedmekanism.common.tile.machine.PolymerizerBlockEntity
// ADDED: 真空精密加工機のContainerType登録のためインポート
import io.github.nk00657.expandedmekanism.common.tile.machine.PrecisionFabricatorBlockEntity
import io.github.nk00657.expandedmekanism.common.tile.machine.ReductionFurnaceBlockEntity
import io.github.nk00657.expandedmekanism.common.tile.machine.ThermalCrackerBlockEntity
import io.github.nk00657.expandedmekanism.common.tile.machine.VacuumArcFurnaceBlockEntity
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

    // ADDED: V2チタン精錬ライン用4機械のContainerTypeを登録
    val CHLORINATION_REACTOR: ContainerTypeRegistryObject<MekanismTileContainer<ChlorinationReactorBlockEntity>> =
        CONTAINER_TYPES.register(ModBlocks.CHLORINATION_REACTOR, ChlorinationReactorBlockEntity::class.java)

    val MELTING_FURNACE: ContainerTypeRegistryObject<MekanismTileContainer<MeltingFurnaceBlockEntity>> =
        CONTAINER_TYPES.register(ModBlocks.MELTING_FURNACE, MeltingFurnaceBlockEntity::class.java)

    val REDUCTION_FURNACE: ContainerTypeRegistryObject<MekanismTileContainer<ReductionFurnaceBlockEntity>> =
        CONTAINER_TYPES.register(ModBlocks.REDUCTION_FURNACE, ReductionFurnaceBlockEntity::class.java)

    val VACUUM_ARC_FURNACE: ContainerTypeRegistryObject<MekanismTileContainer<VacuumArcFurnaceBlockEntity>> =
        CONTAINER_TYPES.register(ModBlocks.VACUUM_ARC_FURNACE, VacuumArcFurnaceBlockEntity::class.java)

    // ADDED: 排気ベント（Air Vent）のContainerTypeを登録
    val AIR_VENT: ContainerTypeRegistryObject<MekanismTileContainer<AirVentBlockEntity>> =
        CONTAINER_TYPES.register(ModBlocks.AIR_VENT, AirVentBlockEntity::class.java)

    // ADDED: 真空精密加工機（Precision Fabricator）のContainerTypeを登録
    val PRECISION_FABRICATOR: ContainerTypeRegistryObject<MekanismTileContainer<PrecisionFabricatorBlockEntity>> =
        CONTAINER_TYPES.register(ModBlocks.PRECISION_FABRICATOR, PrecisionFabricatorBlockEntity::class.java)

    // ADDED: 高温電解槽（High-Temperature Electrolyzer）のContainerTypeを登録
    val HIGH_TEMP_ELECTROLYZER: ContainerTypeRegistryObject<MekanismTileContainer<HighTempElectrolyzerBlockEntity>> =
        CONTAINER_TYPES.register(ModBlocks.HIGH_TEMP_ELECTROLYZER, HighTempElectrolyzerBlockEntity::class.java)


    fun register(bus: IEventBus) {
        CONTAINER_TYPES.register(bus)
    }
}