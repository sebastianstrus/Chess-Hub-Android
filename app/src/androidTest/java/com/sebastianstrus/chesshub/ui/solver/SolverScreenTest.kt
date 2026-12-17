package com.sebastianstrus.chesshub.ui.solver

import android.content.Context
import android.content.ContextWrapper
import androidx.activity.ComponentActivity
import androidx.annotation.StringRes
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.sebastianstrus.chesshub.R
import com.sebastianstrus.chesshub.data.puzzles.PuzzleTheme
import com.sebastianstrus.chesshub.di.AppContainer
import com.sebastianstrus.chesshub.di.LocalAppContainer
import com.sebastianstrus.chesshub.ui.board.LocalPieceImages
import com.sebastianstrus.chesshub.ui.board.PieceImages
import com.sebastianstrus.chesshub.ui.theme.ChessHubTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import java.io.File

/** Solves mate in two: after f8f7 the solution is c2h7 g8h7 g7g8, with the pawn becoming a queen. */
@RunWith(AndroidJUnit4::class)
class SolverScreenTest {
    @get:Rule(order = 0)
    val files = TemporaryFolder()

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<ComponentActivity>()

    private lateinit var container: AppContainer

    /** Keeps the progress of the test apart from that of the installed app. */
    private class TestContext(private val files: File) : ContextWrapper(ApplicationProvider.getApplicationContext()) {
        override fun getApplicationContext(): Context = this
        override fun getFilesDir(): File = files
    }

    @Before
    fun openPuzzle() {
        container = AppContainer(TestContext(files.root))
        container.puzzles.load()
        runBlocking { container.puzzles.awaitLibrary() }
        val images = PieceImages(compose.activity)
        compose.setContent {
            CompositionLocalProvider(LocalAppContainer provides container, LocalPieceImages provides images) {
                ChessHubTheme { SolverScreen(PUZZLE, PuzzleTheme.MATE_IN_2, onOpen = {}, onBack = {}) }
            }
        }
        awaitSquare("♜ f7")
    }

    @Test
    fun theRightMovesSolveThePuzzle() {
        touch("♕ c2")
        touch("h7")
        awaitSquare("♚ h7")
        touch("♙ g7")
        touch("g8")
        touch("♕")
        awaitText(R.string.solver_solved_title)
        assertTrue(container.progress.progress.value.isSolved(PUZZLE))
    }

    @Test
    fun aWrongMoveIsTakenBack() {
        touch("♕ c2")
        touch("c1")
        awaitText(R.string.solver_failed_title)
        awaitSquare("♕ c2")
        assertFalse(container.progress.progress.value.isSolved(PUZZLE))

        touch(compose.activity.getString(R.string.action_retry))
        awaitText(R.string.solver_white_to_move)
    }

    private fun touch(description: String) = compose.onNodeWithContentDescription(description).performClick()

    private fun awaitSquare(description: String) =
        compose.waitUntil(TIMEOUT) { compose.onAllNodes(hasContentDescription(description)).fetchSemanticsNodes().isNotEmpty() }

    private fun awaitText(@StringRes text: Int) =
        compose.waitUntil(TIMEOUT) { compose.onAllNodes(hasText(compose.activity.getString(text))).fetchSemanticsNodes().isNotEmpty() }

    private companion object {
        const val PUZZLE = "001w5"
        const val TIMEOUT = 5_000L
    }
}
