package com.sebastianstrus.chesshub.ui.statistics

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sebastianstrus.chesshub.R
import com.sebastianstrus.chesshub.data.progress.AccuracyRange
import com.sebastianstrus.chesshub.data.progress.ActivityGranularity
import com.sebastianstrus.chesshub.data.puzzles.PuzzleTheme
import com.sebastianstrus.chesshub.ui.components.HubAlert
import com.sebastianstrus.chesshub.ui.components.HubIcon
import com.sebastianstrus.chesshub.ui.components.LargeTitleScaffold
import com.sebastianstrus.chesshub.ui.components.card
import com.sebastianstrus.chesshub.ui.components.currentLocale
import com.sebastianstrus.chesshub.ui.hubViewModel
import com.sebastianstrus.chesshub.ui.theme.HubColors
import com.sebastianstrus.chesshub.ui.theme.HubType
import com.sebastianstrus.chesshub.ui.theme.Spacing

/** What the player has achieved, and the way to start over. */
@Composable
fun StatisticsScreen(onBack: () -> Unit) {
    val viewModel = hubViewModel { StatisticsViewModel(puzzles, progress, clock) }
    val library by viewModel.library.collectAsStateWithLifecycle()
    var granularity by rememberSaveable { mutableStateOf(ActivityGranularity.DAY) }
    var range by rememberSaveable { mutableStateOf(AccuracyRange.DAY) }
    var isAskingToReset by rememberSaveable { mutableStateOf(false) }
    val locale = currentLocale()

    LargeTitleScaffold(stringResource(R.string.statistics_title), onBack = onBack, gap = Spacing.sm) {
        val current = library ?: return@LargeTitleScaffold
        val progress = current.progress
        val solved = progress.solvedIds.size

        item(key = "overall") { OverallCard(solved, total = current.size, favorites = progress.favoriteIds.size) }
        item(key = "activity") {
            Titled(stringResource(R.string.statistics_activity)) {
                val buckets = remember(progress, granularity, locale) { viewModel.activity(progress, granularity, locale) }
                ActivityCard(buckets, granularity, onGranularityChange = { granularity = it })
            }
        }
        item(key = "accuracy") {
            Titled(stringResource(R.string.statistics_accuracy)) {
                AccuracyCard(
                    accuracy = remember(progress, range) { viewModel.accuracy(progress, range) },
                    hintsUsed = remember(progress, range) { viewModel.hintsUsed(progress, range) },
                    range = range,
                    onRangeChange = { range = it },
                )
            }
        }
        item(key = "immersive") {
            Titled(stringResource(R.string.statistics_immersive)) { AugmentedRealityCard(progress.arSolvedCount) }
        }
        item(key = "categories") {
            SectionTitle(stringResource(R.string.statistics_by_category), Modifier.padding(top = SectionSpacing, bottom = Spacing.sm))
        }
        items(PuzzleTheme.browsable, key = { it }) { theme ->
            CategoryProgress(theme, current.solvedCount(theme), current.totalCount(theme))
        }
        item(key = "reset") {
            ResetButton(isEnabled = solved > 0, onClick = { isAskingToReset = true })
        }
    }

    if (isAskingToReset) {
        HubAlert(
            title = stringResource(R.string.statistics_reset_title),
            text = stringResource(R.string.statistics_reset_message),
            confirmLabel = stringResource(R.string.statistics_reset_confirm),
            confirmColor = HubColors.Danger,
            onConfirm = viewModel::reset,
            dismissLabel = stringResource(R.string.settings_cancel),
            onDismiss = { isAskingToReset = false },
        )
    }
}

/** Sections keep more distance than the categories, which are one list. */
private val SectionSpacing = Spacing.lg - Spacing.sm

@Composable
private fun Titled(title: String, content: @Composable () -> Unit) {
    Column(Modifier.padding(top = SectionSpacing), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
        SectionTitle(title)
        content()
    }
}

@Composable
private fun SectionTitle(title: String, modifier: Modifier = Modifier) = Text(
    title,
    modifier = modifier.padding(horizontal = Spacing.xs).semantics { heading() },
    color = HubColors.TextSecondary,
    style = HubType.sans(14, HubType.SemiBold),
)

@Composable
private fun ResetButton(isEnabled: Boolean, onClick: () -> Unit) {
    val color = if (isEnabled) HubColors.Danger else HubColors.TextTertiary
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = Spacing.lg)
            .alpha(if (isEnabled) 1f else 0.6f)
            .card(border = if (isEnabled) HubColors.Danger.copy(alpha = 0.4f) else HubColors.Border)
            .clickable(enabled = isEnabled, role = Role.Button, onClick = onClick)
            .padding(Spacing.md),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HubIcon(R.drawable.ic_retry, 19.dp, color)
        Text(stringResource(R.string.statistics_reset), color = color, style = HubType.sans(15, HubType.SemiBold))
    }
}
