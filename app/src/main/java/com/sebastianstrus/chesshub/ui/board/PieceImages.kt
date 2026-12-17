package com.sebastianstrus.chesshub.ui.board

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Paint
import android.util.LruCache
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.createBitmap
import com.sebastianstrus.chesshub.chess.Piece
import com.sebastianstrus.chesshub.data.settings.BoardTheme
import com.sebastianstrus.chesshub.data.settings.PieceSet
import kotlin.math.ceil

/** The board colours and the pieces the user has chosen. */
@Immutable
data class BoardStyle(val theme: BoardTheme = BoardTheme.WOOD, val pieces: PieceSet = PieceSet.CBURNETT)

val LocalBoardStyle = staticCompositionLocalOf { BoardStyle() }

val LocalPieceImages = staticCompositionLocalOf<PieceImages> { error("No PieceImages provided") }

/** A soft shadow below a piece, in pixels. */
data class PieceShadow(val blur: Float, val offset: Float, val opacity: Float) {
    /** How much larger the image has to be on every side. */
    val margin: Int get() = ceil(blur * 2 + offset).toInt()
}

/** Draws the vector pieces into bitmaps once, so that a list full of boards scrolls smoothly. */
class PieceImages(private val context: Context) {

    private data class Key(val drawable: Int, val size: Int, val shadow: PieceShadow?)

    private val cache = object : LruCache<Key, ImageBitmap>(CACHE_BYTES) {
        override fun sizeOf(key: Key, value: ImageBitmap) = value.width * value.height * 4
        override fun create(key: Key) = draw(key)
    }

    /** An image of [piece], [size] pixels wide plus the margin of the [shadow] on every side. */
    fun get(set: PieceSet, piece: Piece, size: Int, shadow: PieceShadow? = null): ImageBitmap =
        cache.get(Key(set.drawable(piece), size, shadow))

    private fun draw(key: Key): ImageBitmap {
        val drawable = context.getDrawable(key.drawable)!!
        val image = createBitmap(key.size, key.size)
        drawable.setBounds(0, 0, key.size, key.size)
        drawable.draw(Canvas(image))
        val shadow = key.shadow ?: return image.asImageBitmap()

        val margin = shadow.margin
        val result = createBitmap(key.size + 2 * margin, key.size + 2 * margin)
        val offset = IntArray(2)
        val blur = Paint().apply { maskFilter = BlurMaskFilter(shadow.blur, BlurMaskFilter.Blur.NORMAL) }
        val silhouette: Bitmap = image.extractAlpha(blur, offset)
        Canvas(result).apply {
            val black = Paint().apply { alpha = (shadow.opacity * 255).toInt() }
            drawBitmap(silhouette, margin + offset[0].toFloat(), margin + offset[1] + shadow.offset, black)
            drawBitmap(image, margin.toFloat(), margin.toFloat(), null)
        }
        return result.asImageBitmap()
    }

    private companion object {
        const val CACHE_BYTES = 24 * 1024 * 1024
    }
}
