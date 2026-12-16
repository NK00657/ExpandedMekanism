package io.github.nk00657.expandedmekanism.dategen

import com.google.gson.JsonObject
import io.github.nk00657.expandedmekanism.ExpandedMekanism
import io.github.nk00657.expandedmekanism.common.recipe.VacuumArcRecipe
import mekanism.api.SerializerHelper
import mekanism.api.datagen.recipe.MekanismRecipeBuilder
import mekanism.api.math.FloatingLong
import mekanism.api.recipes.ingredients.ItemStackIngredient
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.item.ItemStack

/**
 * 真空アーク溶解炉（Vacuum Arc Furnace）のJSONレシピをDataGenで生成するためのビルダー。
 */
class VacuumArcRecipeBuilder(
    private val input: ItemStackIngredient,
    private val output: ItemStack,
    private val minTemperature: Double = VacuumArcRecipe.Serializer.DEFAULT_MIN_TEMPERATURE,
    private val maxAir: Long = VacuumArcRecipe.Serializer.DEFAULT_MAX_AIR,
    private val heatConsumption: Double = VacuumArcRecipe.Serializer.DEFAULT_HEAT_CONSUMPTION,
    private val duration: Int = VacuumArcRecipe.Serializer.DEFAULT_DURATION,
    private var energyMultiplier: FloatingLong = VacuumArcRecipe.Serializer.DEFAULT_ENERGY_MULTIPLIER
) : MekanismRecipeBuilder<VacuumArcRecipeBuilder>(
    ResourceLocation(ExpandedMekanism.MOD_ID, "vacuum_arc_melting")
) {
    fun energyMultiplier(multiplier: FloatingLong): VacuumArcRecipeBuilder {
        require(!multiplier.isZero) { "Energy multiplier must be greater than zero." }
        this.energyMultiplier = multiplier
        return this
    }

    override fun getResult(id: ResourceLocation): RecipeResult {
        return object : RecipeResult(id) {
            override fun serializeRecipeData(json: JsonObject) {
                json.add(VacuumArcRecipe.Serializer.KEY_INPUT, input.serialize())
                json.add(VacuumArcRecipe.Serializer.KEY_OUTPUT, SerializerHelper.serializeItemStack(output))
                json.addProperty(VacuumArcRecipe.Serializer.KEY_MIN_TEMPERATURE, minTemperature)
                json.addProperty(VacuumArcRecipe.Serializer.KEY_MAX_AIR, maxAir)
                json.addProperty(VacuumArcRecipe.Serializer.KEY_HEAT_CONSUMPTION, heatConsumption)
                json.addProperty(VacuumArcRecipe.Serializer.KEY_DURATION, duration)
                if (!energyMultiplier.equals(FloatingLong.ONE)) {
                    json.addProperty(VacuumArcRecipe.Serializer.KEY_ENERGY_MULTIPLIER, energyMultiplier)
                }
            }
        }
    }

    companion object {
        fun vacuumArc(
            input: ItemStackIngredient,
            output: ItemStack,
            minTemperature: Double = VacuumArcRecipe.Serializer.DEFAULT_MIN_TEMPERATURE,
            maxAir: Long = VacuumArcRecipe.Serializer.DEFAULT_MAX_AIR,
            heatConsumption: Double = VacuumArcRecipe.Serializer.DEFAULT_HEAT_CONSUMPTION,
            duration: Int = VacuumArcRecipe.Serializer.DEFAULT_DURATION,
            energyMultiplier: FloatingLong = VacuumArcRecipe.Serializer.DEFAULT_ENERGY_MULTIPLIER
        ): VacuumArcRecipeBuilder {
            require(!output.isEmpty) { "Vacuum arc recipe requires a non-empty item output." }
            require(maxAir >= 0L) { "Vacuum arc recipe maxAir must be non-negative." }
            require(duration > 0) { "Vacuum arc recipe duration must be greater than zero." }
            require(!energyMultiplier.isZero) { "Vacuum arc recipe energy multiplier must be greater than zero." }
            return VacuumArcRecipeBuilder(
                input,
                output.copy(),
                minTemperature,
                maxAir,
                heatConsumption,
                duration,
                energyMultiplier
            )
        }
    }
}
