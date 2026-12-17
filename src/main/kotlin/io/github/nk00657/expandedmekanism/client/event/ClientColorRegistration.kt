package io.github.nk00657.expandedmekanism.client.event

import io.github.nk00657.expandedmekanism.ExpandedMekanism
import io.github.nk00657.expandedmekanism.common.resource.OreResource
import io.github.nk00657.expandedmekanism.registry.ModBlocks
import io.github.nk00657.expandedmekanism.registry.ModItems
import net.minecraft.client.color.block.BlockColor
import net.minecraft.client.color.item.ItemColor
import net.minecraftforge.api.distmarker.Dist
import net.minecraftforge.client.event.RegisterColorHandlersEvent
import net.minecraftforge.eventbus.api.SubscribeEvent
import net.minecraftforge.fml.common.Mod

/**
 * 新鉱石5種（OreResource）に関連する全アイテム（8種×5）と全ブロック／BlockItem（4種×5）に対し、
 * OreResource.tint に基づくクライアント側カラーティントを登録するイベントハンドラ。
 */
@Mod.EventBusSubscriber(modid = ExpandedMekanism.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = [Dist.CLIENT])
object ClientColorRegistration {

    // 0xFFFFFF はティント無し（白＝乗算しても元色を保持）を表す標準値
    private const val NO_TINT = -1

    // 24bit RGB (0x00RRGGBB) に不透明Alpha (0xFF000000) を付与するマスク
    private const val ALPHA_OPAQUE_MASK = 0xFF000000.toInt()

    // 0xC86B42: ボーキサイト鉱石特有の酸化鉄を含む赤褐色ティント(RGB)
    private const val BAUXITE_TINT = 0xC86B42

    /**
     * アイテムおよび BlockItem 用のカラーハンドラを登録する。
     */
    @SubscribeEvent
    fun registerItemColorHandlers(event: RegisterColorHandlersEvent.Item) {
        // 鉱石リソース系8アイテムすべてのマップ（Mekanism本家方式の layer1 に合わせて tintIndex == 1 のみ着色）
        val oreItemMaps = listOf(
            ModItems.RAW_ORES,
            ModItems.INGOTS,
            ModItems.NUGGETS,
            ModItems.DUSTS,
            ModItems.DIRTY_DUSTS,
            ModItems.CLUMPS,
            ModItems.SHARDS,
            ModItems.CRYSTALS
        )

        OreResource.entries.forEach { resource ->
            // OreResource.tint は24bit RGB値のため、ARGB32前提の描画系でも透過しないようAlphaを0xFFで補完する
            val argbTint = ALPHA_OPAQUE_MASK or resource.tint

            // layer0=empty, layer1=グレースケール本体, layer2=overlay の構成のため layer1 のみ着色する
            val layer1ItemColor = ItemColor { _, tintIndex ->
                if (tintIndex == 1) argbTint else NO_TINT
            }

            oreItemMaps.forEach { itemMap ->
                event.register(layer1ItemColor, itemMap.getValue(resource).get())
            }

            // 鉱石ブロックの BlockItem は石ベース（tintindexなし）を塗らず鉱脈オーバーレイ（tintindex=1）のみ着色
            event.register(layer1ItemColor, ModBlocks.ORES.getValue(resource).asItem())
            event.register(layer1ItemColor, ModBlocks.DEEPSLATE_ORES.getValue(resource).asItem())

            // 金属ブロック・原石ブロックの BlockItem は全面ティント（colored_cube: tintindex=0）のため resource.tint を返す
            val fullTintItemColor = ItemColor { _, _ -> argbTint }
            event.register(fullTintItemColor, ModBlocks.STORAGE_BLOCKS.getValue(resource).asItem())
            event.register(fullTintItemColor, ModBlocks.RAW_BLOCKS.getValue(resource).asItem())
        }

        // ADDED: ボーキサイト鉱石（通常・深層岩版）BlockItemの鉱脈オーバーレイ着色
        val bauxiteArgb = ALPHA_OPAQUE_MASK or BAUXITE_TINT
        val bauxiteItemColor = ItemColor { _, tintIndex ->
            if (tintIndex == 1) bauxiteArgb else NO_TINT
        }
        event.register(bauxiteItemColor, ModBlocks.BAUXITE_ORE.asItem())
        event.register(bauxiteItemColor, ModBlocks.DEEPSLATE_BAUXITE_ORE.asItem())
    }

    /**
     * ワールド配置時のブロック用カラーハンドラを登録する。
     */
    @SubscribeEvent
    fun registerBlockColorHandlers(event: RegisterColorHandlersEvent.Block) {
        OreResource.entries.forEach { resource ->
            val argbTint = ALPHA_OPAQUE_MASK or resource.tint

            // 鉱石ブロックは2層目の鉱脈オーバーレイ（tintIndex == 1）のみ着色し、ベースの石／深層岩は着色しない
            val oreOverlayBlockColor = BlockColor { _, _, _, tintIndex ->
                if (tintIndex == 1) argbTint else NO_TINT
            }
            event.register(oreOverlayBlockColor, ModBlocks.ORES.getValue(resource).block)
            event.register(oreOverlayBlockColor, ModBlocks.DEEPSLATE_ORES.getValue(resource).block)

            // 金属ブロック・原石ブロックは全面に resource.tint を適用する
            val fullTintBlockColor = BlockColor { _, _, _, _ -> argbTint }
            event.register(fullTintBlockColor, ModBlocks.STORAGE_BLOCKS.getValue(resource).block)
            event.register(fullTintBlockColor, ModBlocks.RAW_BLOCKS.getValue(resource).block)
        }

        // ADDED: ボーキサイト鉱石（通常・深層岩版）配置ブロックの鉱脈オーバーレイ着色
        val bauxiteArgb = ALPHA_OPAQUE_MASK or BAUXITE_TINT
        val bauxiteBlockColor = BlockColor { _, _, _, tintIndex ->
            if (tintIndex == 1) bauxiteArgb else NO_TINT
        }
        event.register(bauxiteBlockColor, ModBlocks.BAUXITE_ORE.block)
        event.register(bauxiteBlockColor, ModBlocks.DEEPSLATE_BAUXITE_ORE.block)
    }
}
