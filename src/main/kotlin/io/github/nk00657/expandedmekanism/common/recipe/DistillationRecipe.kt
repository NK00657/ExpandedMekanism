package io.github.nk00657.expandedmekanism.common.recipe

import com.google.gson.JsonObject
import com.google.gson.JsonSyntaxException
import io.github.nk00657.expandedmekanism.registry.ModRecipes
import mekanism.api.JsonConstants
import mekanism.api.SerializerHelper
import mekanism.api.recipes.MekanismRecipe
import mekanism.api.recipes.ingredients.FluidStackIngredient
import mekanism.api.recipes.ingredients.creator.IngredientCreatorAccess
import net.minecraft.network.FriendlyByteBuf
import net.minecraft.resources.ResourceLocation
import net.minecraft.util.GsonHelper
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.crafting.RecipeSerializer
import net.minecraft.world.item.crafting.RecipeType
import net.minecraftforge.fluids.FluidStack

/**
 * 蒸留塔（Distillation Controller）のJSONレシピを表すクラス。
 * MekanismRecipeを継承し、入力流体・温度条件・各段の出力流体・アイテム出力を定義する。
 *
 * @property input 入力となる液体条件
 * @property fluidOutputs 各段（下から0..5段目）に出力する液体リスト（空の要素はその段に出力しない）
 * @property itemOutput アイテム出力スロットへ生成されるアイテム（不要な場合はItemStack.EMPTY）
 * @property minTemperature 処理を開始するために必要な最低温度(K)
 * @property maxTemperature このレシピが有効な上限温度(K)（この温度未満で有効、nullの場合は上限なし）
 * @property heatConsumption 1回の処理で吸熱消費する熱量（デフォルト0.0）
 */
class DistillationRecipe(
    id: ResourceLocation,
    val input: FluidStackIngredient,
    fluidOutputs: List<FluidStack>,
    itemOutput: ItemStack,
    val minTemperature: Double,
    val maxTemperature: Double?,
    val heatConsumption: Double
) : MekanismRecipe(id) {

    // 外部からの意図しない変更を防ぐため、内部では各スタックのコピーを保持する
    val fluidOutputs: List<FluidStack> = fluidOutputs.map { if (it.isEmpty) FluidStack.EMPTY else it.copy() }
    val itemOutput: ItemStack = if (itemOutput.isEmpty) ItemStack.EMPTY else itemOutput.copy()

    /**
     * 指定された液体スタックの「種類」がこのレシピの入力条件に一致するかを判定する（量は無視する）。
     */
    fun matchesFluidType(fluidStack: FluidStack): Boolean {
        return input.testType(fluidStack)
    }

    /**
     * 現在の機械温度がこのレシピの有効温度帯（minTemperature以上、かつmaxTemperature未満）に収まるかを判定する。
     */
    fun matchesTemperature(temperature: Double): Boolean {
        return temperature >= minTemperature && (maxTemperature == null || temperature < maxTemperature)
    }

    /**
     * レシピ入力に一致する流体がゲーム内に1つも存在しない場合にtrueを返す。
     */
    override fun isIncomplete(): Boolean = input.hasNoMatchingInstances()

    override fun write(buffer: FriendlyByteBuf) {
        input.write(buffer)
        buffer.writeVarInt(fluidOutputs.size)
        for (fluidOutput in fluidOutputs) {
            fluidOutput.writeToPacket(buffer)
        }
        buffer.writeItem(itemOutput)
        buffer.writeDouble(minTemperature)
        buffer.writeBoolean(maxTemperature != null)
        if (maxTemperature != null) {
            buffer.writeDouble(maxTemperature)
        }
        buffer.writeDouble(heatConsumption)
    }

    override fun getSerializer(): RecipeSerializer<*> = ModRecipes.DISTILLATION_SERIALIZER.get()

    override fun getType(): RecipeType<*> = ModRecipes.DISTILLATION_TYPE.get()

    /**
     * JSONファイル ⇄ DistillationRecipe、およびサーバー・クライアント間パケットの相互変換を担うシリアライザ。
     */
    object Serializer : RecipeSerializer<DistillationRecipe> {

        // JSONキー名定数
        const val KEY_FLUID_OUTPUTS = "fluidOutputs"
        const val KEY_ITEM_OUTPUT = JsonConstants.ITEM_OUTPUT
        const val KEY_MIN_TEMPERATURE = "minTemperature"
        const val KEY_MAX_TEMPERATURE = "maxTemperature"
        const val KEY_HEAT_CONSUMPTION = "heatConsumption"

        // 6: 蒸留塔の出力流体タンク段数（アスファルト〜ガソリンまでの6段）
        const val MAX_FLUID_OUTPUT_COUNT = 6

        // 600.0: JSONでminTemperatureが省略された場合のデフォルト最低温度(K)
        private const val DEFAULT_MIN_TEMP = 600.0

        // 0.0: JSONでheatConsumptionが省略された場合のデフォルト消費熱量
        private const val DEFAULT_HEAT_CONSUMPTION = 0.0

        override fun fromJson(recipeId: ResourceLocation, json: JsonObject): DistillationRecipe {
            // inputは単一オブジェクトまたは複数候補の配列のどちらでも読み込めるようにする
            val inputElement = if (GsonHelper.isArrayNode(json, JsonConstants.INPUT)) {
                GsonHelper.getAsJsonArray(json, JsonConstants.INPUT)
            } else {
                GsonHelper.getAsJsonObject(json, JsonConstants.INPUT)
            }
            val inputIngredient = IngredientCreatorAccess.fluid().deserialize(inputElement)

            // fluidOutputsは省略可能（アイテムのみを出力する高温レシピ等のため）
            val fluidOutputs = mutableListOf<FluidStack>()
            if (json.has(KEY_FLUID_OUTPUTS)) {
                val outputsArray = GsonHelper.getAsJsonArray(json, KEY_FLUID_OUTPUTS)
                if (outputsArray.size() > MAX_FLUID_OUTPUT_COUNT) {
                    throw JsonSyntaxException(
                        "Distillation recipe cannot have more than $MAX_FLUID_OUTPUT_COUNT fluid outputs."
                    )
                }
                for (element in outputsArray) {
                    if (!element.isJsonObject) {
                        throw JsonSyntaxException("Each entry in '$KEY_FLUID_OUTPUTS' must be a JSON object.")
                    }
                    val obj = element.asJsonObject
                    // 空オブジェクト {} は該当段への出力なし（スキップ）として扱う
                    if (obj.entrySet().isEmpty()) {
                        fluidOutputs.add(FluidStack.EMPTY)
                    } else {
                        fluidOutputs.add(SerializerHelper.deserializeFluid(obj))
                    }
                }
            }

            // itemOutputも省略可能（液体のみを出力する通常蒸留レシピ等のため）
            val itemOutput = if (json.has(KEY_ITEM_OUTPUT)) {
                val parsed = SerializerHelper.getItemStack(json, KEY_ITEM_OUTPUT)
                if (parsed.isEmpty) {
                    throw JsonSyntaxException("Distillation recipe '$KEY_ITEM_OUTPUT' must not be empty if defined.")
                }
                parsed
            } else {
                ItemStack.EMPTY
            }

            if (fluidOutputs.all { it.isEmpty } && itemOutput.isEmpty) {
                throw JsonSyntaxException("Distillation recipe must have at least one fluid or item output.")
            }

            val minTemp = GsonHelper.getAsDouble(json, KEY_MIN_TEMPERATURE, DEFAULT_MIN_TEMP)
            val maxTemp = if (json.has(KEY_MAX_TEMPERATURE)) {
                GsonHelper.getAsDouble(json, KEY_MAX_TEMPERATURE)
            } else {
                null
            }
            if (maxTemp != null && maxTemp <= minTemp) {
                throw JsonSyntaxException(
                    "Distillation recipe '$KEY_MAX_TEMPERATURE' ($maxTemp) must be greater than '$KEY_MIN_TEMPERATURE' ($minTemp)."
                )
            }

            val heatCost = GsonHelper.getAsDouble(json, KEY_HEAT_CONSUMPTION, DEFAULT_HEAT_CONSUMPTION)

            return DistillationRecipe(
                recipeId,
                inputIngredient,
                fluidOutputs,
                itemOutput,
                minTemp,
                maxTemp,
                heatCost
            )
        }

        override fun fromNetwork(recipeId: ResourceLocation, buffer: FriendlyByteBuf): DistillationRecipe {
            val inputIngredient = IngredientCreatorAccess.fluid().read(buffer)
            val outputCount = buffer.readVarInt()
            val fluidOutputs = List(outputCount) { FluidStack.readFromPacket(buffer) }
            val itemOutput = buffer.readItem()
            val minTemp = buffer.readDouble()
            val hasMaxTemp = buffer.readBoolean()
            val maxTemp = if (hasMaxTemp) buffer.readDouble() else null
            val heatCost = buffer.readDouble()

            return DistillationRecipe(
                recipeId,
                inputIngredient,
                fluidOutputs,
                itemOutput,
                minTemp,
                maxTemp,
                heatCost
            )
        }

        override fun toNetwork(buffer: FriendlyByteBuf, recipe: DistillationRecipe) {
            recipe.write(buffer)
        }
    }
}
