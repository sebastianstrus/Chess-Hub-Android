package com.sebastianstrus.chesshub.chess

enum class PieceColor {
    WHITE, BLACK;

    val opposite: PieceColor get() = if (this == WHITE) BLACK else WHITE
}

enum class PieceKind(val letter: Char) {
    KING('k'), QUEEN('q'), ROOK('r'), BISHOP('b'), KNIGHT('n'), PAWN('p');

    companion object {
        fun fromLetter(letter: Char): PieceKind? = entries.firstOrNull { it.letter == letter.lowercaseChar() }
    }
}

data class Piece(val color: PieceColor, val kind: PieceKind) {
    /** FEN letter: upper case for White, lower case for Black. */
    val symbol: Char get() = if (color == PieceColor.WHITE) kind.letter.uppercaseChar() else kind.letter

    /** The chess character that looks like the piece, such as ♞. */
    val figurine: Char get() = (if (color == PieceColor.WHITE) '♔' else '♚') + kind.ordinal

    companion object {
        fun fromSymbol(symbol: Char): Piece? {
            val kind = PieceKind.fromLetter(symbol) ?: return null
            return Piece(if (symbol.isUpperCase()) PieceColor.WHITE else PieceColor.BLACK, kind)
        }
    }
}
