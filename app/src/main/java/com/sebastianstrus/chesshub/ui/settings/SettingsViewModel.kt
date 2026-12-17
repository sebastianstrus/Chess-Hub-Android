package com.sebastianstrus.chesshub.ui.settings

import androidx.lifecycle.ViewModel
import com.sebastianstrus.chesshub.billing.PremiumRepository
import com.sebastianstrus.chesshub.data.settings.AppSettings
import com.sebastianstrus.chesshub.data.settings.SettingsRepository
import com.sebastianstrus.chesshub.notifications.DailyReminder
import kotlinx.coroutines.flow.StateFlow

class SettingsViewModel(
    private val repository: SettingsRepository,
    private val reminder: DailyReminder,
    premium: PremiumRepository,
) : ViewModel() {

    val settings: StateFlow<AppSettings> = repository.settings
    val isPremium: StateFlow<Boolean> = premium.isPremium

    val areNotificationsAllowed: Boolean get() = reminder.isAllowed

    fun update(change: AppSettings.() -> AppSettings) = repository.update(change)

    fun setReminder(enabled: Boolean) {
        repository.update { copy(dailyReminderEnabled = enabled) }
        reminder.update(repository.current)
    }

    fun setReminderTime(minuteOfDay: Int) {
        repository.update { copy(dailyReminderTime = minuteOfDay) }
        reminder.update(repository.current)
    }
}
