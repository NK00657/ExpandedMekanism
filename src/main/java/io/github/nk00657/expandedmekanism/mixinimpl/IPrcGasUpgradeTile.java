package io.github.nk00657.expandedmekanism.mixinimpl;

import mekanism.api.Upgrade;

/**
 * {@link mekanism.common.tile.machine.TileEntityPressurizedReactionChamber} の Mixin 実装と
 * 親クラスの {@code recalculateUpgrades} フックを安全に連携させるためのブリッジインターフェース。
 * <p>
 * Mixin パッケージ外に配置することで、Mixin クラスローダーのパッケージ制限を回避する。
 */
public interface IPrcGasUpgradeTile {

    /**
     * アップグレード構成（特に {@link Upgrade#GAS} / {@link Upgrade#SPEED}）が再計算された際に呼び出され、
     * PRC 内部にキャッシュしているガス消費倍率を即時更新する。
     *
     * @param upgrade 再計算対象となったアップグレード種別
     */
    void expandedmekanism$onUpgradeRecalculated(Upgrade upgrade);
}
