package com.sebastianstrus.chesshub.ui.ar

import androidx.compose.ui.geometry.Offset
import kotlin.math.abs
import kotlin.math.min

/**
 * A cord that hangs from the ceiling and swings when it is let go. It consists of points that try
 * to keep their distance from each other (Verlet integration). Lengths are in dp, seen from the
 * point the cord hangs on.
 */
class CordPhysics {

    private val points = Array(POINTS) { Offset(0f, it * SEGMENT) }
    private val before = points.copyOf()

    private var isHeld = false
    private var heldAt = Offset.Zero
    private var heldSince = 0L
    private var releaseSpeed = Offset.Zero

    private var lastTime = 0L
    private var unspentTime = 0f
    private var quietSteps = 0

    val size: Int get() = POINTS

    /** The lower end, where the handle is. */
    val end: Offset get() = points.last()

    operator fun get(index: Int): Offset = points[index]

    /** True when nothing moves any more. */
    val isResting: Boolean get() = !isHeld && quietSteps > 30

    fun isOnHandle(position: Offset): Boolean =
        (position - end - Offset(0f, HANDLE_LENGTH / 2)).getDistance() <= TOUCH_RADIUS

    /** Moves the end of the cord to a finger. [time] is in milliseconds. */
    fun hold(position: Offset, time: Long) {
        if (isHeld) {
            releaseSpeed = (position - heldAt) * (1000f / maxOf(time - heldSince, 1))
            points[POINTS - 1] = within(position)
            repeat(20) { keepDistances() }
            for (i in 1 until POINTS) before[i] = points[i] - (points[i] - before[i]) * 0.09f
        }
        isHeld = true
        heldAt = position
        heldSince = time
        quietSteps = 0
    }

    /** The cord gives way a little, but it does not follow the finger everywhere. */
    private fun within(position: Offset): Offset {
        val target = Offset(position.x, maxOf(position.y, 30f))
        val tooFar = target.getDistance() / ((POINTS - 1) * SEGMENT + 60f)
        return if (tooFar > 1) target / tooFar else target
    }

    fun release() {
        isHeld = false
        before[POINTS - 1] = points[POINTS - 1] - releaseSpeed * (0.65f * STEP)
        releaseSpeed = Offset.Zero
    }

    /** Goes on to a new [time] in nanoseconds. The steps are always equally long, because everything else would be unstable. */
    fun advanceTo(time: Long) {
        if (lastTime != 0L) unspentTime = min(unspentTime + (time - lastTime) / 1e9f, MAX_UNSPENT_TIME)
        lastTime = time
        while (unspentTime >= STEP) {
            if (!isHeld) step()
            unspentTime -= STEP
        }
    }

    /** Has to be called when time has passed without the cord. */
    fun wakeUp() {
        lastTime = 0
        unspentTime = 0f
        quietSteps = 0
    }

    private fun step() {
        var movement = 0f
        for (i in 1 until POINTS) {
            val speed = (points[i] - before[i]) * DAMPING
            before[i] = points[i]
            points[i] += speed + Offset(0f, GRAVITY * STEP * STEP)
        }
        repeat(12) { keepDistances() }
        for (i in 1 until POINTS) movement = maxOf(movement, abs(points[i].x - before[i].x), abs(points[i].y - before[i].y))
        quietSteps = if (movement < 0.02f) quietSteps + 1 else 0
    }

    private fun keepDistances() {
        for (i in 1 until POINTS) {
            val way = points[i] - points[i - 1]
            val distance = maxOf(way.getDistance(), 0.0001f)
            val correction = way * ((distance - SEGMENT) / distance)
            // Both ends stay where they are: one hangs on the ceiling, the other one may be held.
            when {
                i == 1 -> points[1] -= correction
                i == POINTS - 1 && isHeld -> points[i - 1] += correction
                else -> {
                    points[i - 1] += correction * 0.5f
                    points[i] -= correction * 0.5f
                }
            }
        }
    }

    companion object {
        const val HANDLE_LENGTH = 30f

        /** How far the cord has to be pulled to switch the light. */
        const val PULL = 30f

        private const val POINTS = 20
        private const val SEGMENT = 8f
        private const val GRAVITY = 1100f
        private const val DAMPING = 0.992f
        private const val TOUCH_RADIUS = 30f
        private const val STEP = 1 / 60f
        private const val MAX_UNSPENT_TIME = 1 / 6f
    }
}
