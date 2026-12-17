package com.sebastianstrus.chesshub.ui.components

import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val GlassHighlight = Brush.verticalGradient(
    listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.06f), Color.White.copy(alpha = 0.12f)),
)

/** What lies behind a glass element, recorded so that the element can show it blurred. */
@Stable
class GlassBackdrop internal constructor(internal val layer: GraphicsLayer) {
    internal var position by mutableStateOf(Offset.Zero)
}

@Composable
fun rememberGlassBackdrop(): GlassBackdrop {
    val layer = rememberGraphicsLayer()
    return remember(layer) { GlassBackdrop(layer) }
}

/** Marks the content that shines through glass elements lying on top of it. */
fun Modifier.glassBackdrop(backdrop: GlassBackdrop): Modifier = this
    .onGloballyPositioned { backdrop.position = it.positionInRoot() }
    .drawWithContent {
        backdrop.layer.record { this@drawWithContent.drawContent() }
        drawLayer(backdrop.layer)
    }

/** Dark frosted glass on top of [backdrop]. */
@Composable
fun Modifier.frostedGlass(backdrop: GlassBackdrop, shape: Shape, blurRadius: Dp = 18.dp): Modifier {
    val blurred = rememberGraphicsLayer()
    var position by remember { mutableStateOf(Offset.Zero) }
    return this
        .onGloballyPositioned { position = it.positionInRoot() }
        .clip(shape)
        .drawBehind {
            val radius = blurRadius.toPx()
            blurred.renderEffect = BlurEffect(radius, radius, TileMode.Clamp)
            blurred.record {
                val offset = backdrop.position - position
                translate(offset.x, offset.y) { drawLayer(backdrop.layer) }
            }
            drawLayer(blurred)
            drawRect(Color(0xB32B2B31))
        }
        .border(0.75.dp, GlassHighlight, shape)
}

/** The same look without blur, for elements that always lie on a plain background. */
fun Modifier.glassSurface(shape: Shape): Modifier = this
    .clip(shape)
    .drawBehind { drawRect(Color(0xFF26262A)) }
    .border(0.75.dp, GlassHighlight, shape)

/** Dark glass that lets a picture below it shine through, for the camera and other moving pictures. */
fun Modifier.clearGlass(shape: Shape): Modifier = this
    .clip(shape)
    .drawBehind { drawRect(Color(0xA826262A)) }
    .border(0.75.dp, GlassHighlight, shape)
