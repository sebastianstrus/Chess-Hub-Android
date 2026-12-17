package com.sebastianstrus.chesshub.ui.ar.render

import android.graphics.Color
import android.opengl.EGL14.*
import android.opengl.EGLConfig
import android.opengl.EGLExt.EGL_OPENGL_ES3_BIT_KHR
import android.opengl.GLES30.*
import java.nio.ByteBuffer

/** Draws into memory, so that a test can look at the result. */
class OffscreenGraphics(val width: Int, val height: Int) : AutoCloseable {

    private val display = eglGetDisplay(EGL_DEFAULT_DISPLAY).also { eglInitialize(it, IntArray(1), 0, IntArray(1), 0) }
    private val config = arrayOfNulls<EGLConfig>(1).also {
        val wanted = intArrayOf(
            EGL_RED_SIZE, 8, EGL_GREEN_SIZE, 8, EGL_BLUE_SIZE, 8, EGL_DEPTH_SIZE, 24,
            EGL_SURFACE_TYPE, EGL_PBUFFER_BIT, EGL_RENDERABLE_TYPE, EGL_OPENGL_ES3_BIT_KHR, EGL_NONE,
        )
        check(eglChooseConfig(display, wanted, 0, it, 0, 1, IntArray(1), 0))
    }[0]
    private val context =
        eglCreateContext(display, config, EGL_NO_CONTEXT, intArrayOf(EGL_CONTEXT_CLIENT_VERSION, 3, EGL_NONE), 0)
    private val surface =
        eglCreatePbufferSurface(display, config, intArrayOf(EGL_WIDTH, width, EGL_HEIGHT, height, EGL_NONE), 0)

    init {
        check(eglMakeCurrent(display, surface, surface, context))
        glEnable(GL_DEPTH_TEST)
        glEnable(GL_CULL_FACE)
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA)
        clear()
    }

    fun clear() {
        glViewport(0, 0, width, height)
        glClearColor(0f, 0f, 0f, 1f)
        glClear(GL_COLOR_BUFFER_BIT or GL_DEPTH_BUFFER_BIT)
    }

    /** The color at a position that is counted from the top left corner. */
    fun colorAt(x: Int, y: Int): Int {
        val pixel = ByteBuffer.allocateDirect(4)
        glReadPixels(x, height - 1 - y, 1, 1, GL_RGBA, GL_UNSIGNED_BYTE, pixel)
        fun channel(index: Int) = pixel.get(index).toInt() and 0xFF
        return Color.rgb(channel(0), channel(1), channel(2))
    }

    override fun close() {
        eglMakeCurrent(display, EGL_NO_SURFACE, EGL_NO_SURFACE, EGL_NO_CONTEXT)
        eglDestroySurface(display, surface)
        eglDestroyContext(display, context)
    }
}
