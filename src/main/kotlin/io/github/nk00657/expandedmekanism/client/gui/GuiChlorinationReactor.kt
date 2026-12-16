package io.github.nk00657.expandedmekanism.client.gui

import io.github.nk00657.expandedmekanism.common.tile.machine.ChlorinationReactorBlockEntity
import mekanism.client.gui.GuiConfigurableTile
import mekanism.client.gui.element.GuiInnerScreen
import mekanism.client.gui.element.gauge.GaugeType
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

/**
 * 塩化反応炉（Chlorination Reactor）のGUIスクリーン。
 * 塩素入力・2アイテム入力スロット・温度表示・進行矢印・粗TiCl4および副生ガスの出力ゲージを配置する。
 */
class GuiChlorinationReactor(
    container: MekanismTileContainer<ChlorinationReactorBlockEntity>,
    inv: Inventory,
    title: Component
) : GuiConfigurableTile<ChlorinationReactorBlockEntity, MekanismTileContainer<ChlorinationReactorBlockEntity>>(
    container,
    inv,
    title
) {
    init {
        dynamicSlots = true
    }

    override fun addGuiElements() {
        super.addGuiElements()

        // 12, 13: 入力ガスゲージ座標(px)
        addRenderableWidget(
            GuiGasGauge(
                { tile.inputGasTank },
                { tile.getGasTanks(null) },
                GaugeType.STANDARD,
                this,
                12,
                13
            )
        )

        // 58, 16, 56, 30: 現在温度・必要温度を表示する中央スクリーン座標とサイズ(px)
        addRenderableWidget(
            GuiInnerScreen(this, 58, 16, 56, 30) {
                val currentTemp = MekanismUtils.getTemperatureDisplay(tile.totalTemperature, TemperatureUnit.KELVIN, true)
                val reqTemp = MekanismUtils.getTemperatureDisplay(tile.getRequiredTemperature(), TemperatureUnit.KELVIN, true)
                listOf(
                    Component.literal("T: ").append(currentTemp),
                    Component.literal("Min: ").append(reqTemp)
                )
            }
        )

        // 70, 54: 反応進捗矢印座標(px)
        addRenderableWidget(
            GuiProgress(
                IProgressInfoHandler { tile.getScaledProgress() },
                ProgressType.RIGHT,
                this,
                70,
                54
            )
        )

        // 118, 13 / 142, 13: 主生成ガス・副生ガス出力ゲージ座標(px)
        addRenderableWidget(
            GuiGasGauge(
                { tile.outputGasTank },
                { tile.getGasTanks(null) },
                GaugeType.STANDARD,
                this,
                118,
                13
            )
        )
        addRenderableWidget(
            GuiGasGauge(
                { tile.byproductGasTank },
                { tile.getGasTanks(null) },
                GaugeType.STANDARD,
                this,
                142,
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
