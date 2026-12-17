package io.github.nk00657.expandedmekanism.common.block

import io.github.nk00657.expandedmekanism.common.tile.duct.AirDuctBlockEntity
import io.github.nk00657.expandedmekanism.registry.ModBlockEntities
import mekanism.common.registries.MekanismItems
import mekanism.common.tags.MekanismTags
import mekanism.common.util.MekanismUtils
import mekanism.common.util.MultipartUtils
import mekanism.common.util.WorldUtils
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.BlockGetter
import net.minecraft.world.level.Level
import net.minecraft.world.level.LevelReader
import net.minecraft.world.level.block.BaseEntityBlock
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.RenderShape
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.entity.BlockEntityTicker
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.state.StateDefinition
import net.minecraft.world.level.block.state.properties.EnumProperty
import net.minecraft.world.level.pathfinder.PathComputationType
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.shapes.BooleanOp
import net.minecraft.world.phys.shapes.CollisionContext
import net.minecraft.world.phys.shapes.EntityCollisionContext
import net.minecraft.world.phys.shapes.Shapes
import net.minecraft.world.phys.shapes.VoxelShape
import java.util.EnumMap

/**
 * 空気輸送専用ダクト（AirDuct）ブロック。
 * MekanismのPressurizedTubeは継承せず、独立したBaseEntityBlockとして軽量実装している。
 * 中心コア（6x6x6）と、隣接AIR_DUCT_HANDLERを検知した方向へ伸びるアーム（6x6x5）を動的に接続・描画する。
 */
@Suppress("DEPRECATION")
class AirDuctBlock(properties: Properties) : BaseEntityBlock(properties) {

    init {
        var defaultState = stateDefinition.any()
        for (dir in Direction.entries) {
            defaultState = defaultState.setValue(SIDE_PROPERTIES.getValue(dir), AirDuctMode.NONE)
        }
        registerDefaultState(defaultState)
    }

    override fun createBlockStateDefinition(builder: StateDefinition.Builder<Block, BlockState>) {
        SIDE_PROPERTIES.values.forEach { builder.add(it) }
    }

    override fun newBlockEntity(pos: BlockPos, state: BlockState): BlockEntity {
        return AirDuctBlockEntity(pos, state)
    }

    override fun <T : BlockEntity> getTicker(
        level: Level,
        state: BlockState,
        blockEntityType: BlockEntityType<T>
    ): BlockEntityTicker<T>? {
        // サーバー側でのみ空気輸送・平準化ティックを実行する
        return if (level.isClientSide) {
            null
        } else {
            createTickerHelper(blockEntityType, ModBlockEntities.AIR_DUCT.get(), AirDuctBlockEntity::tickServer)
        }
    }

    @Suppress("OVERRIDE_DEPRECATION")
    override fun getRenderShape(state: BlockState): RenderShape = RenderShape.MODEL

    @Suppress("OVERRIDE_DEPRECATION")
    override fun isPathfindable(
        state: BlockState,
        level: BlockGetter,
        pos: BlockPos,
        type: PathComputationType
    ): Boolean = false

    @Suppress("OVERRIDE_DEPRECATION")
    override fun getShape(
        state: BlockState,
        level: BlockGetter,
        pos: BlockPos,
        context: CollisionContext
    ): VoxelShape {
        // コンフィギュレーターまたはレンチを所持している場合、狙っているコアまたはアーム単体をハイライト表示する
        if (context is EntityCollisionContext) {
            val entity = context.entity
            if (entity is Player && isHoldingConfigurationTool(entity)) {
                val tile = level.getBlockEntity(pos) as? AirDuctBlockEntity
                if (tile != null) {
                    val result = MultipartUtils.collisionRayTrace(entity, pos, tile.getCollisionBoxes())
                    if (result != null && result.valid()) {
                        return result.bounds
                    }
                }
            }
        }
        return getCombinedShape(state)
    }

    @Suppress("OVERRIDE_DEPRECATION")
    override fun getCollisionShape(
        state: BlockState,
        level: BlockGetter,
        pos: BlockPos,
        context: CollisionContext
    ): VoxelShape {
        return getCombinedShape(state)
    }

    @Suppress("OVERRIDE_DEPRECATION")
    override fun getOcclusionShape(state: BlockState, level: BlockGetter, pos: BlockPos): VoxelShape {
        return getCombinedShape(state)
    }

    override fun setPlacedBy(
        level: Level,
        pos: BlockPos,
        state: BlockState,
        placer: LivingEntity?,
        stack: ItemStack
    ) {
        super.setPlacedBy(level, pos, state, placer, stack)
        if (!level.isClientSide) {
            (level.getBlockEntity(pos) as? AirDuctBlockEntity)?.updateConnections()
        }
    }

    @Suppress("OVERRIDE_DEPRECATION")
    override fun onPlace(
        state: BlockState,
        level: Level,
        pos: BlockPos,
        oldState: BlockState,
        isMoving: Boolean
    ) {
        super.onPlace(state, level, pos, oldState, isMoving)
        if (!level.isClientSide && !oldState.`is`(this)) {
            (level.getBlockEntity(pos) as? AirDuctBlockEntity)?.requestConnectionUpdate()
        }
    }

    @Suppress("OVERRIDE_DEPRECATION")
    override fun neighborChanged(
        state: BlockState,
        level: Level,
        pos: BlockPos,
        neighborBlock: Block,
        neighborPos: BlockPos,
        isMoving: Boolean
    ) {
        super.neighborChanged(state, level, pos, neighborBlock, neighborPos, isMoving)
        if (!level.isClientSide) {
            (level.getBlockEntity(pos) as? AirDuctBlockEntity)?.updateConnections()
        }
    }

    override fun onNeighborChange(state: BlockState, level: LevelReader, pos: BlockPos, neighbor: BlockPos) {
        super.onNeighborChange(state, level, pos, neighbor)
        if (!level.isClientSide) {
            (level.getBlockEntity(pos) as? AirDuctBlockEntity)?.updateConnections()
        }
    }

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

        // レンチまたはWRENCHモードのコンフィギュレーターによる操作
        if (isWrenchItem(stack)) {
            if (!level.isClientSide) {
                if (player.isShiftKeyDown) {
                    // シフト右クリックでMekanismパイプ同様に安全撤去（アイテム化）
                    WorldUtils.dismantleBlock(state, level, pos)
                } else {
                    // レンチ通常右クリックでクリックした面／アームのモード切替
                    val tile = level.getBlockEntity(pos) as? AirDuctBlockEntity
                    tile?.cycleSideMode(player, hit.direction)
                }
            }
            return InteractionResult.sidedSuccess(level.isClientSide)
        }

        // 素手でのメインハンド右クリック時は現在の空気貯蔵量と面モードを確認表示（テスト・デバッグ用）
        if (hand == InteractionHand.MAIN_HAND && stack.isEmpty) {
            if (!level.isClientSide) {
                val tile = level.getBlockEntity(pos) as? AirDuctBlockEntity
                tile?.displaySideInfo(player, hit.direction)
            }
            return InteractionResult.sidedSuccess(level.isClientSide)
        }

        return InteractionResult.PASS
    }

    companion object {
        // 中心コア：6x6x6（ブロック座標 5..11）
        val CORE_SHAPE: VoxelShape = box(5.0, 5.0, 5.0, 11.0, 11.0, 11.0)

        // 各方向のアーム：6x6x5（コア端からブロック境界まで）
        val ARM_SHAPES: EnumMap<Direction, VoxelShape> = EnumMap<Direction, VoxelShape>(Direction::class.java).apply {
            put(Direction.DOWN, box(5.0, 0.0, 5.0, 11.0, 5.0, 11.0))
            put(Direction.UP, box(5.0, 11.0, 5.0, 11.0, 16.0, 11.0))
            put(Direction.NORTH, box(5.0, 5.0, 0.0, 11.0, 11.0, 5.0))
            put(Direction.SOUTH, box(5.0, 5.0, 11.0, 11.0, 11.0, 16.0))
            put(Direction.WEST, box(0.0, 5.0, 5.0, 5.0, 11.0, 11.0))
            put(Direction.EAST, box(11.0, 5.0, 5.0, 16.0, 11.0, 11.0))
        }

        // 6方向それぞれの接続描画用BlockStateプロパティ
        val SIDE_PROPERTIES: EnumMap<Direction, EnumProperty<AirDuctMode>> =
            EnumMap<Direction, EnumProperty<AirDuctMode>>(Direction::class.java).apply {
                for (dir in Direction.entries) {
                    // MODIFIED: BlockStateプロパティ名は小文字([a-z0-9_])のみ許可されるためdir.getName()を使用
                    put(dir, EnumProperty.create(dir.getName(), AirDuctMode::class.java))
                }
            }

        // 6面の接続有無（2^6 = 64通り）の結合VoxelShapeキャッシュ
        private val SHAPE_CACHE: Array<VoxelShape?> = arrayOfNulls(64)

        fun getProperty(side: Direction): EnumProperty<AirDuctMode> = SIDE_PROPERTIES.getValue(side)

        /**
         * 現在のBlockStateからコア＋接続中アームを結合したVoxelShapeをキャッシュ経由で取得する。
         */
        fun getCombinedShape(state: BlockState): VoxelShape {
            var mask = 0
            for (dir in Direction.entries) {
                if (state.getValue(getProperty(dir)) != AirDuctMode.NONE) {
                    mask = mask or (1 shl dir.ordinal)
                }
            }
            val cached = SHAPE_CACHE[mask]
            if (cached != null) return cached

            var combined = CORE_SHAPE
            for (dir in Direction.entries) {
                if ((mask and (1 shl dir.ordinal)) != 0) {
                    combined = Shapes.joinUnoptimized(combined, ARM_SHAPES.getValue(dir), BooleanOp.OR)
                }
            }
            val optimized = combined.optimize()
            SHAPE_CACHE[mask] = optimized
            return optimized
        }

        private fun isWrenchItem(stack: ItemStack): Boolean {
            return MekanismUtils.canUseAsWrench(stack) ||
                stack.`is`(MekanismTags.Items.WRENCHES) ||
                stack.`is`(MekanismTags.Items.TOOLS_WRENCH)
        }

        private fun isHoldingConfigurationTool(player: Player): Boolean {
            return isConfigToolStack(player.mainHandItem) || isConfigToolStack(player.offhandItem)
        }

        private fun isConfigToolStack(stack: ItemStack): Boolean {
            if (stack.isEmpty) return false
            return stack.`is`(MekanismItems.CONFIGURATOR.asItem()) ||
                stack.`is`(MekanismTags.Items.CONFIGURATORS) ||
                stack.`is`(MekanismTags.Items.WRENCHES) ||
                stack.`is`(MekanismTags.Items.TOOLS_WRENCH)
        }
    }
}
