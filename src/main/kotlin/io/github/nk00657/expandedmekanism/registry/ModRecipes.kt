package io.github.nk00657.expandedmekanism.registry

import io.github.nk00657.expandedmekanism.ExpandedMekanism
// ADDED: 蒸留塔レシピの登録のためDistillationRecipeをインポート
import io.github.nk00657.expandedmekanism.common.recipe.DistillationRecipe
// ADDED: 重合反応槽レシピの登録のためPolymerizingRecipeをインポート
import io.github.nk00657.expandedmekanism.common.recipe.PolymerizingRecipe
import io.github.nk00657.expandedmekanism.common.recipe.ThermalCrackingRecipe
import net.minecraft.world.item.crafting.RecipeSerializer
import net.minecraft.world.item.crafting.RecipeType
import net.minecraftforge.eventbus.api.IEventBus
import net.minecraftforge.registries.DeferredRegister
import net.minecraftforge.registries.ForgeRegistries
import net.minecraftforge.registries.RegistryObject

object ModRecipes {
    val RECIPE_TYPES: DeferredRegister<RecipeType<*>> =
        DeferredRegister.create(ForgeRegistries.RECIPE_TYPES, ExpandedMekanism.MOD_ID)

    val RECIPE_SERIALIZERS: DeferredRegister<RecipeSerializer<*>> =
        DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, ExpandedMekanism.MOD_ID)

    val THERMAL_CRACKING_TYPE: RegistryObject<RecipeType<ThermalCrackingRecipe>> =
        RECIPE_TYPES.register("thermal_cracking") {
            object : RecipeType<ThermalCrackingRecipe> {
                override fun toString(): String = "${ExpandedMekanism.MOD_ID}:thermal_cracking"
            }
        }

    val THERMAL_CRACKING_SERIALIZER: RegistryObject<RecipeSerializer<ThermalCrackingRecipe>> =
        RECIPE_SERIALIZERS.register("thermal_cracking") { ThermalCrackingRecipe.Serializer }

    // ADDED: 蒸留塔（Distillation Controller）用のRecipeTypeとRecipeSerializerを登録
    val DISTILLATION_TYPE: RegistryObject<RecipeType<DistillationRecipe>> =
        RECIPE_TYPES.register("distillation") {
            object : RecipeType<DistillationRecipe> {
                override fun toString(): String = "${ExpandedMekanism.MOD_ID}:distillation"
            }
        }

    val DISTILLATION_SERIALIZER: RegistryObject<RecipeSerializer<DistillationRecipe>> =
        RECIPE_SERIALIZERS.register("distillation") { DistillationRecipe.Serializer }

    // ADDED: 重合反応槽（Polymerizer）用のRecipeTypeとRecipeSerializerを登録
    val POLYMERIZING_TYPE: RegistryObject<RecipeType<PolymerizingRecipe>> =
        RECIPE_TYPES.register("polymerizing") {
            object : RecipeType<PolymerizingRecipe> {
                override fun toString(): String = "${ExpandedMekanism.MOD_ID}:polymerizing"
            }
        }

    val POLYMERIZING_SERIALIZER: RegistryObject<RecipeSerializer<PolymerizingRecipe>> =
        RECIPE_SERIALIZERS.register("polymerizing") { PolymerizingRecipe.Serializer }

    fun register(bus: IEventBus) {
        RECIPE_TYPES.register(bus)
        RECIPE_SERIALIZERS.register(bus)
    }

}
