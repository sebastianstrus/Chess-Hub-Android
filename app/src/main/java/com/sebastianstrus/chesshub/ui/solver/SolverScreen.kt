package com.sebastianstrus.chesshub.ui.solver

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sebastianstrus.chesshub.R
import com.sebastianstrus.chesshub.data.puzzles.Puzzle
import com.sebastianstrus.chesshub.data.puzzles.PuzzleTheme
import com.sebastianstrus.chesshub.di.LocalAppContainer
import com.sebastianstrus.chesshub.ui.board.ChessBoard
import com.sebastianstrus.chesshub.ui.board.boardSizeBelow
import com.sebastianstrus.chesshub.ui.components.BackButton
import com.sebastianstrus.chesshub.ui.components.GlassButton
import com.sebastianstrus.chesshub.ui.components.GlassGroup
import com.sebastianstrus.chesshub.ui.components.GlassGroupButton
import com.sebastianstrus.chesshub.ui.components.LocalTabBarSpace
import com.sebastianstrus.chesshub.ui.components.ScrollEdge
import com.sebastianstrus.chesshub.ui.components.TopBar
import com.sebastianstrus.chesshub.ui.components.shrinkToFit
import com.sebastianstrus.chesshub.ui.components.softShadow
import com.sebastianstrus.chesshub.ui.hubViewModel
import com.sebastianstrus.chesshub.ui.navigation.Screen
import com.sebastianstrus.chesshub.ui.theme.HubColors
import com.sebastianstrus.chesshub.ui.theme.HubType
import com.sebastianstrus.chesshub.ui.theme.Spacing
import com.sebastianstrus.chesshub.ui.theme.diagonalGradient
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

/** Solves the puzzle with [puzzleId] and, when a [theme] is given, the ones that follow it in that category. */
@Composable
fun SolverScreen(puzzleId: String, theme: PuzzleTheme?, onOpen: (Screen) -> Unit, onBack: () -> Unit) =
    Solver(puzzleId, theme, onOpen, onBack) { BackButton(onBack) }

/** Solves the puzzle of the day on top of the whole app. */
@Composable
fun DailyPuzzleScreen(onOpen: (Screen) -> Unit, onClose: () -> Unit) =
    Solver(puzzleId = null, theme = null, onOpen, onClose) {
        GlassButton(
            R.drawable.ic_close,
            stringResource(R.string.action_close),
            onClose,
            tint = HubColors.TextSecondary,
        )
    }

@Composable
private fun Solver(
    puzzleId: String?,
    theme: PuzzleTheme?,
    onOpen: (Screen) -> Unit,
    onBack: () -> Unit,
    exitButton: @Composable () -> Unit,
) {
    val viewModel = hubViewModel { savedState ->
        SolverViewModel(puzzleId, theme, puzzles, progress, settings, reviews, savedState, feedback)
    }
    val puzzle = viewModel.puzzle
    val board = viewModel.board

    AskForReview(viewModel)
    // A drag that starts at the edge of the screen may be taken for the back gesture.
    BackHandler(enabled = board.canCancel, onBack = board::cancel)

    Column(Modifier.fillMaxSize().background(HubColors.Background)) {
        TopBar(
            start = {
                exitButton()
                HintButton(viewModel)
            },
            end = { if (puzzle != null) PuzzleActions(puzzle, theme, viewModel, onOpen) },
            title = { if (puzzle != null) PuzzleTitle(puzzle) },
        )
        BoxWithConstraints(Modifier.weight(1f)) {
            if (maxWidth > maxHeight * 1.2f) {
                SideBySide(viewModel, available = maxHeight, boardSize = min(maxHeight - Spacing.lg, maxWidth * 0.58f))
            } else {
                // The banner with its margins is about 104 dp high.
                Stacked(viewModel, boardSize = boardSizeBelow(104.dp))
            }
        }
    }
}

/** Everything below each other. On phones the board is as wide as the window. */
@Composable
private fun Stacked(viewModel: SolverViewModel, boardSize: Dp) {
    val scroll = rememberScrollState()
    Box {
        Column(
            Modifier.fillMaxSize().verticalScroll(scroll),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg),
        ) {
            StatusBanner(viewModel, Modifier.padding(horizontal = Spacing.lg).padding(top = Spacing.md))
            FramedBoard(viewModel, Modifier.align(Alignment.CenterHorizontally).size(boardSize))
            PuzzleDetails(viewModel, Modifier.padding(horizontal = Spacing.lg))
            Spacer(Modifier.height(Spacing.xl + LocalTabBarSpace.current.bottom))
        }
        ScrollEdge(isVisible = { scroll.canScrollBackward })
    }
}

/** On a tablet in landscape the board keeps its full height and everything else moves next to it. */
@Composable
private fun SideBySide(viewModel: SolverViewModel, available: Dp, boardSize: Dp) {
    Row(
        Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
            .padding(horizontal = Spacing.lg),
        horizontalArrangement = Arrangement.spacedBy(Spacing.lg, Alignment.CenterHorizontally),
    ) {
        Box(Modifier.height(available), contentAlignment = Alignment.TopCenter) {
            FramedBoard(viewModel, Modifier.padding(top = Spacing.sm).size(boardSize - LocalTabBarSpace.current.bottom))
        }
        Column(
            Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(
                PaddingValues(top = Spacing.sm, bottom = LocalTabBarSpace.current.bottom + Spacing.lg),
            ),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg),
        ) {
            StatusBanner(viewModel)
            PuzzleDetails(viewModel)
        }
    }
}

@Composable
private fun FramedBoard(viewModel: SolverViewModel, modifier: Modifier) {
    ChessBoard(
        viewModel.board,
        modifier
            .softShadow(RectangleShape, Color.Black.copy(alpha = 0.4f), softness = 20.dp, y = 8.dp)
            .border(
                1.5.dp,
                diagonalGradient(HubColors.GoldLight.copy(alpha = 0.4f), HubColors.GoldDark.copy(alpha = 0.15f)),
                RectangleShape,
            ),
    )
}

/** Google Play may ask for a review a moment after a puzzle has been solved. */
@Composable
private fun AskForReview(viewModel: SolverViewModel) {
    val activity = LocalActivity.current ?: return
    val reviews = LocalAppContainer.current.reviews
    LaunchedEffect(viewModel.phase) {
        if (viewModel.phase == SolverPhase.SOLVED && !viewModel.isAdvancing) {
            delay(900.milliseconds)
            reviews.askForReview(activity)
        }
    }
}

// region Top bar

@Composable
private fun PuzzleTitle(puzzle: Puzzle) {
    Column(
        Modifier.semantics(mergeDescendants = true) { heading() },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(1.dp),
    ) {
        Text(
            stringResource(R.string.puzzle_number, puzzle.id),
            modifier = Modifier.shrinkToFit(),
            color = HubColors.TextSecondary,
            style = HubType.sans(13, HubType.SemiBold),
            maxLines = 1,
        )
        Text(
            stringResource(R.string.puzzle_rating, puzzle.rating),
            modifier = Modifier.shrinkToFit(),
            color = HubColors.TextTertiary,
            style = HubType.sans(10),
            maxLines = 1,
        )
    }
}

@Composable
private fun HintButton(viewModel: SolverViewModel) {
    val isOn = viewModel.board.isHintVisible
    val isAvailable = viewModel.board.session?.isSolved == false
    GlassButton(
        icon = if (isOn) R.drawable.ic_lightbulb else R.drawable.ic_lightbulb_outline,
        contentDescription = stringResource(R.string.action_hint),
        onClick = viewModel::showHint,
        tint = when {
            isOn -> HubColors.Gold
            isAvailable -> HubColors.TextSecondary
            else -> HubColors.TextSecondary.copy(alpha = 0.4f)
        },
        iconSize = 24.dp,
        enabled = isAvailable && !isOn,
    )
}

@Composable
private fun PuzzleActions(puzzle: Puzzle, theme: PuzzleTheme?, viewModel: SolverViewModel, onOpen: (Screen) -> Unit) {
    val progress by viewModel.progress.collectAsStateWithLifecycle()
    val isFavorite = progress.isFavorite(puzzle.id)
    GlassGroup {
        GlassGroupButton(
            R.drawable.ic_ar,
            stringResource(R.string.home_ar_title),
            HubColors.TextSecondary,
            onClick = { onOpen(Screen.AugmentedReality(puzzle.id, theme)) },
        )
        GlassGroupButton(
            if (isFavorite) R.drawable.ic_heart else R.drawable.ic_heart_outline,
            stringResource(if (isFavorite) R.string.action_remove_favorite else R.string.action_add_favorite),
            if (isFavorite) HubColors.Danger else HubColors.TextSecondary,
            onClick = viewModel::toggleFavorite,
        )
    }
}

// endregion
