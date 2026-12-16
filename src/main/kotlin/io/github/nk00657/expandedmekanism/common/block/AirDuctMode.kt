package io.github.nk00657.expandedmekanism.common.block

import io.github.nk00657.expandedmekanism.common.ExpandedLang
import mekanism.api.text.EnumColor
import net.minecraft.util.StringRepresentable

/**
 * AirDuctの各面における接続・輸送モードを表す列挙型。
 */
enum class AirDuctMode(
    private val serializedNameStr: String,
    val langEntry: ExpandedLang,
    val color: EnumColor
) : StringRepresentable {
    /** 隣接AirDuct・設備との通常の双方向接続・平準化 */
    NORMAL("normal", ExpandedLang.AIR_DUCT_MODE_NORMAL, EnumColor.GRAY),

    /** 隣接ブロック（機械など）から強制的に空気を吸い出す（減圧・真空引き） */
    PULL("pull", ExpandedLang.AIR_DUCT_MODE_PULL, EnumColor.AQUA),

    /** 隣接ブロック（排気ベントなど）へ強制的に空気を送り出す */
    PUSH("push", ExpandedLang.AIR_DUCT_MODE_PUSH, EnumColor.ORANGE),

    /** 接続・輸送を完全に遮断 */
    NONE("none", ExpandedLang.AIR_DUCT_MODE_NONE, EnumColor.DARK_RED);

    override fun getSerializedName(): String = serializedNameStr

    /**
     * コンフィギュレーター／レンチ操作で次のモードへ循環させる。
     */
    fun next(): AirDuctMode = entries[(ordinal + 1) % entries.size]

    companion object {
        fun byOrdinalOrDefault(ordinal: Int): AirDuctMode {
            return entries.getOrNull(ordinal) ?: NORMAL
        }
    }
}
