package com.sebastianstrus.chesshub.ui.board

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.sebastianstrus.chesshub.chess.Move
import com.sebastianstrus.chesshub.chess.PieceKind
import com.sebastianstrus.chesshub.chess.Square
import com.sebastianstrus.chesshub.data.puzzles.Puzzle
import com.sebastianstrus.chesshub.feedback.GameFeedback
import com.sebastianstrus.chesshub.game.BoardPiece
import com.sebastianstrus.chesshub.game.PuzzleSession
import com.sebastianstrus.chesshub.game.Step
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/** A pawn has reached the last rank and the player has to choose what it becomes. */
data class PendingPromotion(val from: Square, val to: Square)

/**
 * Plays one puzzle on a board: makes the opponent's moves, judges the player's and remembers what
 * is selected. Everything runs on the main thread.
 *
 * @param onPlayerMove called after every attempt, with true for a correct move.
 */
@Stable
class BoardState(
    private val scope: CoroutineScope,
    private val feedback: GameFeedback,
    private val onPlayerMove: (Boolean) -> Unit,
) {
    var session by mutableStateOf<PuzzleSession?>(null)
        private set

    /** Grows every time a board is set up, so that the new pieces do not slide over from the old ones. */
    var boardId by mutableIntStateOf(0)
        private set

    var selected by mutableStateOf<Square?>(null)
        private set

    /** Where the selected piece can go. */
    var targets by mutableStateOf<Set<Square>>(emptySet())
        private set

    var promotion by mutableStateOf<PendingPromotion?>(null)
        private set

    var isHintVisible by mutableStateOf(false)
        private set

    /** Counts wrong moves; the board flashes red whenever it changes. */
    var mistakes by mutableIntStateOf(0)
        private set

    /** The piece taken by the last move; the board lets it fade away. */
    var lastCapture by mutableStateOf<BoardPiece?>(null)
        private set

    /** False when the player dropped the piece on its square, so it is already where it belongs. */
    var isLastMoveAnimated by mutableStateOf(true)
        private set

    /** The piece to move next, while the hint is on. */
    val hint: Square? get() = if (isHintVisible) session?.expectedMove?.from else null

    /** While locked the player cannot move anything. A new puzzle unlocks the board. */
    private var isLocked = false

    private var opponent: Job? = null

    /** Sets up [puzzle]; the opponent makes the first move after a moment. */
    fun start(puzzle: Puzzle, firstMoveAfter: Duration = FIRST_MOVE_DELAY) {
        opponent?.cancel()
        isLocked = false
        deselect()
        promotion = null
        isHintVisible = false
        lastCapture = null
        boardId++
        session = PuzzleSession.start(puzzle)
        playOpponent(after = firstMoveAfter)
    }

    fun lock() {
        isLocked = true
        cancel()
    }

    fun tap(square: Square) {
        val session = session ?: return
        if (isLocked) return
        val from = selected
        when {
            promotion != null -> cancelPromotion()
            from != null && square in targets -> tryMove(from, square, isDrop = false)
            session.canPickUp(square) -> select(square)
            else -> deselect()
        }
    }

    /** Starts dragging the piece on [square]; returns false when it cannot be moved now. */
    fun pickUp(square: Square): Boolean {
        if (isLocked || promotion != null || session?.canPickUp(square) != true) return false
        select(square)
        return true
    }

    fun drop(from: Square, to: Square) {
        if (from == to) deselect() else tryMove(from, to, isDrop = true)
    }

    fun promote(kind: PieceKind) {
        val pending = promotion ?: return
        promotion = null
        feedback.selection()
        play(Move(pending.from, pending.to, kind), isDrop = false)
    }

    fun cancelPromotion() {
        promotion = null
    }

    fun showHint() {
        isHintVisible = true
    }

    /** True while something is open on the board that the back gesture should close first. */
    val canCancel: Boolean get() = selected != null || promotion != null

    fun cancel() {
        deselect()
        cancelPromotion()
    }

    private fun select(square: Square) {
        feedback.selection()
        selected = square
        targets = session?.legalTargets(square).orEmpty()
    }

    private fun deselect() {
        selected = null
        targets = emptySet()
    }

    private fun tryMove(from: Square, to: Square, isDrop: Boolean) {
        deselect()
        if (session?.needsPromotion(from, to) == true) {
            promotion = PendingPromotion(from, to)
        } else {
            play(Move(from, to), isDrop)
        }
    }

    private fun play(move: Move, isDrop: Boolean) {
        val session = session ?: return
        if (!session.isPlayersTurn) return
        val step = session.playerMove(move)
        if (step == null) {
            feedback.failure()
            mistakes++
            onPlayerMove(false)
            return
        }
        show(step, isAnimated = !isDrop)
        isHintVisible = false
        if (step.session.isSolved) {
            scope.launch {
                delay(SUCCESS_SOUND_DELAY)
                feedback.success()
            }
        } else {
            playOpponent(after = REPLY_DELAY)
        }
        onPlayerMove(true)
    }

    private fun playOpponent(after: Duration) {
        opponent = scope.launch {
            delay(after)
            session?.opponentMove()?.let { show(it, isAnimated = true) }
        }
    }

    private fun show(step: Step, isAnimated: Boolean) {
        isLastMoveAnimated = isAnimated
        lastCapture = step.played.capturedOn?.let { square -> session?.pieces?.find { it.square == square } }
        session = step.session
        feedback.move(step.played)
    }

    private companion object {
        val FIRST_MOVE_DELAY = 800.milliseconds
        val REPLY_DELAY = 550.milliseconds
        val SUCCESS_SOUND_DELAY = 300.milliseconds
    }
}
