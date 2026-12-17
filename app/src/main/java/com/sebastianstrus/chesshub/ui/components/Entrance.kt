package com.sebastianstrus.chesshub.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.sebastianstrus.chesshub.ui.theme.HubEasing
import kotlinx.coroutines.delay

/**
 * Goes from 0 to 1 when an element appears for the first time. Coming back to the screen does not
 * start the animation again.
 */
@Composable
fun rememberEntrance(
    delayMillis: Long = 0,
    spec: AnimationSpec<Float> = tween(500, easing = HubEasing.Out),
): State<Float> {
    var hasAppeared by rememberSaveable { mutableStateOf(false) }
    val progress = remember { Animatable(if (hasAppeared) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (hasAppeared) return@LaunchedEffect
        hasAppeared = true
        delay(delayMillis)
        progress.animateTo(1f, spec)
    }
    return progress.asState()
}

/** Fades in while moving up a little. */
fun Modifier.riseIn(progress: State<Float>): Modifier = graphicsLayer {
    alpha = progress.value.coerceIn(0f, 1f)
    translationY = 10.dp.toPx() * (1 - progress.value)
}

/** Fades in while growing from [from] to the full size. Shadows and glows outside of the bounds stay visible. */
fun Modifier.growIn(progress: State<Float>, from: Float): Modifier = graphicsLayer {
    compositingStrategy = CompositingStrategy.ModulateAlpha
    alpha = progress.value.coerceIn(0f, 1f)
    val scale = from + (1 - from) * progress.value
    scaleX = scale
    scaleY = scale
}
