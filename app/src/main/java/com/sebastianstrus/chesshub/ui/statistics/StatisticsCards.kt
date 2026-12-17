package com.sebastianstrus.chesshub.ui.statistics

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sebastianstrus.chesshub.R
import com.sebastianstrus.chesshub.data.progress.Accuracy
import com.sebastianstrus.chesshub.data.progress.AccuracyRange
import com.sebastianstrus.chesshub.data.puzzles.PuzzleTheme
import com.sebastianstrus.chesshub.ui.components.HubIcon
import com.sebastianstrus.chesshub.ui.components.RoundedText
import com.sebastianstrus.chesshub.ui.components.SegmentedControl
import com.sebastianstrus.chesshub.ui.components.card
import com.sebastianstrus.chesshub.ui.components.formatPercent
import com.sebastianstrus.chesshub.ui.components.shrinkToFit
import com.sebastianstrus.chesshub.ui.puzzles.style
import com.sebastianstrus.chesshub.ui.theme.HubColors
import com.sebastianstrus.chesshub.ui.theme.HubEasing
import com.sebastianstrus.chesshub.ui.theme.HubType
import com.sebastianstrus.chesshub.ui.theme.Radius
import com.sebastianstrus.chesshub.ui.theme.Spacing
import kotlin.math.floor

@Composable
fun OverallCard(solved: Int, total: Int, favorites: Int) {
    val share = if (total == 0) 0.0 else solved.toDouble() / total
    StatisticsCard {
        RingRow(
            share = share.toFloat(),
            // Rounded down, so that 100 % really means every puzzle.
            text = formatPercent(floor(share * 1000) / 1000),
            ringColors = listOf(HubColors.GoldLight, HubColors.Gold),
            title = stringResource(R.string.statistics_overall),
            value = stringResource(R.string.common_fraction, solved, total),
            caption = stringResource(R.string.statistics_puzzles_solved),
        )
        HorizontalDivider(color = HubColors.Border)
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
            val chip = Modifier.weight(1f)
            StatChip(R.drawable.ic_verified, HubColors.Success, solved, stringResource(R.string.statistics_solved), chip)
            StatChip(R.drawable.ic_heart, Color(0xFFE07080), favorites, stringResource(R.string.statistics_favorites), chip)
            StatChip(R.drawable.ic_layers, HubColors.Gold, total, stringResource(R.string.statistics_total), chip)
        }
    }
}

@Composable
private fun StatChip(@DrawableRes icon: Int, tint: Color, value: Int, label: String, modifier: Modifier) {
    Column(
        modifier
            .background(HubColors.Surface, RoundedCornerShape(Radius.sm))
            .padding(vertical = Spacing.sm, horizontal = Spacing.xs)
            .semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            HubIcon(icon, 14.dp, tint)
            RoundedText(value.toString(), 15, HubColors.TextPrimary)
        }
        Text(
            label,
            modifier = Modifier.shrinkToFit(),
            color = HubColors.TextTertiary,
            style = HubType.sans(11),
            maxLines = 1,
        )
    }
}

private val AccuracyRange.title: Int
    get() = when (this) {
        AccuracyRange.HOUR -> R.string.statistics_range_hour
        AccuracyRange.DAY -> R.string.statistics_range_day
        AccuracyRange.WEEK -> R.string.statistics_range_week
        AccuracyRange.MONTH -> R.string.statistics_range_month
        AccuracyRange.ALL -> R.string.statistics_range_all
    }

@Composable
fun AccuracyCard(accuracy: Accuracy, hintsUsed: Int, range: AccuracyRange, onRangeChange: (AccuracyRange) -> Unit) {
    StatisticsCard {
        RingRow(
            share = accuracy.fraction,
            text = if (accuracy.total == 0) "—" else formatPercent(accuracy.fraction.toDouble()),
            ringColors = listOf(HubColors.Success, HubColors.GoldLight),
            title = stringResource(range.title),
            value = stringResource(R.string.common_fraction, accuracy.correct, accuracy.total),
            caption = stringResource(R.string.statistics_accuracy_correct_moves),
        )
        Row(
            Modifier
                .fillMaxWidth()
                .background(HubColors.Surface, RoundedCornerShape(Radius.sm))
                .padding(horizontal = Spacing.md, vertical = Spacing.sm)
                .semantics(mergeDescendants = true) {},
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HubIcon(R.drawable.ic_lightbulb, 16.dp, HubColors.Gold)
            Text(
                stringResource(R.string.statistics_accuracy_hints_used),
                Modifier.weight(1f),
                color = HubColors.TextSecondary,
                style = HubType.sans(12),
            )
            RoundedText(stringResource(R.string.common_number, hintsUsed), 14, HubColors.TextPrimary)
        }
        SegmentedControl(AccuracyRange.entries, range, onRangeChange, label = { stringResource(it.title) })
    }
}

@Composable
fun AugmentedRealityCard(solved: Int) {
    Column(
        Modifier.fillMaxWidth().card().padding(Spacing.md).semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(36.dp).background(HubColors.Gold.copy(alpha = 0.18f), RoundedCornerShape(Radius.sm)),
                contentAlignment = Alignment.Center,
            ) {
                HubIcon(R.drawable.ic_ar, 22.dp, HubColors.Gold)
            }
            Spacer(Modifier.weight(1f))
            RoundedText(stringResource(R.string.common_number, solved), 22, HubColors.TextPrimary)
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                stringResource(R.string.statistics_ar_title),
                color = HubColors.TextPrimary,
                style = HubType.sans(13, HubType.SemiBold),
            )
            Text(stringResource(R.string.statistics_ar_subtitle), color = HubColors.TextTertiary, style = HubType.sans(11))
        }
    }
}

@Composable
fun CategoryProgress(theme: PuzzleTheme, solved: Int, total: Int, modifier: Modifier = Modifier) {
    val style = theme.style
    val share by animateFloatAsState(
        if (total == 0) 0f else solved.toFloat() / total,
        tween(400, easing = HubEasing.InOut),
        label = "share",
    )
    Column(
        modifier.fillMaxWidth().card().padding(Spacing.md).semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(40.dp).background(style.gradient, RoundedCornerShape(Radius.sm)),
                contentAlignment = Alignment.Center,
            ) {
                HubIcon(style.icon, 23.dp, Color.White)
            }
            Text(
                stringResource(style.title),
                Modifier.weight(1f).shrinkToFit(),
                color = HubColors.TextPrimary,
                style = HubType.sans(15, HubType.SemiBold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            RoundedText(stringResource(R.string.common_fraction, solved, total), 14, style.color)
        }
        val bar = RoundedCornerShape(3.dp)
        Box(Modifier.fillMaxWidth().height(6.dp).background(HubColors.Border, bar)) {
            Spacer(
                Modifier
                    .fillMaxWidth(share)
                    .fillMaxHeight()
                    .background(Brush.horizontalGradient(listOf(style.color, style.darkColor)), bar),
            )
        }
    }
}

@Composable
fun StatisticsCard(content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().card(Radius.lg).padding(Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) { content() }
}

/** A ring that shows a share, with the figures next to it. */
@Composable
private fun RingRow(share: Float, text: String, ringColors: List<Color>, title: String, value: String, caption: String) {
    val animatedShare by animateFloatAsState(share, tween(400, easing = HubEasing.InOut), label = "ring")
    Row(
        Modifier.padding(4.dp).semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(Spacing.lg),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(92.dp).drawBehind {
                val width = 8.dp.toPx()
                drawCircle(HubColors.Border, style = Stroke(width))
                rotate(-90f) {
                    drawArc(
                        Brush.linearGradient(ringColors),
                        startAngle = 0f,
                        sweepAngle = 360 * animatedShare.coerceIn(0.001f, 1f),
                        useCenter = false,
                        topLeft = Offset.Zero,
                        size = Size(size.width, size.height),
                        style = Stroke(width, cap = StrokeCap.Round),
                    )
                }
            },
            contentAlignment = Alignment.Center,
        ) {
            RoundedText(text, 18, HubColors.TextPrimary, Modifier.padding(horizontal = 10.dp))
        }
        Figures(title, value, caption)
    }
}

@Composable
fun Figures(title: String, value: String, caption: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, color = HubColors.TextSecondary, style = HubType.sans(13))
        RoundedText(value, 24, HubColors.TextPrimary)
        Text(caption, color = HubColors.TextTertiary, style = HubType.sans(12))
    }
}
