package com.sebastianstrus.chesshub.ui.ar

import androidx.compose.ui.geometry.Offset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CordPhysicsTest {

    private val cord = CordPhysics()
    private var time = 1_000_000_000L

    private fun wait(seconds: Double) = repeat((seconds * 60).toInt()) {
        time += 16_666_667
        cord.advanceTo(time)
    }

    @Test
    fun `it hangs straight down and comes to rest`() {
        wait(3.0)
        assertTrue(cord.isResting)
        assertEquals(0f, cord.end.x, 0.5f)
        assertEquals(152f, cord.end.y, 6f)
    }

    @Test
    fun `only the handle can be grabbed`() {
        assertTrue(cord.isOnHandle(cord.end + Offset(0f, 15f)))
        assertFalse(cord.isOnHandle(cord.end - Offset(0f, 60f)))
        assertFalse(cord.isOnHandle(cord.end + Offset(60f, 15f)))
    }

    @Test
    fun `it follows the finger and swings back`() {
        wait(1.0)
        val start = cord.end
        for (step in 1..20) {
            cord.hold(start + Offset(-3f * step, -1.5f * step), time / 1_000_000)
            wait(1 / 60.0)
        }
        assertEquals(start.x - 60, cord.end.x, 5f)
        assertFalse(cord.isResting)
        cord.release()
        wait(20.0)
        assertTrue(cord.isResting)
        assertEquals(0f, cord.end.x, 1.5f)
    }

    @Test
    fun `it stays calm when the time jumps`() {
        wait(1.0)
        time += 60_000_000_000L
        cord.advanceTo(time)
        wait(2.0)
        assertEquals(152f, cord.end.y, 6f)
    }
}
