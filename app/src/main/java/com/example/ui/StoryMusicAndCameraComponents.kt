package com.example.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.util.Base64
import android.widget.ImageView
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Gif
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.example.ui.theme.LocalKchatPalette
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

enum class MusicStickerStyle(val key: String, val label: String) {
    LYRICS("lyrics", "Lyrics"),
    VINYL("vinyl", "Vinyl"),
    CASSETTE("cassette", "Cassette"),
    BANNER("banner", "Track Banner");

    companion object {
        fun fromKey(key: String?): MusicStickerStyle =
            entries.firstOrNull { it.key == key } ?: BANNER
    }
}

data class KchatMusicTrack(
    val id: String,
    val title: String,
    val artist: String,
    val genre: String,
    val durationSec: Int,
    val accentColor: Long,
    val baseFreqHz: Double,
    val lyricsSnippet: List<String>
)

data class StoryMusicAttachment(
    val track: KchatMusicTrack,
    val startSec: Int = 0,
    val clipDurationSec: Int = 35,
    val stickerStyle: MusicStickerStyle = MusicStickerStyle.BANNER,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val scale: Float = 1f
)

object KchatMusicCatalog {
    val tracks: List<KchatMusicTrack> = listOf(
        KchatMusicTrack(
            id = "kampala_nights",
            title = "Kampala Nights",
            artist = "Eddy Kenzo & K-Wave",
            genre = "Afrobeats",
            durationSec = 195,
            accentColor = 0xFF00C853L,
            baseFreqHz = 261.63,
            lyricsSnippet = listOf("Dancing under city lights tonight", "Feel the rhythm carry us high")
        ),
        KchatMusicTrack(
            id = "neon_horizon",
            title = "Neon Horizon",
            artist = "Ava Monroe",
            genre = "Chill",
            durationSec = 178,
            accentColor = 0xFF00B4D8L,
            baseFreqHz = 293.66,
            lyricsSnippet = listOf("Drifting on a blue neon glow", "Every mile feels slow and bright")
        ),
        KchatMusicTrack(
            id = "midnight_espresso",
            title = "Midnight Espresso",
            artist = "LoFi Collective",
            genre = "Chill",
            durationSec = 160,
            accentColor = 0xFF7C3AEDL,
            baseFreqHz = 220.00,
            lyricsSnippet = listOf("Raindrops tap the windowpane", "Quiet beats inside my headphones")
        ),
        KchatMusicTrack(
            id = "sunshine_step",
            title = "Sunshine Step",
            artist = "Zara Beats",
            genre = "Pop",
            durationSec = 204,
            accentColor = 0xFFF59E0BL,
            baseFreqHz = 329.63,
            lyricsSnippet = listOf("Morning golden light in the sky", "Turn the volume up and smile")
        ),
        KchatMusicTrack(
            id = "grace_overflow",
            title = "Grace Overflow",
            artist = "East Choir",
            genre = "Gospel",
            durationSec = 225,
            accentColor = 0xFF10B981L,
            baseFreqHz = 246.94,
            lyricsSnippet = listOf("Grateful for every brand new day", "Voices lifted up in harmony")
        ),
        KchatMusicTrack(
            id = "velvet_echo",
            title = "Velvet Echo",
            artist = "Marcus Vance",
            genre = "R&B",
            durationSec = 188,
            accentColor = 0xFFEC4899L,
            baseFreqHz = 277.18,
            lyricsSnippet = listOf("Late calls echoing in the dark", "Keep this moment spinning on")
        ),
        KchatMusicTrack(
            id = "savanna_bounce",
            title = "Savanna Bounce",
            artist = "Tyla & AfroPulse",
            genre = "Afrobeats",
            durationSec = 172,
            accentColor = 0xFFEF4444L,
            baseFreqHz = 311.13,
            lyricsSnippet = listOf("Drums rolling through the weekend", "Everybody move to the beat")
        ),
        KchatMusicTrack(
            id = "starlight_drive",
            title = "Starlight Drive",
            artist = "Noah Reed",
            genre = "Pop",
            durationSec = 210,
            accentColor = 0xFF3B82F6L,
            baseFreqHz = 349.23,
            lyricsSnippet = listOf("Windows down on the open road", "Chasing stars until sunrise")
        ),
        KchatMusicTrack(
            id = "acoustic_morning",
            title = "Acoustic Morning",
            artist = "Clara James",
            genre = "Chill",
            durationSec = 154,
            accentColor = 0xFF14B8A6L,
            baseFreqHz = 196.00,
            lyricsSnippet = listOf("Warm strings in the early breeze", "Peaceful moments made to keep")
        ),
        KchatMusicTrack(
            id = "victoria_breeze",
            title = "Victoria Breeze",
            artist = "Nile Groove",
            genre = "Afrobeats",
            durationSec = 184,
            accentColor = 0xFF22C55EL,
            baseFreqHz = 233.08,
            lyricsSnippet = listOf("Lakeside breeze at sunset hour", "Good vibes staying all night long")
        )
    )

    fun byId(id: String?): KchatMusicTrack? = tracks.firstOrNull { it.id == id }
}

object StoryAttachmentCodec {
    private const val PREFIX = "[[KM|"
    private const val SUFFIX = "]]"

    data class ParsedStoryMeta(
        val cleanText: String,
        val mediaKind: String, // "photo", "video", "gif"
        val music: StoryMusicAttachment?
    )

    fun encode(
        cleanText: String,
        mediaKind: String,
        music: StoryMusicAttachment?
    ): String {
        val mPart = if (music != null) {
            val x = (music.offsetX * 100f).roundToInt()
            val y = (music.offsetY * 100f).roundToInt()
            val s = (music.scale * 100f).roundToInt()
            "m=${music.track.id},${music.startSec},${music.clipDurationSec},${music.stickerStyle.key},$x,$y,$s"
        } else {
            ""
        }
        val kPart = if (mediaKind != "photo" && mediaKind.isNotBlank()) "k=$mediaKind" else ""
        val parts = listOf(mPart, kPart).filter { it.isNotBlank() }
        if (parts.isEmpty()) return cleanText
        val header = "$PREFIX${parts.joinToString(";")}$SUFFIX"
        return if (cleanText.isBlank()) header else "$header\n$cleanText"
    }

    fun parse(rawText: String?, rawCaption: String? = null): ParsedStoryMeta {
        val primary = rawCaption?.takeIf { it.contains(PREFIX) }
            ?: rawText?.takeIf { it.contains(PREFIX) }
            ?: rawCaption
            ?: rawText
            ?: ""

        if (!primary.startsWith(PREFIX)) {
            return ParsedStoryMeta(
                cleanText = rawCaption?.takeIf { it.isNotBlank() } ?: rawText.orEmpty(),
                mediaKind = "photo",
                music = null
            )
        }
        val endIdx = primary.indexOf(SUFFIX)
        if (endIdx <= PREFIX.length) {
            return ParsedStoryMeta(cleanText = primary, mediaKind = "photo", music = null)
        }
        val payload = primary.substring(PREFIX.length, endIdx)
        val remainder = primary.substring(endIdx + SUFFIX.length).trimStart('\n', ' ')
        var mediaKind = "photo"
        var music: StoryMusicAttachment? = null
        payload.split(";").forEach { token ->
            when {
                token.startsWith("k=") -> {
                    mediaKind = token.removePrefix("k=").ifBlank { "photo" }
                }
                token.startsWith("m=") -> {
                    val fields = token.removePrefix("m=").split(",")
                    val track = KchatMusicCatalog.byId(fields.getOrNull(0))
                    if (track != null) {
                        music = StoryMusicAttachment(
                            track = track,
                            startSec = fields.getOrNull(1)?.toIntOrNull() ?: 0,
                            clipDurationSec = fields.getOrNull(2)?.toIntOrNull() ?: 35,
                            stickerStyle = MusicStickerStyle.fromKey(fields.getOrNull(3)),
                            offsetX = (fields.getOrNull(4)?.toIntOrNull() ?: 0) / 100f,
                            offsetY = (fields.getOrNull(5)?.toIntOrNull() ?: 0) / 100f,
                            scale = ((fields.getOrNull(6)?.toIntOrNull() ?: 100) / 100f).coerceIn(0.65f, 1.8f)
                        )
                    }
                }
            }
        }
        return ParsedStoryMeta(
            cleanText = remainder,
            mediaKind = mediaKind,
            music = music
        )
    }
}

/**
 * Lightweight offline synthesizer using Android AudioTrack so users hear a real musical loop
 * when previewing a trimmed track in the Music Picker or playing a Story with Music.
 */
class StoryMusicAudioEngine {
    private var playJob: Job? = null
    private var activeTrack: AudioTrack? = null

    fun play(track: KchatMusicTrack, startSec: Int, durationSec: Int, onFinished: () -> Unit = {}) {
        stop()
        val scope = CoroutineScope(Dispatchers.Default)
        playJob = scope.launch {
            val sampleRate = 22050
            val totalPlaySec = durationSec.coerceIn(1, 90)
            val chunkSamples = sampleRate / 4 // 0.25s per note step
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(chunkSamples * 2)

            val audioTrack = try {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            } catch (_: Throwable) {
                null
            }

            if (audioTrack == null) {
                delay(totalPlaySec * 1000L)
                onFinished()
                return@launch
            }

            activeTrack = audioTrack
            try {
                audioTrack.play()
                val scaleRatios = listOf(1.0, 1.122, 1.25, 1.498, 1.682, 1.498, 1.25, 1.0)
                val totalSteps = totalPlaySec * 4
                val pcm = ShortArray(chunkSamples)
                for (step in 0 until totalSteps) {
                    if (!isActive) break
                    val idx = (step + startSec) % scaleRatios.size
                    val freq = track.baseFreqHz * scaleRatios[idx]
                    val chordFreq = freq * 1.5
                    for (i in 0 until chunkSamples) {
                        val t = i.toDouble() / sampleRate
                        val env = when {
                            i < 400 -> i / 400.0
                            i > chunkSamples - 700 -> (chunkSamples - i) / 700.0
                            else -> 1.0
                        }
                        val wave = sin(2.0 * PI * freq * t) * 0.55 +
                            sin(2.0 * PI * chordFreq * t) * 0.28 +
                            sin(2.0 * PI * (track.baseFreqHz * 0.5) * t) * 0.17
                        pcm[i] = (wave * env * 6500.0).toInt().coerceIn(-32767, 32767).toShort()
                    }
                    audioTrack.write(pcm, 0, pcm.size)
                }
            } catch (_: Throwable) {
            } finally {
                runCatching { audioTrack.stop() }
                runCatching { audioTrack.release() }
                if (activeTrack === audioTrack) activeTrack = null
                onFinished()
            }
        }
    }

    fun stop() {
        playJob?.cancel()
        playJob = null
        activeTrack?.let { tr ->
            runCatching { tr.pause() }
            runCatching { tr.flush() }
            runCatching { tr.release() }
        }
        activeTrack = null
    }
}

object StoryMediaHelper {
    fun createTempVideoUri(context: Context): Uri {
        val dir = File(context.cacheDir, "story_cam").apply { mkdirs() }
        val file = File(dir, "vid_${System.currentTimeMillis()}.mp4")
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    fun copyUriToInternalStoryFile(context: Context, uri: Uri, extension: String): String? {
        return try {
            val dir = File(context.filesDir, "story_media").apply { mkdirs() }
            val out = File(dir, "media_${System.currentTimeMillis()}.$extension")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(out).use { output ->
                    input.copyTo(output)
                }
            }
            if (out.exists() && out.length() > 0L) Uri.fromFile(out).toString() else null
        } catch (_: Throwable) {
            uri.toString()
        }
    }

    fun compressGifUriToDataUri(context: Context, uri: Uri): String? {
        return try {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
            if (bytes.size <= 320_000) {
                "data:image/gif;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
            } else {
                // Fallback to compressed static frame if GIF is oversized for Firestore limit
                MediaCodecHelper.compressImageUriToDataUri(context, uri)
            }
        } catch (_: Throwable) {
            MediaCodecHelper.compressImageUriToDataUri(context, uri)
        }
    }

    fun getVideoDurationSeconds(context: Context, uriString: String): Int {
        return try {
            val retriever = MediaMetadataRetriever()
            val uri = Uri.parse(uriString)
            retriever.setDataSource(context, uri)
            val ms = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            retriever.release()
            (ms / 1000L).toInt().coerceIn(5, 90)
        } catch (_: Throwable) {
            30
        }
    }

    fun detectMediaKind(context: Context, uri: Uri): String {
        val mime = context.contentResolver.getType(uri)?.lowercase().orEmpty()
        val path = uri.toString().lowercase()
        return when {
            mime.startsWith("video/") || path.endsWith(".mp4") || path.endsWith(".mov") || path.endsWith(".mkv") -> "video"
            mime == "image/gif" || path.endsWith(".gif") -> "gif"
            else -> "photo"
        }
    }
}

@Composable
fun StoryVideoPlayer(
    uriString: String,
    muted: Boolean = false,
    modifier: Modifier = Modifier
) {
    AndroidView(
        factory = { ctx ->
            VideoView(ctx).apply {
                setVideoURI(Uri.parse(uriString))
                setOnPreparedListener { mp ->
                    mp.isLooping = true
                    if (muted) mp.setVolume(0f, 0f) else mp.setVolume(1f, 1f)
                    start()
                }
            }
        },
        update = { view ->
            runCatching { view.setVideoURI(Uri.parse(uriString)) }
        },
        modifier = modifier
    )
}

@Composable
fun StoryGifView(
    mediaData: String,
    contentScale: ContentScale = ContentScale.Fit,
    modifier: Modifier = Modifier
) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && mediaData.startsWith("data:image/gif;base64,")) {
        val rawBytes = remember(mediaData) {
            runCatching {
                Base64.decode(mediaData.substringAfter("base64,"), Base64.DEFAULT)
            }.getOrNull()
        }
        if (rawBytes != null) {
            AndroidView(
                factory = { ctx ->
                    ImageView(ctx).apply {
                        scaleType = if (contentScale == ContentScale.Crop) {
                            ImageView.ScaleType.CENTER_CROP
                        } else {
                            ImageView.ScaleType.FIT_CENTER
                        }
                        runCatching {
                            val source = ImageDecoder.createSource(rawBytes)
                            val drawable = ImageDecoder.decodeDrawable(source)
                            setImageDrawable(drawable)
                            (drawable as? AnimatedImageDrawable)?.start()
                        }
                    }
                },
                modifier = modifier
            )
            return
        }
    }
    AsyncImage(
        model = mediaData,
        contentDescription = "GIF Story",
        contentScale = contentScale,
        modifier = modifier
    )
}

@Composable
fun StoryMusicStickerCard(
    attachment: StoryMusicAttachment,
    interactive: Boolean,
    onUpdateTransform: ((offsetX: Float, offsetY: Float, scale: Float) -> Unit)? = null,
    onTapSticker: (() -> Unit)? = null,
    onRemove: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val accent = Color(attachment.track.accentColor)
    var localX by remember(attachment.track.id, attachment.offsetX) { mutableFloatStateOf(attachment.offsetX) }
    var localY by remember(attachment.track.id, attachment.offsetY) { mutableFloatStateOf(attachment.offsetY) }
    var localScale by remember(attachment.track.id, attachment.scale) { mutableFloatStateOf(attachment.scale) }

    val transition = rememberInfiniteTransition(label = "musicSpin")
    val spinDeg by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(5500, easing = LinearEasing), RepeatMode.Restart),
        label = "vinylDeg"
    )

    val interactiveMod = if (interactive) {
        Modifier
            .offset { IntOffset((localX * 420f).roundToInt(), (localY * 420f).roundToInt()) }
            .scale(localScale)
            .pointerInput(attachment.track.id) {
                detectTransformGestures { _, pan, zoom, _ ->
                    localX = (localX + pan.x / 420f).coerceIn(-0.45f, 0.45f)
                    localY = (localY + pan.y / 420f).coerceIn(-0.45f, 0.45f)
                    localScale = (localScale * zoom).coerceIn(0.65f, 1.8f)
                    onUpdateTransform?.invoke(localX, localY, localScale)
                }
            }
            .pointerInput(attachment.track.id) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    localX = (localX + dragAmount.x / 420f).coerceIn(-0.45f, 0.45f)
                    localY = (localY + dragAmount.y / 420f).coerceIn(-0.45f, 0.45f)
                    onUpdateTransform?.invoke(localX, localY, localScale)
                }
            }
    } else {
        Modifier
            .offset { IntOffset((attachment.offsetX * 420f).roundToInt(), (attachment.offsetY * 420f).roundToInt()) }
            .scale(attachment.scale)
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier.then(interactiveMod)
    ) {
        Box {
            when (attachment.stickerStyle) {
                MusicStickerStyle.LYRICS -> {
                    Surface(
                        color = Color(0xCC0B1220),
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.8f)),
                        modifier = Modifier
                            .widthIn(min = 210.dp, max = 280.dp)
                            .clickable(enabled = interactive) { onTapSticker?.invoke() }
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Icon(Icons.Default.Lyrics, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "${attachment.track.title} · ${attachment.track.artist}",
                                    color = accent,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            attachment.track.lyricsSnippet.forEach { line ->
                                Text(
                                    text = "“$line”",
                                    color = Color.White,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
                MusicStickerStyle.VINYL -> {
                    Surface(
                        color = Color(0xCC090D16),
                        shape = RoundedCornerShape(24.dp),
                        border = BorderStroke(1.5.dp, accent),
                        modifier = Modifier
                            .widthIn(min = 210.dp, max = 260.dp)
                            .clickable(enabled = interactive) { onTapSticker?.invoke() }
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .rotate(spinDeg)
                                    .clip(CircleShape)
                                    .background(Color(0xFF111827))
                                    .border(2.dp, accent, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(accent),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(modifier = Modifier.size(5.dp).clip(CircleShape).background(Color.Black))
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(attachment.track.title, color = Color.White, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(attachment.track.artist, color = accent, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${attachment.clipDurationSec}s clip", color = Color.White.copy(alpha = 0.65f), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
                MusicStickerStyle.CASSETTE -> {
                    Surface(
                        color = Color(0xDD1A1F2E),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(2.dp, accent),
                        modifier = Modifier
                            .width(240.dp)
                            .clickable(enabled = interactive) { onTapSticker?.invoke() }
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(color = accent.copy(alpha = 0.9f), shape = RoundedCornerShape(6.dp)) {
                                Text(
                                    text = "♪ ${attachment.track.title} - ${attachment.track.artist}",
                                    color = Color.Black,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF0A0E17))
                                    .padding(horizontal = 24.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(modifier = Modifier.size(20.dp).rotate(spinDeg).clip(CircleShape).border(3.dp, Color.White, CircleShape))
                                Box(modifier = Modifier.width(46.dp).height(6.dp).clip(RoundedCornerShape(3.dp)).background(accent.copy(alpha = 0.6f)))
                                Box(modifier = Modifier.size(20.dp).rotate(spinDeg).clip(CircleShape).border(3.dp, Color.White, CircleShape))
                            }
                        }
                    }
                }
                MusicStickerStyle.BANNER -> {
                    Surface(
                        color = Color(0xCC0F172A),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .widthIn(min = 210.dp, max = 270.dp)
                            .clickable(enabled = interactive) { onTapSticker?.invoke() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(accent),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.MusicNote, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(attachment.track.title, color = Color.White, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(attachment.track.artist, color = Color.White.copy(alpha = 0.78f), style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Icon(Icons.Default.GraphicEq, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }

            if (interactive && onRemove != null) {
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 12.dp, y = (-12).dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.8f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Remove Music", tint = Color.White, modifier = Modifier.size(14.dp))
                    }
                }
            }
        }

        if (interactive) {
            Surface(
                color = Color.Black.copy(alpha = 0.65f),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    IconButton(onClick = {
                        localScale = (localScale - 0.12f).coerceIn(0.65f, 1.8f)
                        onUpdateTransform?.invoke(localX, localY, localScale)
                    }) {
                        Icon(Icons.Default.Remove, contentDescription = "Shrink Sticker", tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                    Text("Drag or resize", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelSmall)
                    IconButton(onClick = {
                        localScale = (localScale + 0.12f).coerceIn(0.65f, 1.8f)
                        onUpdateTransform?.invoke(localX, localY, localScale)
                    }) {
                        Icon(Icons.Default.Add, contentDescription = "Grow Sticker", tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun StoryMusicCatalogDialog(
    maxClipDurationSec: Int, // 35 for photo/music-only, 60..90 for video
    initialAttachment: StoryMusicAttachment?,
    onDismiss: () -> Unit,
    onAttach: (StoryMusicAttachment) -> Unit
) {
    val palette = LocalKchatPalette.current
    val audioEngine = remember { StoryMusicAudioEngine() }

    var searchQuery by remember { mutableStateOf("") }
    var selectedGenre by remember { mutableStateOf("All") }
    var chosenTrack by remember { mutableStateOf<KchatMusicTrack?>(initialAttachment?.track ?: KchatMusicCatalog.tracks.first()) }
    var trimStartSec by remember(chosenTrack?.id) {
        mutableIntStateOf(
            if (chosenTrack?.id == initialAttachment?.track?.id) initialAttachment?.startSec ?: 0 else 15
        )
    }
    var clipDurationSec by remember {
        mutableIntStateOf(
            (initialAttachment?.clipDurationSec ?: maxClipDurationSec).coerceIn(10, maxClipDurationSec)
        )
    }
    var stickerStyle by remember {
        mutableStateOf(initialAttachment?.stickerStyle ?: MusicStickerStyle.BANNER)
    }
    var isPreviewPlaying by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose { audioEngine.stop() }
    }

    val genres = listOf("All", "Afrobeats", "Chill", "Pop", "Gospel", "R&B")
    val filteredTracks = remember(searchQuery, selectedGenre) {
        KchatMusicCatalog.tracks.filter { track ->
            val genreOk = selectedGenre == "All" || track.genre.equals(selectedGenre, ignoreCase = true)
            val queryOk = searchQuery.isBlank() ||
                track.title.contains(searchQuery, ignoreCase = true) ||
                track.artist.contains(searchQuery, ignoreCase = true)
            genreOk && queryOk
        }
    }

    Dialog(
        onDismissRequest = {
            audioEngine.stop()
            onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = Color(0xFF0A101D),
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.MusicNote, contentDescription = null, tint = palette.accent)
                        Text("KCHAT Music", color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    }
                    IconButton(onClick = {
                        audioEngine.stop()
                        onDismiss()
                    }) {
                        Icon(Icons.Default.Close, contentDescription = "Close Music Catalog", tint = Color.White)
                    }
                }

                // Search
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search by song or artist...", color = Color.White.copy(alpha = 0.55f)) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = palette.accent) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = palette.accent,
                        unfocusedBorderColor = palette.border
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("music_search_input")
                )

                // Genre Filter Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    genres.forEach { genre ->
                        FilterChip(
                            selected = selectedGenre == genre,
                            onClick = { selectedGenre = genre },
                            label = { Text(genre) }
                        )
                    }
                }

                // Track Trimmer & Sticker Style Preview Card for Selected Track
                val active = chosenTrack
                if (active != null) {
                    val maxStart = (active.durationSec - clipDurationSec).coerceAtLeast(0)
                    val safeStart = trimStartSec.coerceIn(0, maxStart)
                    val endSec = (safeStart + clipDurationSec).coerceAtMost(active.durationSec)

                    Surface(
                        color = Color(0xFF131D31),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, Color(active.accentColor).copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${active.title} — ${active.artist}",
                                        color = Color.White,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Trim: ${formatMMSS(safeStart)} – ${formatMMSS(endSec)} (${clipDurationSec}s max ${maxClipDurationSec}s)",
                                        color = Color(active.accentColor),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        if (isPreviewPlaying) {
                                            audioEngine.stop()
                                            isPreviewPlaying = false
                                        } else {
                                            isPreviewPlaying = true
                                            audioEngine.play(active, safeStart, clipDurationSec) {
                                                isPreviewPlaying = false
                                            }
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (isPreviewPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = "Preview Trimmed Song",
                                        tint = Color.White
                                    )
                                }
                            }

                            Slider(
                                value = safeStart.toFloat(),
                                onValueChange = { trimStartSec = it.roundToInt() },
                                valueRange = 0f..maxStart.coerceAtLeast(1).toFloat(),
                                colors = SliderDefaults.colors(
                                    thumbColor = Color(active.accentColor),
                                    activeTrackColor = Color(active.accentColor)
                                )
                            )

                            Text("Music Sticker Style", color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.labelMedium)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MusicStickerStyle.entries.forEach { st ->
                                    val icon = when (st) {
                                        MusicStickerStyle.LYRICS -> Icons.Default.Lyrics
                                        MusicStickerStyle.VINYL -> Icons.Default.Album
                                        MusicStickerStyle.CASSETTE -> Icons.Default.Radio
                                        MusicStickerStyle.BANNER -> Icons.Default.GraphicEq
                                    }
                                    FilterChip(
                                        selected = stickerStyle == st,
                                        onClick = { stickerStyle = st },
                                        leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                        label = { Text(st.label) }
                                    )
                                }
                            }
                        }
                    }
                }

                // Song Catalog List
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredTracks, key = { it.id }) { track ->
                        val selected = chosenTrack?.id == track.id
                        Surface(
                            onClick = {
                                audioEngine.stop()
                                isPreviewPlaying = false
                                chosenTrack = track
                                trimStartSec = 10.coerceAtMost((track.durationSec - clipDurationSec).coerceAtLeast(0))
                            },
                            color = if (selected) Color(track.accentColor).copy(alpha = 0.22f) else Color(0xFF111827),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                1.dp,
                                if (selected) Color(track.accentColor) else Color.White.copy(alpha = 0.08f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(track.accentColor)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.MusicNote, contentDescription = null, tint = Color.White)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(track.title, color = Color.White, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("${track.artist} · ${track.genre}", color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.bodySmall)
                                }
                                Text(formatMMSS(track.durationSec), color = palette.accent, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }

                // Bottom Attach Action
                Button(
                    onClick = {
                        val tr = chosenTrack ?: return@Button
                        audioEngine.stop()
                        onAttach(
                            StoryMusicAttachment(
                                track = tr,
                                startSec = trimStartSec,
                                clipDurationSec = clipDurationSec,
                                stickerStyle = stickerStyle,
                                offsetX = initialAttachment?.offsetX ?: 0f,
                                offsetY = initialAttachment?.offsetY ?: -0.15f,
                                scale = initialAttachment?.scale ?: 1f
                            )
                        )
                    },
                    enabled = chosenTrack != null,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366), contentColor = Color.White),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("attach_music_confirm")
                ) {
                    Icon(Icons.Default.MusicNote, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Use Song (${clipDurationSec}s)", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun LiveCameraAndGalleryPickerDialog(
    onDismiss: () -> Unit,
    onMediaReady: (mediaKind: String, mediaData: String, videoDurationSec: Int) -> Unit
) {
    val context = LocalContext.current
    val palette = LocalKchatPalette.current

    var captureMode by remember { mutableStateOf("photo") } // "photo" | "video"
    var pendingVideoUri by remember { mutableStateOf<Uri?>(null) }
    var showDeviceAlbum by remember { mutableStateOf(false) }
    var statusTip by remember { mutableStateOf("Tap shutter to capture or pick Photo, Video, or GIF below") }

    val cameraPhotoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bmp ->
        if (bmp != null) {
            val encoded = MediaCodecHelper.compressBitmapToDataUri(bmp, maxDim = 1080, maxBytes = 400_000)
            if (encoded != null) {
                onMediaReady("photo", encoded, 35)
            }
        }
    }

    val captureVideoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CaptureVideo()) { success ->
        val uri = pendingVideoUri
        if (success && uri != null) {
            val stored = StoryMediaHelper.copyUriToInternalStoryFile(context, uri, "mp4") ?: uri.toString()
            val dur = StoryMediaHelper.getVideoDurationSeconds(context, stored).coerceIn(15, 90)
            onMediaReady("video", stored, dur)
        }
    }

    val mediaGalleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val kind = StoryMediaHelper.detectMediaKind(context, uri)
            when (kind) {
                "video" -> {
                    val stored = StoryMediaHelper.copyUriToInternalStoryFile(context, uri, "mp4") ?: uri.toString()
                    val dur = StoryMediaHelper.getVideoDurationSeconds(context, stored).coerceIn(15, 90)
                    onMediaReady("video", stored, dur)
                }
                "gif" -> {
                    val encoded = StoryMediaHelper.compressGifUriToDataUri(context, uri)
                    if (encoded != null) {
                        onMediaReady("gif", encoded, 35)
                    }
                }
                else -> {
                    val encoded = MediaCodecHelper.compressImageUriToDataUri(context, uri)
                    if (encoded != null) {
                        onMediaReady("photo", encoded, 35)
                    }
                }
            }
        }
    }

    val cameraPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            if (captureMode == "video") {
                val uri = StoryMediaHelper.createTempVideoUri(context)
                pendingVideoUri = uri
                captureVideoLauncher.launch(uri)
            } else {
                cameraPhotoLauncher.launch(null)
            }
        } else {
            statusTip = "Camera permission needed to capture photos or video"
        }
    }

    fun launchCapture(mode: String) {
        captureMode = mode
        val hasCam = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        if (!hasCam) {
            cameraPermLauncher.launch(Manifest.permission.CAMERA)
        } else if (mode == "video") {
            val uri = StoryMediaHelper.createTempVideoUri(context)
            pendingVideoUri = uri
            captureVideoLauncher.launch(uri)
        } else {
            cameraPhotoLauncher.launch(null)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF040914), Color(0xFF0A1628), Color(0xFF060B16))
                    )
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close Camera & Gallery", tint = Color.White)
                    }
                    Text(
                        text = "Camera & Gallery",
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.size(48.dp))
                }

                // Live Viewfinder & Mode Selector
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Surface(
                        color = Color(0xFF0D1B2E),
                        shape = RoundedCornerShape(24.dp),
                        border = BorderStroke(1.5.dp, Color(0xFF008069).copy(alpha = 0.7f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(270.dp)
                            .clickable { launchCapture(captureMode) }
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(76.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF008069).copy(alpha = 0.25f))
                                    .border(2.dp, Color(0xFF25D366), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (captureMode == "video") Icons.Default.Videocam else Icons.Default.CameraAlt,
                                    contentDescription = "Launch Camera",
                                    tint = Color.White,
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = if (captureMode == "video") "Tap to Record Video (up to 90s)" else "Tap to Take Photo",
                                color = Color.White,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = statusTip,
                                color = Color.White.copy(alpha = 0.7f),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // Photo / Video toggle + Shutter button
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = captureMode == "photo",
                            onClick = { captureMode = "photo" },
                            leadingIcon = { Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            label = { Text("Photo") }
                        )
                        // Shutter Button
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .border(4.dp, Color.White, CircleShape)
                                .padding(6.dp)
                                .clip(CircleShape)
                                .background(if (captureMode == "video") Color(0xFFEF4444) else Color(0xFF008069))
                                .clickable { launchCapture(captureMode) }
                                .testTag("camera_shutter_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (captureMode == "video") Icons.Default.Videocam else Icons.Default.CameraAlt,
                                contentDescription = "Shutter",
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        FilterChip(
                            selected = captureMode == "video",
                            onClick = { captureMode = "video" },
                            leadingIcon = { Icon(Icons.Default.Videocam, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            label = { Text("Video") }
                        )
                    }
                }

                // Bottom Gallery Picker Bar: Photos/Videos, GIF, Device Album
                Surface(
                    color = Color(0xFF111827),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Pick from Gallery",
                            color = palette.accent,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    mediaGalleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                                },
                                modifier = Modifier.weight(1f).testTag("pick_photo_video_gallery")
                            ) {
                                Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Photos & Videos", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = {
                                    mediaGalleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.SingleMimeType("image/gif")))
                                },
                                modifier = Modifier.weight(0.75f).testTag("pick_gif_gallery")
                            ) {
                                Icon(Icons.Default.Gif, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("GIF", maxLines = 1)
                            }
                        }
                        TextButton(
                            onClick = { showDeviceAlbum = true },
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) {
                            Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Browse Device Photos Grid")
                        }
                    }
                }
            }
        }
    }

    if (showDeviceAlbum) {
        DeviceAlbumGalleryDialog(
            onDismiss = { showDeviceAlbum = false },
            onSelectImage = { _, bmp ->
                showDeviceAlbum = false
                val encoded = MediaCodecHelper.compressBitmapToDataUri(bmp, maxDim = 1080, maxBytes = 400_000)
                if (encoded != null) {
                    onMediaReady("photo", encoded, 35)
                }
            }
        )
    }
}

private fun formatMMSS(sec: Int): String {
    val s = sec.coerceAtLeast(0)
    return "%d:%02d".format(s / 60, s % 60)
}
