package io.github.nk00657.expandedmekanism.dategen

import com.google.gson.JsonObject
import io.github.nk00657.expandedmekanism.ExpandedMekanism
import io.github.nk00657.expandedmekanism.common.recipe.MeltingRecipe
import mekanism.api.SerializerHelper
import mekanism.api.datagen.recipe.MekanismRecipeBuilder
import mekanism.api.recipes.ingredients.ItemStackIngredient
import net.minecraft.resources.ResourceLocation
import net.minecraftforge.fluids.FluidStack

/**
 * 溶融炉（Melting Furnace）のJSONレシピをDataGenで生成するためのビルダー。
 */
class MeltingRecipeBuilder(
    private val input: ItemStackIngredient,
    private val output: FluidStack,
    private val minTemperature: Double = MeltingRecipe.Serializer.DEFAULT_MIN_TEMPERATURE,
    private val heatConsumption: Double = MeltingRecipe.Serializer.DEFAULT_HEAT_CONSUMPTION,
    private val duration: Int = MeltingRecipe.Serializer.DEFAULT_DURATION
) : MekanismRecipeBuilder<MeltingRecipeBuilder>(
    ResourceLocation(ExpandedMekanism.MOD_ID, "melting")
) {
    override fun getResult(id: ResourceLocation): RecipeResult {
        return object : RecipeResult(id) {
            override fun serializeRecipeData(json: JsonObject) {
                json.add(MeltingRecipe.Serializer.KEY_INPUT, input.serialize())
                json.add(MeltingRecipe.Serializer.KEY_OUTPUT, SerializerHelper.serializeFluidStack(output))
                json.addProperty(MeltingRecipe.Serializer.KEY_MIN_TEMPERATURE, minTemperature)
                json.addProperty(MeltingRecipe.Serializer.KEY_HEAT_CONSUMPTION, heatConsumption)
                json.addProperty(MeltingRecipe.Serializer.KEY_DURATION, duration)
            }
        }
    }

    companion object {
        fun melting(
            input: ItemStackIngredient,
            output: FluidStack,
            minTemperature: Double = MeltingRecipe.Serializer.DEFAULT_MIN_TEMPERATURE,
            heatConsumption: Double = MeltingRecipe.Serializer.DEFAULT_HEAT_CONSUMPTION,
            duration: Int = MeltingRecipe.Serializer.DEFAULT_DURATION
        ): MeltingRecipeBuilder {
            require(!output.isEmpty) { "Melting recipe requires a non-empty fluid output." }
            require(duration > 0) { "Melting recipe duration must be greater than zero." }
            return MeltingRecipeBuilder(input, output, minTemperature, heatConsumption, duration)
        }
    }
}
