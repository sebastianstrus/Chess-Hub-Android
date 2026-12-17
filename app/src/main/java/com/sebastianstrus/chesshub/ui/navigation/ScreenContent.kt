package com.sebastianstrus.chesshub.ui.navigation

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import com.sebastianstrus.chesshub.ui.ar.AugmentedRealityScreen
import com.sebastianstrus.chesshub.ui.components.LocalTabBarSpace
import com.sebastianstrus.chesshub.ui.components.TabBarSpace
import com.sebastianstrus.chesshub.ui.favorites.FavoritesScreen
import com.sebastianstrus.chesshub.ui.home.HomeScreen
import com.sebastianstrus.chesshub.ui.library.LibraryScreen
import com.sebastianstrus.chesshub.ui.list.PuzzleListScreen
import com.sebastianstrus.chesshub.ui.onboarding.OnboardingScreen
import com.sebastianstrus.chesshub.ui.paywall.PaywallScreen
import com.sebastianstrus.chesshub.ui.rush.PuzzleRushScreen
import com.sebastianstrus.chesshub.ui.settings.CreditsScreen
import com.sebastianstrus.chesshub.ui.settings.LanguageScreen
import com.sebastianstrus.chesshub.ui.settings.SettingsScreen
import com.sebastianstrus.chesshub.ui.solver.DailyPuzzleScreen
import com.sebastianstrus.chesshub.ui.solver.SolverScreen
import com.sebastianstrus.chesshub.ui.statistics.StatisticsScreen

@Composable
fun ScreenContent(screen: Screen, navigator: Navigator) {
    val space = if (screen.showsTabBar) {
        LocalTabBarSpace.current
    } else {
        TabBarSpace(bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding())
    }
    CompositionLocalProvider(LocalTabBarSpace provides space) { Content(screen, navigator) }
}

@Composable
private fun Content(screen: Screen, navigator: Navigator) {
    val open = navigator::open
    val back = navigator::back
    val openPaywall = { navigator.cover(Screen.Paywall) }
    when (screen) {
        Screen.Home -> HomeScreen(onOpen = open, onUnlock = openPaywall)
        Screen.Library -> LibraryScreen(onOpen = open, onUnlock = openPaywall)
        Screen.Favorites -> FavoritesScreen(onOpen = open)
        Screen.Settings -> SettingsScreen(onOpen = open, onCover = navigator::cover)
        is Screen.PuzzleList -> PuzzleListScreen(screen.theme, onOpen = open, onBack = back)
        is Screen.Solver -> SolverScreen(screen.puzzleId, screen.theme, onOpen = open, onBack = back)
        Screen.DailyPuzzle -> DailyPuzzleScreen(onOpen = open, onClose = back)
        Screen.PuzzleRush -> PuzzleRushScreen(onBack = back)
        Screen.Statistics -> StatisticsScreen(onBack = back)
        Screen.Language -> LanguageScreen(onBack = back)
        Screen.Credits -> CreditsScreen(onBack = back)
        Screen.Paywall -> PaywallScreen(onClose = back)
        Screen.Introduction -> OnboardingScreen(onFinished = back)
        is Screen.AugmentedReality -> AugmentedRealityScreen(
            screen.puzzleId,
            screen.theme,
            onPuzzleChanged = { navigator.syncSolver(it, screen.theme) },
            onBack = back,
        )
        Screen.Main -> Unit
    }
}
