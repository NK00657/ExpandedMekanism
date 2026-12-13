package io.github.nk00657.expandedmekanism.dategen

import io.github.nk00657.expandedmekanism.ExpandedMekanism
import io.github.nk00657.expandedmekanism.common.resource.OreResource
import io.github.nk00657.expandedmekanism.registry.ModSlurries
import mekanism.api.datagen.tag.ChemicalTagsProvider
import mekanism.common.tags.MekanismTags
import net.minecraft.core.HolderLookup
import net.minecraft.data.PackOutput
import net.minecraftforge.common.data.ExistingFileHelper
import java.util.concurrent.CompletableFuture

/**
 * 新鉱石5種の汚れたスラリー・綺麗なスラリーを Mekanism の dirty / clean スラリータグへ登録するプロバイダ。
 */
class ModSlurryTagProvider(
    output: PackOutput,
    lookupProvider: CompletableFuture<HolderLookup.Provider>,
    existingFileHelper: ExistingFileHelper?
) : ChemicalTagsProvider.SlurryTagsProvider(output, lookupProvider, ExpandedMekanism.MOD_ID, existingFileHelper) {

    override fun addTags(provider: HolderLookup.Provider) {
        val dirtyTag = tag(MekanismTags.Slurries.DIRTY)
        val cleanTag = tag(MekanismTags.Slurries.CLEAN)

        OreResource.entries.forEach { resource ->
            val slurryRO = ModSlurries.ORE_SLURRIES.getValue(resource)
            dirtyTag.add(slurryRO.dirtySlurry)
            cleanTag.add(slurryRO.cleanSlurry)
        }
    }
}
