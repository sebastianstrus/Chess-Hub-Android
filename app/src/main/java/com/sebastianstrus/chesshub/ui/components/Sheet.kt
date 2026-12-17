package com.sebastianstrus.chesshub.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.sebastianstrus.chesshub.ui.theme.HubColors
import com.sebastianstrus.chesshub.ui.theme.HubType
import com.sebastianstrus.chesshub.ui.theme.Radius
import com.sebastianstrus.chesshub.ui.theme.Spacing
import kotlinx.coroutines.launch

/**
 * A panel that slides up from the bottom, with a [title] and a button that closes it.
 *
 * @param content gets a function that closes the sheet with its animation and then calls its argument.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HubSheet(
    title: String,
    closeLabel: String,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.(close: (then: () -> Unit) -> Unit) -> Unit,
) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val close: (() -> Unit) -> Unit = { then ->
        scope.launch { state.hide() }.invokeOnCompletion {
            onDismiss()
            then()
        }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        sheetMaxWidth = 640.dp,
        shape = RoundedCornerShape(topStart = Radius.xxl, topEnd = Radius.xxl),
        containerColor = HubColors.Background,
        contentColor = HubColors.TextPrimary,
        scrimColor = Color.Black.copy(alpha = 0.5f),
        dragHandle = {
            Spacer(Modifier.padding(top = 8.dp, bottom = 4.dp).size(36.dp, 5.dp).background(HubColors.TextTertiary, CircleShape))
        },
    ) {
        Box(Modifier.fillMaxWidth().padding(horizontal = Spacing.md)) {
            Box(Modifier.align(Alignment.Center).padding(horizontal = 72.dp)) { TopBarTitle(title) }
            Text(
                closeLabel,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .clip(CircleShape)
                    .clickable(role = Role.Button) { close {} }
                    .heightIn(min = 44.dp)
                    .padding(horizontal = 10.dp, vertical = 12.dp),
                color = HubColors.Gold,
                style = HubType.sans(16),
                maxLines = 1,
            )
        }
        Column(content = { content(close) })
    }
}
