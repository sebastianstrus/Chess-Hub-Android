package com.sebastianstrus.chesshub.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sebastianstrus.chesshub.BuildConfig
import com.sebastianstrus.chesshub.R
import com.sebastianstrus.chesshub.data.language.AppLanguage
import com.sebastianstrus.chesshub.ui.components.HubIcon
import com.sebastianstrus.chesshub.ui.components.LargeTitleScaffold
import com.sebastianstrus.chesshub.ui.components.card
import com.sebastianstrus.chesshub.ui.hubViewModel
import com.sebastianstrus.chesshub.ui.navigation.Screen
import com.sebastianstrus.chesshub.ui.openPlayStore
import com.sebastianstrus.chesshub.ui.theme.HubColors
import com.sebastianstrus.chesshub.ui.theme.HubType
import com.sebastianstrus.chesshub.ui.theme.Spacing
import com.sebastianstrus.chesshub.ui.theme.diagonalGradient

@Composable
fun SettingsScreen(onOpen: (Screen) -> Unit, onCover: (Screen) -> Unit) {
    val viewModel = hubViewModel { SettingsViewModel(settings, dailyReminder, premium) }
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val isPremium by viewModel.isPremium.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LargeTitleScaffold(stringResource(R.string.tab_settings), margin = 20.dp, gap = 20.dp) {
        item(key = "premium") {
            if (isPremium) PremiumActiveCard() else UpgradeCard(onClick = { onCover(Screen.Paywall) })
        }
        item(key = "statistics") {
            SettingsSection {
                SettingsLink(
                    stringResource(R.string.settings_statistics),
                    onClick = { onOpen(Screen.Statistics) },
                    description = stringResource(R.string.settings_statistics_description),
                )
            }
        }
        item(key = "reminder") { ReminderSection(settings, viewModel) }
        item(key = "sound") {
            SettingsSection {
                SettingsSwitch(
                    stringResource(R.string.settings_sound),
                    settings.soundEnabled,
                    onChange = { viewModel.update { copy(soundEnabled = it) } },
                    description = stringResource(R.string.settings_sound_description),
                )
                AnimatedVisibility(settings.soundEnabled) {
                    Column {
                        SettingsDivider()
                        SettingsSwitch(
                            stringResource(R.string.settings_sound_failure),
                            settings.failureSoundEnabled,
                            onChange = { viewModel.update { copy(failureSoundEnabled = it) } },
                        )
                        SettingsSwitch(
                            stringResource(R.string.settings_sound_success),
                            settings.successSoundEnabled,
                            onChange = { viewModel.update { copy(successSoundEnabled = it) } },
                        )
                    }
                }
            }
        }
        item(key = "auto-advance") {
            SettingsSection {
                SettingsSwitch(
                    stringResource(R.string.settings_auto_advance),
                    settings.autoAdvance,
                    onChange = { viewModel.update { copy(autoAdvance = it) } },
                    description = stringResource(R.string.settings_auto_advance_description),
                )
            }
        }
        item(key = "board") {
            BoardThemeSection(settings.boardTheme, onSelect = { viewModel.update { copy(boardTheme = it) } })
        }
        item(key = "pieces") {
            PieceSetSection(settings.pieceSet, settings.boardTheme, onSelect = { viewModel.update { copy(pieceSet = it) } })
        }
        item(key = "language") {
            val language = AppLanguage.fromTag(stringResource(R.string.language_tag))
            SettingsSection {
                SettingsLink(
                    stringResource(R.string.settings_language),
                    onClick = { onOpen(Screen.Language) },
                    description = stringResource(R.string.settings_language_description),
                    trailing = {
                        Text("${language.flag}  ${language.nativeName}", color = HubColors.TextSecondary, style = HubType.sans(15))
                    },
                )
            }
        }
        item(key = "introduction") {
            SettingsSection {
                SettingsLink(
                    stringResource(R.string.settings_intro),
                    onClick = { onCover(Screen.Introduction) },
                    description = stringResource(R.string.settings_intro_description),
                )
            }
        }
        item(key = "rate") {
            SettingsSection {
                SettingsLink(
                    stringResource(R.string.settings_rate_app),
                    onClick = context::openPlayStore,
                    description = stringResource(R.string.settings_rate_app_description),
                    trailing = { HubIcon(R.drawable.ic_star, 18.dp, HubColors.Gold) },
                )
            }
        }
        item(key = "credits") {
            SettingsSection {
                SettingsLink(stringResource(R.string.settings_attributions), onClick = { onOpen(Screen.Credits) })
            }
        }
        item(key = "version") {
            SettingsSection {
                SettingsLabel(
                    stringResource(R.string.settings_version),
                    SettingsRowPadding,
                    description = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                )
            }
        }
    }
}

// region Premium

@Composable
private fun PremiumActiveCard() {
    SettingsSection {
        Row(
            SettingsRowPadding,
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(40.dp).card(20.dp, HubColors.Gold.copy(alpha = 0.15f), HubColors.Gold.copy(alpha = 0.4f)),
                contentAlignment = Alignment.Center,
            ) {
                HubIcon(R.drawable.ic_crown, 20.dp, HubColors.Gold)
            }
            SettingsLabel(
                stringResource(R.string.paywall_active_title),
                description = stringResource(R.string.paywall_active_body),
            )
        }
    }
}

@Composable
private fun UpgradeCard(onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .card(color = HubColors.Surface, border = HubColors.Gold.copy(alpha = 0.35f))
            .clickable(onClick = onClick)
            .padding(Spacing.md),
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(44.dp).background(diagonalGradient(HubColors.GoldLight, HubColors.Gold), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            HubIcon(R.drawable.ic_crown, 23.dp, HubColors.Background)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                stringResource(R.string.paywall_upgrade),
                color = HubColors.TextPrimary,
                style = HubType.sans(16, HubType.SemiBold),
            )
            Text(stringResource(R.string.paywall_unlock_all), color = HubColors.TextSecondary, style = HubType.sans(12))
        }
        HubIcon(R.drawable.ic_chevron_forward, 15.dp, HubColors.TextTertiary)
    }
}

// endregion
