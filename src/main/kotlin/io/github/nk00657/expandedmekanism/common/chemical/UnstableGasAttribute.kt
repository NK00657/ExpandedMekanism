package io.github.nk00657.expandedmekanism.common.chemical

import io.github.nk00657.expandedmekanism.common.ExpandedLang
import mekanism.api.chemical.attribute.ChemicalAttribute
import mekanism.api.chemical.gas.Gas
import mekanism.api.text.EnumColor
import net.minecraft.network.chat.Component
import java.util.Locale
import java.util.function.Supplier

/**
 * タンク内に溜め込むほど毎Tick減衰・分解する「不安定ガス」の属性定義。
 * NBTによる個体寿命管理を行わず、ガス種別ごとの静的パラメータとして振る舞いを定義することで、
 * AE2/RS倉庫のスタック割れやNBT汚染を防ぎつつ、バッファ貯蔵へのペナルティを実現する。
 *
 * @property baseDecayRate 基本減衰確率／Tickあたりの基準減衰係数（> 0.0、満タン時の減衰率基準）
 * @property byproductGas 減衰・分解時に副生する廃ガスの遅延供給元（不要な場合は null）
 * @property heatPerDecay 減衰 1 mB あたりに発生する廃熱量（不要な場合は 0.0）
 * @property byproductRatio 減衰したガス 1 mB あたりに生成される副生ガスの比率（0.0〜1.0、デフォルト 1.0）
 */
class UnstableGasAttribute(
    val baseDecayRate: Double,
    val byproductGas: Supplier<Gas>? = null,
    val heatPerDecay: Double = 0.0,
    val byproductRatio: Double = 1.0
) : ChemicalAttribute() {

    init {
        // 無効な係数・負の熱量・範囲外の生成比率が登録時に紛れ込むのを防ぐ
        require(baseDecayRate > 0.0 && baseDecayRate.isFinite()) {
            "UnstableGasAttribute baseDecayRate must be positive and finite: $baseDecayRate"
        }
        require(heatPerDecay >= 0.0 && heatPerDecay.isFinite()) {
            "UnstableGasAttribute heatPerDecay must be non-negative and finite: $heatPerDecay"
        }
        require(byproductRatio in 0.0..1.0 && byproductRatio.isFinite()) {
            "UnstableGasAttribute byproductRatio must be within [0.0, 1.0]: $byproductRatio"
        }
    }

    /**
     * ガス入りアイテム・GUIタンク・JEI等のツールチップへ不安定属性の警告情報を追記する。
     */
    override fun addTooltipText(list: MutableList<Component>): MutableList<Component> {
        super.addTooltipText(list)

        // 100.0: 小数の基準減衰係数をパーセント表記へ変換する倍率
        val percentText = String.format(Locale.ROOT, "%.2f%%", baseDecayRate * 100.0)
        list.add(
            ExpandedLang.CHEMICAL_ATTRIBUTE_UNSTABLE.translateColored(
                EnumColor.YELLOW,
                percentText
            )
        )

        // 副生ガスが設定されている場合はレジストリ解決後の名称を表示（初期化前の参照失敗は安全に無視）
        val resolvedByproduct = runCatching { byproductGas?.get() }.getOrNull()
        if (resolvedByproduct != null && !resolvedByproduct.isEmptyType) {
            list.add(
                ExpandedLang.CHEMICAL_ATTRIBUTE_UNSTABLE_BYPRODUCT.translateColored(
                    EnumColor.GRAY,
                    resolvedByproduct.textComponent
                )
            )
        }

        // 廃熱が発生する場合は 1 mB あたりの発熱量を表示
        if (heatPerDecay > 0.0) {
            val heatText = String.format(Locale.ROOT, "%.1f J/mB", heatPerDecay)
            list.add(
                ExpandedLang.CHEMICAL_ATTRIBUTE_UNSTABLE_HEAT.translateColored(
                    EnumColor.ORANGE,
                    heatText
                )
            )
        }

        return list
    }
}
