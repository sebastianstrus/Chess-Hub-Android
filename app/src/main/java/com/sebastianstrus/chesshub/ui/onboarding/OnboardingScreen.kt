package com.sebastianstrus.chesshub.ui.onboarding

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.toUpperCase
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sebastianstrus.chesshub.R
import com.sebastianstrus.chesshub.ui.components.GlowingIcon
import com.sebastianstrus.chesshub.ui.components.HubIcon
import com.sebastianstrus.chesshub.ui.components.WholeWords
import com.sebastianstrus.chesshub.ui.components.card
import com.sebastianstrus.chesshub.ui.components.chessPattern
import com.sebastianstrus.chesshub.ui.components.softShadow
import com.sebastianstrus.chesshub.ui.theme.HubColors
import com.sebastianstrus.chesshub.ui.theme.HubEasing
import com.sebastianstrus.chesshub.ui.theme.HubType
import com.sebastianstrus.chesshub.ui.theme.Spacing
import com.sebastianstrus.chesshub.ui.theme.diagonalGradient
import com.sebastianstrus.chesshub.ui.theme.springOf
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private class IntroPage(
    @param:DrawableRes val symbol: Int,
    @param:StringRes val title: Int,
    @param:StringRes val subtitle: Int,
    @param:StringRes val body: Int,
    val accent: Color,
    val features: List<Int>,
)

private val pages = listOf(
    IntroPage(
        R.drawable.ic_symbol_king_outline,
        R.string.onboarding_welcome_title, R.string.onboarding_welcome_subtitle, R.string.onboarding_welcome_body,
        HubColors.Gold,
        listOf(R.string.paywall_feature_puzzles, R.string.paywall_feature_category_count, R.string.paywall_feature_difficulty),
    ),
    IntroPage(
        R.drawable.ic_symbol_knight,
        R.string.onboarding_train_title, R.string.onboarding_train_subtitle, R.string.onboarding_train_body,
        Color(0xFFA0B8D0),
        listOf(R.string.rush_mate_challenges, R.string.paywall_feature_rush_time, R.string.paywall_feature_solutions),
    ),
    IntroPage(
        R.drawable.ic_symbol_queen,
        R.string.onboarding_favorites_title, R.string.onboarding_favorites_subtitle, R.string.onboarding_favorites_body,
        Color(0xFFE07080),
        listOf(R.string.paywall_feature_save, R.string.paywall_feature_save_body, R.string.paywall_feature_progress),
    ),
)

/** Three slides that introduce the app. */
@Composable
fun OnboardingScreen(onFinished: () -> Unit) {
    val pager = rememberPagerState { pages.size }
    val scope = rememberCoroutineScope()
    val isLastPage = pager.currentPage == pages.lastIndex
    val accent by animateColorAsState(pages[pager.currentPage].accent, tween(300), label = "accent")

    BoxWithConstraints(
        Modifier.fillMaxSize().background(HubColors.Background).chessPattern(0.04f).safeDrawingPadding(),
    ) {
        val isCompact = maxHeight < 700.dp
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            SkipButton(
                isVisible = !isLastPage,
                onClick = onFinished,
                modifier = Modifier
                    .align(Alignment.End)
                    .padding(horizontal = Spacing.lg)
                    .padding(top = if (isCompact) Spacing.sm else Spacing.lg),
            )
            HorizontalPager(pager, Modifier.weight(1f).fillMaxWidth()) { IntroPage(pages[it], isCompact) }
            Column(
                Modifier
                    .widthIn(max = 560.dp)
                    .padding(horizontal = Spacing.lg)
                    .padding(bottom = if (isCompact) Spacing.lg else Spacing.xl),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (isCompact) Spacing.md else Spacing.xl),
            ) {
                PageDots(pager.currentPage)
                ContinueButton(
                    text = stringResource(if (isLastPage) R.string.onboarding_start else R.string.common_continue),
                    icon = if (isLastPage) R.drawable.ic_check else R.drawable.ic_arrow_forward,
                    accent = accent,
                    height = if (isCompact) 48.dp else 56.dp,
                    onClick = {
                        if (isLastPage) {
                            onFinished()
                        } else {
                            scope.launch { pager.animateScrollToPage(pager.currentPage + 1, animationSpec = springOf(0.5f, 0.8f)) }
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun SkipButton(isVisible: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val opacity by animateFloatAsState(if (isVisible) 1f else 0f, label = "skip")
    Text(
        stringResource(R.string.common_skip),
        modifier = modifier
            .graphicsLayer { alpha = opacity }
            .card(radius = 100.dp)
            .clickable(enabled = isVisible, role = Role.Button, onClick = onClick)
            .padding(horizontal = Spacing.md, vertical = Spacing.sm),
        color = HubColors.TextTertiary,
        style = HubType.sans(14),
    )
}

@Composable
private fun PageDots(current: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        pages.forEachIndexed { index, page ->
            val width by animateDpAsState(if (index == current) 24.dp else 8.dp, springOf(0.4f, 0.7f), label = "dot")
            val color by animateColorAsState(if (index == current) page.accent else HubColors.Border, label = "dot colour")
            Spacer(Modifier.size(width, 8.dp).background(color, CircleShape))
        }
    }
}

@Composable
private fun ContinueButton(text: String, @DrawableRes icon: Int, accent: Color, height: Dp, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = height)
            .softShadow(CircleShape, accent.copy(alpha = 0.4f), softness = 16.dp, y = 6.dp)
            .clip(CircleShape)
            .background(HubColors.Background)
            .background(Brush.horizontalGradient(listOf(accent, accent.copy(alpha = 0.7f))))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = Spacing.lg, vertical = Spacing.sm),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, color = HubColors.Background, style = HubType.sans(17, HubType.SemiBold), textAlign = TextAlign.Center)
        HubIcon(icon, 18.dp, HubColors.Background)
    }
}

@Composable
private fun IntroPage(page: IntroPage, isCompact: Boolean) {
    val appeared = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(100)
        appeared.animateTo(1f, springOf(0.6f, 0.8f))
    }
    val gap = if (isCompact) Spacing.md else Spacing.lg

    Column(
        // Large font sizes may need more room than the screen has.
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = Spacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Emblem(
            page = page,
            isCompact = isCompact,
            modifier = Modifier.graphicsLayer {
                // Does not cut off the glow while the emblem fades in.
                compositingStrategy = CompositingStrategy.ModulateAlpha
                val scale = 0.8f + 0.2f * appeared.value
                scaleX = scale
                scaleY = scale
                alpha = appeared.value.coerceIn(0f, 1f)
            },
        )
        Spacer(Modifier.height(gap))
        Column(
            Modifier
                .widthIn(max = 560.dp)
                .padding(horizontal = if (isCompact) Spacing.lg else Spacing.xl)
                .graphicsLayer {
                    translationY = 20.dp.toPx() * (1 - appeared.value)
                    alpha = appeared.value.coerceIn(0f, 1f)
                },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (isCompact) Spacing.sm else Spacing.md),
        ) {
            val title = HubType.serif(if (isCompact) 24 else 34).copy(lineHeight = if (isCompact) 30.sp else 44.sp)
            Text(
                stringResource(page.title),
                color = HubColors.TextPrimary,
                autoSize = WholeWords(title.fontSize),
                style = title,
                textAlign = TextAlign.Center,
            )
            Text(
                stringResource(page.subtitle).toUpperCase(Locale.current),
                color = page.accent,
                style = HubType.sans(if (isCompact) 11 else 13, HubType.SemiBold, tracking = 2.sp),
                textAlign = TextAlign.Center,
            )
            Text(
                stringResource(page.body),
                modifier = Modifier.padding(top = Spacing.xs),
                color = HubColors.TextSecondary,
                style = HubType.sans(if (isCompact) 13 else 15).copy(lineHeight = if (isCompact) 19.sp else 23.sp),
                textAlign = TextAlign.Center,
            )
        }
        Spacer(Modifier.height(gap))
        Column(
            Modifier.widthIn(max = 560.dp).padding(horizontal = Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(if (isCompact) Spacing.xs else Spacing.sm),
        ) {
            page.features.forEachIndexed { index, feature -> Feature(stringResource(feature), index, page.accent, isCompact) }
        }
    }
}

/** The chess piece in its circle. */
@Composable
private fun Emblem(page: IntroPage, isCompact: Boolean, modifier: Modifier) {
    val accent = page.accent
    val glow = if (isCompact) 108.dp else 144.dp
    Box(
        modifier
            .size(if (isCompact) 120.dp else 160.dp)
            .border(1.dp, accent.copy(alpha = 0.15f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Spacer(
            Modifier
                .size(glow)
                .background(Brush.radialGradient(listOf(accent.copy(alpha = 0.15f), accent.copy(alpha = 0f))), CircleShape),
        )
        Box(
            Modifier
                .size(if (isCompact) 80.dp else 104.dp)
                .softShadow(CircleShape, accent.copy(alpha = 0.3f), softness = 24.dp, y = 8.dp)
                .background(HubColors.SurfaceElevated, CircleShape)
                .border(1.5.dp, diagonalGradient(accent.copy(alpha = 0.6f), accent.copy(alpha = 0.1f)), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            GlowingIcon(page.symbol, if (isCompact) 40.dp else 54.dp, accent, glow = accent.copy(alpha = 0.5f), softness = 8.dp)
        }
    }
}

@Composable
private fun Feature(text: String, index: Int, accent: Color, isCompact: Boolean) {
    val appeared = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(300L + index * 80)
        appeared.animateTo(1f, tween(400, easing = HubEasing.Out))
    }
    Row(
        Modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = appeared.value
                translationY = 10.dp.toPx() * (1 - appeared.value)
            }
            .card()
            .padding(horizontal = if (isCompact) Spacing.md else Spacing.lg, vertical = if (isCompact) 6.dp else 8.dp),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HubIcon(R.drawable.ic_check_circle, if (isCompact) 16.dp else 18.dp, accent)
        Text(text, color = HubColors.TextSecondary, style = HubType.sans(if (isCompact) 13 else 14))
    }
}
