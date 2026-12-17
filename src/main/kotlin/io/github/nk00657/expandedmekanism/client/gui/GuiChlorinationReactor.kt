package io.github.nk00657.expandedmekanism.client.gui

import io.github.nk00657.expandedmekanism.common.tile.machine.ChlorinationReactorBlockEntity
import mekanism.client.gui.GuiConfigurableTile
import mekanism.client.gui.element.GuiInnerScreen
import mekanism.client.gui.element.gauge.GaugeInfo
import mekanism.client.gui.element.gauge.GaugeType
import mekanism.client.gui.element.gauge.GuiGasGauge
import mekanism.client.gui.element.progress.GuiProgress
import mekanism.client.gui.element.progress.IProgressInfoHandler
import mekanism.client.gui.element.progress.ProgressType
import mekanism.common.inventory.container.tile.MekanismTileContainer
import mekanism.common.tile.component.config.DataType
import mekanism.common.util.MekanismUtils
import mekanism.common.util.UnitDisplayUtils.TemperatureUnit
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.network.chat.Component
import net.minecraft.world.entity.player.Inventory

/**
 * 塩化反応炉（Chlorination Reactor）のGUIスクリーン。
 * 塩素入力・2アイテム入力スロット・温度表示・進行矢印・粗TiCl4・副生ガス・専用廃ガスの出力ゲージを配置する。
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

        // 8, 13: 入力ガスゲージ座標(px) - 左マージン8pxで右側の3連出力ゲージ領域を確保
        addRenderableWidget(
            GuiGasGauge(
                { tile.inputGasTank },
                { tile.getGasTanks(null) },
                GaugeType.STANDARD.with(DataType.INPUT),
                this,
                8,
                13
            )
        )

        // 51, 16, 52, 30: 現在温度・必要温度を表示する中央スクリーン座標とサイズ(px)
        addRenderableWidget(
            GuiInnerScreen(this, 51, 16, 52, 30) {
                val currentTemp = MekanismUtils.getTemperatureDisplay(tile.totalTemperature, TemperatureUnit.KELVIN, true)
                val reqTemp = MekanismUtils.getTemperatureDisplay(tile.getRequiredTemperature(), TemperatureUnit.KELVIN, true)
                listOf(
                    Component.literal("T: ").append(currentTemp),
                    Component.literal("Min: ").append(reqTemp)
                )
            }
        )

        // 61, 54: 反応進捗矢印座標(px) - 幅32pxのため中央スクリーン(51..103)の中央に配置
        addRenderableWidget(
            GuiProgress(
                IProgressInfoHandler { tile.getScaledProgress() },
                ProgressType.RIGHT,
                this,
                61,
                54
            )
        )

        // MODIFIED: 108, 13 / 128, 13 / 148, 13: 主生成ガス・レシピ副生ガス・減衰専用廃ガスの3本を各幅18px・間隔2pxで配置
        addRenderableWidget(
            GuiGasGauge(
                { tile.outputGasTank },
                { tile.getGasTanks(null) },
                GaugeType.STANDARD.with(DataType.OUTPUT_1),
                this,
                108,
                13
            )
        )
        addRenderableWidget(
            GuiGasGauge(
                { tile.byproductGasTank },
                { tile.getGasTanks(null) },
                GaugeType.STANDARD.with(DataType.OUTPUT_2),
                this,
                128,
                13
            )
        )
        // ADDED: 専用廃ガスタンクは面コンフィグの DataType.EXTRA（黄色）に対応させて視覚的に区別する
        addRenderableWidget(
            GuiGasGauge(
                { tile.decayWasteGasTank },
                { tile.getGasTanks(null) },
                GaugeType.STANDARD.with(GaugeInfo.YELLOW),
                this,
                148,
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
