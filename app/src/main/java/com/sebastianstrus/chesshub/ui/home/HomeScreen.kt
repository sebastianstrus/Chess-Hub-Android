package com.sebastianstrus.chesshub.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.text.toUpperCase
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sebastianstrus.chesshub.R
import com.sebastianstrus.chesshub.data.puzzles.PuzzleTheme
import com.sebastianstrus.chesshub.ui.components.GlowingIcon
import com.sebastianstrus.chesshub.ui.components.HubIcon
import com.sebastianstrus.chesshub.ui.components.LocalTabBarSpace
import com.sebastianstrus.chesshub.ui.components.RoundedText
import com.sebastianstrus.chesshub.ui.components.SectionHeader
import com.sebastianstrus.chesshub.ui.components.StatusBarScrim
import com.sebastianstrus.chesshub.ui.components.card
import com.sebastianstrus.chesshub.ui.components.chessPattern
import com.sebastianstrus.chesshub.ui.components.rememberEntrance
import com.sebastianstrus.chesshub.ui.components.riseIn
import com.sebastianstrus.chesshub.ui.components.shrinkToFit
import com.sebastianstrus.chesshub.ui.hubViewModel
import com.sebastianstrus.chesshub.ui.navigation.Screen
import com.sebastianstrus.chesshub.ui.puzzles.PuzzleCategory
import com.sebastianstrus.chesshub.ui.theme.HubColors
import com.sebastianstrus.chesshub.ui.theme.HubType
import com.sebastianstrus.chesshub.ui.theme.Spacing
import com.sebastianstrus.chesshub.ui.theme.diagonalGradient
import java.time.LocalTime

@Composable
fun HomeScreen(onOpen: (Screen) -> Unit, onUnlock: () -> Unit) {
    val viewModel = hubViewModel { HomeViewModel(puzzles, premium, clock) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val list = rememberLazyListState()

    Box(Modifier.fillMaxSize().background(HubColors.Background)) {
        LazyColumn(
            state = list,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = LocalTabBarSpace.current.bottom + Spacing.xl),
        ) {
            item { Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars)) }
            item { Hero(Modifier.padding(bottom = Spacing.xl)) }

            val home = state ?: return@LazyColumn
            item {
                Row(
                    Modifier.padding(horizontal = Spacing.lg).padding(bottom = Spacing.xl),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                ) {
                    StatPill(home.puzzleCount, R.string.common_puzzles, R.drawable.ic_grid, Modifier.weight(1f))
                    StatPill(home.solvedCount, R.string.common_solved, R.drawable.ic_check_circle, Modifier.weight(1f))
                    StatPill(home.favoriteCount, R.string.common_saved, R.drawable.ic_heart, Modifier.weight(1f))
                }
            }
            item {
                Column(
                    Modifier.padding(horizontal = Spacing.lg).padding(bottom = Spacing.xl),
                    verticalArrangement = Arrangement.spacedBy(Spacing.md),
                ) {
                    SectionHeader(
                        stringResource(R.string.home_quick_challenge),
                        stringResource(R.string.home_quick_challenge_subtitle),
                    )
                    ArCard(onClick = { onOpen(Screen.AugmentedReality()) })
                    home.daily?.let { puzzle ->
                        DailyPuzzleCard(puzzle, home.isDailySolved, onClick = { onOpen(Screen.Solver(puzzle.id)) })
                    }
                    PuzzleRushCard(onClick = { onOpen(Screen.PuzzleRush) })
                }
            }

            item {
                SectionHeader(
                    stringResource(R.string.home_featured),
                    stringResource(R.string.home_featured_subtitle),
                    Modifier.padding(horizontal = Spacing.lg),
                )
            }
            itemsIndexed(home.categories.chunked(2)) { row, categories ->
                CategoryRow(
                    categories = categories,
                    firstIndex = row * 2,
                    onOpen = { onOpen(Screen.PuzzleList(it)) },
                    onUnlock = onUnlock,
                    modifier = Modifier.padding(horizontal = Spacing.lg).padding(top = Spacing.md),
                )
            }

            item {
                SectionHeader(
                    stringResource(R.string.home_recent),
                    stringResource(R.string.home_recent_subtitle),
                    Modifier.padding(horizontal = Spacing.lg).padding(top = Spacing.xl, bottom = Spacing.md),
                )
                if (home.recentlySolved.isEmpty()) {
                    NothingSolvedCard(Modifier.padding(horizontal = Spacing.lg))
                } else {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = Spacing.lg),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                    ) {
                        itemsIndexed(home.recentlySolved, key = { _, puzzle -> puzzle.id }) { index, puzzle ->
                            RecentPuzzleCard(puzzle, index, onClick = { onOpen(Screen.Solver(puzzle.id)) })
                        }
                    }
                }
            }
        }
        StatusBarScrim(isVisible = { list.canScrollBackward })
    }
}

@Composable
private fun Hero(modifier: Modifier) {
    val entrance = rememberEntrance(delayMillis = 100)
    Box(
        modifier
            .fillMaxWidth()
            .height(220.dp)
            .background(Brush.verticalGradient(listOf(HubColors.SurfaceElevated, HubColors.Background)))
            .chessPattern(0.05f)
            .drawBehind {
                val colors = listOf(
                    HubColors.GoldLight.copy(alpha = 0.8f),
                    HubColors.Gold.copy(alpha = 0.3f),
                    HubColors.Gold.copy(alpha = 0f),
                )
                val isRtl = layoutDirection == LayoutDirection.Rtl
                drawRect(
                    Brush.horizontalGradient(if (isRtl) colors.reversed() else colors),
                    size = size.copy(height = 2.dp.toPx()),
                )
            },
        contentAlignment = Alignment.BottomStart,
    ) {
        Row(
            Modifier.padding(Spacing.lg).riseIn(entrance),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                Text(
                    stringResource(rememberGreeting()).toUpperCase(Locale.current),
                    color = HubColors.TextTertiary,
                    style = HubType.sans(13, tracking = 1.sp),
                )
                Text(
                    stringResource(R.string.app_name),
                    modifier = Modifier.semantics { heading() },
                    style = HubType.serif(38).copy(
                        brush = diagonalGradient(HubColors.TextPrimary, HubColors.TextSecondary),
                    ),
                )
                Text(stringResource(R.string.home_subtitle), color = HubColors.TextTertiary, style = HubType.sans(14))
            }
            Box(
                Modifier.card(
                    radius = 36.dp,
                    color = HubColors.Gold.copy(alpha = 0.1f),
                    border = HubColors.Gold.copy(alpha = 0.3f),
                ).padding(16.dp),
            ) {
                GlowingIcon(
                    R.drawable.ic_symbol_king,
                    size = 40.dp,
                    tint = HubColors.Gold,
                    glow = HubColors.Gold.copy(alpha = 0.4f),
                    softness = 8.dp,
                )
            }
        }
    }
}

/** The greeting follows the time of the day whenever the screen is shown again. */
@Composable
private fun rememberGreeting(): Int {
    var hour by remember { mutableIntStateOf(LocalTime.now().hour) }
    LifecycleResumeEffect(Unit) {
        hour = LocalTime.now().hour
        onPauseOrDispose {}
    }
    return when {
        hour < 12 -> R.string.home_good_morning
        hour < 17 -> R.string.home_good_afternoon
        else -> R.string.home_good_evening
    }
}

@Composable
private fun StatPill(value: Int, label: Int, icon: Int, modifier: Modifier) {
    Column(
        modifier.card().padding(vertical = Spacing.md, horizontal = Spacing.xs).semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            HubIcon(icon, 12.dp, HubColors.Gold)
            RoundedText(value.toString(), 20, HubColors.TextPrimary)
        }
        Text(
            stringResource(label),
            modifier = Modifier.shrinkToFit(),
            color = HubColors.TextTertiary,
            style = HubType.sans(11),
            maxLines = 1,
        )
    }
}

@Composable
private fun CategoryRow(
    categories: List<PuzzleCategory>,
    firstIndex: Int,
    onOpen: (PuzzleTheme) -> Unit,
    onUnlock: () -> Unit,
    modifier: Modifier,
) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
        categories.forEachIndexed { column, category ->
            CategoryCard(
                category = category,
                index = firstIndex + column,
                onClick = { if (category.isLocked) onUnlock() else onOpen(category.theme) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}
