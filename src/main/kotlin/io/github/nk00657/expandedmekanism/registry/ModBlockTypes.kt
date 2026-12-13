package io.github.nk00657.expandedmekanism.registry

import io.github.nk00657.expandedmekanism.common.ExpandedLang
import io.github.nk00657.expandedmekanism.common.tile.machine.DistillationControllerBlockEntity
import io.github.nk00657.expandedmekanism.common.tile.machine.KeroseneHeaterBlockEntity
import io.github.nk00657.expandedmekanism.common.tile.machine.OilPumpJackBlockEntity
// ADDED: 重合反応槽登録のためPolymerizerBlockEntityをインポート
import io.github.nk00657.expandedmekanism.common.tile.machine.PolymerizerBlockEntity
import io.github.nk00657.expandedmekanism.common.tile.machine.ThermalCrackerBlockEntity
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
}