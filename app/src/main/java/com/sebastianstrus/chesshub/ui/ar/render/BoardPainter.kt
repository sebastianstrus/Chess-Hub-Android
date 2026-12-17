package com.sebastianstrus.chesshub.ui.ar.render

import android.content.Context
import android.graphics.Canvas
import android.opengl.GLES30.*
import android.opengl.Matrix
import androidx.core.graphics.createBitmap
import com.sebastianstrus.chesshub.chess.Piece
import com.sebastianstrus.chesshub.chess.PieceColor
import com.sebastianstrus.chesshub.chess.PieceKind
import com.sebastianstrus.chesshub.chess.Square
import com.sebastianstrus.chesshub.data.settings.BoardTheme
import com.sebastianstrus.chesshub.data.settings.PieceSet
import com.sebastianstrus.chesshub.ui.ar.scene.BoardScene
import com.sebastianstrus.chesshub.ui.ar.scene.BoardSize
import com.sebastianstrus.chesshub.ui.ar.scene.GuideLine
import com.sebastianstrus.chesshub.ui.ar.scene.Placement
import com.sebastianstrus.chesshub.ui.ar.scene.SquareTint
import com.sebastianstrus.chesshub.ui.ar.scene.Vec3
import com.sebastianstrus.chesshub.ui.ar.scene.VisiblePiece
import com.sebastianstrus.chesshub.ui.ar.scene.mix
import com.sebastianstrus.chesshub.ui.board.drawable
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.hypot
import kotlin.math.pow

/** Draws the board with everything that stands and lies on it. */
internal class BoardPainter(private val context: Context) {

    private val pieceShader = shader("lit", "MODEL")
    private val squareShader = shader("lit", "SQUARES")
    private val pictureShader = shader("lit", "PICTURE")
    private val plainShader = shader("lit")
    private val tableShader = shader("lit", "TABLE")
    private val flatShader = shader("flat")
    private val glowShader = shader("flat", "GLOW")
    private val contactShader = shader("flat", "CONTACT")
    private val depthShader = shader("depth")

    private val coordinateAtlas = CoordinateAtlas(context)
    private val coordinateImage = Textures.upload(coordinateAtlas.draw())

    private val tile = Mesh(Shapes.tile())
    private val base = Mesh(Shapes.base())
    private val squares = Mesh(Shapes.squares())
    private val coordinates = Mesh(Shapes.coordinates(coordinateAtlas))
    private val dot = Mesh(Shapes.ring(0f, BoardSize.SQUARE * 0.15f))
    private val ring = Mesh(Shapes.ring(BoardSize.SQUARE * 0.37f, BoardSize.SQUARE * 0.46f))
    private val pipe = Mesh(Shapes.pipe())

    private val shadows = ShadowMap()

    private class Surface(val color: Int, val roughness: Int, val normals: Int)

    /** Empty until the models have been read. */
    private var shapes = emptyMap<PieceKind, Mesh>()
    private var surfaces = emptyMap<PieceColor, Surface>()

    private var flatSet: PieceSet? = null
    private val flatPieces = HashMap<Piece, Int>()

    private val squareColors = FloatArray(3 * 64)

    /** Board coordinates to the world, including the turn that puts Black at the near side. */
    private val board = FloatArray(16)

    private fun shader(name: String, vararg features: String) = Shader.load(context.assets, name, name, *features)

    fun use(models: PieceModels) {
        shapes = models.shapes.mapValues { (_, data) -> Mesh(data) }
        surfaces = models.surfaces.mapValues { (_, images) ->
            Surface(
                color = Textures.upload(images.color, isColor = true),
                roughness = Textures.upload(images.roughness),
                normals = Textures.upload(images.normals),
            )
        }
    }

    /** Has to be called before [draw], while nothing has been drawn into the frame yet. */
    fun prepare(scene: BoardScene, now: Double, stage: Stage, position: FloatArray) {
        Matrix.multiplyMM(board, 0, position, 0, Placement(yaw = scene.yaw(now)).toMatrix(), 0)
        if (scene.lamp(now) == 0f) return

        val scale = hypot(board[0], board[2])
        shadows.aim(center = world(Vec3(0f, 0.03f, 0f)), radius = 0.29f * scale, direction = stage.lampDirection)
        shadows.draw {
            depthShader.use()
            depthShader.setMatrix("camera", shadows.view)
            place(depthShader, Vec3.Zero)
            base.draw()
            if (!scene.isFlat(now)) {
                for (piece in scene.pieces(now) + scene.promotionChoices(now)) {
                    place(depthShader, piece)
                    shapes[piece.piece.kind]?.draw()
                }
            }
        }
    }

    fun draw(scene: BoardScene, now: Double, stage: Stage, theme: BoardTheme, pieceSet: PieceSet, playerColor: PieceColor) {
        val isFlat = scene.isFlat(now)
        val pieces = scene.pieces(now)
        val choices = scene.promotionChoices(now)
        val lamp = scene.lamp(now)

        stage.table?.let { drawTable(it, stage, lamp) }
        drawContactShadow(stage)

        light(plainShader, stage, lamp)
        place(plainShader, Vec3.Zero)
        plainShader["color"] = FRAME
        plainShader["roughness"] = 0.6f
        base.draw()

        light(squareShader, stage, lamp)
        place(squareShader, Vec3.Zero)
        squareShader["roughness"] = 0.5f
        fillSquareColors(scene, now, theme)
        squareShader.setVectors("colors", squareColors)
        squares.draw()

        blend {
            light(pictureShader, stage, lamp)
            place(pictureShader, Vec3.Zero)
            pictureShader["color"] = COORDINATES
            pictureShader["roughness"] = 0.5f
            Textures.bind(0, coordinateImage)
            coordinates.draw()

            if (!isFlat) pieces.forEach { drawFoot(it, stage) }
            drawGlows(scene, now, stage)
        }

        light(plainShader, stage, lamp)
        plainShader["color"] = TARGET
        plainShader["roughness"] = 0.4f
        for ((square, isCapture) in scene.targets(now)) {
            place(plainShader, BoardSize.center(square, BoardSize.SURFACE + 0.0005f))
            (if (isCapture) ring else dot).draw()
        }

        if (isFlat) {
            blend { drawFlat(pieces, stage, lamp, pieceSet, playerColor) }
        } else {
            drawModels(pieces + choices, stage, lamp)
        }
        drawGuideLines(scene.guideLines(now), stage)
        if (isFlat) blend { drawFlat(choices, stage, lamp, pieceSet, playerColor) }
    }

    // region Pieces

    private fun drawModels(pieces: List<VisiblePiece>, stage: Stage, lamp: Float) {
        if (shapes.isEmpty()) return
        light(pieceShader, stage, lamp)
        pieceShader["colorMap"] = 0
        pieceShader["roughnessMap"] = 1
        pieceShader["normalMap"] = 2
        for ((color, group) in pieces.groupBy { it.piece.color }) {
            val surface = surfaces.getValue(color)
            Textures.bind(0, surface.color)
            Textures.bind(1, surface.roughness)
            Textures.bind(2, surface.normals)
            for (piece in group) {
                place(pieceShader, piece)
                shapes.getValue(piece.piece.kind).draw()
            }
        }
    }

    /** The pieces of the 2D board as pictures lying on the squares, readable for the player. */
    private fun drawFlat(
        pieces: List<VisiblePiece>,
        stage: Stage,
        lamp: Float,
        set: PieceSet,
        playerColor: PieceColor,
    ) {
        if (pieces.isEmpty()) return
        light(pictureShader, stage, lamp)
        pictureShader["color"] = Vec3(1f, 1f, 1f)
        pictureShader["roughness"] = 0.6f
        pictureShader["colorMap"] = 0
        glDisable(GL_CULL_FACE)
        for (piece in pieces) {
            Textures.bind(0, flatPiece(piece.piece, set))
            place(
                pictureShader,
                piece.position + Vec3.Up * 0.0012f,
                yaw = if (playerColor == PieceColor.WHITE) 0f else PI.toFloat(),
                scale = piece.scale * BoardSize.SQUARE * 0.98f,
            )
            tile.draw()
        }
        glEnable(GL_CULL_FACE)
    }

    private fun flatPiece(piece: Piece, set: PieceSet): Int {
        if (set != flatSet) {
            glDeleteTextures(flatPieces.size, flatPieces.values.toIntArray(), 0)
            flatPieces.clear()
            flatSet = set
        }
        return flatPieces.getOrPut(piece) {
            val image = createBitmap(FLAT_PIECE_PIXELS, FLAT_PIECE_PIXELS)
            context.getDrawable(set.drawable(piece))!!.run {
                setBounds(0, 0, image.width, image.height)
                draw(Canvas(image))
            }
            Textures.upload(image).also { image.recycle() }
        }
    }

    // endregion

    // region Shadows and marks on the board

    /** A table that disappears in the dark, for a board that does not lie on a real one. */
    private fun drawTable(color: Vec3, stage: Stage, lamp: Float) = blend {
        light(tableShader, stage, lamp)
        tableShader["color"] = color
        tableShader["roughness"] = 0.5f
        place(tableShader, Vec3.Zero, scale = TABLE_WIDTH)
        tile.draw()
    }

    /** The soft shadow the whole board leaves on the table, whatever the light is like. */
    private fun drawContactShadow(stage: Stage) = blend {
        val reach = 0.07f
        val size = BoardSize.OUTER + 2 * reach
        contactShader.use()
        contactShader.setMatrix("camera", stage.viewPoint.transform)
        place(contactShader, Vec3(0f, 0.0003f, 0f), scale = size)
        contactShader.setColor(Vec3.Zero, 0.6f)
        contactShader["halfWidth"] = (BoardSize.OUTER / 2 - 0.004f) / size
        contactShader["softness"] = reach / size
        tile.draw()
    }

    /** The same below a single piece. It gets weaker while a knight is in the air. */
    private fun drawFoot(piece: VisiblePiece, stage: Stage) {
        val height = piece.position.y - BoardSize.SURFACE
        val strength = 0.5f * piece.scale * (1 - height / 0.08f).coerceIn(0f, 1f)
        glowShader.use()
        glowShader.setMatrix("camera", stage.viewPoint.transform)
        glowShader.setColor(Vec3.Zero, strength)
        place(
            glowShader,
            Vec3(piece.position.x, BoardSize.SURFACE + 0.0002f, piece.position.z),
            scale = piece.scale * footWidth(piece.piece.kind) * 1.6f,
        )
        tile.draw()
    }

    private fun drawGlows(scene: BoardScene, now: Double, stage: Stage) {
        glowShader.use()
        glowShader.setMatrix("camera", stage.viewPoint.transform)
        glowShader.setColor(Vec3(1f, 0.15f, 0.15f), 1f)
        for ((square, size) in scene.glows(now)) {
            place(glowShader, BoardSize.center(square, BoardSize.SURFACE + 0.0003f), scale = size * BoardSize.SQUARE * 2.2f)
            tile.draw()
        }
    }

    private fun drawGuideLines(lines: List<GuideLine>, stage: Stage) {
        if (lines.isEmpty()) return
        flatShader.use()
        flatShader.setMatrix("camera", stage.viewPoint.transform)
        flatShader.setColor(Vec3(1f, 0.83f, 0.20f), 1f)
        val local = FloatArray(16)
        val model = FloatArray(16)
        for (line in lines) {
            val way = line.to - line.from
            if (way.length < 1e-4f) continue
            val direction = way.normalized()
            Matrix.setIdentityM(local, 0)
            Matrix.translateM(local, 0, line.from.x, line.from.y, line.from.z)
            if (hypot(direction.x, direction.z) > 1e-4f) {
                val angle = acos(direction.y) * 180 / PI.toFloat()
                Matrix.rotateM(local, 0, angle, direction.z, 0f, -direction.x)
            }
            Matrix.scaleM(local, 0, LINE_RADIUS, way.length, LINE_RADIUS)
            Matrix.multiplyMM(model, 0, board, 0, local, 0)
            flatShader.setMatrix("model", model)
            pipe.draw()
        }
    }

    private fun fillSquareColors(scene: BoardScene, now: Double, theme: BoardTheme) {
        val light = linear(theme.lightSquare)
        val dark = linear(theme.darkSquare)
        for (square in Square.all) {
            val plain = if (square.isLight) light else dark
            val color = when (val tint = scene.tint(square, now)) {
                SquareTint.Plain -> plain
                SquareTint.Selected -> if (square.isLight) SELECTED_LIGHT else SELECTED_DARK
                SquareTint.LastMove -> if (square.isLight) LAST_MOVE_LIGHT else LAST_MOVE_DARK
                is SquareTint.Hint -> mix(plain, if (square.isLight) HINT_LIGHT else HINT_DARK, tint.strength)
            }
            squareColors[3 * square.index] = color.x
            squareColors[3 * square.index + 1] = color.y
            squareColors[3 * square.index + 2] = color.z
        }
    }

    // endregion

    // region Helpers

    private fun world(position: Vec3) = Vec3(
        board[0] * position.x + board[4] * position.y + board[8] * position.z + board[12],
        board[1] * position.x + board[5] * position.y + board[9] * position.z + board[13],
        board[2] * position.x + board[6] * position.y + board[10] * position.z + board[14],
    )

    private fun place(shader: Shader, position: Vec3, yaw: Float = 0f, scale: Float = 1f) {
        val model = FloatArray(16)
        Matrix.multiplyMM(model, 0, board, 0, Placement(position, yaw, scale).toMatrix(), 0)
        shader.setMatrix("model", model)
    }

    /** White looks at the eighth rank and Black at the first. */
    private fun place(shader: Shader, piece: VisiblePiece) = place(
        shader,
        piece.position,
        yaw = if (piece.piece.color == PieceColor.WHITE) PI.toFloat() else 0f,
        scale = piece.scale * BoardSize.PIECE_SCALE,
    )

    /** Takes [shader] and tells it everything about the camera and the light. */
    private fun light(shader: Shader, stage: Stage, lamp: Float) {
        val surroundings = stage.surroundings
        shader.use()
        shader.setMatrix("camera", stage.viewPoint.transform)
        shader["eye"] = stage.viewPoint.eye

        shader.setVectors("ambient", surroundings.ambient)
        shader["sunDirection"] = surroundings.sunDirection
        shader["sunColor"] = surroundings.sunColor
        shader["exposure"] = surroundings.exposure * (1 - stage.adaptation * lamp)
        shader["reflections"] = 3
        shader["reflectionLevels"] = surroundings.reflections.levels.toFloat()
        Textures.bind(3, surroundings.reflections.texture, GL_TEXTURE_CUBE_MAP)

        shader["lampDirection"] = stage.lampDirection
        shader["lampColor"] = LAMP_LIGHT * lamp
        shader["bulbPosition"] = world(Vec3(0f, BULB_HEIGHT, 0f))
        shader["bulbHeight"] = BULB_HEIGHT * hypot(board[0], board[2])
        shader["bulbColor"] = BULB_LIGHT * lamp
        shader.setMatrix("lamp", shadows.lookup)
        shader["shadows"] = 4
        Textures.bind(4, shadows.texture)
        glActiveTexture(GL_TEXTURE0)
    }

    // endregion

    private companion object {
        const val FLAT_PIECE_PIXELS = 384
        const val LINE_RADIUS = 0.0009f
        const val TABLE_WIDTH = 2.4f

        /** Above the middle of the board. */
        const val BULB_HEIGHT = 0.5f

        val LAMP_LIGHT = Vec3(0.62f, 0.60f, 0.565f)
        val BULB_LIGHT = Vec3(0.14f, 0.133f, 0.12f)

        val FRAME = linear(0.08f, 0.06f, 0.05f)
        val COORDINATES = linear(0.94f, 0.86f, 0.62f)
        val TARGET = linear(0.87f, 0.72f, 0.30f)

        val SELECTED_LIGHT = linear(0.965f, 0.965f, 0.412f)
        val SELECTED_DARK = linear(0.733f, 0.800f, 0.267f)
        val LAST_MOVE_LIGHT = linear(0.804f, 0.820f, 0.431f)
        val LAST_MOVE_DARK = linear(0.667f, 0.667f, 0.267f)
        val HINT_LIGHT = linear(0.98f, 0.82f, 0.36f)
        val HINT_DARK = linear(0.78f, 0.60f, 0.20f)

        fun footWidth(kind: PieceKind): Float = BoardSize.PIECE_SCALE * when (kind) {
            PieceKind.PAWN -> 0.029f
            PieceKind.BISHOP -> 0.032f
            PieceKind.ROOK -> 0.037f
            PieceKind.KNIGHT, PieceKind.QUEEN, PieceKind.KING -> 0.041f
        }
    }
}

/** Screen colours are stored with a curve that has to be undone before light can be calculated. */
internal fun linear(red: Float, green: Float, blue: Float) = Vec3(red.pow(2.2f), green.pow(2.2f), blue.pow(2.2f))

/** A colour written as 0xAARRGGBB. */
internal fun linear(color: Long): Vec3 {
    fun channel(shift: Int) = (color shr shift and 0xFF) / 255f
    return linear(channel(16), channel(8), channel(0))
}

internal inline fun blend(content: () -> Unit) {
    glEnable(GL_BLEND)
    glDepthMask(false)
    content()
    glDepthMask(true)
    glDisable(GL_BLEND)
}
