package com.sebastianstrus.chesshub.ui.puzzles

import androidx.compose.runtime.Immutable
import com.sebastianstrus.chesshub.data.puzzles.PuzzleLibrary
import com.sebastianstrus.chesshub.data.puzzles.PuzzleTheme

/** A category as it is offered on the Home screen and in the library. */
@Immutable
data class PuzzleCategory(val theme: PuzzleTheme, val count: Int, val isLocked: Boolean)

fun PuzzleLibrary.categories(themes: List<PuzzleTheme>, isPremium: Boolean): List<PuzzleCategory> =
    themes.map { PuzzleCategory(it, totalCount(it), isLocked = it.isPremium && !isPremium) }
