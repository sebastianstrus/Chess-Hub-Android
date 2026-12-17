package com.sebastianstrus.chesshub.data

import java.time.Instant
import java.time.LocalDate

/** Tells the time; tests use their own. */
interface DeviceClock {
    fun now(): Instant
    fun today(): LocalDate

    /** The device's clock and its current time zone. */
    object System : DeviceClock {
        override fun now(): Instant = Instant.now()
        override fun today(): LocalDate = LocalDate.now()
    }
}
