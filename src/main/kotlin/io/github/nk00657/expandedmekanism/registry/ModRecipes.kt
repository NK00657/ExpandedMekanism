package io.github.nk00657.expandedmekanism.registry

import io.github.nk00657.expandedmekanism.ExpandedMekanism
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

    fun register(bus: IEventBus) {
        RECIPE_TYPES.register(bus)
        RECIPE_SERIALIZERS.register(bus)
    }

}
