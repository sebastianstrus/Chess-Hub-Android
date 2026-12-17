package com.sebastianstrus.chesshub.ui.ar.render

import android.annotation.SuppressLint
import android.content.Context
import android.opengl.GLES30.*
import android.opengl.GLSurfaceView
import android.view.Surface
import android.view.SurfaceHolder
import com.google.ar.core.Session
import com.google.ar.core.exceptions.CameraNotAvailableException
import com.sebastianstrus.chesshub.ui.ar.scene.BoardHit
import com.sebastianstrus.chesshub.ui.ar.scene.BoardScene
import com.sebastianstrus.chesshub.ui.ar.scene.BoardSnapshot
import com.sebastianstrus.chesshub.ui.ar.scene.Ray
import com.sebastianstrus.chesshub.ui.ar.scene.Vec3
import javax.microedition.khronos.egl.EGL10
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.egl.EGLDisplay
import javax.microedition.khronos.opengles.GL10
import kotlin.concurrent.thread

/**
 * Shows a chess board in 3D: with a [session] on a real table, seen through the camera, and without
 * one in a quiet room. Its functions are called on the main thread, and so is the [listener].
 */
@SuppressLint("ViewConstructor")
class BoardSurface(context: Context, private val session: Session?, private val listener: Listener) :
    GLSurfaceView(context), BoardTouchTarget {

    interface Listener {
        /** Everything has been loaded. */
        fun onReady()

        fun onSurfaceFound()
        fun onBoardPlaced()
        fun onTrackingChanged(isTracking: Boolean)
        fun onTouched(hit: BoardHit)

        /** Another app has taken the camera. */
        fun onCameraLost()
    }

    private var isReleased = false

    private val stage = if (session == null) RoomStage() else CameraStage(context, session, { rotation() }, StageListener())
    private val renderer = Renderer()

    init {
        setEGLContextClientVersion(3)
        setEGLConfigChooser(SmoothEdges())
        preserveEGLContextOnPause = true
        setRenderer(renderer)
        // Nothing can be drawn before the camera has been started.
        super.onPause()
        // The player walks around the board without touching the screen.
        keepScreenOn = session != null
        // Without a camera nothing changes by itself, so there is no need to draw all the time.
        renderMode = if (session == null) RENDERMODE_WHEN_DIRTY else RENDERMODE_CONTINUOUSLY
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        super.surfaceChanged(holder, format, width, height)
        // The camera is not faster than this, and more pictures would only make the device hot.
        if (session != null) holder.surface.setFrameRate(60f, Surface.FRAME_RATE_COMPATIBILITY_DEFAULT)
    }

    private fun rotation(): Int = display?.rotation ?: Surface.ROTATION_0

    fun show(snapshot: BoardSnapshot) {
        renderer.snapshot = snapshot
        requestRender()
    }

    override fun tap(x: Float, y: Float) = onStage {
        if (!stage.tap(x, y)) renderer.hit(x, y)?.let { hit -> post { listener.onTouched(hit) } }
    }

    override fun startDrag(x: Float, y: Float) = onStage { stage.startDrag(x, y) }
    override fun drag(x: Float, y: Float) = onStage { stage.drag(x, y) }
    override fun transform(zoom: Float, turn: Float) = onStage { stage.transform(zoom, turn) }

    private fun onStage(action: () -> Unit) {
        queueEvent(action)
        requestRender()
    }

    override fun onResume() {
        if (isReleased) return
        try {
            session?.resume()
        } catch (_: CameraNotAvailableException) {
            listener.onCameraLost()
            return
        }
        super.onResume()
    }

    override fun onPause() {
        if (isReleased) return
        // Stops the drawing first, because it uses the session.
        super.onPause()
        session?.pause()
    }

    /** Has to be called when the board is not needed any more. */
    fun release() {
        onPause()
        isReleased = true
        // This takes a while.
        if (session != null) thread { session.close() }
    }

    private inner class StageListener : CameraStage.Listener {
        override fun onSurfaceFound() { post { listener.onSurfaceFound() } }
        override fun onBoardPlaced() { post { listener.onBoardPlaced() } }
        override fun onTrackingChanged(isTracking: Boolean) { post { listener.onTrackingChanged(isTracking) } }
    }

    private inner class Renderer : GLSurfaceView.Renderer {

        @Volatile
        var snapshot: BoardSnapshot? = null

        /** Models that have just been read and still have to be sent to the graphics processor. */
        @Volatile
        private var models: PieceModels? = null

        private val scene = BoardScene()
        private lateinit var painter: BoardPainter
        private val start = System.nanoTime()
        private var lastFrame = 0.0
        private var width = 1
        private var height = 1

        /** In seconds. */
        private fun now(): Double = (System.nanoTime() - start) / 1e9

        override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
            stage.create()
            painter = BoardPainter(context)
            loadModels()
            glEnable(GL_DEPTH_TEST)
            glEnable(GL_CULL_FACE)
            glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA)
            glClearColor(BACKGROUND.x, BACKGROUND.y, BACKGROUND.z, 1f)
        }

        private fun loadModels() {
            thread(name = "Piece models") {
                models = PieceModels.read(context.assets)
                requestRender()
                post { listener.onReady() }
            }
        }

        override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
            this.width = width
            this.height = height
            stage.resize(width, height)
        }

        override fun onDrawFrame(gl: GL10?) {
            val now = now()
            stage.advance((now - lastFrame).coerceIn(0.0, 0.05).toFloat())
            lastFrame = now
            models?.let(painter::use)
            models = null
            val snapshot = snapshot
            if (snapshot != null) scene.show(snapshot, now)

            val board = stage.board
            if (board != null && snapshot != null) painter.prepare(scene, now, stage, board)
            glViewport(0, 0, width, height)
            glClear(GL_COLOR_BUFFER_BIT or GL_DEPTH_BUFFER_BIT)
            stage.drawBackground()
            if (board != null && snapshot != null) {
                painter.draw(scene, now, stage, snapshot.theme, snapshot.pieceSet, snapshot.playerColor)
            }
            if (stage.isMoving || scene.isAnimating(now)) requestRender()
        }

        /** What has been touched, or null when there is no board. */
        fun hit(x: Float, y: Float): BoardHit? {
            val board = stage.board ?: return null
            return scene.hit(toBoard(stage.viewPoint.ray(x, y), board), now())
        }

        /** A [ray] of the world in the coordinates of the [board]. */
        private fun toBoard(ray: Ray, board: FloatArray): Ray {
            val inverse = FloatArray(16)
            android.opengl.Matrix.invertM(inverse, 0, board, 0)
            fun transform(vector: Vec3, w: Float): Vec3 {
                val result = FloatArray(4)
                android.opengl.Matrix.multiplyMV(result, 0, inverse, 0, floatArrayOf(vector.x, vector.y, vector.z, w), 0)
                return Vec3(result[0], result[1], result[2])
            }
            return Ray(transform(ray.origin, 1f), transform(ray.direction, 0f))
        }
    }

    /** Asks for four samples per pixel, and for less on devices that cannot do that. */
    private class SmoothEdges : EGLConfigChooser {
        override fun chooseConfig(egl: EGL10, display: EGLDisplay): EGLConfig =
            listOf(4, 2, 0).firstNotNullOfOrNull { samples -> find(egl, display, samples) }
                ?: error("No suitable graphics configuration")

        private fun find(egl: EGL10, display: EGLDisplay, samples: Int): EGLConfig? {
            val wanted = intArrayOf(
                EGL10.EGL_RED_SIZE, 8, EGL10.EGL_GREEN_SIZE, 8, EGL10.EGL_BLUE_SIZE, 8, EGL10.EGL_DEPTH_SIZE, 24,
                EGL10.EGL_RENDERABLE_TYPE, EGL_OPENGL_ES3_BIT,
                EGL10.EGL_SAMPLE_BUFFERS, if (samples > 0) 1 else 0, EGL10.EGL_SAMPLES, samples,
                EGL10.EGL_NONE,
            )
            val configs = arrayOfNulls<EGLConfig>(1)
            val count = IntArray(1)
            egl.eglChooseConfig(display, wanted, configs, 1, count)
            return if (count[0] > 0) configs[0] else null
        }
    }

    private companion object {
        const val EGL_OPENGL_ES3_BIT = 0x40

        /** The background of the app. */
        val BACKGROUND = Vec3(10 / 255f, 10 / 255f, 12 / 255f)
    }
}
