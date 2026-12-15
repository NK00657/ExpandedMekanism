package io.github.nk00657.expandedmekanism.dategen

import io.github.nk00657.expandedmekanism.ExpandedMekanism
// ADDED: 新鉱石5種ブロックのステート・モデル一括生成のためOreResourceをインポート
import io.github.nk00657.expandedmekanism.common.resource.OreResource
import io.github.nk00657.expandedmekanism.registry.ModBlocks
import io.github.nk00657.expandedmekanism.registry.ModFluids
import net.minecraft.data.PackOutput
import net.minecraft.resources.ResourceLocation
import net.minecraft.server.packs.PackType
import net.minecraft.world.level.block.Block
import net.minecraftforge.client.model.generators.BlockStateProvider
import net.minecraftforge.client.model.generators.ConfiguredModel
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

        simpleBlockWithItem(ModBlocks.WELL_CASING.block, cubeAll(ModBlocks.WELL_CASING.block))

        registerSimpleMachineBlock(ModBlocks.THERMAL_CRACKER.block, "thermal_cracker")
        registerSimpleMachineBlock(ModBlocks.POLYMERIZER.block, "polymerizer")
        registerSimpleMachineBlock(ModBlocks.OIL_PUMPJACK.block, "oil_pumpjack")
        registerSimpleMachineBlock(ModBlocks.DISTILLATION_CONTROLLER.block, "distillation_controller")
        simpleBlockWithItem(ModBlocks.KEROSENE_HEATER.block, cubeAll(ModBlocks.KEROSENE_HEATER.block))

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
}