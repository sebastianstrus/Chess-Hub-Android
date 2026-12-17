package com.sebastianstrus.chesshub.ui.rush

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.lifecycle.compose.LifecycleStartEffect
import com.sebastianstrus.chesshub.R
import com.sebastianstrus.chesshub.data.puzzles.Puzzle
import com.sebastianstrus.chesshub.game.RushGame
import com.sebastianstrus.chesshub.ui.board.ChessBoard
import com.sebastianstrus.chesshub.ui.board.boardSizeBelow
import com.sebastianstrus.chesshub.ui.components.GlassButton
import com.sebastianstrus.chesshub.ui.components.HubIcon
import com.sebastianstrus.chesshub.ui.components.HubScaffold
import com.sebastianstrus.chesshub.ui.components.LocalTabBarSpace
import com.sebastianstrus.chesshub.ui.components.RatingBadge
import com.sebastianstrus.chesshub.ui.components.RoundedText
import com.sebastianstrus.chesshub.ui.components.WholeWords
import com.sebastianstrus.chesshub.ui.components.card
import com.sebastianstrus.chesshub.ui.hubViewModel
import com.sebastianstrus.chesshub.ui.theme.HubColors
import com.sebastianstrus.chesshub.ui.theme.HubType
import com.sebastianstrus.chesshub.ui.theme.Radius
import com.sebastianstrus.chesshub.ui.theme.Spacing
import com.sebastianstrus.chesshub.ui.theme.diagonalGradient
import kotlin.time.Duration

/** As many puzzles as possible in three minutes. */
@Composable
fun PuzzleRushScreen(onBack: () -> Unit) {
    val viewModel = hubViewModel { PuzzleRushViewModel(puzzles, progress, feedback) }
    var isLeaderboardOpen by rememberSaveable { mutableStateOf(false) }
    val openLeaderboard = { isLeaderboardOpen = true }

    LifecycleStartEffect(viewModel) {
        viewModel.resume()
        onStopOrDispose { viewModel.pause() }
    }

    Box {
        HubScaffold(
            title = stringResource(R.string.rush_title),
            onBack = onBack,
            actions = {
                GlassButton(
                    R.drawable.ic_list_number,
                    stringResource(R.string.rush_leaderboard),
                    openLeaderboard,
                    tint = HubColors.Gold,
                )
            },
        ) {
            Crossfade(viewModel.stage, animationSpec = tween(250), label = "stage") { stage ->
                when (stage) {
                    RushStage.READY -> StartPage(onStart = viewModel::start)
                    RushStage.PLAYING -> GamePage(viewModel)
                    RushStage.GAME_OVER -> GameOverPage(
                        score = viewModel.game.score,
                        isRecord = viewModel.isRecord,
                        onPlayAgain = viewModel::start,
                        onOpenLeaderboard = openLeaderboard,
                    )
                }
            }
        }
        ResultFlash(viewModel.lastResult)
    }
    if (isLeaderboardOpen) Leaderboard(viewModel, onDismiss = { isLeaderboardOpen = false })
}

/** A breath of green or red over the whole screen after a move. */
@Composable
private fun ResultFlash(result: Boolean?) {
    var lastResult by remember { mutableStateOf(result) }
    if (result != null) lastResult = result
    AnimatedVisibility(result != null, enter = fadeIn(tween(80)), exit = fadeOut(tween(200))) {
        val color = if (lastResult == true) HubColors.Success else HubColors.Danger
        Spacer(
            Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(color.copy(alpha = 0.08f), color.copy(alpha = 0f)))),
        )
    }
}

// region Start

@Composable
private fun StartPage(onStart: () -> Unit) = RushPage(Spacing.lg, topSpace = Spacing.md) {
    RoundSymbol(
        R.drawable.ic_bolt,
        HubColors.Gold,
        diagonalGradient(HubColors.Gold.copy(alpha = 0.2f), HubColors.Gold.copy(alpha = 0.05f)),
    )
    PageTitle(stringResource(R.string.rush_title), stringResource(R.string.rush_tagline))
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
        Rule(
            R.drawable.ic_clock,
            stringResource(R.string.rush_three_minutes),
            stringResource(R.string.rush_three_minutes_body),
        )
        Rule(R.drawable.ic_heart, stringResource(R.string.rush_three_lives), stringResource(R.string.rush_three_lives_body))
        Rule(R.drawable.ic_trophy, stringResource(R.string.rush_high_score), stringResource(R.string.rush_high_score_body))
    }
    RushButton(
        R.drawable.ic_play,
        stringResource(R.string.rush_start),
        onStart,
        Modifier
            .padding(top = Spacing.sm)
            .clip(RoundedCornerShape(Radius.lg))
            .background(Brush.horizontalGradient(listOf(HubColors.Gold, HubColors.GoldDark))),
        fontSize = 18,
    )
}

@Composable
private fun Rule(@DrawableRes icon: Int, title: String, description: String) {
    Row(
        Modifier.fillMaxWidth().card().padding(Spacing.md).semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(48.dp).background(HubColors.Gold.copy(alpha = 0.15f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            HubIcon(icon, 25.dp, HubColors.Gold)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, color = HubColors.TextPrimary, style = HubType.sans(16, HubType.SemiBold))
            Text(description, color = HubColors.TextSecondary, style = HubType.sans(14))
        }
    }
}

// endregion

// region Game

@Composable
private fun GamePage(viewModel: PuzzleRushViewModel) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (maxWidth > maxHeight * 1.2f) {
            // A tablet in landscape: the board takes the full height and the rest moves next to it.
            val boardSize = maxHeight - Spacing.lg - LocalTabBarSpace.current.bottom
            Row(
                Modifier.fillMaxSize().padding(horizontal = Spacing.lg),
                horizontalArrangement = Arrangement.spacedBy(Spacing.lg),
            ) {
                ChessBoard(viewModel.board, Modifier.padding(top = Spacing.sm).size(boardSize))
                Column(
                    Modifier.weight(1f).padding(top = Spacing.sm).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(Spacing.lg),
                ) {
                    Counters(viewModel.game)
                    viewModel.puzzle?.let { CurrentPuzzle(it) }
                }
            }
        } else {
            // The counters with their margins are about 122 dp high.
            val boardSize = boardSizeBelow(122.dp)
            Column {
                Counters(
                    viewModel.game,
                    Modifier.padding(start = Spacing.lg, end = Spacing.lg, top = Spacing.md, bottom = Spacing.lg),
                )
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Spacing.lg)) {
                    ChessBoard(viewModel.board, Modifier.align(Alignment.CenterHorizontally).size(boardSize))
                    viewModel.puzzle?.let { CurrentPuzzle(it, Modifier.padding(horizontal = Spacing.lg)) }
                    Spacer(Modifier.height(Spacing.lg + LocalTabBarSpace.current.bottom))
                }
            }
        }
    }
}

@Composable
private fun CurrentPuzzle(puzzle: Puzzle, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(R.string.puzzle_number, puzzle.id),
            Modifier.weight(1f),
            color = HubColors.TextSecondary,
            style = HubType.sans(14, HubType.SemiBold),
        )
        RatingBadge(puzzle.rating)
    }
}

@Composable
private fun Counters(game: RushGame, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
        val counter = Modifier.weight(1f)
        val alarm = if (game.isTimeShort) HubColors.Danger else null
        Counter(R.drawable.ic_clock, alarm ?: HubColors.Gold, counter, alarm?.copy(alpha = 0.3f) ?: HubColors.Border) {
            Text(
                formatTimer(game.timeLeft),
                color = alarm ?: HubColors.TextPrimary,
                style = HubType.mono(20, HubType.Bold),
            )
        }
        Counter(R.drawable.ic_check_circle, HubColors.Success, counter) {
            RoundedText(stringResource(R.string.common_number, game.score), 20, HubColors.TextPrimary)
        }
        Counter(R.drawable.ic_heart, HubColors.Danger, counter) {
            RoundedText(stringResource(R.string.common_number, game.lives), 20, HubColors.TextPrimary)
        }
    }
}

@Composable
private fun Counter(
    @DrawableRes icon: Int,
    tint: Color,
    modifier: Modifier,
    border: Color = HubColors.Border,
    value: @Composable () -> Unit,
) {
    Column(
        modifier.card(border = border).padding(vertical = Spacing.md),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        HubIcon(icon, 20.dp, tint)
        Box(Modifier.heightIn(min = 26.dp), contentAlignment = Alignment.Center) { value() }
    }
}

/** The remaining time as "2:05". */
internal fun formatTimer(time: Duration): String =
    time.toComponents { minutes, seconds, _ -> "$minutes:${seconds.toString().padStart(2, '0')}" }

// endregion

// region Game over

@Composable
private fun GameOverPage(score: Int, isRecord: Boolean, onPlayAgain: () -> Unit, onOpenLeaderboard: () -> Unit) =
    RushPage(Spacing.xl, topSpace = Spacing.xl) {
        RoundSymbol(
            if (isRecord) R.drawable.ic_trophy else R.drawable.ic_flag_checkered,
            if (isRecord) HubColors.Gold else HubColors.TextSecondary,
            SolidColor(
                if (isRecord) HubColors.Gold.copy(alpha = 0.15f) else HubColors.TextTertiary.copy(alpha = 0.1f),
            ),
        )
        PageTitle(
            stringResource(if (isRecord) R.string.rush_new_high_score else R.string.rush_game_over),
            pluralStringResource(R.plurals.rush_solved_count, score, score),
        )
        Row(
            Modifier
                .fillMaxWidth()
                .card(Radius.lg, border = if (isRecord) HubColors.Gold.copy(alpha = 0.4f) else HubColors.Border, borderWidth = 1.5.dp)
                .padding(Spacing.lg)
                .semantics(mergeDescendants = true) {},
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    stringResource(R.string.rush_final_score),
                    color = HubColors.TextTertiary,
                    style = HubType.sans(11, HubType.Bold, tracking = 0.11.em),
                )
                RoundedText(stringResource(R.string.common_number, score), 42, HubColors.Gold)
            }
            if (isRecord) HubIcon(R.drawable.ic_star, 42.dp, HubColors.Gold)
        }
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
            RushButton(
                R.drawable.ic_retry,
                stringResource(R.string.rush_play_again),
                onPlayAgain,
                Modifier.card(color = HubColors.Gold, border = Color.Transparent),
            )
            RushButton(
                R.drawable.ic_list_number,
                stringResource(R.string.rush_view_leaderboard),
                onOpenLeaderboard,
                Modifier.card(),
                color = HubColors.TextSecondary,
            )
        }
    }

// endregion

// region Shared

@Composable
private fun RushPage(gap: Dp, topSpace: Dp, content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.lg)
            .padding(top = topSpace + gap, bottom = Spacing.lg + LocalTabBarSpace.current.bottom),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(gap),
    ) {
        content()
    }
}

@Composable
private fun RoundSymbol(@DrawableRes icon: Int, tint: Color, background: Brush) {
    Box(Modifier.size(120.dp).background(background, CircleShape), contentAlignment = Alignment.Center) {
        HubIcon(icon, 70.dp, tint)
    }
}

@Composable
private fun PageTitle(title: String, subtitle: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        val style = HubType.serif(32)
        Text(
            title,
            color = HubColors.TextPrimary,
            autoSize = WholeWords(style.fontSize),
            style = style,
            textAlign = TextAlign.Center,
        )
        Text(subtitle, color = HubColors.TextSecondary, style = HubType.sans(16), textAlign = TextAlign.Center)
    }
}

@Composable
private fun RushButton(
    @DrawableRes icon: Int,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier,
    color: Color = Color.White,
    fontSize: Int = 16,
) {
    Row(
        modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 52.dp)
            .padding(Spacing.md),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HubIcon(icon, (fontSize + 4).dp, color)
        Text(label, color = color, style = HubType.sans(fontSize, HubType.SemiBold))
    }
}

// endregion
