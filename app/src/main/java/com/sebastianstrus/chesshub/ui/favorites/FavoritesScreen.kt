package com.sebastianstrus.chesshub.ui.favorites

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sebastianstrus.chesshub.R
import com.sebastianstrus.chesshub.data.progress.ProgressRepository
import com.sebastianstrus.chesshub.data.puzzles.PuzzleLibrary
import com.sebastianstrus.chesshub.data.puzzles.PuzzleRepository
import com.sebastianstrus.chesshub.data.puzzles.PuzzleTheme
import com.sebastianstrus.chesshub.ui.components.HubIcon
import com.sebastianstrus.chesshub.ui.components.LargeTitleScaffold
import com.sebastianstrus.chesshub.ui.components.LocalTabBarSpace
import com.sebastianstrus.chesshub.ui.components.card
import com.sebastianstrus.chesshub.ui.components.growIn
import com.sebastianstrus.chesshub.ui.components.rememberEntrance
import com.sebastianstrus.chesshub.ui.components.riseIn
import com.sebastianstrus.chesshub.ui.hubViewModel
import com.sebastianstrus.chesshub.ui.navigation.Screen
import com.sebastianstrus.chesshub.ui.puzzles.PuzzleRow
import com.sebastianstrus.chesshub.ui.theme.HubColors
import com.sebastianstrus.chesshub.ui.theme.HubType
import com.sebastianstrus.chesshub.ui.theme.Spacing
import com.sebastianstrus.chesshub.ui.theme.springOf
import kotlinx.coroutines.flow.StateFlow

/** The puzzles the user has marked with a heart. */
@Composable
fun FavoritesScreen(onOpen: (Screen) -> Unit) {
    val viewModel = hubViewModel { FavoritesViewModel(puzzles, progress) }
    val library by viewModel.library.collectAsStateWithLifecycle()
    val favorites = library?.puzzles(PuzzleTheme.FAVORITES)

    Box {
        LargeTitleScaffold(stringResource(R.string.common_favorites)) {
            if (favorites.isNullOrEmpty()) return@LargeTitleScaffold
            item(key = "count") {
                Text(
                    pluralStringResource(R.plurals.favorites_count, favorites.size, favorites.size),
                    color = HubColors.TextTertiary,
                    style = HubType.sans(13),
                )
            }
            items(count = favorites.size, key = favorites::id) { index ->
                val puzzle = favorites[index]
                PuzzleRow(
                    puzzle = puzzle,
                    number = index + 1,
                    isSolved = library?.progress?.isSolved(puzzle.id) == true,
                    isFavorite = true,
                    onToggleFavorite = { viewModel.toggleFavorite(puzzle.id) },
                    onClick = { onOpen(Screen.Solver(puzzle.id, PuzzleTheme.FAVORITES)) },
                    modifier = Modifier.animateItem(),
                )
            }
        }
        if (favorites?.isEmpty() == true) NoFavorites(Modifier.padding(bottom = LocalTabBarSpace.current.bottom))
    }
}

class FavoritesViewModel(puzzles: PuzzleRepository, private val progress: ProgressRepository) : ViewModel() {
    val library: StateFlow<PuzzleLibrary?> = puzzles.library

    fun toggleFavorite(puzzleId: String) = progress.toggleFavorite(puzzleId)
}

@Composable
private fun NoFavorites(modifier: Modifier) {
    val entrance = rememberEntrance(delayMillis = 100, spec = springOf(0.6f, 0.8f))
    Column(
        modifier.fillMaxSize().padding(horizontal = Spacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.xl, Alignment.CenterVertically),
    ) {
        Box(
            Modifier
                .size(120.dp)
                .growIn(entrance, from = 0.8f)
                .card(60.dp, HubColors.Danger.copy(alpha = 0.08f), HubColors.Danger.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center,
        ) {
            HubIcon(R.drawable.ic_heart_outline, 58.dp, HubColors.Danger.copy(alpha = 0.5f))
        }
        Column(
            Modifier.riseIn(entrance),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            Text(
                stringResource(R.string.favorites_empty_title),
                color = HubColors.TextPrimary,
                style = HubType.serif(22),
                textAlign = TextAlign.Center,
            )
            Text(
                stringResource(R.string.favorites_empty_body),
                color = HubColors.TextSecondary,
                style = HubType.sans(15).copy(lineHeight = 22.sp),
                textAlign = TextAlign.Center,
            )
        }
    }
}
