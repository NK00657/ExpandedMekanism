package io.github.nk00657.expandedmekanism.common.recipe

import com.google.gson.JsonElement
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
 * 還元炉（Reduction Furnace）の汎用化学還元・反応JSONレシピを表すクラス。
 * ガス入力と流体入力（および任意のアイテム入力1枠）を高温・電力下で反応させ、アイテムおよび／または副生流体を出力する。
 */
class ReductionRecipe(
    id: ResourceLocation,
    val gasInput: GasStackIngredient,
    val fluidInput: FluidStackIngredient,
    itemOutput: ItemStack,
    fluidOutput: FluidStack,
    val minTemperature: Double,
    val heatConsumption: Double,
    val duration: Int,
    energyMultiplier: FloatingLong,
    // ADDED: バイヤー法等（ボーキサイト粉末＋塩水等）に対応するための任意アイテム入力
    val itemInput: ItemStackIngredient? = null
) : MekanismRecipe(id) {

    // 外部からの変更を防ぐため不変・コピーを保持する
    val itemOutput: ItemStack = if (itemOutput.isEmpty) ItemStack.EMPTY else itemOutput.copy()
    val fluidOutput: FluidStack = if (fluidOutput.isEmpty) FluidStack.EMPTY else fluidOutput.copy()
    val energyMultiplier: FloatingLong = energyMultiplier.copyAsConst()

    /**
     * 入力ガスの種類が一致するか判定する（タンク受け入れ判定用）。
     */
    fun matchesGasType(gas: Gas): Boolean = gasInput.testType(gas)

    /**
     * 入力流体の種類が一致するか判定する（タンク受け入れ判定用）。
     */
    fun matchesFluidType(fluidStack: FluidStack): Boolean = fluidInput.testType(fluidStack)

    /**
     * 入力アイテムの種類が一致するか判定する（スロット受け入れ判定用）。
     */
    fun matchesItemType(stack: ItemStack): Boolean =
        !stack.isEmpty && itemInput != null && itemInput.testType(stack)

    /**
     * 入力ガス・入力流体（・任意入力アイテム）のすべてがレシピ条件（種類・数量）を満たすか判定する。
     */
    fun matches(itemStack: ItemStack, gasStack: GasStack, fluidStack: FluidStack): Boolean {
        val itemOk = if (itemInput != null) {
            !itemStack.isEmpty && itemInput.test(itemStack)
        } else {
            itemStack.isEmpty
        }
        return itemOk && gasInput.test(gasStack) && fluidInput.test(fluidStack)
    }

    /**
     * 互換用：アイテム入力不要のレシピ向けにガス・流体条件のみを判定する。
     */
    fun matches(gasStack: GasStack, fluidStack: FluidStack): Boolean {
        return itemInput == null && gasInput.test(gasStack) && fluidInput.test(fluidStack)
    }

    override fun isIncomplete(): Boolean {
        return (itemInput != null && itemInput.hasNoMatchingInstances()) ||
            gasInput.hasNoMatchingInstances() ||
            fluidInput.hasNoMatchingInstances()
    }

    override fun write(buffer: FriendlyByteBuf) {
        gasInput.write(buffer)
        fluidInput.write(buffer)
        buffer.writeBoolean(itemInput != null)
        itemInput?.write(buffer)
        buffer.writeItem(itemOutput)
        fluidOutput.writeToPacket(buffer)
        buffer.writeDouble(minTemperature)
        buffer.writeDouble(heatConsumption)
        buffer.writeVarInt(duration)
        energyMultiplier.writeToBuffer(buffer)
    }

    override fun getSerializer(): RecipeSerializer<*> = ModRecipes.REDUCTION_SERIALIZER.get()

    override fun getType(): RecipeType<*> = ModRecipes.REDUCTION_TYPE.get()

    object Serializer : RecipeSerializer<ReductionRecipe> {

        const val KEY_GAS_INPUT = JsonConstants.GAS_INPUT
        const val KEY_FLUID_INPUT = JsonConstants.FLUID_INPUT
        const val KEY_ITEM_INPUT = JsonConstants.ITEM_INPUT
        const val KEY_ITEM_OUTPUT = JsonConstants.ITEM_OUTPUT
        const val KEY_FLUID_OUTPUT = JsonConstants.FLUID_OUTPUT
        const val KEY_MIN_TEMPERATURE = "minTemperature"
        const val KEY_HEAT_CONSUMPTION = "heatConsumption"
        const val KEY_DURATION = JsonConstants.DURATION
        const val KEY_ENERGY_MULTIPLIER = JsonConstants.ENERGY_MULTIPLIER

        // 800.0: クロール法等の化学還元反応の標準最低温度(K)、0.0: デフォルト消費熱量、100: 標準所要tick(5秒)
        const val DEFAULT_MIN_TEMPERATURE = 800.0
        const val DEFAULT_HEAT_CONSUMPTION = 0.0
        const val DEFAULT_DURATION = 100
        val DEFAULT_ENERGY_MULTIPLIER: FloatingLong = FloatingLong.ONE

        private fun readElement(json: JsonObject, key: String): JsonElement {
            return if (GsonHelper.isArrayNode(json, key)) {
                GsonHelper.getAsJsonArray(json, key)
            } else {
                GsonHelper.getAsJsonObject(json, key)
            }
        }

        override fun fromJson(recipeId: ResourceLocation, json: JsonObject): ReductionRecipe {
            val gasInput = IngredientCreatorAccess.gas().deserialize(readElement(json, KEY_GAS_INPUT))
            val fluidInput = IngredientCreatorAccess.fluid().deserialize(readElement(json, KEY_FLUID_INPUT))
            val itemInput = if (json.has(KEY_ITEM_INPUT)) {
                IngredientCreatorAccess.item().deserialize(readElement(json, KEY_ITEM_INPUT))
            } else {
                null
            }

            val itemOutput = if (json.has(KEY_ITEM_OUTPUT)) {
                SerializerHelper.getItemStack(json, KEY_ITEM_OUTPUT)
            } else {
                ItemStack.EMPTY
            }
            val fluidOutput = if (json.has(KEY_FLUID_OUTPUT)) {
                SerializerHelper.getFluidStack(json, KEY_FLUID_OUTPUT)
            } else {
                FluidStack.EMPTY
            }

            if (itemOutput.isEmpty && fluidOutput.isEmpty) {
                throw JsonSyntaxException("Reduction recipe must have at least one non-empty item or fluid output.")
            }

            val minTemp = GsonHelper.getAsDouble(json, KEY_MIN_TEMPERATURE, DEFAULT_MIN_TEMPERATURE)
            val heatCost = GsonHelper.getAsDouble(json, KEY_HEAT_CONSUMPTION, DEFAULT_HEAT_CONSUMPTION)
            val duration = GsonHelper.getAsInt(json, KEY_DURATION, DEFAULT_DURATION)
            if (duration <= 0) {
                throw JsonSyntaxException("Reduction recipe '$KEY_DURATION' must be greater than zero.")
            }

            val energyMultiplier = if (json.has(KEY_ENERGY_MULTIPLIER)) {
                SerializerHelper.getFloatingLong(json, KEY_ENERGY_MULTIPLIER)
            } else {
                DEFAULT_ENERGY_MULTIPLIER
            }
            if (energyMultiplier.isZero) {
                throw JsonSyntaxException("Reduction recipe '$KEY_ENERGY_MULTIPLIER' must be greater than zero.")
            }

            return ReductionRecipe(
                recipeId,
                gasInput,
                fluidInput,
                itemOutput,
                fluidOutput,
                minTemp,
                heatCost,
                duration,
                energyMultiplier,
                itemInput
            )
        }

        override fun fromNetwork(recipeId: ResourceLocation, buffer: FriendlyByteBuf): ReductionRecipe {
            val gasInput = IngredientCreatorAccess.gas().read(buffer)
            val fluidInput = IngredientCreatorAccess.fluid().read(buffer)
            val itemInput = if (buffer.readBoolean()) {
                IngredientCreatorAccess.item().read(buffer)
            } else {
                null
            }
            val itemOutput = buffer.readItem()
            val fluidOutput = FluidStack.readFromPacket(buffer)
            val minTemp = buffer.readDouble()
            val heatCost = buffer.readDouble()
            val duration = buffer.readVarInt()
            val energyMultiplier = FloatingLong.readFromBuffer(buffer)
            return ReductionRecipe(
                recipeId,
                gasInput,
                fluidInput,
                itemOutput,
                fluidOutput,
                minTemp,
                heatCost,
                duration,
                energyMultiplier,
                itemInput
            )
        }

        override fun toNetwork(buffer: FriendlyByteBuf, recipe: ReductionRecipe) {
            recipe.write(buffer)
        }
    }
}
