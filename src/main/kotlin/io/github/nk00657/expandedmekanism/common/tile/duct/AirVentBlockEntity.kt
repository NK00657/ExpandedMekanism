package io.github.nk00657.expandedmekanism.common.tile.duct

import io.github.nk00657.expandedmekanism.common.ExpandedLang
import io.github.nk00657.expandedmekanism.common.capabilities.IAirDuctHandler
import io.github.nk00657.expandedmekanism.common.capabilities.ModCapabilities
import io.github.nk00657.expandedmekanism.registry.ModBlockEntities
import mekanism.api.Action
import mekanism.api.text.EnumColor
import mekanism.api.text.TextComponentUtil
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.nbt.CompoundTag
import net.minecraft.world.entity.player.Player
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.state.BlockState
import net.minecraftforge.common.capabilities.Capability
import net.minecraftforge.common.util.LazyOptional

/**
 * 簡易排気ベント（AirVentBlock）のBlockEntity。
 * AIR_DUCT_HANDLERを公開し、insertAirで受け入れた空気を蓄積せず即座に大気中へ破棄・消滅させる。
 * Mekanism標準のGAS_HANDLERは一切公開しない。
 */
class AirVentBlockEntity(
    pos: BlockPos,
    state: BlockState
) : BlockEntity(ModBlockEntities.AIR_VENT.get(), pos, state) {

    /** これまで排気・破棄した空気の累計量（デバッグ・単体テスト確認用） */
    private var totalVentedAir: Long = 0L

    private val handlerImpl = object : IAirDuctHandler {
        override fun getAirStored(): Long = 0L

        override fun getAirCapacity(): Long = Long.MAX_VALUE

        override fun insertAir(amount: Long, action: Action): Long {
            if (amount <= 0L) return 0L
            if (action.execute()) {
                // 受け入れた空気は保存せず即座に消滅させ、累計カウンターのみ更新する
                totalVentedAir += amount
                setChanged()
            }
            return amount
        }

        override fun extractAir(amount: Long, action: Action): Long = 0L

        override fun canConnectAirDuct(side: Direction): Boolean = true
    }

    private var airHandlerLazy: LazyOptional<IAirDuctHandler> = LazyOptional.of { handlerImpl }

    fun getTotalVentedAir(): Long = totalVentedAir

    fun displayVentInfo(player: Player) {
        player.displayClientMessage(
            TextComponentUtil.build(EnumColor.GRAY, ExpandedLang.AIR_VENT_INFO.translate(totalVentedAir)),
            true
        )
    }

    override fun saveAdditional(tag: CompoundTag) {
        super.saveAdditional(tag)
        tag.putLong(NBT_TOTAL_VENTED, totalVentedAir)
    }

    override fun load(tag: CompoundTag) {
        super.load(tag)
        totalVentedAir = tag.getLong(NBT_TOTAL_VENTED).coerceAtLeast(0L)
    }

    override fun <T> getCapability(cap: Capability<T>, side: Direction?): LazyOptional<T> {
        if (!remove && cap === ModCapabilities.AIR_DUCT_HANDLER) {
            return airHandlerLazy.cast()
        }
        return super.getCapability(cap, side)
    }

    override fun invalidateCaps() {
        super.invalidateCaps()
        airHandlerLazy.invalidate()
    }

    override fun reviveCaps() {
        super.reviveCaps()
        airHandlerLazy = LazyOptional.of { handlerImpl }
    }

    companion object {
        private const val NBT_TOTAL_VENTED = "totalVentedAir"
    }
}
