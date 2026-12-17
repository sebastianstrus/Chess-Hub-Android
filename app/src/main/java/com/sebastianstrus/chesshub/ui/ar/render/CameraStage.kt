package com.sebastianstrus.chesshub.ui.ar.render

import android.annotation.SuppressLint
import android.content.Context
import android.media.Image
import android.opengl.GLES11Ext.GL_TEXTURE_EXTERNAL_OES
import android.opengl.GLES30.*
import android.opengl.Matrix
import android.util.Half
import com.google.ar.core.Anchor
import com.google.ar.core.Config
import com.google.ar.core.Coordinates2d
import com.google.ar.core.Frame
import com.google.ar.core.HitResult
import com.google.ar.core.LightEstimate
import com.google.ar.core.Plane
import com.google.ar.core.Session
import com.google.ar.core.TrackingState
import com.google.ar.core.exceptions.CameraNotAvailableException
import com.sebastianstrus.chesshub.ui.ar.scene.Placement
import com.sebastianstrus.chesshub.ui.ar.scene.Ray
import com.sebastianstrus.chesshub.ui.ar.scene.Vec3
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.atan2

/** The real world, seen through the camera. The player chooses where the board stands. */
internal class CameraStage(
    private val context: Context,
    private val session: Session,
    private val rotation: () -> Int,
    private val listener: Listener,
) : Stage {

    interface Listener {
        /** A table or another level surface has been found. */
        fun onSurfaceFound()
        fun onBoardPlaced()

        /** The device has lost, or found again, where it is. */
        fun onTrackingChanged(isTracking: Boolean)
    }

    override val viewPoint = ViewPoint()
    override lateinit var surroundings: Surroundings
        private set
    override val table = null
    override val isMoving = true

    private lateinit var picture: CameraPicture
    private lateinit var outlines: SurfaceOutlines

    private var frame: Frame? = null
    private var width = 1
    private var height = 1
    private var lastRotation = -1
    private var lightTime = 0L

    private var hasFoundSurface = false
    private var isTracking = false

    /** A fixed point of the real world, and where the board stands in relation to it. */
    private var anchor: Anchor? = null
    private var placement = Placement()
    private var firstYaw = 0f

    /** Where on the board's level it is held, seen from the middle of the board. */
    private var grip: Vec3? = null

    override val lampDirection get() = Stage.LAMP.turned(firstYaw)

    /** The lamp does not change what the camera sees. */
    override val adaptation = 0f

    private val matrix = FloatArray(16)
    override val board: FloatArray?
        get() {
            val anchor = anchor ?: return null
            if (!isTracking || anchor.trackingState == TrackingState.STOPPED) return null
            anchor.pose.toMatrix(matrix, 0)
            return FloatArray(16).also { Matrix.multiplyMM(it, 0, matrix, 0, placement.toMatrix(), 0) }
        }

    override fun create() {
        surroundings = Surroundings().apply { showRoom() }
        lightTime = 0
        picture = CameraPicture(context)
        outlines = SurfaceOutlines(context)
        session.setCameraTextureName(picture.texture)
    }

    override fun resize(width: Int, height: Int) {
        this.width = width
        this.height = height
        viewPoint.resize(width, height)
        lastRotation = -1
    }

    override fun advance(seconds: Float) {
        val rotation = rotation()
        if (rotation != lastRotation) {
            session.setDisplayGeometry(rotation, width, height)
            lastRotation = rotation
        }
        val frame = try {
            session.update()
        } catch (_: CameraNotAvailableException) {
            return
        }
        this.frame = frame

        val camera = frame.camera
        val isTracking = camera.trackingState == TrackingState.TRACKING
        if (isTracking != this.isTracking) {
            this.isTracking = isTracking
            listener.onTrackingChanged(isTracking)
        }
        if (!isTracking) return

        camera.getViewMatrix(viewPoint.view, 0)
        camera.getProjectionMatrix(viewPoint.projection, 0, NEAR, FAR)
        viewPoint.update()
        measureLight(frame.lightEstimate)
        if (!hasFoundSurface && surfaces().isNotEmpty()) {
            hasFoundSurface = true
            listener.onSurfaceFound()
        }
    }

    override fun drawBackground() {
        picture.draw(frame ?: return)
        if (isTracking && anchor == null) outlines.draw(surfaces(), viewPoint)
    }

    /** Level surfaces things can stand on. */
    private fun surfaces(): List<Plane> = session.getAllTrackables(Plane::class.java).filter {
        it.type == Plane.Type.HORIZONTAL_UPWARD_FACING && it.trackingState == TrackingState.TRACKING && it.subsumedBy == null
    }

    // region Placing and moving the board

    override fun tap(x: Float, y: Float): Boolean {
        if (anchor != null) return false
        if (isTracking) findPlace(x, y)?.let(::place)
        return true
    }

    /** The surface below a finger, or, when there is none, the level of the closest one. */
    private fun findPlace(x: Float, y: Float): HitResult? {
        val hits = frame?.hitTest(x, y).orEmpty().filter {
            val plane = it.trackable as? Plane
            plane?.type == Plane.Type.HORIZONTAL_UPWARD_FACING && plane.trackingState == TrackingState.TRACKING
        }
        return hits.firstOrNull { (it.trackable as Plane).isPoseInPolygon(it.hitPose) }
            ?: hits.firstOrNull { it.distance < MAX_DISTANCE }
    }

    private fun place(hit: HitResult) {
        val position = hit.hitPose.extractTranslation()
        // The anchor belongs to the room and not to the surface, which is not followed any longer.
        anchor = session.createAnchor(position)
        // The board turns its near side to the player.
        val toPlayer = viewPoint.eye - Vec3(position.tx(), position.ty(), position.tz())
        firstYaw = atan2(toPlayer.x, toPlayer.z)
        placement = Placement(yaw = firstYaw)
        // From now on looking for more surfaces would only cost energy.
        session.configure(session.config.setPlaneFindingMode(Config.PlaneFindingMode.DISABLED))
        listener.onBoardPlaced()
    }

    override fun startDrag(x: Float, y: Float) {
        grip = levelBelow(x, y)?.let { it - placement.position }
    }

    override fun drag(x: Float, y: Float) {
        val grip = grip ?: return
        levelBelow(x, y)?.let { placement = placement.copy(position = it - grip) }
    }

    /** Where a finger points at on the level of the table, in relation to the anchor. */
    private fun levelBelow(x: Float, y: Float): Vec3? {
        val pose = anchor?.pose?.inverse() ?: return null
        val ray = viewPoint.ray(x, y)
        val local = Ray(
            origin = pose.transformPoint(ray.origin.toArray()).toVec3(),
            direction = pose.rotateVector(ray.direction.toArray()).toVec3(),
        )
        return local.meet(0f)?.takeIf { (it - local.origin).length < MAX_DISTANCE }
    }

    override fun transform(zoom: Float, turn: Float) {
        if (anchor == null) return
        placement = placement.copy(
            yaw = placement.yaw - turn,
            scale = (placement.scale * zoom).coerceIn(MIN_SCALE, MAX_SCALE),
        )
    }

    private fun Vec3.toArray() = floatArrayOf(x, y, z)
    private fun FloatArray.toVec3() = Vec3(this[0], this[1], this[2])

    // endregion

    private fun measureLight(estimate: LightEstimate) {
        if (estimate.state != LightEstimate.State.VALID || estimate.timestamp == lightTime) return
        lightTime = estimate.timestamp
        val images = try {
            estimate.acquireEnvironmentalHdrCubeMap()
        } catch (_: RuntimeException) {
            // Without it the board mirrors the room that is shown by default.
            null
        }
        try {
            surroundings.showMeasured(
                harmonics = estimate.environmentalHdrAmbientSphericalHarmonics,
                direction = estimate.environmentalHdrMainLightDirection.toVec3(),
                color = estimate.environmentalHdrMainLightIntensity.toVec3(),
                faces = images?.map(::readPixels),
                size = images?.firstOrNull()?.width ?: 0,
            )
        } finally {
            images?.forEach(Image::close)
        }
    }

    /** The pixels of an image with four half-precision numbers each. */
    @SuppressLint("HalfFloat") // The numbers are converted, not widened.
    private fun readPixels(image: Image): FloatArray {
        val plane = image.planes[0]
        val shorts = plane.buffer.order(ByteOrder.nativeOrder()).asShortBuffer()
        val rowLength = plane.rowStride / Short.SIZE_BYTES
        val width = image.width * 4
        return FloatArray(width * image.height) { index ->
            Half.toFloat(shorts.get(index / width * rowLength + index % width))
        }
    }

    private companion object {
        const val NEAR = 0.02f
        const val FAR = 50f

        /** Nobody plays on a board that is further away. */
        const val MAX_DISTANCE = 5f
        const val MIN_SCALE = 0.3f
        const val MAX_SCALE = 6f
    }
}

/** Fills the screen with what the camera sees. */
internal class CameraPicture(context: Context) {

    val texture = Textures.create(GL_TEXTURE_EXTERNAL_OES)
    private val shader = Shader.load(context.assets, "camera", "camera")

    private val corners = floats(-1f, -1f, 1f, -1f, -1f, 1f, 1f, 1f)
    private val pictureCorners = floats(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f)
    private var isReady = false

    init {
        glTexParameteri(GL_TEXTURE_EXTERNAL_OES, GL_TEXTURE_MIN_FILTER, GL_LINEAR)
        glTexParameteri(GL_TEXTURE_EXTERNAL_OES, GL_TEXTURE_MAG_FILTER, GL_LINEAR)
    }

    fun draw(frame: Frame) {
        // The first frames arrive before the camera has delivered a picture.
        if (frame.timestamp == 0L) return
        if (!isReady || frame.hasDisplayGeometryChanged()) {
            frame.transformCoordinates2d(
                Coordinates2d.OPENGL_NORMALIZED_DEVICE_COORDINATES, corners,
                Coordinates2d.TEXTURE_NORMALIZED, pictureCorners,
            )
            isReady = true
        }
        draw(pictureCorners)
    }

    /** [pictureCorners] are the places of the picture that belong to the four corners of the screen. */
    fun draw(pictureCorners: FloatBuffer) {
        glDisable(GL_DEPTH_TEST)
        glDepthMask(false)
        shader.use()
        Textures.bind(0, texture, GL_TEXTURE_EXTERNAL_OES)
        shader["picture"] = 0
        glBindBuffer(GL_ARRAY_BUFFER, 0)
        glEnableVertexAttribArray(MeshData.POSITION)
        glEnableVertexAttribArray(MeshData.TEXTURE)
        glVertexAttribPointer(MeshData.POSITION, 2, GL_FLOAT, false, 0, corners.rewind())
        glVertexAttribPointer(MeshData.TEXTURE, 2, GL_FLOAT, false, 0, pictureCorners.rewind())
        glDrawArrays(GL_TRIANGLE_STRIP, 0, 4)
        glDisableVertexAttribArray(MeshData.POSITION)
        glDisableVertexAttribArray(MeshData.TEXTURE)
        glDepthMask(true)
        glEnable(GL_DEPTH_TEST)
    }
}

/** Numbers in the memory the graphics processor can read. */
internal fun floats(vararg values: Float): FloatBuffer =
    ByteBuffer.allocateDirect(values.size * Float.SIZE_BYTES).order(ByteOrder.nativeOrder()).asFloatBuffer()
        .apply { put(values).rewind() }

/** Shows the surfaces the board can be placed on: a hint of glass with a golden edge. */
internal class SurfaceOutlines(context: Context) {

    private val shader = Shader.load(context.assets, "flat", "flat")
    private val model = FloatArray(16)

    fun draw(surfaces: List<Plane>, viewPoint: ViewPoint) {
        for (surface in surfaces) {
            val polygon = surface.polygon ?: continue
            val corners = List(polygon.limit() / 2) { Vec3(polygon.get(2 * it), 0f, polygon.get(2 * it + 1)) }
            surface.centerPose.toMatrix(model, 0)
            draw(corners, model, viewPoint)
        }
    }

    /** [corners] lie on the level of the surface, which [model] puts into the world. */
    fun draw(corners: List<Vec3>, model: FloatArray, viewPoint: ViewPoint) {
        if (corners.size < 3) return
        val lift = Vec3.Up * 0.0008f
        shader.use()
        shader.setMatrix("camera", viewPoint.transform)
        shader.setMatrix("model", model)
        glBindBuffer(GL_ARRAY_BUFFER, 0)
        glEnableVertexAttribArray(MeshData.POSITION)
        blend {
            glDisable(GL_CULL_FACE)
            shader.setColor(Vec3(1f, 1f, 1f), 0.06f)
            drawTriangles(GL_TRIANGLE_FAN, corners)

            shader.setColor(Vec3(0.98f, 0.82f, 0.36f), 0.95f)
            val ribbon = (corners.indices + 0).flatMap { index ->
                listOf(corners[index] + lift, corners[index] + inwards(corners, index) * EDGE + lift)
            }
            drawTriangles(GL_TRIANGLE_STRIP, ribbon)
            glEnable(GL_CULL_FACE)
        }
        glDisableVertexAttribArray(MeshData.POSITION)
    }

    /** The way from a corner to the inner side of an edge that is one metre wide. */
    private fun inwards(corners: List<Vec3>, index: Int): Vec3 {
        val corner = corners[index]
        val arriving = (corner - corners[(index + corners.size - 1) % corners.size]).normalized()
        val leaving = (corners[(index + 1) % corners.size] - corner).normalized()
        val middle = corners.reduce(Vec3::plus) * (1f / corners.size)
        val side = if (leaving.z * (middle.x - corner.x) - leaving.x * (middle.z - corner.z) > 0) 1f else -1f
        val before = Vec3(arriving.z, 0f, -arriving.x) * side
        val after = Vec3(leaving.z, 0f, -leaving.x) * side
        val between = (before + after).normalized()
        return between * (1 / maxOf(between dot after, 0.5f))
    }

    private fun drawTriangles(mode: Int, corners: List<Vec3>) {
        val values = floats(*FloatArray(3 * corners.size) { corners[it / 3].run { if (it % 3 == 0) x else if (it % 3 == 1) y else z } })
        glVertexAttribPointer(MeshData.POSITION, 3, GL_FLOAT, false, 0, values)
        glDrawArrays(mode, 0, corners.size)
    }

    private companion object {
        /** How wide the golden edge is, in metres. */
        const val EDGE = 0.006f
    }
}
