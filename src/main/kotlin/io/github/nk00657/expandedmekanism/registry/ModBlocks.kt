package io.github.nk00657.expandedmekanism.registry

import io.github.nk00657.expandedmekanism.ExpandedMekanism
// ADDED: 鉱石5種の一括ブロック登録のためOreResourceとSoundType/BlockBehaviourをインポート
import io.github.nk00657.expandedmekanism.common.block.AirDuctBlock
import io.github.nk00657.expandedmekanism.common.resource.OreResource
import io.github.nk00657.expandedmekanism.common.tile.duct.AirVentBlockEntity
import io.github.nk00657.expandedmekanism.common.tile.machine.ChlorinationReactorBlockEntity
import io.github.nk00657.expandedmekanism.common.tile.machine.DistillationControllerBlockEntity
// ADDED: 高温電解槽ブロック登録のためHighTempElectrolyzerBlockEntityをインポート
import io.github.nk00657.expandedmekanism.common.tile.machine.HighTempElectrolyzerBlockEntity
import io.github.nk00657.expandedmekanism.common.tile.machine.KeroseneHeaterBlockEntity
import io.github.nk00657.expandedmekanism.common.tile.machine.MeltingFurnaceBlockEntity
import io.github.nk00657.expandedmekanism.common.tile.machine.OilPumpJackBlockEntity
// ADDED: 重合反応槽ブロック登録のためPolymerizerBlockEntityをインポート
import io.github.nk00657.expandedmekanism.common.tile.machine.PolymerizerBlockEntity
// ADDED: 真空精密加工機登録のためPrecisionFabricatorBlockEntityをインポート
import io.github.nk00657.expandedmekanism.common.tile.machine.PrecisionFabricatorBlockEntity
import io.github.nk00657.expandedmekanism.common.tile.machine.ReductionFurnaceBlockEntity
import io.github.nk00657.expandedmekanism.common.tile.machine.ThermalCrackerBlockEntity
import io.github.nk00657.expandedmekanism.common.tile.machine.VacuumArcFurnaceBlockEntity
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


    // ADDED: V2チタン精錬ライン用4機械（塩化反応炉・溶融炉・還元炉・真空アーク溶解炉）を登録
    @Translation(
        ja = "塩化反応炉",
        en = "Chlorination Reactor",
        descJa = "鉱石や粉と炭素源を高温下で塩素と反応させ、粗四塩化チタンガスを合成する反応炉。",
        descEn = "Reacts ores or dusts with carbon and chlorine gas at high temperatures to synthesize crude titanium tetrachloride."
    )
    val CHLORINATION_REACTOR: BlockRegistryObject<BlockTile.BlockTileModel<ChlorinationReactorBlockEntity, BlockTypeTile<ChlorinationReactorBlockEntity>>, ItemBlockMachine> =
        BLOCKS.register(
            "chlorination_reactor",
            {
                // 5.0f: 破壊時間(硬さ), 16.0f: 爆破耐性
                BlockTile.BlockTileModel(ModBlockTypes.CHLORINATION_REACTOR) { props ->
                    props.strength(5.0f, 16.0f).requiresCorrectToolForDrops()
                }
            },
            ::ItemBlockMachine
        )


    @Translation(
        ja = "溶融炉",
        en = "Melting Furnace",
        descJa = "金属インゴットや粉などの固体を高熱で融解し、溶融流体へ変換する汎用高温融解炉。",
        descEn = "A versatile high-temperature furnace that melts solid ingots and dusts into molten fluids."
    )
    val MELTING_FURNACE: BlockRegistryObject<BlockTile.BlockTileModel<MeltingFurnaceBlockEntity, BlockTypeTile<MeltingFurnaceBlockEntity>>, ItemBlockMachine> =
        BLOCKS.register(
            "melting_furnace",
            {
                // 5.0f: 破壊時間(硬さ), 16.0f: 爆破耐性
                BlockTile.BlockTileModel(ModBlockTypes.MELTING_FURNACE) { props ->
                    props.strength(5.0f, 16.0f).requiresCorrectToolForDrops()
                }
            },
            ::ItemBlockMachine
        )


    @Translation(
        ja = "還元炉",
        en = "Reduction Furnace",
        descJa = "ガスと溶融流体を高温・電力下で還元反応させ、高純度金属と副生塩を分離生成する汎用還元炉。",
        descEn = "A versatile chemical reduction furnace reacting gases with molten fluids under heat and power."
    )
    val REDUCTION_FURNACE: BlockRegistryObject<BlockTile.BlockTileModel<ReductionFurnaceBlockEntity, BlockTypeTile<ReductionFurnaceBlockEntity>>, ItemBlockMachine> =
        BLOCKS.register(
            "reduction_furnace",
            {
                // 5.0f: 破壊時間(硬さ), 16.0f: 爆破耐性
                BlockTile.BlockTileModel(ModBlockTypes.REDUCTION_FURNACE) { props ->
                    props.strength(5.0f, 16.0f).requiresCorrectToolForDrops()
                }
            },
            ::ItemBlockMachine
        )


    @Translation(
        ja = "真空アーク溶解炉",
        en = "Vacuum Arc Furnace",
        descJa = "空気ダクトで高真空状態まで排気し、超高温と大電力アークでスポンジチタン等を溶解精錬する炉。",
        descEn = "Requires air-duct evacuation to high vacuum and extreme heat with arc power to melt sponge titanium into ingots."
    )
    val VACUUM_ARC_FURNACE: BlockRegistryObject<BlockTile.BlockTileModel<VacuumArcFurnaceBlockEntity, BlockTypeTile<VacuumArcFurnaceBlockEntity>>, ItemBlockMachine> =
        BLOCKS.register(
            "vacuum_arc_furnace",
            {
                // 5.5f: 大型真空炉の破壊時間(硬さ), 18.0f: 爆破耐性
                BlockTile.BlockTileModel(ModBlockTypes.VACUUM_ARC_FURNACE) { props ->
                    props.strength(5.5f, 18.0f).requiresCorrectToolForDrops()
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

    // MODIFIED: 排気ベントをBlockTileModel + ItemBlockMachine構成へ移行（電力・アップグレード・GUI・セキュリティ・RS制御対応）
    @Translation(
        ja = "排気ベント",
        en = "Air Vent",
        descJa = "空気ダクトから送られた空気を電力を消費して大気中へ排気する機械。",
        descEn = "Exhausts air delivered from air ducts into the atmosphere using electrical power."
    )
    val AIR_VENT: BlockRegistryObject<BlockTile.BlockTileModel<AirVentBlockEntity, BlockTypeTile<AirVentBlockEntity>>, ItemBlockMachine> =
        BLOCKS.register(
            "air_vent",
            {
                // 3.5f: 金属機械筐体相当の硬さ, 9.0f: 爆破耐性
                BlockTile.BlockTileModel(ModBlockTypes.AIR_VENT) { props ->
                    props.strength(3.5f, 9.0f).requiresCorrectToolForDrops()
                }
            },
            ::ItemBlockMachine
        )

    // ADDED: T6〜T8共通の機械筐体「拡張筐体」および「真空精密加工機」を登録
    @Translation(
        ja = "拡張筐体",
        en = "Expanded Casing",
        descJa = "極限合金と炭化タングステンで構成された、T6〜T8超越系機械向けの超高強度筐体。",
        descEn = "A high-strength machine casing forged from extreme alloy and tungsten carbide for T6-T8 machinery."
    )
    val EXPANDED_CASING: BlockRegistryObject<BlockBase<BlockType>, ItemBlockTooltip<BlockBase<BlockType>>> =
        BLOCKS.register(
            "expanded_casing",
            {
                // 5.5f: 上位機械筐体としての破壊時間(硬さ), 18.0f: 爆破耐性
                BlockBase(ModBlockTypes.EXPANDED_CASING) { props ->
                    props.strength(5.5f, 18.0f).requiresCorrectToolForDrops()
                }
            },
            { block -> ItemBlockTooltip(block, Item.Properties()) }
        )

    @Translation(
        ja = "真空精密加工機",
        en = "Precision Fabricator",
        descJa = "空気ダクトで高真空状態まで排気し、複数の先端素材を高精度に組み上げて超越制御回路等を製造する機械。",
        descEn = "Evacuates via air ducts to high vacuum to assemble advanced components such as transcendent control circuits."
    )
    val PRECISION_FABRICATOR: BlockRegistryObject<BlockTile.BlockTileModel<PrecisionFabricatorBlockEntity, BlockTypeTile<PrecisionFabricatorBlockEntity>>, ItemBlockMachine> =
        BLOCKS.register(
            "precision_fabricator",
            {
                // 5.5f: T6精密加工機の破壊時間(硬さ), 18.0f: 爆破耐性
                BlockTile.BlockTileModel(ModBlockTypes.PRECISION_FABRICATOR) { props ->
                    props.strength(5.5f, 18.0f).requiresCorrectToolForDrops()
                }
            },
            ::ItemBlockMachine
        )

    // ADDED: 高温電解槽（High-Temperature Electrolyzer）ブロックを登録
    @Translation(
        ja = "高温電解槽",
        en = "High-Temperature Electrolyzer",
        descJa = "高温の熱エネルギーと大電力を併用し、アルミナのホール・エルー法精錬や溶融塩の電気分解を行う汎用高温電解機械。",
        descEn = "Combines high heat and heavy electrical power for molten salt electrolysis such as the Hall-Heroult aluminum process."
    )
    val HIGH_TEMP_ELECTROLYZER: BlockRegistryObject<BlockTile.BlockTileModel<HighTempElectrolyzerBlockEntity, BlockTypeTile<HighTempElectrolyzerBlockEntity>>, ItemBlockMachine> =
        BLOCKS.register(
            "high_temp_electrolyzer",
            {
                // 5.5f: 耐火電解炉の破壊時間(硬さ), 18.0f: 爆破耐性
                BlockTile.BlockTileModel(ModBlockTypes.HIGH_TEMP_ELECTROLYZER) { props ->
                    props.strength(5.5f, 18.0f).requiresCorrectToolForDrops()
                }
            },
            ::ItemBlockMachine
        )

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

    // ADDED: ボーキサイト鉱石（通常・深層岩版）を登録（バイヤー法専用鉱石のためOreResourceの5倍化スラリ対象外）
    @Translation(
        ja = "ボーキサイト鉱石",
        en = "Bauxite Ore",
        descJa = "アルミニウムの主原料となる赤褐色の鉱石。粉砕後、バイヤー法とホール・エルー法で精錬する。",
        descEn = "A reddish-brown aluminum ore processed via the Bayer and Hall-Heroult processes."
    )
    val BAUXITE_ORE: BlockRegistryObject<Block, BlockItem> =
        BLOCKS.register(
            "bauxite_ore",
            // 3.0f: バニラ石鉱石相当の硬さ, 3.0f: 爆破耐性
            BlockBehaviour.Properties.of()
                .strength(3.0f, 3.0f)
                .sound(SoundType.STONE)
                .requiresCorrectToolForDrops()
        )

    @Translation(
        ja = "深層ボーキサイト鉱石",
        en = "Deepslate Bauxite Ore",
        descJa = "深層岩中に生成するボーキサイト鉱石。粉砕後、バイヤー法とホール・エルー法で精錬する。",
        descEn = "Deepslate-hosted bauxite ore processed via the Bayer and Hall-Heroult processes."
    )
    val DEEPSLATE_BAUXITE_ORE: BlockRegistryObject<Block, BlockItem> =
        BLOCKS.register(
            "deepslate_bauxite_ore",
            // 4.5f: バニラ深層鉱石相当の硬さ, 3.0f: 爆破耐性
            BlockBehaviour.Properties.of()
                .strength(4.5f, 3.0f)
                .sound(SoundType.DEEPSLATE)
                .requiresCorrectToolForDrops()
        )

    fun register(bus: IEventBus) {
        BLOCKS.register(bus)
    }
}