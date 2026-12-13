package io.github.nk00657.expandedmekanism.mixin;

import io.github.nk00657.expandedmekanism.mixinimpl.IPrcGasUpgradeTile;
import mekanism.api.Upgrade;
import mekanism.common.recipe.lookup.monitor.RecipeCacheLookupMonitor;
import mekanism.common.tile.prefab.TileEntityProgressMachine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * {@link TileEntityProgressMachine#recalculateUpgrades(Upgrade)} をフックし、
 * PRC（加圧反応室）のガス消費倍率の再計算とレシピキャッシュの再評価をトリガーする Mixin。
 * <p>
 * {@code TileEntityPressurizedReactionChamber} 自体は {@code recalculateUpgrades} をオーバーライドしていないため、
 * 宣言元である親クラスへ {@code @Inject} することで他 Mod との Mixin 競合を防ぐ。
 */
@Mixin(value = TileEntityProgressMachine.class, remap = false)
public abstract class MixinTileEntityProgressMachine {

    /**
     * アップグレード再計算完了後に、対象タイルが {@link IPrcGasUpgradeTile} であれば
     * ガス消費倍率の更新およびレシピキャッシュの即時再検索通知を行う。
     */
    @Inject(method = "recalculateUpgrades", at = @At("TAIL"))
    private void expandedmekanism$onRecalculateUpgrades(Upgrade upgrade, CallbackInfo ci) {
        if ((Object) this instanceof IPrcGasUpgradeTile prc) {
            prc.expandedmekanism$onUpgradeRecalculated(upgrade);
            if (upgrade == Upgrade.GAS || upgrade == Upgrade.SPEED) {
                RecipeCacheLookupMonitor<?> monitor = ((AccessorTileEntityRecipeMachine) this).expandedmekanism$getRecipeCacheLookupMonitor();
                if (monitor != null) {
                    // ガスアップグレードの抜き差しによって必要ガス量が変化した場合に即座にレシピを再検索させる
                    monitor.onChange();
                }
            }
        }
    }
}
