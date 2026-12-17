package com.sebastianstrus.chesshub.ui.board

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.IntOffset
import com.sebastianstrus.chesshub.chess.PieceColor
import com.sebastianstrus.chesshub.chess.Position
import com.sebastianstrus.chesshub.chess.Square
import com.sebastianstrus.chesshub.data.puzzles.Puzzle
import com.sebastianstrus.chesshub.data.settings.BoardTheme
import kotlin.math.roundToInt

/** A small picture of the position a puzzle starts with, seen from the player's side. */
@Composable
fun PuzzleThumbnail(puzzle: Puzzle, modifier: Modifier = Modifier) {
    val position = remember(puzzle.fen) { Position.fromFen(puzzle.fen) }
    val style = LocalBoardStyle.current
    val images = LocalPieceImages.current
    val isFlipped = puzzle.playerColor == PieceColor.BLACK
    Spacer(
        modifier.aspectRatio(1f).drawWithCache {
            val square = size.width / 8
            val pieces = position?.pieces.orEmpty().map { (at, piece) ->
                val topLeft = BoardGeometry(square, isFlipped).topLeft(at)
                IntOffset(topLeft.x.roundToInt(), topLeft.y.roundToInt()) to
                    images.get(style.pieces, piece, square.roundToInt().coerceAtLeast(1))
            }
            onDrawBehind {
                drawSquares(style.theme)
                for ((topLeft, image) in pieces) drawImage(image, Offset(topLeft.x.toFloat(), topLeft.y.toFloat()))
            }
        },
    )
}

fun DrawScope.drawSquares(theme: BoardTheme) {
    val square = size.width / 8
    // One light background under the dark squares leaves no gaps between them.
    drawRect(Color(theme.lightSquare))
    for (row in 0..7) {
        for (column in (row + 1) % 2..7 step 2) {
            drawRect(Color(theme.darkSquare), Offset(column * square, row * square), Size(square, square))
        }
    }
}

/** Converts between squares and places on the screen. White is at the bottom unless the board is flipped. */
data class BoardGeometry(val squareSize: Float, val isFlipped: Boolean) {

    fun column(square: Square): Int = if (isFlipped) 7 - square.file else square.file

    fun row(square: Square): Int = if (isFlipped) square.rank else 7 - square.rank

    fun topLeft(square: Square): Offset = Offset(column(square) * squareSize, row(square) * squareSize)

    fun center(square: Square): Offset = topLeft(square) + Offset(squareSize / 2, squareSize / 2)

    /** The square at a point; points outside the board belong to the nearest square. */
    fun squareAt(point: Offset): Square {
        val column = (point.x / squareSize).toInt().coerceIn(0, 7)
        val row = (point.y / squareSize).toInt().coerceIn(0, 7)
        return if (isFlipped) Square.of(7 - column, row) else Square.of(column, 7 - row)
    }
}
