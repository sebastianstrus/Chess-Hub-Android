package com.sebastianstrus.chesshub.ui

import android.icu.text.BreakIterator
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.ForcedSize
import androidx.compose.ui.test.Locales
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.then
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.sebastianstrus.chesshub.appContainer
import com.sebastianstrus.chesshub.data.language.AppLanguage
import com.sebastianstrus.chesshub.data.puzzles.PuzzleTheme
import com.sebastianstrus.chesshub.di.LocalAppContainer
import com.sebastianstrus.chesshub.ui.board.LocalPieceImages
import com.sebastianstrus.chesshub.ui.board.PieceImages
import com.sebastianstrus.chesshub.ui.components.rememberGlassBackdrop
import com.sebastianstrus.chesshub.ui.favorites.FavoritesScreen
import com.sebastianstrus.chesshub.ui.home.HomeScreen
import com.sebastianstrus.chesshub.ui.library.LibraryScreen
import com.sebastianstrus.chesshub.ui.list.PuzzleListScreen
import com.sebastianstrus.chesshub.ui.navigation.BottomTabBar
import com.sebastianstrus.chesshub.ui.navigation.Tab
import com.sebastianstrus.chesshub.ui.onboarding.OnboardingScreen
import com.sebastianstrus.chesshub.ui.paywall.PaywallScreen
import com.sebastianstrus.chesshub.ui.rush.PuzzleRushScreen
import com.sebastianstrus.chesshub.ui.settings.SettingsScreen
import com.sebastianstrus.chesshub.ui.solver.SolverScreen
import com.sebastianstrus.chesshub.ui.statistics.StatisticsScreen
import com.sebastianstrus.chesshub.ui.theme.ChessHubTheme
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Locale

/** Draws the screens in all languages on a small phone and looks for texts that are cut off or torn apart. */
@RunWith(AndroidJUnit4::class)
class TextFitTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val deviceLocale = Locale.getDefault()
    private var language by mutableStateOf(AppLanguage.ENGLISH)
    private var screen by mutableStateOf<@Composable () -> Unit>({})

    @After
    fun restoreLocale() = Locale.setDefault(deviceLocale)

    @Test
    fun everyTextFits() {
        val container = compose.activity.appContainer
        container.puzzles.load()
        val puzzle = runBlocking { container.puzzles.awaitLibrary() }.puzzles(PuzzleTheme.MATE_IN_1).first()
        val screens = mapOf<String, @Composable () -> Unit>(
            "Introduction" to { OnboardingScreen(onFinished = {}) },
            "Home" to { HomeScreen(onOpen = {}, onUnlock = {}) },
            "Library" to { LibraryScreen(onOpen = {}, onUnlock = {}) },
            "List" to { PuzzleListScreen(PuzzleTheme.MATE_IN_1, onOpen = {}, onBack = {}) },
            "Favorites" to { FavoritesScreen(onOpen = {}) },
            "Settings" to { SettingsScreen(onOpen = {}, onCover = {}) },
            "Statistics" to { StatisticsScreen(onBack = {}) },
            "Solver" to { SolverScreen(puzzle.id, PuzzleTheme.MATE_IN_1, onOpen = {}, onBack = {}) },
            "Rush" to { PuzzleRushScreen(onBack = {}) },
            "Paywall" to { PaywallScreen(onClose = {}) },
            "Tab bar" to {
                Box(Modifier.fillMaxSize(), Alignment.BottomCenter) {
                    BottomTabBar(Tab.entries.first(), onSelect = {}, backdrop = rememberGlassBackdrop())
                }
            },
        )

        val images = PieceImages(compose.activity)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            CompositionLocalProvider(LocalAppContainer provides container, LocalPieceImages provides images) {
                ChessHubTheme {
                    DeviceConfigurationOverride(
                        DeviceConfigurationOverride.Locales(LocaleList(language.tag)) then
                            DeviceConfigurationOverride.ForcedSize(DpSize(360.dp, 2400.dp)),
                    ) {
                        key(language, screen) { screen() }
                    }
                }
            }
        }

        val problems = buildList {
            for (candidate in AppLanguage.entries) {
                Locale.setDefault(Locale.forLanguageTag(candidate.tag))
                for ((name, content) in screens) {
                    language = candidate
                    screen = content
                    compose.mainClock.advanceTimeBy(1500)
                    compose.waitForIdle()
                    for (text in textsOnScreen()) {
                        val problem = text.problem(Locale.forLanguageTag(candidate.tag)) ?: continue
                        // The library only shows the beginning of the descriptions.
                        if (name == "Library" && text.layoutInput.overflow == TextOverflow.Ellipsis) continue
                        add("${candidate.tag} $name: $problem")
                    }
                }
            }
        }
        assertEquals("", problems.joinToString("\n"))
    }

    private fun textsOnScreen(): List<TextLayoutResult> {
        val hasLayout = SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult)
        return compose.onAllNodes(hasLayout, useUnmergedTree = true).fetchSemanticsNodes().flatMap { node ->
            buildList { node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(this) }
        }
    }

    private fun TextLayoutResult.problem(locale: Locale): String? {
        val text = layoutInput.text.text
        val breaks = BreakIterator.getLineInstance(locale).apply { setText(text) }
        val tornAt = (0 until lineCount - 1).map { getLineEnd(it) }.firstOrNull { !breaks.isBoundary(it) }
        val isTooWide = (0 until lineCount).any { getLineRight(it) - getLineLeft(it) > size.width + 1 }
        return when {
            isTooWide || isLineEllipsized(lineCount - 1) || multiParagraph.didExceedMaxLines -> "cut off “$text”"
            tornAt != null -> "torn “${text.take(tornAt)}|${text.drop(tornAt)}”"
            else -> null
        }
    }
}
