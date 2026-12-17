package com.sebastianstrus.chesshub.ui.list

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.toUpperCase
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sebastianstrus.chesshub.R
import com.sebastianstrus.chesshub.data.puzzles.PuzzleTheme
import com.sebastianstrus.chesshub.ui.components.HubIcon
import com.sebastianstrus.chesshub.ui.components.HubScaffold
import com.sebastianstrus.chesshub.ui.components.LocalTabBarSpace
import com.sebastianstrus.chesshub.ui.components.RoundedText
import com.sebastianstrus.chesshub.ui.components.WholeWords
import com.sebastianstrus.chesshub.ui.components.label
import com.sebastianstrus.chesshub.ui.hubViewModel
import com.sebastianstrus.chesshub.ui.navigation.Screen
import com.sebastianstrus.chesshub.ui.puzzles.EmptyPuzzles
import com.sebastianstrus.chesshub.ui.puzzles.PuzzleRow
import com.sebastianstrus.chesshub.ui.puzzles.style
import com.sebastianstrus.chesshub.ui.theme.HubColors
import com.sebastianstrus.chesshub.ui.theme.HubType
import com.sebastianstrus.chesshub.ui.theme.Spacing

/** The puzzles of one category. */
@Composable
fun PuzzleListScreen(theme: PuzzleTheme, onOpen: (Screen) -> Unit, onBack: () -> Unit) {
    val viewModel = hubViewModel { PuzzleListViewModel(theme, puzzles, progress) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    var isChoosingRating by rememberSaveable { mutableStateOf(false) }
    val title = stringResource(theme.style.title)

    HubScaffold(title, onBack) {
        val (puzzles, progress, filter) = state ?: return@HubScaffold
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = LocalTabBarSpace.current.bottom + Spacing.xl),
        ) {
            item(key = "banner") { CategoryBanner(theme, puzzles.size) }
            item(key = "filters") {
                Row(
                    Modifier.padding(horizontal = Spacing.lg).padding(top = Spacing.sm, bottom = Spacing.sm),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    RatingFilterButton(filter.rating, onClick = { isChoosingRating = true }, Modifier.weight(1f))
                    SolvedFilterMenu(filter.solved, viewModel::filterBySolved, Modifier.limitWidth(0.45f))
                }
            }
            if (puzzles.isEmpty()) {
                item(key = "empty") {
                    EmptyPuzzles(stringResource(R.string.list_empty, title), Modifier.padding(top = Spacing.xxxl + Spacing.lg))
                }
            }
            items(count = puzzles.size, key = puzzles::id) { index ->
                val puzzle = puzzles[index]
                PuzzleRow(
                    puzzle = puzzle,
                    number = index + 1,
                    isSolved = progress.isSolved(puzzle.id),
                    isFavorite = progress.isFavorite(puzzle.id),
                    onToggleFavorite = { viewModel.toggleFavorite(puzzle.id) },
                    onClick = { onOpen(Screen.Solver(puzzle.id, theme)) },
                    modifier = Modifier.padding(horizontal = Spacing.lg).padding(top = Spacing.md),
                )
            }
        }

        if (isChoosingRating) {
            RatingFilterSheet(filter.rating, viewModel::filterByRating, onDismiss = { isChoosingRating = false })
        }
    }
}

/** Lets the content take no more than a [share] of the width. */
private fun Modifier.limitWidth(share: Float) = layout { measurable, constraints ->
    val content = measurable.measure(constraints.copy(maxWidth = (constraints.maxWidth * share).toInt()))
    layout(content.width, content.height) { content.place(0, 0) }
}

@Composable
private fun CategoryBanner(theme: PuzzleTheme, count: Int) {
    val style = theme.style
    Box(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 160.dp)
            .background(Brush.verticalGradient(listOf(style.color.copy(alpha = 0.25f), HubColors.Background))),
        contentAlignment = Alignment.BottomStart,
    ) {
        Row(Modifier.padding(Spacing.lg), verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalAlignment = Alignment.CenterVertically) {
                    HubIcon(style.icon, 17.dp, style.color)
                    Text(
                        stringResource(theme.difficulty.label).toUpperCase(Locale.current),
                        color = style.color,
                        style = HubType.sans(11, HubType.SemiBold, tracking = 1.5.sp),
                    )
                }
                val font = HubType.serif(30)
                Text(
                    stringResource(style.title),
                    color = HubColors.TextPrimary,
                    autoSize = WholeWords(font.fontSize),
                    style = font,
                )
                Text(
                    stringResource(style.description),
                    color = HubColors.TextSecondary,
                    style = HubType.sans(13),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Column(Modifier.padding(start = Spacing.sm), horizontalAlignment = Alignment.End) {
                RoundedText(stringResource(R.string.common_number, count), 42, style.color.copy(alpha = 0.4f))
                Text(
                    stringResource(R.string.common_puzzles_lowercase),
                    modifier = Modifier.offset(y = (-8).dp),
                    color = HubColors.TextTertiary,
                    style = HubType.sans(12),
                )
            }
        }
    }
}
