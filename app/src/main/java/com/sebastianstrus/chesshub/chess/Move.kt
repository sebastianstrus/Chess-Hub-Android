package com.sebastianstrus.chesshub.chess

/** A move in coordinate form, as used by UCI and the puzzle database ("e2e4", "e7e8q"). */
data class Move(val from: Square, val to: Square, val promotion: PieceKind? = null) {

    val uci: String get() = from.name + to.name + (promotion?.letter ?: "")

    override fun toString(): String = uci

    companion object {
        fun parse(uci: String): Move? {
            if (uci.length !in 4..5) return null
            val from = Square.parse(uci.substring(0, 2)) ?: return null
            val to = Square.parse(uci.substring(2, 4)) ?: return null
            val promotion = if (uci.length == 5) PieceKind.fromLetter(uci[4]) ?: return null else null
            return Move(from, to, promotion)
        }
    }
}

/** Everything that happened on the board when a move was played. */
data class PlayedMove(
    val move: Move,
    /** The piece that moved, before any promotion. */
    val piece: Piece,
    val captured: Piece?,
    /** Where the captured piece stood; differs from [Move.to] for en passant. */
    val capturedOn: Square?,
    /** Set when the move was castling. */
    val rookFrom: Square?,
    val rookTo: Square?,
    val after: Position,
) {
    val isCapture: Boolean get() = captured != null
    val isCastling: Boolean get() = rookFrom != null
}
