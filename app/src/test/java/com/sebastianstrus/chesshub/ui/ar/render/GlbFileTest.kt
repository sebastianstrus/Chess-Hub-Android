package com.sebastianstrus.chesshub.ui.ar.render

import com.sebastianstrus.chesshub.chess.PieceKind
import com.sebastianstrus.chesshub.ui.ar.scene.BoardSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class GlbFileTest {

    private fun model(kind: PieceKind) = GlbFile.read(File("src/main/assets/models/${kind.name.lowercase()}.glb").readBytes())

    /** The indices lie behind the vertices, in the same memory. */
    private val MeshData.vertexCount: Int
        get() = (vertices.limit() - indices.limit()) / attributes.sumOf { it.size * Float.SIZE_BYTES }

    @Test
    fun `every piece has everything the shaders need`() {
        for (kind in PieceKind.entries) {
            val sizes = model(kind).attributes.associate { it.location to it.size }
            val expected = mapOf(MeshData.POSITION to 3, MeshData.NORMAL to 3, MeshData.TANGENT to 4, MeshData.TEXTURE to 2)
            assertEquals(kind.name, expected, sizes)
        }
    }

    @Test
    fun `every triangle uses vertices that exist`() {
        for (kind in PieceKind.entries) {
            val model = model(kind)
            val indices = model.indices.asShortBuffer()
            assertEquals(0, indices.limit() % 3)
            for (index in 0 until indices.limit()) assertTrue(kind.name, (indices.get(index).toInt() and 0xFFFF) < model.vertexCount)
        }
    }

    @Test
    fun `the pieces stand on the ground and are as tall as touches expect`() {
        for (kind in PieceKind.entries) {
            val model = model(kind)
            val position = model.attributes.single { it.location == MeshData.POSITION }
            val stride = if (position.stride > 0) position.stride else position.size * Float.SIZE_BYTES
            val heights = List(model.vertexCount) { model.vertices.getFloat(position.offset + it * stride + Float.SIZE_BYTES) }
            assertEquals(kind.name, 0f, heights.min(), 0.001f)
            assertEquals(kind.name, BoardSize.pieceHeight(kind) / BoardSize.PIECE_SCALE, heights.max(), 0.003f)
        }
    }
}
