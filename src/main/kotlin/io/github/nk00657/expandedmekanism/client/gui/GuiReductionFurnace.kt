package io.github.nk00657.expandedmekanism.client.gui

import io.github.nk00657.expandedmekanism.common.tile.machine.ReductionFurnaceBlockEntity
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
import mekanism.common.util.MekanismUtils
import mekanism.common.util.UnitDisplayUtils.TemperatureUnit
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.network.chat.Component
import net.minecraft.world.entity.player.Inventory
import java.util.function.BooleanSupplier

/**
 * 還元炉（Reduction Furnace）のGUIスクリーン。
 * ガス入力・液体入力・温度表示・進行矢印・出力アイテム・出力液体・エネルギーバーを配置する。
 */
class GuiReductionFurnace(
    container: MekanismTileContainer<ReductionFurnaceBlockEntity>,
    inv: Inventory,
    title: Component
) : GuiConfigurableTile<ReductionFurnaceBlockEntity, MekanismTileContainer<ReductionFurnaceBlockEntity>>(
    container,
    inv,
    title
) {
    init {
        dynamicSlots = true
    }

    override fun addGuiElements() {
        super.addGuiElements()

        // 8, 13: 入力ガスゲージ座標(px)
        addRenderableWidget(
            GuiGasGauge(
                { tile.inputGasTank },
                { tile.getGasTanks(null) },
                GaugeType.STANDARD,
                this,
                8,
                13
            )
        )

        // 28, 13: 入力流体ゲージ座標(px)
        addRenderableWidget(
            GuiFluidGauge(
                { tile.inputFluidTank },
                { tile.getFluidTanks(null) },
                GaugeType.STANDARD,
                this,
                28,
                13
            )
        )

        // 50, 14, 52, 28: 現在温度・必要温度を表示するスクリーン座標とサイズ(px)
        addRenderableWidget(
            GuiInnerScreen(this, 50, 14, 52, 28) {
                val currentTemp = MekanismUtils.getTemperatureDisplay(tile.totalTemperature, TemperatureUnit.KELVIN, true)
                val reqTemp = MekanismUtils.getTemperatureDisplay(tile.getRequiredTemperature(), TemperatureUnit.KELVIN, true)
                listOf(
                    Component.literal("T: ").append(currentTemp),
                    Component.literal("Min: ").append(reqTemp)
                )
            }
        )

        // 69, 58: 還元反応進捗矢印座標(px) - 左側の任意入力アイテムスロット(48,55)と重ならない配置
        addRenderableWidget(
            GuiProgress(
                IProgressInfoHandler { tile.getScaledProgress() },
                ProgressType.RIGHT,
                this,
                69,
                58
            )
        )

        // 126, 13: 副生流体出力ゲージ座標(px)
        addRenderableWidget(
            GuiFluidGauge(
                { tile.outputFluidTank },
                { tile.getFluidTanks(null) },
                GaugeType.STANDARD,
                this,
                126,
                13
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
