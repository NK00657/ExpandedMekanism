package io.github.nk00657.expandedmekanism.registry

import io.github.nk00657.expandedmekanism.ExpandedMekanism
// ADDED: 蒸留塔レシピの登録のためDistillationRecipeをインポート
import io.github.nk00657.expandedmekanism.common.recipe.ChlorinationRecipe
import io.github.nk00657.expandedmekanism.common.recipe.DistillationRecipe
import io.github.nk00657.expandedmekanism.common.recipe.HighTempElectrolysisRecipe
import io.github.nk00657.expandedmekanism.common.recipe.MeltingRecipe
// ADDED: 重合反応槽レシピの登録のためPolymerizingRecipeをインポート
import io.github.nk00657.expandedmekanism.common.recipe.PolymerizingRecipe
// ADDED: 真空精密加工機レシピの登録のためPrecisionFabricatingRecipeをインポート
import io.github.nk00657.expandedmekanism.common.recipe.PrecisionFabricatingRecipe
import io.github.nk00657.expandedmekanism.common.recipe.ReductionRecipe
import io.github.nk00657.expandedmekanism.common.recipe.ThermalCrackingRecipe
import io.github.nk00657.expandedmekanism.common.recipe.VacuumArcRecipe
import net.minecraft.world.item.crafting.RecipeSerializer
import net.minecraft.world.item.crafting.RecipeType
import net.minecraftforge.eventbus.api.IEventBus
import net.minecraftforge.registries.DeferredRegister
import net.minecraftforge.registries.ForgeRegistries
import net.minecraftforge.registries.RegistryObject

object ModRecipes {
    val RECIPE_TYPES: DeferredRegister<RecipeType<*>> =
        DeferredRegister.create(ForgeRegistries.RECIPE_TYPES, ExpandedMekanism.MOD_ID)

    val RECIPE_SERIALIZERS: DeferredRegister<RecipeSerializer<*>> =
        DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, ExpandedMekanism.MOD_ID)

    val THERMAL_CRACKING_TYPE: RegistryObject<RecipeType<ThermalCrackingRecipe>> =
        RECIPE_TYPES.register("thermal_cracking") {
            object : RecipeType<ThermalCrackingRecipe> {
                override fun toString(): String = "${ExpandedMekanism.MOD_ID}:thermal_cracking"
            }
        }

    val THERMAL_CRACKING_SERIALIZER: RegistryObject<RecipeSerializer<ThermalCrackingRecipe>> =
        RECIPE_SERIALIZERS.register("thermal_cracking") { ThermalCrackingRecipe.Serializer }

    // ADDED: 蒸留塔（Distillation Controller）用のRecipeTypeとRecipeSerializerを登録
    val DISTILLATION_TYPE: RegistryObject<RecipeType<DistillationRecipe>> =
        RECIPE_TYPES.register("distillation") {
            object : RecipeType<DistillationRecipe> {
                override fun toString(): String = "${ExpandedMekanism.MOD_ID}:distillation"
            }
        }

    val DISTILLATION_SERIALIZER: RegistryObject<RecipeSerializer<DistillationRecipe>> =
        RECIPE_SERIALIZERS.register("distillation") { DistillationRecipe.Serializer }

    // ADDED: 重合反応槽（Polymerizer）用のRecipeTypeとRecipeSerializerを登録
    val POLYMERIZING_TYPE: RegistryObject<RecipeType<PolymerizingRecipe>> =
        RECIPE_TYPES.register("polymerizing") {
            object : RecipeType<PolymerizingRecipe> {
                override fun toString(): String = "${ExpandedMekanism.MOD_ID}:polymerizing"
            }
        }

    val POLYMERIZING_SERIALIZER: RegistryObject<RecipeSerializer<PolymerizingRecipe>> =
        RECIPE_SERIALIZERS.register("polymerizing") { PolymerizingRecipe.Serializer }

    // ADDED: V2チタン精錬ライン用カスタムレシピ4種（塩化反応・溶融・還元・真空アーク溶解）を登録
    val CHLORINATING_TYPE: RegistryObject<RecipeType<ChlorinationRecipe>> =
        RECIPE_TYPES.register("chlorinating") {
            object : RecipeType<ChlorinationRecipe> {
                override fun toString(): String = "${ExpandedMekanism.MOD_ID}:chlorinating"
            }
        }

    val CHLORINATING_SERIALIZER: RegistryObject<RecipeSerializer<ChlorinationRecipe>> =
        RECIPE_SERIALIZERS.register("chlorinating") { ChlorinationRecipe.Serializer }

    val MELTING_TYPE: RegistryObject<RecipeType<MeltingRecipe>> =
        RECIPE_TYPES.register("melting") {
            object : RecipeType<MeltingRecipe> {
                override fun toString(): String = "${ExpandedMekanism.MOD_ID}:melting"
            }
        }

    val MELTING_SERIALIZER: RegistryObject<RecipeSerializer<MeltingRecipe>> =
        RECIPE_SERIALIZERS.register("melting") { MeltingRecipe.Serializer }

    val REDUCTION_TYPE: RegistryObject<RecipeType<ReductionRecipe>> =
        RECIPE_TYPES.register("reduction") {
            object : RecipeType<ReductionRecipe> {
                override fun toString(): String = "${ExpandedMekanism.MOD_ID}:reduction"
            }
        }

    val REDUCTION_SERIALIZER: RegistryObject<RecipeSerializer<ReductionRecipe>> =
        RECIPE_SERIALIZERS.register("reduction") { ReductionRecipe.Serializer }

    val VACUUM_ARC_TYPE: RegistryObject<RecipeType<VacuumArcRecipe>> =
        RECIPE_TYPES.register("vacuum_arc_melting") {
            object : RecipeType<VacuumArcRecipe> {
                override fun toString(): String = "${ExpandedMekanism.MOD_ID}:vacuum_arc_melting"
            }
        }

    val VACUUM_ARC_SERIALIZER: RegistryObject<RecipeSerializer<VacuumArcRecipe>> =
        RECIPE_SERIALIZERS.register("vacuum_arc_melting") { VacuumArcRecipe.Serializer }

    // ADDED: 真空精密加工機（Precision Fabricator）用のRecipeTypeとRecipeSerializerを登録
    val PRECISION_FABRICATING_TYPE: RegistryObject<RecipeType<PrecisionFabricatingRecipe>> =
        RECIPE_TYPES.register("precision_fabricating") {
            object : RecipeType<PrecisionFabricatingRecipe> {
                override fun toString(): String = "${ExpandedMekanism.MOD_ID}:precision_fabricating"
            }
        }

    val PRECISION_FABRICATING_SERIALIZER: RegistryObject<RecipeSerializer<PrecisionFabricatingRecipe>> =
        RECIPE_SERIALIZERS.register("precision_fabricating") { PrecisionFabricatingRecipe.Serializer }

    // ADDED: 高温電解槽（High-Temperature Electrolyzer）用のRecipeTypeとRecipeSerializerを登録
    val HIGH_TEMP_ELECTROLYSIS_TYPE: RegistryObject<RecipeType<HighTempElectrolysisRecipe>> =
        RECIPE_TYPES.register("high_temp_electrolysis") {
            object : RecipeType<HighTempElectrolysisRecipe> {
                override fun toString(): String = "${ExpandedMekanism.MOD_ID}:high_temp_electrolysis"
            }
        }

    val HIGH_TEMP_ELECTROLYSIS_SERIALIZER: RegistryObject<RecipeSerializer<HighTempElectrolysisRecipe>> =
        RECIPE_SERIALIZERS.register("high_temp_electrolysis") { HighTempElectrolysisRecipe.Serializer }

    fun register(bus: IEventBus) {
        RECIPE_TYPES.register(bus)
        RECIPE_SERIALIZERS.register(bus)
    }

}
