package io.github.nk00657.expandedmekanism.dategen

import io.github.nk00657.expandedmekanism.ExpandedMekanism
import io.github.nk00657.expandedmekanism.common.resource.OreResource
import io.github.nk00657.expandedmekanism.registry.ModBlocks
import net.minecraft.core.HolderLookup
import net.minecraft.core.HolderSet
import net.minecraft.core.RegistrySetBuilder
import net.minecraft.core.registries.Registries
import net.minecraft.data.PackOutput
import net.minecraft.data.worldgen.BootstapContext
import net.minecraft.resources.ResourceKey
import net.minecraft.tags.BiomeTags
import net.minecraft.tags.BlockTags
import net.minecraft.world.level.levelgen.GenerationStep
import net.minecraft.world.level.levelgen.VerticalAnchor
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature
import net.minecraft.world.level.levelgen.feature.Feature
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration
import net.minecraft.world.level.levelgen.placement.BiomeFilter
import net.minecraft.world.level.levelgen.placement.CountPlacement
import net.minecraft.world.level.levelgen.placement.HeightRangePlacement
import net.minecraft.world.level.levelgen.placement.InSquarePlacement
import net.minecraft.world.level.levelgen.placement.PlacedFeature
import net.minecraft.world.level.levelgen.structure.templatesystem.TagMatchTest
import net.minecraftforge.common.data.DatapackBuiltinEntriesProvider
import net.minecraftforge.common.world.ForgeBiomeModifiers
import net.minecraftforge.registries.ForgeRegistries
import java.util.concurrent.CompletableFuture

/**
 * 新鉱石5種（OreResource）のオーバーワールド地下生成用データパックエントリ（ConfiguredFeature / PlacedFeature / BiomeModifier）を生成するプロバイダ。
 */
class ModWorldGenProvider(
    output: PackOutput,
    registries: CompletableFuture<HolderLookup.Provider>
) : DatapackBuiltinEntriesProvider(output, registries, BUILDER, setOf(ExpandedMekanism.MOD_ID)) {

    companion object {
        private fun configuredKey(resource: OreResource): ResourceKey<ConfiguredFeature<*, *>> =
            ResourceKey.create(Registries.CONFIGURED_FEATURE, ExpandedMekanism.rl("${resource.registryName}_ore"))

        private fun placedKey(resource: OreResource): ResourceKey<PlacedFeature> =
            ResourceKey.create(Registries.PLACED_FEATURE, ExpandedMekanism.rl("${resource.registryName}_ore"))

        private fun biomeModifierKey(resource: OreResource) =
            ResourceKey.create(ForgeRegistries.Keys.BIOME_MODIFIERS, ExpandedMekanism.rl("add_${resource.registryName}_ore"))

        private val BUILDER: RegistrySetBuilder = RegistrySetBuilder()
            .add(Registries.CONFIGURED_FEATURE) { context: BootstapContext<ConfiguredFeature<*, *>> ->
                val stoneReplaceable = TagMatchTest(BlockTags.STONE_ORE_REPLACEABLES)
                val deepslateReplaceable = TagMatchTest(BlockTags.DEEPSLATE_ORE_REPLACEABLES)

                OreResource.entries.forEach { resource ->
                    val targets = listOf(
                        OreConfiguration.target(
                            stoneReplaceable,
                            ModBlocks.ORES.getValue(resource).block.defaultBlockState()
                        ),
                        OreConfiguration.target(
                            deepslateReplaceable,
                            ModBlocks.DEEPSLATE_ORES.getValue(resource).block.defaultBlockState()
                        )
                    )
                    context.register(
                        configuredKey(resource),
                        ConfiguredFeature(Feature.ORE, OreConfiguration(targets, resource.veinSize))
                    )
                }
            }
            .add(Registries.PLACED_FEATURE) { context: BootstapContext<PlacedFeature> ->
                val configuredFeatures = context.lookup(Registries.CONFIGURED_FEATURE)

                OreResource.entries.forEach { resource ->
                    val placements = listOf(
                        CountPlacement.of(resource.veinsPerChunk),
                        InSquarePlacement.spread(),
                        // バニラ鉱石と同様に指定深度範囲の中央付近が厚くなる三角分布で生成
                        HeightRangePlacement.triangle(
                            VerticalAnchor.absolute(resource.minY),
                            VerticalAnchor.absolute(resource.maxY)
                        ),
                        BiomeFilter.biome()
                    )
                    context.register(
                        placedKey(resource),
                        PlacedFeature(configuredFeatures.getOrThrow(configuredKey(resource)), placements)
                    )
                }
            }
            .add(ForgeRegistries.Keys.BIOME_MODIFIERS) { context ->
                val biomes = context.lookup(Registries.BIOME)
                val placedFeatures = context.lookup(Registries.PLACED_FEATURE)
                val overworldBiomes = biomes.getOrThrow(BiomeTags.IS_OVERWORLD)

                OreResource.entries.forEach { resource ->
                    context.register(
                        biomeModifierKey(resource),
                        ForgeBiomeModifiers.AddFeaturesBiomeModifier(
                            overworldBiomes,
                            HolderSet.direct(placedFeatures.getOrThrow(placedKey(resource))),
                            GenerationStep.Decoration.UNDERGROUND_ORES
                        )
                    )
                }
            }
    }
}
