package com.sebastianstrus.chesshub.ui.ar.scene

import androidx.compose.animation.core.Easing
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** A point or a direction in space, in metres. The y axis points up. */
data class Vec3(val x: Float, val y: Float, val z: Float) {
    val length: Float get() = sqrt(x * x + y * y + z * z)

    operator fun plus(other: Vec3) = Vec3(x + other.x, y + other.y, z + other.z)
    operator fun minus(other: Vec3) = Vec3(x - other.x, y - other.y, z - other.z)
    operator fun times(factor: Float) = Vec3(x * factor, y * factor, z * factor)

    infix fun dot(other: Vec3): Float = x * other.x + y * other.y + z * other.z

    fun normalized(): Vec3 = this * (1 / length)

    /** Turned around the vertical axis, counter-clockwise when seen from above. */
    fun turned(angle: Float): Vec3 {
        val cos = cos(angle)
        val sin = sin(angle)
        return Vec3(x * cos + z * sin, y, z * cos - x * sin)
    }

    companion object {
        val Zero = Vec3(0f, 0f, 0f)
        val Up = Vec3(0f, 1f, 0f)
    }
}

fun mix(from: Float, to: Float, share: Float): Float = from + (to - from) * share

fun mix(from: Vec3, to: Vec3, share: Float): Vec3 = from + (to - from) * share

/** Everything that lies below one point of the screen. */
data class Ray(val origin: Vec3, val direction: Vec3) {

    /** Where the ray meets the horizontal plane at [height]; null when it never does. */
    fun meet(height: Float): Vec3? {
        if (abs(direction.y) < 1e-5f) return null
        val distance = (height - origin.y) / direction.y
        return if (distance > 0) origin + direction * distance else null
    }
}

/** Where something stands: moved, turned around the vertical axis and scaled evenly. */
data class Placement(val position: Vec3 = Vec3.Zero, val yaw: Float = 0f, val scale: Float = 1f) {

    /** A [ray] as it is seen by the thing itself. */
    fun toLocal(ray: Ray) = Ray(
        origin = (ray.origin - position).turned(-yaw) * (1 / scale),
        direction = ray.direction.turned(-yaw) * (1 / scale),
    )

    /** The same as a matrix, column by column, the way OpenGL expects it. */
    fun toMatrix(): FloatArray {
        val x = Vec3(scale, 0f, 0f).turned(yaw)
        val z = Vec3(0f, 0f, scale).turned(yaw)
        return floatArrayOf(
            x.x, x.y, x.z, 0f,
            0f, scale, 0f, 0f,
            z.x, z.y, z.z, 0f,
            position.x, position.y, position.z, 1f,
        )
    }
}

/** A value that changes once, at a certain time. Times are in seconds. */
class Tween(
    private val from: Float,
    private val to: Float,
    private val start: Double,
    private val duration: Double,
    private val easing: Easing,
) {
    val end: Double get() = start + duration

    fun at(time: Double): Float =
        mix(from, to, easing.transform(((time - start) / duration).coerceIn(0.0, 1.0).toFloat()))

    companion object {
        fun constant(value: Float) = Tween(value, value, 0.0, 1.0) { it }
    }
}
