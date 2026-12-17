package com.sebastianstrus.chesshub.ui.ar.scene

import com.sebastianstrus.chesshub.chess.PieceKind
import com.sebastianstrus.chesshub.chess.Square
import kotlin.math.abs
import kotlin.math.floor

/**
 * The measurements of the board in metres. Its centre is at the origin, White sits at the side the
 * z axis points to, and the a-file is on White's left.
 */
object BoardSize {
    const val SQUARE = 0.0375f
    const val FIELD = 8 * SQUARE

    /** The whole board, with the frame that carries the coordinates. */
    const val OUTER = FIELD + 0.030f
    const val THICKNESS = 0.018f

    /** The height the squares lie at and the pieces stand on. */
    const val SURFACE = THICKNESS + 0.0005f

    /** The models are life-size; a little smaller they look better on these squares. */
    const val PIECE_SCALE = 0.8f

    /** Fingers may miss the board by this much. */
    private const val TOLERANCE = 0.005f

    fun center(square: Square, height: Float = SURFACE) =
        Vec3((square.file - 3.5f) * SQUARE, height, (3.5f - square.rank) * SQUARE)

    fun squareAt(point: Vec3): Square? {
        if (abs(point.x) > FIELD / 2 + TOLERANCE || abs(point.z) > FIELD / 2 + TOLERANCE) return null
        val file = floor(point.x / SQUARE + 4).toInt().coerceIn(0, 7)
        val rank = floor(4 - point.z / SQUARE).toInt().coerceIn(0, 7)
        return Square.of(file, rank)
    }

    fun pieceHeight(kind: PieceKind): Float = PIECE_SCALE * when (kind) {
        PieceKind.PAWN -> 0.054f
        PieceKind.ROOK -> 0.061f
        PieceKind.KNIGHT -> 0.075f
        PieceKind.BISHOP -> 0.086f
        PieceKind.QUEEN -> 0.091f
        PieceKind.KING -> 0.095f
    }
}
