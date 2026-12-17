package com.sebastianstrus.chesshub.ui.ar

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.sebastianstrus.chesshub.R
import kotlin.math.PI
import kotlin.math.atan2

/** The cord that switches the lamp above the board, together with the finger that pulls it. */
@Stable
class PullCordState(private val onPull: () -> Unit) {

    internal val physics = CordPhysics()

    /** Changes with every step, so that the cord is drawn again. */
    internal var time by mutableLongStateOf(0L)

    internal var isMoving by mutableStateOf(true)

    private var start = Offset.Zero

    /** Takes the handle if it is at [position], which is measured in dp from where the cord hangs. */
    fun grab(position: Offset): Boolean {
        if (!physics.isOnHandle(position)) return false
        if (!isMoving) physics.wakeUp()
        isMoving = true
        start = position
        return true
    }

    fun pull(position: Offset, time: Long) = physics.hold(position, time)

    fun release(position: Offset) {
        physics.release()
        if ((position - start).getDistance() >= CordPhysics.PULL) onPull()
    }

    companion object {
        /** How far from the edge of the screen the cord hangs. */
        private val MARGIN = 22.dp

        /** Where the cord hangs in a window that is [width] pixels wide. */
        fun Density.cordX(width: Float, direction: LayoutDirection): Float =
            if (direction == LayoutDirection.Ltr) width - MARGIN.toPx() else MARGIN.toPx()
    }
}

/** Draws the cord. It hangs from the top edge, on the side where a line of text ends. */
@Composable
fun PullCord(state: PullCordState, isOn: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    LaunchedEffect(state.isMoving) {
        while (state.isMoving) {
            withFrameNanos { time ->
                state.physics.advanceTo(time)
                state.time = time
            }
            if (state.physics.isResting) state.isMoving = false
        }
    }
    Box(modifier) {
        Canvas(Modifier.fillMaxSize()) {
            // Reading the time here redraws the cord without composing anything again.
            state.time
            with(PullCordState) { drawCord(state.physics, Offset(cordX(size.width, layoutDirection), 0f)) }
        }
        LightSwitch(isOn, onClick, Modifier.align(Alignment.TopEnd).offset(x = 2.dp, y = 143.dp))
    }
}

/** What screen readers find in the place of the handle. */
@Composable
private fun LightSwitch(isOn: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val label = stringResource(R.string.action_light)
    Box(
        modifier.size(48.dp).semantics {
            contentDescription = label
            role = Role.Switch
            toggleableState = ToggleableState(isOn)
            onClick {
                onClick()
                true
            }
        },
    )
}

private fun DrawScope.drawCord(physics: CordPhysics, anchor: Offset) {
    fun point(index: Int) = anchor + physics[index] * density

    val path = Path().apply {
        moveTo(anchor.x, anchor.y)
        for (index in 1 until physics.size - 1) {
            val point = point(index)
            val middle = (point + point(index + 1)) / 2f
            if (index == 1) lineTo(middle.x, middle.y) else quadraticTo(point.x, point.y, middle.x, middle.y)
        }
        point(physics.size - 1).let { lineTo(it.x, it.y) }
    }
    fun stroke(width: Float) = Stroke(width * density, cap = StrokeCap.Round, join = StrokeJoin.Round)
    drawPath(path, Color.Black.copy(alpha = 0.2f), style = stroke(4f))
    drawPath(path, Color.White, style = stroke(2.5f))

    val end = point(physics.size - 1)
    val way = end - point(physics.size - 2)
    val angle = atan2(way.y, way.x) * 180 / PI.toFloat() - 90
    withTransform({
        translate(end.x, end.y)
        rotate(angle, Offset.Zero)
    }) {
        val handle = Rect(Offset(-10f, 0f) * density, Size(20f, CordPhysics.HANDLE_LENGTH) * density)
        val corner = CornerRadius(7f * density)
        val metal = Brush.linearGradient(listOf(Color.White, Color(0xFFB2B2B7)), handle.topLeft, handle.bottomRight)
        drawRoundRect(metal, handle.topLeft, handle.size, corner)
        drawRoundRect(Color.Black.copy(alpha = 0.25f), handle.topLeft, handle.size, corner, style = Stroke(density))
    }
    drawCircle(Color.Black.copy(alpha = 0.75f), 4f * density, anchor)
}
