package com.sebastianstrus.chesshub.ui.navigation

import android.net.Uri
import androidx.core.net.toUri

/** Places in the app that the reminder and the launcher shortcuts lead to. */
enum class DeepLink(private val host: String) {
    DAILY_PUZZLE("daily-puzzle"),
    AUGMENTED_REALITY("augmented-reality"),
    PUZZLE_RUSH("puzzle-rush");

    val uri: Uri get() = "$SCHEME://$host".toUri()

    companion object {
        private const val SCHEME = "chesshub"

        fun from(uri: Uri?): DeepLink? = if (uri?.scheme == SCHEME) entries.find { it.host == uri.host } else null
    }
}
