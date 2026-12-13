package io.github.nk00657.expandedmekanism.dategen

import com.google.gson.JsonObject
import io.github.nk00657.expandedmekanism.ExpandedMekanism
import io.github.nk00657.expandedmekanism.common.recipe.PolymerizingRecipe
import mekanism.api.SerializerHelper
import mekanism.api.datagen.recipe.MekanismRecipeBuilder
import mekanism.api.math.FloatingLong
import mekanism.api.recipes.ingredients.ChemicalStackIngredient.GasStackIngredient
import mekanism.api.recipes.ingredients.FluidStackIngredient
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.item.ItemStack

/**
 * 重合反応槽（Polymerizer）のJSONレシピをDataGenで生成するためのビルダー。
 */
class PolymerizingRecipeBuilder(
    private val fluidInput: FluidStackIngredient,
    private val gasInput: GasStackIngredient,
    private val output: ItemStack,
    private val duration: Int = PolymerizingRecipe.Serializer.DEFAULT_DURATION,
    private var energyMultiplier: FloatingLong = PolymerizingRecipe.Serializer.DEFAULT_ENERGY_MULTIPLIER
) : MekanismRecipeBuilder<PolymerizingRecipeBuilder>(
    ResourceLocation(ExpandedMekanism.MOD_ID, "polymerizing")
) {

    /**
     * レシピ固有のエネルギー消費倍率を設定する。
     */
    fun energyMultiplier(multiplier: FloatingLong): PolymerizingRecipeBuilder {
        require(!multiplier.isZero) { "Energy multiplier must be greater than zero." }
        this.energyMultiplier = multiplier
        return this
    }

    override fun getResult(id: ResourceLocation): RecipeResult {
        return object : RecipeResult(id) {
            override fun serializeRecipeData(json: JsonObject) {
                json.add(PolymerizingRecipe.Serializer.KEY_FLUID_INPUT, fluidInput.serialize())
                json.add(PolymerizingRecipe.Serializer.KEY_GAS_INPUT, gasInput.serialize())
                json.add(PolymerizingRecipe.Serializer.KEY_OUTPUT, SerializerHelper.serializeItemStack(output))
                json.addProperty(PolymerizingRecipe.Serializer.KEY_DURATION, duration)
                if (!energyMultiplier.equals(FloatingLong.ONE)) {
                    json.addProperty(PolymerizingRecipe.Serializer.KEY_ENERGY_MULTIPLIER, energyMultiplier)
                }
            }
        }
    }

    companion object {
        /**
         * 重合反応レシピのビルダーを生成するファクトリメソッド。
         */
        fun polymerizing(
            fluidInput: FluidStackIngredient,
            gasInput: GasStackIngredient,
            output: ItemStack,
            duration: Int = PolymerizingRecipe.Serializer.DEFAULT_DURATION,
            energyMultiplier: FloatingLong = PolymerizingRecipe.Serializer.DEFAULT_ENERGY_MULTIPLIER
        ): PolymerizingRecipeBuilder {
            require(!output.isEmpty) { "Polymerizing recipe requires a non-empty item output." }
            require(duration > 0) { "Polymerizing recipe duration must be greater than zero." }
            require(!energyMultiplier.isZero) { "Polymerizing recipe energy multiplier must be greater than zero." }
            return PolymerizingRecipeBuilder(fluidInput, gasInput, output, duration, energyMultiplier)
        }
    }
}
