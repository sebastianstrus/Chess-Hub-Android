package com.sebastianstrus.chesshub.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.sebastianstrus.chesshub.R
import com.sebastianstrus.chesshub.ui.components.HubIcon
import com.sebastianstrus.chesshub.ui.theme.HubColors
import com.sebastianstrus.chesshub.ui.theme.HubType
import com.sebastianstrus.chesshub.ui.theme.Radius
import com.sebastianstrus.chesshub.ui.theme.Spacing

/** Groups the rows that belong together on one card. */
@Composable
fun SettingsSection(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(Radius.md)).background(HubColors.Surface),
        content = content,
    )
}

/** The inner margin of every settings row. */
val SettingsRowPadding = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)

@Composable
fun SettingsLabel(title: String, modifier: Modifier = Modifier, description: String? = null) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, color = HubColors.TextPrimary, style = HubType.sans(17))
        if (description != null) Text(description, color = HubColors.TextSecondary, style = HubType.sans(12))
    }
}

/** A row that opens something. */
@Composable
fun SettingsLink(
    title: String,
    onClick: () -> Unit,
    description: String? = null,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).then(SettingsRowPadding),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SettingsLabel(title, Modifier.weight(1f), description)
        trailing()
        HubIcon(R.drawable.ic_chevron_forward, 15.dp, HubColors.TextTertiary)
    }
}

@Composable
fun SettingsSwitch(title: String, isOn: Boolean, onChange: (Boolean) -> Unit, description: String? = null) {
    Row(
        Modifier
            .fillMaxWidth()
            .toggleable(isOn, role = Role.Switch, onValueChange = onChange)
            .heightIn(min = 54.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SettingsLabel(title, Modifier.weight(1f), description)
        Switch(
            checked = isOn,
            onCheckedChange = null,
            thumbContent = { Spacer(Modifier.size(SwitchDefaults.IconSize)) },
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = HubColors.Gold,
                checkedBorderColor = HubColors.Gold,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = SwitchOffColor,
                uncheckedBorderColor = SwitchOffColor,
            ),
        )
    }
}

private val SwitchOffColor = Color(0xFF39393F)

@Composable
fun SettingsDivider() = HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = HubColors.Border)
