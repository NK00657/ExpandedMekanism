package io.github.nk00657.expandedmekanism.dategen

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import io.github.nk00657.expandedmekanism.ExpandedMekanism
import io.github.nk00657.expandedmekanism.common.recipe.PrecisionFabricatingRecipe
import mekanism.api.SerializerHelper
import mekanism.api.datagen.recipe.MekanismRecipeBuilder
import mekanism.api.math.FloatingLong
import mekanism.api.recipes.ingredients.ItemStackIngredient
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.item.ItemStack

/**
 * 真空精密加工機（Precision Fabricator）のJSONレシピをDataGenで生成するためのビルダー。
 * 1〜4個のアイテム入力（ingredients配列）と真空条件・加工時間・消費電力倍率に対応する。
 */
class PrecisionFabricatingRecipeBuilder(
    private val inputs: List<ItemStackIngredient>,
    private val output: ItemStack,
    private val maxAir: Long = PrecisionFabricatingRecipe.Serializer.DEFAULT_MAX_AIR,
    private val duration: Int = PrecisionFabricatingRecipe.Serializer.DEFAULT_DURATION,
    private var energyMultiplier: FloatingLong = PrecisionFabricatingRecipe.Serializer.DEFAULT_ENERGY_MULTIPLIER
) : MekanismRecipeBuilder<PrecisionFabricatingRecipeBuilder>(
    ResourceLocation(ExpandedMekanism.MOD_ID, "precision_fabricating")
) {
    fun energyMultiplier(multiplier: FloatingLong): PrecisionFabricatingRecipeBuilder {
        require(!multiplier.isZero) { "Energy multiplier must be greater than zero." }
        this.energyMultiplier = multiplier
        return this
    }

    override fun getResult(id: ResourceLocation): RecipeResult {
        return object : RecipeResult(id) {
            override fun serializeRecipeData(json: JsonObject) {
                val ingredientsArray = JsonArray()
                inputs.forEach { ingredientsArray.add(it.serialize()) }
                json.add(PrecisionFabricatingRecipe.Serializer.KEY_INGREDIENTS, ingredientsArray)
                json.add(PrecisionFabricatingRecipe.Serializer.KEY_OUTPUT, SerializerHelper.serializeItemStack(output))
                json.addProperty(PrecisionFabricatingRecipe.Serializer.KEY_MAX_AIR, maxAir)
                json.addProperty(PrecisionFabricatingRecipe.Serializer.KEY_DURATION, duration)
                json.addProperty(PrecisionFabricatingRecipe.Serializer.KEY_ENERGY_MULTIPLIER, energyMultiplier)
            }
        }
    }

    companion object {
        /**
         * 複数入力（1〜4個）を指定して真空精密加工機レシピビルダーを生成する。
         */
        fun fabricating(
            inputs: List<ItemStackIngredient>,
            output: ItemStack,
            maxAir: Long = PrecisionFabricatingRecipe.Serializer.DEFAULT_MAX_AIR,
            duration: Int = PrecisionFabricatingRecipe.Serializer.DEFAULT_DURATION,
            energyMultiplier: FloatingLong = PrecisionFabricatingRecipe.Serializer.DEFAULT_ENERGY_MULTIPLIER
        ): PrecisionFabricatingRecipeBuilder {
            require(inputs.size in 1..PrecisionFabricatingRecipe.MAX_INPUTS) {
                "Precision fabricating recipe requires 1 to ${PrecisionFabricatingRecipe.MAX_INPUTS} inputs."
            }
            require(!output.isEmpty) { "Precision fabricating recipe requires a non-empty item output." }
            require(maxAir >= 0L) { "Precision fabricating recipe maxAir must be non-negative." }
            require(duration > 0) { "Precision fabricating recipe duration must be greater than zero." }
            require(!energyMultiplier.isZero) {
                "Precision fabricating recipe energy multiplier must be greater than zero."
            }
            return PrecisionFabricatingRecipeBuilder(
                inputs.toList(),
                output.copy(),
                maxAir,
                duration,
                energyMultiplier
            )
        }
    }
}
