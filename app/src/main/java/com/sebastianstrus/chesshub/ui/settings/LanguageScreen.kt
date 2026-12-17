package com.sebastianstrus.chesshub.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.sebastianstrus.chesshub.R
import com.sebastianstrus.chesshub.data.language.AppLanguage
import com.sebastianstrus.chesshub.di.LocalAppContainer
import com.sebastianstrus.chesshub.ui.components.HubIcon
import com.sebastianstrus.chesshub.ui.components.HubScaffold
import com.sebastianstrus.chesshub.ui.components.LocalTabBarSpace
import com.sebastianstrus.chesshub.ui.theme.HubColors
import com.sebastianstrus.chesshub.ui.theme.HubType
import com.sebastianstrus.chesshub.ui.theme.Radius
import com.sebastianstrus.chesshub.ui.theme.Spacing

/** Switches the language of the whole app at once, without a restart. */
@Composable
fun LanguageScreen(onBack: () -> Unit) {
    val languages = LocalAppContainer.current.languages
    val selected = AppLanguage.fromTag(stringResource(R.string.language_tag))
    val sorted = AppLanguage.sorted
    val list = rememberLazyListState((sorted.indexOf(selected) - 4).coerceAtLeast(0))

    HubScaffold(stringResource(R.string.settings_language), onBack) {
        LazyColumn(
            Modifier.fillMaxSize().selectableGroup(),
            state = list,
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = Spacing.md,
                bottom = LocalTabBarSpace.current.bottom + Spacing.lg,
            ),
        ) {
            itemsIndexed(sorted, key = { _, language -> language }) { index, language ->
                val top = if (index == 0) Radius.md else 0.dp
                val bottom = if (index == sorted.lastIndex) Radius.md else 0.dp
                Box(Modifier.clip(RoundedCornerShape(top, top, bottom, bottom)).background(HubColors.Surface)) {
                    LanguageRow(language, language == selected, onClick = { languages.select(language) })
                    if (index < sorted.lastIndex) {
                        HorizontalDivider(Modifier.align(Alignment.BottomCenter).padding(start = 56.dp), color = HubColors.Border)
                    }
                }
            }
        }
    }
}

@Composable
private fun LanguageRow(language: AppLanguage, isSelected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .selectable(isSelected, role = Role.RadioButton, onClick = onClick)
            .heightIn(min = 50.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(language.flag, style = HubType.sans(20))
        Text(language.nativeName, Modifier.weight(1f), color = HubColors.TextPrimary, style = HubType.sans(17))
        if (isSelected) HubIcon(R.drawable.ic_check, 22.dp, HubColors.Gold)
    }
}
