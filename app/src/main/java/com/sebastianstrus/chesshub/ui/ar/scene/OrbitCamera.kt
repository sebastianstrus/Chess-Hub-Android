package com.sebastianstrus.chesshub.ui.ar.scene

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tan

/** Circles around the board, and glides to where it is sent instead of jumping there. */
class OrbitCamera {
    private var yaw = -0.45f
    private var pitch = 0.5f
    private var zoom = 0.8f

    private var targetYaw = 0f
    private var targetPitch = DEFAULT_PITCH
    private var targetZoom = 1f

    val isMoving: Boolean
        get() = abs(targetYaw - yaw) > 1e-4f || abs(targetPitch - pitch) > 1e-4f || abs(targetZoom - zoom) > 1e-4f

    fun turn(yaw: Float, pitch: Float = 0f) {
        targetYaw += yaw
        targetPitch = (targetPitch + pitch).coerceIn(MIN_PITCH, MAX_PITCH)
    }

    fun zoomBy(factor: Float) {
        targetZoom = (targetZoom * factor).coerceIn(MIN_ZOOM, MAX_ZOOM)
    }

    fun advance(seconds: Float) {
        val share = 1 - exp(-seconds * SPEED)
        yaw = mix(yaw, targetYaw, share)
        pitch = mix(pitch, targetPitch, share)
        zoom = mix(zoom, targetZoom, share)
    }

    /** Where the camera is, so far away that the board fits into a window of the given [aspect] ratio. */
    fun eye(aspect: Float): Vec3 {
        val halfHeight = tan(FIELD_OF_VIEW * PI.toFloat() / 360)
        val halfWidth = halfHeight * aspect
        // The closer edge looks bigger, and a board that stands on its corner is wider.
        val reach = BoardSize.OUTER / 2 * (abs(cos(yaw)) + abs(sin(yaw)))
        val forWidth = reach * 1.1f / halfWidth + reach * cos(pitch)
        val forHeight = reach * 1.3f / halfHeight + reach * cos(pitch)
        val distance = maxOf(forWidth, forHeight) / zoom
        return TARGET + Vec3(sin(yaw) * cos(pitch), sin(pitch), cos(yaw) * cos(pitch)) * distance
    }

    companion object {
        /** Vertical, in degrees. */
        const val FIELD_OF_VIEW = 45f

        /** What the camera looks at. */
        val TARGET = Vec3(0f, 0.015f, 0f)

        private const val SPEED = 9f
        private const val DEFAULT_PITCH = 0.92f
        private const val MIN_PITCH = 0.2f
        private const val MAX_PITCH = 1.54f
        private const val MIN_ZOOM = 0.5f
        private const val MAX_ZOOM = 4f
    }
}
