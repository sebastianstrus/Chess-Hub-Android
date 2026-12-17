package com.sebastianstrus.chesshub.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActionScope
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sebastianstrus.chesshub.R
import com.sebastianstrus.chesshub.ui.theme.HubColors
import com.sebastianstrus.chesshub.ui.theme.HubType
import com.sebastianstrus.chesshub.ui.theme.Spacing

/** A pill with an icon, one line of text and a button that clears it. */
@Composable
fun HubTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    @DrawableRes icon: Int,
    modifier: Modifier = Modifier,
    fieldModifier: Modifier = Modifier,
    height: Dp = 44.dp,
    border: Color = HubColors.Border,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    onSubmit: KeyboardActionScope.() -> Unit,
) {
    val style = HubType.sans(15)
    Row(
        modifier.fillMaxWidth().heightIn(min = height).card(radius = 100.dp, border = border).padding(horizontal = Spacing.md),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HubIcon(icon, 19.dp, HubColors.TextTertiary)
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = fieldModifier.weight(1f).padding(vertical = 10.dp),
            textStyle = style.copy(color = HubColors.TextPrimary),
            singleLine = true,
            cursorBrush = SolidColor(HubColors.Gold),
            keyboardOptions = keyboardOptions,
            keyboardActions = KeyboardActions(onAny = onSubmit),
            decorationBox = { field ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) {
                        Text(
                            placeholder,
                            color = HubColors.TextTertiary,
                            style = style,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    field()
                }
            },
        )
        if (value.isNotEmpty()) {
            HubIcon(
                R.drawable.ic_close_circle,
                18.dp,
                HubColors.TextTertiary,
                Modifier.clickable(role = Role.Button) { onValueChange("") },
                contentDescription = stringResource(R.string.action_close),
            )
        }
    }
}
