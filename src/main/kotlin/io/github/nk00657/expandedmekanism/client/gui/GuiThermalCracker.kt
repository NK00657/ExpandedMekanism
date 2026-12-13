package io.github.nk00657.expandedmekanism.client.gui

import io.github.nk00657.expandedmekanism.common.tile.machine.ThermalCrackerBlockEntity
import mekanism.client.gui.GuiConfigurableTile
import mekanism.client.gui.element.GuiInnerScreen
import mekanism.client.gui.element.gauge.GaugeType
import mekanism.client.gui.element.gauge.GuiFluidGauge
import mekanism.client.gui.element.gauge.GuiGasGauge
import mekanism.client.gui.element.progress.GuiProgress
import mekanism.client.gui.element.progress.IProgressInfoHandler
import mekanism.client.gui.element.progress.ProgressType
import mekanism.common.inventory.container.tile.MekanismTileContainer
import mekanism.common.util.MekanismUtils
import mekanism.common.util.UnitDisplayUtils.TemperatureUnit
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.network.chat.Component
import net.minecraft.world.entity.player.Inventory
// MODIFIED: 不要になったBooleanSupplierのインポートを削除

class GuiThermalCracker(
    container: MekanismTileContainer<ThermalCrackerBlockEntity>,
    inv : Inventory,
    tile: Component
) : GuiConfigurableTile<ThermalCrackerBlockEntity, MekanismTileContainer<ThermalCrackerBlockEntity>>(
    container,
    inv,
    tile
){
    init {
        dynamicSlots = true
    }

    override fun addGuiElements() {
        super.addGuiElements()

        addRenderableWidget(
            GuiFluidGauge(
                { tile.inputTank},
                { tile.getFluidTanks(null)},
                GaugeType.STANDARD,
                this,
                12,
                13
            )
        )
        addRenderableWidget(
            GuiInnerScreen(this, 36, 16, 74, 38) {
                val currentTemp = MekanismUtils.getTemperatureDisplay(tile.totalTemperature, TemperatureUnit.KELVIN, true)
                val reqTemp = MekanismUtils.getTemperatureDisplay(tile.getRequiredTemperature(), TemperatureUnit.KELVIN, true)
                listOf(
                    Component.literal("Temp: ").append(currentTemp),
                    Component.literal("Need: ").append(reqTemp)
                )
            }
        )
        // MODIFIED: BooleanSupplierをIBooleanProgressInfoHandlerへ不正キャストしてClassCastExceptionになる不具合を修正し、IBooleanProgressInfoHandlerを直接生成する
        // 57, 60: 処理進行矢印のGUI座標 (px)
        addRenderableWidget(
            GuiProgress(
                IProgressInfoHandler.IBooleanProgressInfoHandler { tile.active },
                ProgressType.RIGHT,
                this,
                57,
                60
            )
        )
        addRenderableWidget(
            GuiGasGauge(
                { tile.leftGasTank },
                { tile.getGasTanks(null) },
                GaugeType.STANDARD,
                this,
                118,
                13
            )
        )
        addRenderableWidget(
            GuiGasGauge(
                { tile.rightGasTank },
                { tile.getGasTanks(null) },
                GaugeType.STANDARD,
                this,
                144,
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