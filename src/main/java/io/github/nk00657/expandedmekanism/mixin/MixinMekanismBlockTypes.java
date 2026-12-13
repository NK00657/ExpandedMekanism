package io.github.nk00657.expandedmekanism.mixin;

import java.util.EnumSet;
import mekanism.api.Upgrade;
import mekanism.common.block.attribute.AttributeUpgradeSupport;
import mekanism.common.registries.MekanismBlockTypes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * {@link MekanismBlockTypes#PRESSURIZED_REACTION_CHAMBER} に {@link Upgrade#GAS} のサポートを追加する Mixin。
 * <p>
 * デフォルトの {@link mekanism.common.content.blocktype.Machine} では SPEED / ENERGY / MUFFLING のみが
 * 登録されているため、クラス初期化完了時点で AttributeUpgradeSupport を拡張して
 * アップグレードスロットへの挿入および GUI 表示を有効化する。
 */
@Mixin(value = MekanismBlockTypes.class, remap = false)
public abstract class MixinMekanismBlockTypes {

    /**
     * {@link MekanismBlockTypes} の静的初期化完了直後に PRC へガスアップグレード対応を付与する。
     */
    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void expandedmekanism$addGasUpgradeToPrc(CallbackInfo ci) {
        AttributeUpgradeSupport upgradeSupport = MekanismBlockTypes.PRESSURIZED_REACTION_CHAMBER.get(AttributeUpgradeSupport.class);
        if (upgradeSupport != null) {
            // 既存セットが不変集合である場合にも備えて新しい EnumSet を複製し、Upgrade.GAS を追加して上書き登録する
            EnumSet<Upgrade> upgraded = EnumSet.copyOf(upgradeSupport.supportedUpgrades());
            upgraded.add(Upgrade.GAS);
            MekanismBlockTypes.PRESSURIZED_REACTION_CHAMBER.add(new AttributeUpgradeSupport(upgraded));
        }
    }
}
