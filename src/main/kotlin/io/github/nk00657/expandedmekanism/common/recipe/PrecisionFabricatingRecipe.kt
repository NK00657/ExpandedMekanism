package io.github.nk00657.expandedmekanism.common.recipe

import com.google.gson.JsonElement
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
import net.minecraft.world.item.crafting.Ingredient
import net.minecraft.world.item.crafting.RecipeSerializer
import net.minecraft.world.item.crafting.RecipeType

/**
 * 真空精密加工機（Precision Fabricator）のJSONレシピを表すクラス。
 * 最大4種類のアイテム入力（順不同）を受け取り、高真空状態（内部空気残量が閾値以下）および
 * 電力供給下で精密加工を行い、1個のアイテムを出力する。
 */
class PrecisionFabricatingRecipe(
    id: ResourceLocation,
    val inputs: List<ItemStackIngredient>,
    output: ItemStack,
    val maxAir: Long,
    val duration: Int,
    energyMultiplier: FloatingLong
) : MekanismRecipe(id) {

    init {
        require(inputs.size in 1..MAX_INPUTS) {
            "PrecisionFabricatingRecipe requires 1 to $MAX_INPUTS inputs, got ${inputs.size}."
        }
    }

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
        buffer.writeVarLong(maxAir)
        buffer.writeVarInt(duration)
        energyMultiplier.writeToBuffer(buffer)
    }

    override fun getSerializer(): RecipeSerializer<*> = ModRecipes.PRECISION_FABRICATING_SERIALIZER.get()

    override fun getType(): RecipeType<*> = ModRecipes.PRECISION_FABRICATING_TYPE.get()

    companion object {
        // 4: 真空精密加工機の最大入力アイテムスロット数
        const val MAX_INPUTS = 4
    }

    object Serializer : RecipeSerializer<PrecisionFabricatingRecipe> {

        const val KEY_INGREDIENTS = "ingredients"
        const val KEY_OUTPUT = JsonConstants.OUTPUT
        const val KEY_MAX_AIR = "maxAir"
        const val KEY_DURATION = JsonConstants.DURATION
        const val KEY_ENERGY_MULTIPLIER = JsonConstants.ENERGY_MULTIPLIER

        // 50L: 許容空気残量上限(mB)、200: 基本加工所要時間(10秒 @ 20TPS)、1.0: 基本消費電力倍率
        const val DEFAULT_MAX_AIR = 50L
        const val DEFAULT_DURATION = 200
        val DEFAULT_ENERGY_MULTIPLIER: FloatingLong = FloatingLong.ONE

        /**
         * Mekanism ItemStackIngredient形式（{"ingredient": ...}）と素のForge Ingredient形式（{"item"/"tag": ...}）の
         * 両方を受け入れられるようにデシリアライズする。
         */
        private fun deserializeIngredient(element: JsonElement): ItemStackIngredient {
            if (element.isJsonObject) {
                val obj = element.asJsonObject
                if (!obj.has("ingredient") && (obj.has("item") || obj.has("tag"))) {
                    val amount = GsonHelper.getAsInt(obj, "amount", 1)
                    return IngredientCreatorAccess.item().from(Ingredient.fromJson(obj), amount)
                }
            }
            return IngredientCreatorAccess.item().deserialize(element)
        }

        private fun parseIngredientArray(json: JsonObject, key: String): List<ItemStackIngredient> {
            val array = GsonHelper.getAsJsonArray(json, key)
            if (array.size() == 0 || array.size() > MAX_INPUTS) {
                throw JsonSyntaxException(
                    "Precision fabricating recipe '$key' must contain 1 to $MAX_INPUTS ingredients."
                )
            }
            return array.map(::deserializeIngredient)
        }

        override fun fromJson(recipeId: ResourceLocation, json: JsonObject): PrecisionFabricatingRecipe {
            if (!json.has(KEY_INGREDIENTS)) {
                throw JsonSyntaxException("Precision fabricating recipe requires '$KEY_INGREDIENTS' array.")
            }
            val inputs = parseIngredientArray(json, KEY_INGREDIENTS)
            val output = SerializerHelper.getItemStack(json, KEY_OUTPUT)
            if (output.isEmpty) {
                throw JsonSyntaxException("Precision fabricating recipe '$KEY_OUTPUT' must not be empty.")
            }

            val maxAir = GsonHelper.getAsLong(json, KEY_MAX_AIR, DEFAULT_MAX_AIR)
            if (maxAir < 0L) {
                throw JsonSyntaxException("Precision fabricating recipe '$KEY_MAX_AIR' must be non-negative.")
            }
            val duration = GsonHelper.getAsInt(json, KEY_DURATION, DEFAULT_DURATION)
            if (duration <= 0) {
                throw JsonSyntaxException("Precision fabricating recipe '$KEY_DURATION' must be greater than zero.")
            }

            val energyMultiplier = if (json.has(KEY_ENERGY_MULTIPLIER)) {
                SerializerHelper.getFloatingLong(json, KEY_ENERGY_MULTIPLIER)
            } else {
                DEFAULT_ENERGY_MULTIPLIER
            }
            if (energyMultiplier.isZero) {
                throw JsonSyntaxException("Precision fabricating recipe '$KEY_ENERGY_MULTIPLIER' must be greater than zero.")
            }

            return PrecisionFabricatingRecipe(
                recipeId,
                inputs,
                output,
                maxAir,
                duration,
                energyMultiplier
            )
        }

        override fun fromNetwork(recipeId: ResourceLocation, buffer: FriendlyByteBuf): PrecisionFabricatingRecipe {
            val inputCount = buffer.readVarInt()
            if (inputCount <= 0 || inputCount > MAX_INPUTS) {
                throw IllegalStateException("Invalid precision fabricating recipe input count from network: $inputCount")
            }
            val inputs = List(inputCount) { IngredientCreatorAccess.item().read(buffer) }
            val output = buffer.readItem()
            val maxAir = buffer.readVarLong()
            val duration = buffer.readVarInt()
            val energyMultiplier = FloatingLong.readFromBuffer(buffer)
            return PrecisionFabricatingRecipe(
                recipeId,
                inputs,
                output,
                maxAir,
                duration,
                energyMultiplier
            )
        }

        override fun toNetwork(buffer: FriendlyByteBuf, recipe: PrecisionFabricatingRecipe) {
            recipe.write(buffer)
        }
    }
}
