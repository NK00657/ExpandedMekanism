package io.github.nk00657.expandedmekanism.common.capabilities

import io.github.nk00657.expandedmekanism.ExpandedMekanism
import net.minecraftforge.common.capabilities.Capability
import net.minecraftforge.common.capabilities.CapabilityManager
import net.minecraftforge.common.capabilities.CapabilityToken
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent
import net.minecraftforge.eventbus.api.SubscribeEvent
import net.minecraftforge.fml.common.Mod

/**
 * 本Mod独自のCapability定義およびForgeイベントバスへの登録を行うオブジェクト。
 */
@Mod.EventBusSubscriber(modid = ExpandedMekanism.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
object ModCapabilities {

    /**
     * 空気ダクト・減圧対象機械・排気ベント専用のCapability。
     * MekanismのCapabilities.GAS_HANDLERとは完全に分離している。
     */
    @JvmField
    val AIR_DUCT_HANDLER: Capability<IAirDuctHandler> =
        CapabilityManager.get(object : CapabilityToken<IAirDuctHandler>() {})

    /**
     * ForgeのCapabilityレジストリへIAirDuctHandlerを登録する。
     */
    @SubscribeEvent
    fun onRegisterCapabilities(event: RegisterCapabilitiesEvent) {
        event.register(IAirDuctHandler::class.java)
    }
}
