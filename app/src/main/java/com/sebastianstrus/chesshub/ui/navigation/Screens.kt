package com.sebastianstrus.chesshub.ui.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.navigation3.runtime.NavKey
import com.sebastianstrus.chesshub.R
import com.sebastianstrus.chesshub.data.puzzles.PuzzleTheme
import kotlinx.serialization.Serializable

/** Every place the user can navigate to. */
@Serializable
sealed interface Screen : NavKey {
    /** Screens that need the whole window hide the tab bar. */
    val showsTabBar: Boolean get() = true

    @Serializable
    data object Home : Screen

    @Serializable
    data object Library : Screen

    @Serializable
    data object Favorites : Screen

    @Serializable
    data object Settings : Screen

    @Serializable
    data class PuzzleList(val theme: PuzzleTheme) : Screen

    /**
     * Solves a puzzle; with a [theme] the player can go on to the next puzzle of that category.
     * A new [visit] starts over, even with the same puzzle.
     */
    @Serializable
    data class Solver(val puzzleId: String, val theme: PuzzleTheme? = null, val visit: Int = 0) : Screen {
        override val showsTabBar get() = false
    }

    @Serializable
    data object DailyPuzzle : Screen {
        override val showsTabBar get() = false
    }

    /** Shows a puzzle in augmented reality; without an id a random unsolved one. */
    @Serializable
    data class AugmentedReality(val puzzleId: String? = null, val theme: PuzzleTheme? = null) : Screen {
        override val showsTabBar get() = false
    }

    @Serializable
    data object PuzzleRush : Screen {
        override val showsTabBar get() = false
    }

    @Serializable
    data object Statistics : Screen

    @Serializable
    data object Language : Screen

    @Serializable
    data object Credits : Screen

    @Serializable
    data object Paywall : Screen

    @Serializable
    data object Introduction : Screen

    /** The tabs with everything opened inside them; covers are placed on top of it. */
    @Serializable
    data object Main : Screen
}

enum class Tab(@param:StringRes val title: Int, @param:DrawableRes val icon: Int, val start: Screen) {
    HOME(R.string.tab_home, R.drawable.ic_house, Screen.Home),
    PUZZLES(R.string.tab_puzzles, R.drawable.ic_grid, Screen.Library),
    FAVORITES(R.string.tab_favorites, R.drawable.ic_heart, Screen.Favorites),
    SETTINGS(R.string.tab_settings, R.drawable.ic_gear, Screen.Settings),
}
