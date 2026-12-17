package com.sebastianstrus.chesshub.ui.ar

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateRotation
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.LayoutDirection
import com.sebastianstrus.chesshub.ui.ar.render.BoardTouchTarget
import kotlin.math.PI

/**
 * Touching the scene: a short touch selects, one finger moves the board, two fingers scale and turn
 * it, and whoever catches the handle of the cord pulls it.
 *
 * @param onBoardMoved called when the board has been moved, scaled or turned.
 */
fun Modifier.boardGestures(
    board: BoardTouchTarget,
    cord: PullCordState,
    direction: LayoutDirection,
    onBoardMoved: () -> Unit,
): Modifier = pointerInput(board, cord, direction) {
    awaitEachGesture {
        val down = awaitFirstDown()
        val anchorX = with(PullCordState) { cordX(size.width.toFloat(), direction) }
        fun onCord(position: Offset) = Offset(position.x - anchorX, position.y) / density

        if (cord.grab(onCord(down.position))) {
            pullCord(down, cord, ::onCord)
        } else {
            moveBoard(down, board, onBoardMoved)
        }
    }
}

private suspend fun AwaitPointerEventScope.pullCord(
    down: PointerInputChange,
    cord: PullCordState,
    onCord: (Offset) -> Offset,
) {
    down.consume()
    while (true) {
        val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
        change.consume()
        cord.pull(onCord(change.position), change.uptimeMillis)
        if (!change.pressed) {
            cord.release(onCord(change.position))
            break
        }
    }
}

private suspend fun AwaitPointerEventScope.moveBoard(
    down: PointerInputChange,
    board: BoardTouchTarget,
    onBoardMoved: () -> Unit,
) {
    var isDragging = false
    var hadTwoFingers = false
    while (true) {
        val event = awaitPointerEvent()
        if (event.changes.any { it.isConsumed }) return
        val fingers = event.changes.filter { it.pressed }
        when {
            fingers.isEmpty() -> {
                if (isDragging || hadTwoFingers) onBoardMoved() else board.tap(down.position.x, down.position.y)
                return
            }
            fingers.size > 1 -> {
                hadTwoFingers = true
                board.transform(zoom = event.calculateZoom(), turn = event.calculateRotation() * PI.toFloat() / 180)
            }
            // When one of two fingers is lifted first, the board stays where it is.
            !hadTwoFingers -> {
                val position = fingers.first().position
                if (!isDragging && (position - down.position).getDistance() > viewConfiguration.touchSlop) {
                    isDragging = true
                    board.startDrag(position.x, position.y)
                }
                if (isDragging) board.drag(position.x, position.y)
            }
        }
        event.changes.forEach { it.consume() }
    }
}
