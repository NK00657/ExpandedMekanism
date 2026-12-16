package io.github.nk00657.expandedmekanism.registry

import io.github.nk00657.expandedmekanism.ExpandedMekanism
// ADDED: 鉱石5種の一括ブロック登録のためOreResourceとSoundType/BlockBehaviourをインポート
import io.github.nk00657.expandedmekanism.common.block.AirDuctBlock
import io.github.nk00657.expandedmekanism.common.block.AirVentBlock
import io.github.nk00657.expandedmekanism.common.resource.OreResource
import io.github.nk00657.expandedmekanism.common.tile.machine.DistillationControllerBlockEntity
import io.github.nk00657.expandedmekanism.common.tile.machine.KeroseneHeaterBlockEntity
import io.github.nk00657.expandedmekanism.common.tile.machine.OilPumpJackBlockEntity
// ADDED: 重合反応槽ブロック登録のためPolymerizerBlockEntityをインポート
import io.github.nk00657.expandedmekanism.common.tile.machine.PolymerizerBlockEntity
import io.github.nk00657.expandedmekanism.common.tile.machine.ThermalCrackerBlockEntity
import io.github.nk00657.expandedmekanism.dategen.Translation
import mekanism.common.block.prefab.BlockBase
import mekanism.common.block.prefab.BlockTile
import mekanism.common.content.blocktype.BlockType
import mekanism.common.content.blocktype.BlockTypeTile
import mekanism.common.item.block.ItemBlockTooltip
import mekanism.common.item.block.machine.ItemBlockMachine
import mekanism.common.registration.impl.BlockDeferredRegister
import mekanism.common.registration.impl.BlockRegistryObject
import net.minecraft.world.item.BlockItem
import net.minecraft.world.item.Item
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.SoundType
import net.minecraft.world.level.block.state.BlockBehaviour
import net.minecraftforge.eventbus.api.IEventBus

object ModBlocks {

    val BLOCKS: BlockDeferredRegister = BlockDeferredRegister(ExpandedMekanism.MOD_ID)

    val WELL_CASING: BlockRegistryObject<BlockBase<BlockType>, ItemBlockTooltip<BlockBase<BlockType>>> =
        BLOCKS.register(
            "well_casing",
            {
                // 3.5f: ブロックの硬さ(destroyTime), 9.0f: 爆破耐性(explosionResistance)
                BlockBase(ModBlockTypes.WELL_CASING) { props -> props.strength(3.5f, 9.0f).requiresCorrectToolForDrops() }
            },
            { block -> ItemBlockTooltip(block, Item.Properties()) }
        )

    // ModBlocks.kt 内の OIL_PUMPJACK の型定義
    val OIL_PUMPJACK: BlockRegistryObject<BlockTile.BlockTileModel<OilPumpJackBlockEntity, BlockTypeTile<OilPumpJackBlockEntity>>, ItemBlockMachine> =
        BLOCKS.register(
            "oil_pumpjack",
            {
                // 5.0f: ブロックの硬さ(destroyTime), 16.0f: 爆破耐性(explosionResistance)
                BlockTile.BlockTileModel(ModBlockTypes.OIL_PUMPJACK) { props ->
                    props.strength(5.0f, 16.0f).requiresCorrectToolForDrops()
                }
            },
            ::ItemBlockMachine
        )

    val KEROSENE_HEATER: BlockRegistryObject<BlockTile.BlockTileModel<KeroseneHeaterBlockEntity, BlockTypeTile<KeroseneHeaterBlockEntity>>, ItemBlockMachine> =
        BLOCKS.register(
            "kerosene_heater",
            {
                // 4.0f: ブロックの硬さ, 12.0f: 爆破耐性
                BlockTile.BlockTileModel(ModBlockTypes.KEROSENE_HEATER) { props ->
                    props.strength(4.0f, 12.0f).requiresCorrectToolForDrops()
                }
            },
            ::ItemBlockMachine
        )

    val DISTILLATION_CONTROLLER: BlockRegistryObject<BlockTile.BlockTileModel<DistillationControllerBlockEntity, BlockTypeTile<DistillationControllerBlockEntity>>, ItemBlockMachine> =
        BLOCKS.register(
            "distillation_controller",
            {
                BlockTile.BlockTileModel(ModBlockTypes.DISTILLATION_CONTROLLER) { props ->
                    props.strength(4.0f,12.0f).requiresCorrectToolForDrops()
                }
            },
            ::ItemBlockMachine
        )

    @Translation(
        ja = "熱分解クラッカー",
        descJa = "ナフサ・軽油・重油を高温で熱分解し、可燃性の炭化水素ガスを生成する機械。",
        descEn = "Thermally cracks naphtha, light oil, and heavy oil into combustible hydrocarbon gases."
    )
    val THERMAL_CRACKER: BlockRegistryObject<BlockTile.BlockTileModel<ThermalCrackerBlockEntity, BlockTypeTile<ThermalCrackerBlockEntity>>, ItemBlockMachine> =
        BLOCKS.register(
            "thermal_cracker",
            {
                // 5.0f: 破壊時間(硬さ), 16.0f: 爆破耐性
                BlockTile.BlockTileModel(ModBlockTypes.THERMAL_CRACKER) { props ->
                    props.strength(5.0f, 16.0f).requiresCorrectToolForDrops()
                }
            },
            ::ItemBlockMachine
        )

    // ADDED: 重合反応槽（Polymerizer）ブロックを登録
    @Translation(
        ja = "重合反応槽",
        en = "Polymerizer",
        descJa = "液体とガスを触媒反応で重合させ、合成ゴムや高性能プラスチックを精製する機械。",
        descEn = "Polymerizes fluids and gases to produce synthetic rubber and high-performance plastics."
    )
    val POLYMERIZER: BlockRegistryObject<BlockTile.BlockTileModel<PolymerizerBlockEntity, BlockTypeTile<PolymerizerBlockEntity>>, ItemBlockMachine> =
        BLOCKS.register(
            "polymerizer",
            {
                // 5.0f: 破壊時間(硬さ), 16.0f: 爆破耐性
                BlockTile.BlockTileModel(ModBlockTypes.POLYMERIZER) { props ->
                    props.strength(5.0f, 16.0f).requiresCorrectToolForDrops()
                }
            },
            ::ItemBlockMachine
        )

    // ADDED: V2圧力（減圧）システム基盤の空気輸送専用ダクトおよび簡易排気ベントを登録
    @Translation(
        ja = "空気ダクト",
        en = "Air Duct",
        descJa = "空気および減圧ライン専用の密閉ダクト。通常の加圧チューブとは接続できない。",
        descEn = "Dedicated duct for air transport and vacuum extraction. Incompatible with standard pressurized tubes."
    )
    val AIR_DUCT: BlockRegistryObject<AirDuctBlock, BlockItem> =
        BLOCKS.register("air_duct") {
            // 1.5f: Mekanismパイプ準拠の硬さ, 6.0f: 爆破耐性（非フルブロックのためnoOcclusion必須）
            AirDuctBlock(
                BlockBehaviour.Properties.of()
                    .strength(1.5f, 6.0f)
                    .sound(SoundType.METAL)
                    .noOcclusion()
            )
        }

    @Translation(
        ja = "排気ベント",
        en = "Air Vent",
        descJa = "空気ダクトから送られた空気を大気中へ逃がして破棄する終端ブロック。",
        descEn = "Terminal exhaust vent that releases air delivered from air ducts into the atmosphere."
    )
    val AIR_VENT: BlockRegistryObject<AirVentBlock, BlockItem> =
        BLOCKS.register("air_vent") {
            // 3.5f: 金属機械筐体相当の硬さ, 9.0f: 爆破耐性
            AirVentBlock(
                BlockBehaviour.Properties.of()
                    .strength(3.5f, 9.0f)
                    .sound(SoundType.METAL)
                    .requiresCorrectToolForDrops()
            )
        }

    // ADDED: 新鉱石5種（OreResource）に対応する20ブロックを一括登録
    val ORES: Map<OreResource, BlockRegistryObject<Block, BlockItem>> =
        OreResource.entries.associateWith { resource ->
            BLOCKS.register(
                "${resource.registryName}_ore",
                // 3.0f: バニラ石鉱石相当の硬さ, 3.0f: 爆破耐性
                BlockBehaviour.Properties.of()
                    .strength(3.0f, 3.0f)
                    .sound(SoundType.STONE)
                    .requiresCorrectToolForDrops()
            )
        }

    val DEEPSLATE_ORES: Map<OreResource, BlockRegistryObject<Block, BlockItem>> =
        OreResource.entries.associateWith { resource ->
            BLOCKS.register(
                "deepslate_${resource.registryName}_ore",
                // 4.5f: バニラ深層鉱石相当の硬さ, 3.0f: 爆破耐性
                BlockBehaviour.Properties.of()
                    .strength(4.5f, 3.0f)
                    .sound(SoundType.DEEPSLATE)
                    .requiresCorrectToolForDrops()
            )
        }

    val RAW_BLOCKS: Map<OreResource, BlockRegistryObject<Block, BlockItem>> =
        OreResource.entries.associateWith { resource ->
            BLOCKS.register(
                "raw_${resource.registryName}_block",
                // 5.0f: 原石ブロックの標準硬さ, 6.0f: 爆破耐性
                BlockBehaviour.Properties.of()
                    .strength(5.0f, 6.0f)
                    .sound(SoundType.STONE)
                    .requiresCorrectToolForDrops()
            )
        }

    val STORAGE_BLOCKS: Map<OreResource, BlockRegistryObject<Block, BlockItem>> =
        OreResource.entries.associateWith { resource ->
            BLOCKS.register(
                "${resource.registryName}_block",
                // 5.0f: 金属ブロックの標準硬さ, 6.0f: 爆破耐性
                BlockBehaviour.Properties.of()
                    .strength(5.0f, 6.0f)
                    .sound(SoundType.METAL)
                    .requiresCorrectToolForDrops()
            )
        }

    // ADDED: 翻訳・タグ・ルートテーブル等でOreResourceブロックを識別するためのセット
    val ORE_RESOURCE_BLOCKS: Set<BlockRegistryObject<Block, BlockItem>> by lazy {
        (ORES.values + DEEPSLATE_ORES.values + RAW_BLOCKS.values + STORAGE_BLOCKS.values).toSet()
    }

    fun register(bus: IEventBus) {
        BLOCKS.register(bus)
    }
}