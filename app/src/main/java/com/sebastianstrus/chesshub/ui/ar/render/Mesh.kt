package com.sebastianstrus.chesshub.ui.ar.render

import android.opengl.GLES30.*
import com.sebastianstrus.chesshub.ui.ar.scene.Vec3
import java.nio.Buffer
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** The triangles of a thing, as they are sent to the graphics processor. */
class MeshData(val vertices: ByteBuffer, val attributes: List<Attribute>, val indices: ByteBuffer) {

    /** One property of every vertex: [size] floats, [offset] bytes after the start, every [stride] bytes. */
    class Attribute(val location: Int, val size: Int, val stride: Int, val offset: Int)

    companion object {
        /** Where the shaders expect the properties. */
        const val POSITION = 0
        const val NORMAL = 1
        const val TANGENT = 2
        const val TEXTURE = 3
    }
}

/** Triangles that have been sent to the graphics processor. */
internal class Mesh(data: MeshData) {

    private val vertexArray = IntArray(1)
    private val count = data.indices.limit() / Short.SIZE_BYTES

    init {
        glGenVertexArrays(1, vertexArray, 0)
        glBindVertexArray(vertexArray[0])
        val buffers = IntArray(2)
        glGenBuffers(2, buffers, 0)
        upload(GL_ARRAY_BUFFER, buffers[0], data.vertices)
        upload(GL_ELEMENT_ARRAY_BUFFER, buffers[1], data.indices)
        for (attribute in data.attributes) {
            glEnableVertexAttribArray(attribute.location)
            glVertexAttribPointer(attribute.location, attribute.size, GL_FLOAT, false, attribute.stride, attribute.offset)
        }
        glBindVertexArray(0)
    }

    private fun upload(target: Int, buffer: Int, bytes: Buffer) {
        glBindBuffer(target, buffer)
        glBufferData(target, bytes.limit(), bytes.rewind(), GL_STATIC_DRAW)
    }

    fun draw() {
        glBindVertexArray(vertexArray[0])
        glDrawElements(GL_TRIANGLES, count, GL_UNSIGNED_SHORT, 0)
        glBindVertexArray(0)
    }
}

/** Collects the triangles of simple shapes. */
class MeshBuilder {
    private val vertices = ArrayList<Float>()
    private val indices = ArrayList<Int>()

    fun vertex(position: Vec3, normal: Vec3 = Vec3.Up, u: Float = 0f, v: Float = 0f): Int {
        with(position) { vertices += listOf(x, y, z) }
        with(normal) { vertices += listOf(x, y, z) }
        vertices += listOf(u, v)
        return vertices.size / FLOATS - 1
    }

    /** The corners have to be given counter-clockwise, as seen from outside. */
    fun triangle(a: Int, b: Int, c: Int) {
        indices += listOf(a, b, c)
    }

    fun quad(a: Int, b: Int, c: Int, d: Int) {
        triangle(a, b, c)
        triangle(a, c, d)
    }

    /** A flat rectangle facing up, with the top of its picture pointing away from White. */
    fun tile(
        center: Vec3,
        width: Float,
        depth: Float,
        picture: FloatArray = floatArrayOf(0f, 0f, 1f, 1f),
        turned: Boolean = false,
    ) {
        val (left, top, right, bottom) = picture
        val side = if (turned) -1 else 1
        fun corner(x: Float, z: Float, u: Float, v: Float) =
            vertex(center + Vec3(x * width / 2 * side, 0f, z * depth / 2 * side), Vec3.Up, u, v)
        quad(corner(-1f, 1f, left, bottom), corner(1f, 1f, right, bottom), corner(1f, -1f, right, top), corner(-1f, -1f, left, top))
    }

    fun build(): MeshData {
        val vertexBytes = direct(vertices.size * Float.SIZE_BYTES)
        vertexBytes.asFloatBuffer().put(vertices.toFloatArray())
        val indexBytes = direct(indices.size * Short.SIZE_BYTES)
        indexBytes.asShortBuffer().put(ShortArray(indices.size) { indices[it].toShort() })
        val stride = FLOATS * Float.SIZE_BYTES
        return MeshData(
            vertexBytes,
            listOf(
                MeshData.Attribute(MeshData.POSITION, 3, stride, 0),
                MeshData.Attribute(MeshData.NORMAL, 3, stride, 3 * Float.SIZE_BYTES),
                MeshData.Attribute(MeshData.TEXTURE, 2, stride, 6 * Float.SIZE_BYTES),
            ),
            indexBytes,
        )
    }

    private fun direct(bytes: Int) = ByteBuffer.allocateDirect(bytes).order(ByteOrder.nativeOrder())

    private companion object {
        /** Position, normal and texture coordinates of one vertex. */
        const val FLOATS = 8
    }
}
