package com.sebastianstrus.chesshub.ui.components

import android.icu.text.DisplayContext
import android.icu.text.RelativeDateTimeFormatter
import android.icu.text.RelativeDateTimeFormatter.Direction
import android.icu.text.RelativeDateTimeFormatter.RelativeUnit
import android.icu.util.ULocale
import java.time.Duration
import java.time.Instant
import java.util.Locale

/** How long ago [time] was, such as "5 min. ago", in the language of [locale]. */
fun formatTimeAgo(time: Instant, now: Instant, locale: Locale): String {
    val age = Duration.between(time, now).coerceAtLeast(Duration.ZERO)
    val (count, unit) = when {
        age.toMinutes() < 1 -> age.seconds to RelativeUnit.SECONDS
        age.toHours() < 1 -> age.toMinutes() to RelativeUnit.MINUTES
        age.toDays() < 1 -> age.toHours() to RelativeUnit.HOURS
        age.toDays() < 7 -> age.toDays() to RelativeUnit.DAYS
        age.toDays() < 31 -> age.toDays() / 7 to RelativeUnit.WEEKS
        age.toDays() < 365 -> age.toDays() / 31 to RelativeUnit.MONTHS
        else -> age.toDays() / 365 to RelativeUnit.YEARS
    }
    return RelativeDateTimeFormatter
        .getInstance(
            ULocale.forLocale(locale),
            null,
            RelativeDateTimeFormatter.Style.SHORT,
            DisplayContext.CAPITALIZATION_FOR_BEGINNING_OF_SENTENCE,
        )
        .format(count.toDouble(), Direction.LAST, unit)
}
