package io.github.nk00657.expandedmekanism.dategen

import io.github.nk00657.expandedmekanism.ExpandedMekanism
// ADDED: 鉱石ブロックの採掘適正・Forge鉱石タグ生成のためOreResourceとTagsをインポート
import io.github.nk00657.expandedmekanism.common.resource.OreResource
import io.github.nk00657.expandedmekanism.registry.ModBlocks
import net.minecraft.core.HolderLookup
import net.minecraft.data.PackOutput
import net.minecraft.resources.ResourceLocation
import net.minecraft.tags.BlockTags
import net.minecraftforge.common.Tags
import net.minecraftforge.common.data.BlockTagsProvider
import net.minecraftforge.common.data.ExistingFileHelper
import java.util.concurrent.CompletableFuture

class ModBlockTagProvider(
    output: PackOutput,
    lookupProvider: CompletableFuture<HolderLookup.Provider>,
    existingFileHelper: ExistingFileHelper?
) : BlockTagsProvider(output,lookupProvider, ExpandedMekanism.MOD_ID,existingFileHelper){
    override fun addTags(provider: HolderLookup.Provider) {
        val pickaxeTag = tag(BlockTags.MINEABLE_WITH_PICKAXE)
        ModBlocks.BLOCKS.allBlocks.forEach { blockProvider ->
            pickaxeTag.add(blockProvider.block)
        }

        // ADDED: 新鉱石5種のツール適正およびForge共通ブロックタグを登録
        val diamondTag = tag(BlockTags.NEEDS_DIAMOND_TOOL)
        val ironTag = tag(BlockTags.NEEDS_IRON_TOOL)
        val oresTag = tag(Tags.Blocks.ORES)
        val stoneOresTag = tag(Tags.Blocks.ORES_IN_GROUND_STONE)
        val deepslateOresTag = tag(Tags.Blocks.ORES_IN_GROUND_DEEPSLATE)
        val storageBlocksTag = tag(Tags.Blocks.STORAGE_BLOCKS)

        OreResource.entries.forEach { resource ->
            val oreBlock = ModBlocks.ORES.getValue(resource).block
            val deepslateOreBlock = ModBlocks.DEEPSLATE_ORES.getValue(resource).block
            val rawBlock = ModBlocks.RAW_BLOCKS.getValue(resource).block
            val storageBlock = ModBlocks.STORAGE_BLOCKS.getValue(resource).block

            val toolTag = if (resource.needsDiamond) diamondTag else ironTag
            toolTag.add(oreBlock, deepslateOreBlock, rawBlock, storageBlock)

            tag(resource.oreBlockTag).add(oreBlock, deepslateOreBlock)
            oresTag.add(oreBlock, deepslateOreBlock)
            stoneOresTag.add(oreBlock)
            deepslateOresTag.add(deepslateOreBlock)

            tag(resource.rawStorageBlockTagBlock).add(rawBlock)
            tag(resource.storageBlockTagBlock).add(storageBlock)
            storageBlocksTag.add(rawBlock, storageBlock)
        }

        // ADDED: ボーキサイト鉱石（通常・深層岩版）のツール適正（鉄以上）およびForge鉱石タグを登録
        val bauxiteOre = ModBlocks.BAUXITE_ORE.block
        val deepslateBauxiteOre = ModBlocks.DEEPSLATE_BAUXITE_ORE.block
        @Suppress("DEPRECATION")
        val bauxiteOreBlockTag = BlockTags.create(ResourceLocation("forge", "ores/bauxite"))
        ironTag.add(bauxiteOre, deepslateBauxiteOre)
        oresTag.add(bauxiteOre, deepslateBauxiteOre)
        stoneOresTag.add(bauxiteOre)
        deepslateOresTag.add(deepslateBauxiteOre)
        tag(bauxiteOreBlockTag).add(bauxiteOre, deepslateBauxiteOre)
    }
}