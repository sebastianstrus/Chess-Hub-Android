package com.sebastianstrus.chesshub.ui.ar.render

import android.opengl.Matrix
import com.sebastianstrus.chesshub.ui.ar.scene.Ray
import com.sebastianstrus.chesshub.ui.ar.scene.Vec3

/** From where, and through which lens, one frame is seen. Fill in [view] and [projection], then [update]. */
internal class ViewPoint {
    val view = FloatArray(16)
    val projection = FloatArray(16)

    /** World coordinates to the screen. */
    val transform = FloatArray(16)
    private val inverse = FloatArray(16)

    var eye = Vec3.Zero
        private set

    private var width = 1
    private var height = 1

    val aspect: Float get() = width.toFloat() / height

    fun resize(width: Int, height: Int) {
        this.width = width
        this.height = height
    }

    fun update() {
        Matrix.multiplyMM(transform, 0, projection, 0, view, 0)
        Matrix.invertM(inverse, 0, view, 0)
        eye = Vec3(inverse[12], inverse[13], inverse[14])
        Matrix.invertM(inverse, 0, transform, 0)
    }

    /** What lies below a point of the screen, given in pixels. */
    fun ray(x: Float, y: Float): Ray {
        val near = unproject(x, y, -1f)
        return Ray(near, (unproject(x, y, 1f) - near).normalized())
    }

    private fun unproject(x: Float, y: Float, depth: Float): Vec3 {
        val point = FloatArray(4)
        Matrix.multiplyMV(point, 0, inverse, 0, floatArrayOf(2 * x / width - 1, 1 - 2 * y / height, depth, 1f), 0)
        return Vec3(point[0], point[1], point[2]) * (1 / point[3])
    }
}
