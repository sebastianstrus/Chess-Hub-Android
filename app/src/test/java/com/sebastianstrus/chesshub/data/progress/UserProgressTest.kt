package com.sebastianstrus.chesshub.data.progress

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlin.time.toJavaDuration

class UserProgressTest {
    private val today = LocalDate.of(2026, 12, 16)
    private val now = Instant.parse("2026-12-16T12:00:00Z")

    @Test
    fun `solving a puzzle twice counts once but moves it to the top`() {
        val progress = UserProgress().withSolved("a", today).withSolved("b", today).withSolved("a", today)
        assertEquals(setOf("a", "b"), progress.solvedIds)
        assertEquals(listOf("a", "b"), progress.recentlySolvedIds)
        assertEquals(mapOf("2026-12-16" to 2), progress.dailySolvedCounts)
    }

    @Test
    fun `only the latest hundred solved puzzles are remembered as recent`() {
        val progress = (1..150).fold(UserProgress()) { progress, id -> progress.withSolved("$id", today) }
        assertEquals(150, progress.solvedIds.size)
        assertEquals((150 downTo 51).map { "$it" }, progress.recentlySolvedIds)
    }

    @Test
    fun `the puzzle of the day is solved only on its day`() {
        val progress = UserProgress(daily = DailyPuzzle(today.toString(), "a"))
        assertFalse(progress.withSolved("b", today).isDailySolved(today))
        assertTrue(progress.withSolved("a", today).isDailySolved(today))
        assertFalse(progress.withSolved("a", today).isDailySolved(today.plusDays(1)))
    }

    @Test
    fun `old attempts disappear from the history but stay in the totals`() {
        val progress = UserProgress()
            .withMoveAttempt(true, now - 40.days.toJavaDuration())
            .withMoveAttempt(false, now - 20.days.toJavaDuration())
            .withMoveAttempt(true, now - 30.minutes.toJavaDuration())
        assertEquals(2, progress.moveAttempts.size)
        assertEquals(Accuracy(2, 3), progress.accuracy(AccuracyRange.ALL, now))
        assertEquals(Accuracy(1, 2), progress.accuracy(AccuracyRange.MONTH, now))
        assertEquals(Accuracy(1, 1), progress.accuracy(AccuracyRange.HOUR, now))
        assertEquals(0f, UserProgress().accuracy(AccuracyRange.DAY, now).fraction)
    }

    @Test
    fun `hints are counted per period`() {
        val progress = UserProgress().withHintUsed(now - 3.days.toJavaDuration()).withHintUsed(now)
        assertEquals(1, progress.hintsUsed(AccuracyRange.DAY, now))
        assertEquals(2, progress.hintsUsed(AccuracyRange.WEEK, now))
        assertEquals(2, progress.hintsUsed(AccuracyRange.ALL, now))
    }

    @Test
    fun `the ten best rush scores are kept`() {
        val progress = (1..12).fold(UserProgress()) { progress, score -> progress.withRushScore(score, now) }
        assertEquals((12 downTo 3).toList(), progress.rushScores.map { it.score })
    }

    @Test
    fun `a rush record beats every earlier result`() {
        assertFalse(UserProgress().isRushRecord(0))
        assertTrue(UserProgress().isRushRecord(1))

        val progress = listOf(3, 7, 5).fold(UserProgress()) { progress, score -> progress.withRushScore(score, now) }
        assertFalse(progress.isRushRecord(6))
        assertFalse(progress.isRushRecord(7))
        assertTrue(progress.isRushRecord(8))
    }

    @Test
    fun `activity has no gaps and follows the first day of the week`() {
        val progress = UserProgress(dailySolvedCounts = mapOf("2026-12-13" to 2, "2026-12-15" to 1, "2026-11-30" to 4))
        val days = progress.activity(ActivityGranularity.DAY, today, DayOfWeek.MONDAY)
        assertEquals(17, days.size)
        assertEquals(ActivityBucket(LocalDate.of(2026, 11, 30), 4), days.first())
        assertEquals(ActivityBucket(today, 0), days.last())
        assertEquals(
            listOf(4, 2, 1),
            progress.activity(ActivityGranularity.WEEK, today, DayOfWeek.MONDAY).map { it.count },
        )
        assertEquals(
            "with Sunday first, the 13th belongs to the last week",
            listOf(4, 0, 3),
            progress.activity(ActivityGranularity.WEEK, today, DayOfWeek.SUNDAY).map { it.count },
        )
        assertEquals(listOf(4, 3), progress.activity(ActivityGranularity.MONTH, today, DayOfWeek.MONDAY).map { it.count })
        assertEquals(emptyList<ActivityBucket>(), UserProgress().activity(ActivityGranularity.DAY, today, DayOfWeek.MONDAY))
    }

    @Test
    fun `reset keeps favourites and rush scores`() {
        val progress = UserProgress(daily = DailyPuzzle(today.toString(), "a"))
            .withSolved("a", today).withFavoriteToggled("f").withRushScore(5, now).withMoveAttempt(true, now).withHintUsed(now)
            .copy(arSolvedCount = 3)
            .reset()
        assertEquals(
            UserProgress(favoriteIds = setOf("f"), daily = DailyPuzzle(today.toString(), "a"), rushScores = progress.rushScores),
            progress,
        )
        assertEquals(1, progress.rushScores.size)
    }
}
