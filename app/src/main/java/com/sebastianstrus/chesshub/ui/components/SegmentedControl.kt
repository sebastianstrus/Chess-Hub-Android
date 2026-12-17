package com.sebastianstrus.chesshub.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.sebastianstrus.chesshub.ui.theme.HubColors
import com.sebastianstrus.chesshub.ui.theme.HubType
import com.sebastianstrus.chesshub.ui.theme.springOf

/** A row of choices of which exactly one is selected. */
@Composable
fun <T> SegmentedControl(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: @Composable (T) -> String,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(34.dp)
            .background(Color(0xFF2B2B33), CircleShape)
            .padding(2.dp),
    ) {
        val segment = maxWidth / options.size
        val position by animateDpAsState(segment * options.indexOf(selected), springOf(0.3f, 0.85f), label = "segment")
        Box(
            Modifier
                .offset { IntOffset(position.roundToPx(), 0) }
                .width(segment)
                .fillMaxHeight()
                .background(Color(0xFF5E5E69), CircleShape),
        )
        Row(Modifier.fillMaxSize().selectableGroup()) {
            for (option in options) {
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .selectable(option == selected, role = Role.RadioButton) { onSelect(option) }
                        .padding(horizontal = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    LimitedFontScale {
                        Text(
                            label(option),
                            modifier = Modifier.shrinkToFit(),
                            color = HubColors.TextPrimary,
                            style = HubType.sans(13, if (option == selected) HubType.SemiBold else HubType.Regular),
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}
