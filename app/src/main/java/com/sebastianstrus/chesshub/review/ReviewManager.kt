package com.sebastianstrus.chesshub.review

import android.app.Activity
import android.util.Log
import com.google.android.play.core.ktx.launchReview
import com.google.android.play.core.ktx.requestReview
import com.google.android.play.core.review.ReviewException
import com.google.android.play.core.review.ReviewManagerFactory
import com.sebastianstrus.chesshub.data.DeviceClock
import com.sebastianstrus.chesshub.data.storage.PersistedState

/** Asks for a review on Google Play at a good moment, without interrupting a puzzle. */
class ReviewManager(
    private val saved: PersistedState<ReviewHistory>,
    private val clock: DeviceClock,
) {
    fun appOpened() = saved.update { it.copy(installedAt = it.installedAt ?: clock.now().toEpochMilli()) }

    fun puzzleSolved() = saved.update { it.copy(solvedPuzzles = it.solvedPuzzles + 1) }

    /** Asks if this is a good moment; Google Play decides whether the dialog really appears. */
    suspend fun askForReview(activity: Activity) {
        saved.awaitLoaded()
        if (!ReviewPolicy.shouldAsk(saved.value, clock.now())) return
        try {
            val manager = ReviewManagerFactory.create(activity)
            manager.launchReview(activity, manager.requestReview())
            saved.update { it.copy(lastPromptAt = clock.now().toEpochMilli()) }
        } catch (error: ReviewException) {
            Log.w("ReviewManager", "The review dialog is not available", error)
        }
    }
}
