package com.sebastianstrus.chesshub.ui.rush

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sebastianstrus.chesshub.data.progress.ProgressRepository
import com.sebastianstrus.chesshub.data.progress.UserProgress
import com.sebastianstrus.chesshub.data.puzzles.Puzzle
import com.sebastianstrus.chesshub.data.puzzles.PuzzleRepository
import com.sebastianstrus.chesshub.feedback.GameFeedback
import com.sebastianstrus.chesshub.game.RushGame
import com.sebastianstrus.chesshub.ui.board.BoardState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlin.random.Random
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource

enum class RushStage { READY, PLAYING, GAME_OVER }

class PuzzleRushViewModel(
    private val puzzles: PuzzleRepository,
    private val progressRepository: ProgressRepository,
    private val feedback: GameFeedback,
) : ViewModel() {

    val board = BoardState(viewModelScope, feedback, onPlayerMove = ::onPlayerMove)

    val progress: StateFlow<UserProgress> = progressRepository.progress

    var stage by mutableStateOf(RushStage.READY)
        private set

    var game by mutableStateOf(RushGame())
        private set

    var puzzle by mutableStateOf<Puzzle?>(null)
        private set

    /** Whether the last move was correct, for a short moment after it. */
    var lastResult by mutableStateOf<Boolean?>(null)
        private set

    var isRecord by mutableStateOf(false)
        private set

    private val played = mutableSetOf<Int>()
    private var timer: Job? = null
    private var pending: Job? = null

    fun start() {
        viewModelScope.launch {
            puzzles.awaitLibrary()
            played.clear()
            game = RushGame()
            lastResult = null
            showNextPuzzle()
            stage = RushStage.PLAYING
            resume()
        }
    }

    /** Lets the clock run while the game is on the screen. */
    fun resume() {
        if (stage != RushStage.PLAYING) return
        timer?.cancel()
        timer = viewModelScope.launch {
            var last = TimeSource.Monotonic.markNow()
            while (!game.isOver) {
                delay(100.milliseconds)
                val passed = last.elapsedNow()
                last += passed
                game = game.withTimePassed(passed)
            }
            // After the last mistake the board stays visible for a moment.
            if (pending?.isActive != true || game.lives > 0) finish()
        }
    }

    fun pause() {
        timer?.cancel()
    }

    private fun onPlayerMove(isCorrect: Boolean) {
        progressRepository.recordMove(isCorrect)
        game = game.withMove(isCorrect)
        lastResult = isCorrect
        // A solved puzzle has its own sound, but one correct move is enough here.
        if (isCorrect && board.session?.isSolved == false) feedback.success()
        board.lock()
        pending = viewModelScope.launch {
            delay(if (game.isOver) 300.milliseconds else 500.milliseconds)
            lastResult = null
            if (game.isOver) finish() else showNextPuzzle()
        }
    }

    private fun showNextPuzzle() {
        val catalog = puzzles.library.value?.catalog ?: return
        if (played.size == catalog.size) played.clear()
        var index: Int
        do index = Random.nextInt(catalog.size) while (!played.add(index))
        puzzle = catalog[index].also(board::start)
    }

    private fun finish() {
        timer?.cancel()
        pending?.cancel()
        board.lock()
        lastResult = null
        isRecord = progress.value.isRushRecord(game.score)
        progressRepository.recordRushScore(game.score)
        stage = RushStage.GAME_OVER
    }
}
