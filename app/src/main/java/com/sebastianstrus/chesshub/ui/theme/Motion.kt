package com.sebastianstrus.chesshub.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import kotlin.math.PI
import kotlin.math.pow

/**
 * A spring described the way designers do on iOS: how long it takes and how much it bounces.
 * A [damping] of 1 does not bounce at all.
 */
fun <T> springOf(response: Float, damping: Float = 0.825f): SpringSpec<T> =
    spring(dampingRatio = damping, stiffness = (2 * PI / response).pow(2).toFloat())

object HubEasing {
    val Out: Easing = CubicBezierEasing(0f, 0f, 0.58f, 1f)
    val In: Easing = CubicBezierEasing(0.42f, 0f, 1f, 1f)
    val InOut: Easing = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)

    /** Screens sliding in and out. */
    val Navigation: Easing = CubicBezierEasing(0.2f, 0.85f, 0.2f, 1f)
}
