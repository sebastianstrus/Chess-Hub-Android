package com.sebastianstrus.chesshub.ui.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sebastianstrus.chesshub.ui.components.GlassBackdrop
import com.sebastianstrus.chesshub.ui.components.HubIcon
import com.sebastianstrus.chesshub.ui.components.frostedGlass
import com.sebastianstrus.chesshub.ui.theme.HubColors
import com.sebastianstrus.chesshub.ui.theme.HubType
import com.sebastianstrus.chesshub.ui.theme.springOf

private val SelectionColor = Color(0xB8101014)

val BottomTabBarHeight = 60.dp

/** Icons with labels, floating above the bottom edge of a phone. */
@Composable
fun BottomTabBar(selected: Tab, onSelect: (Tab) -> Unit, backdrop: GlassBackdrop, modifier: Modifier = Modifier) {
    BoxWithConstraints(
        modifier
            .widthIn(max = 420.dp)
            .height(BottomTabBarHeight)
            .frostedGlass(backdrop, CircleShape),
    ) {
        val cell = (maxWidth - 8.dp) / Tab.entries.size
        val position by animateDpAsState(4.dp + cell * selected.ordinal, springOf(0.35f, 0.8f), label = "selected tab")
        Box(
            Modifier
                .offset { IntOffset(position.roundToPx(), 0) }
                .padding(vertical = 4.dp)
                .width(cell)
                .fillMaxHeight()
                .background(SelectionColor, CircleShape),
        )
        Row(Modifier.fillMaxSize().padding(4.dp).selectableGroup()) {
            for (tab in Tab.entries) {
                val color by animateColorAsState(if (tab == selected) HubColors.Gold else Color.White, label = "tab colour")
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .selectable(tab == selected, role = Role.Tab) { onSelect(tab) }
                        .padding(horizontal = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    HubIcon(tab.icon, 25.dp, color)
                    Text(
                        stringResource(tab.title),
                        color = color,
                        style = HubType.sans(10, HubType.SemiBold).copy(textAlign = TextAlign.Center),
                        maxLines = 1,
                        softWrap = false,
                        autoSize = TextAutoSize.StepBased(minFontSize = 7.sp, maxFontSize = 10.sp, stepSize = 0.5.sp),
                    )
                }
            }
        }
    }
}

val TopTabBarHeight = 44.dp

/** Labels only, floating at the top of a tablet. */
@Composable
fun TopTabBar(selected: Tab, onSelect: (Tab) -> Unit, backdrop: GlassBackdrop, modifier: Modifier = Modifier) {
    Row(
        modifier
            .height(TopTabBarHeight)
            .frostedGlass(backdrop, CircleShape)
            .padding(4.dp)
            .selectableGroup(),
    ) {
        for (tab in Tab.entries) {
            val isSelected = tab == selected
            val color by animateColorAsState(if (isSelected) HubColors.Gold else Color.White, label = "tab colour")
            val background by animateColorAsState(if (isSelected) SelectionColor else Color.Transparent, label = "tab background")
            Box(
                Modifier
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(background)
                    .selectable(isSelected, role = Role.Tab) { onSelect(tab) }
                    .padding(horizontal = 18.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(stringResource(tab.title), color = color, style = HubType.sans(16, HubType.SemiBold), maxLines = 1)
            }
        }
    }
}
