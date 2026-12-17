package com.sebastianstrus.chesshub.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import java.text.NumberFormat
import java.util.Locale

/** The language of the interface, for formatting numbers and dates. */
@Composable
fun currentLocale(): Locale = LocalConfiguration.current.locales[0]

/** A share such as 0.125 as "12.5%", written the way the user's language does it. */
@Composable
fun formatPercent(share: Double, fractionDigits: Int = 1): String {
    val locale = currentLocale()
    return remember(share, locale) {
        NumberFormat.getPercentInstance(locale).apply {
            minimumFractionDigits = fractionDigits
            maximumFractionDigits = fractionDigits
        }.format(share)
    }
}
