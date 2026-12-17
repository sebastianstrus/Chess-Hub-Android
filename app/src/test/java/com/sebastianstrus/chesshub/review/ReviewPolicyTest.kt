package com.sebastianstrus.chesshub.review

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.Instant

class ReviewPolicyTest {

    private val now = Instant.parse("2026-12-16T18:00:00Z")

    private fun daysAgo(days: Long) = now.minus(Duration.ofDays(days)).toEpochMilli()

    private fun shouldAsk(installed: Long?, solved: Int, lastPrompt: Long? = null) = ReviewPolicy.shouldAsk(
        ReviewHistory(installed?.let(::daysAgo), solved, lastPrompt?.let(::daysAgo)),
        now,
    )

    @Test
    fun `nobody is asked in the first two days`() {
        assertFalse(shouldAsk(installed = null, solved = 10))
        assertFalse(shouldAsk(installed = 1, solved = 10))
        assertTrue(shouldAsk(installed = 2, solved = 10))
    }

    @Test
    fun `the first question comes after three solved puzzles`() {
        assertFalse(shouldAsk(installed = 10, solved = 2))
        assertTrue(shouldAsk(installed = 10, solved = 3))
    }

    @Test
    fun `later questions need 25 more puzzles and 60 days`() {
        assertTrue(shouldAsk(installed = 100, solved = 28, lastPrompt = 60))
        assertFalse(shouldAsk(installed = 100, solved = 28, lastPrompt = 59))
        assertFalse(shouldAsk(installed = 100, solved = 27, lastPrompt = 90))
        assertFalse(shouldAsk(installed = 100, solved = 3, lastPrompt = 90))
    }
}
