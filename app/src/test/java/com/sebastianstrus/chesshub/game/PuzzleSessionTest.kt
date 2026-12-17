package com.sebastianstrus.chesshub.game

import com.sebastianstrus.chesshub.chess.Move
import com.sebastianstrus.chesshub.chess.PieceColor
import com.sebastianstrus.chesshub.chess.PieceKind
import com.sebastianstrus.chesshub.chess.Square
import com.sebastianstrus.chesshub.data.puzzles.Puzzle
import com.sebastianstrus.chesshub.data.puzzles.PuzzleDatabase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PuzzleSessionTest {

    @Test
    fun `every puzzle in the database can be solved`() {
        val catalog = PuzzleDatabase.catalog
        for (index in 0 until catalog.size) {
            val puzzle = catalog[index]
            var session = PuzzleSession.start(puzzle)
            assertEquals(puzzle.id, puzzle.fen, session.position.toFen())
            while (!session.isSolved) {
                val move = Move.parse(puzzle.moves[session.nextMove])!!
                assertTrue("${puzzle.id}: $move is not legal", session.position.isLegal(move))
                session = if (session.isPlayersTurn) {
                    assertEquals(puzzle.playerColor, session.position.sideToMove)
                    assertTrue(puzzle.id, move.to in session.legalTargets(move.from))
                    assertEquals(puzzle.id, move.promotion != null, session.needsPromotion(move.from, move.to))
                    session.playerMove(move)!!.session
                } else {
                    session.opponentMove()!!.session
                }
                // The pieces shown on the board have to agree with the rules engine.
                assertEquals(puzzle.id, session.position.pieces.toMap(), session.pieces.associate { it.square to it.piece })
            }
            assertEquals(puzzle.playerMoveCount, session.playerMovesFound)
            if (puzzle.isMate) assertTrue("${puzzle.id} should end in mate", session.position.isCheckmate)
        }
    }

    private val mateInTwo = Puzzle(
        id = "test",
        fen = "6k1/5ppp/8/8/8/8/r4PPP/1R4K1 b - - 0 1",
        moves = listOf("a2a8", "b1a1", "a8b8", "a1a8"),
        rating = 1000, popularity = 90, themes = listOf("mate"),
    )

    @Test
    fun `the player moves only after the opponent`() {
        val start = PuzzleSession.start(mateInTwo)
        assertEquals(PieceColor.WHITE, start.playerColor)
        assertFalse(start.isPlayersTurn)
        assertNull(start.expectedMove)
        assertTrue(start.legalTargets(Square.parse("b1")!!).isEmpty())
        val ready = start.opponentMove()!!.session
        assertTrue(ready.isPlayersTurn)
        assertNull(ready.opponentMove())
        assertTrue(ready.canPickUp(Square.parse("b1")!!))
        assertFalse("not the player's piece", ready.canPickUp(Square.parse("a8")!!))
    }

    @Test
    fun `a wrong move is refused and changes nothing`() {
        val ready = PuzzleSession.start(mateInTwo).opponentMove()!!.session
        assertNull(ready.playerMove(Move.parse("b1b7")!!))
        assertNotNull(ready.playerMove(Move.parse("b1a1")!!))
    }

    @Test
    fun `another checkmate is accepted as the last move of a mate puzzle`() {
        // Either rook can give mate on the back rank, but the database knows only one of the moves.
        val puzzle = Puzzle(
            id = "two mates", fen = "6k1/5ppp/2p5/8/8/8/5PPP/RR4K1 b - - 0 1", moves = listOf("c6c5", "b1b8"),
            rating = 900, popularity = 90, themes = listOf("mate", "mateIn1"),
        )
        val ready = PuzzleSession.start(puzzle).opponentMove()!!.session
        assertTrue(ready.playerMove(Move.parse("b1b8")!!)!!.session.isSolved)
        assertTrue(ready.playerMove(Move.parse("a1a8")!!)!!.session.isSolved)
        assertNull("not a mate", ready.playerMove(Move.parse("a1a7")!!))
        assertNull("not a legal move", ready.playerMove(Move.parse("a1b8")!!))
        val notMate = PuzzleSession.start(puzzle.copy(themes = listOf("endgame"))).opponentMove()!!.session
        assertNull("only mate puzzles accept alternatives", notMate.playerMove(Move.parse("a1a8")!!))
    }

    @Test
    fun `pieces keep their identity through captures, castling and promotion`() {
        val puzzle = Puzzle(
            id = "pieces", fen = "r3k2r/P7/8/8/8/8/8/4K3 b kq - 0 1", moves = listOf("e8g8", "a7a8q"),
            rating = 900, popularity = 90, themes = emptyList(),
        )
        val start = PuzzleSession.start(puzzle)
        fun PuzzleSession.idAt(square: String) = pieces.single { it.square.name == square }.id
        val rook = start.idAt("h8")
        val king = start.idAt("e8")
        val pawn = start.idAt("a7")
        val castled = start.opponentMove()!!.session
        assertEquals(rook, castled.idAt("f8"))
        assertEquals(king, castled.idAt("g8"))
        val promoted = castled.playerMove(Move.parse("a7a8q")!!)!!
        assertEquals(pawn, promoted.session.idAt("a8"))
        assertEquals(PieceKind.QUEEN, promoted.session.pieceAt(Square.parse("a8")!!)!!.kind)
        assertEquals(castled.pieces.size - 1, promoted.session.pieces.size)
        assertNull("the kind of piece matters", castled.playerMove(Move.parse("a7a8r")!!))
    }
}
