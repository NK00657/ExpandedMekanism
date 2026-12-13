package io.github.nk00657.expandedmekanism.mixin;

import io.github.nk00657.expandedmekanism.mixinimpl.IPrcGasUpgradeTile;
import java.util.function.BooleanSupplier;
import mekanism.api.Upgrade;
import mekanism.api.chemical.gas.GasStack;
import mekanism.api.recipes.PressurizedReactionRecipe;
import mekanism.api.recipes.PressurizedReactionRecipe.PressurizedReactionRecipeOutput;
import mekanism.api.recipes.cache.CachedRecipe.OperationTracker;
import mekanism.api.recipes.cache.PressurizedReactionCachedRecipe;
import mekanism.api.recipes.ingredients.InputIngredient;
import mekanism.api.recipes.inputs.IInputHandler;
import mekanism.api.recipes.outputs.IOutputHandler;
import mekanism.common.config.MekanismConfig;
import mekanism.common.tile.machine.TileEntityPressurizedReactionChamber;
import mekanism.common.util.MekanismUtils;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.fluids.FluidStack;
import org.jetbrains.annotations.NotNull;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * {@link TileEntityPressurizedReactionChamber} にガスアップグレード（{@link Upgrade#GAS}）による
 * ガス消費量軽減（およびスピードアップグレードとの標準的な相互作用）を適用する Mixin。
 * <p>
 * PRC は毎 tick の定常消費ではなくレシピ完了時に一括でガスを消費するため、
 * Mekanism 標準の化学機械における「1レシピあたりの総ガス消費倍率」すなわち
 * {@code maxUpgradeMultiplier ^ (fractionSpeed - fractionGas)}（{@link MekanismUtils#getBaseUsage} と同式）
 * を用いて、レシピ検索判定および {@link PressurizedReactionCachedRecipe} の消費量をスケーリングする。
 */
@Mixin(value = TileEntityPressurizedReactionChamber.class, remap = false)
public abstract class MixinTileEntityPressurizedReactionChamber implements IPrcGasUpgradeTile {

    @Shadow
    @Final
    private IInputHandler<@NotNull ItemStack> itemInputHandler;

    @Shadow
    @Final
    private IInputHandler<@NotNull FluidStack> fluidInputHandler;

    @Shadow
    @Final
    private IInputHandler<@NotNull GasStack> gasInputHandler;

    /**
     * 1レシピ完了あたりのガス消費倍率。
     * <p>
     * 初期値はアップグレード未装着状態の {@code 1.0}。
     */
    @Unique
    private double expandedmekanism$gasUsageMultiplier = 1.0D;

    /**
     * アップグレード再計算時に呼ばれ、ガス消費倍率を即時更新する。
     */
    @Override
    public void expandedmekanism$onUpgradeRecalculated(Upgrade upgrade) {
        if (upgrade == Upgrade.GAS || upgrade == Upgrade.SPEED) {
            TileEntityPressurizedReactionChamber self = (TileEntityPressurizedReactionChamber) (Object) this;
            if (self.supportsUpgrades() && self.supportsUpgrade(Upgrade.GAS)) {
                // 化学溶解室・化学注入室等の1レシピあたり期待総消費量と一致させる:
                // getGasPerTickMeanMultiplier (2*speed - gas) * ticksMultiplier (-speed) = speed - gas
                double speedFraction = MekanismUtils.fractionUpgrades(self, Upgrade.SPEED);
                double gasFraction = MekanismUtils.fractionUpgrades(self, Upgrade.GAS);
                expandedmekanism$gasUsageMultiplier = Math.pow(MekanismConfig.general.maxUpgradeMultiplier.get(), speedFraction - gasFraction);
            } else {
                expandedmekanism$gasUsageMultiplier = 1.0D;
            }
        }
    }

    /**
     * 元のガス消費量に現在のアップグレード倍率を掛けた実際の消費量（mB）を算出する。
     *
     * @param baseAmount レシピ定義上のガス要求量
     * @return アップグレード反映後のガス消費量（0消費による無限クラフト防止のため最小 1 mB）
     */
    @Unique
    private long expandedmekanism$getScaledGasUsage(long baseAmount) {
        if (baseAmount <= 0L) {
            return 0L;
        }
        if (expandedmekanism$gasUsageMultiplier == 1.0D) {
            return baseAmount;
        }
        TileEntityPressurizedReactionChamber self = (TileEntityPressurizedReactionChamber) (Object) this;
        long scaled;
        if (baseAmount <= Integer.MAX_VALUE) {
            // int 範囲内であれば Mekanism 標準の getBaseUsage を直接利用して丸め規則を完全一致させる
            scaled = MekanismUtils.getBaseUsage(self, (int) baseAmount);
        } else {
            scaled = Math.round(baseAmount * expandedmekanism$gasUsageMultiplier);
        }
        // 最小 1 mB を保証することで GasStack.isEmpty() 回避と 0 mB 無限生産を防ぐ
        return Math.max(1L, scaled);
    }

    /**
     * レシピ検索時に入力タンク内のガス量が「アップグレード反映後の要求量」を満たしているかで判定を行う。
     * <p>
     * これにより、ガスアップグレードで消費量が軽減されている場合に、元のレシピ要求量未満でも
     * 軽減後要求量以上のガスがタンクにあればレシピが正常に開始されるようになる。
     */
    @Inject(method = "getRecipe(I)Lmekanism/api/recipes/PressurizedReactionRecipe;", at = @At("HEAD"), cancellable = true)
    private void expandedmekanism$getRecipeWithScaledGas(int cacheIndex, CallbackInfoReturnable<PressurizedReactionRecipe> cir) {
        if (expandedmekanism$gasUsageMultiplier == 1.0D) {
            // 倍率が等倍のときはバニラの高速キャッシュ検索をそのまま使用
            return;
        }

        ItemStack item = itemInputHandler.getInput();
        FluidStack fluid = fluidInputHandler.getInput();
        GasStack gas = gasInputHandler.getInput();
        if (item.isEmpty() || fluid.isEmpty() || gas.isEmpty()) {
            cir.setReturnValue(null);
            return;
        }

        TileEntityPressurizedReactionChamber self = (TileEntityPressurizedReactionChamber) (Object) this;
        // まず十分なガス量があるものと仮定して Mekanism の TripleInputRecipeCache から高速に候補を取得する
        // （Long.MAX_VALUE / 2 はあらゆるレシピのガス要求量を満たしつつオーバーフローを避ける十分な大値）
        PressurizedReactionRecipe candidate = self.findFirstRecipe(item, fluid, new GasStack(gas, Long.MAX_VALUE / 2L));
        if (candidate == null) {
            cir.setReturnValue(null);
            return;
        }

        long baseNeeded = candidate.getInputGas().getNeededAmount(gas);
        if (baseNeeded > 0L && gas.getAmount() >= expandedmekanism$getScaledGasUsage(baseNeeded)) {
            cir.setReturnValue(candidate);
            return;
        }

        // 万一、同じアイテム・流体・ガス種でガス要求量がより少ない別レシピが存在する場合に備えて全レシピを走査する
        Level world = self.getHandlerWorld();
        if (world != null) {
            for (PressurizedReactionRecipe recipe : self.getRecipeType().getRecipes(world)) {
                if (recipe.getInputSolid().test(item) && recipe.getInputFluid().test(fluid) && recipe.getInputGas().testType(gas)) {
                    long needed = recipe.getInputGas().getNeededAmount(gas);
                    if (needed > 0L && gas.getAmount() >= expandedmekanism$getScaledGasUsage(needed)) {
                        cir.setReturnValue(recipe);
                        return;
                    }
                }
            }
        }

        cir.setReturnValue(null);
    }

    /**
     * {@link PressurizedReactionCachedRecipe} 生成時に渡されるガス入力ハンドラをラップし、
     * レシピ進行可否チェック・必要量判定・完了時ガス消費にアップグレード倍率を反映する。
     */
    @Redirect(
        method = "createNewCachedRecipe(Lmekanism/api/recipes/PressurizedReactionRecipe;I)Lmekanism/api/recipes/cache/CachedRecipe;",
        at = @At(
            value = "NEW",
            target = "(Lmekanism/api/recipes/PressurizedReactionRecipe;Ljava/util/function/BooleanSupplier;Lmekanism/api/recipes/inputs/IInputHandler;Lmekanism/api/recipes/inputs/IInputHandler;Lmekanism/api/recipes/inputs/IInputHandler;Lmekanism/api/recipes/outputs/IOutputHandler;)Lmekanism/api/recipes/cache/PressurizedReactionCachedRecipe;"
        )
    )
    private PressurizedReactionCachedRecipe expandedmekanism$wrapGasInputHandler(
        PressurizedReactionRecipe recipe,
        BooleanSupplier recheckAllErrors,
        IInputHandler<@NotNull ItemStack> itemHandler,
        IInputHandler<@NotNull FluidStack> fluidHandler,
        IInputHandler<@NotNull GasStack> originalGasHandler,
        IOutputHandler<@NotNull PressurizedReactionRecipeOutput> outHandler
    ) {
        IInputHandler<@NotNull GasStack> scaledGasHandler = new IInputHandler<>() {
            @Override
            public @NotNull GasStack getInput() {
                // PressurizedReactionCachedRecipe#isInputValid() から呼ばれる際、
                // recipe.test(item, fluid, gas) が元のレシピ量と比較する仕様を吸収する
                GasStack actual = originalGasHandler.getInput();
                if (actual.isEmpty()) {
                    return GasStack.EMPTY;
                }
                long baseNeeded = recipe.getInputGas().getNeededAmount(actual);
                if (baseNeeded <= 0L) {
                    return actual;
                }
                long scaledNeeded = expandedmekanism$getScaledGasUsage(baseNeeded);
                if (actual.getAmount() >= scaledNeeded) {
                    // 軽減後必要量を満たしているが元の必要量未満の場合、test() を通過させるため元の必要量で返す
                    return actual.getAmount() < baseNeeded ? new GasStack(actual, baseNeeded) : actual;
                }
                // 増加後必要量に満たないが元の必要量以上ある場合は test() を確実に失敗させる
                if (actual.getAmount() >= baseNeeded) {
                    return baseNeeded > 1L ? new GasStack(actual, baseNeeded - 1L) : GasStack.EMPTY;
                }
                return actual;
            }

            @Override
            public @NotNull GasStack getRecipeInput(@NotNull InputIngredient<@NotNull GasStack> recipeIngredient) {
                GasStack actual = originalGasHandler.getInput();
                if (actual.isEmpty()) {
                    return GasStack.EMPTY;
                }
                long baseNeeded = recipeIngredient.getNeededAmount(actual);
                if (baseNeeded <= 0L) {
                    return GasStack.EMPTY;
                }
                long scaledNeeded = expandedmekanism$getScaledGasUsage(baseNeeded);
                if (actual.getAmount() < scaledNeeded) {
                    return GasStack.EMPTY;
                }
                // スケーリングされた必要量を返すことで、以降の calculateOperationsCanSupport と use がこの量で動作する
                return new GasStack(actual, scaledNeeded);
            }

            @Override
            public void use(@NotNull GasStack recipeInput, int operations) {
                originalGasHandler.use(recipeInput, operations);
            }

            @Override
            public void calculateOperationsCanSupport(@NotNull OperationTracker tracker, @NotNull GasStack recipeInput, int usageMultiplier) {
                originalGasHandler.calculateOperationsCanSupport(tracker, recipeInput, usageMultiplier);
            }
        };

        return new PressurizedReactionCachedRecipe(recipe, recheckAllErrors, itemHandler, fluidHandler, scaledGasHandler, outHandler);
    }
}
