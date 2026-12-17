package com.sebastianstrus.chesshub.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/** The colours of the app. There is only one, dark look. */
object HubColors {
    val Background = Color(0xFF0A0A0C)
    val Surface = Color(0xFF111116)
    val SurfaceElevated = Color(0xFF18181F)
    val Border = Color(0xFF2A2A35)

    val Gold = Color(0xFFC9A84C)
    val GoldLight = Color(0xFFE8C96A)
    val GoldDark = Color(0xFF8A6830)

    val TextPrimary = Color(0xFFF0EDE8)
    val TextSecondary = Color(0xFF8A8790)
    val TextTertiary = Color(0xFF555260)

    val Success = Color(0xFF50A870)
    val Warning = Color(0xFFE07040)
    val Danger = Color(0xFFD05060)

    /** Accents of the AR card. */
    val Violet = Color(0xFF8C73F2)
    val Sky = Color(0xFF59BFF2)
}

/** A gradient from the top left to the bottom right corner. */
fun diagonalGradient(start: Color, end: Color): Brush = Brush.linearGradient(listOf(start, end))

fun diagonalGradient(start: Color, middle: Color, end: Color): Brush = Brush.linearGradient(listOf(start, middle, end))
