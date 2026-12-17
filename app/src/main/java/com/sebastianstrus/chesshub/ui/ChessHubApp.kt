package com.sebastianstrus.chesshub.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sebastianstrus.chesshub.data.puzzles.PuzzleFilter
import com.sebastianstrus.chesshub.data.puzzles.PuzzleRepository
import com.sebastianstrus.chesshub.data.puzzles.RatingRange
import com.sebastianstrus.chesshub.data.puzzles.SolvedFilter
import com.sebastianstrus.chesshub.di.AppContainer
import com.sebastianstrus.chesshub.di.LocalAppContainer
import com.sebastianstrus.chesshub.ui.board.BoardStyle
import com.sebastianstrus.chesshub.ui.board.LocalBoardStyle
import com.sebastianstrus.chesshub.ui.board.LocalPieceImages
import com.sebastianstrus.chesshub.ui.board.PieceImages
import com.sebastianstrus.chesshub.ui.navigation.DeepLink
import com.sebastianstrus.chesshub.ui.navigation.HubNavigation
import com.sebastianstrus.chesshub.ui.navigation.rememberNavigator
import com.sebastianstrus.chesshub.ui.onboarding.OnboardingScreen
import com.sebastianstrus.chesshub.ui.splash.SplashScreen
import com.sebastianstrus.chesshub.ui.theme.ChessHubTheme
import com.sebastianstrus.chesshub.ui.theme.HubColors
import com.sebastianstrus.chesshub.ui.theme.HubEasing

private enum class Stage { SPLASH, INTRODUCTION, HUB }

@Composable
fun ChessHubApp(container: AppContainer, deepLink: DeepLink?, onDeepLinkOpened: () -> Unit) {
    val settings by container.settings.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current.applicationContext
    val navigator = rememberNavigator()
    var stage by rememberSaveable { mutableStateOf(Stage.SPLASH) }
    RestoredFilter(container.puzzles)

    ChessHubTheme {
        CompositionLocalProvider(
            LocalAppContainer provides container,
            LocalPieceImages provides remember { PieceImages(context) },
            LocalBoardStyle provides BoardStyle(settings.boardTheme, settings.pieceSet),
        ) {
            Box(Modifier.fillMaxSize().background(HubColors.Background)) {
                Crossfade(stage, animationSpec = tween(500, easing = HubEasing.InOut), label = "stage") { current ->
                    when (current) {
                        Stage.SPLASH -> SplashScreen(
                            awaitData = {
                                container.settings.awaitLoaded()
                                container.puzzles.awaitLibrary()
                            },
                            onFinished = { stage = if (settings.hasSeenOnboarding) Stage.HUB else Stage.INTRODUCTION },
                        )
                        Stage.INTRODUCTION -> OnboardingScreen(
                            onFinished = {
                                container.settings.update { copy(hasSeenOnboarding = true) }
                                stage = Stage.HUB
                            },
                        )
                        Stage.HUB -> HubNavigation(navigator)
                    }
                }
            }
        }
    }

    LaunchedEffect(stage, deepLink) {
        if (stage == Stage.HUB && deepLink != null) {
            navigator.follow(deepLink)
            onDeepLinkOpened()
        }
    }
}

/** The filter of the puzzle lists, like the open screens, comes back after the system has closed the app in the background. */
@Composable
private fun RestoredFilter(puzzles: PuzzleRepository) {
    val saver = listSaver<PuzzleRepository, Enum<*>>(
        save = { it.filter.value.run { listOf(rating, solved) } },
        restore = { (rating, solved) ->
            puzzles.apply { setFilter(PuzzleFilter(rating as RatingRange, solved as SolvedFilter)) }
        },
    )
    rememberSaveable(saver = saver) { puzzles }
}
