package com.sebastianstrus.chesshub.ui.rush

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sebastianstrus.chesshub.R
import com.sebastianstrus.chesshub.data.progress.RushScore
import com.sebastianstrus.chesshub.ui.components.HubIcon
import com.sebastianstrus.chesshub.ui.components.HubSheet
import com.sebastianstrus.chesshub.ui.components.RoundedText
import com.sebastianstrus.chesshub.ui.components.card
import com.sebastianstrus.chesshub.ui.components.currentLocale
import com.sebastianstrus.chesshub.ui.components.formatTimeAgo
import com.sebastianstrus.chesshub.ui.theme.HubColors
import com.sebastianstrus.chesshub.ui.theme.HubType
import com.sebastianstrus.chesshub.ui.theme.Spacing
import java.time.Instant

/** The ten best results. */
@Composable
fun Leaderboard(viewModel: PuzzleRushViewModel, onDismiss: () -> Unit) {
    val progress by viewModel.progress.collectAsStateWithLifecycle()
    HubSheet(stringResource(R.string.rush_leaderboard), stringResource(R.string.common_done), onDismiss) {
        if (progress.rushScores.isEmpty()) {
            EmptyLeaderboard()
        } else {
            LazyColumn(
                Modifier.fillMaxHeight(),
                contentPadding = PaddingValues(Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                itemsIndexed(progress.rushScores) { index, score -> ScoreRow(index + 1, score) }
            }
        }
    }
}

@Composable
private fun EmptyLeaderboard() {
    Column(
        Modifier.fillMaxWidth().fillMaxHeight(0.8f).padding(horizontal = Spacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.lg, Alignment.CenterVertically),
    ) {
        HubIcon(R.drawable.ic_list_number, 72.dp, HubColors.TextTertiary)
        Text(
            stringResource(R.string.rush_leaderboard_empty_title),
            color = HubColors.TextPrimary,
            style = HubType.sans(18, HubType.SemiBold),
            textAlign = TextAlign.Center,
        )
        Text(
            stringResource(R.string.rush_leaderboard_empty_body),
            color = HubColors.TextSecondary,
            style = HubType.sans(14),
            textAlign = TextAlign.Center,
        )
    }
}

private val medals = listOf(HubColors.Gold, Color(0xFFC0C0C0), Color(0xFFCD7F32))

@Composable
private fun ScoreRow(rank: Int, score: RushScore) {
    val medal = medals.getOrNull(rank - 1)
    Row(
        Modifier
            .fillMaxWidth()
            .card(border = medal?.copy(alpha = 0.3f) ?: HubColors.Border)
            .padding(Spacing.md)
            .semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(40.dp).background(medal?.copy(alpha = 0.15f) ?: Color.Transparent, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (medal != null) {
                HubIcon(
                    if (rank == 1) R.drawable.ic_trophy else R.drawable.ic_medal,
                    22.dp,
                    medal,
                    contentDescription = stringResource(R.string.common_number, rank),
                )
            } else {
                RoundedText(stringResource(R.string.common_number, rank), 18, HubColors.TextTertiary)
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                pluralStringResource(R.plurals.puzzles_count, score.score, score.score),
                color = HubColors.TextPrimary,
                style = HubType.sans(16, HubType.SemiBold),
            )
            val locale = currentLocale()
            val age = remember(score, locale) { formatTimeAgo(Instant.ofEpochMilli(score.time), Instant.now(), locale) }
            Text(age, color = HubColors.TextTertiary, style = HubType.sans(13))
        }
        Spacer(Modifier.weight(1f))
    }
}
