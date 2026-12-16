package io.github.nk00657.expandedmekanism.common.tile.duct

import io.github.nk00657.expandedmekanism.common.ExpandedLang
import io.github.nk00657.expandedmekanism.common.block.AirDuctBlock
import io.github.nk00657.expandedmekanism.common.block.AirDuctMode
import io.github.nk00657.expandedmekanism.common.capabilities.IAirDuctHandler
import io.github.nk00657.expandedmekanism.common.capabilities.ModCapabilities
import io.github.nk00657.expandedmekanism.registry.ModBlockEntities
import mekanism.api.Action
import mekanism.api.IConfigurable
import mekanism.api.text.EnumColor
import mekanism.api.text.TextComponentUtil
import mekanism.common.capabilities.Capabilities
import mekanism.common.capabilities.proxy.ProxyConfigurable
import mekanism.common.capabilities.proxy.ProxyConfigurable.ISidedConfigurable
import mekanism.common.util.MultipartUtils
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.network.protocol.Packet
import net.minecraft.network.protocol.game.ClientGamePacketListener
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket
import net.minecraft.world.InteractionResult
import net.minecraft.world.entity.player.Player
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.shapes.VoxelShape
import net.minecraftforge.common.capabilities.Capability
import net.minecraftforge.common.util.LazyOptional
import java.util.EnumMap

/**
 * 空気輸送専用ダクト（AirDuct）のBlockEntity。
 * 内部空気バッファ（10,000 mB）を保持し、隣接するAIR_DUCT_HANDLERとの平準化・吸い出し（PULL）・押し出し（PUSH）を行う。
 * Mekanism標準のGAS_HANDLER（IGasHandler）は一切公開せず、既存パイプとの接続を物理的に遮断する。
 */
class AirDuctBlockEntity(
    pos: BlockPos,
    state: BlockState
) : BlockEntity(ModBlockEntities.AIR_DUCT.get(), pos, state), ISidedConfigurable {

    /** ダクト内部の現在の空気貯蔵量（mB） */
    private var airStored: Long = 0L

    /** 各面（Direction）に設定されたユーザー設定モード */
    private val sideModes: EnumMap<Direction, AirDuctMode> =
        EnumMap<Direction, AirDuctMode>(Direction::class.java).apply {
            for (dir in Direction.entries) {
                put(dir, AirDuctMode.NORMAL)
            }
        }

    /** 隣接接続再計算が必要かどうかのフラグ */
    private var needsConnectionUpdate: Boolean = true

    // 面ごとのCapabilityキャッシュ（GAS_HANDLERは意図的に一切公開しない）
    private var nullAirHandler: LazyOptional<IAirDuctHandler> = createAirHandlerLazy(null)
    private var sidedAirHandlers: Array<LazyOptional<IAirDuctHandler>> =
        Array(Direction.entries.size) { idx -> createAirHandlerLazy(Direction.entries[idx]) }
    private var sidedConfigurables: Array<LazyOptional<IConfigurable>> =
        Array(Direction.entries.size) { idx -> createConfigurableLazy(Direction.entries[idx]) }

    private fun createAirHandlerLazy(side: Direction?): LazyOptional<IAirDuctHandler> {
        return LazyOptional.of { SidedAirHandler(side) }
    }

    private fun createConfigurableLazy(side: Direction): LazyOptional<IConfigurable> {
        return LazyOptional.of { ProxyConfigurable(this, side) }
    }

    fun getAirStoredInternal(): Long = airStored

    fun getSideMode(side: Direction): AirDuctMode = sideModes.getValue(side)

    fun requestConnectionUpdate() {
        needsConnectionUpdate = true
    }

    override fun onLoad() {
        super.onLoad()
        if (level?.isClientSide == false) {
            needsConnectionUpdate = true
        }
    }

    /**
     * 隣接ブロックのAIR_DUCT_HANDLER Capabilityを検査し、BlockStateの接続・描画状態を更新する。
     */
    fun updateConnections() {
        val currentLevel = level ?: return
        if (currentLevel.isClientSide) return

        var newState = blockState
        for (dir in Direction.entries) {
            val mode = sideModes.getValue(dir)
            val resolved = if (mode == AirDuctMode.NONE) {
                AirDuctMode.NONE
            } else {
                val neighborPos = worldPosition.relative(dir)
                val neighborBe = currentLevel.getBlockEntity(neighborPos)
                val handler = neighborBe?.getCapability(ModCapabilities.AIR_DUCT_HANDLER, dir.opposite)?.orElse(null)
                if (handler != null && handler.canConnectAirDuct(dir.opposite)) {
                    mode
                } else {
                    AirDuctMode.NONE
                }
            }
            newState = newState.setValue(AirDuctBlock.getProperty(dir), resolved)
        }

        if (newState != blockState) {
            currentLevel.setBlock(worldPosition, newState, Block.UPDATE_ALL)
        }
        needsConnectionUpdate = false
    }

    /**
     * コンフィギュレーター等で現在プレイヤーが狙っているサブボックスを判定し、該当面のDirectionを返す。
     * 中心コアを狙っている場合はnullを返す。
     */
    fun getSideLookingAt(player: Player): Direction? {
        val boxes = ArrayList<VoxelShape>(Direction.entries.size + 1)
        val connectedDirs = ArrayList<Direction>(Direction.entries.size)
        val state = blockState
        for (dir in Direction.entries) {
            if (state.getValue(AirDuctBlock.getProperty(dir)) != AirDuctMode.NONE) {
                boxes.add(AirDuctBlock.ARM_SHAPES.getValue(dir))
                connectedDirs.add(dir)
            }
        }
        boxes.add(AirDuctBlock.CORE_SHAPE)

        val result = MultipartUtils.collisionRayTrace(player, worldPosition, boxes) ?: return null
        if (!result.valid()) return null

        // MultipartUtils.collisionRayTraceは最初の要素のsubHitを-1で返すため+1補正する
        val boxIndex = result.subHit + 1
        return if (boxIndex in connectedDirs.indices) {
            connectedDirs[boxIndex]
        } else {
            null
        }
    }

    /**
     * 対象面のモードを NORMAL -> PULL -> PUSH -> NONE の順で切り替え、プレイヤーへ通知する。
     */
    fun cycleSideMode(player: Player, fallbackSide: Direction) {
        val targetSide = getSideLookingAt(player) ?: fallbackSide
        val nextMode = sideModes.getValue(targetSide).next()
        sideModes[targetSide] = nextMode
        setChanged()
        updateConnections()

        // 隣接ブロックへ接続状態の変化を通知（隣もAirDuctの場合、相手側の見た目も同期更新される）
        level?.updateNeighborsAt(worldPosition, blockState.block)
        syncToClient()

        val sideText = Component.literal(targetSide.getName().uppercase())
        val modeText = nextMode.langEntry.translateColored(nextMode.color)
        player.displayClientMessage(
            TextComponentUtil.build(EnumColor.GRAY, ExpandedLang.AIR_DUCT_TOGGLE_MODE.translate(sideText, modeText)),
            true
        )
    }

    /**
     * 対象面の現在モードとダクト内の空気貯蔵量をアクションバーへ表示する。
     */
    fun displaySideInfo(player: Player, fallbackSide: Direction) {
        val targetSide = getSideLookingAt(player) ?: fallbackSide
        val mode = sideModes.getValue(targetSide)
        val sideText = Component.literal(targetSide.getName().uppercase())
        val modeText = mode.langEntry.translateColored(mode.color)
        player.displayClientMessage(
            TextComponentUtil.build(
                EnumColor.GRAY,
                ExpandedLang.AIR_DUCT_VIEW_INFO.translate(sideText, modeText, airStored, CAPACITY)
            ),
            true
        )
    }

    /**
     * コンフィギュレーター（CONFIGURATE_*モード）で対象面の接続描画とモード判定用のボックスリストを返す。
     */
    fun getCollisionBoxes(): List<VoxelShape> {
        val list = ArrayList<VoxelShape>(Direction.entries.size + 1)
        val state = blockState
        for (dir in Direction.entries) {
            if (state.getValue(AirDuctBlock.getProperty(dir)) != AirDuctMode.NONE) {
                list.add(AirDuctBlock.ARM_SHAPES.getValue(dir))
            }
        }
        list.add(AirDuctBlock.CORE_SHAPE)
        return list
    }

    override fun onSneakRightClick(player: Player, side: Direction): InteractionResult {
        if (level?.isClientSide == false) {
            cycleSideMode(player, side)
        }
        return InteractionResult.SUCCESS
    }

    override fun onRightClick(player: Player, side: Direction): InteractionResult {
        if (level?.isClientSide == false) {
            displaySideInfo(player, side)
        }
        return InteractionResult.SUCCESS
    }

    private fun serverTick(currentLevel: Level) {
        if (needsConnectionUpdate) {
            updateConnections()
        }

        val initialStored = airStored

        // 1. PULL面の強制吸い出し（減圧・真空引き）を先に処理する
        for (dir in Direction.entries) {
            if (sideModes.getValue(dir) != AirDuctMode.PULL) continue
            val freeSpace = CAPACITY - airStored
            if (freeSpace <= 0L) break

            val neighbor = getNeighborAirHandler(currentLevel, dir) ?: continue
            if (!neighbor.canConnectAirDuct(dir.opposite)) continue

            val toPull = minOf(TRANSFER_RATE, freeSpace)
            val simulated = neighbor.extractAir(toPull, Action.SIMULATE)
            if (simulated > 0L) {
                val extracted = neighbor.extractAir(simulated, Action.EXECUTE)
                if (extracted > 0L) {
                    airStored = minOf(CAPACITY, airStored + extracted)
                }
            }
        }

        // 2. PUSH面の強制送り出し・NORMAL面の平準化を処理する
        for (dir in Direction.entries) {
            if (airStored <= 0L) break
            val mode = sideModes.getValue(dir)
            if (mode != AirDuctMode.PUSH && mode != AirDuctMode.NORMAL) continue

            val neighborPos = worldPosition.relative(dir)
            val neighborBe = currentLevel.getBlockEntity(neighborPos) ?: continue
            val neighborHandler = neighborBe.getCapability(ModCapabilities.AIR_DUCT_HANDLER, dir.opposite).orElse(null)
                ?: continue
            if (!neighborHandler.canConnectAirDuct(dir.opposite)) continue

            if (mode == AirDuctMode.PUSH) {
                val toPush = minOf(TRANSFER_RATE, airStored)
                val accepted = neighborHandler.insertAir(toPush, Action.EXECUTE)
                if (accepted > 0L) {
                    airStored -= accepted
                }
            } else {
                // NORMAL面：隣接もAirDuctで双方NORMALなら半量ずつ平準化、それ以外（AirVent等）なら端数切り上げで排出平準化
                if (neighborBe is AirDuctBlockEntity) {
                    if (neighborBe.getSideMode(dir.opposite) != AirDuctMode.NORMAL) continue
                    val otherAir = neighborBe.airStored
                    if (airStored > otherAir) {
                        val diff = (airStored - otherAir) / 2L
                        if (diff > 0L) {
                            val toTransfer = minOf(diff, TRANSFER_RATE)
                            val accepted = neighborHandler.insertAir(toTransfer, Action.EXECUTE)
                            if (accepted > 0L) {
                                airStored -= accepted
                            }
                        }
                    }
                } else {
                    val otherAir = neighborHandler.getAirStored()
                    if (airStored > otherAir) {
                        // 残り1mBでもAirVent等の終端設備へ完全に抜け切るよう切り上げ計算
                        val diff = (airStored - otherAir + 1L) / 2L
                        val toTransfer = minOf(diff, TRANSFER_RATE)
                        val accepted = neighborHandler.insertAir(toTransfer, Action.EXECUTE)
                        if (accepted > 0L) {
                            airStored -= accepted
                        }
                    }
                }
            }
        }

        if (airStored != initialStored) {
            setChanged()
        }
    }

    private fun getNeighborAirHandler(currentLevel: Level, dir: Direction): IAirDuctHandler? {
        val neighborBe = currentLevel.getBlockEntity(worldPosition.relative(dir)) ?: return null
        return neighborBe.getCapability(ModCapabilities.AIR_DUCT_HANDLER, dir.opposite).orElse(null)
    }

    private fun syncToClient() {
        val currentLevel = level ?: return
        if (!currentLevel.isClientSide) {
            currentLevel.sendBlockUpdated(worldPosition, blockState, blockState, Block.UPDATE_CLIENTS)
        }
    }

    override fun saveAdditional(tag: CompoundTag) {
        super.saveAdditional(tag)
        tag.putLong(NBT_AIR_STORED, airStored)
        val modesTag = CompoundTag()
        for (dir in Direction.entries) {
            modesTag.putInt(dir.getName(), sideModes.getValue(dir).ordinal)
        }
        tag.put(NBT_SIDE_MODES, modesTag)
    }

    override fun load(tag: CompoundTag) {
        super.load(tag)
        airStored = tag.getLong(NBT_AIR_STORED).coerceIn(0L, CAPACITY)
        if (tag.contains(NBT_SIDE_MODES)) {
            val modesTag = tag.getCompound(NBT_SIDE_MODES)
            for (dir in Direction.entries) {
                if (modesTag.contains(dir.getName())) {
                    sideModes[dir] = AirDuctMode.byOrdinalOrDefault(modesTag.getInt(dir.getName()))
                }
            }
        }
        needsConnectionUpdate = true
    }

    override fun getUpdateTag(): CompoundTag = saveWithoutMetadata()

    override fun getUpdatePacket(): Packet<ClientGamePacketListener>? {
        return ClientboundBlockEntityDataPacket.create(this)
    }

    override fun <T> getCapability(cap: Capability<T>, side: Direction?): LazyOptional<T> {
        if (!remove) {
            if (cap === ModCapabilities.AIR_DUCT_HANDLER) {
                val handler = if (side == null) nullAirHandler else sidedAirHandlers[side.ordinal]
                return handler.cast()
            }
            if (cap === Capabilities.CONFIGURABLE && side != null) {
                return sidedConfigurables[side.ordinal].cast()
            }
        }
        return super.getCapability(cap, side)
    }

    override fun invalidateCaps() {
        super.invalidateCaps()
        nullAirHandler.invalidate()
        sidedAirHandlers.forEach { it.invalidate() }
        sidedConfigurables.forEach { it.invalidate() }
    }

    override fun reviveCaps() {
        super.reviveCaps()
        nullAirHandler = createAirHandlerLazy(null)
        sidedAirHandlers = Array(Direction.entries.size) { idx -> createAirHandlerLazy(Direction.entries[idx]) }
        sidedConfigurables = Array(Direction.entries.size) { idx -> createConfigurableLazy(Direction.entries[idx]) }
    }

    /**
     * 面設定（NORMAL / PULL / PUSH / NONE）に応じて外部からの挿入・抽出を制御するIAirDuctHandler実装。
     */
    private inner class SidedAirHandler(private val side: Direction?) : IAirDuctHandler {

        override fun getAirStored(): Long = airStored

        override fun getAirCapacity(): Long = CAPACITY

        override fun insertAir(amount: Long, action: Action): Long {
            if (amount <= 0L) return 0L
            if (side != null) {
                val mode = sideModes.getValue(side)
                // NONE面およびPUSH専用面への外部からの逆流挿入を禁止
                if (mode == AirDuctMode.NONE || mode == AirDuctMode.PUSH) {
                    return 0L
                }
            }
            val freeSpace = CAPACITY - airStored
            val accepted = minOf(amount, freeSpace)
            if (accepted > 0L && action.execute()) {
                airStored += accepted
                setChanged()
            }
            return accepted
        }

        override fun extractAir(amount: Long, action: Action): Long {
            if (amount <= 0L) return 0L
            if (side != null) {
                val mode = sideModes.getValue(side)
                // NONE面およびPULL専用面からの外部による抜き取りを禁止
                if (mode == AirDuctMode.NONE || mode == AirDuctMode.PULL) {
                    return 0L
                }
            }
            val extracted = minOf(amount, airStored)
            if (extracted > 0L && action.execute()) {
                airStored -= extracted
                setChanged()
            }
            return extracted
        }

        override fun canConnectAirDuct(side: Direction): Boolean {
            return sideModes.getValue(side) != AirDuctMode.NONE
        }
    }

    companion object {
        // 内部バッファ容量：10,000 mB（要件例準拠・Mekanism基本チューブ相当の1ブロックバッファ）
        const val CAPACITY: Long = 10_000L

        // 1tickあたりの最大空気輸送レート：1,000 mB/t（10 tick = 0.5秒で満杯分を輸送可能）
        const val TRANSFER_RATE: Long = 1_000L

        private const val NBT_AIR_STORED = "airStored"
        private const val NBT_SIDE_MODES = "sideModes"

        @Suppress("UNUSED_PARAMETER")
        fun tickServer(level: Level, pos: BlockPos, state: BlockState, tile: AirDuctBlockEntity) {
            tile.serverTick(level)
        }
    }
}
