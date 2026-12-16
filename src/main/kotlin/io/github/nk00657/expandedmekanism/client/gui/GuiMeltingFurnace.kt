package io.github.nk00657.expandedmekanism.client.gui

import io.github.nk00657.expandedmekanism.common.tile.machine.MeltingFurnaceBlockEntity
import mekanism.client.gui.GuiConfigurableTile
import mekanism.client.gui.element.GuiInnerScreen
import mekanism.client.gui.element.gauge.GaugeType
import mekanism.client.gui.element.gauge.GuiFluidGauge
import mekanism.client.gui.element.progress.GuiProgress
import mekanism.client.gui.element.progress.IProgressInfoHandler
import mekanism.client.gui.element.progress.ProgressType
import mekanism.common.inventory.container.tile.MekanismTileContainer
import mekanism.common.util.MekanismUtils
import mekanism.common.util.UnitDisplayUtils.TemperatureUnit
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.network.chat.Component
import net.minecraft.world.entity.player.Inventory

/**
 * 溶融炉（Melting Furnace）のGUIスクリーン。
 * 入力アイテムスロット・温度表示スクリーン・進行矢印・出力流体ゲージを配置する。
 */
class GuiMeltingFurnace(
    container: MekanismTileContainer<MeltingFurnaceBlockEntity>,
    inv: Inventory,
    title: Component
) : GuiConfigurableTile<MeltingFurnaceBlockEntity, MekanismTileContainer<MeltingFurnaceBlockEntity>>(
    container,
    inv,
    title
) {
    init {
        dynamicSlots = true
    }

    override fun addGuiElements() {
        super.addGuiElements()

        // 54, 16, 68, 34: 現在温度・必要温度を表示する中央スクリーン座標とサイズ(px)
        addRenderableWidget(
            GuiInnerScreen(this, 54, 16, 68, 34) {
                val currentTemp = MekanismUtils.getTemperatureDisplay(tile.totalTemperature, TemperatureUnit.KELVIN, true)
                val reqTemp = MekanismUtils.getTemperatureDisplay(tile.getRequiredTemperature(), TemperatureUnit.KELVIN, true)
                listOf(
                    Component.literal("Temp: ").append(currentTemp),
                    Component.literal("Need: ").append(reqTemp)
                )
            }
        )

        // 72, 56: 融解進捗矢印座標(px)
        addRenderableWidget(
            GuiProgress(
                IProgressInfoHandler { tile.getScaledProgress() },
                ProgressType.RIGHT,
                this,
                72,
                56
            )
        )

        // 132, 13: 溶融流体出力ゲージ座標(px)
        addRenderableWidget(
            GuiFluidGauge(
                { tile.outputTank },
                { tile.getFluidTanks(null) },
                GaugeType.STANDARD,
                this,
                132,
                13
            )
        )

        addRenderableWidget(createHeatTab())
    }

    override fun drawForegroundText(guiGraphics: GuiGraphics, mouseX: Int, mouseY: Int) {
        renderTitleText(guiGraphics)
        drawString(guiGraphics, playerInventoryTitle, inventoryLabelX, inventoryLabelY, titleTextColor())
        super.drawForegroundText(guiGraphics, mouseX, mouseY)
    }
}
