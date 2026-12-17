package com.sebastianstrus.chesshub.ui.ar.scene

import com.sebastianstrus.chesshub.chess.PieceColor
import com.sebastianstrus.chesshub.chess.PieceKind
import com.sebastianstrus.chesshub.chess.Square
import com.sebastianstrus.chesshub.data.puzzles.Puzzle
import com.sebastianstrus.chesshub.game.PuzzleSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI

class BoardSceneTest {

    private val start = PuzzleSession.start(
        Puzzle(
            id = "test",
            fen = "6k1/5ppp/8/8/8/5n2/r4PPP/1R4K1 b - - 0 1",
            moves = listOf("a2a8", "b1a1", "a8b8", "a1a8"),
            rating = 1000, popularity = 90, themes = listOf("mate"),
        ),
    )

    private fun snapshot(session: PuzzleSession, boardId: Int = 1) = BoardSnapshot(
        boardId = boardId,
        puzzleId = session.puzzle.id,
        playerColor = session.playerColor,
        pieces = session.pieces,
        lastMove = session.lastMove,
        checkedKing = session.position.checkedKing,
    )

    private fun square(name: String) = Square.parse(name)!!

    private fun BoardScene.at(name: String, time: Double) = pieces(time).minBy { (it.position - BoardSize.center(square(name))).length }

    /** Straight down onto the middle of a square. */
    private fun above(name: String) = Ray(BoardSize.center(square(name)) + Vec3.Up, Vec3(0f, -1f, 0f))

    private val scene = BoardScene().apply { show(snapshot(start), 0.0) }

    @Test
    fun `pieces stand on their squares`() {
        val pieces = scene.pieces(1.0)
        assertEquals(start.pieces.size, pieces.size)
        for ((visible, item) in pieces.zip(start.pieces)) {
            assertEquals(item.piece, visible.piece)
            assertEquals(0f, (BoardSize.center(item.square) - visible.position).length, 1e-5f)
            assertEquals(1f, visible.scale, 1e-5f)
        }
        assertFalse(scene.isAnimating(1.0))
    }

    @Test
    fun `a move slides along the board and then rests`() {
        scene.show(snapshot(start.opponentMove()!!.session), 1.0)
        assertTrue(scene.isAnimating(1.2))
        val halfway = scene.at("a5", 1.25).position
        assertEquals(BoardSize.SURFACE, halfway.y, 1e-5f)
        assertTrue(halfway.z < BoardSize.center(square("a2")).z && halfway.z > BoardSize.center(square("a8")).z)
        assertEquals(BoardSize.center(square("a8")), scene.at("a8", 3.0).position)
        assertFalse(scene.isAnimating(3.0))
        assertEquals(SquareTint.LastMove, scene.tint(square("a2"), 3.0))
    }

    @Test
    fun `knights jump`() {
        val knight = start.pieces.first { it.piece.kind == PieceKind.KNIGHT }
        val moved = snapshot(start).copy(pieces = start.pieces.map { if (it == knight) it.copy(square = square("e5")) else it })
        scene.show(moved, 1.0)
        val highest = List(20) { step -> scene.pieces(1.0 + step * 0.03).maxOf { it.position.y } }.max()
        assertTrue(highest > BoardSize.SURFACE + BoardSize.SQUARE)
        assertEquals(BoardSize.SURFACE, scene.pieces(3.0).maxOf { it.position.y }, 1e-5f)
    }

    @Test
    fun `a captured piece disappears when the other one arrives`() {
        val captured = start.pieces.first { it.square == square("f2") }
        val knight = start.pieces.first { it.piece.kind == PieceKind.KNIGHT }
        val after = start.pieces.filter { it != captured }.map { if (it == knight) it.copy(square = square("f2")) else it }
        scene.show(snapshot(start).copy(pieces = after), 1.0)
        assertEquals(start.pieces.size, scene.pieces(1.01).size)
        assertEquals(after.size, scene.pieces(3.0).size)
    }

    @Test
    fun `a new puzzle waits until the old pieces have disappeared`() {
        val next = snapshot(start, boardId = 2).copy(puzzleId = "next", playerColor = PieceColor.BLACK)
        scene.show(next, 1.0)
        assertEquals(0f, scene.yaw(1.1), 0f)
        assertTrue(scene.pieces(1.3).all { it.scale < 0.5f })
        assertEquals(PI.toFloat(), scene.yaw(3.0), 1e-5f)
        assertTrue(scene.pieces(3.0).all { it.scale == 1f })
    }

    @Test
    fun `touches find squares, pieces and the outside`() {
        assertEquals(BoardHit.OnSquare(square("d4")), scene.hit(above("d4"), 1.0))
        assertEquals(BoardHit.Outside, scene.hit(Ray(Vec3(0.5f, 1f, 0f), Vec3(0f, -1f, 0f)), 1.0))
        // Through the head of the king on g1, whose foot hides a different square behind it.
        val head = BoardSize.center(square("g1")) + Vec3.Up * (BoardSize.pieceHeight(PieceKind.KING) * 0.9f)
        val eye = Vec3(0.05f, 0.4f, 0.5f)
        assertEquals(BoardHit.OnSquare(square("g1")), scene.hit(Ray(eye, (head - eye).normalized()), 1.0))
    }

    @Test
    fun `Black touches the board from the other side`() {
        scene.show(snapshot(start, boardId = 2).copy(puzzleId = "next", playerColor = PieceColor.BLACK), 1.0)
        val e5 = above("d4")
        assertEquals(BoardHit.OnSquare(square("e5")), scene.hit(e5, 3.0))
    }

    @Test
    fun `a promotion offers four pieces and nothing else can be touched`() {
        scene.show(snapshot(start).copy(promotion = square("c8")), 1.0)
        val choices = scene.promotionChoices(3.0)
        assertEquals(
            setOf(PieceKind.QUEEN, PieceKind.ROOK, PieceKind.BISHOP, PieceKind.KNIGHT),
            choices.map { it.piece.kind }.toSet(),
        )
        assertEquals(4, scene.guideLines(3.0).size)
        for (choice in choices) {
            val down = Ray(choice.position + Vec3.Up, Vec3(0f, -1f, 0f))
            assertEquals(BoardHit.OnPromotion(choice.piece.kind), scene.hit(down, 3.0))
        }
        assertEquals(BoardHit.Outside, scene.hit(above("d4"), 3.0))
        scene.show(snapshot(start), 4.0)
        assertTrue(scene.promotionChoices(6.0).isEmpty())
    }

    @Test
    fun `targets know whether something is captured`() {
        scene.show(snapshot(start).copy(selected = square("b1"), targets = setOf(square("b7"), square("g7"))), 1.0)
        assertEquals(mapOf(square("b7") to false, square("g7") to true), scene.targets(1.5))
        assertEquals(SquareTint.Selected, scene.tint(square("b1"), 1.5))
    }

    @Test
    fun `flat pieces replace the models after they have shrunk`() {
        scene.show(snapshot(start).copy(isFlat = true), 1.0)
        assertFalse(scene.isFlat(1.1))
        assertTrue(scene.isFlat(1.5))
        assertTrue(scene.pieces(3.0).all { it.scale == 1f })
    }

}
