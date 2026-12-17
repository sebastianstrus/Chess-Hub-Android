package com.sebastianstrus.chesshub.ui.theme

import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.sebastianstrus.chesshub.R
import java.util.Locale
import kotlin.math.exp

private val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
)

@OptIn(ExperimentalTextApi::class)
private val StixTwoText = FontFamily(
    listOf(FontWeight.SemiBold, FontWeight.Bold).map { weight ->
        Font(R.font.stix_two_text, weight, variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)))
    },
)

/**
 * Text styles. Sizes follow the iOS app. Scripts that the bundled fonts do not cover, such as Arabic
 * or Chinese, fall back to the fonts of the device.
 */
object HubType {
    val Regular = FontWeight.Normal
    val SemiBold = FontWeight.SemiBold
    val Bold = FontWeight.Bold

    /** @param tracking extra space between the letters, for short labels in capitals. */
    fun sans(size: Int, weight: FontWeight = Regular, tracking: TextUnit? = null) = TextStyle(
        fontFamily = Inter,
        fontSize = size.sp,
        fontWeight = weight,
        letterSpacing = when (Locale.getDefault().language) {
            in connectedScripts -> 0.em
            in foreignScripts -> tracking ?: 0.em
            else -> tracking ?: interTracking(size)
        },
    )

    /** Headings. The font is drawn a little larger because its letters are smaller than those of New York. */
    fun serif(size: Int, weight: FontWeight = Bold) = TextStyle(
        fontFamily = StixTwoText,
        fontSize = (size * 1.05f).sp,
        fontWeight = weight,
        lineHeight = 1.14.em,
        lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
    )

    /** Figures that all have the same width, so that counting does not make them jump. */
    fun mono(size: Int, weight: FontWeight = Regular) =
        sans(size, weight, tracking = 0.em).copy(fontFeatureSettings = "tnum, zero")

    /** Languages whose letters hang together, so that nothing may come between them. */
    private val connectedScripts = setOf("ar", "bn", "hi", "mr", "pa", "ur")

    /** Languages that are written with other letters than those of Inter. */
    private val foreignScripts = setOf("gu", "he", "iw", "ja", "kn", "ko", "ml", "or", "ta", "te", "th", "zh")

    /** Inter needs wider letter spacing at small sizes and tighter spacing at large ones. */
    private fun interTracking(size: Int): TextUnit = (-0.0223 + 0.185 * exp(-0.1745 * size)).em
}
