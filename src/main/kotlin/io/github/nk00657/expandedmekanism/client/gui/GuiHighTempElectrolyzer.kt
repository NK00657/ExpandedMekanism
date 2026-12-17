package io.github.nk00657.expandedmekanism.client.gui

import io.github.nk00657.expandedmekanism.common.tile.machine.HighTempElectrolyzerBlockEntity
import mekanism.client.gui.GuiConfigurableTile
import mekanism.client.gui.element.GuiInnerScreen
import mekanism.client.gui.element.bar.GuiVerticalPowerBar
import mekanism.client.gui.element.gauge.GaugeType
import mekanism.client.gui.element.gauge.GuiFluidGauge
import mekanism.client.gui.element.gauge.GuiGasGauge
import mekanism.client.gui.element.progress.GuiProgress
import mekanism.client.gui.element.progress.IProgressInfoHandler
import mekanism.client.gui.element.progress.ProgressType
import mekanism.client.gui.element.tab.GuiEnergyTab
import mekanism.common.inventory.container.tile.MekanismTileContainer
import mekanism.common.tile.component.config.DataType
import mekanism.common.util.MekanismUtils
import mekanism.common.util.UnitDisplayUtils.TemperatureUnit
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.network.chat.Component
import net.minecraft.world.entity.player.Inventory
import java.util.function.BooleanSupplier

/**
 * 高温電解槽（High-Temperature Electrolyzer）のGUIスクリーン。
 * 左側に入力流体/ガスゲージとアイテム入力2枠＋触媒枠、中央に温度スクリーンと進行矢印、
 * 右側に出力アイテム枠・出力流体/ガスゲージ・エネルギースロット・垂直電力バーを配置する。
 */
class GuiHighTempElectrolyzer(
    container: MekanismTileContainer<HighTempElectrolyzerBlockEntity>,
    inv: Inventory,
    title: Component
) : GuiConfigurableTile<HighTempElectrolyzerBlockEntity, MekanismTileContainer<HighTempElectrolyzerBlockEntity>>(
    container,
    inv,
    title
) {
    init {
        dynamicSlots = true
    }

    override fun addGuiElements() {
        super.addGuiElements()

        // 7, 14: 入力流体ゲージ座標(px, GaugeType.SMALL: 18x30)
        addRenderableWidget(
            GuiFluidGauge(
                { tile.inputFluidTank },
                { tile.getFluidTanks(null) },
                GaugeType.SMALL.with(DataType.INPUT),
                this,
                7,
                14
            )
        )

        // 7, 46: 入力ガスゲージ座標(px, GaugeType.SMALL: 18x30)
        addRenderableWidget(
            GuiGasGauge(
                { tile.inputGasTank },
                { tile.getGasTanks(null) },
                GaugeType.SMALL.with(DataType.INPUT),
                this,
                7,
                46
            )
        )

        // 49, 16, 52, 30: 現在温度・目標温度を表示する中央スクリーン座標とサイズ(px)
        addRenderableWidget(
            GuiInnerScreen(this, 49, 16, 52, 30) {
                val currentTemp = MekanismUtils.getTemperatureDisplay(tile.totalTemperature, TemperatureUnit.KELVIN, true)
                val reqTemp = MekanismUtils.getTemperatureDisplay(tile.getRequiredTemperature(), TemperatureUnit.KELVIN, true)
                listOf(
                    Component.literal("T: ").append(currentTemp),
                    Component.literal("Min: ").append(reqTemp)
                )
            }
        )

        // 59, 54: 電解進捗矢印座標(px, 幅32pxのため中央スクリーン(49..101)の中央に配置)
        addRenderableWidget(
            GuiProgress(
                IProgressInfoHandler { tile.getScaledProgress() },
                ProgressType.RIGHT,
                this,
                59,
                54
            )
        )

        // 125, 14: 出力流体ゲージ座標(px, GaugeType.SMALL: 18x30)
        addRenderableWidget(
            GuiFluidGauge(
                { tile.outputFluidTank },
                { tile.getFluidTanks(null) },
                GaugeType.SMALL.with(DataType.OUTPUT),
                this,
                125,
                14
            )
        )

        // 125, 46: 出力ガスゲージ座標(px, GaugeType.SMALL: 18x30)
        addRenderableWidget(
            GuiGasGauge(
                { tile.outputGasTank },
                { tile.getGasTanks(null) },
                GaugeType.SMALL.with(DataType.OUTPUT),
                this,
                125,
                46
            )
        )

        // 165, 15: 垂直エネルギーバー座標(px)
        addRenderableWidget(
            GuiVerticalPowerBar(this, tile.energyContainer, 165, 15)
        )

        addRenderableWidget(
            GuiEnergyTab(this, tile.energyContainer, BooleanSupplier { tile.active })
        )
        addRenderableWidget(createHeatTab())
    }

    override fun drawForegroundText(guiGraphics: GuiGraphics, mouseX: Int, mouseY: Int) {
        renderTitleText(guiGraphics)
        drawString(guiGraphics, playerInventoryTitle, inventoryLabelX, inventoryLabelY, titleTextColor())
        super.drawForegroundText(guiGraphics, mouseX, mouseY)
    }
}
