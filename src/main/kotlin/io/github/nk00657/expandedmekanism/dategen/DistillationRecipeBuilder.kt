package io.github.nk00657.expandedmekanism.dategen

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import io.github.nk00657.expandedmekanism.ExpandedMekanism
import io.github.nk00657.expandedmekanism.common.recipe.DistillationRecipe
import mekanism.api.JsonConstants
import mekanism.api.SerializerHelper
import mekanism.api.datagen.recipe.MekanismRecipeBuilder
import mekanism.api.recipes.ingredients.FluidStackIngredient
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.item.ItemStack
import net.minecraftforge.fluids.FluidStack

/**
 * 蒸留塔（Distillation Controller）用レシピJSONをDataGenで生成するビルダー。
 */
class DistillationRecipeBuilder(
    private val input: FluidStackIngredient,
    private val fluidOutputs: List<FluidStack>,
    private val itemOutput: ItemStack,
    private val minTemperature: Double,
    private val maxTemperature: Double?,
    private val heatConsumption: Double
) : MekanismRecipeBuilder<DistillationRecipeBuilder>(
    ResourceLocation(ExpandedMekanism.MOD_ID, "distillation")
) {
    override fun getResult(id: ResourceLocation): RecipeResult {
        return object : RecipeResult(id) {
            override fun serializeRecipeData(json: JsonObject) {
                json.add(JsonConstants.INPUT, input.serialize())

                // 出力液体が存在する場合のみ配列を出力する（空要素は {} として段をスキップ）
                if (fluidOutputs.isNotEmpty()) {
                    val outputsArray = JsonArray()
                    for (fluidOutput in fluidOutputs) {
                        if (fluidOutput.isEmpty) {
                            outputsArray.add(JsonObject())
                        } else {
                            outputsArray.add(SerializerHelper.serializeFluidStack(fluidOutput))
                        }
                    }
                    json.add(DistillationRecipe.Serializer.KEY_FLUID_OUTPUTS, outputsArray)
                }

                if (!itemOutput.isEmpty) {
                    json.add(DistillationRecipe.Serializer.KEY_ITEM_OUTPUT, SerializerHelper.serializeItemStack(itemOutput))
                }

                json.addProperty(DistillationRecipe.Serializer.KEY_MIN_TEMPERATURE, minTemperature)
                if (maxTemperature != null) {
                    json.addProperty(DistillationRecipe.Serializer.KEY_MAX_TEMPERATURE, maxTemperature)
                }
                if (heatConsumption != 0.0) {
                    json.addProperty(DistillationRecipe.Serializer.KEY_HEAT_CONSUMPTION, heatConsumption)
                }
            }
        }
    }

    companion object {
        // 600.0: 蒸留レシピのデフォルト最低温度(K)、0.0: デフォルト消費熱量
        fun distilling(
            input: FluidStackIngredient,
            fluidOutputs: List<FluidStack> = emptyList(),
            itemOutput: ItemStack = ItemStack.EMPTY,
            minTemperature: Double = 600.0,
            maxTemperature: Double? = null,
            heatConsumption: Double = 0.0
        ): DistillationRecipeBuilder {
            require(fluidOutputs.size <= DistillationRecipe.Serializer.MAX_FLUID_OUTPUT_COUNT) {
                "Distillation recipe cannot have more than ${DistillationRecipe.Serializer.MAX_FLUID_OUTPUT_COUNT} fluid outputs."
            }
            require(fluidOutputs.any { !it.isEmpty } || !itemOutput.isEmpty) {
                "Distillation recipe requires at least one non-empty fluid or item output."
            }
            require(maxTemperature == null || maxTemperature > minTemperature) {
                "Distillation recipe maxTemperature ($maxTemperature) must be greater than minTemperature ($minTemperature)."
            }
            return DistillationRecipeBuilder(
                input,
                fluidOutputs.map { if (it.isEmpty) FluidStack.EMPTY else it.copy() },
                if (itemOutput.isEmpty) ItemStack.EMPTY else itemOutput.copy(),
                minTemperature,
                maxTemperature,
                heatConsumption
            )
        }
    }
}
