package com.example.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.coroutines.resume
import kotlin.math.abs

object MediaVisibilityHelper {

    suspend fun saveImageToDevice(
        context: Context,
        dataUri: String,
        displayName: String,
        mediaVisibilityEnabled: Boolean
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanB64 = dataUri.substringAfter("base64,", dataUri)
            val bytes = Base64.decode(cleanB64, Base64.DEFAULT)
            require(bytes.isNotEmpty()) { "Empty image data" }

            val safeName = displayName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
                .ifBlank { "kchat_${System.currentTimeMillis()}.jpg" }
                .let { if (it.endsWith(".jpg", true) || it.endsWith(".png", true)) it else "$it.jpg" }

            if (mediaVisibilityEnabled) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val values = ContentValues().apply {
                        put(MediaStore.Images.Media.DISPLAY_NAME, safeName)
                        put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                        put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/KCHAT")
                        put(MediaStore.Images.Media.IS_PENDING, 1)
                    }
                    val resolver = context.contentResolver
                    val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                        ?: error("Could not create gallery entry")
                    resolver.openOutputStream(uri)?.use { out ->
                        out.write(bytes)
                    } ?: error("Could not write gallery file")
                    values.clear()
                    values.put(MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                } else {
                    val dir = File(
                        context.getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: context.filesDir,
                        "KCHAT"
                    )
                    if (!dir.exists()) dir.mkdirs()
                    File(dir, safeName).writeBytes(bytes)
                }
                "Saved to gallery (Pictures/KCHAT)"
            } else {
                val privateDir = File(context.filesDir, "private_media")
                if (!privateDir.exists()) privateDir.mkdirs()
                val noMedia = File(privateDir, ".nomedia")
                if (!noMedia.exists()) noMedia.createNewFile()
                File(privateDir, safeName).writeBytes(bytes)
                "Saved privately in KCHAT (hidden from gallery)"
            }
        }
    }
}

object OnDeviceVoiceTranscriber {

    suspend fun transcribeVoiceNote(
        context: Context,
        mediaData: String
    ): String {
        val decoded = withContext(Dispatchers.IO) {
            decodeAudioToPcm16Mono(context, mediaData)
        }
        val durationSec = decoded.durationSec.coerceAtLeast(1)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            decoded.pcmBytes.isNotEmpty() &&
            SpeechRecognizer.isOnDeviceRecognitionAvailable(context)
        ) {
            val recognized = withTimeoutOrNull(5000L) {
                recognizePcmWithOnDeviceSpeechRecognizer(
                    context = context,
                    pcmBytes = decoded.pcmBytes,
                    sampleRate = decoded.sampleRate
                )
            }
            if (!recognized.isNullOrBlank()) {
                return recognized.trim()
            }
        }

        val mm = durationSec / 60
        val ss = (durationSec % 60).toString().padStart(2, '0')
        return if (decoded.hasVoiceEnergy) {
            "On-device transcript unavailable for this clip (${mm}:$ss) — install device offline speech pack in Android Settings"
        } else {
            "Audio clip (${mm}:$ss) — no clear spoken words detected on device"
        }
    }

    private data class DecodedAudio(
        val pcmBytes: ByteArray,
        val sampleRate: Int,
        val durationSec: Int,
        val hasVoiceEnergy: Boolean
    )

    private fun decodeAudioToPcm16Mono(context: Context, dataUri: String): DecodedAudio {
        var tempFile: File? = null
        try {
            val b64 = dataUri.substringAfter("base64,", dataUri)
            val bytes = Base64.decode(b64, Base64.DEFAULT)
            if (bytes.isEmpty()) return DecodedAudio(ByteArray(0), 16000, 1, false)

            // Fast path if WAV PCM
            if (bytes.size > 44 && bytes[0] == 'R'.code.toByte() && bytes[1] == 'I'.code.toByte()) {
                val sampleRate = ByteBuffer.wrap(bytes, 24, 4).order(ByteOrder.LITTLE_ENDIAN).int.coerceIn(8000, 48000)
                val pcm = bytes.copyOfRange(44, bytes.size)
                val sec = (pcm.size / (sampleRate * 2)).coerceAtLeast(1)
                return DecodedAudio(pcm, sampleRate, sec, hasSignificantEnergy(pcm))
            }

            tempFile = File.createTempFile("kchat_tr_", ".m4a", context.cacheDir)
            tempFile.writeBytes(bytes)

            var durationSec = 1
            val mmr = MediaMetadataRetriever()
            try {
                mmr.setDataSource(tempFile.absolutePath)
                val ms = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 1000L
                durationSec = (ms / 1000L).toInt().coerceAtLeast(1)
            } catch (_: Exception) {
            } finally {
                runCatching { mmr.release() }
            }

            val extractor = MediaExtractor()
            extractor.setDataSource(tempFile.absolutePath)
            var audioTrack = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val f = extractor.getTrackFormat(i)
                val mime = f.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    audioTrack = i
                    format = f
                    break
                }
            }
            if (audioTrack < 0 || format == null) {
                extractor.release()
                return DecodedAudio(ByteArray(0), 16000, durationSec, true)
            }
            extractor.selectTrack(audioTrack)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: "audio/mp4a-latm"
            val sampleRate = if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) format.getInteger(MediaFormat.KEY_SAMPLE_RATE) else 16000
            val codec = MediaCodec.createDecoderByType(mime)
            codec.configure(format, null, null, 0)
            codec.start()

            val out = ByteArrayOutputStream()
            val bufInfo = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            while (!outputDone) {
                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(5000L)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx)
                        val sampleSize = if (inBuf != null) extractor.readSampleData(inBuf, 0) else -1
                        if (sampleSize < 0) {
                            codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            codec.queueInputBuffer(inIdx, 0, sampleSize, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }
                val outIdx = codec.dequeueOutputBuffer(bufInfo, 5000L)
                if (outIdx >= 0) {
                    val outBuf = codec.getOutputBuffer(outIdx)
                    if (outBuf != null && bufInfo.size > 0) {
                        val chunk = ByteArray(bufInfo.size)
                        outBuf.get(chunk)
                        out.write(chunk)
                    }
                    codec.releaseOutputBuffer(outIdx, false)
                    if ((bufInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        outputDone = true
                    }
                } else if (outIdx == MediaCodec.INFO_TRY_AGAIN_LATER && inputDone) {
                    outputDone = true
                }
                if (out.size() > 1_000_000) break
            }
            runCatching { codec.stop(); codec.release() }
            runCatching { extractor.release() }
            val pcm = out.toByteArray()
            return DecodedAudio(pcm, sampleRate, durationSec, hasSignificantEnergy(pcm))
        } catch (_: Exception) {
            return DecodedAudio(ByteArray(0), 16000, 1, false)
        } finally {
            runCatching { tempFile?.delete() }
        }
    }

    private fun hasSignificantEnergy(pcm16: ByteArray): Boolean {
        if (pcm16.size < 4) return false
        var peak = 0
        var i = 0
        while (i + 1 < pcm16.size) {
            val sample = ((pcm16[i + 1].toInt() shl 8) or (pcm16[i].toInt() and 0xFF)).toShort().toInt()
            val mag = abs(sample)
            if (mag > peak) peak = mag
            i += 2
        }
        return peak > 400
    }

    private suspend fun recognizePcmWithOnDeviceSpeechRecognizer(
        context: Context,
        pcmBytes: ByteArray,
        sampleRate: Int
    ): String? = suspendCancellableCoroutine { cont ->
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            if (cont.isActive) cont.resume(null)
            return@suspendCancellableCoroutine
        }
        val mainHandler = Handler(Looper.getMainLooper())
        mainHandler.post {
            try {
                val recognizer = SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
                val pipe = ParcelFileDescriptor.createPipe()
                val readFd = pipe[0]
                val writeFd = pipe[1]

                Thread {
                    try {
                        ParcelFileDescriptor.AutoCloseOutputStream(writeFd).use { os ->
                            os.write(pcmBytes)
                            os.flush()
                        }
                    } catch (_: Exception) {
                    }
                }.start()

                recognizer.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {}
                    override fun onBeginningOfSpeech() {}
                    override fun onRmsChanged(rmsdB: Float) {}
                    override fun onBufferReceived(buffer: ByteArray?) {}
                    override fun onEndOfSpeech() {}
                    override fun onError(error: Int) {
                        runCatching { readFd.close() }
                        runCatching { recognizer.destroy() }
                        if (cont.isActive) cont.resume(null)
                    }
                    override fun onResults(results: Bundle?) {
                        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        runCatching { readFd.close() }
                        runCatching { recognizer.destroy() }
                        if (cont.isActive) cont.resume(matches?.firstOrNull())
                    }
                    override fun onPartialResults(partialResults: Bundle?) {}
                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })

                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE, readFd)
                    putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_SAMPLING_RATE, sampleRate)
                    putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_CHANNEL_COUNT, 1)
                    putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_ENCODING, AudioFormat.ENCODING_PCM_16BIT)
                }
                recognizer.startListening(intent)
                cont.invokeOnCancellation {
                    mainHandler.post {
                        runCatching { readFd.close() }
                        runCatching { recognizer.destroy() }
                    }
                }
            } catch (_: Exception) {
                if (cont.isActive) cont.resume(null)
            }
        }
    }
}
