package io.github.nk00657.expandedmekanism.client.gui

import io.github.nk00657.expandedmekanism.common.tile.machine.PolymerizerBlockEntity
import mekanism.client.gui.GuiConfigurableTile
import mekanism.client.gui.element.bar.GuiVerticalPowerBar
import mekanism.client.gui.element.gauge.GaugeType
import mekanism.client.gui.element.gauge.GuiFluidGauge
import mekanism.client.gui.element.gauge.GuiGasGauge
import mekanism.client.gui.element.progress.GuiProgress
import mekanism.client.gui.element.progress.IProgressInfoHandler
import mekanism.client.gui.element.progress.ProgressType
import mekanism.client.gui.element.tab.GuiEnergyTab
import mekanism.common.inventory.container.tile.MekanismTileContainer
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.network.chat.Component
import net.minecraft.world.entity.player.Inventory
import java.util.function.BooleanSupplier

/**
 * 重合反応槽（Polymerizer）のGUIスクリーン。
 * 液体入力・ガス入力・進行矢印・出力スロット・エネルギースロット/バーを配置する。
 */
class GuiPolymerizer(
    container: MekanismTileContainer<PolymerizerBlockEntity>,
    inv: Inventory,
    title: Component
) : GuiConfigurableTile<PolymerizerBlockEntity, MekanismTileContainer<PolymerizerBlockEntity>>(
    container,
    inv,
    title
) {
    init {
        // インベントリスロット（outputSlot / energySlot）をTileEntity側の座標で自動描画する
        dynamicSlots = true
    }

    override fun addGuiElements() {
        super.addGuiElements()

        // 18, 13: 液体入力ゲージ座標 (px)
        addRenderableWidget(
            GuiFluidGauge(
                { tile.inputFluidTank },
                { tile.getFluidTanks(null) },
                GaugeType.STANDARD,
                this,
                18,
                13
            )
        )

        // 40, 13: ガス入力ゲージ座標 (px)
        addRenderableWidget(
            GuiGasGauge(
                { tile.inputGasTank },
                { tile.getGasTanks(null) },
                GaugeType.STANDARD,
                this,
                40,
                13
            )
        )

        // 68, 38: 反応進捗矢印座標 (px)
        addRenderableWidget(
            GuiProgress(
                IProgressInfoHandler { tile.getScaledProgress() },
                ProgressType.RIGHT,
                this,
                68,
                38
            )
        )

        // 164, 15: 垂直エネルギーバー座標 (px)
        addRenderableWidget(
            GuiVerticalPowerBar(this, tile.energyContainer, 164, 15)
        )

        // 稼働中消費電力と必要電力量を表示するエネルギータブ
        addRenderableWidget(
            GuiEnergyTab(this, tile.energyContainer, BooleanSupplier { tile.active })
        )
    }

    override fun drawForegroundText(guiGraphics: GuiGraphics, mouseX: Int, mouseY: Int) {
        renderTitleText(guiGraphics)
        drawString(guiGraphics, playerInventoryTitle, inventoryLabelX, inventoryLabelY, titleTextColor())
        super.drawForegroundText(guiGraphics, mouseX, mouseY)
    }
}
