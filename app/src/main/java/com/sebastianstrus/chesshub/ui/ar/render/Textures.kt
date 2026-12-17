package com.sebastianstrus.chesshub.ui.ar.render

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.opengl.GLES30.*
import android.opengl.GLUtils
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.createBitmap
import com.sebastianstrus.chesshub.R

internal object Textures {

    private const val MAX_ANISOTROPY = 0x84FE

    /**
     * Sends [image] to the graphics processor and returns its name there. The colours of a picture
     * with [isColor] are converted to linear light whenever they are read.
     */
    fun upload(image: Bitmap, isColor: Boolean = false): Int {
        val name = create(GL_TEXTURE_2D)
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR_MIPMAP_LINEAR)
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR)
        if ("GL_EXT_texture_filter_anisotropic" in glGetString(GL_EXTENSIONS).orEmpty()) {
            // Keeps pictures sharp that are seen from the side.
            glTexParameterf(GL_TEXTURE_2D, MAX_ANISOTROPY, 4f)
        }
        GLUtils.texImage2D(GL_TEXTURE_2D, 0, if (isColor) GL_SRGB8_ALPHA8 else GL_RGBA, image, 0)
        glGenerateMipmap(GL_TEXTURE_2D)
        return name
    }

    /** A new, still empty texture that does not repeat itself. It stays bound to [target]. */
    fun create(target: Int): Int {
        val name = IntArray(1)
        glGenTextures(1, name, 0)
        glBindTexture(target, name[0])
        glTexParameteri(target, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE)
        glTexParameteri(target, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE)
        return name[0]
    }

    fun bind(unit: Int, texture: Int, target: Int = GL_TEXTURE_2D) {
        glActiveTexture(GL_TEXTURE0 + unit)
        glBindTexture(target, texture)
    }
}

/** One picture with all the letters and numbers of the coordinates. */
internal class CoordinateAtlas(private val context: Context) {

    /** How large one letter is together with the space around it, in metres. */
    val tileSize = 0.009f * TILE / TEXT_SIZE

    fun file(index: Int) = tile(index, row = 0)
    fun rank(index: Int) = tile(index, row = 1)

    /** Left, top, right and bottom of a tile. */
    private fun tile(column: Int, row: Int) =
        floatArrayOf(column / 8f, row / 2f, (column + 1) / 8f, (row + 1) / 2f)

    fun draw(): Bitmap {
        val image = createBitmap(8 * TILE, 2 * TILE)
        val canvas = Canvas(image)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = TEXT_SIZE.toFloat()
            typeface = ResourcesCompat.getFont(context, R.font.inter_semibold)
        }
        val bounds = Rect()
        for (column in 0..7) {
            listOf("${'a' + column}", "${'1' + column}").forEachIndexed { row, text ->
                paint.getTextBounds(text, 0, 1, bounds)
                canvas.drawText(
                    text,
                    (column + 0.5f) * TILE - bounds.exactCenterX(),
                    (row + 0.5f) * TILE - bounds.exactCenterY(),
                    paint,
                )
            }
        }
        return image
    }

    private companion object {
        const val TILE = 128
        const val TEXT_SIZE = 84
    }
}
