package com.sebastianstrus.chesshub.ui.solver

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sebastianstrus.chesshub.data.progress.ProgressRepository
import com.sebastianstrus.chesshub.data.progress.UserProgress
import com.sebastianstrus.chesshub.data.puzzles.Puzzle
import com.sebastianstrus.chesshub.data.puzzles.PuzzleRepository
import com.sebastianstrus.chesshub.data.puzzles.PuzzleTheme
import com.sebastianstrus.chesshub.data.settings.SettingsRepository
import com.sebastianstrus.chesshub.feedback.GameFeedback
import com.sebastianstrus.chesshub.review.ReviewManager
import com.sebastianstrus.chesshub.ui.board.BoardState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

enum class SolverPhase { PLAYING, SOLVED, FAILED }

/**
 * Solves one puzzle after the other.
 *
 * @param puzzleId the first puzzle, or null for the puzzle of the day.
 * @param theme the category to take the following puzzles from; null when there is only one puzzle.
 */
class SolverViewModel(
    private val puzzleId: String?,
    private val theme: PuzzleTheme?,
    private val puzzles: PuzzleRepository,
    private val progressRepository: ProgressRepository,
    private val settings: SettingsRepository,
    private val reviews: ReviewManager,
    private val savedState: SavedStateHandle,
    feedback: GameFeedback,
) : ViewModel() {

    val board = BoardState(viewModelScope, feedback, onPlayerMove = ::onPlayerMove)

    val progress: StateFlow<UserProgress> = progressRepository.progress

    /** Null until the puzzles have been loaded. */
    var puzzle by mutableStateOf<Puzzle?>(null)
        private set

    var phase by mutableStateOf(SolverPhase.PLAYING)
        private set

    /** The puzzle to go on with, once the current one is solved. */
    var nextPuzzle by mutableStateOf<Puzzle?>(null)
        private set

    /** True while the next puzzle is about to appear on its own. */
    var isAdvancing by mutableStateOf(false)
        private set

    private var finishing: Job? = null

    init {
        viewModelScope.launch {
            val library = puzzles.awaitLibrary()
            val id = savedState[CURRENT_PUZZLE] ?: puzzleId
            (id?.let(library::puzzle) ?: awaitDailyPuzzle()).let(::show)
        }
    }

    private suspend fun awaitDailyPuzzle(): Puzzle =
        puzzles.library.filterNotNull().first { it.daily != null }.daily!!

    fun show(puzzle: Puzzle) {
        finishing?.cancel()
        savedState[CURRENT_PUZZLE] = puzzle.id
        this.puzzle = puzzle
        phase = SolverPhase.PLAYING
        nextPuzzle = null
        isAdvancing = false
        board.start(puzzle)
    }

    fun retry() {
        puzzle?.let(::show)
    }

    fun showHint() {
        if (board.isHintVisible || board.session?.isSolved != false) return
        progressRepository.recordHint()
        board.showHint()
    }

    fun toggleFavorite() {
        puzzle?.let { progressRepository.toggleFavorite(it.id) }
    }

    private fun onPlayerMove(isCorrect: Boolean) {
        progressRepository.recordMove(isCorrect)
        if (!isCorrect) {
            phase = SolverPhase.FAILED
        } else if (board.session?.isSolved == true) {
            puzzle?.let(::finish)
        }
    }

    private fun finish(puzzle: Puzzle) {
        progressRepository.markSolved(puzzle.id)
        reviews.puzzleSolved()
        finishing = viewModelScope.launch {
            // Let the last move arrive before the banner changes.
            delay(600.milliseconds)
            val next = theme?.let { puzzles.library.value?.nextPuzzle(puzzle, it, puzzles.filter.value) }
            nextPuzzle = next
            isAdvancing = next != null && settings.current.autoAdvance
            phase = SolverPhase.SOLVED
            if (next != null && isAdvancing) {
                delay(600.milliseconds)
                show(next)
            }
        }
    }

    private companion object {
        const val CURRENT_PUZZLE = "puzzle"
    }
}
