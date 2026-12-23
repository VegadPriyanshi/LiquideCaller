
package com.liquidcaller.app

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.Ringtone
import android.media.RingtoneManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.util.Log

object CallSoundManager {

    private const val TAG = "CallSoundManager"

    private var ringtone: Ringtone? = null
    private var vibrator: Vibrator? = null
    private var toneGenerator: ToneGenerator? = null

    private val handler = Handler(Looper.getMainLooper())

    fun startIncoming(context: Context) {
        stopIncoming()

        val prefs = context.getSharedPreferences(
            SoundSettingsActivity.PREFS_NAME,
            Context.MODE_PRIVATE
        )

        try {
            val savedUri = prefs.getString("ringtone_uri", null)

            val ringtoneUri = savedUri?.let {
                Uri.parse(it)
            } ?: RingtoneManager.getDefaultUri(
                RingtoneManager.TYPE_RINGTONE
            )

            Log.d(TAG, "Selected ringtone URI = $ringtoneUri")

            ringtone = RingtoneManager.getRingtone(
                context.applicationContext,
                ringtoneUri
            )

            if (ringtone == null) {
                Log.e(TAG, "RingtoneManager returned NULL ringtone")
            } else {
                ringtone?.audioAttributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    ringtone?.isLooping = true
                }

                ringtone?.play()

                Log.d(
                    TAG,
                    "Ringtone play() called. isPlaying = ${ringtone?.isPlaying}"
                )
            }

        } catch (e: Exception) {
            Log.e(TAG, "Unable to play incoming ringtone", e)
        }

        val vibrationEnabled = prefs.getBoolean(
            "vibration_enabled",
            true
        )

        Log.d(TAG, "Vibration enabled = $vibrationEnabled")

        if (vibrationEnabled) {
            startVibration(context)
        }
    }

    private fun startVibration(context: Context) {
        try {
            vibrator = context.getSystemService(
                Vibrator::class.java
            )

            val hasVibrator = vibrator?.hasVibrator() == true

            Log.d(TAG, "Device has vibrator = $hasVibrator")

            if (hasVibrator) {
                val pattern = longArrayOf(0, 500, 500)

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator?.vibrate(
                        VibrationEffect.createWaveform(pattern, 0)
                    )
                } else {
                    @Suppress("DEPRECATION")
                    vibrator?.vibrate(pattern, 0)
                }

                Log.d(TAG, "Incoming vibration started")
            }

        } catch (e: Exception) {
            Log.e(TAG, "Unable to start vibration", e)
        }
    }

    fun stopIncoming() {
        try {
            val wasPlaying = ringtone?.isPlaying

            ringtone?.stop()
            ringtone = null

            vibrator?.cancel()
            vibrator = null

            Log.d(
                TAG,
                "Incoming ringtone and vibration stopped. WasPlaying = $wasPlaying"
            )

        } catch (e: Exception) {
            Log.e(TAG, "Unable to stop incoming alerts", e)
        }
    }

    fun playConnectedSound(context: Context) {
        val enabled = context.getSharedPreferences(
            SoundSettingsActivity.PREFS_NAME,
            Context.MODE_PRIVATE
        ).getBoolean("call_connected_sound", true)

        Log.d(TAG, "Connected sound enabled = $enabled")

        if (enabled) {
            playSystemTone(
                context,
                ToneGenerator.TONE_PROP_BEEP,
                "CONNECTED"
            )
        }
    }

    fun playEndedSound(context: Context) {
        val enabled = context.getSharedPreferences(
            SoundSettingsActivity.PREFS_NAME,
            Context.MODE_PRIVATE
        ).getBoolean("call_ended_sound", true)

        Log.d(TAG, "Ended sound enabled = $enabled")

        if (enabled) {
            playSystemTone(
                context,
                ToneGenerator.TONE_PROP_ACK,
                "ENDED"
            )
        }
    }

    private fun playSystemTone(
        context: Context,
        tone: Int,
        soundType: String
    ) {
        try {
            handler.removeCallbacksAndMessages(null)

            toneGenerator?.release()
            toneGenerator = null

            val audioManager = context.getSystemService(
                Context.AUDIO_SERVICE
            ) as AudioManager

            Log.d(
                TAG,
                "$soundType Audio Volume: " +
                        "Notification=${audioManager.getStreamVolume(AudioManager.STREAM_NOTIFICATION)}/" +
                        "${audioManager.getStreamMaxVolume(AudioManager.STREAM_NOTIFICATION)}, " +
                        "Ring=${audioManager.getStreamVolume(AudioManager.STREAM_RING)}/" +
                        "${audioManager.getStreamMaxVolume(AudioManager.STREAM_RING)}, " +
                        "Music=${audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)}/" +
                        "${audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)}"
            )

            toneGenerator = ToneGenerator(
                AudioManager.STREAM_NOTIFICATION,
                80
            )

            Log.d(TAG, "$soundType ToneGenerator created successfully")

            val started = toneGenerator?.startTone(tone, 180) ?: false

            Log.d(
                TAG,
                "$soundType startTone() result = $started"
            )

            handler.postDelayed({
                try {
                    toneGenerator?.release()
                    toneGenerator = null

                    Log.d(TAG, "$soundType ToneGenerator released")

                } catch (e: Exception) {
                    Log.e(TAG, "$soundType release failed", e)
                }
            }, 400)

        } catch (e: Exception) {
            Log.e(TAG, "$soundType system tone playback failed", e)
        }
    }
}
