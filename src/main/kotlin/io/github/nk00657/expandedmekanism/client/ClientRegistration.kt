package io.github.nk00657.expandedmekanism.client

import io.github.nk00657.expandedmekanism.ExpandedMekanism
import io.github.nk00657.expandedmekanism.client.gui.GuiDistillationController
import io.github.nk00657.expandedmekanism.client.gui.GuiOilPumpJack
// ADDED: 重合反応槽GUI登録のためGuiPolymerizerをインポート
import io.github.nk00657.expandedmekanism.client.gui.GuiPolymerizer
import io.github.nk00657.expandedmekanism.client.gui.GuiThermalCracker
import io.github.nk00657.expandedmekanism.registry.ModContainerTypes
import net.minecraft.client.gui.screens.MenuScreens
import net.minecraftforge.api.distmarker.Dist
import net.minecraftforge.eventbus.api.SubscribeEvent
import net.minecraftforge.fml.common.Mod
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent

@Mod.EventBusSubscriber(modid = ExpandedMekanism.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = [Dist.CLIENT])
object ClientRegistration {

    @SubscribeEvent
    fun onClientSetup(event: FMLClientSetupEvent) {
        event.enqueueWork {
            MenuScreens.register(ModContainerTypes.OIL_PUMPJACK.get(), ::GuiOilPumpJack)
            MenuScreens.register(ModContainerTypes.DISTILLATION_CONTROLLER.get(), ::GuiDistillationController)
            MenuScreens.register(ModContainerTypes.THERMAL_CRACKER.get(), ::GuiThermalCracker)
            // ADDED: 重合反応槽（Polymerizer）のGUIスクリーンを紐付け
            MenuScreens.register(ModContainerTypes.POLYMERIZER.get(), ::GuiPolymerizer)
        }
    }
}