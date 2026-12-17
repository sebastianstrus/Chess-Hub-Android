package com.sebastianstrus.chesshub.ui.home

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sebastianstrus.chesshub.billing.PremiumRepository
import com.sebastianstrus.chesshub.data.DeviceClock
import com.sebastianstrus.chesshub.data.puzzles.Puzzle
import com.sebastianstrus.chesshub.data.puzzles.PuzzleLibrary
import com.sebastianstrus.chesshub.data.puzzles.PuzzleRepository
import com.sebastianstrus.chesshub.data.puzzles.PuzzleTheme
import com.sebastianstrus.chesshub.ui.puzzles.PuzzleCategory
import com.sebastianstrus.chesshub.ui.puzzles.categories
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

@Immutable
data class HomeState(
    val puzzleCount: Int,
    val solvedCount: Int,
    val favoriteCount: Int,
    val daily: Puzzle?,
    val isDailySolved: Boolean,
    val categories: List<PuzzleCategory>,
    val recentlySolved: List<Puzzle>,
)

class HomeViewModel(
    puzzles: PuzzleRepository,
    premium: PremiumRepository,
    private val clock: DeviceClock,
) : ViewModel() {

    /** Null while the puzzles are being loaded. */
    val state: StateFlow<HomeState?> = combine(puzzles.library, premium.isPremium, ::homeState)
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            homeState(puzzles.library.value, premium.isPremium.value),
        )

    private fun homeState(library: PuzzleLibrary?, isPremium: Boolean): HomeState? = library?.run {
        HomeState(
            puzzleCount = size,
            solvedCount = progress.solvedIds.size,
            favoriteCount = progress.favoriteIds.size,
            daily = daily,
            isDailySolved = progress.isDailySolved(clock.today()),
            categories = categories(PuzzleTheme.featured, isPremium),
            recentlySolved = recentlySolved,
        )
    }
}
