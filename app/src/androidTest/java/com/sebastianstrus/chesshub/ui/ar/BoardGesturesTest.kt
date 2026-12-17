package com.sebastianstrus.chesshub.ui.ar

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pinch
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.sebastianstrus.chesshub.ui.ar.render.BoardTouchTarget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@RunWith(AndroidJUnit4::class)
class BoardGesturesTest {
    @get:Rule
    val compose = createComposeRule()

    private val board = TouchedBoard()
    private var moves = 0
    private var pulls = 0

    private class TouchedBoard : BoardTouchTarget {
        val taps = mutableListOf<Offset>()
        val drags = mutableListOf<List<Offset>>()
        var zoom = 1f
        var turn = 0f

        override fun tap(x: Float, y: Float) { taps += Offset(x, y) }
        override fun startDrag(x: Float, y: Float) { drags += listOf(Offset(x, y)) }
        override fun drag(x: Float, y: Float) { drags += drags.removeAt(drags.lastIndex) + Offset(x, y) }
        override fun transform(zoom: Float, turn: Float) {
            this.zoom *= zoom
            this.turn += turn
        }
    }

    private fun touch(direction: LayoutDirection = LayoutDirection.Ltr, gesture: TouchInjectionScope.() -> Unit) {
        val cord = PullCordState(onPull = { pulls++ })
        compose.setContent {
            val gestures = Modifier.boardGestures(board, cord, direction, onBoardMoved = { moves++ })
            Box(Modifier.size(320.dp, 560.dp).testTag("board").then(gestures))
        }
        compose.onNodeWithTag("board").performTouchInput(gesture)
        compose.waitForIdle()
    }

    @Test
    fun aShortTouchSelects() {
        touch { click(Offset(100f, 900f)) }
        assertEquals(listOf(Offset(100f, 900f)), board.taps)
        assertTrue(board.drags.isEmpty())
        assertEquals(0, moves)
    }

    @Test
    fun oneFingerMovesTheBoard() {
        touch { swipe(Offset(200f, 900f), Offset(500f, 1000f)) }
        assertTrue(board.taps.isEmpty())
        assertEquals(1, board.drags.size)
        assertEquals(Offset(500f, 1000f), board.drags.single().last())
        assertEquals(1, moves)
    }

    @Test
    fun spreadingTwoFingersEnlargesTheBoard() {
        touch {
            pinch(Offset(350f, 900f), Offset(200f, 900f), Offset(450f, 900f), Offset(600f, 900f))
        }
        assertEquals(4f, board.zoom, 0.05f)
        assertEquals(0f, board.turn, 0.01f)
        assertTrue(board.taps.isEmpty() && board.drags.isEmpty())
        assertEquals(1, moves)
    }

    @Test
    fun turningTwoFingersTurnsTheBoard() {
        touch {
            val middle = Offset(400f, 900f)
            fun finger(angle: Float) = Offset(cos(angle), sin(angle)) * 150f
            down(0, middle + finger(0f))
            down(1, middle - finger(0f))
            for (step in 1..20) {
                val angle = step / 20f * PI.toFloat() / 2
                updatePointerTo(0, middle + finger(angle))
                updatePointerTo(1, middle - finger(angle))
                move()
            }
            up(0)
            up(1)
        }
        assertEquals(PI.toFloat() / 2, board.turn, 0.02f)
        assertEquals(1f, board.zoom, 0.05f)
    }

    @Test
    fun theLastOfTwoFingersDoesNotMoveTheBoard() {
        touch {
            down(0, Offset(300f, 900f))
            down(1, Offset(500f, 900f))
            moveBy(1, Offset(40f, 0f))
            up(1)
            moveBy(0, Offset(200f, 200f))
            up(0)
        }
        assertTrue(board.taps.isEmpty() && board.drags.isEmpty())
        assertEquals(1, moves)
    }

    @Test
    fun pullingTheCordSwitchesTheLamp() {
        touch { pullCord(x = width - 22.dp.toPx()) }
        assertEquals(1, pulls)
        assertTrue(board.drags.isEmpty())
    }

    @Test
    fun theCordHangsOnTheLeftInRightToLeftLanguages() {
        touch(LayoutDirection.Rtl) { pullCord(x = 22.dp.toPx()) }
        assertEquals(1, pulls)
        assertTrue(board.drags.isEmpty())
    }

    private fun TouchInjectionScope.pullCord(x: Float) {
        val handle = CordPhysics().let { it[it.size - 1] } * density
        swipe(Offset(x, 0f) + handle, Offset(x, 70.dp.toPx()) + handle)
    }
}
