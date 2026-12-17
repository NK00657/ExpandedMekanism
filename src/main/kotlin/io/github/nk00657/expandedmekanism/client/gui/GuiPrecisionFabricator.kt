package io.github.nk00657.expandedmekanism.client.gui

import io.github.nk00657.expandedmekanism.common.ExpandedLang
import io.github.nk00657.expandedmekanism.common.tile.machine.PrecisionFabricatorBlockEntity
import mekanism.api.text.EnumColor
import mekanism.client.gui.GuiConfigurableTile
import mekanism.client.gui.element.GuiInnerScreen
import mekanism.client.gui.element.bar.GuiVerticalPowerBar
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
 * 真空精密加工機（Precision Fabricator）のGUIスクリーン。
 * 左側2x2の4入力スロット・中央の真空ステータススクリーン・進行矢印・出力スロット・電力バーを表示する。
 */
class GuiPrecisionFabricator(
    container: MekanismTileContainer<PrecisionFabricatorBlockEntity>,
    inv: Inventory,
    title: Component
) : GuiConfigurableTile<PrecisionFabricatorBlockEntity, MekanismTileContainer<PrecisionFabricatorBlockEntity>>(
    container,
    inv,
    title
) {
    init {
        dynamicSlots = true
    }

    override fun addGuiElements() {
        super.addGuiElements()

        // 55, 16, 58, 34: 内部空気残量と真空ステータスを表示する中央スクリーン(px)
        addRenderableWidget(
            GuiInnerScreen(this, 55, 16, 58, 34) {
                val maxAir = tile.getRequiredMaxAir()
                val statusComponent = if (tile.isVacuumReady()) {
                    ExpandedLang.GUI_VACUUM_STATUS_OK.translateColored(EnumColor.BRIGHT_GREEN)
                } else {
                    ExpandedLang.GUI_VACUUM_STATUS_HIGH.translateColored(EnumColor.RED)
                }
                listOf(
                    ExpandedLang.GUI_VACUUM_AIR.translate(tile.airStored, maxAir),
                    statusComponent
                )
            }
        )

        // 68, 58: 精密加工進捗矢印座標(px)
        addRenderableWidget(
            GuiProgress(
                IProgressInfoHandler { tile.getScaledProgress() },
                ProgressType.RIGHT,
                this,
                68,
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
    }

    override fun drawForegroundText(guiGraphics: GuiGraphics, mouseX: Int, mouseY: Int) {
        renderTitleText(guiGraphics)
        drawString(guiGraphics, playerInventoryTitle, inventoryLabelX, inventoryLabelY, titleTextColor())
        super.drawForegroundText(guiGraphics, mouseX, mouseY)
    }
}
