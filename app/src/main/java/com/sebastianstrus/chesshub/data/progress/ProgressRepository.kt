package com.sebastianstrus.chesshub.data.progress

import com.sebastianstrus.chesshub.data.DeviceClock
import com.sebastianstrus.chesshub.data.storage.PersistedState
import kotlinx.coroutines.flow.StateFlow

/** The player's progress, saved on the device. */
class ProgressRepository(
    private val saved: PersistedState<UserProgress>,
    private val clock: DeviceClock,
) {
    val progress: StateFlow<UserProgress> get() = saved.state

    suspend fun awaitLoaded() = saved.awaitLoaded()

    fun markSolved(puzzleId: String) = saved.update { it.withSolved(puzzleId, clock.today()) }

    /** Puzzles solved on the AR board also count for the AR statistics, every time. */
    fun markSolvedInAr(puzzleId: String) = saved.update {
        it.withSolved(puzzleId, clock.today()).copy(arSolvedCount = it.arSolvedCount + 1)
    }

    fun toggleFavorite(puzzleId: String) = saved.update { it.withFavoriteToggled(puzzleId) }

    fun recordMove(correct: Boolean) = saved.update { it.withMoveAttempt(correct, clock.now()) }

    fun recordHint() = saved.update { it.withHintUsed(clock.now()) }

    fun recordRushScore(score: Int) = saved.update { it.withRushScore(score, clock.now()) }

    fun setDailyPuzzle(daily: DailyPuzzle) = saved.update { it.copy(daily = daily) }

    fun reset() = saved.update { it.reset() }
}
