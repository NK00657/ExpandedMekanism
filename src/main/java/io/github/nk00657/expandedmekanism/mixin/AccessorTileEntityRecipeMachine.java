package io.github.nk00657.expandedmekanism.mixin;

import mekanism.common.recipe.lookup.monitor.RecipeCacheLookupMonitor;
import mekanism.common.tile.prefab.TileEntityRecipeMachine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * {@link TileEntityRecipeMachine} が保持するレシピキャッシュ監視コンポーネントへアクセスするための Accessor。
 * <p>
 * アップグレード枚数の変更時に「レシピなし」キャッシュフラグを解除し、
 * タンク内のガス残量が変更されなくても即座にレシピ再検索を行えるようにする目的で使用する。
 */
@Mixin(value = TileEntityRecipeMachine.class, remap = false)
public interface AccessorTileEntityRecipeMachine {

    /**
     * レシピキャッシュ監視モニターを取得する。
     */
    @Accessor("recipeCacheLookupMonitor")
    RecipeCacheLookupMonitor<?> expandedmekanism$getRecipeCacheLookupMonitor();
}
