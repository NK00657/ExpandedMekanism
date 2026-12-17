package io.github.nk00657.expandedmekanism.mixin;

import io.github.nk00657.expandedmekanism.common.tile.component.UnstableGasHandler;
import java.util.Collections;
import mekanism.api.chemical.IChemicalTank;
import mekanism.api.chemical.gas.IGasTank;
import mekanism.common.tier.ChemicalTankTier;
import mekanism.common.tile.TileEntityChemicalTank;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Mekanism 標準のケミカルタンク（{@link TileEntityChemicalTank}）のサーバーTick処理へフックし、
 * 内部に貯蔵された不安定ガスを貯蔵率に応じて毎Tick減衰・消滅させる Mixin。
 * <p>
 * Mekanism 側のクラスであるため {@code remap = false} を指定する。
 */
@Mixin(value = TileEntityChemicalTank.class, remap = false)
public abstract class ChemicalTankDecayMixin {

    /**
     * {@link TileEntityChemicalTank#onUpdateServer()} の末尾（スロット搬入出・ダンプ処理の完了後）に注入し、
     * ケミカルタンクの {@code gasTank} に対して {@link UnstableGasHandler#tickDecay} を実行する。
     * <p>
     * ケミカルタンクは1スロット構造で専用廃ガスタンクを持たないため、
     * {@code decayByproductTank} に {@code null} を渡して塩化水素等の副産物への置換は行わず、
     * 純粋な貯蔵率に応じた消滅（減衰）のみを適用する。
     */
    @Inject(method = "onUpdateServer", at = @At("TAIL"))
    private void expandedmekanism$onUpdateServerDecay(CallbackInfo ci) {
        TileEntityChemicalTank self = (TileEntityChemicalTank) (Object) this;

        // クリエイティブティアの無限タンクは減衰・消滅の対象外とする
        if (self.getTier() == ChemicalTankTier.CREATIVE) {
            return;
        }

        // Infusion / Pigment / Slurry 貯蔵時または空のときは早期リターンして不要な処理を回避する
        IGasTank gasTank = self.getGasTank();
        if (gasTank.isEmpty()) {
            return;
        }

        // 専用廃ガスタンクを持たないため decayByproductTank は null とし、副産物への置換を行わず減衰消滅のみ実行する
        UnstableGasHandler.tickDecay(
            self,
            Collections.<IChemicalTank<?, ?>>singletonList(gasTank),
            null
        );
    }
}
