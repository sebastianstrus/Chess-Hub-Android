package com.sebastianstrus.chesshub.ui.ar.scene

import androidx.compose.runtime.Immutable
import com.sebastianstrus.chesshub.chess.Move
import com.sebastianstrus.chesshub.chess.PieceColor
import com.sebastianstrus.chesshub.chess.PieceKind
import com.sebastianstrus.chesshub.chess.Square
import com.sebastianstrus.chesshub.data.settings.BoardTheme
import com.sebastianstrus.chesshub.data.settings.PieceSet
import com.sebastianstrus.chesshub.game.BoardPiece

/**
 * What the board shows at one moment. The interface describes the board this way and [BoardScene]
 * finds out what has changed, so neither has to know how the other works.
 */
@Immutable
data class BoardSnapshot(
    /** Changes whenever the board is set up anew. */
    val boardId: Int,
    val puzzleId: String,
    /** Sits at the near side of the board. */
    val playerColor: PieceColor,
    val pieces: List<BoardPiece>,
    val lastMove: Move? = null,
    val checkedKing: Square? = null,
    val selected: Square? = null,
    /** Where the selected piece can go. */
    val targets: Set<Square> = emptySet(),
    val hint: Square? = null,
    /** Where a pawn is waiting to be promoted. */
    val promotion: Square? = null,
    val theme: BoardTheme = BoardTheme.WOOD,
    val pieceSet: PieceSet = PieceSet.CBURNETT,
    /** Shows the pieces of the 2D board lying on the squares instead of the 3D models. */
    val isFlat: Boolean = false,
    val isLampOn: Boolean = false,
)

/** What a finger has touched. */
sealed interface BoardHit {
    data class OnSquare(val square: Square) : BoardHit

    /** One of the pieces a pawn can turn into. */
    data class OnPromotion(val kind: PieceKind) : BoardHit

    data object Outside : BoardHit
}
