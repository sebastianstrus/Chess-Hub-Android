package com.sebastianstrus.chesshub.ui.ar.render

import android.opengl.Matrix
import com.sebastianstrus.chesshub.ui.ar.scene.OrbitCamera
import com.sebastianstrus.chesshub.ui.ar.scene.Vec3
import kotlin.math.PI

/**
 * The place where the board stands and the eye that looks at it. All functions are called on the
 * thread that draws; positions on the screen are in pixels.
 */
internal interface Stage {
    val viewPoint: ViewPoint
    val surroundings: Surroundings

    /** Turns the coordinates of the board into those of the world. Null while there is no board to see. */
    val board: FloatArray?

    /** The colour of the table below the board; null when a real one can be seen. */
    val table: Vec3?

    /** Where the light of the lamp above the board goes. */
    val lampDirection: Vec3

    /** How much darker the surroundings seem to be when the lamp is on, because the eye gets used to its light. */
    val adaptation: Float

    /** True when the next frame will look different, even if nothing happens on the board. */
    val isMoving: Boolean

    /** Called with a new graphics context, before anything else. */
    fun create()
    fun resize(width: Int, height: Int)

    /** Moves on by some [seconds] and gets ready for the next frame. */
    fun advance(seconds: Float)
    fun drawBackground()

    /** Returns true when the tap was meant for the stage and not for the board. */
    fun tap(x: Float, y: Float): Boolean
    fun startDrag(x: Float, y: Float)
    fun drag(x: Float, y: Float)

    /** Two fingers have moved apart by the factor [zoom] and turned clockwise by [turn]. */
    fun transform(zoom: Float, turn: Float)

    companion object {
        /** Comes from the right of somebody who sits in front of the board, 60 degrees above the table. */
        val LAMP = Vec3(-0.5f, -0.866f, 0f)
    }
}

/** A table in a quiet room, for devices that cannot show the board in the real world. */
internal class RoomStage : Stage {

    private val camera = OrbitCamera()
    override val viewPoint = ViewPoint()
    override lateinit var surroundings: Surroundings
        private set

    override val board = FloatArray(16).also { Matrix.setIdentityM(it, 0) }
    override val table = linear(0.24f, 0.20f, 0.19f)
    override val lampDirection = Stage.LAMP
    override val adaptation = 0.35f
    override val isMoving get() = camera.isMoving

    private var dragX = 0f
    private var dragY = 0f
    private var width = 1

    override fun create() {
        surroundings = Surroundings().apply { showRoom() }
    }

    override fun resize(width: Int, height: Int) {
        this.width = minOf(width, height)
        viewPoint.resize(width, height)
        Matrix.perspectiveM(viewPoint.projection, 0, OrbitCamera.FIELD_OF_VIEW, viewPoint.aspect, 0.05f, 10f)
    }

    override fun advance(seconds: Float) {
        camera.advance(seconds)
        val eye = camera.eye(viewPoint.aspect)
        val target = OrbitCamera.TARGET
        Matrix.setLookAtM(viewPoint.view, 0, eye.x, eye.y, eye.z, target.x, target.y, target.z, 0f, 1f, 0f)
        viewPoint.update()
    }

    override fun drawBackground() = Unit

    override fun tap(x: Float, y: Float) = false

    override fun startDrag(x: Float, y: Float) {
        dragX = x
        dragY = y
    }

    override fun drag(x: Float, y: Float) {
        val perPixel = PI.toFloat() / width
        camera.turn(yaw = (dragX - x) * perPixel, pitch = (y - dragY) * perPixel)
        startDrag(x, y)
    }

    override fun transform(zoom: Float, turn: Float) {
        camera.zoomBy(zoom)
        camera.turn(yaw = turn)
    }
}
