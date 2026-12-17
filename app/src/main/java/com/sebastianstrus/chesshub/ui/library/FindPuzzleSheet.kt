package com.sebastianstrus.chesshub.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sebastianstrus.chesshub.R
import com.sebastianstrus.chesshub.data.puzzles.Puzzle
import com.sebastianstrus.chesshub.ui.components.HubIcon
import com.sebastianstrus.chesshub.ui.components.HubSheet
import com.sebastianstrus.chesshub.ui.components.HubTextField
import com.sebastianstrus.chesshub.ui.theme.HubColors
import com.sebastianstrus.chesshub.ui.theme.HubType
import com.sebastianstrus.chesshub.ui.theme.Radius
import com.sebastianstrus.chesshub.ui.theme.Spacing
import com.sebastianstrus.chesshub.ui.theme.diagonalGradient

/** Opens a puzzle directly by its Lichess id. */
@Composable
fun FindPuzzleSheet(find: (String) -> Puzzle?, onFound: (Puzzle) -> Unit, onDismiss: () -> Unit) {
    var input by rememberSaveable { mutableStateOf("") }
    var unknownId by rememberSaveable { mutableStateOf<String?>(null) }
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    HubSheet(stringResource(R.string.library_find_by_id), stringResource(R.string.common_cancel), onDismiss) { close ->
        val id = input.trim()
        fun submit() {
            if (id.isEmpty()) return
            val puzzle = find(id)
            if (puzzle == null) {
                unknownId = id
            } else {
                keyboard?.hide()
                close { onFound(puzzle) }
            }
        }

        LaunchedEffect(Unit) { focus.requestFocus() }
        Column(
            Modifier.padding(horizontal = Spacing.lg).padding(top = Spacing.md, bottom = Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg),
        ) {
            Text(stringResource(R.string.library_find_by_id_body), color = HubColors.TextSecondary, style = HubType.sans(14))
            HubTextField(
                value = input,
                onValueChange = {
                    input = it
                    unknownId = null
                },
                placeholder = stringResource(R.string.library_puzzle_id),
                icon = R.drawable.ic_number,
                fieldModifier = Modifier.focusRequester(focus),
                height = 48.dp,
                border = if (unknownId == null) HubColors.Border else HubColors.Danger.copy(alpha = 0.6f),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    autoCorrectEnabled = false,
                    keyboardType = KeyboardType.Ascii,
                    imeAction = ImeAction.Go,
                ),
                onSubmit = { submit() },
            )
            unknownId?.let {
                Row(
                    Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HubIcon(R.drawable.ic_warning, 15.dp, HubColors.Danger)
                    Text(stringResource(R.string.library_not_found, it), color = HubColors.Danger, style = HubType.sans(13))
                }
            }
            Text(
                stringResource(R.string.library_search),
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (id.isEmpty()) 0.5f else 1f)
                    .clip(RoundedCornerShape(Radius.md))
                    .background(diagonalGradient(HubColors.Gold, HubColors.GoldDark))
                    .clickable(enabled = id.isNotEmpty(), role = Role.Button, onClick = ::submit)
                    .padding(Spacing.md),
                color = HubColors.Background,
                style = HubType.sans(16, HubType.SemiBold),
                textAlign = TextAlign.Center,
            )
        }
    }
}
