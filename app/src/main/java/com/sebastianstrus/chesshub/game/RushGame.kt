package com.sebastianstrus.chesshub.game

import androidx.compose.runtime.Immutable
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** The rules of Puzzle Rush: every correct move scores, and it ends after three mistakes or three minutes. */
@Immutable
data class RushGame(
    val score: Int = 0,
    val lives: Int = 3,
    val timeLeft: Duration = 3.minutes,
) {
    val isOver: Boolean get() = lives == 0 || timeLeft == Duration.ZERO

    val isTimeShort: Boolean get() = timeLeft < 30.seconds

    fun withMove(isCorrect: Boolean): RushGame = if (isCorrect) copy(score = score + 1) else copy(lives = lives - 1)

    fun withTimePassed(time: Duration): RushGame = copy(timeLeft = (timeLeft - time).coerceAtLeast(Duration.ZERO))
}
