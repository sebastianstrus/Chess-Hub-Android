package com.sebastianstrus.chesshub.ui.settings

import android.Manifest.permission.POST_NOTIFICATIONS
import android.text.format.DateFormat
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.TimePickerDialog
import androidx.compose.material3.TimePickerDialogDefaults
import androidx.compose.material3.TimePickerDisplayMode
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat.shouldShowRequestPermissionRationale
import com.sebastianstrus.chesshub.R
import com.sebastianstrus.chesshub.data.settings.AppSettings
import com.sebastianstrus.chesshub.ui.components.AlertButton
import com.sebastianstrus.chesshub.ui.components.HubAlert
import com.sebastianstrus.chesshub.ui.components.card
import com.sebastianstrus.chesshub.ui.openNotificationSettings
import com.sebastianstrus.chesshub.ui.theme.HubColors
import com.sebastianstrus.chesshub.ui.theme.HubType
import com.sebastianstrus.chesshub.ui.theme.Radius
import com.sebastianstrus.chesshub.ui.theme.Spacing
import java.util.Calendar

/** Turns the daily reminder on and off and asks for the permission to show notifications. */
@Composable
fun ReminderSection(settings: AppSettings, viewModel: SettingsViewModel) {
    val activity = LocalActivity.current
    val context = LocalContext.current
    var isBlocked by rememberSaveable { mutableStateOf(false) }
    var couldExplain by rememberSaveable { mutableStateOf(false) }
    var isChoosingTime by rememberSaveable { mutableStateOf(false) }

    fun canExplain() = activity != null && shouldShowRequestPermissionRationale(activity, POST_NOTIFICATIONS)
    val permission = rememberLauncherForActivityResult(RequestPermission()) { isGranted ->
        when {
            isGranted -> viewModel.setReminder(true)
            // Android did not even ask, because the user has refused before. Only the settings help now.
            !couldExplain && !canExplain() -> isBlocked = true
        }
    }

    SettingsSection {
        SettingsSwitch(
            stringResource(R.string.settings_daily_reminder),
            settings.dailyReminderEnabled,
            onChange = { isOn ->
                if (!isOn || viewModel.areNotificationsAllowed) {
                    viewModel.setReminder(isOn)
                } else {
                    couldExplain = canExplain()
                    permission.launch(POST_NOTIFICATIONS)
                }
            },
            description = stringResource(R.string.settings_daily_reminder_description),
        )
        AnimatedVisibility(settings.dailyReminderEnabled) {
            Column {
                SettingsDivider()
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SettingsLabel(stringResource(R.string.settings_reminder_time), Modifier.weight(1f))
                    Text(
                        formattedTime(settings.dailyReminderTime),
                        modifier = Modifier
                            .card(Radius.sm, HubColors.Border)
                            .clickable(role = Role.Button) { isChoosingTime = true }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        color = HubColors.TextPrimary,
                        style = HubType.sans(17),
                    )
                }
            }
        }
    }

    if (isBlocked) {
        HubAlert(
            title = stringResource(R.string.settings_notifications_denied_title),
            text = stringResource(R.string.settings_notifications_denied_body),
            confirmLabel = stringResource(R.string.settings_open_settings),
            onConfirm = context::openNotificationSettings,
            dismissLabel = stringResource(R.string.settings_cancel),
            onDismiss = { isBlocked = false },
        )
    }
    if (isChoosingTime) {
        ReminderTimeDialog(
            minuteOfDay = settings.dailyReminderTime,
            onChoose = viewModel::setReminderTime,
            onDismiss = { isChoosingTime = false },
        )
    }
}

/** The time the way the user's device writes it, with 12 or 24 hours. */
@Composable
private fun formattedTime(minuteOfDay: Int): String {
    val context = LocalContext.current
    return remember(minuteOfDay, LocalConfiguration.current) {
        val time = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, minuteOfDay / 60)
            set(Calendar.MINUTE, minuteOfDay % 60)
        }
        DateFormat.getTimeFormat(context).format(time.time)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderTimeDialog(minuteOfDay: Int, onChoose: (Int) -> Unit, onDismiss: () -> Unit) {
    val state = rememberTimePickerState(minuteOfDay / 60, minuteOfDay % 60, DateFormat.is24HourFormat(LocalContext.current))
    var mode by remember { mutableStateOf(TimePickerDisplayMode.Picker) }
    val colors = TimePickerDefaults.colors(
        clockDialColor = HubColors.Surface,
        timeSelectorSelectedContainerColor = HubColors.Gold.copy(alpha = 0.25f),
        timeSelectorSelectedContentColor = HubColors.GoldLight,
        timeSelectorUnselectedContainerColor = HubColors.Surface,
        periodSelectorSelectedContainerColor = HubColors.Gold.copy(alpha = 0.25f),
        periodSelectorSelectedContentColor = HubColors.GoldLight,
        periodSelectorBorderColor = HubColors.Border,
    )
    TimePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            AlertButton(stringResource(R.string.common_ok), HubColors.Gold) {
                onChoose(state.hour * 60 + state.minute)
                onDismiss()
            }
        },
        title = {
            Text(
                stringResource(R.string.settings_reminder_time),
                modifier = Modifier.padding(bottom = Spacing.lg),
                color = HubColors.TextSecondary,
                style = HubType.sans(14, HubType.SemiBold),
            )
        },
        modeToggleButton = {
            TimePickerDialogDefaults.DisplayModeToggle(
                onDisplayModeChange = {
                    mode = if (mode == TimePickerDisplayMode.Picker) TimePickerDisplayMode.Input else TimePickerDisplayMode.Picker
                },
                displayMode = mode,
            )
        },
        dismissButton = { AlertButton(stringResource(R.string.settings_cancel), HubColors.TextPrimary, onDismiss) },
        containerColor = HubColors.SurfaceElevated,
    ) {
        if (mode == TimePickerDisplayMode.Picker) TimePicker(state, colors = colors) else TimeInput(state, colors = colors)
    }
}
