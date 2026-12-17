package com.sebastianstrus.chesshub.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.scene.Scene
import androidx.navigation3.ui.NavDisplay
import com.sebastianstrus.chesshub.ui.components.LimitedFontScale
import com.sebastianstrus.chesshub.ui.components.LocalIsWideWindow
import com.sebastianstrus.chesshub.ui.components.LocalTabBarSpace
import com.sebastianstrus.chesshub.ui.components.TabBarSpace
import com.sebastianstrus.chesshub.ui.components.glassBackdrop
import com.sebastianstrus.chesshub.ui.components.rememberGlassBackdrop
import com.sebastianstrus.chesshub.ui.theme.HubEasing

/** Shows the screens of the [navigator] with the tab bar, and animates the way between them. */
@Composable
fun HubNavigation(navigator: Navigator) {
    val isWide = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.width.toDp() } >= 600.dp
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    CompositionLocalProvider(LocalIsWideWindow provides isWide) {
        NavDisplay(
            backStack = navigator.covers,
            onBack = navigator::back,
            entryDecorators = rememberEntryDecorators(),
            transitionSpec = { enterOnTop(isCover = targetState.isCover(navigator), isRtl) },
            popTransitionSpec = { returnBelow(isCover = initialState.isCover(navigator), isRtl) },
            predictivePopTransitionSpec = { returnBelow(isCover = initialState.isCover(navigator), isRtl) },
            entryProvider = { screen ->
                NavEntry(screen, metadata = mapOf(SCREEN to screen)) {
                    if (screen == Screen.Main) Tabs(navigator, isWide, isRtl) else ScreenContent(screen, navigator)
                }
            },
        )
    }
}

/** The selected tab. All tabs keep their state, because the entries of every tab are remembered here. */
@Composable
private fun Tabs(navigator: Navigator, isWide: Boolean, isRtl: Boolean) {
    val entries = Tab.entries.associateWith { tab ->
        rememberDecoratedNavEntries(
            backStack = navigator.stackOf(tab),
            entryDecorators = rememberEntryDecorators(),
            entryProvider = { screen -> NavEntry(screen) { ScreenContent(screen, navigator) } },
        )
    }
    val backdrop = rememberGlassBackdrop()
    val showsTabBar = navigator.stack.last().showsTabBar
    val navigationBar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomMargin = maxOf(navigationBar, 12.dp)
    val space = if (isWide) {
        TabBarSpace(isOnTop = true, bottom = navigationBar)
    } else {
        TabBarSpace(isOnTop = false, bottom = bottomMargin + BottomTabBarHeight)
    }

    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().glassBackdrop(backdrop)) {
            CompositionLocalProvider(LocalTabBarSpace provides space) {
                key(navigator.tab) {
                    NavDisplay(
                        entries = entries.getValue(navigator.tab),
                        onBack = navigator::back,
                        transitionSpec = { enterOnTop(isCover = false, isRtl) },
                        popTransitionSpec = { returnBelow(isCover = false, isRtl) },
                        predictivePopTransitionSpec = { returnBelow(isCover = false, isRtl) },
                    )
                }
            }
        }
        BackHandler(enabled = navigator.tab != Tab.HOME && navigator.stack.size == 1) { navigator.select(Tab.HOME) }

        AnimatedVisibility(
            visible = showsTabBar,
            modifier = Modifier.align(if (isWide) Alignment.TopCenter else Alignment.BottomCenter),
            enter = slideInVertically(tween(300, easing = HubEasing.Out)) { if (isWide) -it else it } + fadeIn(tween(300)),
            exit = slideOutVertically(tween(250, easing = HubEasing.In)) { if (isWide) -it else it } + fadeOut(tween(250)),
        ) {
            LimitedFontScale {
                if (isWide) {
                    TopTabBar(
                        navigator.tab,
                        navigator::select,
                        backdrop,
                        Modifier.statusBarsPadding().displayCutoutPadding().padding(top = 4.dp),
                    )
                } else {
                    BottomTabBar(
                        navigator.tab,
                        navigator::select,
                        backdrop,
                        Modifier.padding(horizontal = 21.dp).padding(bottom = bottomMargin),
                    )
                }
            }
        }
    }
}

@Composable
private fun rememberEntryDecorators(): List<NavEntryDecorator<Screen>> = listOf(
    rememberSaveableStateHolderNavEntryDecorator(),
    rememberViewModelStoreNavEntryDecorator(),
)

// region Transitions

private const val SCREEN = "screen"

/** The first screen above the tabs slides in from the bottom; whatever it opens comes from the side. */
private fun Scene<Screen>.isCover(navigator: Navigator): Boolean {
    val screen = entries.lastOrNull()?.metadata?.get(SCREEN)
    return screen == Screen.Paywall || screen == Screen.Introduction || navigator.covers.indexOf(screen) == 1
}

private fun <T> duration(isCover: Boolean): FiniteAnimationSpec<T> = tween(if (isCover) 450 else 380, easing = HubEasing.Navigation)

private fun AnimatedContentTransitionScope<*>.enterOnTop(isCover: Boolean, isRtl: Boolean): ContentTransform {
    val spec = duration<IntOffset>(isCover)
    return if (isCover) {
        slideInVertically(spec) { it } togetherWith ExitTransition.KeepUntilTransitionsFinished
    } else {
        slideInHorizontally(spec) { it.towardsEnd(isRtl) } togetherWith
            slideOutHorizontally(spec) { -(it * PARALLAX).toInt().towardsEnd(isRtl) }
    }
}

private fun AnimatedContentTransitionScope<*>.returnBelow(isCover: Boolean, isRtl: Boolean): ContentTransform {
    val spec = duration<IntOffset>(isCover)
    return if (isCover) {
        EnterTransition.None togetherWith slideOutVertically(spec) { it }
    } else {
        slideInHorizontally(spec) { -(it * PARALLAX).toInt().towardsEnd(isRtl) } togetherWith
            slideOutHorizontally(spec) { it.towardsEnd(isRtl) }
    }
}

/** How far the screen below moves, compared to the one sliding over it. */
private const val PARALLAX = 0.3f

private fun Int.towardsEnd(isRtl: Boolean) = if (isRtl) -this else this

// endregion
