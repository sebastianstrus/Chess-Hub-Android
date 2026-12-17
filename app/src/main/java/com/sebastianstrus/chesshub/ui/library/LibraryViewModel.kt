package com.sebastianstrus.chesshub.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sebastianstrus.chesshub.billing.PremiumRepository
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

class LibraryViewModel(private val puzzles: PuzzleRepository, premium: PremiumRepository) : ViewModel() {

    val isPremium: StateFlow<Boolean> = premium.isPremium

    val categories: StateFlow<List<PuzzleCategory>> = combine(puzzles.library, premium.isPremium, ::categories)
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            categories(puzzles.library.value, premium.isPremium.value),
        )

    private fun categories(library: PuzzleLibrary?, isPremium: Boolean): List<PuzzleCategory> =
        library?.categories(PuzzleTheme.browsable, isPremium).orEmpty()

    fun findPuzzle(id: String): Puzzle? = puzzles.library.value?.catalog?.search(id)
}
