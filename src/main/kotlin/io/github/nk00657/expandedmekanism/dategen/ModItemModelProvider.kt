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
        // MODIFIED: 高分子化学ライン用アイテム4種＋チタン中間素材3種＋T6向け中間素材3種＋T6基盤2種の標準2Dアイテムモデルを生成
        val singleItems = listOf(
            ModItems.SYNTHETIC_RUBBER,
            ModItems.HIGH_PERFORMANCE_PLASTIC,
            ModItems.THERMAL_INSULATION,
            ModItems.HIGH_PRESSURE_PACKING,
            ModItems.SPONGE_TITANIUM,
            ModItems.MAGNESIUM_CHLORIDE_DUST,
            ModItems.IMPURITY_SLAG,
            ModItems.TUNGSTEN_CARBIDE,
            ModItems.NEODYMIUM_MAGNET,
            ModItems.AEROGEL,
            ModItems.EXTREME_ALLOY,
            ModItems.TRANSCENDENT_CONTROL_CIRCUIT,
            // ADDED: ホール・エルー法およびアルミニウム関連アイテム4種の標準2Dアイテムモデルを追加
            ModItems.ALUMINA,
            ModItems.CRYOLITE,
            ModItems.ALUMINUM_INGOT,
            ModItems.ALUMINUM_DUST,
            // ADDED: ボーキサイト精錬ライン用アイテム4種の標準2Dアイテムモデルを追加
            ModItems.BAUXITE_DUST,
            ModItems.RED_MUD,
            ModItems.ALUMINUM_HYDROXIDE,
            ModItems.ALUMINUM_NUGGET
        )
        singleItems.forEach { itemRO ->
            val itemName = itemRO.id.path
            // テクスチャPNG未作成状態でもDataGenを通すため、生成済みリソースとして追跡登録する
            trackClientTexture(modLoc("item/$itemName"))
            withExistingParent(itemName, mcLoc("item/generated"))
                .texture("layer0", modLoc("item/$itemName"))
        }

        // MODIFIED: 新鉱石5種×8アイテム（計40アイテム）は Mekanism 本家方式（layer0=empty, layer1=本体[tint], layer2=overlay）でモデル生成
        val emptyTexture = mekLoc("item/empty")
        trackClientTexture(emptyTexture)

        // 差し替えしやすいよう、8種アイテムごとのテクスチャ対応をテーブルで一元管理
        val oreItemSpecs = listOf(
            // 原石用グレースケールは Mekanism 本体に汎用テクスチャが存在しないため自Mod側の一時テクスチャを使用（PNG差し替えまたはパス変更で置換可能）
            ModItems.RAW_ORES to OreItemTextureSpec(modLoc("item/raw_ore")),
            ModItems.INGOTS to OreItemTextureSpec(mekLoc("item/ingot")),
            ModItems.NUGGETS to OreItemTextureSpec(mekLoc("item/nugget")),
            ModItems.DUSTS to OreItemTextureSpec(mekLoc("item/dust")),
            ModItems.DIRTY_DUSTS to OreItemTextureSpec(mekLoc("item/dirty_dust"), mekLoc("item/dirty_dust_overlay")),
            ModItems.CLUMPS to OreItemTextureSpec(mekLoc("item/clump"), mekLoc("item/clump_overlay")),
            ModItems.SHARDS to OreItemTextureSpec(mekLoc("item/shard"), mekLoc("item/shard_overlay")),
            ModItems.CRYSTALS to OreItemTextureSpec(mekLoc("item/crystal"), mekLoc("item/crystal_overlay"))
        )

        oreItemSpecs.forEach { (itemMap, spec) ->
            trackClientTexture(spec.baseTexture)
            spec.overlayTexture?.let(::trackClientTexture)

            OreResource.entries.forEach { resource ->
                val itemName = itemMap.getValue(resource).id.path
                val builder = withExistingParent(itemName, mcLoc("item/generated"))
                    .texture("layer0", emptyTexture)
                    .texture("layer1", spec.baseTexture)
                // ハイライト等の無着色オーバーレイが存在する場合は layer2 に重ねる
                spec.overlayTexture?.let { overlay ->
                    builder.texture("layer2", overlay)
                }
            }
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

    /** Mekanism 名前空間のリソースロケーションを生成するヘルパー */
    private fun mekLoc(path: String): ResourceLocation = ResourceLocation("mekanism", path)

    /** 外部Modテクスチャ・未配置テクスチャ参照時に ExistingFileHelper の検証エラーを防ぐ */
    private fun trackClientTexture(texture: ResourceLocation) {
        existingFileHelper.trackGenerated(
            texture,
            PackType.CLIENT_RESOURCES,
            ".png",
            "textures"
        )
    }

    /** 鉱石リソース系アイテムのベース／オーバーレイテクスチャ指定 */
    private data class OreItemTextureSpec(
        val baseTexture: ResourceLocation,
        val overlayTexture: ResourceLocation? = null
    )
}