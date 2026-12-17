package com.sebastianstrus.chesshub.chess

import kotlin.math.abs

/**
 * An immutable chess position with full rules: legal moves, castling, en passant, promotion,
 * check and checkmate.
 */
class Position private constructor(
    private val board: Array<Piece?>,
    val sideToMove: PieceColor,
    private val castlingRights: Int,
    /** The square behind a pawn that has just advanced two squares, or -1. */
    private val enPassant: Int,
    private val halfmoveClock: Int,
    private val fullmoveNumber: Int,
) {
    fun pieceAt(square: Square): Piece? = board[square.index]

    /** Occupied squares, from a1 to h8. */
    val pieces: List<Pair<Square, Piece>>
        get() = buildList {
            for (index in board.indices) board[index]?.let { add(Square(index) to it) }
        }

    fun kingSquare(color: PieceColor): Square? {
        val index = board.indexOfFirst { it?.kind == PieceKind.KING && it.color == color }
        return if (index >= 0) Square(index) else null
    }

    // region Check

    val isCheck: Boolean get() = isInCheck(sideToMove)

    val isCheckmate: Boolean get() = isCheck && !hasLegalMove()

    /** The king that is in check right now, if any. */
    val checkedKing: Square? get() = if (isCheck) kingSquare(sideToMove) else null

    private fun isInCheck(color: PieceColor): Boolean {
        val king = kingSquare(color) ?: return false
        return isAttacked(board, king.index, color.opposite)
    }

    private fun hasLegalMove(): Boolean =
        board.indices.any { board[it]?.color == sideToMove && legalMoves(Square(it)).isNotEmpty() }

    // endregion

    // region Legal moves

    fun legalMoves(): List<Move> =
        board.indices.filter { board[it]?.color == sideToMove }.flatMap { legalMoves(Square(it)) }

    /** Legal moves of the piece on [from]; a promotion yields one move per piece. */
    fun legalMoves(from: Square): List<Move> {
        val piece = board[from.index] ?: return emptyList()
        if (piece.color != sideToMove) return emptyList()
        return pseudoLegalMoves(from.index, piece).filter { move ->
            val next = board.copyOf()
            applyTo(next, move, piece)
            val king = next.indexOfFirst { it?.kind == PieceKind.KING && it.color == piece.color }
            king < 0 || !isAttacked(next, king, piece.color.opposite)
        }
    }

    /** Squares the piece on [from] can legally move to. */
    fun legalTargets(from: Square): Set<Square> = legalMoves(from).mapTo(linkedSetOf()) { it.to }

    fun isLegal(move: Move): Boolean = move in legalMoves(move.from)

    private fun pseudoLegalMoves(from: Int, piece: Piece): List<Move> = buildList {
        val source = Square(from)
        when (piece.kind) {
            PieceKind.PAWN -> addPawnMoves(source, piece.color)
            PieceKind.KNIGHT -> addSteps(source, piece.color, KNIGHT_STEPS)
            PieceKind.BISHOP -> addSlides(source, piece.color, DIAGONALS)
            PieceKind.ROOK -> addSlides(source, piece.color, STRAIGHTS)
            PieceKind.QUEEN -> addSlides(source, piece.color, ALL_DIRECTIONS)
            PieceKind.KING -> {
                addSteps(source, piece.color, ALL_DIRECTIONS)
                addCastling(source, piece.color)
            }
        }
    }

    private fun MutableList<Move>.addSteps(from: Square, color: PieceColor, steps: Array<IntArray>) {
        for ((df, dr) in steps) {
            val file = from.file + df
            val rank = from.rank + dr
            if (file !in 0..7 || rank !in 0..7) continue
            val to = Square.of(file, rank)
            if (board[to.index]?.color != color) add(Move(from, to))
        }
    }

    private fun MutableList<Move>.addSlides(from: Square, color: PieceColor, directions: Array<IntArray>) {
        for ((df, dr) in directions) {
            var file = from.file + df
            var rank = from.rank + dr
            while (file in 0..7 && rank in 0..7) {
                val to = Square.of(file, rank)
                val occupant = board[to.index]
                if (occupant?.color != color) add(Move(from, to))
                if (occupant != null) break
                file += df
                rank += dr
            }
        }
    }

    private fun MutableList<Move>.addPawnMoves(from: Square, color: PieceColor) {
        val forward = if (color == PieceColor.WHITE) 1 else -1
        val startRank = if (color == PieceColor.WHITE) 1 else 6
        val lastRank = if (color == PieceColor.WHITE) 7 else 0
        val nextRank = from.rank + forward
        if (nextRank !in 0..7) return

        fun addPawnMove(to: Square) {
            if (to.rank == lastRank) PROMOTIONS.forEach { add(Move(from, to, it)) } else add(Move(from, to))
        }

        val ahead = Square.of(from.file, nextRank)
        if (board[ahead.index] == null) {
            addPawnMove(ahead)
            if (from.rank == startRank) {
                val twoAhead = Square.of(from.file, nextRank + forward)
                if (board[twoAhead.index] == null) add(Move(from, twoAhead))
            }
        }
        for (file in intArrayOf(from.file - 1, from.file + 1)) {
            if (file !in 0..7) continue
            val to = Square.of(file, nextRank)
            val target = board[to.index]
            if (target != null && target.color != color || target == null && to.index == enPassant) addPawnMove(to)
        }
    }

    private fun MutableList<Move>.addCastling(from: Square, color: PieceColor) {
        val home = if (color == PieceColor.WHITE) 4 else 60
        if (from.index != home) return
        val kingSide = if (color == PieceColor.WHITE) WHITE_KING_SIDE else BLACK_KING_SIDE
        val queenSide = if (color == PieceColor.WHITE) WHITE_QUEEN_SIDE else BLACK_QUEEN_SIDE
        val enemy = color.opposite
        val rook = Piece(color, PieceKind.ROOK)
        if (isAttacked(board, home, enemy)) return
        if (castlingRights and kingSide != 0 && board[home + 3] == rook &&
            board[home + 1] == null && board[home + 2] == null && !isAttacked(board, home + 1, enemy)
        ) add(Move(from, Square(home + 2)))
        if (castlingRights and queenSide != 0 && board[home - 4] == rook &&
            board[home - 1] == null && board[home - 2] == null && board[home - 3] == null &&
            !isAttacked(board, home - 1, enemy)
        ) add(Move(from, Square(home - 2)))
    }

    // endregion

    // region Playing a move

    /** Plays [move]. The move has to be pseudo-legal at least; check [isLegal] for user input. */
    fun play(move: Move): PlayedMove {
        val piece = requireNotNull(board[move.from.index]) { "No piece on ${move.from}" }
        val next = board.copyOf()
        val isEnPassant = piece.kind == PieceKind.PAWN && move.to.index == enPassant &&
            move.from.file != move.to.file && board[move.to.index] == null
        val capturedOn = when {
            isEnPassant -> Square.of(move.to.file, move.from.rank)
            board[move.to.index] != null -> move.to
            else -> null
        }
        val captured = capturedOn?.let { board[it.index] }
        val isCastling = isCastling(piece, move)
        applyTo(next, move, piece)

        var rights = castlingRights
        for (index in intArrayOf(move.from.index, move.to.index)) {
            rights = rights and when (index) {
                0 -> WHITE_QUEEN_SIDE.inv()
                7 -> WHITE_KING_SIDE.inv()
                4 -> (WHITE_KING_SIDE or WHITE_QUEEN_SIDE).inv()
                56 -> BLACK_QUEEN_SIDE.inv()
                63 -> BLACK_KING_SIDE.inv()
                60 -> (BLACK_KING_SIDE or BLACK_QUEEN_SIDE).inv()
                else -> -1
            }
        }
        val twoSteps = piece.kind == PieceKind.PAWN && abs(move.to.rank - move.from.rank) == 2
        val after = Position(
            board = next,
            sideToMove = sideToMove.opposite,
            castlingRights = rights,
            enPassant = if (twoSteps) (move.from.index + move.to.index) / 2 else -1,
            halfmoveClock = if (captured != null || piece.kind == PieceKind.PAWN) 0 else halfmoveClock + 1,
            fullmoveNumber = if (sideToMove == PieceColor.BLACK) fullmoveNumber + 1 else fullmoveNumber,
        )
        val kingSide = move.to.file == 6
        return PlayedMove(
            move = move,
            piece = piece,
            captured = captured,
            capturedOn = capturedOn,
            rookFrom = if (isCastling) Square.of(if (kingSide) 7 else 0, move.from.rank) else null,
            rookTo = if (isCastling) Square.of(if (kingSide) 5 else 3, move.from.rank) else null,
            after = after,
        )
    }

    private fun applyTo(target: Array<Piece?>, move: Move, piece: Piece) {
        val from = move.from
        val to = move.to
        if (piece.kind == PieceKind.PAWN && to.index == enPassant && from.file != to.file && target[to.index] == null) {
            target[Square.of(to.file, from.rank).index] = null
        }
        if (isCastling(piece, move)) {
            val rookFrom = Square.of(if (to.file == 6) 7 else 0, from.rank).index
            val rookTo = Square.of(if (to.file == 6) 5 else 3, from.rank).index
            target[rookTo] = target[rookFrom]
            target[rookFrom] = null
        }
        target[from.index] = null
        target[to.index] = if (move.promotion != null) Piece(piece.color, move.promotion) else piece
    }

    private fun isCastling(piece: Piece, move: Move): Boolean =
        piece.kind == PieceKind.KING && move.from.rank == move.to.rank && abs(move.from.file - move.to.file) == 2

    // endregion

    fun toFen(): String = buildString {
        for (rank in 7 downTo 0) {
            var empty = 0
            for (file in 0..7) {
                val piece = board[rank * 8 + file]
                if (piece == null) {
                    empty++
                } else {
                    if (empty > 0) append(empty)
                    empty = 0
                    append(piece.symbol)
                }
            }
            if (empty > 0) append(empty)
            if (rank > 0) append('/')
        }
        append(if (sideToMove == PieceColor.WHITE) " w " else " b ")
        val rights = buildString {
            if (castlingRights and WHITE_KING_SIDE != 0) append('K')
            if (castlingRights and WHITE_QUEEN_SIDE != 0) append('Q')
            if (castlingRights and BLACK_KING_SIDE != 0) append('k')
            if (castlingRights and BLACK_QUEEN_SIDE != 0) append('q')
        }
        append(rights.ifEmpty { "-" })
        append(' ').append(if (enPassant >= 0) Square(enPassant).name else "-")
        append(' ').append(halfmoveClock).append(' ').append(fullmoveNumber)
    }

    companion object {
        const val START_FEN = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"

        /** Pieces a pawn can turn into, in the order the app offers them. */
        val PROMOTIONS = listOf(PieceKind.QUEEN, PieceKind.KNIGHT, PieceKind.ROOK, PieceKind.BISHOP)

        private const val WHITE_KING_SIDE = 1
        private const val WHITE_QUEEN_SIDE = 2
        private const val BLACK_KING_SIDE = 4
        private const val BLACK_QUEEN_SIDE = 8

        private val STRAIGHTS = arrayOf(intArrayOf(1, 0), intArrayOf(-1, 0), intArrayOf(0, 1), intArrayOf(0, -1))
        private val DIAGONALS = arrayOf(intArrayOf(1, 1), intArrayOf(1, -1), intArrayOf(-1, 1), intArrayOf(-1, -1))
        private val ALL_DIRECTIONS = STRAIGHTS + DIAGONALS
        private val KNIGHT_STEPS = arrayOf(
            intArrayOf(1, 2), intArrayOf(2, 1), intArrayOf(2, -1), intArrayOf(1, -2),
            intArrayOf(-1, -2), intArrayOf(-2, -1), intArrayOf(-2, 1), intArrayOf(-1, 2),
        )

        /** Reads a FEN string; returns null when it does not describe a board. */
        fun fromFen(fen: String): Position? {
            val fields = fen.trim().split(Regex("\\s+"))
            val rows = fields[0].split('/')
            if (rows.size != 8) return null
            val board = arrayOfNulls<Piece>(64)
            rows.forEachIndexed { row, text ->
                var file = 0
                for (symbol in text) {
                    if (symbol in '1'..'8') {
                        file += symbol - '0'
                    } else {
                        if (file > 7) return null
                        board[(7 - row) * 8 + file] = Piece.fromSymbol(symbol) ?: return null
                        file++
                    }
                }
                if (file != 8) return null
            }
            val sideToMove = when (fields.getOrElse(1) { "w" }) {
                "w" -> PieceColor.WHITE
                "b" -> PieceColor.BLACK
                else -> return null
            }
            var rights = 0
            for (symbol in fields.getOrElse(2) { "-" }) {
                rights = rights or when (symbol) {
                    'K' -> WHITE_KING_SIDE
                    'Q' -> WHITE_QUEEN_SIDE
                    'k' -> BLACK_KING_SIDE
                    'q' -> BLACK_QUEEN_SIDE
                    else -> 0
                }
            }
            return Position(
                board = board,
                sideToMove = sideToMove,
                castlingRights = rights,
                enPassant = Square.parse(fields.getOrElse(3) { "-" })?.index ?: -1,
                halfmoveClock = fields.getOrNull(4)?.toIntOrNull() ?: 0,
                fullmoveNumber = fields.getOrNull(5)?.toIntOrNull() ?: 1,
            )
        }

        private fun isAttacked(board: Array<Piece?>, square: Int, by: PieceColor): Boolean {
            val file = square and 7
            val rank = square shr 3

            fun holds(f: Int, r: Int, kind: PieceKind): Boolean {
                if (f !in 0..7 || r !in 0..7) return false
                val piece = board[r * 8 + f] ?: return false
                return piece.color == by && piece.kind == kind
            }

            for ((df, dr) in KNIGHT_STEPS) if (holds(file + df, rank + dr, PieceKind.KNIGHT)) return true
            for ((df, dr) in ALL_DIRECTIONS) if (holds(file + df, rank + dr, PieceKind.KING)) return true
            val pawnRank = if (by == PieceColor.WHITE) rank - 1 else rank + 1
            if (holds(file - 1, pawnRank, PieceKind.PAWN) || holds(file + 1, pawnRank, PieceKind.PAWN)) return true

            fun slides(directions: Array<IntArray>, slider: PieceKind): Boolean {
                for ((df, dr) in directions) {
                    var f = file + df
                    var r = rank + dr
                    while (f in 0..7 && r in 0..7) {
                        val piece = board[r * 8 + f]
                        if (piece != null) {
                            if (piece.color == by && (piece.kind == slider || piece.kind == PieceKind.QUEEN)) return true
                            break
                        }
                        f += df
                        r += dr
                    }
                }
                return false
            }
            return slides(STRAIGHTS, PieceKind.ROOK) || slides(DIAGONALS, PieceKind.BISHOP)
        }
    }
}
