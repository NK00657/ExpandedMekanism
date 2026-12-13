package io.github.nk00657.expandedmekanism.common.resource

import net.minecraft.resources.ResourceLocation
import net.minecraft.tags.BlockTags
import net.minecraft.tags.ItemTags
import net.minecraft.tags.TagKey
import net.minecraft.world.item.Item
import net.minecraft.world.level.block.Block

/**
 * V2素材基盤となる新鉱石5種（チタン・ニッケル・マグネシウム・ネオジム・タングステン）の
 * 登録・DataGen・ワールド生成パラメータを一元管理するEnum。
 *
 * @property registryName レジストリID・タグ名に使われる小文字スネークケース名
 * @property jaName 日本語表示名
 * @property enName 英語表示名
 * @property tint スラリーや素材色のRGB 24bitティント値
 * @property minY ワールド生成の最小Y座標
 * @property maxY ワールド生成の最大Y座標
 * @property veinSize 1鉱脈あたりの最大ブロック数
 * @property veinsPerChunk 1チャンクあたりの生成試行回数
 * @property needsDiamond 採掘にダイヤモンド以上（true）または鉄以上（false）のツールが必要か
 * @property allowDirectSmelting かまど・溶鉱炉でのインゴット直接精錬を許可するか（チタンのみクロール法のためfalse）
 */
enum class OreResource(
    val registryName: String,
    val jaName: String,
    val enName: String,
    val tint: Int,
    val minY: Int,
    val maxY: Int,
    val veinSize: Int,
    val veinsPerChunk: Int,
    val needsDiamond: Boolean,
    val allowDirectSmelting: Boolean
) {
    // チタン：深層〜浅層に分布。クロール法＋真空アーク溶解が必要なため直接精錬禁止
    TITANIUM(
        registryName = "titanium",
        jaName = "チタン",
        enName = "Titanium",
        tint = 0xB0C4DE,
        minY = -48,
        maxY = 24,
        veinSize = 5,
        veinsPerChunk = 4,
        needsDiamond = true,
        allowDirectSmelting = false
    ),

    // ニッケル：中層〜深層に分布。鉄ツール採掘・直接精錬可
    NICKEL(
        registryName = "nickel",
        jaName = "ニッケル",
        enName = "Nickel",
        tint = 0xC8D0B8,
        minY = -16,
        maxY = 48,
        veinSize = 7,
        veinsPerChunk = 6,
        needsDiamond = false,
        allowDirectSmelting = true
    ),

    // マグネシウム：浅層中心に広く分布。クロール法の還元剤にも使用
    MAGNESIUM(
        registryName = "magnesium",
        jaName = "マグネシウム",
        enName = "Magnesium",
        tint = 0xE6E6FA,
        minY = 0,
        maxY = 64,
        veinSize = 8,
        veinsPerChunk = 7,
        needsDiamond = false,
        allowDirectSmelting = true
    ),

    // ネオジム：深層に少量分布。ダイヤツール必須
    NEODYMIUM(
        registryName = "neodymium",
        jaName = "ネオジム",
        enName = "Neodymium",
        tint = 0x9A8FB8,
        minY = -56,
        maxY = 8,
        veinSize = 4,
        veinsPerChunk = 3,
        needsDiamond = true,
        allowDirectSmelting = true
    ),

    // タングステン：最深層に少量分布。ダイヤツール必須
    TUNGSTEN(
        registryName = "tungsten",
        jaName = "タングステン",
        enName = "Tungsten",
        tint = 0x586068,
        minY = -64,
        maxY = 0,
        veinSize = 4,
        veinsPerChunk = 3,
        needsDiamond = true,
        allowDirectSmelting = true
    );

    // --- Forge 共通ブロックタグ ---
    // Enum 定数初期化時は companion object が未初期化のため、ファイルレベルのヘルパー関数経由で生成する
    val oreBlockTag: TagKey<Block> = createBlockTag("forge", "ores/$registryName")
    val rawStorageBlockTagBlock: TagKey<Block> = createBlockTag("forge", "storage_blocks/raw_$registryName")
    val storageBlockTagBlock: TagKey<Block> = createBlockTag("forge", "storage_blocks/$registryName")

    // --- Forge 共通アイテムタグ ---
    // SlurryBuilder.ore(TagKey<Item>) に渡す鉱石アイテムタグ
    val oreTag: TagKey<Item> = createItemTag("forge", "ores/$registryName")
    val rawMaterialTag: TagKey<Item> = createItemTag("forge", "raw_materials/$registryName")
    val ingotTag: TagKey<Item> = createItemTag("forge", "ingots/$registryName")
    val nuggetTag: TagKey<Item> = createItemTag("forge", "nuggets/$registryName")
    val dustTag: TagKey<Item> = createItemTag("forge", "dusts/$registryName")
    val rawStorageBlockTag: TagKey<Item> = createItemTag("forge", "storage_blocks/raw_$registryName")
    val storageBlockTag: TagKey<Item> = createItemTag("forge", "storage_blocks/$registryName")

    // --- Mekanism 5倍化中間素材アイテムタグ ---
    val dirtyDustTag: TagKey<Item> = createItemTag("mekanism", "dirty_dusts/$registryName")
    val clumpTag: TagKey<Item> = createItemTag("mekanism", "clumps/$registryName")
    val shardTag: TagKey<Item> = createItemTag("mekanism", "shards/$registryName")
    val crystalTag: TagKey<Item> = createItemTag("mekanism", "crystals/$registryName")
}

@Suppress("DEPRECATION")
private fun createBlockTag(namespace: String, path: String): TagKey<Block> =
    BlockTags.create(ResourceLocation(namespace, path))

@Suppress("DEPRECATION")
private fun createItemTag(namespace: String, path: String): TagKey<Item> =
    ItemTags.create(ResourceLocation(namespace, path))
