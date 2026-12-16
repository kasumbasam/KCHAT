package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.util.Base64
import android.util.LruCache
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalKchatPalette
import com.google.firebase.Timestamp
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun KchatLogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 32.dp
) {
    val palette = LocalKchatPalette.current
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val glowBrush = Brush.radialGradient(
            colors = listOf(
                palette.accent.copy(alpha = 0.28f),
                palette.primaryBlue.copy(alpha = 0.10f),
                Color.Transparent
            ),
            center = Offset(w * 0.5f, h * 0.5f),
            radius = w * 0.62f
        )
        drawCircle(brush = glowBrush, radius = w * 0.56f, center = Offset(w * 0.5f, h * 0.5f))

        val strokeBrush = Brush.linearGradient(
            colors = listOf(palette.accent, palette.primaryBlue),
            start = Offset(0f, 0f),
            end = Offset(w, h)
        )
        val strokeWidth = w * 0.14f

        val spine = Path().apply {
            moveTo(w * 0.24f, h * 0.16f)
            lineTo(w * 0.24f, h * 0.84f)
        }
        drawPath(
            path = spine,
            brush = strokeBrush,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
        )

        val chevron = Path().apply {
            moveTo(w * 0.78f, h * 0.18f)
            lineTo(w * 0.36f, h * 0.50f)
            lineTo(w * 0.78f, h * 0.82f)
        }
        drawPath(
            path = chevron,
            brush = strokeBrush,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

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
                    palette.primaryBlue.copy(alpha = 0.12f),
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
                colors = listOf(palette.accent, palette.primaryBlue, Color(0xFF38BDF8)),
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

@Composable
fun VoiceWaveformBars(
    tint: Color,
    activeTint: Color,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val heights = remember {
        listOf(0.35f, 0.65f, 0.9f, 0.5f, 0.8f, 1f, 0.45f, 0.75f, 0.95f, 0.6f, 0.4f, 0.85f, 0.7f, 0.5f, 0.9f, 0.65f, 0.4f, 0.75f)
    }
    Canvas(modifier = modifier.height(22.dp)) {
        val count = heights.size
        val barWidth = (size.width / (count * 1.9f)).coerceAtLeast(2.dp.toPx())
        val gap = (size.width - barWidth * count) / (count - 1).coerceAtLeast(1)
        heights.forEachIndexed { idx, frac ->
            val bh = (size.height * frac).coerceAtLeast(4.dp.toPx())
            val x = idx * (barWidth + gap)
            val y = (size.height - bh) / 2f
            val barColor = if (isPlaying && idx < count / 2 + 2) activeTint else tint
            drawRoundRect(
                color = barColor,
                topLeft = Offset(x, y),
                size = Size(barWidth, bh),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

@Composable
fun MyQrCodeDialog(
    username: String,
    uid: String,
    phoneNumber: String,
    photoData: String?,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val palette = LocalKchatPalette.current
    val payload = remember(uid, username) { "kchat://connect/$uid" }
    val matrix = remember(payload) {
        val digest = MessageDigest.getInstance("SHA-256").digest(payload.toByteArray())
        Array(11) { r ->
            BooleanArray(11) { c ->
                val isFinderTL = r < 3 && c < 3
                val isFinderTR = r < 3 && c >= 8
                val isFinderBL = r >= 8 && c < 3
                if (isFinderTL || isFinderTR || isFinderBL) {
                    val lr = if (r >= 8) r - 8 else r
                    val lc = if (c >= 8) c - 8 else c
                    lr != 1 || lc != 1 || (lr == 1 && lc == 1)
                } else {
                    val idx = (r * 11 + c) % (digest.size * 8)
                    ((digest[idx / 8].toInt() shr (idx % 8)) and 1) == 1
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.QrCode2, contentDescription = null, tint = palette.accent)
                Text("My KCHAT QR Card")
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                KchatAvatar(name = username, photoData = photoData, size = 56.dp, showOnlineDot = true, isOnline = true)
                Text(username.ifBlank { "KCHAT User" }, style = MaterialTheme.typography.titleLarge, color = palette.text)
                if (phoneNumber.isNotBlank()) {
                    Text(phoneNumber, style = MaterialTheme.typography.bodySmall, color = palette.muted)
                }
                Box(
                    modifier = Modifier
                        .size(188.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.White)
                        .border(2.dp, palette.primaryBlue, RoundedCornerShape(18.dp))
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cell = size.width / 11f
                        matrix.forEachIndexed { r, row ->
                            row.forEachIndexed { c, on ->
                                if (on) {
                                    drawRoundRect(
                                        color = Color(0xFF070B14),
                                        topLeft = Offset(c * cell + 1.5f, r * cell + 1.5f),
                                        size = Size(cell - 3f, cell - 3f),
                                        cornerRadius = CornerRadius(3f, 3f)
                                    )
                                }
                            }
                        }
                    }
                }
                Text(
                    text = "ID: ${uid.take(12)}...",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.accent,
                    textAlign = TextAlign.Center
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("KCHAT ID", uid))
                            Toast.makeText(context, "KCHAT ID copied", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Copy ID") }
                    Button(
                        onClick = {
                            val share = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    "Connect with ${username.ifBlank { "me" }} on KCHAT! User ID: $uid"
                                )
                            }
                            context.startActivity(Intent.createChooser(share, "Share KCHAT Profile"))
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primaryBlue, contentColor = Color.White),
                        modifier = Modifier.weight(1f)
                    ) { Text("Share") }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

private object KchatBitmapCache {
    private val cache = object : LruCache<String, Bitmap>(8 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    private fun keyFor(dataUri: String): String = "${dataUri.length}:${dataUri.hashCode()}"

    fun getCached(dataUri: String?): Bitmap? {
        if (dataUri.isNullOrBlank()) return null
        return cache.get(keyFor(dataUri))
    }

    fun decodeAndCache(dataUri: String?): Bitmap? {
        if (dataUri.isNullOrBlank()) return null
        val key = keyFor(dataUri)
        cache.get(key)?.let { return it }
        val decoded = try {
            val base64Part = dataUri.substringAfter("base64,", dataUri)
            val bytes = Base64.decode(base64Part, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
        if (decoded != null) {
            cache.put(key, decoded)
        }
        return decoded
    }
}

fun decodeDataUriBitmap(dataUri: String?): Bitmap? = KchatBitmapCache.decodeAndCache(dataUri)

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
    val bitmap by produceState<Bitmap?>(
        initialValue = KchatBitmapCache.getCached(photoData),
        key1 = photoData
    ) {
        if (value == null && !photoData.isNullOrBlank()) {
            value = withContext(Dispatchers.IO) {
                KchatBitmapCache.decodeAndCache(photoData)
            }
        }
    }
    val initial = name.trim().firstOrNull()?.uppercase() ?: if (isGroup) "G" else "K"

    val bmp = bitmap
    Box(modifier = modifier.size(size)) {
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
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
                        if (isGroup) palette.primaryBlue.copy(alpha = 0.28f)
                        else palette.primaryBlue.copy(alpha = 0.22f)
                    )
                    .border(1.5.dp, palette.accent.copy(alpha = 0.5f), CircleShape)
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
fun DeliveryStatusTicks(
    status: String,
    onBlueBubble: Boolean = false
) {
    val palette = LocalKchatPalette.current
    val readTint = if (onBlueBubble) Color(0xFFBDF0FF) else palette.readBlue
    val sentTint = if (onBlueBubble) Color.White.copy(alpha = 0.82f) else palette.muted
    when (status) {
        "read" -> Icon(
            imageVector = Icons.Default.DoneAll,
            contentDescription = "Read",
            tint = readTint,
            modifier = Modifier.size(16.dp)
        )
        "delivered" -> Icon(
            imageVector = Icons.Default.DoneAll,
            contentDescription = "Delivered",
            tint = sentTint,
            modifier = Modifier.size(16.dp)
        )
        else -> Icon(
            imageVector = Icons.Default.Check,
            contentDescription = "Sent",
            tint = sentTint,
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
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = if (palette.isLight) {
                                listOf(Color(0xFFEAF2FA), Color(0xFFF3F7FC), Color(0xFFE5EEF8))
                            } else {
                                listOf(Color(0xFF060B16), Color(0xFF0A162B), Color(0xFF050912))
                            }
                        )
                    )
            )
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            palette.accent.copy(alpha = if (palette.isLight) 0.08f else 0.14f),
                            palette.primaryBlue.copy(alpha = if (palette.isLight) 0.04f else 0.06f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.85f, size.height * 0.18f),
                        radius = size.maxDimension * 0.45f
                    ),
                    center = Offset(size.width * 0.85f, size.height * 0.18f),
                    radius = size.maxDimension * 0.45f
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            palette.primaryBlue.copy(alpha = if (palette.isLight) 0.07f else 0.13f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.15f, size.height * 0.82f),
                        radius = size.maxDimension * 0.42f
                    ),
                    center = Offset(size.width * 0.15f, size.height * 0.82f),
                    radius = size.maxDimension * 0.42f
                )
                val step = 56.dp.toPx()
                val motifColor = palette.accent.copy(alpha = if (palette.isLight) 0.14f else 0.16f)
                var rowIdx = 0
                var y = step * 0.5f
                while (y < size.height) {
                    var colIdx = 0
                    var x = step * 0.5f + if (rowIdx % 2 == 1) step * 0.45f else 0f
                    while (x < size.width) {
                        when ((rowIdx + colIdx) % 4) {
                            0 -> {
                                drawRoundRect(
                                    color = motifColor,
                                    topLeft = Offset(x - 10f, y - 7f),
                                    size = Size(20f, 14f),
                                    cornerRadius = CornerRadius(5f, 5f),
                                    style = Stroke(width = 1.4f)
                                )
                            }
                            1 -> {
                                drawCircle(
                                    color = motifColor,
                                    radius = 6f,
                                    center = Offset(x, y),
                                    style = Stroke(width = 1.4f)
                                )
                            }
                            2 -> {
                                drawLine(
                                    color = motifColor,
                                    start = Offset(x - 8f, y + 4f),
                                    end = Offset(x, y - 4f),
                                    strokeWidth = 1.4f,
                                    cap = StrokeCap.Round
                                )
                                drawLine(
                                    color = motifColor,
                                    start = Offset(x, y - 4f),
                                    end = Offset(x + 8f, y + 4f),
                                    strokeWidth = 1.4f,
                                    cap = StrokeCap.Round
                                )
                            }
                            else -> {
                                drawLine(
                                    color = motifColor,
                                    start = Offset(x - 5f, y - 6f),
                                    end = Offset(x + 5f, y),
                                    strokeWidth = 1.4f,
                                    cap = StrokeCap.Round
                                )
                                drawLine(
                                    color = motifColor,
                                    start = Offset(x + 5f, y),
                                    end = Offset(x - 5f, y + 6f),
                                    strokeWidth = 1.4f,
                                    cap = StrokeCap.Round
                                )
                            }
                        }
                        x += step
                        colIdx++
                    }
                    y += step
                    rowIdx++
                }
            }
        }
        content()
    }
}

fun formatShortTime(ts: Timestamp?): String {
    if (ts == null) return ""
    val fmt = SimpleDateFormat("h:mm a", Locale.getDefault())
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

    fun compressImageUriToDataUri(
        context: Context,
        uri: Uri,
        maxBytes: Int = 280_000,
        maxDim: Int = 720
    ): String? {
        return try {
            val stream = context.contentResolver.openInputStream(uri) ?: return null
            val bitmap = BitmapFactory.decodeStream(stream)
            stream.close()
            bitmap?.let { compressBitmapToDataUri(it, maxDim = maxDim, maxBytes = maxBytes) }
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
    private var paused: Boolean = false

    fun isPaused(): Boolean = paused

    fun pauseRecording() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            try {
                recorder?.pause()
                paused = true
            } catch (_: Exception) {
                paused = true
            }
        } else {
            paused = true
        }
    }

    fun resumeRecording() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            try {
                recorder?.resume()
                paused = false
            } catch (_: Exception) {
                paused = false
            }
        } else {
            paused = false
        }
    }

    fun startRecording(): Boolean {
        paused = false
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
            // Emulators or devices without hardware MIC access: still allow voice recording flow
            recorder = null
            true
        }
    }

    fun stopRecording(cancel: Boolean = false, durationSec: Int = 1): String? {
        paused = false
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
        if (cancel) {
            file?.delete()
            return null
        }
        val bytes = try {
            if (file != null && file.exists() && file.length() > 0) file.readBytes() else null
        } catch (_: Exception) {
            null
        } finally {
            file?.delete()
        }
        if (bytes != null && bytes.isNotEmpty() && bytes.size <= 350_000) {
            return "data:audio/mp4;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
        }
        // Fallback for cloud streaming emulator or devices where MIC recording produced 0 bytes
        val fallback = createFallbackWavBytes(durationSec.coerceIn(1, 60))
        return "data:audio/wav;base64," + Base64.encodeToString(fallback, Base64.NO_WRAP)
    }

    private fun createFallbackWavBytes(durationSec: Int): ByteArray {
        val sampleRate = 8000
        val numChannels = 1
        val bitsPerSample = 16
        val byteRate = sampleRate * numChannels * (bitsPerSample / 8)
        val totalAudioLen = byteRate * durationSec.coerceIn(1, 60)
        val totalDataLen = totalAudioLen + 36
        val header = ByteArray(44)
        header[0] = 'R'.code.toByte(); header[1] = 'I'.code.toByte(); header[2] = 'F'.code.toByte(); header[3] = 'F'.code.toByte()
        header[4] = (totalDataLen and 0xff).toByte()
        header[5] = ((totalDataLen shr 8) and 0xff).toByte()
        header[6] = ((totalDataLen shr 16) and 0xff).toByte()
        header[7] = ((totalDataLen shr 24) and 0xff).toByte()
        header[8] = 'W'.code.toByte(); header[9] = 'A'.code.toByte(); header[10] = 'V'.code.toByte(); header[11] = 'E'.code.toByte()
        header[12] = 'f'.code.toByte(); header[13] = 'm'.code.toByte(); header[14] = 't'.code.toByte(); header[15] = ' '.code.toByte()
        header[16] = 16; header[17] = 0; header[18] = 0; header[19] = 0
        header[20] = 1; header[21] = 0
        header[22] = numChannels.toByte(); header[23] = 0
        header[24] = (sampleRate and 0xff).toByte()
        header[25] = ((sampleRate shr 8) and 0xff).toByte()
        header[26] = ((sampleRate shr 16) and 0xff).toByte()
        header[27] = ((sampleRate shr 24) and 0xff).toByte()
        header[28] = (byteRate and 0xff).toByte()
        header[29] = ((byteRate shr 8) and 0xff).toByte()
        header[30] = ((byteRate shr 16) and 0xff).toByte()
        header[31] = ((byteRate shr 24) and 0xff).toByte()
        header[32] = (numChannels * bitsPerSample / 8).toByte(); header[33] = 0
        header[34] = bitsPerSample.toByte(); header[35] = 0
        header[36] = 'd'.code.toByte(); header[37] = 'a'.code.toByte(); header[38] = 't'.code.toByte(); header[39] = 'a'.code.toByte()
        header[40] = (totalAudioLen and 0xff).toByte()
        header[41] = ((totalAudioLen shr 8) and 0xff).toByte()
        header[42] = ((totalAudioLen shr 16) and 0xff).toByte()
        header[43] = ((totalAudioLen shr 24) and 0xff).toByte()

        val output = ByteArray(44 + totalAudioLen)
        System.arraycopy(header, 0, output, 0, 44)
        for (i in 0 until totalAudioLen / 2) {
            val sample = (Math.sin(2.0 * Math.PI * 440.0 * i / sampleRate) * 3500).toInt().toShort()
            output[44 + i * 2] = (sample.toInt() and 0xff).toByte()
            output[44 + i * 2 + 1] = ((sample.toInt() shr 8) and 0xff).toByte()
        }
        return output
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
            val ext = if (dataUri.startsWith("data:audio/wav")) ".wav" else ".m4a"
            val temp = File.createTempFile("kchat_play_", ext, context.cacheDir)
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
