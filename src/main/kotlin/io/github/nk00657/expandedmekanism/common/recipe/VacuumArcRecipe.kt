package io.github.nk00657.expandedmekanism.common.recipe

import com.google.gson.JsonObject
import com.google.gson.JsonSyntaxException
import io.github.nk00657.expandedmekanism.registry.ModRecipes
import mekanism.api.JsonConstants
import mekanism.api.SerializerHelper
import mekanism.api.math.FloatingLong
import mekanism.api.recipes.MekanismRecipe
import mekanism.api.recipes.ingredients.ItemStackIngredient
import mekanism.api.recipes.ingredients.creator.IngredientCreatorAccess
import net.minecraft.network.FriendlyByteBuf
import net.minecraft.resources.ResourceLocation
import net.minecraft.util.GsonHelper
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.crafting.RecipeSerializer
import net.minecraft.world.item.crafting.RecipeType

/**
 * 真空アーク溶解炉（Vacuum Arc Furnace）のJSONレシピを表すクラス。
 * 高真空（空気残量が閾値以下）・超高温・アーク放電電力の3条件を満たした状態でのみ精錬を行う。
 */
class VacuumArcRecipe(
    id: ResourceLocation,
    val input: ItemStackIngredient,
    output: ItemStack,
    val minTemperature: Double,
    val maxAir: Long,
    val heatConsumption: Double,
    val duration: Int,
    energyMultiplier: FloatingLong
) : MekanismRecipe(id) {

    // 外部からの変更を防ぐためコピーを保持する
    val output: ItemStack = output.copy()
    val energyMultiplier: FloatingLong = energyMultiplier.copyAsConst()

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
        buffer.writeItem(output)
        buffer.writeDouble(minTemperature)
        buffer.writeVarLong(maxAir)
        buffer.writeDouble(heatConsumption)
        buffer.writeVarInt(duration)
        energyMultiplier.writeToBuffer(buffer)
    }

    override fun getSerializer(): RecipeSerializer<*> = ModRecipes.VACUUM_ARC_SERIALIZER.get()

    override fun getType(): RecipeType<*> = ModRecipes.VACUUM_ARC_TYPE.get()

    object Serializer : RecipeSerializer<VacuumArcRecipe> {

        const val KEY_INPUT = JsonConstants.INPUT
        const val KEY_OUTPUT = JsonConstants.OUTPUT
        const val KEY_MIN_TEMPERATURE = "minTemperature"
        const val KEY_MAX_AIR = "maxAir"
        const val KEY_HEAT_CONSUMPTION = "heatConsumption"
        const val KEY_DURATION = JsonConstants.DURATION
        const val KEY_ENERGY_MULTIPLIER = JsonConstants.ENERGY_MULTIPLIER

        // 1600.0: チタン真空アーク溶解向けの超高温基準(K)、50L: 許容空気残量上限(mB)
        // 200.0: 1回あたりの吸熱消費熱量(J)、120: 基本精錬所要時間(6秒)
        const val DEFAULT_MIN_TEMPERATURE = 1600.0
        const val DEFAULT_MAX_AIR = 50L
        const val DEFAULT_HEAT_CONSUMPTION = 200.0
        const val DEFAULT_DURATION = 120
        val DEFAULT_ENERGY_MULTIPLIER: FloatingLong = FloatingLong.ONE

        override fun fromJson(recipeId: ResourceLocation, json: JsonObject): VacuumArcRecipe {
            val inputElement = if (GsonHelper.isArrayNode(json, KEY_INPUT)) {
                GsonHelper.getAsJsonArray(json, KEY_INPUT)
            } else {
                GsonHelper.getAsJsonObject(json, KEY_INPUT)
            }
            val input = IngredientCreatorAccess.item().deserialize(inputElement)
            val output = SerializerHelper.getItemStack(json, KEY_OUTPUT)
            if (output.isEmpty) {
                throw JsonSyntaxException("Vacuum arc recipe '$KEY_OUTPUT' must not be empty.")
            }

            val minTemp = GsonHelper.getAsDouble(json, KEY_MIN_TEMPERATURE, DEFAULT_MIN_TEMPERATURE)
            val maxAir = GsonHelper.getAsLong(json, KEY_MAX_AIR, DEFAULT_MAX_AIR)
            if (maxAir < 0L) {
                throw JsonSyntaxException("Vacuum arc recipe '$KEY_MAX_AIR' must be non-negative.")
            }
            val heatCost = GsonHelper.getAsDouble(json, KEY_HEAT_CONSUMPTION, DEFAULT_HEAT_CONSUMPTION)
            val duration = GsonHelper.getAsInt(json, KEY_DURATION, DEFAULT_DURATION)
            if (duration <= 0) {
                throw JsonSyntaxException("Vacuum arc recipe '$KEY_DURATION' must be greater than zero.")
            }

            val energyMultiplier = if (json.has(KEY_ENERGY_MULTIPLIER)) {
                SerializerHelper.getFloatingLong(json, KEY_ENERGY_MULTIPLIER)
            } else {
                DEFAULT_ENERGY_MULTIPLIER
            }
            if (energyMultiplier.isZero) {
                throw JsonSyntaxException("Vacuum arc recipe '$KEY_ENERGY_MULTIPLIER' must be greater than zero.")
            }

            return VacuumArcRecipe(
                recipeId,
                input,
                output,
                minTemp,
                maxAir,
                heatCost,
                duration,
                energyMultiplier
            )
        }

        override fun fromNetwork(recipeId: ResourceLocation, buffer: FriendlyByteBuf): VacuumArcRecipe {
            val input = IngredientCreatorAccess.item().read(buffer)
            val output = buffer.readItem()
            val minTemp = buffer.readDouble()
            val maxAir = buffer.readVarLong()
            val heatCost = buffer.readDouble()
            val duration = buffer.readVarInt()
            val energyMultiplier = FloatingLong.readFromBuffer(buffer)
            return VacuumArcRecipe(
                recipeId,
                input,
                output,
                minTemp,
                maxAir,
                heatCost,
                duration,
                energyMultiplier
            )
        }

        override fun toNetwork(buffer: FriendlyByteBuf, recipe: VacuumArcRecipe) {
            recipe.write(buffer)
        }
    }
}
