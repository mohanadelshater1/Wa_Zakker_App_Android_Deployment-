package com.example.util

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log

/**
 * Single source of truth for Adhan vibration patterns, gentle low-amplitude waveforms,
 * and optional vibration gating across AlarmReceiver, PrayerPersistentService, and Settings previews.
 */
object AdhanVibrationHelper {

    const val PREF_ENABLED_KEY = "pref_adhan_vibration_enabled"
    const val PREF_PATTERN_KEY = "pref_vibration_pattern"

    const val PATTERN_GENTLE = "gentle"
    const val PATTERN_SIMPLE = "short"
    const val PATTERN_STANDARD = "standard"
    const val PATTERN_HEARTBEAT = "heartbeat"
    const val PATTERN_CONTINUOUS = "continuous"

    data class VibrationSpec(
        val timings: LongArray,
        val amplitudes: IntArray,
        val loopsDuringAdhan: Boolean
    )

    fun specForPattern(pattern: String): VibrationSpec = when (pattern) {
        PATTERN_GENTLE -> VibrationSpec(
            // Very soft, calm double nudge — low motor intensity on API 26+ devices
            timings = longArrayOf(0L, 85L, 140L, 85L),
            amplitudes = intArrayOf(0, 78, 0, 64),
            loopsDuringAdhan = false
        )
        PATTERN_SIMPLE -> VibrationSpec(
            // Single brief, crisp pulse — simple and unobtrusive
            timings = longArrayOf(0L, 150L),
            amplitudes = intArrayOf(0, 125),
            loopsDuringAdhan = false
        )
        PATTERN_HEARTBEAT -> VibrationSpec(
            // Gentle rhythmic double-beat pattern
            timings = longArrayOf(0L, 140L, 120L, 210L, 380L, 140L, 120L, 210L),
            amplitudes = intArrayOf(0, 135, 0, 200, 0, 135, 0, 200),
            loopsDuringAdhan = false
        )
        PATTERN_CONTINUOUS, "during_azan" -> VibrationSpec(
            // Repeating call-like vibration while Adhan plays
            timings = longArrayOf(0L, 750L, 950L),
            amplitudes = intArrayOf(0, 215, 0),
            loopsDuringAdhan = true
        )
        else -> VibrationSpec(
            // Standard crisp two-pulse alert (non-looping)
            timings = longArrayOf(0L, 340L, 220L, 340L),
            amplitudes = intArrayOf(0, 190, 0, 190),
            loopsDuringAdhan = false
        )
    }

    private fun resolveVibrator(context: Context): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    /**
     * Triggers vibration according to user preference.
     * Returns the active [Vibrator] instance if vibration started, or null if disabled/unsupported.
     */
    fun triggerVibration(
        context: Context,
        enabled: Boolean,
        pattern: String,
        allowLooping: Boolean
    ): Vibrator? {
        if (!enabled || pattern == "silent" || pattern == "off") return null

        return try {
            val vibrator = resolveVibrator(context) ?: return null
            if (!vibrator.hasVibrator()) return null

            val spec = specForPattern(pattern)
            val repeatIndex = if (allowLooping && spec.loopsDuringAdhan) 0 else -1

            vibrator.cancel()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val effect = if (vibrator.hasAmplitudeControl()) {
                    VibrationEffect.createWaveform(spec.timings, spec.amplitudes, repeatIndex)
                } else {
                    VibrationEffect.createWaveform(spec.timings, repeatIndex)
                }
                vibrator.vibrate(effect)
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(spec.timings, repeatIndex)
            }
            vibrator
        } catch (e: Exception) {
            Log.e("AdhanVibrationHelper", "Failed to trigger vibration", e)
            null
        }
    }

    /** Plays a single non-looping haptic preview for Settings UI feedback. */
    fun previewVibration(context: Context, pattern: String) {
        triggerVibration(
            context = context,
            enabled = true,
            pattern = pattern,
            allowLooping = false
        )
    }
}
