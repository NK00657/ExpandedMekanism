package io.github.nk00657.expandedmekanism.common.tile.component

import io.github.nk00657.expandedmekanism.common.chemical.UnstableGasAttribute
import mekanism.api.Action
import mekanism.api.AutomationType
import mekanism.api.chemical.IChemicalTank
import mekanism.api.chemical.gas.Gas
import mekanism.api.chemical.gas.GasStack
import mekanism.api.chemical.gas.IGasTank
import mekanism.api.heat.IHeatHandler
import mekanism.common.tile.base.TileEntityMekanism
import net.minecraft.util.RandomSource
import kotlin.math.floor

/**
 * 1Tick分の不安定ガス減衰処理による消費・副生・発熱の集計結果。
 *
 * @property totalDecayed 今Tickで減衰・分解した不安定ガスの総量 (mB)
 * @property totalByproductGenerated 廃ガスタンクへ実際に追加された副生ガスの総量 (mB)
 * @property totalHeatGenerated 熱ハンドラへ加算された廃熱の総量 (J)
 */
data class UnstableGasDecayResult(
    val totalDecayed: Long,
    val totalByproductGenerated: Long,
    val totalHeatGenerated: Double
) {
    companion object {
        val EMPTY = UnstableGasDecayResult(0L, 0L, 0.0)
    }
}

/**
 * NBTを一切使用せず、タンク内の貯蔵率に比例して不安定ガスを毎Tick減衰・分解させる汎用コンポーネント。
 * `ExpandedTileEntity` や各機械の `onUpdateServer`（サーバーTick処理）から1行で呼び出せる。
 */
object UnstableGasHandler {

    /**
     * 指定した Mekanism 機械が保持する全ガスタンクを走査し、不安定ガスの減衰処理を実行する。
     *
     * @param tile 対象の機械 TileEntity（`ExpandedTileEntity` や `TileEntityConfigurableMachine` 等）
     * @param wasteGasTank 減衰時の副生ガスを格納する出力用廃ガスタンク（存在しない場合は null）
     * @return 今Tickの減衰・副生・発熱の集計結果
     */
    @JvmStatic
    @JvmOverloads
    fun tickDecay(
        tile: TileEntityMekanism,
        wasteGasTank: IGasTank? = null
    ): UnstableGasDecayResult {
        val currentLevel = tile.level ?: return UnstableGasDecayResult.EMPTY
        // クライアント側での誤呼び出しによる表示用タンクとの不整合を防止
        if (currentLevel.isClientSide) return UnstableGasDecayResult.EMPTY
        if (!tile.canHandleGas()) return UnstableGasDecayResult.EMPTY

        val gasTanks = tile.getGasTanks(null)
        if (gasTanks.isEmpty()) return UnstableGasDecayResult.EMPTY

        return tickDecay(tile, gasTanks, wasteGasTank)
    }

    /**
     * 指定した機械の熱ハンドラ・乱数源を用いて、任意のケミカルタンク群に対して不安定ガスの減衰処理を実行する。
     * 外部パイプ非公開の内部タンクを含めて減衰させたい機械向け。
     *
     * @param tile 乱数源および熱ハンドラ（`IHeatHandler`）の参照元となる機械 TileEntity
     * @param tanks 走査対象となる `IChemicalTank` の一覧
     * @param wasteGasTank 減衰時の副生ガスを格納する出力用廃ガスタンク（存在しない場合は null）
     * @return 今Tickの減衰・副生・発熱の集計結果
     */
    @JvmStatic
    @JvmOverloads
    fun tickDecay(
        tile: TileEntityMekanism,
        tanks: Iterable<IChemicalTank<*, *>>,
        wasteGasTank: IGasTank? = null
    ): UnstableGasDecayResult {
        val currentLevel = tile.level ?: return UnstableGasDecayResult.EMPTY
        if (currentLevel.isClientSide) return UnstableGasDecayResult.EMPTY

        // TileEntityMekanism は ITileHeatHandler (IHeatHandler 継承) のため、熱キャパシタ保持時のみ熱加算対象とする
        val heatHandler: IHeatHandler? = if (tile.canHandleHeat() && tile.heatCapacitorCount > 0) {
            tile
        } else {
            null
        }

        return tickDecay(tanks, currentLevel.random, wasteGasTank, heatHandler)
    }

    /**
     * 任意の `IChemicalTank` 群・乱数源・廃ガスタンク・熱ハンドラに対して直接減衰処理を実行するコア関数。
     * 貯蔵率 `ratio = stored / capacity` の二乗カーブ（`baseDecayRate * ratio^2`）を用いることで、
     * パイプ直結で即座に流れている低貯蔵状態では減衰を極小に抑え、大量貯蔵時ほど急速に分解させる。
     *
     * @param tanks 走査対象のケミカルタンク一覧
     * @param random 確率的端数丸めに使用する乱数源
     * @param wasteGasTank 副生ガスの格納先タンク（不要または未接続の場合は null）
     * @param heatHandler 廃熱の加算先ハンドラ（熱を扱わない場合は null）
     * @return 今Tickの減衰・副生・発熱の集計結果
     */
    @JvmStatic
    @JvmOverloads
    fun tickDecay(
        tanks: Iterable<IChemicalTank<*, *>>,
        random: RandomSource,
        wasteGasTank: IGasTank? = null,
        heatHandler: IHeatHandler? = null
    ): UnstableGasDecayResult {
        var totalDecayed = 0L
        var totalByproduct = 0L
        var totalHeat = 0.0

        for (tank in tanks) {
            val stored = tank.stored
            val capacity = tank.capacity
            if (stored <= 0L || capacity <= 0L) continue

            // IChemicalTank から取り出した中身が Gas であり、かつ不安定ガス属性を持つか判定
            val gas = tank.stack.type as? Gas ?: continue
            if (gas.isEmptyType) continue
            val attribute = gas.get(UnstableGasAttribute::class.java) ?: continue

            // 貯蔵率 ratio (0.0..1.0) の二乗カーブで、低貯蔵時は極小・高貯蔵時は急激な減衰量を算出
            val ratio = (stored.toDouble() / capacity.toDouble()).coerceIn(0.0, 1.0)
            val decayChance = attribute.baseDecayRate * (ratio * ratio)
            val expectedDecay = stored.toDouble() * decayChance

            val requestedDecay = sampleStochasticAmount(expectedDecay, random).coerceIn(0L, stored)
            if (requestedDecay <= 0L) continue

            // 実際にタンクから減算できた量のみを基準に副生ガス・廃熱を発生させる
            val actualDecayed = tank.shrinkStack(requestedDecay, Action.EXECUTE)
            if (actualDecayed <= 0L) continue
            totalDecayed += actualDecayed

            // 副生ガスの追加（同一タンクへの再挿入による不整合や空ガス・0比率を除外）
            val byproduct = attribute.byproductGas?.get()
            if (byproduct != null &&
                !byproduct.isEmptyType &&
                wasteGasTank != null &&
                wasteGasTank !== tank &&
                attribute.byproductRatio > 0.0
            ) {
                val expectedByproduct = actualDecayed.toDouble() * attribute.byproductRatio
                val byproductAmount = sampleStochasticAmount(expectedByproduct, random)
                if (byproductAmount > 0L) {
                    val remainder = wasteGasTank.insert(
                        GasStack(byproduct, byproductAmount),
                        Action.EXECUTE,
                        AutomationType.INTERNAL
                    )
                    // 廃ガスタンクが満杯で入りきらなかった余剰分は大気散逸扱いとして減衰自体は止めない
                    totalByproduct += (byproductAmount - remainder.amount).coerceAtLeast(0L)
                }
            }

            // 廃熱の加算
            if (attribute.heatPerDecay > 0.0 && heatHandler != null) {
                val heatGenerated = actualDecayed.toDouble() * attribute.heatPerDecay
                if (heatGenerated > 0.0) {
                    heatHandler.handleHeat(heatGenerated)
                    totalHeat += heatGenerated
                }
            }
        }

        return if (totalDecayed == 0L) {
            UnstableGasDecayResult.EMPTY
        } else {
            UnstableGasDecayResult(totalDecayed, totalByproduct, totalHeat)
        }
    }

    /**
     * 小数を含む期待量（例: 0.02 mB や 2.4 mB）を、整数部＋小数部の確率的切り上げで mB 整数値へ変換する。
     * 少量貯蔵時でも期待値通りの確率減衰を実現し、整数丸めによる「永遠に減衰しない」現象を防ぐ。
     */
    private fun sampleStochasticAmount(expectedAmount: Double, random: RandomSource): Long {
        if (expectedAmount <= 0.0 || !expectedAmount.isFinite()) return 0L
        val whole = floor(expectedAmount).toLong()
        val fractional = expectedAmount - whole
        val extra = if (fractional > 0.0 && random.nextDouble() < fractional) 1L else 0L
        return whole + extra
    }
}
