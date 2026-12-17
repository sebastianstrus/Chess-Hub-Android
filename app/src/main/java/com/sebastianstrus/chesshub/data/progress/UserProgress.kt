package com.sebastianstrus.chesshub.data.progress

import kotlinx.serialization.Serializable
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours

/** One move tried by the player; [time] is in epoch milliseconds. */
@Serializable
data class MoveAttempt(val time: Long, val correct: Boolean)

/** A Puzzle Rush result; [time] is in epoch milliseconds. */
@Serializable
data class RushScore(val score: Int, val time: Long)

/** The puzzle of the day and whether it has been solved that day. Dates are ISO strings. */
@Serializable
data class DailyPuzzle(val date: String, val puzzleId: String, val solved: Boolean = false)

enum class AccuracyRange(val duration: Duration?) {
    HOUR(1.hours), DAY(1.days), WEEK(7.days), MONTH(30.days), ALL(null)
}

enum class ActivityGranularity { DAY, WEEK, MONTH }

data class ActivityBucket(val start: LocalDate, val count: Int)

data class Accuracy(val correct: Int, val total: Int) {
    val fraction: Float get() = if (total == 0) 0f else correct.toFloat() / total
}

/** What the player has achieved so far, with the rules for how it changes. */
@Serializable
data class UserProgress(
    val solvedIds: Set<String> = emptySet(),
    val favoriteIds: Set<String> = emptySet(),
    /** Most recent first. */
    val recentlySolvedIds: List<String> = emptyList(),
    /** Puzzles solved for the first time, per ISO date. */
    val dailySolvedCounts: Map<String, Int> = emptyMap(),
    /** Attempts of the last 31 days; older ones only count in the totals. */
    val moveAttempts: List<MoveAttempt> = emptyList(),
    val correctMoves: Int = 0,
    val totalMoves: Int = 0,
    val hintTimes: List<Long> = emptyList(),
    val hintsUsed: Int = 0,
    val arSolvedCount: Int = 0,
    val daily: DailyPuzzle? = null,
    /** Best Puzzle Rush results, best first. */
    val rushScores: List<RushScore> = emptyList(),
) {
    fun isSolved(id: String): Boolean = id in solvedIds

    fun isFavorite(id: String): Boolean = id in favoriteIds

    fun isDailySolved(today: LocalDate): Boolean = daily?.let { it.solved && it.date == today.toString() } ?: false

    fun withSolved(id: String, today: LocalDate): UserProgress {
        val isNew = id !in solvedIds
        val day = today.toString()
        return copy(
            solvedIds = if (isNew) solvedIds + id else solvedIds,
            recentlySolvedIds = (listOf(id) + recentlySolvedIds.filter { it != id }).take(MAX_RECENT),
            dailySolvedCounts = if (isNew) dailySolvedCounts + (day to (dailySolvedCounts[day] ?: 0) + 1) else dailySolvedCounts,
            daily = if (daily?.puzzleId == id && daily.date == day) daily.copy(solved = true) else daily,
        )
    }

    fun withFavoriteToggled(id: String): UserProgress =
        copy(favoriteIds = if (id in favoriteIds) favoriteIds - id else favoriteIds + id)

    fun withMoveAttempt(correct: Boolean, now: Instant): UserProgress {
        val cutoff = now.toEpochMilli() - KEPT_HISTORY.inWholeMilliseconds
        return copy(
            moveAttempts = moveAttempts.filter { it.time >= cutoff } + MoveAttempt(now.toEpochMilli(), correct),
            correctMoves = correctMoves + if (correct) 1 else 0,
            totalMoves = totalMoves + 1,
        )
    }

    fun withHintUsed(now: Instant): UserProgress {
        val cutoff = now.toEpochMilli() - KEPT_HISTORY.inWholeMilliseconds
        return copy(hintTimes = hintTimes.filter { it >= cutoff } + now.toEpochMilli(), hintsUsed = hintsUsed + 1)
    }

    fun withRushScore(score: Int, now: Instant): UserProgress = copy(
        rushScores = (rushScores + RushScore(score, now.toEpochMilli())).sortedByDescending { it.score }.take(MAX_RUSH_SCORES),
    )

    /** Whether [score] is better than every result recorded so far. */
    fun isRushRecord(score: Int): Boolean = score > (rushScores.firstOrNull()?.score ?: 0)

    /** Forgets everything that was solved. Favourites, the puzzle of the day and Puzzle Rush scores stay. */
    fun reset(): UserProgress = UserProgress(
        favoriteIds = favoriteIds,
        daily = daily?.copy(solved = false),
        rushScores = rushScores,
    )

    fun accuracy(range: AccuracyRange, now: Instant): Accuracy {
        val cutoff = range.cutoff(now) ?: return Accuracy(correctMoves, totalMoves)
        val recent = moveAttempts.filter { it.time >= cutoff }
        return Accuracy(recent.count { it.correct }, recent.size)
    }

    fun hintsUsed(range: AccuracyRange, now: Instant): Int {
        val cutoff = range.cutoff(now) ?: return hintsUsed
        return hintTimes.count { it >= cutoff }
    }

    /** Solved puzzles per day, week or month, without gaps, from the first solved puzzle until today. */
    fun activity(granularity: ActivityGranularity, today: LocalDate, firstDayOfWeek: DayOfWeek): List<ActivityBucket> {
        fun bucketStart(date: LocalDate): LocalDate = when (granularity) {
            ActivityGranularity.DAY -> date
            ActivityGranularity.WEEK -> date.with(TemporalAdjusters.previousOrSame(firstDayOfWeek))
            ActivityGranularity.MONTH -> date.withDayOfMonth(1)
        }

        val counts = HashMap<LocalDate, Int>()
        var first: LocalDate? = null
        for ((day, count) in dailySolvedCounts) {
            val date = LocalDate.parse(day)
            if (first == null || date < first) first = date
            counts.merge(bucketStart(date), count, Int::plus)
        }
        val unit = when (granularity) {
            ActivityGranularity.DAY -> ChronoUnit.DAYS
            ActivityGranularity.WEEK -> ChronoUnit.WEEKS
            ActivityGranularity.MONTH -> ChronoUnit.MONTHS
        }
        return generateSequence(bucketStart(first ?: return emptyList())) { it.plus(1, unit) }
            .takeWhile { it <= bucketStart(today) }
            .map { ActivityBucket(it, counts[it] ?: 0) }
            .toList()
    }

    private fun AccuracyRange.cutoff(now: Instant): Long? = duration?.let { now.toEpochMilli() - it.inWholeMilliseconds }

    companion object {
        const val MAX_RECENT = 100
        const val MAX_RUSH_SCORES = 10
        private val KEPT_HISTORY = 31.days
    }
}
