package io.github.nk00657.expandedmekanism.common.recipe

import com.google.gson.JsonObject
import com.google.gson.JsonSyntaxException
import io.github.nk00657.expandedmekanism.registry.ModRecipes
import mekanism.api.JsonConstants
import mekanism.api.SerializerHelper
import mekanism.api.recipes.MekanismRecipe
import mekanism.api.recipes.ingredients.ItemStackIngredient
import mekanism.api.recipes.ingredients.creator.IngredientCreatorAccess
import net.minecraft.network.FriendlyByteBuf
import net.minecraft.resources.ResourceLocation
import net.minecraft.util.GsonHelper
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.crafting.RecipeSerializer
import net.minecraft.world.item.crafting.RecipeType
import net.minecraftforge.fluids.FluidStack

/**
 * 溶融炉（Melting Furnace）のJSONレシピを表すクラス。
 * 固体アイテムを高温加熱で融解し、溶融金属・溶融塩などの液体を生成する汎用レシピ。
 */
class MeltingRecipe(
    id: ResourceLocation,
    val input: ItemStackIngredient,
    output: FluidStack,
    val minTemperature: Double,
    val heatConsumption: Double,
    val duration: Int
) : MekanismRecipe(id) {

    // 外部からの変更を防ぐためコピーを保持する
    val output: FluidStack = output.copy()

    /**
     * 入力アイテムの種類が一致するか判定する（数量は無視）。
     */
    fun matchesItemType(stack: ItemStack): Boolean = input.testType(stack)

    /**
     * 入力アイテムの種類・数量がレシピ条件を満たすか判定する。
     */
    fun matches(stack: ItemStack): Boolean = input.test(stack)

    override fun isIncomplete(): Boolean = input.hasNoMatchingInstances()

    override fun write(buffer: FriendlyByteBuf) {
        input.write(buffer)
        output.writeToPacket(buffer)
        buffer.writeDouble(minTemperature)
        buffer.writeDouble(heatConsumption)
        buffer.writeVarInt(duration)
    }

    override fun getSerializer(): RecipeSerializer<*> = ModRecipes.MELTING_SERIALIZER.get()

    override fun getType(): RecipeType<*> = ModRecipes.MELTING_TYPE.get()

    object Serializer : RecipeSerializer<MeltingRecipe> {

        const val KEY_INPUT = JsonConstants.INPUT
        const val KEY_OUTPUT = JsonConstants.OUTPUT
        const val KEY_MIN_TEMPERATURE = "minTemperature"
        const val KEY_HEAT_CONSUMPTION = "heatConsumption"
        const val KEY_DURATION = JsonConstants.DURATION

        // 900.0: 金属融解の標準最低温度(K)、100.0: 標準消費熱量(J)、40: 標準融解時間(2秒)
        const val DEFAULT_MIN_TEMPERATURE = 900.0
        const val DEFAULT_HEAT_CONSUMPTION = 100.0
        const val DEFAULT_DURATION = 40

        override fun fromJson(recipeId: ResourceLocation, json: JsonObject): MeltingRecipe {
            val inputElement = if (GsonHelper.isArrayNode(json, KEY_INPUT)) {
                GsonHelper.getAsJsonArray(json, KEY_INPUT)
            } else {
                GsonHelper.getAsJsonObject(json, KEY_INPUT)
            }
            val input = IngredientCreatorAccess.item().deserialize(inputElement)
            val output = SerializerHelper.getFluidStack(json, KEY_OUTPUT)
            if (output.isEmpty) {
                throw JsonSyntaxException("Melting recipe '$KEY_OUTPUT' must not be empty.")
            }

            val minTemp = GsonHelper.getAsDouble(json, KEY_MIN_TEMPERATURE, DEFAULT_MIN_TEMPERATURE)
            val heatCost = GsonHelper.getAsDouble(json, KEY_HEAT_CONSUMPTION, DEFAULT_HEAT_CONSUMPTION)
            val duration = GsonHelper.getAsInt(json, KEY_DURATION, DEFAULT_DURATION)
            if (duration <= 0) {
                throw JsonSyntaxException("Melting recipe '$KEY_DURATION' must be greater than zero.")
            }

            return MeltingRecipe(recipeId, input, output, minTemp, heatCost, duration)
        }

        override fun fromNetwork(recipeId: ResourceLocation, buffer: FriendlyByteBuf): MeltingRecipe {
            val input = IngredientCreatorAccess.item().read(buffer)
            val output = FluidStack.readFromPacket(buffer)
            val minTemp = buffer.readDouble()
            val heatCost = buffer.readDouble()
            val duration = buffer.readVarInt()
            return MeltingRecipe(recipeId, input, output, minTemp, heatCost, duration)
        }

        override fun toNetwork(buffer: FriendlyByteBuf, recipe: MeltingRecipe) {
            recipe.write(buffer)
        }
    }
}
