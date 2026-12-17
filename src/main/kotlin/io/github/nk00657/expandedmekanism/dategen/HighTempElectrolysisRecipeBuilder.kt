package io.github.nk00657.expandedmekanism.dategen

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import io.github.nk00657.expandedmekanism.ExpandedMekanism
import io.github.nk00657.expandedmekanism.common.recipe.HighTempElectrolysisRecipe
import mekanism.api.SerializerHelper
import mekanism.api.chemical.gas.GasStack
import mekanism.api.datagen.recipe.MekanismRecipeBuilder
import mekanism.api.math.FloatingLong
import mekanism.api.recipes.ingredients.ChemicalStackIngredient.GasStackIngredient
import mekanism.api.recipes.ingredients.FluidStackIngredient
import mekanism.api.recipes.ingredients.ItemStackIngredient
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.item.ItemStack
import net.minecraftforge.fluids.FluidStack

/**
 * 高温電解槽（High-Temperature Electrolyzer）のJSONレシピをDataGenで生成するためのビルダー。
 */
class HighTempElectrolysisRecipeBuilder(
    private val itemInputs: List<ItemStackIngredient> = emptyList(),
    private val catalystInput: ItemStackIngredient? = null,
    private val catalystConsumeChance: Double = HighTempElectrolysisRecipe.Serializer.DEFAULT_CATALYST_CONSUME_CHANCE,
    private val fluidInput: FluidStackIngredient? = null,
    private val gasInput: GasStackIngredient? = null,
    private val itemOutput: ItemStack = ItemStack.EMPTY,
    private val fluidOutput: FluidStack = FluidStack.EMPTY,
    private val gasOutput: GasStack = GasStack.EMPTY,
    private val minTemperature: Double = HighTempElectrolysisRecipe.Serializer.DEFAULT_MIN_TEMPERATURE,
    private val heatConsumption: Double = HighTempElectrolysisRecipe.Serializer.DEFAULT_HEAT_CONSUMPTION,
    private val duration: Int = HighTempElectrolysisRecipe.Serializer.DEFAULT_DURATION,
    private var energyMultiplier: FloatingLong = HighTempElectrolysisRecipe.Serializer.DEFAULT_ENERGY_MULTIPLIER
) : MekanismRecipeBuilder<HighTempElectrolysisRecipeBuilder>(
    ResourceLocation(ExpandedMekanism.MOD_ID, "high_temp_electrolysis")
) {
    fun energyMultiplier(multiplier: FloatingLong): HighTempElectrolysisRecipeBuilder {
        require(!multiplier.isZero) { "Energy multiplier must be greater than zero." }
        this.energyMultiplier = multiplier
        return this
    }

    override fun getResult(id: ResourceLocation): RecipeResult {
        return object : RecipeResult(id) {
            override fun serializeRecipeData(json: JsonObject) {
                if (itemInputs.isNotEmpty()) {
                    val array = JsonArray()
                    itemInputs.forEach { array.add(it.serialize()) }
                    json.add(HighTempElectrolysisRecipe.Serializer.KEY_ITEM_INPUTS, array)
                }
                if (catalystInput != null) {
                    json.add(HighTempElectrolysisRecipe.Serializer.KEY_CATALYST_INPUT, catalystInput.serialize())
                    if (catalystConsumeChance != HighTempElectrolysisRecipe.Serializer.DEFAULT_CATALYST_CONSUME_CHANCE) {
                        json.addProperty(
                            HighTempElectrolysisRecipe.Serializer.KEY_CATALYST_CONSUME_CHANCE,
                            catalystConsumeChance
                        )
                    }
                }
                if (fluidInput != null) {
                    json.add(HighTempElectrolysisRecipe.Serializer.KEY_FLUID_INPUT, fluidInput.serialize())
                }
                if (gasInput != null) {
                    json.add(HighTempElectrolysisRecipe.Serializer.KEY_GAS_INPUT, gasInput.serialize())
                }

                if (!itemOutput.isEmpty) {
                    json.add(
                        HighTempElectrolysisRecipe.Serializer.KEY_ITEM_OUTPUT,
                        SerializerHelper.serializeItemStack(itemOutput)
                    )
                }
                if (!fluidOutput.isEmpty) {
                    json.add(
                        HighTempElectrolysisRecipe.Serializer.KEY_FLUID_OUTPUT,
                        SerializerHelper.serializeFluidStack(fluidOutput)
                    )
                }
                if (!gasOutput.isEmpty) {
                    json.add(
                        HighTempElectrolysisRecipe.Serializer.KEY_GAS_OUTPUT,
                        SerializerHelper.serializeGasStack(gasOutput)
                    )
                }

                json.addProperty(HighTempElectrolysisRecipe.Serializer.KEY_MIN_TEMPERATURE, minTemperature)
                if (heatConsumption != 0.0) {
                    json.addProperty(HighTempElectrolysisRecipe.Serializer.KEY_HEAT_CONSUMPTION, heatConsumption)
                }
                json.addProperty(HighTempElectrolysisRecipe.Serializer.KEY_DURATION, duration)
                if (!energyMultiplier.equals(FloatingLong.ONE)) {
                    json.addProperty(HighTempElectrolysisRecipe.Serializer.KEY_ENERGY_MULTIPLIER, energyMultiplier)
                }
            }
        }
    }

    companion object {
        fun electrolyzing(
            itemInputs: List<ItemStackIngredient> = emptyList(),
            catalystInput: ItemStackIngredient? = null,
            catalystConsumeChance: Double = HighTempElectrolysisRecipe.Serializer.DEFAULT_CATALYST_CONSUME_CHANCE,
            fluidInput: FluidStackIngredient? = null,
            gasInput: GasStackIngredient? = null,
            itemOutput: ItemStack = ItemStack.EMPTY,
            fluidOutput: FluidStack = FluidStack.EMPTY,
            gasOutput: GasStack = GasStack.EMPTY,
            minTemperature: Double = HighTempElectrolysisRecipe.Serializer.DEFAULT_MIN_TEMPERATURE,
            heatConsumption: Double = HighTempElectrolysisRecipe.Serializer.DEFAULT_HEAT_CONSUMPTION,
            duration: Int = HighTempElectrolysisRecipe.Serializer.DEFAULT_DURATION,
            energyMultiplier: FloatingLong = HighTempElectrolysisRecipe.Serializer.DEFAULT_ENERGY_MULTIPLIER
        ): HighTempElectrolysisRecipeBuilder {
            require(itemInputs.size <= HighTempElectrolysisRecipe.MAX_ITEM_INPUTS) {
                "High-temp electrolysis supports at most ${HighTempElectrolysisRecipe.MAX_ITEM_INPUTS} main item inputs."
            }
            require(itemInputs.isNotEmpty() || catalystInput != null || fluidInput != null || gasInput != null) {
                "High-temp electrolysis recipe requires at least one input."
            }
            require(!itemOutput.isEmpty || !fluidOutput.isEmpty || !gasOutput.isEmpty) {
                "High-temp electrolysis recipe requires at least one non-empty output."
            }
            require(catalystConsumeChance in 0.0..1.0) {
                "Catalyst consume chance must be in 0.0..1.0."
            }
            require(duration > 0) {
                "High-temp electrolysis duration must be greater than zero."
            }
            require(!energyMultiplier.isZero) {
                "High-temp electrolysis energy multiplier must be greater than zero."
            }
            return HighTempElectrolysisRecipeBuilder(
                itemInputs = itemInputs,
                catalystInput = catalystInput,
                catalystConsumeChance = catalystConsumeChance,
                fluidInput = fluidInput,
                gasInput = gasInput,
                itemOutput = if (itemOutput.isEmpty) ItemStack.EMPTY else itemOutput.copy(),
                fluidOutput = if (fluidOutput.isEmpty) FluidStack.EMPTY else fluidOutput.copy(),
                gasOutput = if (gasOutput.isEmpty) GasStack.EMPTY else gasOutput.copy(),
                minTemperature = minTemperature,
                heatConsumption = heatConsumption,
                duration = duration,
                energyMultiplier = energyMultiplier
            )
        }
    }
}
