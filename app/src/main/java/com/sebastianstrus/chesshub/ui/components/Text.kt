package com.sebastianstrus.chesshub.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.modifiers.TextAutoSizeLayoutScope
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.sebastianstrus.chesshub.R
import com.sebastianstrus.chesshub.data.puzzles.Difficulty
import com.sebastianstrus.chesshub.ui.theme.HubColors
import com.sebastianstrus.chesshub.ui.theme.HubType
import java.text.BreakIterator
import kotlin.math.ceil
import kotlin.math.roundToInt

/** Makes a line of text smaller when it is too wide. It is only cut off if it does not fit at [minScale] either. */
fun Modifier.shrinkToFit(minScale: Float = 0.5f): Modifier = layout { measurable, constraints ->
    val room = if (constraints.hasBoundedWidth) ceil(constraints.maxWidth / minScale).toInt() else Constraints.Infinity
    val content = measurable.measure(constraints.copy(minWidth = 0, maxWidth = room))
    val scale = if (content.width > constraints.maxWidth) constraints.maxWidth / content.width.toFloat() else 1f
    val shrunkWidth = (content.width * scale).roundToInt()
    val width = shrunkWidth.coerceAtLeast(constraints.minWidth)
    layout(width, (content.height * scale).roundToInt()) {
        content.placeWithLayer(if (layoutDirection == LayoutDirection.Rtl) width - shrunkWidth else 0, 0) {
            transformOrigin = TransformOrigin(0f, 0f)
            scaleX = scale
            scaleY = scale
        }
    }
}

/** Draws a text smaller when one of its words is longer than a line, instead of breaking the word apart. */
data class WholeWords(private val size: TextUnit) : TextAutoSize {
    override fun TextAutoSizeLayoutScope.getFontSize(constraints: Constraints, text: AnnotatedString): TextUnit {
        val breaks = BreakIterator.getLineInstance().apply { setText(text.text) }
        var scale = 1f
        while (scale > 0.5f) {
            val layout = performLayout(constraints, text, size * scale)
            if ((0 until layout.lineCount - 1).all { breaks.isBoundary(layout.getLineEnd(it)) }) break
            scale -= 0.04f
        }
        return size * scale
    }
}

/** For texts with little room around them: with a large system font they grow by a third at most. */
@Composable
fun LimitedFontScale(content: @Composable () -> Unit) {
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(density.density, density.fontScale.coerceAtMost(1.3f)),
        content = content,
    )
}

/** Bold figures with rounded corners: the outline of the letters is traced with a round pen. */
@Composable
fun RoundedText(text: String, size: Int, color: Color, modifier: Modifier = Modifier) {
    val style = HubType.sans(size, HubType.SemiBold, tracking = 0.em)
    val pen = with(LocalDensity.current) { Stroke(size.sp.toPx() * 0.06f, join = StrokeJoin.Round, cap = StrokeCap.Round) }
    val opaque = color.copy(alpha = 1f)
    // Both layers are blended together, otherwise a translucent colour would be darker where they overlap.
    Box(modifier.shrinkToFit().graphicsLayer { alpha = color.alpha }) {
        Text(text, color = opaque, style = style, maxLines = 1, softWrap = false)
        Text(
            text,
            modifier = Modifier.clearAndSetSemantics {},
            color = opaque,
            style = style.copy(drawStyle = pen),
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
fun SectionHeader(title: String, subtitle: String, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            title,
            modifier = Modifier.semantics { heading() },
            color = HubColors.TextPrimary,
            style = HubType.serif(20, HubType.SemiBold),
        )
        Text(subtitle, color = HubColors.TextTertiary, style = HubType.sans(12, tracking = 0.04.em))
    }
}

/** A small pill that tells how hard a puzzle is. */
@Composable
fun RatingBadge(rating: Int, modifier: Modifier = Modifier) {
    val color = ratingColor(rating)
    Text(
        stringResource(Difficulty.ofRating(rating).label),
        modifier = modifier
            .card(radius = 100.dp, color = color.copy(alpha = 0.15f), border = color.copy(alpha = 0.4f))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        color = color,
        style = HubType.sans(10, HubType.SemiBold),
        maxLines = 1,
    )
}

fun ratingColor(rating: Int): Color = when (Difficulty.ofRating(rating)) {
    Difficulty.BEGINNER -> HubColors.Success
    Difficulty.INTERMEDIATE -> HubColors.Gold
    Difficulty.ADVANCED -> HubColors.Warning
    else -> HubColors.Danger
}

val Difficulty.label: Int
    get() = when (this) {
        Difficulty.BEGINNER -> R.string.difficulty_beginner
        Difficulty.INTERMEDIATE -> R.string.difficulty_intermediate
        Difficulty.ADVANCED -> R.string.difficulty_advanced
        Difficulty.EXPERT -> R.string.difficulty_expert
        Difficulty.GRANDMASTER -> R.string.difficulty_gm
        Difficulty.VARIABLE -> R.string.difficulty_variable
        Difficulty.YOUR_PICKS -> R.string.difficulty_your_picks
    }
