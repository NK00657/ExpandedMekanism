package io.github.nk00657.expandedmekanism.client

import io.github.nk00657.expandedmekanism.ExpandedMekanism
import io.github.nk00657.expandedmekanism.client.gui.GuiAirVent
import io.github.nk00657.expandedmekanism.client.gui.GuiChlorinationReactor
import io.github.nk00657.expandedmekanism.client.gui.GuiDistillationController
// ADDED: 高温電解槽GUI登録のためGuiHighTempElectrolyzerをインポート
import io.github.nk00657.expandedmekanism.client.gui.GuiHighTempElectrolyzer
import io.github.nk00657.expandedmekanism.client.gui.GuiMeltingFurnace
import io.github.nk00657.expandedmekanism.client.gui.GuiOilPumpJack
// ADDED: 重合反応槽GUI登録のためGuiPolymerizerをインポート
import io.github.nk00657.expandedmekanism.client.gui.GuiPolymerizer
// ADDED: 真空精密加工機GUI登録のためGuiPrecisionFabricatorをインポート
import io.github.nk00657.expandedmekanism.client.gui.GuiPrecisionFabricator
import io.github.nk00657.expandedmekanism.client.gui.GuiReductionFurnace
import io.github.nk00657.expandedmekanism.client.gui.GuiThermalCracker
import io.github.nk00657.expandedmekanism.client.gui.GuiVacuumArcFurnace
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
            // ADDED: V2チタン精錬ライン用4機械のGUIスクリーンを紐付け
            MenuScreens.register(ModContainerTypes.CHLORINATION_REACTOR.get(), ::GuiChlorinationReactor)
            MenuScreens.register(ModContainerTypes.MELTING_FURNACE.get(), ::GuiMeltingFurnace)
            MenuScreens.register(ModContainerTypes.REDUCTION_FURNACE.get(), ::GuiReductionFurnace)
            MenuScreens.register(ModContainerTypes.VACUUM_ARC_FURNACE.get(), ::GuiVacuumArcFurnace)
            // ADDED: 排気ベント（Air Vent）のGUIスクリーンを紐付け
            MenuScreens.register(ModContainerTypes.AIR_VENT.get(), ::GuiAirVent)
            // ADDED: 真空精密加工機（Precision Fabricator）のGUIスクリーンを紐付け
            MenuScreens.register(ModContainerTypes.PRECISION_FABRICATOR.get(), ::GuiPrecisionFabricator)
            // ADDED: 高温電解槽（High-Temperature Electrolyzer）のGUIスクリーンを紐付け
            MenuScreens.register(ModContainerTypes.HIGH_TEMP_ELECTROLYZER.get(), ::GuiHighTempElectrolyzer)
        }
    }
}