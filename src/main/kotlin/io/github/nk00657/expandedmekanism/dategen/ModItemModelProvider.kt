package io.github.nk00657.expandedmekanism.dategen

import io.github.nk00657.expandedmekanism.ExpandedMekanism
// ADDED: 新鉱石5種アイテムのモデル一括生成のためOreResourceをインポート
import io.github.nk00657.expandedmekanism.common.resource.OreResource
import io.github.nk00657.expandedmekanism.registry.ModFluids
import io.github.nk00657.expandedmekanism.registry.ModItems
import net.minecraft.data.PackOutput
import net.minecraft.resources.ResourceLocation
import net.minecraft.server.packs.PackType
import net.minecraftforge.client.model.generators.ItemModelProvider
import net.minecraftforge.client.model.generators.loaders.DynamicFluidContainerModelBuilder
import net.minecraftforge.common.data.ExistingFileHelper
import net.minecraftforge.registries.ForgeRegistries

class ModItemModelProvider(
    output: PackOutput,
    existingFileHelper: ExistingFileHelper
) : ItemModelProvider(output, ExpandedMekanism.MOD_ID,existingFileHelper){

    @Suppress("DEPRECATION")
    override fun registerModels() {
        ModItems.PETROLEUM_COKE?.get().let { item ->
            val itemName = ForgeRegistries.ITEMS.getKey(item)?.path ?: "petroleum_coke"
            existingFileHelper.trackGenerated(
                modLoc("item/$itemName"),
                PackType.CLIENT_RESOURCES,
                ".png",
                "textures"
            )
        }
        // ADDED: 高分子化学ライン用アイテム4種＋チタン中間素材2種の標準2Dアイテムモデルを生成
        val singleItems = listOf(
            ModItems.SYNTHETIC_RUBBER,
            ModItems.HIGH_PERFORMANCE_PLASTIC,
            ModItems.THERMAL_INSULATION,
            ModItems.HIGH_PRESSURE_PACKING,
            ModItems.SPONGE_TITANIUM,
            ModItems.MAGNESIUM_CHLORIDE_DUST
        )
        // ADDED: 新鉱石5種×8アイテム（計40アイテム）も同一処理でモデル生成
        val oreItems = OreResource.entries.flatMap { resource ->
            listOf(
                ModItems.RAW_ORES.getValue(resource),
                ModItems.INGOTS.getValue(resource),
                ModItems.NUGGETS.getValue(resource),
                ModItems.DUSTS.getValue(resource),
                ModItems.DIRTY_DUSTS.getValue(resource),
                ModItems.CLUMPS.getValue(resource),
                ModItems.SHARDS.getValue(resource),
                ModItems.CRYSTALS.getValue(resource)
            )
        }
        (singleItems + oreItems).forEach { itemRO ->
            val itemName = itemRO.id.path
            // テクスチャPNG未作成状態でもDataGenを通すため、生成済みリソースとして追跡登録する
            existingFileHelper.trackGenerated(
                modLoc("item/$itemName"),
                PackType.CLIENT_RESOURCES,
                ".png",
                "textures"
            )
            withExistingParent(itemName, mcLoc("item/generated"))
                .texture("layer0", modLoc("item/$itemName"))
        }
        ModFluids.FLUIDS.allFluids.forEach { fluidRO ->
            val bucket = fluidRO.bucket
            val bucketPath = ForgeRegistries.ITEMS.getKey(bucket)?.path ?: return@forEach
            withExistingParent(bucketPath, ResourceLocation("forge","item/bucket"))
                .customLoader { parent, helper ->
                    DynamicFluidContainerModelBuilder.begin(parent, helper)
                }
                .fluid(fluidRO.stillFluid)
        }
    }
}