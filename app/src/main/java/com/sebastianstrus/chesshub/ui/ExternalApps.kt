package com.sebastianstrus.chesshub.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.core.net.toUri

/** The page of the app in the store, where a review can be written. */
fun Context.openPlayStore() {
    val app = "details?id=$packageName"
    try {
        startActivity(Intent(Intent.ACTION_VIEW, "market://$app".toUri()))
    } catch (_: ActivityNotFoundException) {
        openWebPage("https://play.google.com/store/apps/$app")
    }
}

/** Opens a page in the browser; without a browser nothing happens. */
fun Context.openWebPage(url: String) {
    try {
        startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
    } catch (_: ActivityNotFoundException) {
        // Only on devices where the user has disabled every browser.
    }
}

fun Context.openNotificationSettings() = startActivity(
    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName),
)

/** The system page with the permissions of the app. */
fun Context.openAppSettings() =
    startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:$packageName".toUri()))
