package io.github.nk00657.expandedmekanism.common.block

import io.github.nk00657.expandedmekanism.common.tile.duct.AirVentBlockEntity
import mekanism.common.tags.MekanismTags
import mekanism.common.util.MekanismUtils
import mekanism.common.util.WorldUtils
import net.minecraft.core.BlockPos
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.entity.player.Player
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.BaseEntityBlock
import net.minecraft.world.level.block.RenderShape
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.BlockHitResult

/**
 * 空気ダクト（AirDuct）から送り込まれた空気を大気中へ逃がし、即座に破棄・消滅させる終端排気ベントブロック。
 * 減圧ループ（機械 -> AirDuct(PULL) -> AirVent）の単体テストおよび運用終端として使用する。
 */
class AirVentBlock(properties: Properties) : BaseEntityBlock(properties) {

    override fun newBlockEntity(pos: BlockPos, state: BlockState): BlockEntity {
        return AirVentBlockEntity(pos, state)
    }

    @Suppress("OVERRIDE_DEPRECATION")
    override fun getRenderShape(state: BlockState): RenderShape = RenderShape.MODEL

    @Suppress("OVERRIDE_DEPRECATION")
    override fun use(
        state: BlockState,
        level: Level,
        pos: BlockPos,
        player: Player,
        hand: InteractionHand,
        hit: BlockHitResult
    ): InteractionResult {
        val stack = player.getItemInHand(hand)

        // レンチまたはWRENCHモードのコンフィギュレーターでシフト右クリック時は安全撤去
        val isWrench = MekanismUtils.canUseAsWrench(stack) ||
            stack.`is`(MekanismTags.Items.WRENCHES) ||
            stack.`is`(MekanismTags.Items.TOOLS_WRENCH)
        if (isWrench && player.isShiftKeyDown) {
            if (!level.isClientSide) {
                WorldUtils.dismantleBlock(state, level, pos)
            }
            return InteractionResult.sidedSuccess(level.isClientSide)
        }

        // 素手でのメインハンド右クリック時は累計排気量を表示する（動作確認・テスト用）
        if (hand == InteractionHand.MAIN_HAND && stack.isEmpty) {
            if (!level.isClientSide) {
                (level.getBlockEntity(pos) as? AirVentBlockEntity)?.displayVentInfo(player)
            }
            return InteractionResult.sidedSuccess(level.isClientSide)
        }

        return InteractionResult.PASS
    }
}
