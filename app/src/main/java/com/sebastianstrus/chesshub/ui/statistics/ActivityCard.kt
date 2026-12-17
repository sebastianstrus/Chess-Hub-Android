package com.sebastianstrus.chesshub.ui.statistics

import android.text.format.DateFormat
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.sebastianstrus.chesshub.R
import com.sebastianstrus.chesshub.data.progress.ActivityBucket
import com.sebastianstrus.chesshub.data.progress.ActivityGranularity
import com.sebastianstrus.chesshub.ui.components.RoundedText
import com.sebastianstrus.chesshub.ui.components.SegmentedControl
import com.sebastianstrus.chesshub.ui.components.currentLocale
import com.sebastianstrus.chesshub.ui.components.shrinkToFit
import com.sebastianstrus.chesshub.ui.theme.HubColors
import com.sebastianstrus.chesshub.ui.theme.HubEasing
import com.sebastianstrus.chesshub.ui.theme.HubType
import java.time.format.DateTimeFormatter

private val ActivityGranularity.title: Int
    get() = when (this) {
        ActivityGranularity.DAY -> R.string.statistics_range_day
        ActivityGranularity.WEEK -> R.string.statistics_range_week
        ActivityGranularity.MONTH -> R.string.statistics_range_month
    }

private val ActivityGranularity.currentPeriod: Int
    get() = when (this) {
        ActivityGranularity.DAY -> R.string.statistics_today
        ActivityGranularity.WEEK -> R.string.statistics_this_week
        ActivityGranularity.MONTH -> R.string.statistics_this_month
    }

/** How many bars fit on the screen; the others can be scrolled to. */
private val ActivityGranularity.visibleBars: Int
    get() = when (this) {
        ActivityGranularity.DAY -> 7
        ActivityGranularity.WEEK -> 8
        ActivityGranularity.MONTH -> 6
    }

/** Solved puzzles per day, week or month. */
@Composable
fun ActivityCard(
    buckets: List<ActivityBucket>,
    granularity: ActivityGranularity,
    onGranularityChange: (ActivityGranularity) -> Unit,
) {
    StatisticsCard {
        Box(Modifier.semantics(mergeDescendants = true) {}) {
            Figures(
                title = stringResource(granularity.currentPeriod),
                value = stringResource(R.string.common_number, buckets.lastOrNull()?.count ?: 0),
                caption = stringResource(R.string.statistics_puzzles_solved),
            )
        }
        if (buckets.isEmpty()) {
            Box(Modifier.fillMaxWidth().heightIn(min = 140.dp), contentAlignment = Alignment.Center) {
                Text(
                    stringResource(R.string.statistics_activity_empty),
                    color = HubColors.TextTertiary,
                    style = HubType.sans(13),
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            Crossfade(granularity to buckets, animationSpec = tween(300), label = "chart") { (shown, bars) -> BarChart(bars, shown) }
        }
        SegmentedControl(ActivityGranularity.entries, granularity, onGranularityChange, label = { stringResource(it.title) })
    }
}

@Composable
private fun BarChart(buckets: List<ActivityBucket>, granularity: ActivityGranularity) {
    val locale = currentLocale()
    val format = remember(granularity, locale) {
        val fields = if (granularity == ActivityGranularity.MONTH) "MMM" else "dMMM"
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, fields), locale)
    }
    // Some room above the tallest bar for its number.
    val highest = (buckets.maxOf { it.count } * 1.3f).coerceAtLeast(1f)

    BoxWithConstraints(Modifier.fillMaxWidth().height(140.dp)) {
        val width = maxWidth / granularity.visibleBars
        LazyRow(state = rememberLazyListState(initialFirstVisibleItemIndex = buckets.lastIndex)) {
            items(buckets, key = { it.start.toEpochDay() }) { bucket ->
                Bar(bucket, share = bucket.count / highest, width = width, label = format.format(bucket.start))
            }
        }
    }
}

@Composable
private fun Bar(bucket: ActivityBucket, share: Float, width: Dp, label: String) {
    val height by animateFloatAsState(share, tween(300, easing = HubEasing.InOut), label = "bar")
    Column(
        Modifier.width(width).semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .drawBehind {
                    val x = if (layoutDirection == LayoutDirection.Rtl) size.width else 0f
                    drawLine(HubColors.Border.copy(alpha = 0.4f), Offset(x, 0f), Offset(x, size.height), 1.dp.toPx() / 2)
                },
            contentAlignment = Alignment.BottomCenter,
        ) {
            Column(Modifier.fillMaxHeight(), Arrangement.Bottom, Alignment.CenterHorizontally) {
                if (bucket.count > 0) {
                    RoundedText(stringResource(R.string.common_number, bucket.count), 11, HubColors.TextPrimary)
                    Spacer(Modifier.height(3.dp))
                }
                Spacer(
                    Modifier
                        .width(width * 0.8f)
                        .height(120.dp * height)
                        .background(
                            Brush.verticalGradient(listOf(HubColors.GoldLight, HubColors.Gold)),
                            RoundedCornerShape(4.dp),
                        ),
                )
            }
        }
        Text(
            label,
            Modifier.padding(top = 5.dp, start = 1.dp, end = 1.dp).shrinkToFit(),
            color = HubColors.TextTertiary,
            style = HubType.sans(10),
            maxLines = 1,
        )
    }
}
