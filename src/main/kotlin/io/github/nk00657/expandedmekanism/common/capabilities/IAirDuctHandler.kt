package io.github.nk00657.expandedmekanism.common.capabilities

import mekanism.api.Action
import net.minecraft.core.Direction

/**
 * 空気輸送専用ダクト（AirDuct）および減圧対象機械・排気ベントが実装するCapabilityインターフェース。
 * Mekanism標準のIGasHandlerとは分離されており、汎用パイプからの接続・抜き取りを物理的に遮断する。
 */
interface IAirDuctHandler {
    /**
     * 現在保持している空気量（mB）を返す。
     */
    fun getAirStored(): Long

    /**
     * 保持可能な最大空気容量（mB）を返す。
     */
    fun getAirCapacity(): Long

    /**
     * 指定量の空気を挿入し、実際に受け入れた量（またはシミュレーション上の受け入れ可能量）を返す。
     */
    fun insertAir(amount: Long, action: Action): Long

    /**
     * 指定量の空気を抽出し、実際に抽出した量（またはシミュレーション上の抽出可能量）を返す。
     */
    fun extractAir(amount: Long, action: Action): Long

    /**
     * 指定された面へAirDuctが物理的に接続可能かどうかを返す。
     */
    fun canConnectAirDuct(side: Direction): Boolean
}
