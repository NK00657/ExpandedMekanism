package io.github.nk00657.expandedmekanism.dategen

import io.github.nk00657.expandedmekanism.ExpandedMekanism
// ADDED: ブロック用ルートテーブル生成のためLootTableProviderとLootContextParamSetsをインポート
import net.minecraft.data.loot.LootTableProvider
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets
import net.minecraftforge.data.event.GatherDataEvent
import net.minecraftforge.eventbus.api.SubscribeEvent
import net.minecraftforge.fml.common.Mod

@Mod.EventBusSubscriber(modid = ExpandedMekanism.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
object DataGenerators {

    @SubscribeEvent
    fun gatherDate(event: GatherDataEvent){
        val generator = event.generator
        val packOutput = generator.packOutput
        val existingFileHelper = event.existingFileHelper
        val lookupProvider = event.lookupProvider

        val includeClient = event.includeClient()
        generator.addProvider(includeClient, ModBlockStateProvider(packOutput, existingFileHelper))
        generator.addProvider(includeClient, ModItemModelProvider(packOutput, existingFileHelper))
        generator.addProvider(includeClient, ModLanguageProvider(packOutput, "en_us"))
        generator.addProvider(includeClient, ModLanguageProvider(packOutput, "ja_jp"))

        val includeServer = event.includeServer()
        generator.addProvider(includeServer, ModRecipeProvider(packOutput))
        // MODIFIED: ブロックタグのLookupをItemTagProviderへ渡すため変数へ保持
        val blockTagProvider = generator.addProvider(
            includeServer,
            ModBlockTagProvider(packOutput, lookupProvider, existingFileHelper)
        )
        // ADDED: 新鉱石5種用アイテムタグ・スラリータグ・ワールド生成プロバイダを登録
        generator.addProvider(
            includeServer,
            ModItemTagProvider(packOutput, lookupProvider, blockTagProvider.contentsGetter(), existingFileHelper)
        )
        generator.addProvider(
            includeServer,
            ModSlurryTagProvider(packOutput, lookupProvider, existingFileHelper)
        )
        generator.addProvider(
            includeServer,
            ModWorldGenProvider(packOutput, lookupProvider)
        )
        // ADDED: ブロック用ルートテーブルDataGenプロバイダを登録
        generator.addProvider(
            includeServer,
            LootTableProvider(
                packOutput,
                emptySet(),
                listOf(LootTableProvider.SubProviderEntry(::ModBlockLootTables, LootContextParamSets.BLOCK))
            )
        )
    }
}