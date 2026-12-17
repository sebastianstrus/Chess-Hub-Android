package com.sebastianstrus.chesshub.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSerializable
import androidx.compose.runtime.setValue
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.serialization.NavBackStackSerializer
import com.sebastianstrus.chesshub.data.puzzles.PuzzleTheme

/**
 * Where the user is. Every tab remembers what is open in it, and screens that cover the whole app
 * lie on top of the tabs. Survives the death of the process.
 */
@Stable
class Navigator(
    val covers: NavBackStack<Screen>,
    private val tabs: Map<Tab, NavBackStack<Screen>>,
    selectedTab: MutableState<Tab>,
) {
    var tab: Tab by selectedTab
        private set

    val stack: NavBackStack<Screen> get() = stackOf(tab)

    fun stackOf(tab: Tab): NavBackStack<Screen> = tabs.getValue(tab)

    /** Switches to [tab]. Choosing the current tab again goes back to its first screen. */
    fun select(tab: Tab) {
        if (tab == this.tab) {
            while (stack.size > 1) stack.removeAt(stack.lastIndex)
        } else {
            this.tab = tab
        }
    }

    /** Opens [screen] on top of everything the current screen belongs to. */
    fun open(screen: Screen) {
        val target = if (covers.size > 1) covers else stack
        if (target.last() != screen) target.add(screen)
    }

    /** Opens [screen] on top of the whole app. */
    fun cover(screen: Screen) {
        if (covers.last() != screen) covers.add(screen)
    }

    fun back() {
        val target = if (covers.size > 1) covers else stack
        if (target.size > 1) target.removeAt(target.lastIndex)
    }

    /** The AR board has moved on to another puzzle: the solver below it follows, so both show the same one. */
    fun syncSolver(puzzleId: String, theme: PuzzleTheme?) {
        val target = if (covers.size > 1) covers else stack
        val index = target.lastIndex - 1
        val solver = target.getOrNull(index) as? Screen.Solver ?: return
        target[index] = Screen.Solver(puzzleId, theme, visit = solver.visit + 1)
    }

    /** Opens what a notification or a shortcut leads to. */
    fun follow(link: DeepLink) = cover(
        when (link) {
            DeepLink.DAILY_PUZZLE -> Screen.DailyPuzzle
            DeepLink.AUGMENTED_REALITY -> Screen.AugmentedReality()
            DeepLink.PUZZLE_RUSH -> Screen.PuzzleRush
        },
    )
}

@Composable
fun rememberNavigator(): Navigator {
    val covers = rememberBackStack(Screen.Main)
    val tabs = Tab.entries.associateWith { rememberBackStack(it.start) }
    val selected = rememberSaveable { mutableStateOf(Tab.HOME) }
    return remember { Navigator(covers, tabs, selected) }
}

@Composable
private fun rememberBackStack(start: Screen): NavBackStack<Screen> =
    rememberSerializable(serializer = NavBackStackSerializer(Screen.serializer())) { NavBackStack(start) }
