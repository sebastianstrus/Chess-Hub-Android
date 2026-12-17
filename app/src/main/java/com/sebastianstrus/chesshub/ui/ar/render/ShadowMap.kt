package com.sebastianstrus.chesshub.ui.ar.render

import android.opengl.GLES30.*
import android.opengl.Matrix
import com.sebastianstrus.chesshub.ui.ar.scene.Vec3
import kotlin.math.abs

/** The scene as the lamp sees it. What the lamp cannot see lies in the shadow. */
internal class ShadowMap {

    val texture = Textures.create(GL_TEXTURE_2D)
    private val framebuffer = IntArray(1)

    /** World coordinates to what the lamp sees. */
    val view = FloatArray(16)

    /** World coordinates to a position on [texture], with the depth as third value. */
    val lookup = FloatArray(16)

    init {
        glTexStorage2D(GL_TEXTURE_2D, 1, GL_DEPTH_COMPONENT24, SIZE, SIZE)
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR)
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR)
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_COMPARE_MODE, GL_COMPARE_REF_TO_TEXTURE)
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_COMPARE_FUNC, GL_LEQUAL)

        glGenFramebuffers(1, framebuffer, 0)
        glBindFramebuffer(GL_FRAMEBUFFER, framebuffer[0])
        glFramebufferTexture2D(GL_FRAMEBUFFER, GL_DEPTH_ATTACHMENT, GL_TEXTURE_2D, texture, 0)
        glDrawBuffers(1, intArrayOf(GL_NONE), 0)
        glReadBuffer(GL_NONE)
        glBindFramebuffer(GL_FRAMEBUFFER, 0)
    }

    /** Looks from the lamp in [direction] at everything closer than [radius] to [center]. */
    fun aim(center: Vec3, radius: Float, direction: Vec3) {
        val eye = center - direction * (2 * radius)
        val up = if (abs(direction.y) > 0.99f) Vec3(0f, 0f, -1f) else Vec3.Up
        val look = FloatArray(16)
        val lens = FloatArray(16)
        Matrix.setLookAtM(look, 0, eye.x, eye.y, eye.z, center.x, center.y, center.z, up.x, up.y, up.z)
        Matrix.orthoM(lens, 0, -radius, radius, -radius, radius, radius, 3 * radius)
        Matrix.multiplyMM(view, 0, lens, 0, look, 0)

        Matrix.setIdentityM(look, 0)
        Matrix.translateM(look, 0, 0.5f, 0.5f, 0.5f)
        Matrix.scaleM(look, 0, 0.5f, 0.5f, 0.5f)
        Matrix.multiplyMM(lookup, 0, look, 0, view, 0)
    }

    inline fun draw(content: () -> Unit) {
        glBindFramebuffer(GL_FRAMEBUFFER, framebuffer[0])
        glViewport(0, 0, SIZE, SIZE)
        glClear(GL_DEPTH_BUFFER_BIT)
        glEnable(GL_POLYGON_OFFSET_FILL)
        glPolygonOffset(2f, 4f)
        content()
        glDisable(GL_POLYGON_OFFSET_FILL)
        glBindFramebuffer(GL_FRAMEBUFFER, 0)
    }

    companion object {
        const val SIZE = 2048
    }
}
