package com.sebastianstrus.chesshub.feedback

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.VibrationEffect.Composition.PRIMITIVE_CLICK
import android.os.VibratorManager
import com.sebastianstrus.chesshub.R
import com.sebastianstrus.chesshub.chess.PlayedMove
import com.sebastianstrus.chesshub.data.settings.SettingsRepository

/** Sounds and vibrations that accompany the game. */
interface GameFeedback {
    /** A piece was picked up or a square selected. */
    fun selection()
    fun move(played: PlayedMove)
    fun success()
    fun failure()
    fun lightSwitch()
}

class DeviceFeedback(context: Context, private val settings: SettingsRepository) : GameFeedback {

    private enum class Sound(val resource: Int, val volume: Float) {
        MOVE(R.raw.move, 0.6f),
        CAPTURE(R.raw.capture, 0.8f),
        CASTLE(R.raw.castle, 0.7f),
        SUCCESS(R.raw.success, 0.3f),
        FAILURE(R.raw.failure, 0.1f),
        LIGHT_SWITCH(R.raw.light_switch, 0.8f),
    }

    private val sounds = SoundPool.Builder()
        .setMaxStreams(4)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()

    private val soundIds = Sound.entries.associateWith { sounds.load(context, it.resource, 1) }

    private val vibrator = context.getSystemService(VibratorManager::class.java).defaultVibrator
    private val canCompose = vibrator.areAllPrimitivesSupported(PRIMITIVE_CLICK)

    private val light = VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK)
    private val medium = VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK)

    private val success = if (canCompose) {
        VibrationEffect.startComposition()
            .addPrimitive(PRIMITIVE_CLICK, 0.6f)
            .addPrimitive(PRIMITIVE_CLICK, 1f, 120)
            .compose()
    } else {
        VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK)
    }

    private val error = if (canCompose) {
        VibrationEffect.startComposition()
            .addPrimitive(PRIMITIVE_CLICK, 0.7f)
            .addPrimitive(PRIMITIVE_CLICK, 0.7f, 70)
            .addPrimitive(PRIMITIVE_CLICK, 1f, 70)
            .compose()
    } else {
        VibrationEffect.createPredefined(VibrationEffect.EFFECT_DOUBLE_CLICK)
    }

    override fun selection() = vibrate(light)

    override fun move(played: PlayedMove) = when {
        played.isCastling -> { play(Sound.CASTLE); vibrate(medium) }
        played.isCapture -> { play(Sound.CAPTURE); vibrate(medium) }
        else -> { play(Sound.MOVE); vibrate(light) }
    }

    override fun success() {
        if (settings.current.successSoundEnabled) play(Sound.SUCCESS)
        vibrate(success)
    }

    override fun failure() {
        if (settings.current.failureSoundEnabled) play(Sound.FAILURE)
        vibrate(error)
    }

    override fun lightSwitch() {
        play(Sound.LIGHT_SWITCH)
        vibrate(medium)
    }

    private fun play(sound: Sound) {
        if (!settings.current.soundEnabled) return
        sounds.play(soundIds.getValue(sound), sound.volume, sound.volume, 1, 0, 1f)
    }

    /** Marked as touch feedback, so it follows the user's vibration settings. */
    private fun vibrate(effect: VibrationEffect) =
        vibrator.vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_TOUCH))
}
