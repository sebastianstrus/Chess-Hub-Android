package com.sebastianstrus.chesshub.ui.list

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sebastianstrus.chesshub.data.progress.ProgressRepository
import com.sebastianstrus.chesshub.data.progress.UserProgress
import com.sebastianstrus.chesshub.data.puzzles.PuzzleFilter
import com.sebastianstrus.chesshub.data.puzzles.PuzzleLibrary
import com.sebastianstrus.chesshub.data.puzzles.PuzzleList
import com.sebastianstrus.chesshub.data.puzzles.PuzzleRepository
import com.sebastianstrus.chesshub.data.puzzles.PuzzleTheme
import com.sebastianstrus.chesshub.data.puzzles.RatingRange
import com.sebastianstrus.chesshub.data.puzzles.SolvedFilter
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

@Immutable
data class PuzzleListState(val puzzles: PuzzleList, val progress: UserProgress, val filter: PuzzleFilter)

/** The puzzles of one category that match the filter. */
class PuzzleListViewModel(
    private val theme: PuzzleTheme,
    private val puzzles: PuzzleRepository,
    private val progress: ProgressRepository,
) : ViewModel() {

    /** Null while the puzzles are being loaded. */
    val state: StateFlow<PuzzleListState?> = combine(puzzles.library, puzzles.filter, ::listState)
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            listState(puzzles.library.value, puzzles.filter.value),
        )

    private fun listState(library: PuzzleLibrary?, filter: PuzzleFilter): PuzzleListState? = library?.run {
        PuzzleListState(puzzles(theme, filter), progress, filter)
    }

    fun filterByRating(rating: RatingRange) = puzzles.setFilter(puzzles.filter.value.copy(rating = rating))

    fun filterBySolved(solved: SolvedFilter) = puzzles.setFilter(puzzles.filter.value.copy(solved = solved))

    fun toggleFavorite(puzzleId: String) = progress.toggleFavorite(puzzleId)
}
