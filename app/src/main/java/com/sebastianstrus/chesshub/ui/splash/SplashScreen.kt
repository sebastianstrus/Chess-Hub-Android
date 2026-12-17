package com.sebastianstrus.chesshub.ui.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sebastianstrus.chesshub.R
import com.sebastianstrus.chesshub.ui.components.GlowingIcon
import com.sebastianstrus.chesshub.ui.components.chessPattern
import com.sebastianstrus.chesshub.ui.components.softShadow
import com.sebastianstrus.chesshub.ui.theme.HubColors
import com.sebastianstrus.chesshub.ui.theme.HubEasing
import com.sebastianstrus.chesshub.ui.theme.HubType
import com.sebastianstrus.chesshub.ui.theme.Spacing
import com.sebastianstrus.chesshub.ui.theme.diagonalGradient
import com.sebastianstrus.chesshub.ui.theme.springOf
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * The animated opening. It stays until everything the first screen needs has been loaded.
 *
 * @param awaitData returns when the data is there.
 */
@Composable
fun SplashScreen(awaitData: suspend () -> Unit, onFinished: () -> Unit) {
    val pattern = remember { Animatable(0f) }
    val logo = remember { Animatable(0f) }
    val king = remember { Animatable(0f) }
    val text = remember { Animatable(0f) }
    val screen = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        coroutineScope {
            fun show(part: Animatable<Float, *>, after: Long, spec: AnimationSpec<Float>) = launch {
                delay(after)
                part.animateTo(1f, spec)
            }
            show(pattern, 200, tween(500, easing = HubEasing.Out))
            show(logo, 300, springOf(0.7f, 0.7f))
            show(king, 600, springOf(0.6f, 0.8f))
            show(text, 800, tween(500, easing = HubEasing.Out))
            delay(2800)
            awaitData()
            screen.animateTo(0f, tween(500, easing = HubEasing.InOut))
        }
        onFinished()
    }

    val appName = stringResource(R.string.app_name)
    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = screen.value }
            .background(HubColors.Background)
            .chessPattern { pattern.value * 0.06f }
            .clearAndSetSemantics { contentDescription = appName },
    ) {
        Spacer(
            Modifier.fillMaxSize().drawBehind {
                val glow = listOf(HubColors.Gold.copy(alpha = 0.15f * logo.value.coerceIn(0f, 1f)), HubColors.Gold.copy(alpha = 0f))
                drawCircle(Brush.radialGradient(glow, center, 200.dp.toPx()), 200.dp.toPx(), center)
            },
        )
        Column(
            Modifier.align(Alignment.Center).padding(horizontal = Spacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.lg),
        ) {
            Box(
                Modifier.graphicsLayer {
                    // Does not cut off the glow while the logo fades in.
                    compositingStrategy = CompositingStrategy.ModulateAlpha
                    alpha = logo.value.coerceIn(0f, 1f)
                    val scale = 0.7f + 0.3f * logo.value
                    scaleX = scale
                    scaleY = scale
                },
                contentAlignment = Alignment.Center,
            ) {
                Spacer(
                    Modifier
                        .size(110.dp)
                        .softShadow(CircleShape, HubColors.Gold.copy(alpha = 0.3f), softness = 20.dp, y = 8.dp)
                        .background(diagonalGradient(HubColors.SurfaceElevated, HubColors.Surface), CircleShape)
                        .border(
                            1.5.dp,
                            diagonalGradient(HubColors.GoldLight.copy(alpha = 0.8f), HubColors.GoldDark.copy(alpha = 0.3f)),
                            CircleShape,
                        ),
                )
                GlowingIcon(
                    R.drawable.ic_symbol_king,
                    size = 58.dp,
                    tint = HubColors.GoldLight,
                    glow = HubColors.Gold.copy(alpha = 0.6f),
                    softness = 8.dp,
                    modifier = Modifier.graphicsLayer {
                        compositingStrategy = CompositingStrategy.ModulateAlpha
                        alpha = king.value.coerceIn(0f, 1f)
                        translationY = -20.dp.toPx() * (1 - king.value)
                    },
                )
            }
            Column(
                Modifier.graphicsLayer {
                    alpha = text.value
                    translationY = 10.dp.toPx() * (1 - text.value)
                },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                Text(
                    stringResource(R.string.app_name_caps),
                    style = HubType.serif(36).copy(
                        brush = diagonalGradient(HubColors.GoldLight, HubColors.Gold, HubColors.GoldDark),
                        letterSpacing = 6.sp,
                        textAlign = TextAlign.Center,
                    ),
                )
                Text(
                    stringResource(R.string.app_tagline),
                    color = HubColors.TextTertiary,
                    style = HubType.sans(11, tracking = 3.sp),
                    textAlign = TextAlign.Center,
                )
            }
        }
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(bottom = Spacing.xxl)
                .graphicsLayer { alpha = text.value },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            CircularProgressIndicator(Modifier.size(18.dp), color = HubColors.Gold.copy(alpha = 0.6f), strokeWidth = 2.dp)
            Text(stringResource(R.string.puzzles_loading), color = HubColors.TextTertiary, style = HubType.sans(11, tracking = 1.sp))
        }
    }
}
