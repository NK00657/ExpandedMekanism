package io.github.nk00657.expandedmekanism.dategen

import com.google.gson.JsonObject
import io.github.nk00657.expandedmekanism.ExpandedMekanism
import io.github.nk00657.expandedmekanism.common.recipe.ReductionRecipe
import mekanism.api.SerializerHelper
import mekanism.api.datagen.recipe.MekanismRecipeBuilder
import mekanism.api.math.FloatingLong
import mekanism.api.recipes.ingredients.ChemicalStackIngredient.GasStackIngredient
import mekanism.api.recipes.ingredients.FluidStackIngredient
import mekanism.api.recipes.ingredients.ItemStackIngredient
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.item.ItemStack
import net.minecraftforge.fluids.FluidStack

/**
 * 還元炉（Reduction Furnace）のJSONレシピをDataGenで生成するためのビルダー。
 */
class ReductionRecipeBuilder(
    private val gasInput: GasStackIngredient,
    private val fluidInput: FluidStackIngredient,
    private val itemOutput: ItemStack = ItemStack.EMPTY,
    private val fluidOutput: FluidStack = FluidStack.EMPTY,
    private val minTemperature: Double = ReductionRecipe.Serializer.DEFAULT_MIN_TEMPERATURE,
    private val heatConsumption: Double = ReductionRecipe.Serializer.DEFAULT_HEAT_CONSUMPTION,
    private val duration: Int = ReductionRecipe.Serializer.DEFAULT_DURATION,
    private var energyMultiplier: FloatingLong = ReductionRecipe.Serializer.DEFAULT_ENERGY_MULTIPLIER,
    private val itemInput: ItemStackIngredient? = null
) : MekanismRecipeBuilder<ReductionRecipeBuilder>(
    ResourceLocation(ExpandedMekanism.MOD_ID, "reduction")
) {
    fun energyMultiplier(multiplier: FloatingLong): ReductionRecipeBuilder {
        require(!multiplier.isZero) { "Energy multiplier must be greater than zero." }
        this.energyMultiplier = multiplier
        return this
    }

    override fun getResult(id: ResourceLocation): RecipeResult {
        return object : RecipeResult(id) {
            override fun serializeRecipeData(json: JsonObject) {
                json.add(ReductionRecipe.Serializer.KEY_GAS_INPUT, gasInput.serialize())
                json.add(ReductionRecipe.Serializer.KEY_FLUID_INPUT, fluidInput.serialize())
                if (itemInput != null) {
                    json.add(ReductionRecipe.Serializer.KEY_ITEM_INPUT, itemInput.serialize())
                }
                if (!itemOutput.isEmpty) {
                    json.add(
                        ReductionRecipe.Serializer.KEY_ITEM_OUTPUT,
                        SerializerHelper.serializeItemStack(itemOutput)
                    )
                }
                if (!fluidOutput.isEmpty) {
                    json.add(
                        ReductionRecipe.Serializer.KEY_FLUID_OUTPUT,
                        SerializerHelper.serializeFluidStack(fluidOutput)
                    )
                }
                json.addProperty(ReductionRecipe.Serializer.KEY_MIN_TEMPERATURE, minTemperature)
                if (heatConsumption != 0.0) {
                    json.addProperty(ReductionRecipe.Serializer.KEY_HEAT_CONSUMPTION, heatConsumption)
                }
                json.addProperty(ReductionRecipe.Serializer.KEY_DURATION, duration)
                if (!energyMultiplier.equals(FloatingLong.ONE)) {
                    json.addProperty(ReductionRecipe.Serializer.KEY_ENERGY_MULTIPLIER, energyMultiplier)
                }
            }
        }
    }

    companion object {
        fun reducing(
            gasInput: GasStackIngredient,
            fluidInput: FluidStackIngredient,
            itemOutput: ItemStack = ItemStack.EMPTY,
            fluidOutput: FluidStack = FluidStack.EMPTY,
            minTemperature: Double = ReductionRecipe.Serializer.DEFAULT_MIN_TEMPERATURE,
            heatConsumption: Double = ReductionRecipe.Serializer.DEFAULT_HEAT_CONSUMPTION,
            duration: Int = ReductionRecipe.Serializer.DEFAULT_DURATION,
            energyMultiplier: FloatingLong = ReductionRecipe.Serializer.DEFAULT_ENERGY_MULTIPLIER,
            itemInput: ItemStackIngredient? = null
        ): ReductionRecipeBuilder {
            require(!itemOutput.isEmpty || !fluidOutput.isEmpty) {
                "Reduction recipe requires at least one non-empty item or fluid output."
            }
            require(duration > 0) { "Reduction recipe duration must be greater than zero." }
            require(!energyMultiplier.isZero) { "Reduction recipe energy multiplier must be greater than zero." }
            return ReductionRecipeBuilder(
                gasInput,
                fluidInput,
                if (itemOutput.isEmpty) ItemStack.EMPTY else itemOutput.copy(),
                if (fluidOutput.isEmpty) FluidStack.EMPTY else fluidOutput.copy(),
                minTemperature,
                heatConsumption,
                duration,
                energyMultiplier,
                itemInput
            )
        }
    }
}
