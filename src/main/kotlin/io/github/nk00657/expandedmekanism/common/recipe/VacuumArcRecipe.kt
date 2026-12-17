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
// MODIFIED: 複数入力レシピ（1〜3個のItemStackIngredient）および順不同マッチングに対応
class VacuumArcRecipe(
    id: ResourceLocation,
    val inputs: List<ItemStackIngredient>,
    output: ItemStack,
    val minTemperature: Double,
    val maxAir: Long,
    val heatConsumption: Double,
    val duration: Int,
    energyMultiplier: FloatingLong
) : MekanismRecipe(id) {

    init {
        require(inputs.size in 1..MAX_INPUTS) {
            "VacuumArcRecipe requires 1 to $MAX_INPUTS inputs, got ${inputs.size}."
        }
    }

    // 後方互換用：単一入力を参照するコード向けに先頭入力を返す
    val input: ItemStackIngredient
        get() = inputs.first()

    // 外部からの変更を防ぐためコピーを保持する
    val output: ItemStack = output.copy()
    val energyMultiplier: FloatingLong = energyMultiplier.copyAsConst()

    /**
     * 入力アイテムの種類がレシピの少なくとも1つの材料に一致するか判定する（数量は無視）。
     */
    fun matchesItemType(stack: ItemStack): Boolean = !stack.isEmpty && inputs.any { it.testType(stack) }

    /**
     * 非空スロット群がレシピの全材料と種類ベース（数量無視）で1対1対応するか判定する。
     */
    fun matchesItemTypesExact(stacks: List<ItemStack>): Boolean {
        val nonEmpty = stacks.filter { !it.isEmpty }
        if (nonEmpty.size != inputs.size) return false
        return findMatchingAssignment(nonEmpty) { ingredient, stack -> ingredient.testType(stack) } != null
    }

    /**
     * 非空スロット群がレシピ材料の部分集合（投入途中状態）として種類ベースで一致するか判定する。
     */
    fun matchesItemTypesPartial(stacks: List<ItemStack>): Boolean {
        val nonEmpty = stacks.filter { !it.isEmpty }
        if (nonEmpty.isEmpty() || nonEmpty.size > inputs.size) return false
        return findMatchingAssignment(nonEmpty) { ingredient, stack -> ingredient.testType(stack) } != null
    }

    /**
     * 単一入力アイテムの種類・数量がレシピ条件を満たすか判定する（単一入力レシピ互換用）。
     */
    fun matches(stack: ItemStack): Boolean = inputs.size == 1 && inputs[0].test(stack)

    /**
     * 複数入力スロットに対して順不同でレシピ一致判定を行い、
     * 一致する場合は各スロットインデックスに対応する消費個数配列（空きスロットは0）を返す。不一致時はnull。
     */
    fun matchWithConsumption(stacks: List<ItemStack>): IntArray? {
        val nonEmptyIndices = mutableListOf<Int>()
        val nonEmptyStacks = mutableListOf<ItemStack>()
        for (i in stacks.indices) {
            val stack = stacks[i]
            if (!stack.isEmpty) {
                nonEmptyIndices.add(i)
                nonEmptyStacks.add(stack)
            }
        }
        // 余分なアイテムが入っている状態や材料不足のときは不一致とする
        if (nonEmptyStacks.size != inputs.size) return null

        val assignment = findMatchingAssignment(nonEmptyStacks) { ingredient, stack ->
            ingredient.test(stack) && ingredient.getNeededAmount(stack).toInt().let { needed ->
                needed > 0 && stack.count >= needed
            }
        } ?: return null

        val consumption = IntArray(stacks.size)
        for (i in nonEmptyIndices.indices) {
            val slotIdx = nonEmptyIndices[i]
            val ingredientIdx = assignment[i]
            consumption[slotIdx] = inputs[ingredientIdx].getNeededAmount(stacks[slotIdx]).toInt()
        }
        return consumption
    }

    /**
     * 複数入力スロットが種類・数量ともにレシピ条件を満たすか判定する。
     */
    fun matches(stacks: List<ItemStack>): Boolean = matchWithConsumption(stacks) != null

    /**
     * 非空スタック列とレシピ入力列の間に述語を満たす単射（1対1対応）が存在するか探索する共通ヘルパー。
     */
    private fun findMatchingAssignment(
        nonEmptyStacks: List<ItemStack>,
        predicate: (ItemStackIngredient, ItemStack) -> Boolean
    ): IntArray? {
        if (nonEmptyStacks.size > inputs.size) return null
        val usedInput = BooleanArray(inputs.size)
        val assignment = IntArray(nonEmptyStacks.size) { -1 }

        fun backtrack(stackIdx: Int): Boolean {
            if (stackIdx == nonEmptyStacks.size) return true
            val stack = nonEmptyStacks[stackIdx]
            for (inputIdx in inputs.indices) {
                if (!usedInput[inputIdx] && predicate(inputs[inputIdx], stack)) {
                    usedInput[inputIdx] = true
                    assignment[stackIdx] = inputIdx
                    if (backtrack(stackIdx + 1)) return true
                    usedInput[inputIdx] = false
                }
            }
            return false
        }

        return if (backtrack(0)) assignment else null
    }

    override fun isIncomplete(): Boolean = inputs.any { it.hasNoMatchingInstances() }

    override fun write(buffer: FriendlyByteBuf) {
        buffer.writeVarInt(inputs.size)
        inputs.forEach { it.write(buffer) }
        buffer.writeItem(output)
        buffer.writeDouble(minTemperature)
        buffer.writeVarLong(maxAir)
        buffer.writeDouble(heatConsumption)
        buffer.writeVarInt(duration)
        energyMultiplier.writeToBuffer(buffer)
    }

    override fun getSerializer(): RecipeSerializer<*> = ModRecipes.VACUUM_ARC_SERIALIZER.get()

    override fun getType(): RecipeType<*> = ModRecipes.VACUUM_ARC_TYPE.get()

    companion object {
        // 3: 真空アーク溶解炉の最大入力アイテムスロット数
        const val MAX_INPUTS = 3
    }

    object Serializer : RecipeSerializer<VacuumArcRecipe> {

        const val KEY_INPUT = JsonConstants.INPUT
        // ADDED: 複数入力配列キー（ingredients / inputs）のサポート
        const val KEY_INGREDIENTS = "ingredients"
        const val KEY_INPUTS = "inputs"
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

        private fun parseIngredientArray(json: JsonObject, key: String): List<ItemStackIngredient> {
            val array = GsonHelper.getAsJsonArray(json, key)
            if (array.size() == 0 || array.size() > MAX_INPUTS) {
                throw JsonSyntaxException("Vacuum arc recipe '$key' must contain 1 to $MAX_INPUTS ingredients.")
            }
            return array.map { element ->
                IngredientCreatorAccess.item().deserialize(element)
            }
        }

        override fun fromJson(recipeId: ResourceLocation, json: JsonObject): VacuumArcRecipe {
            val inputs = when {
                json.has(KEY_INGREDIENTS) -> parseIngredientArray(json, KEY_INGREDIENTS)
                json.has(KEY_INPUTS) -> parseIngredientArray(json, KEY_INPUTS)
                json.has(KEY_INPUT) -> {
                    val inputElement = if (GsonHelper.isArrayNode(json, KEY_INPUT)) {
                        GsonHelper.getAsJsonArray(json, KEY_INPUT)
                    } else {
                        GsonHelper.getAsJsonObject(json, KEY_INPUT)
                    }
                    listOf(IngredientCreatorAccess.item().deserialize(inputElement))
                }
                else -> throw JsonSyntaxException(
                    "Vacuum arc recipe requires '$KEY_INGREDIENTS', '$KEY_INPUTS', or '$KEY_INPUT'."
                )
            }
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
                inputs,
                output,
                minTemp,
                maxAir,
                heatCost,
                duration,
                energyMultiplier
            )
        }

        override fun fromNetwork(recipeId: ResourceLocation, buffer: FriendlyByteBuf): VacuumArcRecipe {
            val inputCount = buffer.readVarInt()
            if (inputCount <= 0 || inputCount > MAX_INPUTS) {
                throw IllegalStateException("Invalid vacuum arc recipe input count from network: $inputCount")
            }
            val inputs = List(inputCount) { IngredientCreatorAccess.item().read(buffer) }
            val output = buffer.readItem()
            val minTemp = buffer.readDouble()
            val maxAir = buffer.readVarLong()
            val heatCost = buffer.readDouble()
            val duration = buffer.readVarInt()
            val energyMultiplier = FloatingLong.readFromBuffer(buffer)
            return VacuumArcRecipe(
                recipeId,
                inputs,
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
