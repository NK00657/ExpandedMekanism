package io.github.nk00657.expandedmekanism.client.gui

import io.github.nk00657.expandedmekanism.common.ExpandedLang
import io.github.nk00657.expandedmekanism.common.tile.duct.AirVentBlockEntity
import io.github.nk00657.expandedmekanism.common.tile.duct.AirVentBlockEntity.VentStatus
import io.github.nk00657.expandedmekanism.registry.ModGases
import mekanism.api.chemical.gas.Gas
import mekanism.api.chemical.gas.GasStack
import mekanism.api.chemical.gas.IGasTank
import mekanism.api.math.FloatingLongSupplier
import mekanism.api.text.EnumColor
import mekanism.client.gui.GuiMekanismTile
import mekanism.client.gui.element.GuiInnerScreen
import mekanism.client.gui.element.bar.GuiVerticalPowerBar
import mekanism.client.gui.element.gauge.GaugeType
import mekanism.client.gui.element.gauge.GuiGasGauge
import mekanism.client.gui.element.gauge.GuiTankGauge.ITankInfoHandler
import mekanism.client.gui.element.tab.GuiEnergyTab
import mekanism.common.inventory.container.tile.MekanismTileContainer
import mekanism.common.inventory.warning.WarningTracker.WarningType
import mekanism.common.util.MekanismUtils
import mekanism.common.util.text.TextUtils
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.network.chat.Component
import net.minecraft.world.entity.player.Inventory
import java.util.function.BooleanSupplier

/**
 * 排気ベント（Air Vent）のGUIスクリーン。
 * 左側に充電スロット、中央に内部空気ゲージ、右寄りにステータススクリーン、右端にエネルギーバーを配置し、
 * GuiMekanismTile標準のセキュリティ・レッドストーン・アップグレードタブおよびエネルギータブを備える。
 */
class GuiAirVent(
    container: MekanismTileContainer<AirVentBlockEntity>,
    inv: Inventory,
    title: Component
) : GuiMekanismTile<AirVentBlockEntity, MekanismTileContainer<AirVentBlockEntity>>(
    container,
    inv,
    title
) {
    /**
     * AirVentはGAS_HANDLERを公開しないため、同期されたairStored値をGuiGasGaugeへ橋渡しする表示専用タンク。
     */
    private val displayAirTank: IGasTank = object : IGasTank {
        override fun getStack(): GasStack {
            val stored = tile.airStored
            return if (stored <= 0L) GasStack.EMPTY else GasStack(ModGases.AIR.get(), stored)
        }

        override fun setStack(stack: GasStack) {
            // 表示専用のため変更不可
        }

        override fun setStackUnchecked(stack: GasStack) {
            // 表示専用のため変更不可
        }

        override fun getCapacity(): Long = AirVentBlockEntity.CAPACITY

        override fun isValid(stack: GasStack): Boolean = stack.type === ModGases.AIR.get()

        override fun onContentsChanged() {
            // 表示専用のため何もしない
        }

        override fun isEmpty(): Boolean = tile.airStored <= 0L

        override fun getStored(): Long = tile.airStored

        override fun getType(): Gas = if (tile.airStored <= 0L) GasStack.EMPTY.type else ModGases.AIR.get()
    }

    init {
        inventoryLabelY += 2
        dynamicSlots = true
    }

    override fun addGuiElements() {
        super.addGuiElements()

        // 46, 13: 中央に配置する内部空気ゲージ（GaugeType.STANDARD: 18x60px）
        val tankHandler = object : ITankInfoHandler<IGasTank> {
            override fun getTank(): IGasTank = displayAirTank

            // -1を返すことでゲージドロッパーによる抜き取り・投入パケット送信を無効化する
            override fun getTankIndex(): Int = -1
        }
        addRenderableWidget(
            object : GuiGasGauge(
                tankHandler,
                GaugeType.STANDARD,
                this,
                46,
                13,
                GaugeType.STANDARD.gaugeOverlay.width + 2,
                GaugeType.STANDARD.gaugeOverlay.height + 2
            ) {
                override fun getTooltipText(): List<Component> {
                    return listOf(
                        ExpandedLang.GUI_AIR_VENT_AIR_STORED.translate(
                            TextUtils.format(tile.airStored),
                            TextUtils.format(AirVentBlockEntity.CAPACITY)
                        ),
                        ExpandedLang.GUI_AIR_VENT_MAX_RATE.translate(TextUtils.format(tile.maxExhaustRate))
                    )
                }
            }
        )

        // 72, 15, 86, 54: 稼働状態・現在排気レート・現在消費電力・空気残量を表示するスクリーン（px）
        addRenderableWidget(
            GuiInnerScreen(this, 72, 15, 86, 54) {
                val statusComponent = when (tile.ventStatus) {
                    VentStatus.ACTIVE -> ExpandedLang.GUI_AIR_VENT_STATUS_ACTIVE.translateColored(EnumColor.BRIGHT_GREEN)
                    VentStatus.NO_POWER -> ExpandedLang.GUI_AIR_VENT_STATUS_NO_POWER.translateColored(EnumColor.RED)
                    VentStatus.IDLE -> ExpandedLang.GUI_AIR_VENT_STATUS_IDLE.translateColored(EnumColor.GRAY)
                }
                listOf(
                    statusComponent,
                    ExpandedLang.GUI_AIR_VENT_EXHAUST_RATE.translate(TextUtils.format(tile.lastExhaustRate)),
                    ExpandedLang.GUI_AIR_VENT_ENERGY_USAGE.translate(MekanismUtils.getEnergyDisplayShort(tile.lastEnergyUsed)),
                    ExpandedLang.GUI_AIR_VENT_AIR_STORED.translate(
                        TextUtils.format(tile.airStored),
                        TextUtils.format(AirVentBlockEntity.CAPACITY)
                    )
                )
            }.tooltip {
                listOf(
                    ExpandedLang.GUI_AIR_VENT_MAX_RATE.translate(TextUtils.format(tile.maxExhaustRate)),
                    ExpandedLang.GUI_AIR_VENT_TOTAL_EXHAUSTED.translate(TextUtils.format(tile.totalVentedAir))
                )
            }
        )

        // 164, 15: 右端の標準垂直エネルギーバー（px）
        addRenderableWidget(
            GuiVerticalPowerBar(this, tile.energyContainer, 164, 15)
        ).warning(
            WarningType.NOT_ENOUGH_ENERGY,
            BooleanSupplier { tile.ventStatus == VentStatus.NO_POWER }
        )

        // 左側のエネルギータブ（実消費電力と充電必要量を表示・単位切替対応）
        addRenderableWidget(
            GuiEnergyTab(this, tile.energyContainer, FloatingLongSupplier { tile.lastEnergyUsed })
        )
    }

    override fun drawForegroundText(guiGraphics: GuiGraphics, mouseX: Int, mouseY: Int) {
        renderTitleText(guiGraphics)
        drawString(guiGraphics, playerInventoryTitle, inventoryLabelX, inventoryLabelY, titleTextColor())
        super.drawForegroundText(guiGraphics, mouseX, mouseY)
    }
}
