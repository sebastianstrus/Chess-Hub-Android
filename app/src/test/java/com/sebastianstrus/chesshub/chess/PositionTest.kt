package com.sebastianstrus.chesshub.chess

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PositionTest {

    /** Counts all positions reachable in [depth] moves. The expected numbers are well known, so this covers every rule. */
    private fun perft(position: Position, depth: Int): Long {
        if (depth == 0) return 1
        return position.legalMoves().sumOf { perft(position.play(it).after, depth - 1) }
    }

    private fun assertPerft(fen: String, vararg expected: Long) {
        val position = Position.fromFen(fen)!!
        expected.forEachIndexed { index, count -> assertEquals("$fen at depth ${index + 1}", count, perft(position, index + 1)) }
    }

    @Test
    fun `move generation matches the known position counts`() {
        assertPerft(Position.START_FEN, 20, 400, 8_902, 197_281)
        // Castling, pins, en passant and promotions
        assertPerft("r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq - 0 1", 48, 2_039, 97_862)
        assertPerft("8/2p5/3p4/KP5r/1R3p1k/8/4P1P1/8 w - - 0 1", 14, 191, 2_812, 43_238)
        assertPerft("r3k2r/Pppp1ppp/1b3nbN/nP6/BBP1P3/q4N2/Pp1P2PP/R2Q1RK1 w kq - 0 1", 6, 264, 9_467)
        assertPerft("rnbq1k1r/pp1Pbppp/2p5/8/2B5/8/PPP1NnPP/RNBQK2R w KQ - 1 8", 44, 1_486, 62_379)
        assertPerft("r4rk1/1pp1qppp/p1np1n2/2b1p1B1/2B1P1b1/P1NP1N2/1PP1QPPP/R4RK1 w - - 0 10", 46, 2_079, 89_890)
    }

    @Test
    fun `FEN survives a round trip`() {
        val fens = listOf(
            Position.START_FEN,
            "rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR b KQkq e3 0 1",
            "8/2p5/3p4/KP5r/1R3p1k/8/4P1P1/8 w - - 12 34",
        )
        for (fen in fens) assertEquals(fen, Position.fromFen(fen)!!.toFen())
    }

    @Test
    fun `broken FEN is rejected`() {
        val broken = listOf(
            "",
            "8/8/8",
            "9/8/8/8/8/8/8/8 w - - 0 1",
            "xxxxxxxx/8/8/8/8/8/8/8 w - - 0 1",
            "ppppppppp/8/8/8/8/8/8/8 w - - 0 1",
        )
        for (fen in broken) {
            assertNull(fen, Position.fromFen(fen))
        }
    }

    @Test
    fun `castling moves the rook and loses the rights`() {
        val position = Position.fromFen("r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1")!!
        val kingSide = position.play(Move.parse("e1g1")!!)
        assertTrue(kingSide.isCastling)
        assertEquals("h1" to "f1", kingSide.rookFrom!!.name to kingSide.rookTo!!.name)
        assertEquals("r3k2r/8/8/8/8/8/8/R4RK1 b kq - 1 1", kingSide.after.toFen())
        assertEquals("r3k2r/8/8/8/8/8/8/2KR3R b kq - 1 1", position.play(Move.parse("e1c1")!!).after.toFen())
        assertEquals("r3k2r/8/8/8/8/8/8/1R2K2R b Kkq - 1 1", position.play(Move.parse("a1b1")!!).after.toFen())
    }

    @Test
    fun `en passant removes the pawn that advanced`() {
        val position = Position.fromFen("4k3/8/8/3pP3/8/8/8/4K3 w - d6 0 1")!!
        val played = position.play(Move.parse("e5d6")!!)
        assertTrue(played.isCapture)
        assertEquals("d5", played.capturedOn!!.name)
        assertEquals("4k3/8/3P4/8/8/8/8/4K3 b - - 0 1", played.after.toFen())
    }

    @Test
    fun `check and checkmate are recognised`() {
        val mate = Position.fromFen("rnb1kbnr/pppp1ppp/8/4p3/6Pq/5P2/PPPPP2P/RNBQKBNR w KQkq - 1 3")!!
        assertTrue(mate.isCheckmate)
        assertEquals("e1", mate.checkedKing!!.name)

        val check = Position.fromFen("4k3/8/8/8/8/8/4q3/4K3 w - - 0 1")!!
        assertTrue(check.isCheck)
        assertFalse(check.isCheckmate)

        val stalemate = Position.fromFen("7k/5Q2/6K1/8/8/8/8/8 b - - 0 1")!!
        assertFalse(stalemate.isCheck)
        assertFalse(stalemate.isCheckmate)
        assertTrue(stalemate.legalMoves().isEmpty())
    }

    @Test
    fun `a1 is dark and h1 is light`() {
        assertFalse(Square.parse("a1")!!.isLight)
        assertTrue(Square.parse("h1")!!.isLight)
        assertTrue(Square.parse("a8")!!.isLight)
    }
}
