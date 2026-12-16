package io.github.nk00657.expandedmekanism.dategen

import com.google.gson.JsonObject
import io.github.nk00657.expandedmekanism.ExpandedMekanism
import io.github.nk00657.expandedmekanism.common.recipe.ChlorinationRecipe
import mekanism.api.SerializerHelper
import mekanism.api.chemical.gas.GasStack
import mekanism.api.datagen.recipe.MekanismRecipeBuilder
import mekanism.api.recipes.ingredients.ChemicalStackIngredient.GasStackIngredient
import mekanism.api.recipes.ingredients.ItemStackIngredient
import net.minecraft.resources.ResourceLocation

/**
 * 塩化反応炉（Chlorination Reactor）のJSONレシピをDataGenで生成するためのビルダー。
 */
class ChlorinationRecipeBuilder(
    private val mainInput: ItemStackIngredient,
    private val extraInput: ItemStackIngredient,
    private val gasInput: GasStackIngredient,
    private val mainGasOutput: GasStack,
    private val byproductGasOutput: GasStack = GasStack.EMPTY,
    private val minTemperature: Double = ChlorinationRecipe.Serializer.DEFAULT_MIN_TEMPERATURE,
    private val heatConsumption: Double = ChlorinationRecipe.Serializer.DEFAULT_HEAT_CONSUMPTION,
    private val duration: Int = ChlorinationRecipe.Serializer.DEFAULT_DURATION
) : MekanismRecipeBuilder<ChlorinationRecipeBuilder>(
    ResourceLocation(ExpandedMekanism.MOD_ID, "chlorinating")
) {
    override fun getResult(id: ResourceLocation): RecipeResult {
        return object : RecipeResult(id) {
            override fun serializeRecipeData(json: JsonObject) {
                json.add(ChlorinationRecipe.Serializer.KEY_MAIN_INPUT, mainInput.serialize())
                json.add(ChlorinationRecipe.Serializer.KEY_EXTRA_INPUT, extraInput.serialize())
                json.add(ChlorinationRecipe.Serializer.KEY_GAS_INPUT, gasInput.serialize())
                json.add(
                    ChlorinationRecipe.Serializer.KEY_MAIN_GAS_OUTPUT,
                    SerializerHelper.serializeGasStack(mainGasOutput)
                )
                if (!byproductGasOutput.isEmpty) {
                    json.add(
                        ChlorinationRecipe.Serializer.KEY_BYPRODUCT_GAS_OUTPUT,
                        SerializerHelper.serializeGasStack(byproductGasOutput)
                    )
                }
                json.addProperty(ChlorinationRecipe.Serializer.KEY_MIN_TEMPERATURE, minTemperature)
                json.addProperty(ChlorinationRecipe.Serializer.KEY_HEAT_CONSUMPTION, heatConsumption)
                json.addProperty(ChlorinationRecipe.Serializer.KEY_DURATION, duration)
            }
        }
    }

    companion object {
        fun chlorinating(
            mainInput: ItemStackIngredient,
            extraInput: ItemStackIngredient,
            gasInput: GasStackIngredient,
            mainGasOutput: GasStack,
            byproductGasOutput: GasStack = GasStack.EMPTY,
            minTemperature: Double = ChlorinationRecipe.Serializer.DEFAULT_MIN_TEMPERATURE,
            heatConsumption: Double = ChlorinationRecipe.Serializer.DEFAULT_HEAT_CONSUMPTION,
            duration: Int = ChlorinationRecipe.Serializer.DEFAULT_DURATION
        ): ChlorinationRecipeBuilder {
            require(!mainGasOutput.isEmpty) { "Chlorination recipe requires a non-empty main gas output." }
            require(duration > 0) { "Chlorination recipe duration must be greater than zero." }
            return ChlorinationRecipeBuilder(
                mainInput,
                extraInput,
                gasInput,
                mainGasOutput,
                byproductGasOutput,
                minTemperature,
                heatConsumption,
                duration
            )
        }
    }
}
