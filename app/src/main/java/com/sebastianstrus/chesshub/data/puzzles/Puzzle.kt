package com.sebastianstrus.chesshub.data.puzzles

import androidx.compose.runtime.Immutable
import com.sebastianstrus.chesshub.chess.PieceColor

/** One puzzle of the Lichess database. */
@Immutable
data class Puzzle(
    val id: String,
    /** Position before the opponent's setup move. */
    val fen: String,
    /** UCI moves: the first one is played by the opponent to set up the position. */
    val moves: List<String>,
    val rating: Int,
    val popularity: Int,
    /** Raw Lichess tags, e.g. "mateIn2". */
    val themes: List<String>,
) {
    /** The moves after the setup move: the player's at even positions, the opponent's replies at odd ones. */
    val solution: List<String> get() = moves.drop(1)

    /** How many moves the player has to find. */
    val playerMoveCount: Int get() = moves.size / 2

    /** The side to move in [fen] is the opponent. */
    val playerColor: PieceColor
        get() = if (fen.split(' ').getOrNull(1) == "b") PieceColor.WHITE else PieceColor.BLACK

    val isMate: Boolean get() = "mate" in themes
}
