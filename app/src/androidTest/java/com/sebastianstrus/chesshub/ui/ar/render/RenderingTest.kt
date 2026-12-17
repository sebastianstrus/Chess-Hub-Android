package com.sebastianstrus.chesshub.ui.ar.render

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.SurfaceTexture
import android.opengl.GLES30.*
import android.opengl.Matrix
import android.view.Surface
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.sebastianstrus.chesshub.chess.PieceColor
import com.sebastianstrus.chesshub.chess.Position
import com.sebastianstrus.chesshub.chess.Square
import com.sebastianstrus.chesshub.data.settings.BoardTheme
import com.sebastianstrus.chesshub.game.BoardPiece
import com.sebastianstrus.chesshub.ui.ar.scene.BoardHit
import com.sebastianstrus.chesshub.ui.ar.scene.BoardScene
import com.sebastianstrus.chesshub.ui.ar.scene.BoardSize
import com.sebastianstrus.chesshub.ui.ar.scene.BoardSnapshot
import com.sebastianstrus.chesshub.ui.ar.scene.Vec3
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.math.abs

/** Draws the 3D board on a real graphics processor. */
@RunWith(AndroidJUnit4::class)
class RenderingTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val graphics = OffscreenGraphics(600, 800)

    @After
    fun close() {
        assertEquals("OpenGL reports an error", GL_NO_ERROR, glGetError())
        graphics.close()
    }

    private fun snapshot(fen: String, isFlat: Boolean, isLampOn: Boolean) = BoardSnapshot(
        boardId = 1,
        puzzleId = "test",
        playerColor = PieceColor.WHITE,
        pieces = Position.fromFen(fen)!!.pieces.mapIndexed { index, (square, piece) -> BoardPiece(index, piece, square) },
        theme = THEME,
        isFlat = isFlat,
        isLampOn = isLampOn,
    )

    /** The room, after the camera has found its place. */
    private fun room() = RoomStage().apply {
        create()
        resize(graphics.width, graphics.height)
        while (isMoving) advance(0.05f)
    }

    /** Where a point of the board is seen on the screen. */
    private fun Stage.find(point: Vec3): Pair<Int, Int> {
        val clip = FloatArray(4)
        Matrix.multiplyMV(clip, 0, viewPoint.transform, 0, floatArrayOf(point.x, point.y, point.z, 1f), 0)
        return Pair(
            ((clip[0] / clip[3] + 1) / 2 * graphics.width).toInt(),
            ((1 - clip[1] / clip[3]) / 2 * graphics.height).toInt(),
        )
    }

    private fun drawBoard(snapshot: BoardSnapshot): Pair<RoomStage, BoardScene> {
        val stage = room()
        val painter = BoardPainter(context).apply { use(PieceModels.read(context.assets)) }
        val scene = BoardScene().apply { show(snapshot, 0.0) }
        painter.prepare(scene, LATER, stage, stage.board)
        graphics.clear()
        painter.draw(scene, LATER, stage, snapshot.theme, snapshot.pieceSet, snapshot.playerColor)
        return stage to scene
    }

    private fun assertColor(expected: Long, actual: Int, tolerance: Int) {
        val difference = listOf(16, 8, 0).maxOf { abs((expected shr it and 0xFF).toInt() - (actual shr it and 0xFF)) }
        assertTrue("Expected %06X but was %06X".format(expected and 0xFFFFFF, actual and 0xFFFFFF), difference <= tolerance)
    }

    @Test
    fun squaresHaveTheColorsOfTheTheme() {
        val (stage, _) = drawBoard(snapshot("8/8/8/8/8/8/8/K6k w - - 0 1", isFlat = false, isLampOn = false))
        for (name in listOf("d4", "e4", "b7", "g2")) {
            val square = Square.parse(name)!!
            val (x, y) = stage.find(BoardSize.center(square, BoardSize.SURFACE))
            assertColor(if (square.isLight) THEME.lightSquare else THEME.darkSquare, graphics.colorAt(x, y), tolerance = 30)
        }
    }

    @Test
    fun piecesCoverTheirSquares() {
        for (isFlat in listOf(false, true)) {
            val (stage, _) = drawBoard(snapshot("7k/8/8/8/3q4/8/8/K7 w - - 0 1", isFlat, isLampOn = true))
            val (x, y) = stage.find(BoardSize.center(Square.parse("d4")!!, BoardSize.SURFACE + 0.002f))
            val color = graphics.colorAt(x, y)
            assertTrue("flat: $isFlat, color: %06X".format(color and 0xFFFFFF), Color.luminance(color) < 0.12f)
        }
    }

    @Test
    fun touchedSquaresAreFound() {
        val (stage, scene) = drawBoard(snapshot("8/8/8/8/8/8/8/K6k w - - 0 1", isFlat = false, isLampOn = false))
        // The kings hide the squares right behind them.
        for (square in Square.all.filter { it.rank >= 3 }) {
            val (x, y) = stage.find(BoardSize.center(square, BoardSize.SURFACE))
            assertEquals(BoardHit.OnSquare(square), scene.hit(stage.viewPoint.ray(x.toFloat(), y.toFloat()), LATER))
        }
    }

    @Test
    fun cameraPictureFillsTheScreen() {
        val picture = CameraPicture(context)
        val source = SurfaceTexture(picture.texture).apply { setDefaultBufferSize(64, 64) }
        val surface = Surface(source)
        val canvas: Canvas = surface.lockCanvas(null)
        canvas.drawColor(Color.rgb(200, 40, 90))
        surface.unlockCanvasAndPost(canvas)
        source.updateTexImage()

        graphics.clear()
        picture.draw(floats(0f, 1f, 1f, 1f, 0f, 0f, 1f, 0f))
        for ((x, y) in listOf(2 to 2, 597 to 2, 300 to 400, 2 to 797, 597 to 797)) {
            assertColor(0xFFC8285A, graphics.colorAt(x, y), tolerance = 6)
        }
        surface.release()
        source.release()
    }

    @Test
    fun surfacesHaveAGoldenEdge() {
        val stage = room()
        val model = FloatArray(16).also { Matrix.setIdentityM(it, 0) }
        val corners = listOf(Vec3(-.15f, 0f, -.1f), Vec3(-.15f, 0f, .1f), Vec3(.15f, 0f, .1f), Vec3(.15f, 0f, -.1f))
        // Both directions of rotation have to be visible.
        for (polygon in listOf(corners, corners.reversed())) {
            graphics.clear()
            SurfaceOutlines(context).draw(polygon, model, stage.viewPoint)
            val (x, y) = stage.find(Vec3(0f, 0.0008f, .097f))
            assertColor(0xFFF0C859, graphics.colorAt(x, y), tolerance = 14)
            val (middleX, middleY) = stage.find(Vec3.Zero)
            assertTrue(Color.red(graphics.colorAt(middleX, middleY)) in 8..40)
        }
    }

    private companion object {
        /** When all animations are over, in seconds. */
        const val LATER = 5.0
        val THEME = BoardTheme.WOOD
    }
}
