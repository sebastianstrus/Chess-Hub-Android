package com.sebastianstrus.chesshub.ui.ar.scene

import androidx.compose.animation.core.Easing
import com.sebastianstrus.chesshub.chess.Piece
import com.sebastianstrus.chesshub.chess.PieceColor
import com.sebastianstrus.chesshub.chess.PieceKind
import com.sebastianstrus.chesshub.chess.Square
import com.sebastianstrus.chesshub.game.BoardPiece
import com.sebastianstrus.chesshub.ui.theme.HubEasing
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot

/** A piece as it looks at one moment, in the coordinates of the board. */
class VisiblePiece(val piece: Piece, val position: Vec3, val scale: Float)

/** A thin line from the promotion square up to one of the pieces to choose from. */
class GuideLine(val from: Vec3, val to: Vec3)

/** How a square is coloured. */
sealed interface SquareTint {
    data object Plain : SquareTint
    data object Selected : SquareTint
    data object LastMove : SquareTint

    /** Pulsates between the plain colour (0) and gold (1). */
    data class Hint(val strength: Float) : SquareTint
}

/**
 * Brings the board to life: compares every new [BoardSnapshot] with the one before and turns the
 * differences into movements. What it shows depends only on the time that is asked for, in seconds;
 * it knows nothing about graphics.
 */
class BoardScene {

    private var current: BoardSnapshot? = null

    /** What is still shown until [switchAt], while the pieces of the old puzzle disappear. */
    private var previous: BoardSnapshot? = null
    private var switchAt = 0.0

    private var pieces = listOf<MovingPiece>()
    private var glows = listOf<Glow>()
    private var picker: Picker? = null
    private var hintSince = 0.0

    private var swap = Swap(Tween.constant(1f), Tween.constant(1f), wasFlat = false, isFlat = false)
    private var lamp = Tween.constant(0f)

    /** Until then something moves. */
    private var busyUntil = 0.0

    fun show(snapshot: BoardSnapshot, now: Double) {
        val old = current
        if (snapshot == old) return
        current = snapshot
        when {
            old == null -> {
                pieces = snapshot.pieces.map { MovingPiece(it).apply { size = tween(TINY, 1f, now, APPEAR, HubEasing.Out) } }
                swap = Swap(Tween.constant(1f), Tween.constant(1f), snapshot.isFlat, snapshot.isFlat)
                lamp = Tween.constant(if (snapshot.isLampOn) 1f else 0f)
                switchAt = now
            }
            old.boardId == snapshot.boardId -> movePieces(snapshot, now)
            old.puzzleId == snapshot.puzzleId -> pieces = snapshot.pieces.map { MovingPiece(it) }
            else -> replacePieces(old, snapshot, now)
        }
        if (old != null && old.isFlat != snapshot.isFlat) swapPieces(snapshot.isFlat, now)
        if (old != null && old.isLampOn != snapshot.isLampOn) {
            lamp = tween(lamp.at(now), if (snapshot.isLampOn) 1f else 0f, now, 0.12, HubEasing.InOut)
        }
        if (old?.checkedKing != snapshot.checkedKing) moveGlow(snapshot.checkedKing, now)
        if (old?.hint != snapshot.hint) hintSince = now
        if (old?.promotion != snapshot.promotion) {
            picker?.close(now)
            snapshot.promotion?.let { picker = Picker(it, snapshot.playerColor, now) }
        }
    }

    fun isAnimating(now: Double): Boolean = now <= busyUntil || current?.hint != null

    // region What is visible

    private fun shown(time: Double): BoardSnapshot? = if (time < switchAt) previous else current

    /** The whole board is turned around when the player has the black pieces. */
    fun yaw(time: Double): Float = if (shown(time)?.playerColor == PieceColor.BLACK) PI.toFloat() else 0f

    fun isFlat(time: Double): Boolean = if (time < swap.shrink.end) swap.wasFlat else swap.isFlat

    /** 0 when the lamp is off, 1 when it is on. */
    fun lamp(time: Double): Float = lamp.at(time)

    fun pieces(time: Double): List<VisiblePiece> {
        pieces = pieces.filter { time < it.disappearsAt }
        val scale = if (time < swap.shrink.end) swap.shrink.at(time) else swap.grow.at(time)
        val isFlat = isFlat(time)
        return pieces.mapNotNull { if (time < it.appearsAt) null else it.at(time, scale, isFlat) }
    }

    /** The pieces to choose from, floating above the promotion square. */
    fun promotionChoices(time: Double): List<VisiblePiece> = openPicker(time)?.choices(time).orEmpty()

    fun guideLines(time: Double): List<GuideLine> = openPicker(time)?.lines(time).orEmpty()

    private fun openPicker(time: Double): Picker? {
        if (picker?.isGone(time) == true) picker = null
        return picker
    }

    fun tint(square: Square, time: Double): SquareTint {
        val shown = shown(time) ?: return SquareTint.Plain
        return when {
            square == shown.selected -> SquareTint.Selected
            square == shown.hint -> SquareTint.Hint(hintStrength(time))
            square == shown.lastMove?.from || square == shown.lastMove?.to -> SquareTint.LastMove
            else -> SquareTint.Plain
        }
    }

    private fun hintStrength(time: Double): Float = (0.5 - 0.5 * cos((time - hintSince) * 2 * PI / HINT_PERIOD)).toFloat()

    /** Squares the selected piece can go to, with true for those where it takes something. */
    fun targets(time: Double): Map<Square, Boolean> {
        val shown = shown(time) ?: return emptyMap()
        return shown.targets.associateWith { target -> shown.pieces.any { it.square == target } }
    }

    /** The red glow below a king in check, with its size. */
    fun glows(time: Double): List<Pair<Square, Float>> {
        glows = glows.filter { time < it.disappearsAt }
        return glows.map { it.square to it.size.at(time) }
    }

    // endregion

    // region Touch

    /** What lies below the [ray], given in the coordinates of the board before it is turned for Black. */
    fun hit(ray: Ray, now: Double): BoardHit {
        val shown = shown(now) ?: return BoardHit.Outside
        val local = Placement(yaw = yaw(now)).toLocal(ray)
        if (shown.promotion != null) return promotionHit(local, now)

        val below = local.meet(BoardSize.SURFACE)?.let(BoardSize::squareAt)
        // A square the selected piece can go to wins over a tall piece that stands in front of it.
        if (below != null && below in shown.targets) return BoardHit.OnSquare(below)
        return (pieceHit(local, shown, now) ?: below)?.let(BoardHit::OnSquare) ?: BoardHit.Outside
    }

    /** The front-most piece the ray passes through, so that also the top of a tall piece can be tapped. */
    private fun pieceHit(ray: Ray, shown: BoardSnapshot, now: Double): Square? {
        if (isFlat(now)) return null
        return shown.pieces
            .mapNotNull { item ->
                val foot = BoardSize.center(item.square)
                val height = BoardSize.pieceHeight(item.piece.kind)
                distanceTo(ray, foot, height, radius = BoardSize.SQUARE * 0.45f)?.let { it to item.square }
            }
            .minByOrNull { (distance) -> distance }
            ?.second
    }

    private fun promotionHit(ray: Ray, now: Double): BoardHit {
        val choices = openPicker(now)?.choices(now).orEmpty()
        return choices
            .mapNotNull { choice ->
                val height = BoardSize.pieceHeight(choice.piece.kind)
                val foot = choice.position - Vec3(0f, height * 0.25f, 0f)
                distanceTo(ray, foot, height * 1.5f, radius = BoardSize.SQUARE * 0.5f)?.let { it to choice.piece.kind }
            }
            .minByOrNull { (distance) -> distance }
            ?.let { (_, kind) -> BoardHit.OnPromotion(kind) }
            ?: BoardHit.Outside
    }

    /** How far along the [ray] an upright cylinder is passed, or null when the ray misses it. */
    private fun distanceTo(ray: Ray, foot: Vec3, height: Float, radius: Float): Float? {
        val across = hypot(ray.direction.x, ray.direction.z)
        val dx = foot.x - ray.origin.x
        val dz = foot.z - ray.origin.z
        if (across < 1e-5f) {
            return if (hypot(dx, dz) <= radius) (foot.y + height - ray.origin.y) / ray.direction.y else null
        }
        val miss = abs(ray.direction.x * dz - ray.direction.z * dx) / across
        val distance = (dx * ray.direction.x + dz * ray.direction.z) / (across * across)
        val y = ray.origin.y + distance * ray.direction.y
        return distance.takeIf { miss <= radius && distance > 0 && y in foot.y - radius / 2..foot.y + height }
    }

    // endregion

    // region Changes

    private fun movePieces(snapshot: BoardSnapshot, now: Double) {
        val byId = snapshot.pieces.associateBy { it.id }
        var arrival = now
        for (moving in pieces) {
            val item = byId[moving.id] ?: continue
            if (item.square == moving.square) continue
            val isPlayer = item.piece.color == snapshot.playerColor
            moving.moveTo(item, now, if (isPlayer) PLAYER_MOVE else OPPONENT_MOVE)
            arrival = maxOf(arrival, moving.arrivesAt)
        }
        // A captured piece makes room just before the other one arrives.
        for (moving in pieces) {
            if (moving.id in byId || moving.disappearsAt < Double.POSITIVE_INFINITY) continue
            val start = now + (arrival - now) * 0.5
            moving.disappear(start, (arrival - start) * 0.8)
        }
        keepBusyUntil(arrival)
    }

    private fun replacePieces(old: BoardSnapshot, snapshot: BoardSnapshot, now: Double) {
        pieces.forEach { it.disappear(now, DISAPPEAR) }
        previous = old.copy(selected = null, targets = emptySet(), hint = null, promotion = null)
        switchAt = now + DISAPPEAR
        pieces = pieces + snapshot.pieces.map { item ->
            MovingPiece(item).apply {
                appearsAt = switchAt
                size = tween(TINY, 1f, switchAt, APPEAR, HubEasing.Out)
            }
        }
    }

    private fun swapPieces(isFlat: Boolean, now: Double) {
        val size = if (now < swap.shrink.end) swap.shrink.at(now) else swap.grow.at(now)
        val wasFlat = isFlat(now)
        val shrink = tween(size, TINY, now, SWAP_OUT, HubEasing.In)
        swap = Swap(shrink, tween(TINY, 1f, shrink.end, SWAP_IN, HubEasing.Out), wasFlat, isFlat)
    }

    private fun moveGlow(king: Square?, now: Double) {
        glows.forEach { it.fadeOut(now) }
        if (king != null) glows = glows + Glow(king, tween(0.35f, 1f, maxOf(now, switchAt), 0.35, HubEasing.Out))
    }

    private fun tween(from: Float, to: Float, start: Double, duration: Double, easing: Easing): Tween =
        Tween(from, to, start, duration, easing).also { keepBusyUntil(it.end) }

    private fun keepBusyUntil(time: Double) {
        busyUntil = maxOf(busyUntil, time)
    }

    // endregion

    /** Pieces shrink, change between 3D and 2D and grow again. */
    private class Swap(val shrink: Tween, val grow: Tween, val wasFlat: Boolean, val isFlat: Boolean)

    private inner class MovingPiece(item: BoardPiece) {
        val id = item.id
        var square = item.square
            private set
        var size = Tween.constant(1f)
        var appearsAt = Double.NEGATIVE_INFINITY
        var disappearsAt = Double.POSITIVE_INFINITY
            private set

        private var piece = item.piece

        /** What a promoted pawn turns into when it arrives. */
        private var pieceAfterMove = item.piece
        private var from = BoardSize.center(item.square)
        private var to = from
        private var progress = Tween.constant(1f)

        val arrivesAt: Double get() = progress.end

        fun moveTo(item: BoardPiece, now: Double, duration: Double) {
            piece = pieceAfterMove
            from = positionAt(now, isFlat = true)
            to = BoardSize.center(item.square)
            square = item.square
            pieceAfterMove = item.piece
            progress = tween(0f, 1f, now, duration, HubEasing.InOut)
        }

        fun disappear(start: Double, duration: Double) {
            size = tween(size.at(start), TINY, start, duration, HubEasing.In)
            disappearsAt = start + duration
        }

        fun at(time: Double, scale: Float, isFlat: Boolean) = VisiblePiece(
            piece = if (time < progress.end) piece else pieceAfterMove,
            position = positionAt(time, isFlat),
            scale = size.at(time) * scale,
        )

        /** Knights leap over the others, as they do in the rules; everything else slides. */
        private fun positionAt(time: Double, isFlat: Boolean): Vec3 {
            val share = progress.at(time)
            val position = mix(from, to, share)
            if (isFlat || piece.kind != PieceKind.KNIGHT) return position
            return position + Vec3.Up * (KNIGHT_LEAP * 4 * share * (1 - share))
        }
    }

    private inner class Glow(val square: Square, var size: Tween) {
        var disappearsAt = Double.POSITIVE_INFINITY
            private set

        fun fadeOut(now: Double) {
            if (disappearsAt < Double.POSITIVE_INFINITY) return
            size = tween(size.at(now), TINY, now, 0.28, HubEasing.In)
            disappearsAt = size.end
        }
    }

    private inner class Picker(square: Square, private val color: PieceColor, now: Double) {
        private val start = BoardSize.center(square)
        private val opening = tween(0f, 1f, now, 0.55, HubEasing.Out)
        private var closing = Tween.constant(1f)
        private var closesAt = Double.POSITIVE_INFINITY

        private val targets = CHOICES.mapIndexed { index, kind ->
            kind to start + Vec3((index - 1.5f) * BoardSize.SQUARE, BoardSize.SQUARE * 1.8f, 0f)
        }

        fun close(now: Double) {
            closing = tween(1f, 0f, now, 0.28, HubEasing.In)
            closesAt = closing.end
        }

        fun isGone(time: Double) = time >= closesAt

        fun choices(time: Double): List<VisiblePiece> = targets.map { (kind, target) ->
            VisiblePiece(Piece(color, kind), mix(start, target, opening.at(time)), maxOf(opening.at(time) * closing.at(time), TINY))
        }

        fun lines(time: Double): List<GuideLine> {
            val length = opening.at(time) * closing.at(time)
            return targets.map { (_, target) -> GuideLine(start, mix(start, target, length)) }
        }
    }

    companion object {
        private const val PLAYER_MOVE = 0.35
        private const val OPPONENT_MOVE = 0.55
        private const val HINT_PERIOD = 0.9
        private const val KNIGHT_LEAP = BoardSize.SQUARE * 1.6f

        /** Pieces never vanish completely while they change. */
        private const val TINY = 0.01f
        private const val SWAP_OUT = 0.28
        private const val SWAP_IN = 0.40

        private const val DISAPPEAR = 0.35
        private const val APPEAR = 0.45

        private val CHOICES = listOf(PieceKind.QUEEN, PieceKind.KNIGHT, PieceKind.ROOK, PieceKind.BISHOP)
    }
}
