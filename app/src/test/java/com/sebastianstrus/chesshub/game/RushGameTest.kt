package com.sebastianstrus.chesshub.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class RushGameTest {

    @Test
    fun `correct moves score and wrong moves cost a life`() {
        val game = RushGame().withMove(isCorrect = true).withMove(isCorrect = true).withMove(isCorrect = false)
        assertEquals(2, game.score)
        assertEquals(2, game.lives)
        assertFalse(game.isOver)
    }

    @Test
    fun `the third mistake ends the game`() {
        val game = List(3) { false }.fold(RushGame(), RushGame::withMove)
        assertTrue(game.isOver)
    }

    @Test
    fun `time runs out after three minutes and never becomes negative`() {
        val almostOver = RushGame().withTimePassed(3.minutes - 1.seconds)
        assertFalse(almostOver.isOver)
        assertTrue(almostOver.isTimeShort)
        val over = almostOver.withTimePassed(5.seconds)
        assertEquals(Duration.ZERO, over.timeLeft)
        assertTrue(over.isOver)
    }

    @Test
    fun `the last thirty seconds are marked`() {
        assertFalse(RushGame(timeLeft = 30.seconds).isTimeShort)
        assertTrue(RushGame(timeLeft = 29.seconds).isTimeShort)
    }
}
