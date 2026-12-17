package com.sebastianstrus.chesshub.ui.ar

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sebastianstrus.chesshub.data.progress.ProgressRepository
import com.sebastianstrus.chesshub.data.puzzles.Puzzle
import com.sebastianstrus.chesshub.data.puzzles.PuzzleRepository
import com.sebastianstrus.chesshub.data.puzzles.PuzzleTheme
import com.sebastianstrus.chesshub.data.settings.SettingsRepository
import com.sebastianstrus.chesshub.feedback.GameFeedback
import com.sebastianstrus.chesshub.ui.ar.scene.BoardHit
import com.sebastianstrus.chesshub.ui.ar.scene.BoardSnapshot
import com.sebastianstrus.chesshub.ui.board.BoardState
import com.sebastianstrus.chesshub.ui.solver.SolverPhase
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

/**
 * Solves puzzles on the 3D board. A puzzle begins as soon as the board has been placed.
 *
 * @param puzzleId the first puzzle, or null for a random one.
 * @param theme the category to take the following puzzles from; null for random ones.
 */
class AugmentedRealityViewModel(
    private val puzzleId: String?,
    private val theme: PuzzleTheme?,
    private val puzzles: PuzzleRepository,
    private val progress: ProgressRepository,
    private val settings: SettingsRepository,
    private val savedState: SavedStateHandle,
    private val feedback: GameFeedback,
) : ViewModel() {

    val board = BoardState(viewModelScope, feedback, onPlayerMove = ::onPlayerMove)

    /** Null until the puzzles have been loaded. */
    var puzzle by mutableStateOf<Puzzle?>(null)
        private set

    var isPlaced by mutableStateOf(false)
        private set

    var phase by mutableStateOf(SolverPhase.PLAYING)
        private set

    /** The puzzle to go on with, once the current one is solved. */
    var nextPuzzle by mutableStateOf<Puzzle?>(null)
        private set

    /** True while the next puzzle is about to appear on its own. */
    var isAdvancing by mutableStateOf(false)
        private set

    /** What the board looks like, whenever it changes. */
    val snapshots: Flow<BoardSnapshot> =
        combine(snapshotFlow { describeBoard() }.filterNotNull(), settings.settings) { snapshot, settings ->
            snapshot.copy(
                theme = settings.boardTheme,
                pieceSet = settings.pieceSet,
                isFlat = settings.arFlatPieces,
                isLampOn = settings.arLightsOn,
            )
        }

    private var finishing: Job? = null

    init {
        viewModelScope.launch {
            val library = puzzles.awaitLibrary()
            val id = savedState[CURRENT_PUZZLE] ?: puzzleId
            val first = id?.let(library::puzzle) ?: library.randomPuzzle() ?: return@launch
            choose(first)
            if (isPlaced) board.start(first)
        }
    }

    private fun describeBoard(): BoardSnapshot? {
        val session = board.session ?: return null
        return BoardSnapshot(
            boardId = board.boardId,
            puzzleId = session.puzzle.id,
            playerColor = session.playerColor,
            pieces = session.pieces,
            lastMove = session.lastMove,
            checkedKing = session.position.checkedKing,
            selected = board.selected,
            targets = board.targets,
            hint = board.hint,
            promotion = board.promotion?.to,
        )
    }

    /** The board has found its place, so the game can begin. */
    fun placeBoard() {
        if (isPlaced) return
        isPlaced = true
        puzzle?.let { board.start(it) }
    }

    fun touch(hit: BoardHit) {
        // A wrong move has not been played, so the player can simply go on.
        if (phase == SolverPhase.FAILED) phase = SolverPhase.PLAYING
        when (hit) {
            is BoardHit.OnSquare -> if (hit.square == board.selected) board.cancel() else board.tap(hit.square)
            is BoardHit.OnPromotion -> board.promote(hit.kind)
            BoardHit.Outside -> board.cancelPromotion()
        }
    }

    fun dismissFailure() {
        phase = SolverPhase.PLAYING
    }

    fun retry() {
        val puzzle = puzzle ?: return
        choose(puzzle)
        board.start(puzzle)
    }

    /** The old pieces disappear and the new ones grow before the opponent moves. */
    fun show(next: Puzzle) {
        choose(next)
        board.start(next, firstMoveAfter = 1150.milliseconds)
    }

    private fun choose(puzzle: Puzzle) {
        finishing?.cancel()
        savedState[CURRENT_PUZZLE] = puzzle.id
        this.puzzle = puzzle
        phase = SolverPhase.PLAYING
        nextPuzzle = null
        isAdvancing = false
    }

    fun showHint() {
        if (board.isHintVisible || board.session?.isSolved != false) return
        progress.recordHint()
        board.showHint()
    }

    fun toggleLamp() {
        settings.update { copy(arLightsOn = !arLightsOn) }
        feedback.lightSwitch()
    }

    fun toggleFlatPieces() {
        settings.update { copy(arFlatPieces = !arFlatPieces) }
        feedback.selection()
        // The pieces to choose from would be left floating in the air.
        board.cancelPromotion()
    }

    private fun onPlayerMove(isCorrect: Boolean) {
        progress.recordMove(isCorrect)
        if (!isCorrect) {
            phase = SolverPhase.FAILED
        } else if (board.session?.isSolved == true) {
            puzzle?.let(::finish)
        }
    }

    private fun finish(puzzle: Puzzle) {
        progress.markSolvedInAr(puzzle.id)
        finishing = viewModelScope.launch {
            // The last move has to arrive first.
            delay(400.milliseconds)
            val next = following(puzzle)
            nextPuzzle = next
            isAdvancing = next != null && settings.current.autoAdvance
            phase = SolverPhase.SOLVED
            if (next != null && isAdvancing) {
                delay(1200.milliseconds)
                show(next)
            }
        }
    }

    private fun following(puzzle: Puzzle): Puzzle? {
        val library = puzzles.library.value ?: return null
        return if (theme != null) library.nextPuzzle(puzzle, theme, puzzles.filter.value) else library.randomPuzzle()
    }

    private companion object {
        const val CURRENT_PUZZLE = "puzzle"
    }
}
