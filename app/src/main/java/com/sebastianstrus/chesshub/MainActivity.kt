package com.sebastianstrus.chesshub

import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import com.sebastianstrus.chesshub.ui.ChessHubApp
import com.sebastianstrus.chesshub.ui.navigation.DeepLink
import kotlinx.coroutines.launch

/** The only activity; everything inside it is drawn with Compose. */
class MainActivity : ComponentActivity() {

    /** Where the notification or the shortcut that has started the app leads to, until it has been opened. */
    private var deepLink by mutableStateOf<DeepLink?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        val transparent = SystemBarStyle.dark(Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = transparent, navigationBarStyle = transparent)
        super.onCreate(savedInstanceState)
        lockPhonesToPortrait(resources.configuration)

        appContainer.puzzles.load()
        appContainer.reviews.appOpened()
        lifecycleScope.launch {
            // Android forgets the alarms when the user stops the app in the system settings.
            appContainer.settings.awaitLoaded()
            appContainer.dailyReminder.update(appContainer.settings.current)
        }
        if (savedInstanceState == null) deepLink = DeepLink.from(intent.data)

        setContent {
            ChessHubApp(appContainer, deepLink, onDeepLinkOpened = { deepLink = null })
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        deepLink = DeepLink.from(intent.data) ?: deepLink
    }

    override fun onStart() {
        super.onStart()
        // The day may have changed, or the user may have bought something on another device.
        appContainer.puzzles.refreshDailyPuzzle()
        appContainer.dailyReminder.dismiss()
        lifecycleScope.launch { appContainer.premium.refresh() }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        lockPhonesToPortrait(newConfig)
    }

    /** Tablets and unfolded foldables may be turned around freely. */
    private fun lockPhonesToPortrait(configuration: Configuration) {
        requestedOrientation = if (configuration.smallestScreenWidthDp < TABLET_WIDTH_DP) {
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        } else {
            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    private companion object {
        const val TABLET_WIDTH_DP = 600
    }
}
