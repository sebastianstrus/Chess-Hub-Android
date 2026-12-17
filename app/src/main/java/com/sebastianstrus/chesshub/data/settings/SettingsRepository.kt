package com.sebastianstrus.chesshub.data.settings

import com.sebastianstrus.chesshub.data.storage.PersistedState
import kotlinx.coroutines.flow.StateFlow

/** The user's settings, saved on the device. */
class SettingsRepository(private val saved: PersistedState<AppSettings>) {
    val settings: StateFlow<AppSettings> get() = saved.state
    val current: AppSettings get() = saved.value

    suspend fun awaitLoaded() = saved.awaitLoaded()

    fun update(change: AppSettings.() -> AppSettings) = saved.update(change)
}
