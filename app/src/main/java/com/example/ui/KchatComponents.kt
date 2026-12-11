package com.example.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.util.Base64
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalKchatPalette
import com.google.firebase.Timestamp
import java.io.ByteArrayOutputStream
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun KchatAiOrb(
    modifier: Modifier = Modifier,
    size: Dp = 28.dp
) {
    val palette = LocalKchatPalette.current
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val center = Offset(w / 2f, h / 2f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    palette.accent.copy(alpha = 0.35f),
                    palette.accent.copy(alpha = 0.08f),
                    Color.Transparent
                ),
                center = center,
                radius = w * 0.55f
            ),
            radius = w * 0.5f,
            center = center
        )
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(palette.accent, Color(0xFF0077FF), Color(0xFF06B6D4)),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            ),
            radius = w * 0.38f,
            center = center,
            style = Stroke(width = w * 0.11f)
        )
        val spark = Path().apply {
            moveTo(center.x, center.y - w * 0.2f)
            lineTo(center.x + w * 0.07f, center.y - w * 0.07f)
            lineTo(center.x + w * 0.2f, center.y)
            lineTo(center.x + w * 0.07f, center.y + w * 0.07f)
            lineTo(center.x, center.y + w * 0.2f)
            lineTo(center.x - w * 0.07f, center.y + w * 0.07f)
            lineTo(center.x - w * 0.2f, center.y)
            lineTo(center.x - w * 0.07f, center.y - w * 0.07f)
            close()
        }
        drawPath(spark, color = palette.accent)
    }
}

fun decodeDataUriBitmap(dataUri: String?): Bitmap? {
    if (dataUri.isNullOrBlank()) return null
    return try {
        val base64Part = dataUri.substringAfter("base64,", dataUri)
        val bytes = Base64.decode(base64Part, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    } catch (_: Exception) {
        null
    }
}

@Composable
fun KchatAvatar(
    name: String,
    photoData: String?,
    size: Dp = 48.dp,
    showOnlineDot: Boolean = false,
    isOnline: Boolean = false,
    isGroup: Boolean = false,
    modifier: Modifier = Modifier
) {
    val palette = LocalKchatPalette.current
    val bitmap = remember(photoData) { decodeDataUriBitmap(photoData) }
    val initial = name.trim().firstOrNull()?.uppercase() ?: if (isGroup) "G" else "K"

    Box(modifier = modifier.size(size)) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "$name avatar",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .border(1.dp, palette.border, CircleShape)
            )
        } else {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(
                        if (isGroup) MaterialTheme.colorScheme.secondary
                        else palette.accent.copy(alpha = 0.2f)
                    )
                    .border(1.5.dp, palette.accent.copy(alpha = 0.55f), CircleShape)
            ) {
                Text(
                    text = initial,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isGroup) Color.White else palette.accent
                )
            }
        }
        if (showOnlineDot && isOnline) {
            Box(
                modifier = Modifier
                    .size(13.dp)
                    .align(Alignment.BottomEnd)
                    .offset(x = (-1).dp, y = (-1).dp)
                    .clip(CircleShape)
                    .background(palette.onlineGreen)
                    .border(2.dp, palette.panel, CircleShape)
            )
        }
    }
}

@Composable
fun DeliveryStatusTicks(status: String) {
    val palette = LocalKchatPalette.current
    when (status) {
        "read" -> Icon(
            imageVector = Icons.Default.DoneAll,
            contentDescription = "Read",
            tint = palette.readBlue,
            modifier = Modifier.size(16.dp)
        )
        "delivered" -> Icon(
            imageVector = Icons.Default.DoneAll,
            contentDescription = "Delivered",
            tint = palette.muted,
            modifier = Modifier.size(16.dp)
        )
        else -> Icon(
            imageVector = Icons.Default.Check,
            contentDescription = "Sent",
            tint = palette.muted,
            modifier = Modifier.size(15.dp)
        )
    }
}

@Composable
fun ChatWallpaperBackground(
    wallpaperKey: String,
    customWallpaperData: String?,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalKchatPalette.current
    val customBitmap = remember(customWallpaperData) { decodeDataUriBitmap(customWallpaperData) }

    val gradientColors: List<Color>? = when (wallpaperKey) {
        "midnight" -> listOf(Color(0xFF050A14), Color(0xFF0A1D2E), Color(0xFF04080F))
        "aurora" -> listOf(Color(0xFF051821), Color(0xFF0B3B49), Color(0xFF072330))
        "desert" -> listOf(Color(0xFF2B1C12), Color(0xFF4A2E1B), Color(0xFF1E130C))
        "ocean" -> listOf(Color(0xFF05192B), Color(0xFF0A3954), Color(0xFF072338))
        "flowers" -> listOf(Color(0xFF281229), Color(0xFF45193B), Color(0xFF1A0D1C))
        else -> null
    }

    Box(modifier = modifier.background(palette.bg)) {
        if (customBitmap != null && (wallpaperKey == "custom" || wallpaperKey == "ai" || wallpaperKey.isEmpty())) {
            Image(
                bitmap = customBitmap.asImageBitmap(),
                contentDescription = "Chat wallpaper",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                alpha = 0.42f
            )
        } else if (gradientColors != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(gradientColors))
            )
        } else {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val step = 44.dp.toPx()
                val stroke = palette.border.copy(alpha = 0.2f)
                var y = step
                while (y < size.height) {
                    var x = step
                    while (x < size.width) {
                        drawLine(
                            color = stroke,
                            start = Offset(x - 6f, y),
                            end = Offset(x + 6f, y),
                            strokeWidth = 1.5f,
                            cap = StrokeCap.Round
                        )
                        x += step
                    }
                    y += step
                }
            }
        }
        content()
    }
}

fun formatShortTime(ts: Timestamp?): String {
    if (ts == null) return ""
    val fmt = SimpleDateFormat("HH:mm", Locale.getDefault())
    return fmt.format(ts.toDate())
}

object MediaCodecHelper {
    fun compressBitmapToDataUri(bitmap: Bitmap, maxDim: Int = 720, maxBytes: Int = 280_000): String {
        val ratio = minOf(maxDim.toFloat() / bitmap.width, maxDim.toFloat() / bitmap.height, 1f)
        val w = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val h = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        val scaled = if (ratio < 1f) Bitmap.createScaledBitmap(bitmap, w, h, true) else bitmap
        val out = ByteArrayOutputStream()
        var quality = 78
        scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
        while (out.size() > maxBytes && quality > 28) {
            out.reset()
            quality -= 15
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
        }
        return "data:image/jpeg;base64," + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }

    fun compressImageUriToDataUri(context: Context, uri: Uri, maxBytes: Int = 280_000): String? {
        return try {
            val stream = context.contentResolver.openInputStream(uri) ?: return null
            val bitmap = BitmapFactory.decodeStream(stream)
            stream.close()
            bitmap?.let { compressBitmapToDataUri(it, maxBytes = maxBytes) }
        } catch (_: Exception) {
            null
        }
    }

    fun readDocumentToDataUri(context: Context, uri: Uri, maxBytes: Int = 300_000): Pair<String, String>? {
        return try {
            var name = "Document"
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && cursor.moveToFirst()) {
                    name = cursor.getString(idx) ?: "Document"
                }
            }
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
            if (bytes.size > maxBytes) {
                return name to "SIZE_EXCEEDED"
            }
            val mime = context.contentResolver.getType(uri) ?: "application/octet-stream"
            val dataUri = "data:$mime;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
            name to dataUri
        } catch (_: Exception) {
            null
        }
    }
}

class VoiceNoteManager(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var recordFile: File? = null
    private var player: MediaPlayer? = null

    fun startRecording(): Boolean {
        return try {
            stopRecording(cancel = true)
            val file = File.createTempFile("kchat_voice_", ".m4a", context.cacheDir)
            recordFile = file
            val rec = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            rec.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(32000)
                setAudioSamplingRate(16000)
                setMaxDuration(45_000)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }
            recorder = rec
            true
        } catch (_: Exception) {
            false
        }
    }

    fun stopRecording(cancel: Boolean = false): String? {
        try {
            recorder?.apply {
                stop()
                release()
            }
        } catch (_: Exception) {
        } finally {
            recorder = null
        }
        val file = recordFile
        recordFile = null
        if (cancel || file == null || !file.exists()) {
            file?.delete()
            return null
        }
        return try {
            val bytes = file.readBytes()
            file.delete()
            if (bytes.isEmpty() || bytes.size > 320_000) null
            else "data:audio/mp4;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
        } catch (_: Exception) {
            null
        }
    }

    fun playDataUri(
        dataUri: String,
        voicePresetKey: String = "normal",
        onFinished: () -> Unit
    ) {
        stopPlayback()
        try {
            val b64 = dataUri.substringAfter("base64,", dataUri)
            val bytes = Base64.decode(b64, Base64.DEFAULT)
            val temp = File.createTempFile("kchat_play_", ".m4a", context.cacheDir)
            temp.writeBytes(bytes)
            player = MediaPlayer().apply {
                setDataSource(temp.absolutePath)
                setOnCompletionListener {
                    temp.delete()
                    stopPlayback()
                    onFinished()
                }
                prepare()
                com.example.util.KchatSoundEngine.applyVoiceEffect(this, voicePresetKey)
                start()
            }
        } catch (_: Exception) {
            onFinished()
        }
    }

    fun stopPlayback() {
        try {
            player?.stop()
            player?.release()
        } catch (_: Exception) {
        } finally {
            player = null
        }
    }
}

private val URL_REGEX = Regex("(https?://[\\w\\-._~:/?#\\[\\]@!$&'()*+,;=%]+)")

fun extractUrls(text: String): List<String> =
    URL_REGEX.findAll(text).map { it.value }.distinct().toList()
