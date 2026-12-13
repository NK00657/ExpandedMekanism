package io.github.nk00657.expandedmekanism

import com.mojang.logging.LogUtils
import io.github.nk00657.expandedmekanism.common.event.ModFuelTweaks
import io.github.nk00657.expandedmekanism.registry.ModBlockEntities
import io.github.nk00657.expandedmekanism.registry.ModBlocks
import io.github.nk00657.expandedmekanism.registry.ModContainerTypes
import io.github.nk00657.expandedmekanism.registry.ModCreativeTabs
import io.github.nk00657.expandedmekanism.registry.ModFluids
import io.github.nk00657.expandedmekanism.registry.ModGases
import io.github.nk00657.expandedmekanism.registry.ModItems
import io.github.nk00657.expandedmekanism.registry.ModRecipes
// ADDED: 鉱石5倍化用スラリー登録のためModSlurriesをインポート
import io.github.nk00657.expandedmekanism.registry.ModSlurries
import net.minecraft.resources.ResourceLocation
import net.minecraftforge.fml.common.Mod
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent
import thedarkcolour.kotlinforforge.forge.MOD_BUS
import java.util.function.Consumer

@Mod(ExpandedMekanism.MOD_ID)
class ExpandedMekanism {
    private val logger = LogUtils.getLogger()
    companion object {
        const val MOD_ID: String = "expandedmekanism"
        @Suppress("DEPRECATION")
        fun rl(path: String) = ResourceLocation(MOD_ID, path)
    }

    init {
        val bus = MOD_BUS

        ModBlocks.register(bus)
        ModItems.ITEMS.register(bus)
        ModBlockEntities.register(bus)
        ModFluids.register(bus)
        ModGases.register(bus)
        // ADDED: 鉱石5倍化ライン用スラリーをイベントバスへ登録
        ModSlurries.register(bus)
        ModCreativeTabs.register(bus)
        ModContainerTypes.register(bus)
        ModRecipes.register(bus)

        // エチレン弱体化のセットアップイベント
        bus.addListener(Consumer<FMLCommonSetupEvent> { event ->
            event.enqueueWork {
                ModFuelTweaks.nerfEthylene()
            }
        })
    }
}