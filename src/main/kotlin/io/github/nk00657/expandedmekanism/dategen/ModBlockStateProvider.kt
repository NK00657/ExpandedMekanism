package io.github.nk00657.expandedmekanism.dategen

import io.github.nk00657.expandedmekanism.ExpandedMekanism
import io.github.nk00657.expandedmekanism.common.block.AirDuctBlock
import io.github.nk00657.expandedmekanism.common.block.AirDuctMode
// ADDED: 新鉱石5種ブロックのステート・モデル一括生成のためOreResourceをインポート
import io.github.nk00657.expandedmekanism.common.resource.OreResource
import io.github.nk00657.expandedmekanism.registry.ModBlocks
import io.github.nk00657.expandedmekanism.registry.ModFluids
import net.minecraft.core.Direction
import net.minecraft.data.PackOutput
import net.minecraft.resources.ResourceLocation
import net.minecraft.server.packs.PackType
import net.minecraft.world.level.block.Block
import net.minecraftforge.client.model.generators.BlockStateProvider
import net.minecraftforge.client.model.generators.ConfiguredModel
import net.minecraftforge.client.model.generators.ModelFile
import net.minecraftforge.common.data.ExistingFileHelper
import net.minecraftforge.registries.ForgeRegistries

class ModBlockStateProvider(
    output: PackOutput,
    private val exFileHelper: ExistingFileHelper
) : BlockStateProvider(output, ExpandedMekanism.MOD_ID, exFileHelper) {

    override fun registerStatesAndModels() {

        allowMissingBlockTexture("well_casing")
        allowMissingBlockTexture("oil_pumpjack")
        allowMissingBlockTexture("distillation_controller")
        allowMissingBlockTexture("kerosene_heater")
        allowMissingBlockTexture("thermal_cracker")
        // ADDED: 重合反応槽の未作成テクスチャをDataGenで許容しブロックステート・モデルを生成
        allowMissingBlockTexture("polymerizer")
        // ADDED: V2チタン精錬ライン用4機械の未作成テクスチャをDataGenで許容
        allowMissingBlockTexture("chlorination_reactor")
        allowMissingBlockTexture("melting_furnace")
        allowMissingBlockTexture("reduction_furnace")
        allowMissingBlockTexture("vacuum_arc_furnace")
        // ADDED: T6拡張筐体・真空精密加工機の未作成テクスチャをDataGenで許容
        allowMissingBlockTexture("expanded_casing")
        allowMissingBlockTexture("precision_fabricator")
        // ADDED: 高温電解槽の未作成テクスチャをDataGenで許容
        allowMissingBlockTexture("high_temp_electrolyzer")

        simpleBlockWithItem(ModBlocks.WELL_CASING.block, cubeAll(ModBlocks.WELL_CASING.block))
        // ADDED: T6拡張筐体・真空精密加工機のブロックステート・モデルを生成
        simpleBlockWithItem(ModBlocks.EXPANDED_CASING.block, cubeAll(ModBlocks.EXPANDED_CASING.block))

        registerSimpleMachineBlock(ModBlocks.THERMAL_CRACKER.block, "thermal_cracker")
        registerSimpleMachineBlock(ModBlocks.POLYMERIZER.block, "polymerizer")
        registerSimpleMachineBlock(ModBlocks.CHLORINATION_REACTOR.block, "chlorination_reactor")
        registerSimpleMachineBlock(ModBlocks.MELTING_FURNACE.block, "melting_furnace")
        registerSimpleMachineBlock(ModBlocks.REDUCTION_FURNACE.block, "reduction_furnace")
        registerSimpleMachineBlock(ModBlocks.VACUUM_ARC_FURNACE.block, "vacuum_arc_furnace")
        registerSimpleMachineBlock(ModBlocks.PRECISION_FABRICATOR.block, "precision_fabricator")
        // ADDED: 高温電解槽のブロックステート・モデルを生成
        registerSimpleMachineBlock(ModBlocks.HIGH_TEMP_ELECTROLYZER.block, "high_temp_electrolyzer")
        registerSimpleMachineBlock(ModBlocks.OIL_PUMPJACK.block, "oil_pumpjack")
        registerSimpleMachineBlock(ModBlocks.DISTILLATION_CONTROLLER.block, "distillation_controller")
        simpleBlockWithItem(ModBlocks.KEROSENE_HEATER.block, cubeAll(ModBlocks.KEROSENE_HEATER.block))

        // ADDED: 空気ダクト（Multipart 6x6x6コア＋6x6x5アーム）と排気ベントのブロックステート・モデルを生成
        registerAirDuctBlockAndModel()
        registerAirVentBlockAndModel()

        ModFluids.FLUIDS.allFluids.forEach { fluidRO ->
            val fluidBlock = fluidRO.block
            val fluidName = ForgeRegistries.BLOCKS.getKey(fluidBlock)?.path ?: return@forEach
            val model = models().getBuilder("block/fluid/$fluidName")
                .texture("particle", mcLoc("block/water_still"))
            getVariantBuilder(fluidBlock).partialState().setModels(ConfiguredModel(model))
        }

        // MODIFIED: 新鉱石5種（計20ブロック）のブロックステート・モデルを共通グレースケール＋ティント対応へ変更
        // 差し替えしやすいよう、ブロック種別ごとの参照先リソースを冒頭で一元定義する
        val coloredCubeParent = ResourceLocation("mekanism", "block/colored_cube")
        val metalBlockTexture = ResourceLocation("mekanism", "block/resource_block")
        // 原石ブロック・鉱石オーバーレイの汎用グレースケールはMekanism本体に未存在のため自Modの一時テクスチャを使用（PNG差し替えまたはパス変更で置換可能）
        val rawBlockTexture = modLoc("block/raw_resource_block")
        val oreOverlayTexture = modLoc("block/ore_overlay")

        // 外部Mod（mekanism）の親モデル・テクスチャ参照で ExistingFileHelper が失敗しないよう追跡登録
        exFileHelper.trackGenerated(coloredCubeParent, PackType.CLIENT_RESOURCES, ".json", "models")
        trackClientTexture(metalBlockTexture)
        trackClientTexture(rawBlockTexture)
        trackClientTexture(oreOverlayTexture)

        val stoneTexture = mcLoc("block/stone")
        val deepslateTexture = mcLoc("block/deepslate")

        OreResource.entries.forEach { resource ->
            // 金属ブロック・原石ブロック：Mekanism colored_cube（tintindex=0）を継承した全面着色モデル
            registerTintedCubeBlock(ModBlocks.STORAGE_BLOCKS.getValue(resource).block, coloredCubeParent, metalBlockTexture)
            registerTintedCubeBlock(ModBlocks.RAW_BLOCKS.getValue(resource).block, coloredCubeParent, rawBlockTexture)

            // 通常鉱石・深層鉱石：石／深層岩ベース（無着色）＋鉱脈オーバーレイ（tintindex=1）の2層モデル
            registerLayeredOreBlock(ModBlocks.ORES.getValue(resource).block, stoneTexture, oreOverlayTexture)
            registerLayeredOreBlock(ModBlocks.DEEPSLATE_ORES.getValue(resource).block, deepslateTexture, oreOverlayTexture)
        }

        // ADDED: ボーキサイト鉱石（通常・深層岩版）の2層鉱石モデルを生成
        registerLayeredOreBlock(ModBlocks.BAUXITE_ORE.block, stoneTexture, oreOverlayTexture)
        registerLayeredOreBlock(ModBlocks.DEEPSLATE_BAUXITE_ORE.block, deepslateTexture, oreOverlayTexture)
    }

    /**
     * Mekanism の colored_cube（全6面 tintindex=0）を継承した貯蔵ブロックモデルとBlockState・ItemModelを生成する。
     */
    private fun registerTintedCubeBlock(
        block: Block,
        parentModel: ResourceLocation,
        texture: ResourceLocation
    ) {
        val blockName = ForgeRegistries.BLOCKS.getKey(block)?.path ?: return
        val model = models().withExistingParent(blockName, parentModel)
            .texture("all", texture)
        simpleBlockWithItem(block, model)
    }

    /**
     * ベースの石／深層岩（tintindexなし）の上に鉱脈オーバーレイ（tintindex=1）を重ねた2層鉱石モデルを生成する。
     * 透過オーバーレイを抜くため renderType に minecraft:cutout を指定している。
     */
    private fun registerLayeredOreBlock(
        block: Block,
        baseTexture: ResourceLocation,
        overlayTexture: ResourceLocation
    ) {
        val blockName = ForgeRegistries.BLOCKS.getKey(block)?.path ?: return
        val model = models().withExistingParent(blockName, mcLoc("block/block"))
            .renderType("minecraft:cutout")
            .texture("particle", baseTexture)
            .texture("base", baseTexture)
            .texture("overlay", overlayTexture)
            // 1層目：ベースの石／深層岩（着色しないため tintindex を設定しない）
            .element()
            .from(0f, 0f, 0f)
            .to(16f, 16f, 16f)
            .allFaces { face, faceBuilder ->
                faceBuilder.texture("#base").cullface(face)
            }
            .end()
            // 2層目：鉱脈オーバーレイ（鉱脈部分のみ着色するため tintindex=1 を指定）
            .element()
            .from(0f, 0f, 0f)
            .to(16f, 16f, 16f)
            .allFaces { face, faceBuilder ->
                faceBuilder.texture("#overlay").tintindex(1).cullface(face)
            }
            .end()
        simpleBlockWithItem(block, model)
    }

    /** 外部Modテクスチャ・一時テクスチャ参照時に ExistingFileHelper の検証エラーを防ぐ */
    private fun trackClientTexture(texture: ResourceLocation) {
        exFileHelper.trackGenerated(
            texture,
            PackType.CLIENT_RESOURCES,
            ".png",
            "textures"
        )
    }

    @Suppress("UNUSED_PARAMETER")
    private fun registerSimpleMachineBlock(block: Block, name: String) {
        val model = cubeAll(block)
        getVariantBuilder(block).partialState().setModels(ConfiguredModel(model))
        simpleBlockItem(block, model)
    }

    private fun allowMissingBlockTexture(name: String){
        exFileHelper.trackGenerated(
            modLoc("block/$name"),
            PackType.CLIENT_RESOURCES,
            ".png",
            "textures"
        )
    }

    /**
     * AirDuct用の中心コア（6x6x6）・方向別アーム（6x6x5）モデルとMultipart BlockStateを生成する。
     * 専用PNG未作成でもゲーム内でモード識別できるよう、バニラ金属・色コンクリートテクスチャで仮構成している。
     */
    private fun registerAirDuctBlockAndModel() {
        val coreTexture = mcLoc("block/iron_block")
        val armBaseTexture = mcLoc("block/light_gray_concrete")
        val pullAccentTexture = mcLoc("block/cyan_concrete")
        val pushAccentTexture = mcLoc("block/orange_concrete")

        val coreModel = models().withExistingParent("block/air_duct_core", mcLoc("block/block"))
            .texture("particle", coreTexture)
            .texture("core", coreTexture)
            .element()
            .from(5f, 5f, 5f)
            .to(11f, 11f, 11f)
            .allFaces { _, face -> face.texture("#core") }
            .end()

        val normalArmModel = buildAirDuctArmModel("block/air_duct_arm_normal", armBaseTexture, null)
        val pullArmModel = buildAirDuctArmModel("block/air_duct_arm_pull", armBaseTexture, pullAccentTexture)
        val pushArmModel = buildAirDuctArmModel("block/air_duct_arm_push", armBaseTexture, pushAccentTexture)

        val armModels = mapOf(
            AirDuctMode.NORMAL to normalArmModel,
            AirDuctMode.PULL to pullArmModel,
            AirDuctMode.PUSH to pushArmModel
        )

        val multipartBuilder = getMultipartBuilder(ModBlocks.AIR_DUCT.block)
            .part()
            .modelFile(coreModel)
            .addModel()
            .end()

        // NORTH(-Z)基準のモデルをBlockStateのX/Y回転で6方向へ展開する
        val rotations = mapOf(
            Direction.NORTH to (0 to 0),
            Direction.EAST to (0 to 90),
            Direction.SOUTH to (0 to 180),
            Direction.WEST to (0 to 270),
            Direction.UP to (270 to 0),
            Direction.DOWN to (90 to 0)
        )

        for (dir in Direction.entries) {
            val (rotX, rotY) = rotations.getValue(dir)
            val prop = AirDuctBlock.getProperty(dir)
            for ((mode, modelFile) in armModels) {
                multipartBuilder.part()
                    .modelFile(modelFile)
                    .rotationX(rotX)
                    .rotationY(rotY)
                    .addModel()
                    .condition(prop, mode)
                    .end()
            }
        }

        // インベントリ用アイテムモデル（中心コア＋東西貫通アームで配管形状を表現）
        val itemModel = models().withExistingParent("block/air_duct_inventory", mcLoc("block/block"))
            .texture("particle", coreTexture)
            .texture("core", coreTexture)
            .texture("arm", armBaseTexture)
            .element()
            .from(5f, 5f, 5f)
            .to(11f, 11f, 11f)
            .allFaces { _, face -> face.texture("#core") }
            .end()
            .element()
            .from(0f, 5f, 5f)
            .to(5f, 11f, 11f)
            .allFaces { _, face -> face.texture("#arm") }
            .end()
            .element()
            .from(11f, 5f, 5f)
            .to(16f, 11f, 11f)
            .allFaces { _, face -> face.texture("#arm") }
            .end()

        simpleBlockItem(ModBlocks.AIR_DUCT.block, itemModel)
    }

    /**
     * NORTH向き（Z: 0..5）の6x6x5アームモデルを生成する。PULL/PUSH時は先端に識別用カラーフランジを付加する。
     */
    private fun buildAirDuctArmModel(
        name: String,
        armTexture: ResourceLocation,
        accentTexture: ResourceLocation?
    ): ModelFile {
        val builder = models().withExistingParent(name, mcLoc("block/block"))
            .texture("particle", armTexture)
            .texture("arm", armTexture)

        if (accentTexture == null) {
            builder.element()
                .from(5f, 5f, 0f)
                .to(11f, 11f, 5f)
                .allFaces { _, face -> face.texture("#arm") }
                .end()
        } else {
            builder.texture("accent", accentTexture)
                // アーム本体（Z: 2..5）
                .element()
                .from(5f, 5f, 2f)
                .to(11f, 11f, 5f)
                .allFaces { _, face -> face.texture("#arm") }
                .end()
                // 先端識別フランジ（Z: 0..2）
                .element()
                .from(4.5f, 4.5f, 0f)
                .to(11.5f, 11.5f, 2f)
                .allFaces { _, face -> face.texture("#accent") }
                .end()
        }
        return builder
    }

    /**
     * 簡易排気ベント（AirVent）のモデルとBlockStateを生成する。
     */
    private fun registerAirVentBlockAndModel() {
        val ventModel = models().cubeBottomTop(
            "air_vent",
            mcLoc("block/iron_block"),
            mcLoc("block/blast_furnace_top"),
            mcLoc("block/blast_furnace_top")
        )
        simpleBlockWithItem(ModBlocks.AIR_VENT.block, ventModel)
    }
}