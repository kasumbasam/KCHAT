package com.example.util

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.media.PlaybackParams
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

enum class VoiceChangerPreset(
    val key: String,
    val label: String,
    val pitch: Float,
    val speed: Float
) {
    NORMAL("normal", "Natural Voice", 1.0f, 1.0f),
    MAN_TO_WOMAN("man_to_woman", "Man → Woman", 1.38f, 1.0f),
    WOMAN_TO_MAN("woman_to_man", "Woman → Man", 0.74f, 1.0f),
    CHILD_TO_MAN("child_to_man", "Child → Man", 0.68f, 0.96f),
    BABY("baby", "Baby Voice", 1.78f, 1.08f);

    companion object {
        fun fromKey(key: String?): VoiceChangerPreset =
            entries.firstOrNull { it.key == key } ?: NORMAL
    }
}

object KchatSoundEngine {

    val messageArrivedStyles = listOf(
        "crystal" to "Crystal Drop",
        "pop" to "Soft Pop",
        "chime" to "Cyber Chime",
        "bell" to "Whisper Bell"
    )

    val audiousArrivalStyles = listOf(
        "aura" to "Aura Tone",
        "spark" to "Double Spark",
        "harmonic" to "Harmonic Pulse"
    )

    fun applyVoiceEffect(player: MediaPlayer, presetKey: String?) {
        val preset = VoiceChangerPreset.fromKey(presetKey)
        try {
            val params = PlaybackParams()
                .setPitch(preset.pitch)
                .setSpeed(preset.speed)
            player.playbackParams = params
        } catch (_: Exception) {
        }
    }

    /**
     * Plays a custom in-app synthesized PCM sound using USAGE_MEDIA (completely decoupled from
     * Android system notification ringtones & phone notification volume).
     */
    fun playMessageArrivedSound(style: String) {
        when (style) {
            "pop" -> playToneSequence(listOf(520.0 to 70, 780.0 to 80), gain = 0.25)
            "chime" -> playToneSequence(listOf(880.0 to 80, 1174.66 to 120), gain = 0.22)
            "bell" -> playToneSequence(listOf(1046.5 to 140), gain = 0.20)
            else -> playToneSequence(listOf(659.25 to 75, 987.77 to 110), gain = 0.22)
        }
    }

    /**
     * Plays the custom "Audious Arrival" in-chat entry/audio arrival sound exclusively when a
     * group or private chat is opened in-app.
     */
    fun playAudiousArrivalSound(style: String) {
        when (style) {
            "spark" -> playToneSequence(listOf(587.33 to 70, 880.0 to 70, 1318.5 to 130), gain = 0.22)
            "harmonic" -> playToneSequence(listOf(440.0 to 90, 554.37 to 90, 659.25 to 140), gain = 0.22)
            else -> playToneSequence(listOf(523.25 to 85, 659.25 to 85, 783.99 to 150), gain = 0.22)
        }
    }

    private fun playToneSequence(notes: List<Pair<Double, Int>>, gain: Double) {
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
                    val env = exp(-4.5 * i / count.toDouble())
                    val sample = sin(2.0 * PI * freq * t) * env * gain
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
                val totalMs = notes.sumOf { it.second }.toLong() + 120L
                Thread.sleep(totalMs)
                track.stop()
                track.release()
            } catch (_: Exception) {
            }
        }
    }
}
