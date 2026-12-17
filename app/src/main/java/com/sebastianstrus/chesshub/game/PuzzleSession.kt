package com.sebastianstrus.chesshub.game

import androidx.compose.runtime.Immutable
import com.sebastianstrus.chesshub.chess.Move
import com.sebastianstrus.chesshub.chess.Piece
import com.sebastianstrus.chesshub.chess.PieceColor
import com.sebastianstrus.chesshub.chess.PieceKind
import com.sebastianstrus.chesshub.chess.PlayedMove
import com.sebastianstrus.chesshub.chess.Position
import com.sebastianstrus.chesshub.chess.Square
import com.sebastianstrus.chesshub.data.puzzles.Puzzle

/** A piece that keeps its identity while it moves, so the UI can animate it. */
@Immutable
data class BoardPiece(val id: Int, val piece: Piece, val square: Square)

/** A move together with the session it leads to. */
class Step(val played: PlayedMove, val session: PuzzleSession)

/**
 * The rules of solving a puzzle: whose turn it is, which move is expected, what counts as correct.
 * Immutable and free of timing; the 2D board, Puzzle Rush and the AR board all build on it.
 */
@Immutable
data class PuzzleSession(
    val puzzle: Puzzle,
    val position: Position,
    val pieces: List<BoardPiece>,
    val lastMove: Move?,
    /** Index into [Puzzle.moves] of the move that comes next. */
    val nextMove: Int,
) {
    val playerColor: PieceColor get() = puzzle.playerColor

    val isSolved: Boolean get() = nextMove >= puzzle.moves.size

    /** The opponent plays the moves with even indices, the player answers. */
    val isPlayersTurn: Boolean get() = !isSolved && nextMove % 2 == 1

    /** The move the player has to find now; null while it is not their turn. */
    val expectedMove: Move? get() = if (isPlayersTurn) Move.parse(puzzle.moves[nextMove]) else null

    val playerMovesFound: Int get() = nextMove / 2

    fun pieceAt(square: Square): Piece? = position.pieceAt(square)

    fun canPickUp(square: Square): Boolean = isPlayersTurn && pieceAt(square)?.color == playerColor

    fun legalTargets(from: Square): Set<Square> = if (canPickUp(from)) position.legalTargets(from) else emptySet()

    fun needsPromotion(from: Square, to: Square): Boolean {
        val piece = pieceAt(from) ?: return false
        val lastRank = if (piece.color == PieceColor.WHITE) 7 else 0
        return piece.kind == PieceKind.PAWN && to.rank == lastRank && to in legalTargets(from)
    }

    /** Plays the opponent's next move, or returns null when it is the player's turn. */
    fun opponentMove(): Step? {
        if (isSolved || isPlayersTurn) return null
        return play(Move.parse(puzzle.moves[nextMove]) ?: return null)
    }

    /** Plays the player's [move] if it is correct; null means a wrong move. */
    fun playerMove(move: Move): Step? {
        val expected = expectedMove ?: return null
        return if (move == expected || isAlternativeMate(move)) play(move) else null
    }

    /**
     * Some mate puzzles have several mating moves but record only one, so on the last move of a
     * mate puzzle any checkmate is accepted.
     */
    private fun isAlternativeMate(move: Move): Boolean =
        nextMove == puzzle.moves.lastIndex && puzzle.isMate &&
            position.isLegal(move) && position.play(move).after.isCheckmate

    private fun play(move: Move): Step {
        val played = position.play(move)
        val moved = pieces.mapNotNull { item ->
            when (item.square) {
                move.from -> item.copy(
                    piece = move.promotion?.let { Piece(item.piece.color, it) } ?: item.piece,
                    square = move.to,
                )
                played.capturedOn -> null
                played.rookFrom -> item.copy(square = played.rookTo!!)
                else -> item
            }
        }
        return Step(played, copy(position = played.after, pieces = moved, lastMove = move, nextMove = nextMove + 1))
    }

    companion object {
        fun start(puzzle: Puzzle): PuzzleSession {
            val position = Position.fromFen(puzzle.fen) ?: Position.fromFen(Position.START_FEN)!!
            return PuzzleSession(
                puzzle = puzzle,
                position = position,
                pieces = position.pieces.mapIndexed { index, (square, piece) -> BoardPiece(index, piece, square) },
                lastMove = null,
                nextMove = 0,
            )
        }
    }
}
