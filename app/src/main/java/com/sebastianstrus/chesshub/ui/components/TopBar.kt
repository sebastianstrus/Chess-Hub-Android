package com.sebastianstrus.chesshub.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sebastianstrus.chesshub.R
import com.sebastianstrus.chesshub.ui.theme.HubColors
import com.sebastianstrus.chesshub.ui.theme.HubType

/** How the floating tab bar shares the window with the current screen. */
@Immutable
data class TabBarSpace(
    /** On tablets the tabs float in the middle of the top row, so titles have to move below them. */
    val isOnTop: Boolean = false,
    /** What the tab bar and the system bars cover at the bottom. Scrolling content ends above it. */
    val bottom: Dp = 0.dp,
)

val LocalTabBarSpace = compositionLocalOf { TabBarSpace() }

/** Tablets and unfolded foldables. */
val LocalIsWideWindow = compositionLocalOf { false }

/** The bar at the top of a screen, with a centred [title] between two groups of buttons. */
@Composable
fun TopBar(
    modifier: Modifier = Modifier,
    windowInsets: WindowInsets = WindowInsets.safeDrawing,
    start: @Composable RowScope.() -> Unit = {},
    end: @Composable RowScope.() -> Unit = {},
    title: (@Composable () -> Unit)? = null,
) {
    val isTitleBelow = LocalTabBarSpace.current.isOnTop
    val sidePadding = if (LocalIsWideWindow.current) 12.dp else 20.dp
    Column(
        modifier
            .fillMaxWidth()
            .windowInsetsPadding(windowInsets.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Layout(
            content = {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), content = start)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), content = end)
                if (!isTitleBelow && title != null) LimitedFontScale(title)
            },
            modifier = Modifier.fillMaxWidth().height(52.dp).padding(horizontal = sidePadding),
        ) { measurables, constraints ->
            val loose = constraints.copy(minWidth = 0, minHeight = 0)
            val startButtons = measurables[0].measure(loose)
            val endButtons = measurables[1].measure(loose)
            // The title stays in the middle of the screen and never runs into the buttons.
            val reserved = 2 * (maxOf(startButtons.width, endButtons.width) + 10.dp.roundToPx())
            val titleWidth = (constraints.maxWidth - reserved).coerceAtLeast(0)
            val titles = measurables.drop(2).map { it.measure(loose.copy(maxWidth = titleWidth)) }
            layout(constraints.maxWidth, constraints.maxHeight) {
                fun centerY(height: Int) = (constraints.maxHeight - height) / 2
                startButtons.placeRelative(0, centerY(startButtons.height))
                endButtons.placeRelative(constraints.maxWidth - endButtons.width, centerY(endButtons.height))
                titles.forEach { it.placeRelative((constraints.maxWidth - it.width) / 2, centerY(it.height)) }
            }
        }
        if (isTitleBelow && title != null) {
            Box(Modifier.height(48.dp).padding(horizontal = 20.dp), contentAlignment = Alignment.Center) {
                LimitedFontScale(title)
            }
        }
    }
}

@Composable
fun TopBarTitle(text: String) {
    Text(
        text,
        modifier = Modifier.shrinkToFit().semantics { heading() },
        color = HubColors.TextPrimary,
        style = HubType.sans(17, HubType.SemiBold),
        textAlign = TextAlign.Center,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
fun BackButton(onClick: () -> Unit, isClear: Boolean = false) =
    GlassButton(R.drawable.ic_chevron_back, stringResource(R.string.action_back), onClick, isClear = isClear)

/** Keeps the clock and the icons of the status bar readable while content scrolls below them. */
@Composable
fun StatusBarScrim(isVisible: () -> Boolean) {
    val opacity by animateFloatAsState(if (isVisible()) 1f else 0f, label = "scrim")
    Spacer(
        Modifier
            .fillMaxWidth()
            .windowInsetsTopHeight(WindowInsets.statusBars)
            .graphicsLayer { alpha = opacity }
            .background(
                Brush.verticalGradient(
                    0f to HubColors.Background.copy(alpha = 0.9f),
                    0.6f to HubColors.Background.copy(alpha = 0.7f),
                    1f to HubColors.Background.copy(alpha = 0f),
                ),
            ),
    )
}
