package com.sebastianstrus.chesshub.ui.ar.render

import com.sebastianstrus.chesshub.chess.Square
import com.sebastianstrus.chesshub.ui.ar.scene.BoardSize
import com.sebastianstrus.chesshub.ui.ar.scene.Vec3
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** The parts of the board that are simple enough to be calculated. */
internal object Shapes {

    /** A square that is one metre wide. */
    fun tile(): MeshData = MeshBuilder().apply { tile(Vec3.Zero, 1f, 1f) }.build()

    /** All 64 squares; the first texture coordinate tells which one it is. */
    fun squares(): MeshData = MeshBuilder().apply {
        for (square in Square.all) {
            val index = square.index.toFloat()
            val size = BoardSize.SQUARE * 0.98f
            tile(BoardSize.center(square), size, size, floatArrayOf(index, 0f, index, 0f))
        }
    }.build()

    /** The wooden base, with edges that catch the light. */
    fun base(): MeshData = MeshBuilder().apply {
        val half = BoardSize.OUTER / 2
        val bevel = 0.0012f
        val top = BoardSize.THICKNESS
        // The same side four times, every time turned by a quarter.
        for (quarter in 0..3) {
            fun wall(normal: Vec3, low: Vec3, high: Vec3) {
                val angle = quarter * PI.toFloat() / 2
                fun at(corner: Vec3) = vertex(corner.turned(angle), normal.turned(angle))
                quad(
                    at(Vec3(-low.x, low.y, low.z)), at(Vec3(low.x, low.y, low.z)),
                    at(Vec3(high.x, high.y, high.z)), at(Vec3(-high.x, high.y, high.z)),
                )
            }
            wall(Vec3(0f, 0f, 1f), Vec3(half, 0f, half), Vec3(half, top - bevel, half))
            wall(Vec3(0f, 0.707f, 0.707f), Vec3(half, top - bevel, half), Vec3(half - bevel, top, half - bevel))
        }
        tile(Vec3(0f, top, 0f), 2 * (half - bevel), 2 * (half - bevel))
    }.build()

    /** A flat ring; with an [inner] radius of 0 it is a disc. */
    fun ring(inner: Float, outer: Float): MeshData = MeshBuilder().apply {
        val corners = List(SEGMENTS) { index ->
            val direction = around(index)
            vertex(direction * inner) to vertex(direction * outer)
        }
        corners.forEachIndexed { index, (insideStart, outsideStart) ->
            val (insideEnd, outsideEnd) = corners[(index + 1) % SEGMENTS]
            quad(insideStart, outsideStart, outsideEnd, insideEnd)
        }
    }.build()

    /** An upright pipe with a radius and a height of one metre, standing on the origin. */
    fun pipe(): MeshData = MeshBuilder().apply {
        val corners = List(SEGMENTS) { index ->
            val direction = around(index)
            vertex(direction, direction) to vertex(direction + Vec3.Up, direction)
        }
        corners.forEachIndexed { index, (bottomStart, topStart) ->
            val (bottomEnd, topEnd) = corners[(index + 1) % SEGMENTS]
            quad(bottomStart, bottomEnd, topEnd, topStart)
        }
    }.build()

    /** The letters and numbers on the frame, readable from both sides of the board. */
    fun coordinates(atlas: CoordinateAtlas): MeshData = MeshBuilder().apply {
        val edge = BoardSize.FIELD / 2 + 0.0075f
        val height = BoardSize.THICKNESS + 0.0004f
        for (index in 0..7) {
            val along = (index - 3.5f) * BoardSize.SQUARE
            val file = atlas.file(index)
            val rank = atlas.rank(index)
            val size = atlas.tileSize
            tile(Vec3(along, height, edge), size, size, file)
            tile(Vec3(along, height, -edge), size, size, file, turned = true)
            tile(Vec3(-edge, height, -along), size, size, rank)
            tile(Vec3(edge, height, -along), size, size, rank, turned = true)
        }
    }.build()

    private const val SEGMENTS = 48

    private fun around(index: Int): Vec3 {
        val angle = index * 2 * PI.toFloat() / SEGMENTS
        return Vec3(cos(angle), 0f, -sin(angle))
    }
}
