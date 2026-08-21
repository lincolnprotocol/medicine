package com.example.ui.haptics

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * Unified Haptic Feedback Service for CureTrack.
 * Delivers distinct, accessible vibration signatures for the Hold-to-Verify
 * slider progression, tactile milestones, affirmative completion, and urgent alerts
 * so users can operate the app with confidence without requiring constant visual focus.
 */
object UnifiedHapticFeedbackService {

    private fun getVibrator(context: Context): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vibratorManager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    /**
     * Light initial tactile touch down.
     */
    fun performTouchAcquired(context: Context) {
        try {
            val vibrator = getVibrator(context) ?: return
            if (!vibrator.hasVibrator()) return

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                if (vibrator.hasAmplitudeControl()) {
                    vibrator.vibrate(VibrationEffect.createOneShot(18L, 50))
                } else {
                    vibrator.vibrate(VibrationEffect.createOneShot(18L, VibrationEffect.DEFAULT_AMPLITUDE))
                }
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(18L)
            }
        } catch (_: Exception) {}
    }

    /**
     * Continuous dynamic progression pulse where duration (20ms -> 80ms)
     * and amplitude (40 -> 255) scale smoothly as the hold fraction increases.
     */
    fun performHoldProgression(context: Context, progressFraction: Float) {
        try {
            val vibrator = getVibrator(context) ?: return
            if (!vibrator.hasVibrator()) return

            val clampedFraction = progressFraction.coerceIn(0f, 1f)
            val durationMs = (20f + (clampedFraction * 60f)).toLong().coerceIn(15L, 85L)
            val amplitude = (40f + (clampedFraction * 200f)).toInt().coerceIn(1, 255)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                if (vibrator.hasAmplitudeControl()) {
                    vibrator.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
                } else {
                    vibrator.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
                }
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(durationMs)
            }
        } catch (_: Exception) {}
    }

    /**
     * Distinct tactile milestone click when passing 25%, 50%, 75% thresholds.
     */
    fun performMilestoneClick(context: Context, milestonePercent: Int) {
        try {
            val vibrator = getVibrator(context) ?: return
            if (!vibrator.hasVibrator()) return

            val amplitude = when (milestonePercent) {
                25 -> 80
                50 -> 140
                75 -> 200
                else -> 100
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                if (vibrator.hasAmplitudeControl()) {
                    vibrator.vibrate(VibrationEffect.createOneShot(30L, amplitude))
                } else {
                    vibrator.vibrate(VibrationEffect.createOneShot(30L, VibrationEffect.DEFAULT_AMPLITUDE))
                }
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(30L)
            }
        } catch (_: Exception) {}
    }

    /**
     * Rhythmic harmonic confirmation pattern when the 3-second verification completes.
     * Rhythmic signature: [burst1, pause, burst2, pause, triumphant_affirmation]
     */
    fun performVerificationSuccess(context: Context) {
        try {
            val vibrator = getVibrator(context) ?: return
            if (!vibrator.hasVibrator()) return

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val timings = longArrayOf(0, 60, 40, 75, 40, 220)
                if (vibrator.hasAmplitudeControl()) {
                    val amplitudes = intArrayOf(0, 140, 0, 190, 0, 255)
                    vibrator.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
                } else {
                    vibrator.vibrate(VibrationEffect.createWaveform(timings, -1))
                }
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(longArrayOf(0, 60, 40, 75, 40, 220), -1)
            }
        } catch (_: Exception) {}
    }

    /**
     * Descending double warning rumble when hold is released prematurely.
     */
    fun performHoldCancelledEarly(context: Context) {
        try {
            val vibrator = getVibrator(context) ?: return
            if (!vibrator.hasVibrator()) return

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val timings = longArrayOf(0, 45, 30, 45)
                if (vibrator.hasAmplitudeControl()) {
                    val amplitudes = intArrayOf(0, 180, 0, 120)
                    vibrator.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
                } else {
                    vibrator.vibrate(VibrationEffect.createWaveform(timings, -1))
                }
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(longArrayOf(0, 45, 30, 45), -1)
            }
        } catch (_: Exception) {}
    }

    /**
     * High-priority triple-pulse for incoming Angel alerts and missed dose alarms.
     */
    fun performUrgentAlert(context: Context) {
        try {
            val vibrator = getVibrator(context) ?: return
            if (!vibrator.hasVibrator()) return

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val timings = longArrayOf(0, 120, 80, 120, 80, 200)
                if (vibrator.hasAmplitudeControl()) {
                    val amplitudes = intArrayOf(0, 220, 0, 220, 0, 255)
                    vibrator.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
                } else {
                    vibrator.vibrate(VibrationEffect.createWaveform(timings, -1))
                }
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(longArrayOf(0, 120, 80, 120, 80, 200), -1)
            }
        } catch (_: Exception) {}
    }
}
