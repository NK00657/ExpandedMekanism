package io.github.nk00657.expandedmekanism.dategen

import io.github.nk00657.expandedmekanism.ExpandedMekanism
import io.github.nk00657.expandedmekanism.registry.ModFluids
import io.github.nk00657.expandedmekanism.registry.ModGases
// ADDED: 蒸留塔レシピのアイテム出力(PETROLEUM_COKE)参照のためModItemsとItemStackをインポート
import io.github.nk00657.expandedmekanism.registry.ModItems
import mekanism.api.datagen.recipe.builder.PressurizedReactionRecipeBuilder
import mekanism.api.datagen.recipe.builder.RotaryRecipeBuilder
import mekanism.api.recipes.ingredients.creator.IngredientCreatorAccess
import net.minecraft.data.PackOutput
import net.minecraft.data.recipes.FinishedRecipe
import net.minecraft.data.recipes.RecipeProvider
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.item.ItemStack
import net.minecraftforge.fluids.FluidStack
import java.util.function.Consumer

class ModRecipeProvider(
    output: PackOutput
) : RecipeProvider(output){
    override fun buildRecipes(consumer: Consumer<FinishedRecipe>) {
        // ADDED: 蒸留塔のDataGenレシピ生成を追加
        buildDistillationRecipes(consumer)
        buildThermalCrackingRecipes(consumer)
        buildRotaryRecipes(consumer)
    }

    // ADDED: 蒸留塔（Distillation Controller）向けの標準分留・高温コークス化レシピを生成
    private fun buildDistillationRecipes(consumer: Consumer<FinishedRecipe>) {
        // 10: 1回あたりの原油消費量(mB), 1: アスファルト生成量(mB), 2: その他各留分の生成量(mB)
        // 600.0..700.0: 通常分留が行われる温度帯(K)
        DistillationRecipeBuilder.distilling(
            input = IngredientCreatorAccess.fluid().from(ModFluids.CRUDE_OIL.stillFluid, 10),
            fluidOutputs = listOf(
                FluidStack(ModFluids.ASPHALT.stillFluid, 1),
                FluidStack(ModFluids.HEAVY_OIL.stillFluid, 2),
                FluidStack(ModFluids.LIGHT_OIL.stillFluid, 2),
                FluidStack(ModFluids.KEROSENE.stillFluid, 2),
                FluidStack(ModFluids.NAPHTHA.stillFluid, 2),
                FluidStack(ModFluids.GASOLINE.stillFluid, 2)
            ),
            minTemperature = 600.0,
            maxTemperature = 700.0
        ).build(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "distillation/crude_oil"))

        // 700.0: 高温熱分解により石油コークスが生成される最低温度(K)、1: 生成個数
        val petroleumCoke = ModItems.PETROLEUM_COKE?.get()
            ?: error("PETROLEUM_COKE item is not registered.")
        DistillationRecipeBuilder.distilling(
            input = IngredientCreatorAccess.fluid().from(ModFluids.CRUDE_OIL.stillFluid, 10),
            itemOutput = ItemStack(petroleumCoke, 1),
            minTemperature = 700.0
        ).build(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "distillation/crude_oil_coke"))
    }

    private fun buildThermalCrackingRecipes(consumer: Consumer<FinishedRecipe>){
        ThermalCrackingRecipeBuilder.cracking(
            input = IngredientCreatorAccess.fluid().from(ModFluids.NAPHTHA.stillFluid, 10),
            leftGasOutput = ModGases.METHANE.getStack(10L),
            rightGasOutput = ModGases.ETHANE.getStack(10L),
            minTemperature = 800.0,
            heatConsumption = 50.0
        ).build(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "thermal_cracking/naphtha"))
        ThermalCrackingRecipeBuilder.cracking(
            input = IngredientCreatorAccess.fluid().from(ModFluids.LIGHT_OIL.stillFluid, 10),
            leftGasOutput = ModGases.ETHANE.getStack(10L),
            rightGasOutput = ModGases.PROPANE.getStack(10L),
            minTemperature = 900.0,
            heatConsumption = 100.0
        ).build(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "thermal_cracking/light_oil"))
        ThermalCrackingRecipeBuilder.cracking(
            input = IngredientCreatorAccess.fluid().from(ModFluids.HEAVY_OIL.stillFluid, 10),
            leftGasOutput = ModGases.PROPANE.getStack(10L),
            rightGasOutput = ModGases.BUTANE.getStack(10L),
            minTemperature = 1000.0,
            heatConsumption = 150.0
        ).build(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "thermal_cracking/heavy_oil"))
    }
    private fun buildRotaryRecipes(consumer: Consumer<FinishedRecipe>){
        RotaryRecipeBuilder.rotary(
            IngredientCreatorAccess.fluid().from(ModFluids.GASOLINE.stillFluid, 1),
            IngredientCreatorAccess.gas().from(ModGases.GASOLINE.get(), 1),
            ModGases.GASOLINE.getStack(1),
            FluidStack(ModFluids.GASOLINE.stillFluid, 1)
        ).build(consumer, ResourceLocation(ExpandedMekanism.MOD_ID, "rotary/gasoline"))
    }
}