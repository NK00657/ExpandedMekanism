package io.github.nk00657.expandedmekanism.common.recipe

import com.google.gson.JsonObject
import com.google.gson.JsonSyntaxException
import io.github.nk00657.expandedmekanism.registry.ModRecipes
import mekanism.api.JsonConstants
import mekanism.api.SerializerHelper
import mekanism.api.chemical.gas.GasStack
import mekanism.api.recipes.MekanismRecipe
import mekanism.api.recipes.ingredients.FluidStackIngredient
import mekanism.api.recipes.ingredients.creator.IngredientCreatorAccess
import net.minecraft.network.FriendlyByteBuf
import net.minecraft.resources.ResourceLocation
import net.minecraft.util.GsonHelper
import net.minecraft.world.item.crafting.RecipeSerializer
import net.minecraft.world.item.crafting.RecipeType
import net.minecraftforge.fluids.FluidStack

/**
 * 熱分解クラッカー（Thermal Cracker）のJSONレシピを表すクラス。
 * MekanismRecipeを継承することで、MekanismのIngredientやパケット同期方式に準拠する。
 *
 * @property input 入力となる液体条件（単一流体・流体タグ・複数候補のいずれにも対応）
 * @property leftGasOutput 出力ガスタンク1（OUTPUT_1）へ生成されるガス
 * @property rightGasOutput 出力ガスタンク2（OUTPUT_2）へ生成されるガス
 * @property minTemperature 反応開始に必要な最低温度(K)
 * @property heatConsumption 1回の処理で吸熱消費する熱量
 */
class ThermalCrackingRecipe(
    id: ResourceLocation,
    val input: FluidStackIngredient,
    leftGasOutput: GasStack,
    rightGasOutput: GasStack,
    val minTemperature: Double,
    val heatConsumption: Double
) : MekanismRecipe(id) {

    // 外部からの意図しない変更を防ぐため内部ではコピーを保持する
    val leftGasOutput: GasStack = leftGasOutput.copy()
    val rightGasOutput: GasStack = rightGasOutput.copy()

    /**
     * 指定された液体スタックの「種類」がこのレシピに一致するかを判定する（量は無視する）。
     */
    fun matchesFluidType(fluidStack: FluidStack): Boolean {
        return input.testType(fluidStack)
    }

    /**
     * レシピ入力に一致する流体がゲーム内に1つも存在しない（空タグ等）場合にtrueを返す。
     */
    override fun isIncomplete(): Boolean = input.hasNoMatchingInstances()

    override fun write(buffer: FriendlyByteBuf) {
        input.write(buffer)
        leftGasOutput.writeToPacket(buffer)
        rightGasOutput.writeToPacket(buffer)
        buffer.writeDouble(minTemperature)
        buffer.writeDouble(heatConsumption)
    }

    override fun getSerializer(): RecipeSerializer<*> = ModRecipes.THERMAL_CRACKING_SERIALIZER.get()

    override fun getType(): RecipeType<*> = ModRecipes.THERMAL_CRACKING_TYPE.get()

    /**
     * JSONファイル ⇄ ThermalCrackingRecipe、およびサーバー・クライアント間パケットの相互変換を担うシリアライザ。
     */
    object Serializer : RecipeSerializer<ThermalCrackingRecipe> {

        // JSONキー名定数（KubeJSやデータパック記述時に使用するキー）
        const val KEY_MIN_TEMPERATURE = "minTemperature"
        const val KEY_HEAT_CONSUMPTION = "heatConsumption"

        // 800.0: JSONでminTemperatureが省略された場合のデフォルト最低温度(K)
        private const val DEFAULT_MIN_TEMP = 800.0
        // 50.0: JSONでheatConsumptionが省略された場合のデフォルト消費熱量
        private const val DEFAULT_HEAT_CONSUMPTION = 50.0

        override fun fromJson(recipeId: ResourceLocation, json: JsonObject): ThermalCrackingRecipe {
            // inputは単一オブジェクトまたは複数候補の配列のどちらでも読み込めるようにする
            val inputElement = if (GsonHelper.isArrayNode(json, JsonConstants.INPUT)) {
                GsonHelper.getAsJsonArray(json, JsonConstants.INPUT)
            } else {
                GsonHelper.getAsJsonObject(json, JsonConstants.INPUT)
            }
            val inputIngredient = IngredientCreatorAccess.fluid().deserialize(inputElement)
            val leftGas = SerializerHelper.getGasStack(json, JsonConstants.LEFT_GAS_OUTPUT)
            val rightGas = SerializerHelper.getGasStack(json, JsonConstants.RIGHT_GAS_OUTPUT)

            if (leftGas.isEmpty || rightGas.isEmpty) {
                throw JsonSyntaxException("Thermal cracking recipe outputs must not be empty.")
            }

            val minTemp = GsonHelper.getAsDouble(json, KEY_MIN_TEMPERATURE, DEFAULT_MIN_TEMP)
            val heatCost = GsonHelper.getAsDouble(json, KEY_HEAT_CONSUMPTION, DEFAULT_HEAT_CONSUMPTION)

            return ThermalCrackingRecipe(recipeId, inputIngredient, leftGas, rightGas, minTemp, heatCost)
        }

        override fun fromNetwork(recipeId: ResourceLocation, buffer: FriendlyByteBuf): ThermalCrackingRecipe {
            val inputIngredient = IngredientCreatorAccess.fluid().read(buffer)
            val leftGas = GasStack.readFromPacket(buffer)
            val rightGas = GasStack.readFromPacket(buffer)
            val minTemp = buffer.readDouble()
            val heatCost = buffer.readDouble()
            return ThermalCrackingRecipe(recipeId, inputIngredient, leftGas, rightGas, minTemp, heatCost)
        }

        override fun toNetwork(buffer: FriendlyByteBuf, recipe: ThermalCrackingRecipe) {
            recipe.write(buffer)
        }
    }
}
//by-Gemini