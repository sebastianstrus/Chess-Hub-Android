package com.sebastianstrus.chesshub.ui.ar

import android.Manifest.permission.CAMERA
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager.PERMISSION_GRANTED
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.ar.core.ArCoreApk
import com.google.ar.core.Config
import com.google.ar.core.Session
import com.google.ar.core.exceptions.UnavailableException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/** Where the board can be shown. */
sealed interface ArPlace {
    /** In the real world. */
    class World(val session: Session) : ArPlace

    /** In a room that only exists on the screen: the device has no AR, or the player keeps the camera off. */
    data object Room : ArPlace
}

/** Finds out whether this device can show augmented reality and gets everything ready for it. */
@Stable
class ArAccess(private val activity: Activity, private val lifecycle: Lifecycle) {

    /** Null until it is clear. */
    var place by mutableStateOf<ArPlace?>(null)
        private set

    /** True when the player has not allowed the app to use the camera. */
    var isCameraDenied by mutableStateOf(false)
        private set

    suspend fun start(askForCamera: () -> Unit) {
        when {
            !isSupported(activity) -> showRoom()
            hasCamera() -> openWorld()
            else -> askForCamera()
        }
    }

    suspend fun onCameraAnswer(isGranted: Boolean) {
        isCameraDenied = !isGranted
        if (isGranted) openWorld()
    }

    /** The player may have allowed the camera in the settings of the system. */
    suspend fun onResume() {
        if (isCameraDenied && hasCamera()) onCameraAnswer(isGranted = true)
    }

    fun showRoom() {
        isCameraDenied = false
        place = ArPlace.Room
    }

    private fun hasCamera() = ContextCompat.checkSelfPermission(activity, CAMERA) == PERMISSION_GRANTED

    private suspend fun openWorld() {
        place = try {
            installServices()
            ArPlace.World(createSession())
        } catch (_: UnavailableException) {
            ArPlace.Room
        }
    }

    /** "Google Play Services for AR" may be missing or too old. Then Google Play offers to install it. */
    private suspend fun installServices() {
        var mayAsk = true
        while (true) {
            lifecycle.currentStateFlow.first { it == Lifecycle.State.RESUMED }
            if (ArCoreApk.getInstance().requestInstall(activity, mayAsk) == ArCoreApk.InstallStatus.INSTALLED) return
            // Google Play covers the app now. The answer is known when it is back.
            mayAsk = false
            lifecycle.currentStateFlow.first { it != Lifecycle.State.RESUMED }
        }
    }

    private fun createSession() = Session(activity).apply {
        configure(
            config
                .setPlaneFindingMode(Config.PlaneFindingMode.HORIZONTAL)
                .setLightEstimationMode(Config.LightEstimationMode.ENVIRONMENTAL_HDR)
                .setFocusMode(Config.FocusMode.AUTO)
                // Never waits for the camera, so that the pieces move smoothly.
                .setUpdateMode(Config.UpdateMode.LATEST_CAMERA_IMAGE),
        )
    }

    private companion object {
        suspend fun isSupported(context: Context): Boolean = suspendCancellableCoroutine { continuation ->
            ArCoreApk.getInstance().checkAvailabilityAsync(context) { availability ->
                if (continuation.isActive) continuation.resume(availability.isSupported)
            }
        }
    }
}

/** Asks for the camera as soon as it is needed. */
@Composable
fun rememberArAccess(): ArAccess? {
    val activity = LocalActivity.current ?: return null
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val scope = rememberCoroutineScope()
    val access = remember(activity, lifecycle) { ArAccess(activity, lifecycle) }
    val camera = rememberLauncherForActivityResult(RequestPermission()) { isGranted ->
        scope.launch { access.onCameraAnswer(isGranted) }
    }
    LaunchedEffect(access) { access.start(askForCamera = { camera.launch(CAMERA) }) }
    LifecycleResumeEffect(access) {
        scope.launch { access.onResume() }
        onPauseOrDispose { }
    }
    return access
}
