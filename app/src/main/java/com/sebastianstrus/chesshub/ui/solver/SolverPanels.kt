package com.sebastianstrus.chesshub.ui.solver

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.sebastianstrus.chesshub.R
import com.sebastianstrus.chesshub.chess.PieceColor
import com.sebastianstrus.chesshub.data.puzzles.Puzzle
import com.sebastianstrus.chesshub.ui.components.HubIcon
import com.sebastianstrus.chesshub.ui.components.RoundButton
import com.sebastianstrus.chesshub.ui.components.RoundedText
import com.sebastianstrus.chesshub.ui.components.WholeWords
import com.sebastianstrus.chesshub.ui.components.card
import com.sebastianstrus.chesshub.ui.components.formatPercent
import com.sebastianstrus.chesshub.ui.components.ratingColor
import com.sebastianstrus.chesshub.ui.components.shrinkToFit
import com.sebastianstrus.chesshub.ui.puzzles.puzzleTagName
import com.sebastianstrus.chesshub.ui.theme.HubColors
import com.sebastianstrus.chesshub.ui.theme.HubEasing
import com.sebastianstrus.chesshub.ui.theme.HubType
import com.sebastianstrus.chesshub.ui.theme.Radius
import com.sebastianstrus.chesshub.ui.theme.Spacing
import com.sebastianstrus.chesshub.ui.theme.springOf

// region Status

/** Whose turn it is, or how the puzzle has ended. */
@Composable
fun StatusBanner(viewModel: SolverViewModel, modifier: Modifier = Modifier) {
    val puzzle = viewModel.puzzle ?: return Spacer(modifier.fillMaxWidth().height(BannerHeight).card())
    AnimatedContent(
        targetState = viewModel.phase,
        modifier = modifier,
        transitionSpec = {
            val enter = if (targetState == SolverPhase.PLAYING) {
                fadeIn(tween(300, easing = HubEasing.InOut))
            } else {
                scaleIn(springOf(0.4f, 0.8f), initialScale = 0.95f) + fadeIn(tween(200))
            }
            enter togetherWith fadeOut(tween(200))
        },
        label = "status",
    ) { phase ->
        when (phase) {
            SolverPhase.PLAYING -> PlayingBanner(puzzle)
            SolverPhase.SOLVED -> ResultBanner(
                R.drawable.ic_check_circle,
                HubColors.Success,
                stringResource(R.string.solver_solved_title),
                stringResource(R.string.solver_solved_body),
            ) {
                if (!viewModel.isAdvancing) {
                    RetryButton(viewModel::retry)
                    viewModel.nextPuzzle?.let { next ->
                        RoundButton(
                            R.drawable.ic_arrow_forward,
                            stringResource(R.string.action_next_puzzle),
                            tint = Color.White,
                            color = HubColors.Success,
                            border = Color.Transparent,
                            onClick = { viewModel.show(next) },
                        )
                    }
                }
            }
            SolverPhase.FAILED -> ResultBanner(
                R.drawable.ic_close_circle,
                HubColors.Danger,
                stringResource(R.string.solver_failed_title),
                stringResource(R.string.solver_failed_body),
            ) {
                RetryButton(viewModel::retry)
            }
        }
    }
}

private val BannerHeight = 68.dp

@Composable
private fun Banner(color: Color, border: Color, content: @Composable RowScope.() -> Unit) = Row(
    Modifier
        .fillMaxWidth()
        .card(color = color, border = border)
        .heightIn(min = BannerHeight)
        .padding(horizontal = Spacing.md, vertical = Spacing.sm),
    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    verticalAlignment = Alignment.CenterVertically,
    content = content,
)

@Composable
private fun PlayingBanner(puzzle: Puzzle) {
    val isWhite = puzzle.playerColor == PieceColor.WHITE
    Banner(HubColors.SurfaceElevated, HubColors.Border) {
        Spacer(
            Modifier.size(15.dp).then(
                if (isWhite) {
                    Modifier.background(Color.White, CircleShape)
                } else {
                    Modifier.border(1.5.dp, HubColors.TextTertiary, CircleShape)
                },
            ),
        )
        val font = HubType.sans(14, HubType.SemiBold)
        Text(
            stringResource(if (isWhite) R.string.solver_white_to_move else R.string.solver_black_to_move),
            modifier = Modifier.weight(1f),
            color = HubColors.TextPrimary,
            autoSize = WholeWords(font.fontSize),
            style = font,
        )
        Row(
            Modifier.weight(1.3f),
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HubIcon(R.drawable.ic_arrow_forward_circle, 14.dp, HubColors.Gold)
            Text(
                pluralStringResource(R.plurals.solver_find_moves, puzzle.playerMoveCount, puzzle.playerMoveCount),
                modifier = Modifier.weight(1f, fill = false),
                color = HubColors.TextSecondary,
                style = HubType.sans(12),
            )
        }
    }
}

@Composable
private fun ResultBanner(
    @DrawableRes icon: Int,
    color: Color,
    title: String,
    body: String,
    buttons: @Composable () -> Unit,
) {
    Banner(color.copy(alpha = 0.1f), color.copy(alpha = 0.3f)) {
        HubIcon(icon, 24.dp, color)
        Column(
            Modifier.weight(1f).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(title, color = color, style = HubType.sans(15, HubType.Bold))
            Text(body, color = HubColors.TextTertiary, style = HubType.sans(12))
        }
        buttons()
    }
}

@Composable
private fun RetryButton(onClick: () -> Unit) = RoundButton(
    R.drawable.ic_retry,
    stringResource(R.string.action_retry),
    tint = HubColors.TextSecondary,
    color = HubColors.SurfaceElevated,
    border = HubColors.Border,
    onClick = onClick,
)

// endregion

// region Details

/** What is known about the puzzle and how far the player has come. */
@Composable
fun PuzzleDetails(viewModel: SolverViewModel, modifier: Modifier = Modifier) {
    val puzzle = viewModel.puzzle ?: return
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.lg)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
            val tile = Modifier.weight(1f)
            Tile(
                stringResource(R.string.common_number, puzzle.rating),
                stringResource(R.string.common_rating),
                ratingColor(puzzle.rating),
                tile,
            )
            Tile(
                stringResource(R.string.common_number, puzzle.solution.size),
                stringResource(R.string.common_moves),
                HubColors.Gold,
                tile,
            )
            Tile(
                formatPercent(puzzle.popularity / 100.0, fractionDigits = 0),
                stringResource(R.string.common_popularity),
                HubColors.TextPrimary,
                tile,
            )
        }
        ProgressCard(found = viewModel.board.session?.playerMovesFound ?: 0, total = puzzle.playerMoveCount)
        Themes(puzzle.themes)
    }
}

@Composable
private fun Tile(value: String, label: String, color: Color, modifier: Modifier) {
    Column(
        modifier.card().padding(vertical = Spacing.md, horizontal = Spacing.xs).semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        RoundedText(value, 22, color)
        Text(
            label,
            modifier = Modifier.shrinkToFit(),
            color = HubColors.TextTertiary,
            style = HubType.sans(11),
            maxLines = 1,
        )
    }
}

/** One bar for every move the player has to find. */
@Composable
private fun ProgressCard(found: Int, total: Int) {
    Column(
        Modifier.fillMaxWidth().card().padding(Spacing.md).semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.common_progress),
                Modifier.weight(1f),
                color = HubColors.TextSecondary,
                style = HubType.sans(13, HubType.SemiBold),
            )
            Text(stringResource(R.string.common_fraction, found, total), color = HubColors.TextTertiary, style = HubType.mono(12))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            repeat(total) { index ->
                val color by animateColorAsState(
                    if (index < found) HubColors.Success else HubColors.Border,
                    springOf(0.3f),
                    label = "progress",
                )
                Spacer(Modifier.weight(1f).height(6.dp).background(color, CircleShape))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Themes(themes: List<String>) {
    Column(Modifier.fillMaxWidth().card().padding(Spacing.md), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Text(
            stringResource(R.string.common_themes),
            modifier = Modifier.semantics { heading() },
            color = HubColors.TextSecondary,
            style = HubType.sans(13, HubType.SemiBold),
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            for (theme in themes) {
                Text(
                    puzzleTagName(theme),
                    modifier = Modifier.card(Radius.xxl).padding(horizontal = 10.dp, vertical = 5.dp),
                    color = HubColors.TextTertiary,
                    style = HubType.sans(12),
                )
            }
        }
    }
}

// endregion
