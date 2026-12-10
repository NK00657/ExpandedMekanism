package io.github.nk00657.expandedmekanism.dategen

import com.google.gson.JsonObject
import io.github.nk00657.expandedmekanism.ExpandedMekanism
import io.github.nk00657.expandedmekanism.common.recipe.ThermalCrackingRecipe
import mekanism.api.JsonConstants
import mekanism.api.SerializerHelper
import mekanism.api.chemical.gas.GasStack
import mekanism.api.datagen.recipe.MekanismRecipeBuilder
import mekanism.api.recipes.ingredients.FluidStackIngredient
import net.minecraft.resources.ResourceLocation

class ThermalCrackingRecipeBuilder(
    private val input: FluidStackIngredient,
    private val leftGasOutput: GasStack,
    private val rightGasOutput: GasStack,
    private val minTemperature: Double,
    private val heatConsumption: Double
) : MekanismRecipeBuilder<ThermalCrackingRecipeBuilder>(
    ResourceLocation(ExpandedMekanism.MOD_ID, "thermal_cracking")
){
    override fun getResult(id: ResourceLocation):RecipeResult {
        return object : RecipeResult(id) {
            override fun serializeRecipeData(json: JsonObject) {
                json.add(JsonConstants.INPUT, input.serialize())
                json.add(JsonConstants.LEFT_GAS_OUTPUT, SerializerHelper.serializeGasStack(leftGasOutput))
                json.add(JsonConstants.RIGHT_GAS_OUTPUT, SerializerHelper.serializeGasStack(rightGasOutput))
                json.addProperty(ThermalCrackingRecipe.Serializer.KEY_MIN_TEMPERATURE, minTemperature)
                json.addProperty(ThermalCrackingRecipe.Serializer.KEY_HEAT_CONSUMPTION, heatConsumption)
            }
        }
    }

    companion object{
        fun cracking(
            input: FluidStackIngredient,
            leftGasOutput: GasStack,
            rightGasOutput: GasStack,
            minTemperature: Double,
            heatConsumption: Double
        ): ThermalCrackingRecipeBuilder{
            require(!leftGasOutput.isEmpty && !rightGasOutput.isEmpty){
                "Thermal cracking recipe requires non-empty gas outputs."
            }
            return ThermalCrackingRecipeBuilder(input, leftGasOutput, rightGasOutput, minTemperature, heatConsumption)
        }
    }
}