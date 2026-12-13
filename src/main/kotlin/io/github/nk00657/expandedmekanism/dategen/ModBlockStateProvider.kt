package io.github.nk00657.expandedmekanism.dategen

import io.github.nk00657.expandedmekanism.ExpandedMekanism
// ADDED: 新鉱石5種ブロックのステート・モデル一括生成のためOreResourceをインポート
import io.github.nk00657.expandedmekanism.common.resource.OreResource
import io.github.nk00657.expandedmekanism.registry.ModBlocks
import io.github.nk00657.expandedmekanism.registry.ModFluids
import net.minecraft.data.PackOutput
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

        // ADDED: 新鉱石5種（計20ブロック）のブロックステート・ブロックモデル・アイテムモデルを一括生成
        OreResource.entries.forEach { resource ->
            listOf(
                ModBlocks.ORES.getValue(resource).block,
                ModBlocks.DEEPSLATE_ORES.getValue(resource).block,
                ModBlocks.RAW_BLOCKS.getValue(resource).block,
                ModBlocks.STORAGE_BLOCKS.getValue(resource).block
            ).forEach { block ->
                val blockName = ForgeRegistries.BLOCKS.getKey(block)?.path ?: return@forEach
                allowMissingBlockTexture(blockName)
                simpleBlockWithItem(block, cubeAll(block))
            }
        }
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