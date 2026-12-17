package com.sebastianstrus.chesshub.review

import kotlinx.serialization.Serializable
import java.time.Duration
import java.time.Instant

@Serializable
data class ReviewHistory(
    /** When the app was opened for the first time, in epoch milliseconds. */
    val installedAt: Long? = null,
    val solvedPuzzles: Int = 0,
    val lastPromptAt: Long? = null,
)

/**
 * Decides when to ask for a review: never in the first two days, then after the third solved puzzle
 * and again after every 25 more, but at most once in 60 days.
 */
object ReviewPolicy {
    private val MIN_INSTALL_AGE = Duration.ofDays(2)
    private val COOLDOWN = Duration.ofDays(60)
    private const val FIRST_PROMPT_AFTER = 3
    private const val REPEAT_EVERY = 25

    fun shouldAsk(history: ReviewHistory, now: Instant): Boolean {
        val installedAt = history.installedAt?.let(Instant::ofEpochMilli) ?: return false
        if (Duration.between(installedAt, now) < MIN_INSTALL_AGE) return false
        val lastPrompt = history.lastPromptAt?.let(Instant::ofEpochMilli)
            ?: return history.solvedPuzzles >= FIRST_PROMPT_AFTER
        if (Duration.between(lastPrompt, now) < COOLDOWN) return false
        val solvedSince = history.solvedPuzzles - FIRST_PROMPT_AFTER
        return solvedSince > 0 && solvedSince % REPEAT_EVERY == 0
    }
}
