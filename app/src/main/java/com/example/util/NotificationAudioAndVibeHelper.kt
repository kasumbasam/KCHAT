package com.example.util

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.ui.graphics.Color
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

data class NotificationToneItem(val key: String, val label: String)
data class CallRingtoneItem(val key: String, val label: String)
data class VibrationItem(val key: String, val label: String)
data class PopupItem(val key: String, val label: String)
data class LightColorItem(val key: String, val label: String, val color: Color)

object NotificationAudioAndVibeHelper {

    val notificationTones = listOf(
        NotificationToneItem("default", "KCHAT Classic"),
        NotificationToneItem("chime", "Cyber Chime"),
        NotificationToneItem("cosmic", "Cosmic Pulse"),
        NotificationToneItem("marimba", "Marimba Drop"),
        NotificationToneItem("pop", "Soft Pop"),
        NotificationToneItem("pulse", "Harmonic Pulse"),
        NotificationToneItem("ripple", "Aqua Ripple"),
        NotificationToneItem("whisper", "Whisper Bell")
    )

    val callRingtones = listOf(
        CallRingtoneItem("default", "KCHAT Ring"),
        CallRingtoneItem("ring_1", "Classic Dual Ring"),
        CallRingtoneItem("ring_2", "Digital Bell"),
        CallRingtoneItem("melody", "Warm Arpeggio"),
        CallRingtoneItem("chime", "Ascending Chimes"),
        CallRingtoneItem("synth", "Neon Synth Pulse")
    )

    val vibrationOptions = listOf(
        VibrationItem("off", "Off"),
        VibrationItem("default", "Default"),
        VibrationItem("short", "Short"),
        VibrationItem("long", "Long")
    )

    val popupOptions = listOf(
        PopupItem("no_popup", "No popup"),
        PopupItem("screen_on", "Only when screen \"on\""),
        PopupItem("screen_off", "Only when screen \"off\""),
        PopupItem("always", "Always show popup")
    )

    val lightColorOptions = listOf(
        LightColorItem("none", "None", Color.Transparent),
        LightColorItem("white", "White", Color.White),
        LightColorItem("red", "Red", Color(0xFFEF5350)),
        LightColorItem("yellow", "Yellow", Color(0xFFFFEE58)),
        LightColorItem("green", "Green", Color(0xFF26A69A)),
        LightColorItem("cyan", "Cyan", Color(0xFF00E5FF)),
        LightColorItem("blue", "Blue", Color(0xFF42A5F5)),
        LightColorItem("purple", "Purple", Color(0xFFAB47BC))
    )

    fun getNotificationToneLabel(key: String): String =
        notificationTones.firstOrNull { it.key == key }?.label ?: "KCHAT Classic"

    fun getCallRingtoneLabel(key: String): String =
        callRingtones.firstOrNull { it.key == key }?.label ?: "KCHAT Ring"

    fun getVibrationLabel(key: String): String =
        vibrationOptions.firstOrNull { it.key == key }?.label ?: "Default"

    fun getPopupLabel(key: String): String =
        popupOptions.firstOrNull { it.key == key }?.label ?: "No popup"

    fun getLightColorItem(key: String): LightColorItem =
        lightColorOptions.firstOrNull { it.key == key } ?: lightColorOptions[1]

    /**
     * Preview notification tone with real in-app PCM audio.
     */
    fun playNotificationTone(key: String) {
        val notes = when (key) {
            "chime" -> listOf(880.0 to 80, 1174.66 to 130)
            "cosmic" -> listOf(440.0 to 70, 659.25 to 70, 880.0 to 140)
            "marimba" -> listOf(523.25 to 70, 659.25 to 70, 783.99 to 120)
            "pop" -> listOf(520.0 to 60, 780.0 to 80)
            "pulse" -> listOf(440.0 to 80, 554.37 to 80, 659.25 to 120)
            "ripple" -> listOf(587.33 to 65, 880.0 to 65, 1318.5 to 130)
            "whisper" -> listOf(1046.5 to 140)
            else -> listOf(659.25 to 75, 987.77 to 120) // default
        }
        playPcmNotes(notes, gain = 0.26)
    }

    /**
     * Preview call ringtone with real in-app PCM audio.
     */
    fun playCallRingtone(key: String) {
        val notes = when (key) {
            "ring_1" -> listOf(440.0 to 130, 480.0 to 130, 440.0 to 130, 480.0 to 220)
            "ring_2" -> listOf(1046.5 to 85, 1318.5 to 85, 1567.98 to 160)
            "melody" -> listOf(523.25 to 90, 659.25 to 90, 783.99 to 90, 1046.5 to 180)
            "chime" -> listOf(659.25 to 85, 783.99 to 85, 987.77 to 85, 1318.5 to 170)
            "synth" -> listOf(587.33 to 75, 739.99 to 75, 880.0 to 75, 1174.66 to 180)
            else -> listOf(853.0 to 110, 960.0 to 110, 0.0 to 50, 853.0 to 110, 960.0 to 180) // default ring
        }
        playPcmNotes(notes, gain = 0.28)
    }

    /**
     * Subtle in-app sound when a message is sent or received inside an open chat.
     */
    fun playConversationTone(outgoing: Boolean) {
        if (outgoing) {
            playPcmNotes(listOf(784.0 to 40, 988.0 to 55), gain = 0.18)
        } else {
            playPcmNotes(listOf(659.25 to 45, 880.0 to 60), gain = 0.18)
        }
    }

    /**
     * Preview vibration pattern on device.
     */
    fun vibrate(context: Context, patternKey: String) {
        if (patternKey == "off") return
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator ?: (context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator)
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                when (patternKey) {
                    "short" -> vibrator.vibrate(VibrationEffect.createOneShot(70, VibrationEffect.DEFAULT_AMPLITUDE))
                    "long" -> vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 320, 120, 320), -1))
                    else -> vibrator.vibrate(VibrationEffect.createOneShot(160, VibrationEffect.DEFAULT_AMPLITUDE))
                }
            } else {
                @Suppress("DEPRECATION")
                when (patternKey) {
                    "short" -> vibrator.vibrate(70)
                    "long" -> vibrator.vibrate(longArrayOf(0, 320, 120, 320), -1)
                    else -> vibrator.vibrate(160)
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun playPcmNotes(notes: List<Pair<Double, Int>>, gain: Double) {
        thread(isDaemon = true) {
            val sampleRate = 22050
            val totalSamples = notes.sumOf { (sampleRate * it.second) / 1000 }
            if (totalSamples <= 0) return@thread
            val buffer = ShortArray(totalSamples)
            var offset = 0

            for ((freq, durationMs) in notes) {
                val count = (sampleRate * durationMs) / 1000
                for (i in 0 until count) {
                    val t = i.toDouble() / sampleRate
                    val sample = if (freq > 0.0) {
                        val env = exp(-4.2 * i / count.toDouble())
                        sin(2.0 * PI * freq * t) * env * gain
                    } else {
                        0.0
                    }
                    buffer[offset + i] = (sample * Short.MAX_VALUE).toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        .toShort()
                }
                offset += count
            }

            try {
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(buffer.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(buffer, 0, buffer.size)
                track.play()
                val totalMs = notes.sumOf { it.second }.toLong() + 100L
                Thread.sleep(totalMs)
                track.stop()
                track.release()
            } catch (_: Exception) {
            }
        }
    }
}
