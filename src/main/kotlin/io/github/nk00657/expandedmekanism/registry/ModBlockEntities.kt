package io.github.nk00657.expandedmekanism.registry

import io.github.nk00657.expandedmekanism.ExpandedMekanism
import io.github.nk00657.expandedmekanism.common.tile.duct.AirDuctBlockEntity
import io.github.nk00657.expandedmekanism.common.tile.duct.AirVentBlockEntity
import io.github.nk00657.expandedmekanism.common.tile.machine.ChlorinationReactorBlockEntity
import io.github.nk00657.expandedmekanism.common.tile.machine.DistillationControllerBlockEntity
import io.github.nk00657.expandedmekanism.common.tile.machine.KeroseneHeaterBlockEntity
import io.github.nk00657.expandedmekanism.common.tile.machine.MeltingFurnaceBlockEntity
import io.github.nk00657.expandedmekanism.common.tile.machine.OilPumpJackBlockEntity
// ADDED: 重合反応槽のBlockEntity登録のためインポート
import io.github.nk00657.expandedmekanism.common.tile.machine.PolymerizerBlockEntity
import io.github.nk00657.expandedmekanism.common.tile.machine.ReductionFurnaceBlockEntity
import io.github.nk00657.expandedmekanism.common.tile.machine.ThermalCrackerBlockEntity
import io.github.nk00657.expandedmekanism.common.tile.machine.VacuumArcFurnaceBlockEntity
import mekanism.common.registration.impl.TileEntityTypeDeferredRegister
import mekanism.common.registration.impl.TileEntityTypeRegistryObject
import net.minecraftforge.eventbus.api.IEventBus

object ModBlockEntities {

    val BLOCK_ENTITIES: TileEntityTypeDeferredRegister =
        TileEntityTypeDeferredRegister(ExpandedMekanism.MOD_ID)

    val OIL_PUMPJACK: TileEntityTypeRegistryObject<OilPumpJackBlockEntity> =
        BLOCK_ENTITIES.register(ModBlocks.OIL_PUMPJACK, ::OilPumpJackBlockEntity)

    val KEROSENE_HEATER: TileEntityTypeRegistryObject<KeroseneHeaterBlockEntity> =
        BLOCK_ENTITIES.register(ModBlocks.KEROSENE_HEATER, ::KeroseneHeaterBlockEntity)

    val DISTILLATION_CONTROLLER: TileEntityTypeRegistryObject<DistillationControllerBlockEntity> =
        BLOCK_ENTITIES.register(ModBlocks.DISTILLATION_CONTROLLER, ::DistillationControllerBlockEntity)

    val THERMAL_CRACKER: TileEntityTypeRegistryObject<ThermalCrackerBlockEntity> =
        BLOCK_ENTITIES.register(ModBlocks.THERMAL_CRACKER, ::ThermalCrackerBlockEntity)

    // ADDED: 重合反応槽（Polymerizer）のBlockEntityTypeを登録
    val POLYMERIZER: TileEntityTypeRegistryObject<PolymerizerBlockEntity> =
        BLOCK_ENTITIES.register(ModBlocks.POLYMERIZER, ::PolymerizerBlockEntity)

    // ADDED: V2チタン精錬ライン用4機械のBlockEntityTypeを登録
    val CHLORINATION_REACTOR: TileEntityTypeRegistryObject<ChlorinationReactorBlockEntity> =
        BLOCK_ENTITIES.register(ModBlocks.CHLORINATION_REACTOR, ::ChlorinationReactorBlockEntity)

    val MELTING_FURNACE: TileEntityTypeRegistryObject<MeltingFurnaceBlockEntity> =
        BLOCK_ENTITIES.register(ModBlocks.MELTING_FURNACE, ::MeltingFurnaceBlockEntity)

    val REDUCTION_FURNACE: TileEntityTypeRegistryObject<ReductionFurnaceBlockEntity> =
        BLOCK_ENTITIES.register(ModBlocks.REDUCTION_FURNACE, ::ReductionFurnaceBlockEntity)

    val VACUUM_ARC_FURNACE: TileEntityTypeRegistryObject<VacuumArcFurnaceBlockEntity> =
        BLOCK_ENTITIES.register(ModBlocks.VACUUM_ARC_FURNACE, ::VacuumArcFurnaceBlockEntity)

    // ADDED: 空気ダクトおよび簡易排気ベントのBlockEntityTypeを登録
    val AIR_DUCT: TileEntityTypeRegistryObject<AirDuctBlockEntity> =
        BLOCK_ENTITIES.builder(ModBlocks.AIR_DUCT, ::AirDuctBlockEntity)
            .serverTicker(AirDuctBlockEntity::tickServer)
            .build()

    // MODIFIED: BlockTileModel移行に伴い標準のregister（TileEntityMekanism::tickServer連携）を使用
    val AIR_VENT: TileEntityTypeRegistryObject<AirVentBlockEntity> =
        BLOCK_ENTITIES.register(ModBlocks.AIR_VENT, ::AirVentBlockEntity)

    fun register(bus: IEventBus) {
        BLOCK_ENTITIES.register(bus)
    }
}