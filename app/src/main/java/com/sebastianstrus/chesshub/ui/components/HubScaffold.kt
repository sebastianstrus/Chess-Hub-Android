package com.sebastianstrus.chesshub.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sebastianstrus.chesshub.ui.theme.HubColors
import com.sebastianstrus.chesshub.ui.theme.HubType
import com.sebastianstrus.chesshub.ui.theme.Spacing

/** A screen that is opened from another one: a bar with the title and a way back, above the [content]. */
@Composable
fun HubScaffold(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable () -> Unit,
) {
    Column(modifier.fillMaxSize().background(HubColors.Background)) {
        TopBar(start = { BackButton(onBack) }, end = actions, title = { TopBarTitle(title) })
        Box(Modifier.weight(1f)) { content() }
    }
}

/** A list below a large title, which moves into the bar when the list is scrolled. */
@Composable
fun LargeTitleScaffold(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    list: LazyListState = rememberLazyListState(),
    margin: Dp = Spacing.lg,
    gap: Dp = Spacing.md,
    actions: @Composable RowScope.() -> Unit = {},
    content: LazyListScope.() -> Unit,
) {
    val isTitleGone by remember(list) {
        derivedStateOf { list.firstVisibleItemIndex > 0 || list.firstVisibleItemScrollOffset > list.titleHeight * 0.7f }
    }
    val opacity by animateFloatAsState(if (isTitleGone) 1f else 0f, label = "title")
    // On tablets the selected tab, which is always visible, already has the same name.
    val isTitleNeeded = !LocalTabBarSpace.current.isOnTop

    Column(modifier.fillMaxSize().background(HubColors.Background)) {
        TopBar(
            start = { if (onBack != null) BackButton(onBack) },
            end = actions,
            title = if (isTitleNeeded) {
                { Box(Modifier.graphicsLayer { alpha = opacity }) { TopBarTitle(title) } }
            } else {
                null
            },
        )
        Box(Modifier.weight(1f)) {
            LazyColumn(
                state = list,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = margin,
                    end = margin,
                    bottom = LocalTabBarSpace.current.bottom + Spacing.xl,
                ),
                verticalArrangement = Arrangement.spacedBy(gap),
            ) {
                item(key = TITLE) {
                    val style = HubType.sans(34, HubType.Bold)
                    Text(
                        title,
                        modifier = Modifier
                            .offset(x = 20.dp - margin)
                            .heightIn(min = if (isTitleNeeded) 48.dp else 58.dp)
                            .wrapContentHeight(Alignment.CenterVertically)
                            .semantics { heading() },
                        color = HubColors.TextPrimary,
                        autoSize = WholeWords(style.fontSize),
                        style = style,
                    )
                }
                content()
            }
            ScrollEdge(isVisible = { list.canScrollBackward })
        }
    }
}

private const val TITLE = "title"

private val LazyListState.titleHeight: Int
    get() = layoutInfo.visibleItemsInfo.firstOrNull { it.key == TITLE }?.size ?: 0

/** Lets content fade out below the bar instead of cutting it off. */
@Composable
fun ScrollEdge(isVisible: () -> Boolean) {
    val opacity by animateFloatAsState(if (isVisible()) 1f else 0f, label = "scroll edge")
    Spacer(
        Modifier
            .fillMaxWidth()
            .height(16.dp)
            .graphicsLayer { alpha = opacity }
            .background(Brush.verticalGradient(listOf(HubColors.Background, HubColors.Background.copy(alpha = 0f)))),
    )
}
