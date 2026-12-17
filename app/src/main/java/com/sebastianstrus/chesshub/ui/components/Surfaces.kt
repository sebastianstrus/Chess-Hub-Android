package com.sebastianstrus.chesshub.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.sebastianstrus.chesshub.ui.theme.HubColors
import com.sebastianstrus.chesshub.ui.theme.Radius

/** A raised card with a thin border, the building block of most screens. */
fun Modifier.card(
    radius: Dp = Radius.md,
    color: Color = HubColors.SurfaceElevated,
    border: Color = HubColors.Border,
    borderWidth: Dp = 1.dp,
): Modifier = card(radius, color, SolidColor(border), borderWidth)

fun Modifier.card(radius: Dp, color: Color, border: Brush, borderWidth: Dp = 1.dp): Modifier {
    val shape = RoundedCornerShape(radius)
    return this.clip(shape).background(color).border(borderWidth, border, shape)
}

/**
 * A soft shadow, or a glow when [color] is bright. [softness] is the standard deviation of the blur,
 * which is what design tools on iOS call the radius of a shadow.
 */
fun Modifier.softShadow(shape: Shape, color: Color, softness: Dp, y: Dp = 0.dp): Modifier =
    dropShadow(shape, Shadow(radius = softness / 0.577f, color = color, offset = DpOffset(0.dp, y)))

/** A faint chess board, twelve squares wide, behind headers and full-screen pages. */
fun Modifier.chessPattern(opacity: () -> Float): Modifier = drawBehind {
    val square = size.width / PATTERN_SQUARES
    val color = Color.White.copy(alpha = opacity())
    var row = 0
    while (row < PATTERN_SQUARES && row * square < size.height) {
        for (column in row % 2 until PATTERN_SQUARES step 2) {
            drawRect(
                color = color,
                topLeft = Offset(column * square, row * square),
                size = Size(square, minOf(square, size.height - row * square)),
            )
        }
        row++
    }
}

fun Modifier.chessPattern(opacity: Float): Modifier = chessPattern { opacity }

private const val PATTERN_SQUARES = 12
