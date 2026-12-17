package com.sebastianstrus.chesshub.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.sebastianstrus.chesshub.appContainer
import kotlinx.coroutines.launch

/** Shows the daily reminder, and sets its alarm again after a restart, an update or a change of the clock. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val container = context.appContainer
        val result = goAsync()
        container.scope.launch {
            try {
                container.settings.awaitLoaded()
                val settings = container.settings.current
                if (settings.dailyReminderEnabled) {
                    container.dailyReminder.update(settings)
                    if (intent.action == DailyReminder.ACTION_REMIND) container.dailyReminder.show()
                }
            } finally {
                result.finish()
            }
        }
    }
}
