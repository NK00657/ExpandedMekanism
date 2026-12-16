package io.github.nk00657.expandedmekanism.client.gui

import io.github.nk00657.expandedmekanism.common.ExpandedLang
import io.github.nk00657.expandedmekanism.common.tile.machine.VacuumArcFurnaceBlockEntity
import mekanism.client.gui.GuiConfigurableTile
import mekanism.client.gui.element.GuiInnerScreen
import mekanism.client.gui.element.bar.GuiVerticalPowerBar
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
 * 真空アーク溶解炉（Vacuum Arc Furnace）のGUIスクリーン。
 * 温度条件・内部空気残量（真空状態）・進行矢印・入出力スロット・電力バーを表示する。
 */
class GuiVacuumArcFurnace(
    container: MekanismTileContainer<VacuumArcFurnaceBlockEntity>,
    inv: Inventory,
    title: Component
) : GuiConfigurableTile<VacuumArcFurnaceBlockEntity, MekanismTileContainer<VacuumArcFurnaceBlockEntity>>(
    container,
    inv,
    title
) {
    init {
        dynamicSlots = true
    }

    override fun addGuiElements() {
        super.addGuiElements()

        // 50, 14, 62, 40: 温度と内部空気残量・真空ステータスを表示する中央スクリーン(px)
        addRenderableWidget(
            GuiInnerScreen(this, 50, 14, 62, 40) {
                val currentTemp = MekanismUtils.getTemperatureDisplay(tile.totalTemperature, TemperatureUnit.KELVIN, true)
                val reqTemp = MekanismUtils.getTemperatureDisplay(tile.getRequiredTemperature(), TemperatureUnit.KELVIN, true)
                val maxAir = tile.getRequiredMaxAir()
                val statusComponent = if (tile.isVacuumReady()) {
                    ExpandedLang.GUI_VACUUM_STATUS_OK.translate()
                } else {
                    ExpandedLang.GUI_VACUUM_STATUS_HIGH.translate()
                }
                listOf(
                    Component.literal("T: ").append(currentTemp),
                    Component.literal("Min: ").append(reqTemp),
                    ExpandedLang.GUI_VACUUM_AIR.translate(tile.airStored, maxAir),
                    statusComponent
                )
            }
        )

        // 65, 58: 精錬進捗矢印座標(px)
        addRenderableWidget(
            GuiProgress(
                IProgressInfoHandler { tile.getScaledProgress() },
                ProgressType.RIGHT,
                this,
                65,
                58
            )
        )

        // 164, 15: 垂直エネルギーバー座標(px)
        addRenderableWidget(
            GuiVerticalPowerBar(this, tile.energyContainer, 164, 15)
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
