package io.github.nk00657.expandedmekanism.common.recipe

import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonSyntaxException
import io.github.nk00657.expandedmekanism.registry.ModRecipes
import mekanism.api.JsonConstants
import mekanism.api.SerializerHelper
import mekanism.api.chemical.gas.Gas
import mekanism.api.chemical.gas.GasStack
import mekanism.api.recipes.MekanismRecipe
import mekanism.api.recipes.ingredients.ChemicalStackIngredient.GasStackIngredient
import mekanism.api.recipes.ingredients.ItemStackIngredient
import mekanism.api.recipes.ingredients.creator.IngredientCreatorAccess
import net.minecraft.network.FriendlyByteBuf
import net.minecraft.resources.ResourceLocation
import net.minecraft.util.GsonHelper
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.crafting.RecipeSerializer
import net.minecraft.world.item.crafting.RecipeType

/**
 * 塩化反応炉（Chlorination Reactor）のJSONレシピを表すクラス。
 * 主入力アイテム（鉱石・粉等）・補助入力アイテム（炭素源）・入力ガス（塩素等）を高温で反応させ、
 * 主生成ガス（粗四塩化チタン等）と副生ガス（一酸化炭素等）を生成する。
 */
class ChlorinationRecipe(
    id: ResourceLocation,
    val mainInput: ItemStackIngredient,
    val extraInput: ItemStackIngredient,
    val gasInput: GasStackIngredient,
    mainGasOutput: GasStack,
    byproductGasOutput: GasStack,
    val minTemperature: Double,
    val heatConsumption: Double,
    val duration: Int
) : MekanismRecipe(id) {

    // 外部からの変更を防ぐためコピーを保持する
    val mainGasOutput: GasStack = mainGasOutput.copy()
    val byproductGasOutput: GasStack = if (byproductGasOutput.isEmpty) GasStack.EMPTY else byproductGasOutput.copy()

    /**
     * 主入力アイテムの種類が一致するか判定する（数量は無視）。
     */
    fun matchesMainItemType(stack: ItemStack): Boolean = mainInput.testType(stack)

    /**
     * 補助入力アイテム（炭素源）の種類が一致するか判定する（数量は無視）。
     */
    fun matchesExtraItemType(stack: ItemStack): Boolean = extraInput.testType(stack)

    /**
     * 入力ガスの種類が一致するか判定する（ガスタンク受け入れ判定用）。
     */
    fun matchesGasType(gas: Gas): Boolean = gasInput.testType(gas)

    /**
     * すべての入力材料（種類・数量）がレシピ条件を満たすか判定する。
     */
    fun matches(mainStack: ItemStack, extraStack: ItemStack, gasStack: GasStack): Boolean {
        return mainInput.test(mainStack) && extraInput.test(extraStack) && gasInput.test(gasStack)
    }

    override fun isIncomplete(): Boolean {
        return mainInput.hasNoMatchingInstances() ||
            extraInput.hasNoMatchingInstances() ||
            gasInput.hasNoMatchingInstances()
    }

    override fun write(buffer: FriendlyByteBuf) {
        mainInput.write(buffer)
        extraInput.write(buffer)
        gasInput.write(buffer)
        mainGasOutput.writeToPacket(buffer)
        byproductGasOutput.writeToPacket(buffer)
        buffer.writeDouble(minTemperature)
        buffer.writeDouble(heatConsumption)
        buffer.writeVarInt(duration)
    }

    override fun getSerializer(): RecipeSerializer<*> = ModRecipes.CHLORINATING_SERIALIZER.get()

    override fun getType(): RecipeType<*> = ModRecipes.CHLORINATING_TYPE.get()

    object Serializer : RecipeSerializer<ChlorinationRecipe> {

        const val KEY_MAIN_INPUT = JsonConstants.MAIN_INPUT
        const val KEY_EXTRA_INPUT = JsonConstants.EXTRA_INPUT
        const val KEY_GAS_INPUT = JsonConstants.GAS_INPUT
        const val KEY_MAIN_GAS_OUTPUT = JsonConstants.LEFT_GAS_OUTPUT
        const val KEY_BYPRODUCT_GAS_OUTPUT = JsonConstants.RIGHT_GAS_OUTPUT
        const val KEY_MIN_TEMPERATURE = "minTemperature"
        const val KEY_HEAT_CONSUMPTION = "heatConsumption"
        const val KEY_DURATION = JsonConstants.DURATION

        // 900.0: 塩化反応の標準最低温度(K)、100.0: 標準消費熱量(J)、60: 標準処理時間(3秒)
        const val DEFAULT_MIN_TEMPERATURE = 900.0
        const val DEFAULT_HEAT_CONSUMPTION = 100.0
        const val DEFAULT_DURATION = 60

        private fun readElement(json: JsonObject, key: String): JsonElement {
            return if (GsonHelper.isArrayNode(json, key)) {
                GsonHelper.getAsJsonArray(json, key)
            } else {
                GsonHelper.getAsJsonObject(json, key)
            }
        }

        override fun fromJson(recipeId: ResourceLocation, json: JsonObject): ChlorinationRecipe {
            val mainInput = IngredientCreatorAccess.item().deserialize(readElement(json, KEY_MAIN_INPUT))
            val extraInput = IngredientCreatorAccess.item().deserialize(readElement(json, KEY_EXTRA_INPUT))
            val gasInput = IngredientCreatorAccess.gas().deserialize(readElement(json, KEY_GAS_INPUT))

            val mainGasOutput = SerializerHelper.getGasStack(json, KEY_MAIN_GAS_OUTPUT)
            if (mainGasOutput.isEmpty) {
                throw JsonSyntaxException("Chlorination recipe '$KEY_MAIN_GAS_OUTPUT' must not be empty.")
            }

            val byproductGasOutput = if (json.has(KEY_BYPRODUCT_GAS_OUTPUT)) {
                SerializerHelper.getGasStack(json, KEY_BYPRODUCT_GAS_OUTPUT)
            } else {
                GasStack.EMPTY
            }

            val minTemp = GsonHelper.getAsDouble(json, KEY_MIN_TEMPERATURE, DEFAULT_MIN_TEMPERATURE)
            val heatCost = GsonHelper.getAsDouble(json, KEY_HEAT_CONSUMPTION, DEFAULT_HEAT_CONSUMPTION)
            val duration = GsonHelper.getAsInt(json, KEY_DURATION, DEFAULT_DURATION)
            if (duration <= 0) {
                throw JsonSyntaxException("Chlorination recipe '$KEY_DURATION' must be greater than zero.")
            }

            return ChlorinationRecipe(
                recipeId,
                mainInput,
                extraInput,
                gasInput,
                mainGasOutput,
                byproductGasOutput,
                minTemp,
                heatCost,
                duration
            )
        }

        override fun fromNetwork(recipeId: ResourceLocation, buffer: FriendlyByteBuf): ChlorinationRecipe {
            val mainInput = IngredientCreatorAccess.item().read(buffer)
            val extraInput = IngredientCreatorAccess.item().read(buffer)
            val gasInput = IngredientCreatorAccess.gas().read(buffer)
            val mainGasOutput = GasStack.readFromPacket(buffer)
            val byproductGasOutput = GasStack.readFromPacket(buffer)
            val minTemp = buffer.readDouble()
            val heatCost = buffer.readDouble()
            val duration = buffer.readVarInt()
            return ChlorinationRecipe(
                recipeId,
                mainInput,
                extraInput,
                gasInput,
                mainGasOutput,
                byproductGasOutput,
                minTemp,
                heatCost,
                duration
            )
        }

        override fun toNetwork(buffer: FriendlyByteBuf, recipe: ChlorinationRecipe) {
            recipe.write(buffer)
        }
    }
}
