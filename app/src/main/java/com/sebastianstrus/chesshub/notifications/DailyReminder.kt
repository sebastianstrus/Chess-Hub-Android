package com.sebastianstrus.chesshub.notifications

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.sebastianstrus.chesshub.MainActivity
import com.sebastianstrus.chesshub.R
import com.sebastianstrus.chesshub.data.settings.AppSettings
import com.sebastianstrus.chesshub.ui.navigation.DeepLink
import java.time.LocalTime
import java.time.ZonedDateTime

/** Reminds of the puzzle of the day, every day at the time the user has chosen. */
class DailyReminder(private val context: Context) {
    private val alarms = context.getSystemService(AlarmManager::class.java)
    private val notifications = context.getSystemService(NotificationManager::class.java)

    private val punctualAlarm get() = alarm(id = 0)
    private val persistentAlarm get() = alarm(id = 1)

    private fun alarm(id: Int) = PendingIntent.getBroadcast(
        context,
        id,
        Intent(context, ReminderReceiver::class.java).setAction(ACTION_REMIND),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    /** False when the user has turned notifications off for the app. */
    val isAllowed: Boolean get() = notifications.areNotificationsEnabled()

    /** Sets or cancels the alarms, depending on the [settings]. */
    fun update(settings: AppSettings) {
        if (settings.dailyReminderEnabled) {
            schedule(settings.dailyReminderTime)
        } else {
            alarms.cancel(punctualAlarm)
            alarms.cancel(persistentAlarm)
            dismiss()
        }
    }

    /**
     * Prepares the next reminder. Exact alarms need a permission that Android reserves for clocks and
     * calendars, so there are two: one rings within ten minutes, but not while the device sleeps deeply,
     * and the other one even then, but up to an hour late. The first to ring replaces both.
     */
    private fun schedule(minuteOfDay: Int) {
        val time = nextOccurrence(ZonedDateTime.now(), minuteOfDay).toInstant().toEpochMilli()
        alarms.setWindow(AlarmManager.RTC_WAKEUP, time, TEN_MINUTES, punctualAlarm)
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, persistentAlarm)
    }

    fun dismiss() = notifications.cancel(NOTIFICATION_ID)

    fun show() {
        notifications.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.settings_daily_reminder),
                NotificationManager.IMPORTANCE_DEFAULT,
            ),
        )
        val text = context.getString(R.string.notification_daily_body)
        val open = PendingIntent.getActivity(
            context,
            0,
            Intent(Intent.ACTION_VIEW, DeepLink.DAILY_PUZZLE.uri, context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        notifications.notify(
            NOTIFICATION_ID,
            Notification.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setColor(context.getColor(R.color.gold))
                .setContentTitle(context.getString(R.string.notification_daily_title))
                .setContentText(text)
                .setStyle(Notification.BigTextStyle().bigText(text))
                .setCategory(Notification.CATEGORY_REMINDER)
                .setContentIntent(open)
                .setAutoCancel(true)
                .build(),
        )
    }

    companion object {
        const val ACTION_REMIND = "com.sebastianstrus.chesshub.action.DAILY_REMINDER"
        private const val CHANNEL_ID = "daily_puzzle"
        private const val NOTIFICATION_ID = 1
        private const val TEN_MINUTES = 10 * 60 * 1000L

        /** The next time it is [minuteOfDay] o'clock, today or tomorrow. */
        fun nextOccurrence(now: ZonedDateTime, minuteOfDay: Int): ZonedDateTime {
            val time = LocalTime.of(minuteOfDay / 60, minuteOfDay % 60)
            val today = now.toLocalDate().atTime(time).atZone(now.zone)
            return if (today > now) today else now.toLocalDate().plusDays(1).atTime(time).atZone(now.zone)
        }
    }
}
