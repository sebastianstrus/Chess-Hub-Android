package com.sebastianstrus.chesshub.notifications

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZonedDateTime

class DailyReminderTest {

    private val nineOClock = 9 * 60

    private fun next(now: String) = DailyReminder.nextOccurrence(ZonedDateTime.parse(now), nineOClock)

    @Test
    fun `the reminder comes today when the time is still ahead`() =
        assertEquals(ZonedDateTime.parse("2026-12-16T09:00+01:00[Europe/Warsaw]"), next("2026-12-16T08:59+01:00[Europe/Warsaw]"))

    @Test
    fun `the reminder comes tomorrow when the time has passed`() {
        val tomorrow = ZonedDateTime.parse("2026-12-17T09:00+01:00[Europe/Warsaw]")
        assertEquals(tomorrow, next("2026-12-16T09:00+01:00[Europe/Warsaw]"))
        assertEquals(tomorrow, next("2026-12-16T23:30+01:00[Europe/Warsaw]"))
    }

    @Test
    fun `it stays nine o'clock when the clocks change`() =
        assertEquals(ZonedDateTime.parse("2026-03-29T09:00+02:00[Europe/Warsaw]"), next("2026-03-28T10:00+01:00[Europe/Warsaw]"))
}
