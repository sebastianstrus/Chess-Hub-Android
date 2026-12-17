package com.sebastianstrus.chesshub.ui.ar.render

import android.opengl.GLES30.*
import com.sebastianstrus.chesshub.ui.ar.scene.Vec3
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.pow

/** Six pictures that together show everything around the board, for reflections. */
internal class CubeMap {

    val texture = Textures.create(GL_TEXTURE_CUBE_MAP)

    /** How many versions there are, each half as large and twice as blurred as the one before. */
    var levels = 1
        private set

    init {
        glTexParameteri(GL_TEXTURE_CUBE_MAP, GL_TEXTURE_MIN_FILTER, GL_LINEAR_MIPMAP_LINEAR)
        glTexParameteri(GL_TEXTURE_CUBE_MAP, GL_TEXTURE_MAG_FILTER, GL_LINEAR)
    }

    /** Takes six square pictures with [size] pixels on every side and four linear values per pixel. */
    fun update(faces: List<FloatArray>, size: Int) {
        glBindTexture(GL_TEXTURE_CUBE_MAP, texture)
        faces.forEachIndexed { face, pixels ->
            var level = 0
            var width = size
            var picture = pixels
            while (true) {
                glTexImage2D(
                    GL_TEXTURE_CUBE_MAP_POSITIVE_X + face, level, GL_RGBA16F, width, width, 0,
                    GL_RGBA, GL_FLOAT, FloatBuffer.wrap(picture),
                )
                if (width == 1) break
                picture = halve(picture, width)
                width /= 2
                level++
            }
            levels = level + 1
        }
    }

    private fun halve(picture: FloatArray, width: Int): FloatArray {
        val half = width / 2
        return FloatArray(half * half * 4) { index ->
            val channel = index % 4
            val x = index / 4 % half * 2
            val y = index / 4 / half * 2
            var sum = 0f
            for (dy in 0..1) for (dx in 0..1) sum += picture[((y + dy) * width + x + dx) * 4 + channel]
            sum / 4
        }
    }

    companion object {
        /** The direction the centre of a pixel is seen in, as OpenGL defines it. */
        fun direction(face: Int, x: Int, y: Int, size: Int): Vec3 {
            val s = 2 * (x + 0.5f) / size - 1
            val t = 2 * (y + 0.5f) / size - 1
            return when (face) {
                0 -> Vec3(1f, -t, -s)
                1 -> Vec3(-1f, -t, s)
                2 -> Vec3(s, 1f, t)
                3 -> Vec3(s, -1f, -t)
                4 -> Vec3(s, -t, 1f)
                else -> Vec3(-s, -t, -1f)
            }.normalized()
        }
    }
}

/** The light that comes from everywhere around the board. */
internal class Surroundings {

    /** Diffuse light as nine spherical harmonics with three colours each. */
    val ambient = FloatArray(27)
    val reflections = CubeMap()

    /** The strongest source of light, if it is known. */
    var sunDirection = Vec3.Up
        private set
    var sunColor = Vec3.Zero
        private set

    /** Multiplies all of the above. */
    var exposure = 1f

    /** A quiet room in the evening, with a wide window on one side and a warm lamp far behind. */
    fun showRoom() {
        val size = 32
        val faces = List(6) { face ->
            FloatArray(size * size * 4) { index ->
                val light = room(CubeMap.direction(face, index / 4 % size, index / 4 / size, size))
                when (index % 4) {
                    0 -> light.x
                    1 -> light.y
                    2 -> light.z
                    else -> 1f
                }
            }
        }
        reflections.update(faces, size)
        measure(faces, size)
        sunColor = Vec3.Zero
        exposure = ROOM_EXPOSURE
    }

    /** Uses what has been measured in the real surroundings. The [harmonics] are unscaled, as ARCore delivers them. */
    fun showMeasured(harmonics: FloatArray, direction: Vec3, color: Vec3, faces: List<FloatArray>?, size: Int) {
        for (index in ambient.indices) ambient[index] = harmonics[index] * ARCORE_FACTORS[index / 3]
        sunDirection = direction
        sunColor = color * (1 / PI.toFloat())
        if (faces != null) reflections.update(faces, size)
        // The camera adapts to dark and bright rooms, and so does the board: in the picture it
        // should neither glow nor sink into black.
        val brightness = brightnessAbove()
        exposure = if (brightness > 0) brightness.coerceIn(0.35f, 0.95f) / brightness else 1f
    }

    /** How bright a white sheet of paper lying on the table looks. */
    private fun brightnessAbove(): Float {
        fun luminance(color: Vec3) = 0.2126f * color.x + 0.7152f * color.y + 0.0722f * color.z
        fun coefficient(index: Int) = Vec3(ambient[3 * index], ambient[3 * index + 1], ambient[3 * index + 2])
        val diffuse = coefficient(0) + coefficient(1) - coefficient(6) - coefficient(8)
        return luminance(diffuse) + luminance(sunColor) * maxOf(sunDirection.y, 0f)
    }

    /** Sums up the light of a cube of pictures into spherical harmonics. */
    private fun measure(faces: List<FloatArray>, size: Int) {
        ambient.fill(0f)
        faces.forEachIndexed { face, pixels ->
            for (y in 0 until size) for (x in 0 until size) {
                val d = CubeMap.direction(face, x, y, size)
                val distance = 1 / maxOf(abs(d.x), abs(d.y), abs(d.z))
                val solidAngle = 4f / (size * size) / distance.pow(3)
                val basis = floatArrayOf(1f, d.y, d.z, d.x, d.y * d.x, d.y * d.z, 3 * d.z * d.z - 1, d.z * d.x, d.x * d.x - d.y * d.y)
                for (index in basis.indices) for (color in 0..2) {
                    ambient[3 * index + color] +=
                        pixels[(y * size + x) * 4 + color] * basis[index] * solidAngle * HARMONIC_FACTORS[index]
                }
            }
        }
    }

    private companion object {
        const val ROOM_EXPOSURE = 0.62f

        /**
         * The squared constants of the spherical harmonics, times the share of each band that is
         * left in diffuse light, divided by pi.
         */
        val HARMONIC_FACTORS = floatArrayOf(
            0.079577f, 0.159155f, 0.159155f, 0.159155f, 0.298416f, 0.298416f, 0.024868f, 0.298416f, 0.074604f,
        )

        /** The same for coefficients that already contain the constants once, with the signs ARCore uses. */
        val ARCORE_FACTORS = floatArrayOf(
            0.282095f, -0.325735f, 0.325735f, -0.325735f, 0.273137f, -0.273137f, 0.078848f, -0.273137f, 0.136569f,
        )

        private val window = Vec3(-0.62f, 0.58f, 0.52f).normalized()
        private val windowRight = Vec3(0.64f, 0f, 0.77f).normalized()
        private val windowUp = Vec3(
            window.y * windowRight.z - window.z * windowRight.y,
            window.z * windowRight.x - window.x * windowRight.z,
            window.x * windowRight.y - window.y * windowRight.x,
        )
        private val farLamp = Vec3(0.8f, 0.32f, -0.5f).normalized()

        private fun smooth(from: Float, to: Float, value: Float): Float {
            val share = ((value - from) / (to - from)).coerceIn(0f, 1f)
            return share * share * (3 - 2 * share)
        }

        /** What is seen in a direction of the room. */
        private fun room(direction: Vec3): Vec3 {
            val walls = Vec3(0.40f, 0.39f, 0.42f)
            val ceiling = Vec3(0.95f, 0.93f, 0.92f)
            val floor = Vec3(0.13f, 0.11f, 0.10f)
            var light = if (direction.y > 0) {
                walls + (ceiling - walls) * smooth(0f, 0.9f, direction.y)
            } else {
                walls + (floor - walls) * smooth(0f, 0.35f, -direction.y)
            }
            val toWindow = direction dot window
            if (toWindow > 0.2f) {
                val x = abs(direction dot windowRight) / toWindow
                val y = abs(direction dot windowUp) / toWindow
                val strength = (1 - smooth(0.40f, 0.56f, x)) * (1 - smooth(0.55f, 0.72f, y))
                light += Vec3(5.6f, 6.0f, 6.6f) * strength
            }
            light += Vec3(4.2f, 2.9f, 1.7f) * smooth(0.90f, 0.985f, direction dot farLamp)
            return light
        }
    }
}
