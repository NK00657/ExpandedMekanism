package io.github.nk00657.expandedmekanism.dategen

import io.github.nk00657.expandedmekanism.ExpandedMekanism
import io.github.nk00657.expandedmekanism.registry.ModFluids
import io.github.nk00657.expandedmekanism.registry.ModGases
import mekanism.api.datagen.recipe.builder.PressurizedReactionRecipeBuilder
import mekanism.api.datagen.recipe.builder.RotaryRecipeBuilder
import mekanism.api.recipes.ingredients.creator.IngredientCreatorAccess
import net.minecraft.data.PackOutput
import net.minecraft.data.recipes.FinishedRecipe
import net.minecraft.data.recipes.RecipeProvider
import net.minecraft.resources.ResourceLocation
import net.minecraftforge.fluids.FluidStack
import java.util.function.Consumer

class ModRecipeProvider(
    output: PackOutput
) : RecipeProvider(output){
    override fun buildRecipes(consumer: Consumer<FinishedRecipe>) {
        buildThermalCrackingRecipes(consumer)
        buildRotaryRecipes(consumer)
    }

    private fun buildThermalCrackingRecipes(consumer: Consumer<FinishedRecipe>){
        ThermalCrackingRecipeBuilder.cracking(
            input = IngredientCreatorAccess.fluid().from(ModFluids.NAPHTHA.stillFluid, 10),
            leftGasOutput = ModGases.METHANE.getStack(10L),
            rightGasOutput = ModGases.ETHANE.getStack(10L),
            minTemperature = 800.0,
            heatConsumption = 50.0
        ).build(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "thermal_cracking/naphtha"))
        ThermalCrackingRecipeBuilder.cracking(
            input = IngredientCreatorAccess.fluid().from(ModFluids.LIGHT_OIL.stillFluid, 10),
            leftGasOutput = ModGases.ETHANE.getStack(10L),
            rightGasOutput = ModGases.PROPANE.getStack(10L),
            minTemperature = 900.0,
            heatConsumption = 100.0
        ).build(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "thermal_cracking/light_oil"))
        ThermalCrackingRecipeBuilder.cracking(
            input = IngredientCreatorAccess.fluid().from(ModFluids.HEAVY_OIL.stillFluid, 10),
            leftGasOutput = ModGases.PROPANE.getStack(10L),
            rightGasOutput = ModGases.BUTANE.getStack(10L),
            minTemperature = 1000.0,
            heatConsumption = 150.0
        ).build(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "thermal_cracking/heavy_oil"))
    }
    private fun buildRotaryRecipes(consumer: Consumer<FinishedRecipe>){
        RotaryRecipeBuilder.rotary(
            IngredientCreatorAccess.fluid().from(ModFluids.GASOLINE.stillFluid, 1),
            IngredientCreatorAccess.gas().from(ModGases.GASOLINE.get(), 1),
            ModGases.GASOLINE.getStack(1),
            FluidStack(ModFluids.GASOLINE.stillFluid, 1)
        ).build(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "rotary/gasoline"))
    }
}