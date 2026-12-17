package com.sebastianstrus.chesshub.ui.ar.scene

import com.sebastianstrus.chesshub.chess.Square
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.math.PI

class GeometryTest {

    private fun assertClose(expected: Vec3, actual: Vec3) = assertEquals("$expected != $actual", 0f, (expected - actual).length, 1e-5f)

    private fun FloatArray.transform(p: Vec3) = Vec3(
        this[0] * p.x + this[4] * p.y + this[8] * p.z + this[12],
        this[1] * p.x + this[5] * p.y + this[9] * p.z + this[13],
        this[2] * p.x + this[6] * p.y + this[10] * p.z + this[14],
    )

    @Test
    fun `turning goes counter-clockwise when seen from above`() {
        assertClose(Vec3(1f, 0f, 0f), Vec3(0f, 0f, 1f).turned(PI.toFloat() / 2))
        assertClose(Vec3(0f, 0f, -1f), Vec3(1f, 0f, 0f).turned(PI.toFloat() / 2))
    }

    @Test
    fun `a placement and its matrix agree`() {
        val placement = Placement(Vec3(0.3f, -0.2f, 0.7f), yaw = 0.8f, scale = 1.7f)
        val inside = Vec3(0.1f, 0.05f, -0.02f)
        val outside = placement.toMatrix().transform(inside)
        // A ray that starts at the point starts at the same point inside of the placement.
        assertClose(inside, placement.toLocal(Ray(outside, Vec3.Up)).origin)
    }

    @Test
    fun `a ray meets only what lies ahead`() {
        val down = Ray(Vec3(0f, 1f, 0f), Vec3(0.6f, -0.8f, 0f))
        assertClose(Vec3(0.75f, 0f, 0f), down.meet(0f)!!)
        assertNull(down.meet(2f))
        assertNull(Ray(Vec3.Up, Vec3(1f, 0f, 0f)).meet(0f))
    }

    @Test
    fun `every square is found at its own centre`() {
        for (square in Square.all) assertEquals(square, BoardSize.squareAt(BoardSize.center(square)))
        assertNull(BoardSize.squareAt(Vec3(BoardSize.FIELD / 2 + 0.01f, 0f, 0f)))
    }

    @Test
    fun `White sits at the near side with the a-file on the left`() {
        val a1 = BoardSize.center(Square.parse("a1")!!)
        val h8 = BoardSize.center(Square.parse("h8")!!)
        assertEquals(true, a1.x < 0 && a1.z > 0)
        assertEquals(true, h8.x > 0 && h8.z < 0)
    }

    @Test
    fun `the camera comes to rest and keeps the whole board in view`() {
        val camera = OrbitCamera()
        repeat(200) { camera.advance(0.02f) }
        assertEquals(false, camera.isMoving)
        val narrow = camera.eye(aspect = 0.45f)
        val wide = camera.eye(aspect = 1.6f)
        assertEquals(0f, narrow.x, 1e-3f)
        assertEquals("A narrow window needs more distance", true, narrow.length > wide.length)
    }
}
