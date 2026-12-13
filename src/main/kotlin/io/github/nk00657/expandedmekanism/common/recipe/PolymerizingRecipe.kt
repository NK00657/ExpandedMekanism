package io.github.nk00657.expandedmekanism.common.recipe

import com.google.gson.JsonObject
import com.google.gson.JsonSyntaxException
import io.github.nk00657.expandedmekanism.registry.ModRecipes
import mekanism.api.JsonConstants
import mekanism.api.SerializerHelper
import mekanism.api.chemical.gas.Gas
import mekanism.api.chemical.gas.GasStack
import mekanism.api.math.FloatingLong
import mekanism.api.recipes.MekanismRecipe
import mekanism.api.recipes.ingredients.ChemicalStackIngredient.GasStackIngredient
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
 * 重合反応槽（Polymerizer）のJSONレシピを表すクラス。
 * 液体入力とガス入力を消費し、指定された基本所要時間・エネルギー倍率でアイテムを生成する。
 *
 * @property fluidInput 入力となる液体条件
 * @property gasInput 入力となるガス条件
 * @property output 生成されるアイテムスタック
 * @property duration 基本所要tick数（スピードアップグレード未装着時の処理時間）
 * @property energyMultiplier 機械の基本消費電力に対するエネルギー消費倍率
 */
class PolymerizingRecipe(
    id: ResourceLocation,
    val fluidInput: FluidStackIngredient,
    val gasInput: GasStackIngredient,
    output: ItemStack,
    val duration: Int,
    energyMultiplier: FloatingLong
) : MekanismRecipe(id) {

    // 外部からの意図しない変更を防ぐため、内部では不変・コピーを保持する
    val output: ItemStack = output.copy()
    val energyMultiplier: FloatingLong = energyMultiplier.copyAsConst()

    /**
     * 指定された液体スタックの「種類」がこのレシピの液体入力に一致するかを判定する（量は無視する）。
     */
    fun matchesFluidType(fluidStack: FluidStack): Boolean {
        return fluidInput.testType(fluidStack)
    }

    /**
     * 指定されたガススタックの「種類」がこのレシピのガス入力に一致するかを判定する（量は無視する）。
     */
    fun matchesGasType(gasStack: GasStack): Boolean {
        return gasInput.testType(gasStack)
    }

    /**
     * 指定されたガスの「種類」がこのレシピのガス入力に一致するかを判定する（ガスタンクの受け入れ判定用）。
     */
    fun matchesGasType(gas: Gas): Boolean {
        return gasInput.testType(gas)
    }

    /**
     * 指定された液体・ガスの種類と数量の両方がこのレシピの入力条件を満たすかを判定する。
     */
    fun matches(fluidStack: FluidStack, gasStack: GasStack): Boolean {
        return fluidInput.test(fluidStack) && gasInput.test(gasStack)
    }

    /**
     * レシピ入力に一致する流体またはガスがゲーム内に1つも存在しない場合にtrueを返す。
     */
    override fun isIncomplete(): Boolean {
        return fluidInput.hasNoMatchingInstances() || gasInput.hasNoMatchingInstances()
    }

    override fun write(buffer: FriendlyByteBuf) {
        fluidInput.write(buffer)
        gasInput.write(buffer)
        buffer.writeItem(output)
        buffer.writeVarInt(duration)
        energyMultiplier.writeToBuffer(buffer)
    }

    override fun getSerializer(): RecipeSerializer<*> = ModRecipes.POLYMERIZING_SERIALIZER.get()

    override fun getType(): RecipeType<*> = ModRecipes.POLYMERIZING_TYPE.get()

    /**
     * JSONファイル ⇄ PolymerizingRecipe、およびサーバー・クライアント間パケットの相互変換を担うシリアライザ。
     */
    object Serializer : RecipeSerializer<PolymerizingRecipe> {

        // JSONキー名定数
        const val KEY_FLUID_INPUT = JsonConstants.FLUID_INPUT
        const val KEY_GAS_INPUT = JsonConstants.GAS_INPUT
        const val KEY_OUTPUT = JsonConstants.OUTPUT
        const val KEY_DURATION = JsonConstants.DURATION
        const val KEY_ENERGY_MULTIPLIER = JsonConstants.ENERGY_MULTIPLIER

        // 100: JSONでdurationが省略された場合の基本所要tick数 (5秒 @ 20TPS)
        const val DEFAULT_DURATION = 100

        // 1.0: JSONでenergyMultiplierが省略された場合のデフォルトエネルギー消費倍率
        val DEFAULT_ENERGY_MULTIPLIER: FloatingLong = FloatingLong.ONE

        override fun fromJson(recipeId: ResourceLocation, json: JsonObject): PolymerizingRecipe {
            // fluidInput / gasInput は単一オブジェクトまたは複数候補配列のどちらでも読み込めるようにする
            val fluidElement = if (GsonHelper.isArrayNode(json, KEY_FLUID_INPUT)) {
                GsonHelper.getAsJsonArray(json, KEY_FLUID_INPUT)
            } else {
                GsonHelper.getAsJsonObject(json, KEY_FLUID_INPUT)
            }
            val fluidIngredient = IngredientCreatorAccess.fluid().deserialize(fluidElement)

            val gasElement = if (GsonHelper.isArrayNode(json, KEY_GAS_INPUT)) {
                GsonHelper.getAsJsonArray(json, KEY_GAS_INPUT)
            } else {
                GsonHelper.getAsJsonObject(json, KEY_GAS_INPUT)
            }
            val gasIngredient = IngredientCreatorAccess.gas().deserialize(gasElement)

            val outputStack = SerializerHelper.getItemStack(json, KEY_OUTPUT)
            if (outputStack.isEmpty) {
                throw JsonSyntaxException("Polymerizing recipe output must not be empty.")
            }

            val duration = GsonHelper.getAsInt(json, KEY_DURATION, DEFAULT_DURATION)
            if (duration <= 0) {
                throw JsonSyntaxException("Polymerizing recipe '$KEY_DURATION' must be greater than zero.")
            }

            val energyMultiplier = if (json.has(KEY_ENERGY_MULTIPLIER)) {
                SerializerHelper.getFloatingLong(json, KEY_ENERGY_MULTIPLIER)
            } else {
                DEFAULT_ENERGY_MULTIPLIER
            }
            if (energyMultiplier.isZero) {
                throw JsonSyntaxException("Polymerizing recipe '$KEY_ENERGY_MULTIPLIER' must be greater than zero.")
            }

            return PolymerizingRecipe(recipeId, fluidIngredient, gasIngredient, outputStack, duration, energyMultiplier)
        }

        override fun fromNetwork(recipeId: ResourceLocation, buffer: FriendlyByteBuf): PolymerizingRecipe {
            val fluidIngredient = IngredientCreatorAccess.fluid().read(buffer)
            val gasIngredient = IngredientCreatorAccess.gas().read(buffer)
            val outputStack = buffer.readItem()
            val duration = buffer.readVarInt()
            val energyMultiplier = FloatingLong.readFromBuffer(buffer)
            return PolymerizingRecipe(recipeId, fluidIngredient, gasIngredient, outputStack, duration, energyMultiplier)
        }

        override fun toNetwork(buffer: FriendlyByteBuf, recipe: PolymerizingRecipe) {
            recipe.write(buffer)
        }
    }
}
