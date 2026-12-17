package io.github.nk00657.expandedmekanism.dategen

// ADDED: 鉱石ドロップテーブル生成のためOreResourceとModItemsをインポート
import io.github.nk00657.expandedmekanism.common.resource.OreResource
import io.github.nk00657.expandedmekanism.registry.ModBlocks
import io.github.nk00657.expandedmekanism.registry.ModItems
import mekanism.api.NBTConstants
import mekanism.common.block.attribute.Attribute
import mekanism.common.block.attribute.AttributeUpgradeSupport
import mekanism.common.block.attribute.Attributes
import mekanism.common.block.interfaces.IHasTileEntity
import mekanism.common.tile.base.TileEntityMekanism
import mekanism.common.tile.interfaces.ISideConfiguration
import mekanism.common.util.EnumUtils
import net.minecraft.data.loot.BlockLootSubProvider
import net.minecraft.world.flag.FeatureFlags
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.storage.loot.LootPool
import net.minecraft.world.level.storage.loot.LootTable
import net.minecraft.world.level.storage.loot.entries.LootItem
import net.minecraft.world.level.storage.loot.functions.CopyNameFunction
import net.minecraft.world.level.storage.loot.functions.CopyNbtFunction
import net.minecraft.world.level.storage.loot.providers.nbt.ContextNbtProvider
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue

/**
 * 自作ブロックおよびMekanism機械ブロックのルートテーブルを生成するDataGenプロバイダ。
 * サバイバル破壊およびMekanismコンフィギュレーター（レンチ）での解体時に、
 * 機械内部の各種データ（mekData）やカスタム名をアイテムNBTへ保持する。
 */
class ModBlockLootTables : BlockLootSubProvider(emptySet(), FeatureFlags.REGISTRY.allFlags()) {

    /**
     * DataGen検証対象となる本Mod登録済みブロック一覧を返す。
     */
    override fun getKnownBlocks(): Iterable<Block> {
        return ModBlocks.BLOCKS.allBlocks.map { it.block }
    }

    /**
     * 登録済み全ブロックに対してルートテーブルを構築する。
     */
    override fun generate() {
        // ADDED: 新鉱石2種（通常・深層）にはシルクタッチ＆幸運対応の鉱石ドロップテーブルを適用
        val oreRawMap = buildMap<Block, net.minecraft.world.item.Item> {
            OreResource.entries.forEach { resource ->
                val rawItem = ModItems.RAW_ORES.getValue(resource).get()
                put(ModBlocks.ORES.getValue(resource).block, rawItem)
                put(ModBlocks.DEEPSLATE_ORES.getValue(resource).block, rawItem)
            }
            // ADDED: ボーキサイト鉱石（通常・深層岩版）は採掘時にボーキサイトの粉をドロップ（シルクタッチ・幸運対応）
            val bauxiteDust = ModItems.BAUXITE_DUST.get()
            put(ModBlocks.BAUXITE_ORE.block, bauxiteDust)
            put(ModBlocks.DEEPSLATE_BAUXITE_ORE.block, bauxiteDust)
        }

        ModBlocks.BLOCKS.allBlocks.forEach { blockProvider ->
            val block = blockProvider.block
            val rawDrop = oreRawMap[block]
            if (rawDrop != null) {
                add(block, createOreDrop(block, rawDrop))
            } else if (block is IHasTileEntity<*>) {
                // Mekanism機械ブロックはNBT保持用のルートテーブルを構築
                add(block, createMachineLootTable(block))
            } else {
                // TileEntityを持たない通常ブロック（WELL_CASING、原石ブロック、金属ブロック等）は自身をそのままドロップ
                dropSelf(block)
            }
        }
    }

    /**
     * Mekanism機械ブロック用のLootTable.Builderを構築する。
     * BlockMekanism#setPlacedByが参照するmekData配下へ必要なNBTパスをコピーする。
     */
    private fun <B> createMachineLootTable(block: B): LootTable.Builder where B : Block, B : IHasTileEntity<*> {
        val itemBuilder = LootItem.lootTableItem(block)
            // カスタム名（金床などで付けた名前）をBlockEntityからアイテムへコピー
            .apply(CopyNameFunction.copyName(CopyNameFunction.NameSource.BLOCK_ENTITY))

        // BlockEntityのNBTからアイテムのmekData配下へコピーするビルダー
        val nbtBuilder = CopyNbtFunction.copyData(ContextNbtProvider.BLOCK_ENTITY)
        var hasNbtCopy = false

        // セキュリティ設定（オーナーUUID・セキュリティモード）の保持
        if (Attribute.has(block, Attributes.AttributeSecurity::class.java)) {
            nbtBuilder.copy(
                "${NBTConstants.COMPONENT_SECURITY}.${NBTConstants.OWNER_UUID}",
                "${NBTConstants.MEK_DATA}.${NBTConstants.OWNER_UUID}"
            )
            nbtBuilder.copy(
                "${NBTConstants.COMPONENT_SECURITY}.${NBTConstants.SECURITY_MODE}",
                "${NBTConstants.MEK_DATA}.${NBTConstants.SECURITY_MODE}"
            )
            hasNbtCopy = true
        }

        // アップグレードコンポーネント（速度・エネルギー・消音など）の保持
        if (Attribute.has(block, AttributeUpgradeSupport::class.java)) {
            nbtBuilder.copy(
                NBTConstants.COMPONENT_UPGRADE,
                "${NBTConstants.MEK_DATA}.${NBTConstants.COMPONENT_UPGRADE}"
            )
            hasNbtCopy = true
        }

        // レッドストーン制御モードの保持
        if (Attribute.has(block, Attributes.AttributeRedstone::class.java)) {
            nbtBuilder.copy(
                NBTConstants.CONTROL_TYPE,
                "${NBTConstants.MEK_DATA}.${NBTConstants.CONTROL_TYPE}"
            )
            hasNbtCopy = true
        }

        // ダミーTileEntityを生成して、実装インターフェースおよび保持物質種別を判定する
        val dummyTile = block.createDummyBlockEntity()

        // サイドコンフィグ（面ごとの搬出入設定・自動搬出設定）の保持
        if (dummyTile is ISideConfiguration) {
            nbtBuilder.copy(
                NBTConstants.COMPONENT_CONFIG,
                "${NBTConstants.MEK_DATA}.${NBTConstants.COMPONENT_CONFIG}"
            )
            nbtBuilder.copy(
                NBTConstants.COMPONENT_EJECTOR,
                "${NBTConstants.MEK_DATA}.${NBTConstants.COMPONENT_EJECTOR}"
            )
            hasNbtCopy = true
        }

        // Mekanism機械本体の物質コンテナ（エネルギー・液体・ガス・熱など）とインベントリの保持
        if (dummyTile is TileEntityMekanism) {
            for (type in EnumUtils.SUBSTANCES) {
                if (dummyTile.handles(type)) {
                    nbtBuilder.copy(
                        type.containerTag,
                        "${NBTConstants.MEK_DATA}.${type.containerTag}"
                    )
                    hasNbtCopy = true
                }
            }

            if (dummyTile.persistInventory() || Attribute.has(block, Attributes.AttributeInventory::class.java)) {
                nbtBuilder.copy(
                    NBTConstants.ITEMS,
                    "${NBTConstants.MEK_DATA}.${NBTConstants.ITEMS}"
                )
                hasNbtCopy = true
            }
        }

        if (hasNbtCopy) {
            itemBuilder.apply(nbtBuilder)
        }

        // 1.0f: 機械ブロックの確定ドロップ回数（1個）＋爆破耐性条件を付与
        val pool = applyExplosionCondition(
            block,
            LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1.0f))
                .add(itemBuilder)
        )

        return LootTable.lootTable().withPool(pool)
    }
}
