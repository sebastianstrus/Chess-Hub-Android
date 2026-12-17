package com.sebastianstrus.chesshub.di

import android.content.Context
import androidx.compose.runtime.staticCompositionLocalOf
import com.sebastianstrus.chesshub.billing.PremiumRepository
import com.sebastianstrus.chesshub.billing.createPremiumRepository
import com.sebastianstrus.chesshub.data.DeviceClock
import com.sebastianstrus.chesshub.data.language.LanguageManager
import com.sebastianstrus.chesshub.data.progress.ProgressRepository
import com.sebastianstrus.chesshub.data.progress.UserProgress
import com.sebastianstrus.chesshub.data.puzzles.PuzzleRepository
import com.sebastianstrus.chesshub.data.settings.AppSettings
import com.sebastianstrus.chesshub.data.settings.SettingsRepository
import com.sebastianstrus.chesshub.data.storage.persistedState
import com.sebastianstrus.chesshub.feedback.DeviceFeedback
import com.sebastianstrus.chesshub.feedback.GameFeedback
import com.sebastianstrus.chesshub.notifications.DailyReminder
import com.sebastianstrus.chesshub.review.ReviewHistory
import com.sebastianstrus.chesshub.review.ReviewManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.serialization.builtins.serializer

/** Creates the objects that live as long as the app and hands them to everybody who needs them. */
class AppContainer(context: Context) {

    /** For work that must go on when a screen is closed. */
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val clock: DeviceClock = DeviceClock.System

    val settings = SettingsRepository(
        context.persistedState("settings.json", AppSettings.serializer(), AppSettings(), scope),
    )

    val progress = ProgressRepository(
        context.persistedState("progress.json", UserProgress.serializer(), UserProgress(), scope),
        clock,
    )

    val puzzles = PuzzleRepository({ context.assets.open("puzzles.json") }, progress, clock, scope)

    // The rest is not needed when only the daily reminder wakes the app up.

    val premium: PremiumRepository by lazy {
        createPremiumRepository(context, context.persistedState("premium.json", Boolean.serializer(), false, scope), scope)
    }

    val feedback: GameFeedback by lazy { DeviceFeedback(context, settings) }

    val reviews by lazy {
        ReviewManager(context.persistedState("reviews.json", ReviewHistory.serializer(), ReviewHistory(), scope), clock)
    }

    val dailyReminder by lazy { DailyReminder(context) }

    val languages by lazy { LanguageManager(context) }
}

val LocalAppContainer = staticCompositionLocalOf<AppContainer> { error("No AppContainer provided") }
