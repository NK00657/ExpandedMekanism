package io.github.nk00657.expandedmekanism.registry

import io.github.nk00657.expandedmekanism.ExpandedMekanism
import io.github.nk00657.expandedmekanism.common.ExpandedLang
import io.github.nk00657.expandedmekanism.common.tile.duct.AirVentBlockEntity
import io.github.nk00657.expandedmekanism.common.tile.machine.ChlorinationReactorBlockEntity
import io.github.nk00657.expandedmekanism.common.tile.machine.DistillationControllerBlockEntity
// ADDED: 高温電解槽のBlockType定義のためインポート
import io.github.nk00657.expandedmekanism.common.tile.machine.HighTempElectrolyzerBlockEntity
import io.github.nk00657.expandedmekanism.common.tile.machine.KeroseneHeaterBlockEntity
import io.github.nk00657.expandedmekanism.common.tile.machine.MeltingFurnaceBlockEntity
import io.github.nk00657.expandedmekanism.common.tile.machine.OilPumpJackBlockEntity
// ADDED: 重合反応槽登録のためPolymerizerBlockEntityをインポート
import io.github.nk00657.expandedmekanism.common.tile.machine.PolymerizerBlockEntity
// ADDED: 真空精密加工機のBlockType定義のためPrecisionFabricatorBlockEntityをインポート
import io.github.nk00657.expandedmekanism.common.tile.machine.PrecisionFabricatorBlockEntity
import io.github.nk00657.expandedmekanism.common.tile.machine.ReductionFurnaceBlockEntity
import io.github.nk00657.expandedmekanism.common.tile.machine.ThermalCrackerBlockEntity
import io.github.nk00657.expandedmekanism.common.tile.machine.VacuumArcFurnaceBlockEntity
import mekanism.api.Upgrade
import mekanism.api.math.FloatingLong
import mekanism.api.text.ILangEntry
import mekanism.common.block.attribute.AttributeStateFacing
import mekanism.common.block.attribute.Attributes
import mekanism.common.content.blocktype.BlockType
import mekanism.common.content.blocktype.BlockType.BlockTypeBuilder
import mekanism.common.content.blocktype.BlockTypeTile
import mekanism.common.content.blocktype.BlockTypeTile.BlockTileBuilder
import java.util.*

object ModBlockTypes {
    private val PUMPJACK_ENERGY_USAGE: FloatingLong = FloatingLong.createConst(1_000.0)
    private val PUMPJACK_ENERGY_STORAGE: FloatingLong = FloatingLong.createConst(100_000.0)

    // ADDED: 重合反応槽（Polymerizer）の基本消費電力 (200 J/t) と最大蓄電容量 (80,000 J)
    private val POLYMERIZER_ENERGY_USAGE: FloatingLong = FloatingLong.createConst(200.0)
    private val POLYMERIZER_ENERGY_STORAGE: FloatingLong = FloatingLong.createConst(80_000.0)

    // ADDED: 還元炉（Reduction Furnace）の基本消費電力 (400 J/t) と最大蓄電容量 (160,000 J)
    private val REDUCTION_FURNACE_ENERGY_USAGE: FloatingLong = FloatingLong.createConst(400.0)
    private val REDUCTION_FURNACE_ENERGY_STORAGE: FloatingLong = FloatingLong.createConst(160_000.0)

    // ADDED: 真空アーク溶解炉（Vacuum Arc Furnace）の基本消費電力 (1,000 J/t) と最大蓄電容量 (400,000 J)
    private val VACUUM_ARC_ENERGY_USAGE: FloatingLong = FloatingLong.createConst(1_000.0)
    private val VACUUM_ARC_ENERGY_STORAGE: FloatingLong = FloatingLong.createConst(400_000.0)

    // ADDED: 排気ベント（Air Vent）の基本消費電力 (500 J/t = 200 FE/t) と最大蓄電容量 (100,000 J = 40,000 FE)
    private val AIR_VENT_ENERGY_USAGE: FloatingLong = FloatingLong.createConst(500.0)
    private val AIR_VENT_ENERGY_STORAGE: FloatingLong = FloatingLong.createConst(100_000.0)

    // ADDED: 真空精密加工機（Precision Fabricator）の基本消費電力 (1,200 J/t = 480 FE/t) と最大蓄電容量 (480,000 J = 192,000 FE)
    private val PRECISION_FABRICATOR_ENERGY_USAGE: FloatingLong = FloatingLong.createConst(1_200.0)
    private val PRECISION_FABRICATOR_ENERGY_STORAGE: FloatingLong = FloatingLong.createConst(480_000.0)

    // ADDED: 高温電解槽（High-Temperature Electrolyzer）の基本消費電力と最大蓄電容量
    // 1_600.0 J/t (= 640 FE/t): 溶融塩電解（ホール・エルー法等）は大電流の連続通電を必要とする高負荷工程のため、
    // 還元炉(400 J/t)や真空アーク溶解炉(1,000 J/t)・真空精密加工機(1,200 J/t)より高い基準消費電力に設定。
    // 640_000.0 J (= 256,000 FE): 基準消費電力の400tick(20秒)分に相当する電力バッファ容量。
    private val HIGH_TEMP_ELECTROLYZER_ENERGY_USAGE: FloatingLong = FloatingLong.createConst(1_600.0)
    private val HIGH_TEMP_ELECTROLYZER_ENERGY_STORAGE: FloatingLong = FloatingLong.createConst(640_000.0)

    val WELL_CASING: BlockType = BlockTypeBuilder
        .createBlock(ExpandedLang.DESCRIPTION_WELL_CASING)
        .build()

    @Suppress("UNCHECKED_CAST")
    val OIL_PUMPJACK: BlockTypeTile<OilPumpJackBlockEntity> = BlockTileBuilder
        .createBlock({ ModBlockEntities.OIL_PUMPJACK }, ExpandedLang.DESCRIPTION_OIL_PUMPJACK)
        .withGui { ModContainerTypes.OIL_PUMPJACK }
        .withEnergyConfig({ PUMPJACK_ENERGY_USAGE }, { PUMPJACK_ENERGY_STORAGE })
        .with(
            Attributes.ACTIVE_LIGHT,
            AttributeStateFacing(),
            Attributes.INVENTORY,
            Attributes.SECURITY,
            Attributes.REDSTONE,
            Attributes.COMPARATOR
        )
        .withSupportedUpgrades(EnumSet.of(Upgrade.SPEED, Upgrade.ENERGY, Upgrade.MUFFLING))
        .build() as BlockTypeTile<OilPumpJackBlockEntity>


    val KEROSENE_HEATER: BlockTypeTile<KeroseneHeaterBlockEntity> = BlockTileBuilder
        .createBlock({ ModBlockEntities.KEROSENE_HEATER}, ExpandedLang.DESCRIPTION_KEROSENE_HEATER)
        .with(Attributes.SECURITY, Attributes.ACTIVE_MELT_LIGHT, AttributeStateFacing())
        .build() as BlockTypeTile<KeroseneHeaterBlockEntity>

    @Suppress("UNCHECKED_CAST")
    val DISTILLATION_CONTROLLER: BlockTypeTile<DistillationControllerBlockEntity> = BlockTileBuilder
        .createBlock(
            { ModBlockEntities.DISTILLATION_CONTROLLER },
            { "description.expandedmekanism.distillation_controller" }
        )
        .withGui { ModContainerTypes.DISTILLATION_CONTROLLER }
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

    @Suppress("UNCHECKED_CAST")
    val THERMAL_CRACKER: BlockTypeTile<ThermalCrackerBlockEntity> = BlockTileBuilder
        .createBlock(
            { ModBlockEntities.THERMAL_CRACKER },
            ILangEntry { "description.expandedmekanism.thermal_cracker" }
        )
        .withGui { ModContainerTypes.THERMAL_CRACKER }
        .with(
            Attributes.ACTIVE_LIGHT,
            AttributeStateFacing(),
            Attributes.INVENTORY,
            Attributes.SECURITY,
            Attributes.REDSTONE,
            Attributes.COMPARATOR
        )
        .withSupportedUpgrades(EnumSet.of(Upgrade.SPEED, Upgrade.MUFFLING))
        .build() as BlockTypeTile<ThermalCrackerBlockEntity>

    // ADDED: 重合反応槽（Polymerizer）のBlockTypeTile定義
    @Suppress("UNCHECKED_CAST")
    val POLYMERIZER: BlockTypeTile<PolymerizerBlockEntity> = BlockTileBuilder
        .createBlock(
            { ModBlockEntities.POLYMERIZER },
            ILangEntry { "description.expandedmekanism.polymerizer" }
        )
        .withGui { ModContainerTypes.POLYMERIZER }
        .withEnergyConfig({ POLYMERIZER_ENERGY_USAGE }, { POLYMERIZER_ENERGY_STORAGE })
        .with(
            Attributes.ACTIVE_LIGHT,
            AttributeStateFacing(),
            Attributes.INVENTORY,
            Attributes.SECURITY,
            Attributes.REDSTONE,
            Attributes.COMPARATOR
        )
        .withSupportedUpgrades(EnumSet.of(Upgrade.SPEED, Upgrade.ENERGY, Upgrade.MUFFLING))
        .build() as BlockTypeTile<PolymerizerBlockEntity>

    // ADDED: V2チタン精錬ライン用4機械（塩化反応炉・溶融炉・還元炉・真空アーク溶解炉）のBlockTypeTile定義
    @Suppress("UNCHECKED_CAST")
    val CHLORINATION_REACTOR: BlockTypeTile<ChlorinationReactorBlockEntity> = BlockTileBuilder
        .createBlock(
            { ModBlockEntities.CHLORINATION_REACTOR },
            ILangEntry { "description.expandedmekanism.chlorination_reactor" }
        )
        .withGui { ModContainerTypes.CHLORINATION_REACTOR }
        .with(
            Attributes.ACTIVE_LIGHT,
            AttributeStateFacing(),
            Attributes.INVENTORY,
            Attributes.SECURITY,
            Attributes.REDSTONE,
            Attributes.COMPARATOR
        )
        .withSupportedUpgrades(EnumSet.of(Upgrade.SPEED, Upgrade.MUFFLING))
        .build() as BlockTypeTile<ChlorinationReactorBlockEntity>

    @Suppress("UNCHECKED_CAST")
    val MELTING_FURNACE: BlockTypeTile<MeltingFurnaceBlockEntity> = BlockTileBuilder
        .createBlock(
            { ModBlockEntities.MELTING_FURNACE },
            ILangEntry { "description.expandedmekanism.melting_furnace" }
        )
        .withGui { ModContainerTypes.MELTING_FURNACE }
        .with(
            Attributes.ACTIVE_MELT_LIGHT,
            AttributeStateFacing(),
            Attributes.INVENTORY,
            Attributes.SECURITY,
            Attributes.REDSTONE,
            Attributes.COMPARATOR
        )
        .withSupportedUpgrades(EnumSet.of(Upgrade.SPEED, Upgrade.MUFFLING))
        .build() as BlockTypeTile<MeltingFurnaceBlockEntity>

    @Suppress("UNCHECKED_CAST")
    val REDUCTION_FURNACE: BlockTypeTile<ReductionFurnaceBlockEntity> = BlockTileBuilder
        .createBlock(
            { ModBlockEntities.REDUCTION_FURNACE },
            ILangEntry { "description.expandedmekanism.reduction_furnace" }
        )
        .withGui { ModContainerTypes.REDUCTION_FURNACE }
        .withEnergyConfig({ REDUCTION_FURNACE_ENERGY_USAGE }, { REDUCTION_FURNACE_ENERGY_STORAGE })
        .with(
            Attributes.ACTIVE_LIGHT,
            AttributeStateFacing(),
            Attributes.INVENTORY,
            Attributes.SECURITY,
            Attributes.REDSTONE,
            Attributes.COMPARATOR
        )
        .withSupportedUpgrades(EnumSet.of(Upgrade.SPEED, Upgrade.ENERGY, Upgrade.MUFFLING))
        .build() as BlockTypeTile<ReductionFurnaceBlockEntity>

    @Suppress("UNCHECKED_CAST")
    val VACUUM_ARC_FURNACE: BlockTypeTile<VacuumArcFurnaceBlockEntity> = BlockTileBuilder
        .createBlock(
            { ModBlockEntities.VACUUM_ARC_FURNACE },
            ILangEntry { "description.expandedmekanism.vacuum_arc_furnace" }
        )
        .withGui { ModContainerTypes.VACUUM_ARC_FURNACE }
        .withEnergyConfig({ VACUUM_ARC_ENERGY_USAGE }, { VACUUM_ARC_ENERGY_STORAGE })
        .with(
            Attributes.ACTIVE_MELT_LIGHT,
            AttributeStateFacing(),
            Attributes.INVENTORY,
            Attributes.SECURITY,
            Attributes.REDSTONE,
            Attributes.COMPARATOR
        )
        .withSupportedUpgrades(EnumSet.of(Upgrade.SPEED, Upgrade.ENERGY, Upgrade.MUFFLING))
        .build() as BlockTypeTile<VacuumArcFurnaceBlockEntity>

    // ADDED: 排気ベント（Air Vent）のBlockTypeTile定義
    @Suppress("UNCHECKED_CAST")
    val AIR_VENT: BlockTypeTile<AirVentBlockEntity> = BlockTileBuilder
        .createBlock(
            { ModBlockEntities.AIR_VENT },
            ILangEntry { "description.${ExpandedMekanism.MOD_ID}.air_vent" }
        )
        .withGui { ModContainerTypes.AIR_VENT }
        .withEnergyConfig({ AIR_VENT_ENERGY_USAGE }, { AIR_VENT_ENERGY_STORAGE })
        .with(
            Attributes.ACTIVE_LIGHT,
            Attributes.INVENTORY,
            Attributes.SECURITY,
            Attributes.REDSTONE,
            Attributes.COMPARATOR
        )
        .withSupportedUpgrades(EnumSet.of(Upgrade.SPEED, Upgrade.ENERGY))
        .build() as BlockTypeTile<AirVentBlockEntity>

    // ADDED: T6〜T8共通の機械筐体「拡張筐体（Expanded Casing）」のBlockType定義
    val EXPANDED_CASING: BlockType = BlockTypeBuilder
        .createBlock(ILangEntry { "description.${ExpandedMekanism.MOD_ID}.expanded_casing" })
        .build()

    // ADDED: T6真空精密加工機（Precision Fabricator）のBlockTypeTile定義
    @Suppress("UNCHECKED_CAST")
    val PRECISION_FABRICATOR: BlockTypeTile<PrecisionFabricatorBlockEntity> = BlockTileBuilder
        .createBlock(
            { ModBlockEntities.PRECISION_FABRICATOR },
            ILangEntry { "description.${ExpandedMekanism.MOD_ID}.precision_fabricator" }
        )
        .withGui { ModContainerTypes.PRECISION_FABRICATOR }
        .withEnergyConfig({ PRECISION_FABRICATOR_ENERGY_USAGE }, { PRECISION_FABRICATOR_ENERGY_STORAGE })
        .with(
            Attributes.ACTIVE_LIGHT,
            AttributeStateFacing(),
            Attributes.INVENTORY,
            Attributes.SECURITY,
            Attributes.REDSTONE,
            Attributes.COMPARATOR
        )
        .withSupportedUpgrades(EnumSet.of(Upgrade.SPEED, Upgrade.ENERGY))
        .build() as BlockTypeTile<PrecisionFabricatorBlockEntity>

    // ADDED: 高温電解槽（High-Temperature Electrolyzer）のBlockTypeTile定義
    @Suppress("UNCHECKED_CAST")
    val HIGH_TEMP_ELECTROLYZER: BlockTypeTile<HighTempElectrolyzerBlockEntity> = BlockTileBuilder
        .createBlock(
            { ModBlockEntities.HIGH_TEMP_ELECTROLYZER },
            ILangEntry { "description.${ExpandedMekanism.MOD_ID}.high_temp_electrolyzer" }
        )
        .withGui { ModContainerTypes.HIGH_TEMP_ELECTROLYZER }
        .withEnergyConfig({ HIGH_TEMP_ELECTROLYZER_ENERGY_USAGE }, { HIGH_TEMP_ELECTROLYZER_ENERGY_STORAGE })
        .with(
            Attributes.ACTIVE_MELT_LIGHT,
            AttributeStateFacing(),
            Attributes.INVENTORY,
            Attributes.SECURITY,
            Attributes.REDSTONE,
            Attributes.COMPARATOR
        )
        .withSupportedUpgrades(EnumSet.of(Upgrade.SPEED, Upgrade.ENERGY, Upgrade.MUFFLING))
        .build() as BlockTypeTile<HighTempElectrolyzerBlockEntity>
}