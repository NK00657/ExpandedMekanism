package io.github.nk00657.expandedmekanism.dategen

import io.github.nk00657.expandedmekanism.ExpandedMekanism
import io.github.nk00657.expandedmekanism.common.resource.OreResource
import io.github.nk00657.expandedmekanism.registry.ModItems
import mekanism.common.tags.MekanismTags
import net.minecraft.core.HolderLookup
import net.minecraft.data.PackOutput
import net.minecraft.data.tags.ItemTagsProvider
import net.minecraft.resources.ResourceLocation
import net.minecraft.tags.BlockTags
import net.minecraft.tags.ItemTags
import net.minecraft.world.level.block.Block
import net.minecraftforge.common.Tags
import net.minecraftforge.common.data.ExistingFileHelper
import java.util.concurrent.CompletableFuture

/**
 * 新鉱石5種およびMekanism 5倍化中間素材に対する Forge / Mekanism 共通アイテムタグを生成するプロバイダ。
 */
class ModItemTagProvider(
    output: PackOutput,
    lookupProvider: CompletableFuture<HolderLookup.Provider>,
    blockTags: CompletableFuture<TagLookup<Block>>,
    existingFileHelper: ExistingFileHelper?
) : ItemTagsProvider(output, lookupProvider, blockTags, ExpandedMekanism.MOD_ID, existingFileHelper) {

    override fun addTags(provider: HolderLookup.Provider) {
        // ブロック側で定義した鉱石・貯蔵ブロックタグをアイテム側へコピー
        copy(Tags.Blocks.ORES, Tags.Items.ORES)
        copy(Tags.Blocks.ORES_IN_GROUND_STONE, Tags.Items.ORES_IN_GROUND_STONE)
        copy(Tags.Blocks.ORES_IN_GROUND_DEEPSLATE, Tags.Items.ORES_IN_GROUND_DEEPSLATE)
        copy(Tags.Blocks.STORAGE_BLOCKS, Tags.Items.STORAGE_BLOCKS)

        val rawMaterialsTag = tag(Tags.Items.RAW_MATERIALS)
        val ingotsTag = tag(Tags.Items.INGOTS)
        val nuggetsTag = tag(Tags.Items.NUGGETS)
        val dustsTag = tag(Tags.Items.DUSTS)
        val dirtyDustsTag = tag(MekanismTags.Items.DIRTY_DUSTS)
        val clumpsTag = tag(MekanismTags.Items.CLUMPS)
        val shardsTag = tag(MekanismTags.Items.SHARDS)
        val crystalsTag = tag(MekanismTags.Items.CRYSTALS)

        OreResource.entries.forEach { resource ->
            // 鉱石・原石ブロック・金属ブロックの個別タグをアイテム側へコピー
            copy(resource.oreBlockTag, resource.oreTag)
            copy(resource.rawStorageBlockTagBlock, resource.rawStorageBlockTag)
            copy(resource.storageBlockTagBlock, resource.storageBlockTag)

            val rawOre = ModItems.RAW_ORES.getValue(resource).get()
            val ingot = ModItems.INGOTS.getValue(resource).get()
            val nugget = ModItems.NUGGETS.getValue(resource).get()
            val dust = ModItems.DUSTS.getValue(resource).get()
            val dirtyDust = ModItems.DIRTY_DUSTS.getValue(resource).get()
            val clump = ModItems.CLUMPS.getValue(resource).get()
            val shard = ModItems.SHARDS.getValue(resource).get()
            val crystal = ModItems.CRYSTALS.getValue(resource).get()

            // Forge 共通タグ
            tag(resource.rawMaterialTag).add(rawOre)
            rawMaterialsTag.add(rawOre)

            tag(resource.ingotTag).add(ingot)
            ingotsTag.add(ingot)

            tag(resource.nuggetTag).add(nugget)
            nuggetsTag.add(nugget)

            tag(resource.dustTag).add(dust)
            dustsTag.add(dust)

            // Mekanism 5倍化中間素材タグ
            tag(resource.dirtyDustTag).add(dirtyDust)
            dirtyDustsTag.add(dirtyDust)

            tag(resource.clumpTag).add(clump)
            clumpsTag.add(clump)

            tag(resource.shardTag).add(shard)
            shardsTag.add(shard)

            tag(resource.crystalTag).add(crystal)
            crystalsTag.add(crystal)
        }

        // ADDED: アルミニウム精錬ライン用アイテム（アルミナ・氷晶石・アルミニウムインゴット/粉）のForge共通タグを登録
        val aluminumIngot = ModItems.ALUMINUM_INGOT.get()
        val aluminumDust = ModItems.ALUMINUM_DUST.get()
        val alumina = ModItems.ALUMINA.get()
        val cryolite = ModItems.CRYOLITE.get()

        @Suppress("DEPRECATION")
        fun forgeTag(path: String) = ItemTags.create(ResourceLocation("forge", path))
        @Suppress("DEPRECATION")
        fun forgeBlockTag(path: String) = BlockTags.create(ResourceLocation("forge", path))

        // ADDED: ボーキサイト鉱石ブロックタグをアイテムタグへコピー＋ボーキサイト/アルミニウム各種アイテムタグを追加
        copy(forgeBlockTag("ores/bauxite"), forgeTag("ores/bauxite"))

        val bauxiteDust = ModItems.BAUXITE_DUST.get()
        val aluminumNugget = ModItems.ALUMINUM_NUGGET.get()

        tag(forgeTag("dusts/bauxite")).add(bauxiteDust)
        dustsTag.add(bauxiteDust)

        tag(forgeTag("nuggets/aluminum")).add(aluminumNugget)
        nuggetsTag.add(aluminumNugget)

        tag(forgeTag("ingots/aluminum")).add(aluminumIngot)
        ingotsTag.add(aluminumIngot)

        tag(forgeTag("dusts/aluminum")).add(aluminumDust)
        dustsTag.add(aluminumDust)

        tag(forgeTag("dusts/alumina")).add(alumina)
        dustsTag.add(alumina)

        tag(forgeTag("dusts/cryolite")).add(cryolite)
        dustsTag.add(cryolite)
    }
}
