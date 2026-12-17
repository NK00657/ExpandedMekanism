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
import net.minecraft.world.item.crafting.Ingredient
import net.minecraft.world.item.crafting.RecipeSerializer
import net.minecraft.world.item.crafting.RecipeType
import net.minecraftforge.fluids.FluidStack

/**
 * 高温電解槽（High-Temperature Electrolyzer）の汎用JSONレシピを表すクラス。
 * 入力（主アイテム0〜2個・触媒アイテム任意1個・流体任意1個・ガス任意1個）を
 * 高温（minTemperature以上）および高電力条件下で電解し、
 * 出力（アイテム・流体・ガスのうち1つ以上）を生成する。
 *
 * 触媒（catalystInput）には確率消費率（catalystConsumeChance: 0.0〜1.0）を指定でき、
 * 0.0 の場合は完全非消費の触媒、0.0 < p < 1.0 の場合は一定確率での少消費として振る舞う。
 */
class HighTempElectrolysisRecipe(
    id: ResourceLocation,
    val itemInputs: List<ItemStackIngredient>,
    val catalystInput: ItemStackIngredient?,
    val catalystConsumeChance: Double,
    val fluidInput: FluidStackIngredient?,
    val gasInput: GasStackIngredient?,
    itemOutput: ItemStack,
    fluidOutput: FluidStack,
    gasOutput: GasStack,
    val minTemperature: Double,
    val heatConsumption: Double,
    val duration: Int,
    energyMultiplier: FloatingLong
) : MekanismRecipe(id) {

    init {
        require(itemInputs.size in 0..MAX_ITEM_INPUTS) {
            "HighTempElectrolysisRecipe supports 0 to $MAX_ITEM_INPUTS main item inputs, got ${itemInputs.size}."
        }
        require(catalystConsumeChance in 0.0..1.0) {
            "HighTempElectrolysisRecipe catalystConsumeChance must be in 0.0..1.0, got $catalystConsumeChance."
        }
        require(itemInputs.isNotEmpty() || catalystInput != null || fluidInput != null || gasInput != null) {
            "HighTempElectrolysisRecipe must define at least one input."
        }
        require(!itemOutput.isEmpty || !fluidOutput.isEmpty || !gasOutput.isEmpty) {
            "HighTempElectrolysisRecipe must define at least one non-empty output."
        }
        require(duration > 0) {
            "HighTempElectrolysisRecipe duration must be greater than zero."
        }
        require(!energyMultiplier.isZero) {
            "HighTempElectrolysisRecipe energyMultiplier must be greater than zero."
        }
    }

    // 外部からの変更を防ぐため不変・コピーを保持する
    val itemOutput: ItemStack = if (itemOutput.isEmpty) ItemStack.EMPTY else itemOutput.copy()
    val fluidOutput: FluidStack = if (fluidOutput.isEmpty) FluidStack.EMPTY else fluidOutput.copy()
    val gasOutput: GasStack = if (gasOutput.isEmpty) GasStack.EMPTY else gasOutput.copy()
    val energyMultiplier: FloatingLong = energyMultiplier.copyAsConst()

    /**
     * 複数レシピ候補から優先度を判定するスコア（入力要素数が多い厳密レシピを優先する）。
     */
    val inputSpecificityScore: Int
        get() = itemInputs.size +
            (if (catalystInput != null) 1 else 0) +
            (if (fluidInput != null) 1 else 0) +
            (if (gasInput != null) 1 else 0)

    /**
     * 指定アイテムが主入力材料のいずれかに一致するか判定する（スロット受け入れ判定用）。
     */
    fun matchesMainItemType(stack: ItemStack): Boolean =
        !stack.isEmpty && itemInputs.any { it.testType(stack) }

    /**
     * 指定アイテムが触媒入力に一致するか判定する（触媒スロット受け入れ判定用）。
     */
    fun matchesCatalystItemType(stack: ItemStack): Boolean =
        !stack.isEmpty && catalystInput != null && catalystInput.testType(stack)

    /**
     * 指定流体が流体入力に一致するか判定する（タンク受け入れ判定用）。
     */
    fun matchesFluidType(fluidStack: FluidStack): Boolean =
        !fluidStack.isEmpty && fluidInput != null && fluidInput.testType(fluidStack)

    /**
     * 指定ガスがガス入力に一致するか判定する（ガスタンク受け入れ判定用）。
     */
    fun matchesGasType(gas: Gas): Boolean =
        !gas.isEmptyType && gasInput != null && gasInput.testType(gas)

    /**
     * GUI温度表示用：現在の全スロット・タンク入力に種類ベースで整合（途中投入を含む）しているか判定する。
     */
    fun matchesDisplayPartial(
        mainStacks: List<ItemStack>,
        catalystStack: ItemStack,
        fluidStack: FluidStack,
        gasStack: GasStack
    ): Boolean {
        val nonEmptyMain = mainStacks.filter { !it.isEmpty }
        if (nonEmptyMain.size > itemInputs.size) return false
        if (nonEmptyMain.isNotEmpty()) {
            val assigned = findMainAssignment(nonEmptyMain) { ingredient, stack -> ingredient.testType(stack) }
            if (assigned == null) return false
        }
        // 各補助・流体・ガス入力について、値が入っているなら種類一致を確認し、全ての入力が同時に空でない場合のみ候補とする
        if (!catalystStack.isEmpty && (catalystInput == null || !catalystInput.testType(catalystStack))) return false
        if (!fluidStack.isEmpty && fluidInput != null && !fluidInput.testType(fluidStack)) return false
        if (!gasStack.isEmpty && gasInput != null && !gasInput.testType(gasStack)) return false

        val hasRelevantFluid = !fluidStack.isEmpty && fluidInput != null
        val hasRelevantGas = !gasStack.isEmpty && gasInput != null
        return nonEmptyMain.isNotEmpty() || !catalystStack.isEmpty || hasRelevantFluid || hasRelevantGas
    }

    /**
     * 全入力スロット・タンクに対して種類・数量の両方が条件を満たすか判定する。
     * 一致時は各主入力スロットに対応する消費個数配列を返し、不一致時はnullを返す。
     */
    fun matchWithConsumption(
        mainStacks: List<ItemStack>,
        catalystStack: ItemStack,
        fluidStack: FluidStack,
        gasStack: GasStack
    ): IntArray? {
        val mainConsumption = matchMainItemsWithConsumption(mainStacks) ?: return null

        if (catalystInput != null) {
            if (catalystStack.isEmpty || !catalystInput.test(catalystStack)) return null
            val catalystNeeded = catalystInput.getNeededAmount(catalystStack).toInt()
            if (catalystNeeded <= 0 || catalystStack.count < catalystNeeded) return null
        }

        if (fluidInput != null) {
            if (fluidStack.isEmpty || !fluidInput.test(fluidStack)) return null
            val fluidNeeded = fluidInput.getNeededAmount(fluidStack).toInt()
            if (fluidNeeded <= 0 || fluidStack.amount < fluidNeeded) return null
        }

        if (gasInput != null) {
            if (gasStack.isEmpty || !gasInput.test(gasStack)) return null
            val gasNeeded = gasInput.getNeededAmount(gasStack)
            if (gasNeeded <= 0L || gasStack.amount < gasNeeded) return null
        }

        return mainConsumption
    }

    private fun matchMainItemsWithConsumption(mainStacks: List<ItemStack>): IntArray? {
        val nonEmptyIndices = mutableListOf<Int>()
        val nonEmptyStacks = mutableListOf<ItemStack>()
        for (i in mainStacks.indices) {
            val stack = mainStacks[i]
            if (!stack.isEmpty) {
                nonEmptyIndices.add(i)
                nonEmptyStacks.add(stack)
            }
        }
        // 主入力数と非空スロット数が一致しない場合（不足・余剰混入）は不一致とする
        if (nonEmptyStacks.size != itemInputs.size) return null
        if (itemInputs.isEmpty()) return IntArray(mainStacks.size)

        val assignment = findMainAssignment(nonEmptyStacks) { ingredient, stack ->
            ingredient.test(stack) && ingredient.getNeededAmount(stack).toInt().let { needed ->
                needed > 0 && stack.count >= needed
            }
        } ?: return null

        val consumption = IntArray(mainStacks.size)
        for (i in nonEmptyIndices.indices) {
            val slotIdx = nonEmptyIndices[i]
            val ingredientIdx = assignment[i]
            consumption[slotIdx] = itemInputs[ingredientIdx].getNeededAmount(mainStacks[slotIdx]).toInt()
        }
        return consumption
    }

    /**
     * 主入力アイテムを順不同で1対1対応させるバックトラック探索ヘルパー。
     */
    private fun findMainAssignment(
        nonEmptyStacks: List<ItemStack>,
        predicate: (ItemStackIngredient, ItemStack) -> Boolean
    ): IntArray? {
        if (nonEmptyStacks.size > itemInputs.size) return null
        val usedInput = BooleanArray(itemInputs.size)
        val assignment = IntArray(nonEmptyStacks.size) { -1 }

        fun backtrack(stackIdx: Int): Boolean {
            if (stackIdx == nonEmptyStacks.size) return true
            val stack = nonEmptyStacks[stackIdx]
            for (inputIdx in itemInputs.indices) {
                if (!usedInput[inputIdx] && predicate(itemInputs[inputIdx], stack)) {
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

    override fun isIncomplete(): Boolean {
        return itemInputs.any { it.hasNoMatchingInstances() } ||
            (catalystInput != null && catalystInput.hasNoMatchingInstances()) ||
            (fluidInput != null && fluidInput.hasNoMatchingInstances()) ||
            (gasInput != null && gasInput.hasNoMatchingInstances())
    }

    override fun write(buffer: FriendlyByteBuf) {
        buffer.writeVarInt(itemInputs.size)
        itemInputs.forEach { it.write(buffer) }

        buffer.writeBoolean(catalystInput != null)
        catalystInput?.write(buffer)
        buffer.writeDouble(catalystConsumeChance)

        buffer.writeBoolean(fluidInput != null)
        fluidInput?.write(buffer)

        buffer.writeBoolean(gasInput != null)
        gasInput?.write(buffer)

        buffer.writeItem(itemOutput)
        fluidOutput.writeToPacket(buffer)
        gasOutput.writeToPacket(buffer)

        buffer.writeDouble(minTemperature)
        buffer.writeDouble(heatConsumption)
        buffer.writeVarInt(duration)
        energyMultiplier.writeToBuffer(buffer)
    }

    override fun getSerializer(): RecipeSerializer<*> = ModRecipes.HIGH_TEMP_ELECTROLYSIS_SERIALIZER.get()

    override fun getType(): RecipeType<*> = ModRecipes.HIGH_TEMP_ELECTROLYSIS_TYPE.get()

    companion object {
        // 2: 高温電解槽の主アイテム入力最大スロット数
        const val MAX_ITEM_INPUTS = 2
    }

    object Serializer : RecipeSerializer<HighTempElectrolysisRecipe> {

        const val KEY_ITEM_INPUTS = "itemInputs"
        const val KEY_INGREDIENTS = "ingredients"
        const val KEY_ITEM_INPUT = "itemInput"
        const val KEY_CATALYST_INPUT = "catalystInput"
        const val KEY_CATALYST_CONSUME_CHANCE = "catalystConsumeChance"
        const val KEY_FLUID_INPUT = JsonConstants.FLUID_INPUT
        const val KEY_GAS_INPUT = JsonConstants.GAS_INPUT
        const val KEY_ITEM_OUTPUT = JsonConstants.ITEM_OUTPUT
        const val KEY_FLUID_OUTPUT = JsonConstants.FLUID_OUTPUT
        const val KEY_GAS_OUTPUT = JsonConstants.GAS_OUTPUT
        const val KEY_MIN_TEMPERATURE = "minTemperature"
        const val KEY_HEAT_CONSUMPTION = "heatConsumption"
        const val KEY_DURATION = JsonConstants.DURATION
        const val KEY_ENERGY_MULTIPLIER = JsonConstants.ENERGY_MULTIPLIER

        // 1000.0: 溶融塩電解の標準最低温度(K)、150.0: 標準消費熱量(J)、100: 標準電解時間(5秒)、1.0: 基本電力倍率
        const val DEFAULT_MIN_TEMPERATURE = 1000.0
        const val DEFAULT_HEAT_CONSUMPTION = 150.0
        const val DEFAULT_DURATION = 100
        const val DEFAULT_CATALYST_CONSUME_CHANCE = 0.0
        val DEFAULT_ENERGY_MULTIPLIER: FloatingLong = FloatingLong.ONE

        private fun readElement(json: JsonObject, key: String): JsonElement {
            return if (GsonHelper.isArrayNode(json, key)) {
                GsonHelper.getAsJsonArray(json, key)
            } else {
                GsonHelper.getAsJsonObject(json, key)
            }
        }

        /**
         * Mekanism形式({"ingredient": ...})とForge素Ingredient形式({"item"/"tag": ...})の両方を許容する。
         */
        private fun deserializeItemIngredient(element: JsonElement): ItemStackIngredient {
            if (element.isJsonObject) {
                val obj = element.asJsonObject
                if (!obj.has("ingredient") && (obj.has("item") || obj.has("tag"))) {
                    val amount = GsonHelper.getAsInt(obj, "amount", 1)
                    return IngredientCreatorAccess.item().from(Ingredient.fromJson(obj), amount)
                }
            }
            return IngredientCreatorAccess.item().deserialize(element)
        }

        override fun fromJson(recipeId: ResourceLocation, json: JsonObject): HighTempElectrolysisRecipe {
            val itemInputs: List<ItemStackIngredient> = when {
                json.has(KEY_ITEM_INPUTS) -> {
                    val array = GsonHelper.getAsJsonArray(json, KEY_ITEM_INPUTS)
                    if (array.size() > MAX_ITEM_INPUTS) {
                        throw JsonSyntaxException("High-temp electrolysis recipe '$KEY_ITEM_INPUTS' allows at most $MAX_ITEM_INPUTS items.")
                    }
                    array.map(::deserializeItemIngredient)
                }
                json.has(KEY_INGREDIENTS) -> {
                    val array = GsonHelper.getAsJsonArray(json, KEY_INGREDIENTS)
                    if (array.size() > MAX_ITEM_INPUTS) {
                        throw JsonSyntaxException("High-temp electrolysis recipe '$KEY_INGREDIENTS' allows at most $MAX_ITEM_INPUTS items.")
                    }
                    array.map(::deserializeItemIngredient)
                }
                json.has(KEY_ITEM_INPUT) -> listOf(deserializeItemIngredient(readElement(json, KEY_ITEM_INPUT)))
                else -> emptyList()
            }

            val catalystInput = if (json.has(KEY_CATALYST_INPUT)) {
                deserializeItemIngredient(readElement(json, KEY_CATALYST_INPUT))
            } else {
                null
            }
            val catalystConsumeChance = GsonHelper.getAsDouble(
                json,
                KEY_CATALYST_CONSUME_CHANCE,
                DEFAULT_CATALYST_CONSUME_CHANCE
            )
            if (catalystConsumeChance < 0.0 || catalystConsumeChance > 1.0) {
                throw JsonSyntaxException("High-temp electrolysis recipe '$KEY_CATALYST_CONSUME_CHANCE' must be in 0.0..1.0.")
            }

            val fluidInput = if (json.has(KEY_FLUID_INPUT)) {
                IngredientCreatorAccess.fluid().deserialize(readElement(json, KEY_FLUID_INPUT))
            } else {
                null
            }

            val gasInput = if (json.has(KEY_GAS_INPUT)) {
                IngredientCreatorAccess.gas().deserialize(readElement(json, KEY_GAS_INPUT))
            } else {
                null
            }

            if (itemInputs.isEmpty() && catalystInput == null && fluidInput == null && gasInput == null) {
                throw JsonSyntaxException("High-temp electrolysis recipe must have at least one input.")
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
            val gasOutput = if (json.has(KEY_GAS_OUTPUT)) {
                SerializerHelper.getGasStack(json, KEY_GAS_OUTPUT)
            } else {
                GasStack.EMPTY
            }

            if (itemOutput.isEmpty && fluidOutput.isEmpty && gasOutput.isEmpty) {
                throw JsonSyntaxException("High-temp electrolysis recipe must have at least one non-empty output.")
            }

            val minTemp = GsonHelper.getAsDouble(json, KEY_MIN_TEMPERATURE, DEFAULT_MIN_TEMPERATURE)
            val heatCost = GsonHelper.getAsDouble(json, KEY_HEAT_CONSUMPTION, DEFAULT_HEAT_CONSUMPTION)
            val duration = GsonHelper.getAsInt(json, KEY_DURATION, DEFAULT_DURATION)
            if (duration <= 0) {
                throw JsonSyntaxException("High-temp electrolysis recipe '$KEY_DURATION' must be greater than zero.")
            }

            val energyMultiplier = if (json.has(KEY_ENERGY_MULTIPLIER)) {
                SerializerHelper.getFloatingLong(json, KEY_ENERGY_MULTIPLIER)
            } else {
                DEFAULT_ENERGY_MULTIPLIER
            }
            if (energyMultiplier.isZero) {
                throw JsonSyntaxException("High-temp electrolysis recipe '$KEY_ENERGY_MULTIPLIER' must be greater than zero.")
            }

            return HighTempElectrolysisRecipe(
                recipeId,
                itemInputs,
                catalystInput,
                catalystConsumeChance,
                fluidInput,
                gasInput,
                itemOutput,
                fluidOutput,
                gasOutput,
                minTemp,
                heatCost,
                duration,
                energyMultiplier
            )
        }

        override fun fromNetwork(recipeId: ResourceLocation, buffer: FriendlyByteBuf): HighTempElectrolysisRecipe {
            val itemCount = buffer.readVarInt()
            if (itemCount < 0 || itemCount > MAX_ITEM_INPUTS) {
                throw IllegalStateException("Invalid high-temp electrolysis recipe item input count: $itemCount")
            }
            val itemInputs = List(itemCount) { IngredientCreatorAccess.item().read(buffer) }

            val catalystInput = if (buffer.readBoolean()) IngredientCreatorAccess.item().read(buffer) else null
            val catalystConsumeChance = buffer.readDouble()

            val fluidInput = if (buffer.readBoolean()) IngredientCreatorAccess.fluid().read(buffer) else null
            val gasInput = if (buffer.readBoolean()) IngredientCreatorAccess.gas().read(buffer) else null

            val itemOutput = buffer.readItem()
            val fluidOutput = FluidStack.readFromPacket(buffer)
            val gasOutput = GasStack.readFromPacket(buffer)

            val minTemp = buffer.readDouble()
            val heatCost = buffer.readDouble()
            val duration = buffer.readVarInt()
            val energyMultiplier = FloatingLong.readFromBuffer(buffer)

            return HighTempElectrolysisRecipe(
                recipeId,
                itemInputs,
                catalystInput,
                catalystConsumeChance,
                fluidInput,
                gasInput,
                itemOutput,
                fluidOutput,
                gasOutput,
                minTemp,
                heatCost,
                duration,
                energyMultiplier
            )
        }

        override fun toNetwork(buffer: FriendlyByteBuf, recipe: HighTempElectrolysisRecipe) {
            recipe.write(buffer)
        }
    }
}
