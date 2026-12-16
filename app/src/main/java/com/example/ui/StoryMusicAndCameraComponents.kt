package com.example.ui

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.ImageDecoder
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.drawable.AnimatedImageDrawable
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Base64
import android.widget.ImageView
import android.widget.Toast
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.filled.Gif
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.unit.sp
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
import kotlinx.coroutines.withContext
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

data class StoryEmojiSticker(
    val id: String,
    val emoji: String,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val scale: Float = 1f
)

data class StoryPhotoStickerTransform(
    val offsetX: Float = 0.15f,
    val offsetY: Float = -0.18f,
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
        val music: StoryMusicAttachment?,
        val emojis: List<StoryEmojiSticker> = emptyList(),
        val photoSticker: StoryPhotoStickerTransform? = null
    )

    fun encode(
        cleanText: String,
        mediaKind: String,
        music: StoryMusicAttachment?,
        emojis: List<StoryEmojiSticker> = emptyList(),
        photoSticker: StoryPhotoStickerTransform? = null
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
        val ePart = if (emojis.isNotEmpty()) {
            val encodedItems = emojis.take(6).joinToString("/") { em ->
                val x = (em.offsetX * 100f).roundToInt()
                val y = (em.offsetY * 100f).roundToInt()
                val s = (em.scale * 100f).roundToInt()
                "${java.net.URLEncoder.encode(em.emoji, "UTF-8")}:$x:$y:$s"
            }
            "e=$encodedItems"
        } else {
            ""
        }
        val psPart = if (photoSticker != null) {
            val x = (photoSticker.offsetX * 100f).roundToInt()
            val y = (photoSticker.offsetY * 100f).roundToInt()
            val s = (photoSticker.scale * 100f).roundToInt()
            "ps=$x:$y:$s"
        } else {
            ""
        }
        val parts = listOf(mPart, kPart, ePart, psPart).filter { it.isNotBlank() }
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
        val emojis = mutableListOf<StoryEmojiSticker>()
        var photoSticker: StoryPhotoStickerTransform? = null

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
                            scale = ((fields.getOrNull(6)?.toIntOrNull() ?: 100) / 100f).coerceIn(0.65f, 2.0f)
                        )
                    }
                }
                token.startsWith("e=") -> {
                    val items = token.removePrefix("e=").split("/")
                    items.forEachIndexed { idx, entry ->
                        val cols = entry.split(":")
                        val rawCode = cols.getOrNull(0).orEmpty()
                        val decodedEmoji = runCatching {
                            java.net.URLDecoder.decode(rawCode, "UTF-8")
                        }.getOrDefault(rawCode)
                        if (decodedEmoji.isNotBlank()) {
                            emojis.add(
                                StoryEmojiSticker(
                                    id = "parsed_$idx",
                                    emoji = decodedEmoji,
                                    offsetX = (cols.getOrNull(1)?.toIntOrNull() ?: 0) / 100f,
                                    offsetY = (cols.getOrNull(2)?.toIntOrNull() ?: 0) / 100f,
                                    scale = ((cols.getOrNull(3)?.toIntOrNull() ?: 100) / 100f).coerceIn(0.5f, 3.5f)
                                )
                            )
                        }
                    }
                }
                token.startsWith("ps=") -> {
                    val cols = token.removePrefix("ps=").split(":")
                    photoSticker = StoryPhotoStickerTransform(
                        offsetX = (cols.getOrNull(0)?.toIntOrNull() ?: 0) / 100f,
                        offsetY = (cols.getOrNull(1)?.toIntOrNull() ?: 0) / 100f,
                        scale = ((cols.getOrNull(2)?.toIntOrNull() ?: 100) / 100f).coerceIn(0.5f, 3.5f)
                    )
                }
            }
        }
        return ParsedStoryMeta(
            cleanText = remainder,
            mediaKind = mediaKind,
            music = music,
            emojis = emojis,
            photoSticker = photoSticker
        )
    }
}

class StoryMusicAudioEngine {
    private var playJob: Job? = null
    private var activeTrack: AudioTrack? = null

    fun play(track: KchatMusicTrack, startSec: Int, durationSec: Int, onFinished: () -> Unit = {}) {
        stop()
        val scope = CoroutineScope(Dispatchers.Default)
        playJob = scope.launch {
            val sampleRate = 22050
            val totalPlaySec = durationSec.coerceIn(1, 90)
            val chunkSamples = sampleRate / 4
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
    const val STICKER_SEPARATOR = "|||KSTICKER|||"

    fun packMediaWithSticker(primaryMedia: String?, stickerPhotoData: String?): String? {
        if (stickerPhotoData.isNullOrBlank()) return primaryMedia
        val main = primaryMedia.orEmpty()
        return "$main$STICKER_SEPARATOR$stickerPhotoData"
    }

    fun splitMediaAndSticker(storedMediaData: String?): Pair<String?, String?> {
        if (storedMediaData.isNullOrBlank()) return null to null
        if (!storedMediaData.contains(STICKER_SEPARATOR)) return storedMediaData to null
        val main = storedMediaData.substringBefore(STICKER_SEPARATOR).ifBlank { null }
        val sticker = storedMediaData.substringAfter(STICKER_SEPARATOR).ifBlank { null }
        return main to sticker
    }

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
                MediaCodecHelper.compressImageUriToDataUri(context, uri)
            }
        } catch (_: Throwable) {
            MediaCodecHelper.compressImageUriToDataUri(context, uri)
        }
    }

    fun getVideoDurationSeconds(context: Context, uriString: String): Int {
        return try {
            val retriever = MediaMetadataRetriever()
            retriever.setDataSource(context, Uri.parse(uriString))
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

    fun combineCollageBitmaps(bitmaps: List<Bitmap>): Bitmap {
        val size = 1080
        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = AndroidCanvas(out)
        canvas.drawColor(android.graphics.Color.rgb(10, 16, 29))
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val gap = 10
        val half = size / 2
        when (bitmaps.size) {
            0 -> {}
            1 -> canvas.drawBitmap(bitmaps[0], null, Rect(0, 0, size, size), paint)
            2 -> {
                canvas.drawBitmap(bitmaps[0], null, Rect(0, 0, half - gap / 2, size), paint)
                canvas.drawBitmap(bitmaps[1], null, Rect(half + gap / 2, 0, size, size), paint)
            }
            3 -> {
                canvas.drawBitmap(bitmaps[0], null, Rect(0, 0, size, half - gap / 2), paint)
                canvas.drawBitmap(bitmaps[1], null, Rect(0, half + gap / 2, half - gap / 2, size), paint)
                canvas.drawBitmap(bitmaps[2], null, Rect(half + gap / 2, half + gap / 2, size, size), paint)
            }
            else -> {
                canvas.drawBitmap(bitmaps[0], null, Rect(0, 0, half - gap / 2, half - gap / 2), paint)
                canvas.drawBitmap(bitmaps[1], null, Rect(half + gap / 2, 0, size, half - gap / 2), paint)
                canvas.drawBitmap(bitmaps[2], null, Rect(0, half + gap / 2, half - gap / 2, size), paint)
                canvas.drawBitmap(bitmaps[3], null, Rect(half + gap / 2, half + gap / 2, size, size), paint)
            }
        }
        return out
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
fun ZoomableEmojiStickerOverlay(
    sticker: StoryEmojiSticker,
    editable: Boolean,
    selected: Boolean = false,
    onSelect: (() -> Unit)? = null,
    onUpdateTransform: ((offsetX: Float, offsetY: Float, scale: Float) -> Unit)? = null,
    onRemove: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var localX by remember(sticker.id, sticker.offsetX) { mutableFloatStateOf(sticker.offsetX) }
    var localY by remember(sticker.id, sticker.offsetY) { mutableFloatStateOf(sticker.offsetY) }
    var localScale by remember(sticker.id, sticker.scale) { mutableFloatStateOf(sticker.scale) }

    Box(
        modifier = modifier
            .offset { IntOffset((localX * 420f).roundToInt(), (localY * 420f).roundToInt()) }
            .pointerInput(sticker.id, editable) {
                detectTransformGestures { _, pan, zoom, _ ->
                    if (editable) {
                        localX = (localX + pan.x / 420f).coerceIn(-0.45f, 0.45f)
                        localY = (localY + pan.y / 420f).coerceIn(-0.45f, 0.45f)
                    }
                    localScale = (localScale * zoom).coerceIn(0.5f, 3.5f)
                    onUpdateTransform?.invoke(localX, localY, localScale)
                }
            }
            .then(
                if (editable) {
                    Modifier.pointerInput(sticker.id) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            localX = (localX + dragAmount.x / 420f).coerceIn(-0.45f, 0.45f)
                            localY = (localY + dragAmount.y / 420f).coerceIn(-0.45f, 0.45f)
                            onUpdateTransform?.invoke(localX, localY, localScale)
                        }
                    }
                } else {
                    Modifier
                }
            )
            .clickable(enabled = editable) { onSelect?.invoke() },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .scale(localScale)
                    .padding(6.dp)
            ) {
                Text(
                    text = sticker.emoji,
                    fontSize = 44.sp
                )
            }
            if (editable && selected) {
                Surface(
                    color = Color.Black.copy(alpha = 0.78f),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = {
                            localScale = (localScale - 0.2f).coerceIn(0.5f, 3.5f)
                            onUpdateTransform?.invoke(localX, localY, localScale)
                        }) {
                            Icon(Icons.Default.Remove, contentDescription = "Zoom out emoji", tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                        IconButton(onClick = {
                            localScale = (localScale + 0.2f).coerceIn(0.5f, 3.5f)
                            onUpdateTransform?.invoke(localX, localY, localScale)
                        }) {
                            Icon(Icons.Default.Add, contentDescription = "Zoom in emoji", tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                        if (onRemove != null) {
                            IconButton(onClick = onRemove) {
                                Icon(Icons.Default.Close, contentDescription = "Remove emoji", tint = Color(0xFFFCA5A5), modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ZoomablePhotoStickerOverlay(
    stickerDataUri: String,
    transform: StoryPhotoStickerTransform,
    editable: Boolean,
    onUpdateTransform: ((offsetX: Float, offsetY: Float, scale: Float) -> Unit)? = null,
    onRemove: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val bmp = remember(stickerDataUri) { decodeDataUriBitmap(stickerDataUri) } ?: return
    var localX by remember(stickerDataUri, transform.offsetX) { mutableFloatStateOf(transform.offsetX) }
    var localY by remember(stickerDataUri, transform.offsetY) { mutableFloatStateOf(transform.offsetY) }
    var localScale by remember(stickerDataUri, transform.scale) { mutableFloatStateOf(transform.scale) }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .offset { IntOffset((localX * 420f).roundToInt(), (localY * 420f).roundToInt()) }
            .pointerInput(stickerDataUri, editable) {
                detectTransformGestures { _, pan, zoom, _ ->
                    if (editable) {
                        localX = (localX + pan.x / 420f).coerceIn(-0.45f, 0.45f)
                        localY = (localY + pan.y / 420f).coerceIn(-0.45f, 0.45f)
                    }
                    localScale = (localScale * zoom).coerceIn(0.5f, 3.5f)
                    onUpdateTransform?.invoke(localX, localY, localScale)
                }
            }
            .then(
                if (editable) {
                    Modifier.pointerInput(stickerDataUri) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            localX = (localX + dragAmount.x / 420f).coerceIn(-0.45f, 0.45f)
                            localY = (localY + dragAmount.y / 420f).coerceIn(-0.45f, 0.45f)
                            onUpdateTransform?.invoke(localX, localY, localScale)
                        }
                    }
                } else {
                    Modifier
                }
            )
    ) {
        Box(
            modifier = Modifier.scale(localScale)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(2.5.dp, Color.White),
                shadowElevation = 6.dp,
                color = Color.White
            ) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "Photo sticker",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(116.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
            }
        }
        if (editable) {
            Spacer(modifier = Modifier.height(6.dp))
            Surface(
                color = Color.Black.copy(alpha = 0.78f),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = {
                        localScale = (localScale - 0.18f).coerceIn(0.5f, 3.5f)
                        onUpdateTransform?.invoke(localX, localY, localScale)
                    }) {
                        Icon(Icons.Default.Remove, contentDescription = "Shrink photo sticker", tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                    Text("Pic", color = Color.White, style = MaterialTheme.typography.labelSmall)
                    IconButton(onClick = {
                        localScale = (localScale + 0.18f).coerceIn(0.5f, 3.5f)
                        onUpdateTransform?.invoke(localX, localY, localScale)
                    }) {
                        Icon(Icons.Default.Add, contentDescription = "Zoom photo sticker", tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                    if (onRemove != null) {
                        IconButton(onClick = onRemove) {
                            Icon(Icons.Default.Close, contentDescription = "Remove photo sticker", tint = Color(0xFFFCA5A5), modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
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

    val interactiveMod = Modifier
        .offset { IntOffset((localX * 420f).roundToInt(), (localY * 420f).roundToInt()) }
        .scale(localScale)
        .pointerInput(attachment.track.id, interactive) {
            detectTransformGestures { _, pan, zoom, _ ->
                if (interactive) {
                    localX = (localX + pan.x / 420f).coerceIn(-0.45f, 0.45f)
                    localY = (localY + pan.y / 420f).coerceIn(-0.45f, 0.45f)
                }
                localScale = (localScale * zoom).coerceIn(0.65f, 2.2f)
                onUpdateTransform?.invoke(localX, localY, localScale)
            }
        }
        .then(
            if (interactive) {
                Modifier.pointerInput(attachment.track.id) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        localX = (localX + dragAmount.x / 420f).coerceIn(-0.45f, 0.45f)
                        localY = (localY + dragAmount.y / 420f).coerceIn(-0.45f, 0.45f)
                        onUpdateTransform?.invoke(localX, localY, localScale)
                    }
                }
            } else {
                Modifier
            }
        )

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
                        localScale = (localScale - 0.12f).coerceIn(0.65f, 2.2f)
                        onUpdateTransform?.invoke(localX, localY, localScale)
                    }) {
                        Icon(Icons.Default.Remove, contentDescription = "Shrink Sticker", tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                    Text("Drag or pinch", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelSmall)
                    IconButton(onClick = {
                        localScale = (localScale + 0.12f).coerceIn(0.65f, 2.2f)
                        onUpdateTransform?.invoke(localX, localY, localScale)
                    }) {
                        Icon(Icons.Default.Add, contentDescription = "Zoom Sticker", tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun StoryMusicCatalogDialog(
    maxClipDurationSec: Int,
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

private data class RecentStoryMediaItem(
    val id: String,
    val uri: Uri,
    val isVideo: Boolean,
    val isGif: Boolean,
    val durationSec: Int,
    val addedSec: Long
)

/**
 * Exact "Add story" format layout matching the user's reference screenshot:
 * - Top handle + X + "Add story" title
 * - 5 circular dark action buttons: Text, Music, Layout, Voice, AI images
 * - "Recents ▼" dropdown row
 * - 3-column media grid starting with the Camera tile + recent photos/videos with duration badges
 * - Floating folder button at bottom-right to open full system gallery
 */
@Composable
fun LiveCameraAndGalleryPickerDialog(
    onDismiss: () -> Unit,
    onOpenTextMode: () -> Unit = {},
    onOpenMusicMode: () -> Unit = {},
    onOpenVoiceMode: () -> Unit = {},
    onGenerateAiImage: ((prompt: String, onSuccess: (String) -> Unit, onError: (String) -> Unit) -> Unit)? = null,
    onMediaReady: (mediaKind: String, mediaData: String, videoDurationSec: Int) -> Unit
) {
    val context = LocalContext.current

    var filterLabel by remember { mutableStateOf("Recents") }
    var showFilterDropdown by remember { mutableStateOf(false) }
    var showCameraChoiceDialog by remember { mutableStateOf(false) }
    var showAiImagePrompt by remember { mutableStateOf(false) }
    var aiPromptText by remember { mutableStateOf("") }
    var aiGenerating by remember { mutableStateOf(false) }

    var pendingCaptureMode by remember { mutableStateOf("photo") }
    var pendingVideoUri by remember { mutableStateOf<Uri?>(null) }

    val hasStorageAccess = remember {
        val perm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_IMAGES
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
    }

    var recentItems by remember { mutableStateOf<List<RecentStoryMediaItem>>(emptyList()) }

    LaunchedEffect(hasStorageAccess) {
        if (hasStorageAccess) {
            recentItems = withContext(Dispatchers.IO) {
                val list = mutableListOf<RecentStoryMediaItem>()
                try {
                    context.contentResolver.query(
                        MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                        arrayOf(MediaStore.Images.Media._ID, MediaStore.Images.Media.MIME_TYPE, MediaStore.Images.Media.DATE_ADDED),
                        null,
                        null,
                        "${MediaStore.Images.Media.DATE_ADDED} DESC"
                    )?.use { c ->
                        val idC = c.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                        val mimeC = c.getColumnIndexOrThrow(MediaStore.Images.Media.MIME_TYPE)
                        val dateC = c.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)
                        while (c.moveToNext() && list.size < 30) {
                            val id = c.getLong(idC)
                            val mime = c.getString(mimeC).orEmpty()
                            val added = c.getLong(dateC)
                            list.add(
                                RecentStoryMediaItem(
                                    id = "img_$id",
                                    uri = ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id),
                                    isVideo = false,
                                    isGif = mime.equals("image/gif", ignoreCase = true),
                                    durationSec = 0,
                                    addedSec = added
                                )
                            )
                        }
                    }
                    context.contentResolver.query(
                        MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                        arrayOf(MediaStore.Video.Media._ID, MediaStore.Video.Media.DURATION, MediaStore.Video.Media.DATE_ADDED),
                        null,
                        null,
                        "${MediaStore.Video.Media.DATE_ADDED} DESC"
                    )?.use { c ->
                        val idC = c.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                        val durC = c.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
                        val dateC = c.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
                        while (c.moveToNext() && list.size < 45) {
                            val id = c.getLong(idC)
                            val durMs = c.getLong(durC)
                            val added = c.getLong(dateC)
                            list.add(
                                RecentStoryMediaItem(
                                    id = "vid_$id",
                                    uri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id),
                                    isVideo = true,
                                    isGif = false,
                                    durationSec = (durMs / 1000L).toInt().coerceAtLeast(1),
                                    addedSec = added
                                )
                            )
                        }
                    }
                } catch (_: Throwable) {
                }
                list.sortedByDescending { it.addedSec }.take(36)
            }
        }
    }

    val filteredRecentItems = remember(recentItems, filterLabel) {
        when (filterLabel) {
            "Photos" -> recentItems.filter { !it.isVideo && !it.isGif }
            "Videos" -> recentItems.filter { it.isVideo }
            "GIFs" -> recentItems.filter { it.isGif }
            else -> recentItems
        }
    }

    fun handlePickedUri(uri: Uri) {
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
            handlePickedUri(uri)
        }
    }

    val layoutMultiPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(4)) { uris ->
        if (uris.isNotEmpty()) {
            val bitmaps = uris.mapNotNull { u ->
                runCatching {
                    context.contentResolver.openInputStream(u)?.use { BitmapFactory.decodeStream(it) }
                }.getOrNull()
            }
            if (bitmaps.isNotEmpty()) {
                val collage = StoryMediaHelper.combineCollageBitmaps(bitmaps)
                val encoded = MediaCodecHelper.compressBitmapToDataUri(collage, maxDim = 1080, maxBytes = 420_000)
                if (encoded != null) {
                    onMediaReady("photo", encoded, 35)
                }
            }
        }
    }

    val cameraPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            if (pendingCaptureMode == "video") {
                val uri = StoryMediaHelper.createTempVideoUri(context)
                pendingVideoUri = uri
                captureVideoLauncher.launch(uri)
            } else {
                cameraPhotoLauncher.launch(null)
            }
        } else {
            Toast.makeText(context, "Camera permission is required", Toast.LENGTH_SHORT).show()
        }
    }

    fun launchCamera(mode: String) {
        pendingCaptureMode = mode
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
                .background(Color(0xFF121B22))
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Top Sheet Drag Handle
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(38.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color.White.copy(alpha = 0.28f))
                    )
                }

                // Header Row: X + Centered "Add story"
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.align(Alignment.CenterStart)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close Add story", tint = Color.White)
                    }
                    Text(
                        text = "Add story",
                        color = Color.White,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                // 5 Circular Top Action Buttons: Text, Music, Layout, Voice, AI images
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterHorizontally)
                ) {
                    AddStoryQuickCircle(
                        icon = Icons.Default.Edit,
                        label = "Text",
                        tag = "add_story_text_btn",
                        onClick = onOpenTextMode
                    )
                    AddStoryQuickCircle(
                        icon = Icons.Default.MusicNote,
                        label = "Music",
                        tag = "add_story_music_btn",
                        onClick = onOpenMusicMode
                    )
                    AddStoryQuickCircle(
                        icon = Icons.Default.Dashboard,
                        label = "Layout",
                        tag = "add_story_layout_btn",
                        onClick = {
                            layoutMultiPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    )
                    AddStoryQuickCircle(
                        icon = Icons.Default.Mic,
                        label = "Voice",
                        tag = "add_story_voice_btn",
                        onClick = onOpenVoiceMode
                    )
                    AddStoryQuickCircle(
                        icon = Icons.Default.AutoAwesome,
                        label = "AI images",
                        tag = "add_story_ai_btn",
                        onClick = { showAiImagePrompt = true }
                    )
                }

                // "Recents ▼" Filter Row
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { showFilterDropdown = true }
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = filterLabel,
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(Icons.Default.ArrowDropDown, contentDescription = "Filter media", tint = Color.White)
                    }
                    DropdownMenu(
                        expanded = showFilterDropdown,
                        onDismissRequest = { showFilterDropdown = false }
                    ) {
                        listOf("Recents", "Photos", "Videos", "GIFs").forEach { opt ->
                            DropdownMenuItem(
                                text = { Text(opt) },
                                onClick = {
                                    filterLabel = opt
                                    showFilterDropdown = false
                                    if (opt == "Videos" && filteredRecentItems.isEmpty()) {
                                        mediaGalleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                                    } else if (opt == "GIFs" && filteredRecentItems.isEmpty()) {
                                        mediaGalleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.SingleMimeType("image/gif")))
                                    }
                                }
                            )
                        }
                    }
                }

                // 3-Column Photo/Video Grid starting with the Camera cell
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 2.dp, end = 2.dp, top = 2.dp, bottom = 84.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    // Cell 0: Camera Tile
                    item(key = "camera_tile") {
                        Box(
                            modifier = Modifier
                                .aspectRatio(0.85f)
                                .background(Color(0xFF1B242B))
                                .clickable { showCameraChoiceDialog = true }
                                .testTag("camera_grid_tile"),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CameraAlt,
                                    contentDescription = "Camera",
                                    tint = Color(0xFF25D366),
                                    modifier = Modifier.size(30.dp)
                                )
                                Text(
                                    text = "Camera",
                                    color = Color.White.copy(alpha = 0.85f),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }

                    if (filteredRecentItems.isNotEmpty()) {
                        items(filteredRecentItems, key = { it.id }) { item ->
                            RecentMediaGridCell(
                                item = item,
                                onClick = { handlePickedUri(item.uri) }
                            )
                        }
                    } else {
                        // Quick Fallback Tiles when device gallery is empty or storage permission is not yet granted
                        item(key = "quick_photo_video") {
                            QuickActionGridTile(
                                icon = Icons.Default.PhotoLibrary,
                                label = "Photos & Videos",
                                tint = Color(0xFF00B4D8),
                                onClick = {
                                    mediaGalleryLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                    )
                                }
                            )
                        }
                        item(key = "quick_video") {
                            QuickActionGridTile(
                                icon = Icons.Default.Videocam,
                                label = "Record Video",
                                tint = Color(0xFFEF4444),
                                onClick = { launchCamera("video") }
                            )
                        }
                        item(key = "quick_gif") {
                            QuickActionGridTile(
                                icon = Icons.Default.Gif,
                                label = "Pick GIF",
                                tint = Color(0xFF25D366),
                                onClick = {
                                    mediaGalleryLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.SingleMimeType("image/gif"))
                                    )
                                }
                            )
                        }
                    }
                }
            }

            // Bottom-Right Floating Dark Folder Button (just like screenshot)
            Surface(
                onClick = {
                    val req = when (filterLabel) {
                        "Photos" -> PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        "Videos" -> PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                        "GIFs" -> PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.SingleMimeType("image/gif"))
                        else -> PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                    }
                    mediaGalleryLauncher.launch(req)
                },
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF202C33),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 18.dp, bottom = 18.dp)
                    .size(56.dp)
                    .testTag("add_story_folder_fab")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.FolderCopy,
                        contentDescription = "Open Gallery Folders",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }

    if (showCameraChoiceDialog) {
        AlertDialog(
            onDismissRequest = { showCameraChoiceDialog = false },
            title = { Text("Camera") },
            text = { Text("Choose what you want to capture:") },
            confirmButton = {
                Button(
                    onClick = {
                        showCameraChoiceDialog = false
                        launchCamera("photo")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF008069))
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Take Photo")
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = {
                        showCameraChoiceDialog = false
                        launchCamera("video")
                    }
                ) {
                    Icon(Icons.Default.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Record Video")
                }
            }
        )
    }

    if (showAiImagePrompt) {
        AlertDialog(
            onDismissRequest = { if (!aiGenerating) showAiImagePrompt = false },
            title = { Text("AI Story Image") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = aiPromptText,
                        onValueChange = { aiPromptText = it },
                        placeholder = { Text("Describe the image you want to create...") },
                        enabled = !aiGenerating,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (aiGenerating) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp))
                            Text("Generating story artwork...", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !aiGenerating && aiPromptText.isNotBlank(),
                    onClick = {
                        val generator = onGenerateAiImage
                        if (generator == null) {
                            Toast.makeText(context, "AI image generator unavailable right now", Toast.LENGTH_SHORT).show()
                        } else {
                            aiGenerating = true
                            generator(
                                aiPromptText,
                                { encoded ->
                                    aiGenerating = false
                                    showAiImagePrompt = false
                                    onMediaReady("photo", encoded, 35)
                                },
                                { err ->
                                    aiGenerating = false
                                    Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                                }
                            )
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF008069))
                ) { Text("Generate") }
            },
            dismissButton = {
                TextButton(
                    enabled = !aiGenerating,
                    onClick = { showAiImagePrompt = false }
                ) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun AddStoryQuickCircle(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tag: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.testTag(tag)
    ) {
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = Color(0xFF232D36),
            modifier = Modifier.size(58.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(24.dp))
            }
        }
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.88f),
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
private fun QuickActionGridTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .aspectRatio(0.85f)
            .background(Color(0xFF1A2229))
            .clickable(onClick = onClick)
            .padding(8.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(28.dp))
            Text(
                text = label,
                color = Color.White.copy(alpha = 0.85f),
                style = MaterialTheme.typography.labelMedium
            )
        }
    }
}

@Composable
private fun RecentMediaGridCell(
    item: RecentStoryMediaItem,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    var thumb by remember(item.id) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(item.id) {
        thumb = withContext(Dispatchers.IO) {
            runCatching {
                if (item.isVideo) {
                    val mmr = MediaMetadataRetriever()
                    mmr.setDataSource(context, item.uri)
                    val frame = mmr.getFrameAtTime(0)
                    mmr.release()
                    frame
                } else {
                    context.contentResolver.openInputStream(item.uri)?.use { stream ->
                        val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                        BitmapFactory.decodeStream(stream, null, opts)
                    }
                }
            }.getOrNull()
        }
    }

    Box(
        modifier = Modifier
            .aspectRatio(0.85f)
            .background(Color(0xFF1A2229))
            .clickable(onClick = onClick)
    ) {
        val b = thumb
        if (b != null) {
            Image(
                bitmap = b.asImageBitmap(),
                contentDescription = if (item.isVideo) "Video" else "Photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            AsyncImage(
                model = item.uri,
                contentDescription = if (item.isVideo) "Video" else "Photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        if (item.isVideo) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(topEnd = 6.dp))
                    .padding(horizontal = 6.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(Icons.Default.Videocam, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                Text(
                    text = formatMMSS(item.durationSec),
                    color = Color.White,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
        } else if (item.isGif) {
            Surface(
                color = Color.Black.copy(alpha = 0.6f),
                shape = RoundedCornerShape(4.dp),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(4.dp)
            ) {
                Text("GIF", color = Color(0xFF25D366), style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp))
            }
        }
    }
}

private fun formatMMSS(sec: Int): String {
    val s = sec.coerceAtLeast(0)
    return "%d:%02d".format(s / 60, s % 60)
}

fun formatRelativeStoryTime(
    ts: com.google.firebase.Timestamp?,
    nowMs: Long = System.currentTimeMillis()
): String {
    if (ts == null) return "Just now"
    val diffMs = (nowMs - ts.toDate().time).coerceAtLeast(0L)
    val minutes = diffMs / 60_000L
    val hours = diffMs / 3_600_000L
    return when {
        minutes < 1L -> "Just now"
        minutes == 1L -> "1 minute ago"
        minutes < 60L -> "$minutes minutes ago"
        hours == 1L -> "1 hour ago"
        hours < 24L -> "$hours hours ago"
        else -> formatShortTime(ts)
    }
}

fun formatExactStoryTime(
    ts: com.google.firebase.Timestamp?,
    nowMs: Long = System.currentTimeMillis()
): String {
    if (ts == null) return "Just now"
    val date = ts.toDate()
    val calNow = java.util.Calendar.getInstance().apply { timeInMillis = nowMs }
    val calStory = java.util.Calendar.getInstance().apply { time = date }
    val timeStr = java.text.SimpleDateFormat("h:mm a", java.util.Locale.getDefault()).format(date)
    return when {
        calNow.get(java.util.Calendar.YEAR) == calStory.get(java.util.Calendar.YEAR) &&
            calNow.get(java.util.Calendar.DAY_OF_YEAR) == calStory.get(java.util.Calendar.DAY_OF_YEAR) ->
            "Today, $timeStr"
        calNow.get(java.util.Calendar.YEAR) == calStory.get(java.util.Calendar.YEAR) &&
            calNow.get(java.util.Calendar.DAY_OF_YEAR) - 1 == calStory.get(java.util.Calendar.DAY_OF_YEAR) ->
            "Yesterday, $timeStr"
        else -> timeStr
    }
}

fun shareStoryExternally(context: Context, story: com.example.data.StoryItem) {
    val parsed = StoryAttachmentCodec.parse(story.text, story.caption)
    val musicNote = parsed.music?.let { " ♪ ${it.track.title} - ${it.track.artist}" }.orEmpty()
    val body = buildString {
        if (parsed.cleanText.isNotBlank()) append(parsed.cleanText)
        else append("Shared from KCHAT Stories")
        if (musicNote.isNotBlank()) append(musicNote)
    }
    val sendIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
        putExtra(android.content.Intent.EXTRA_TEXT, body)
        type = "text/plain"
    }
    context.startActivity(android.content.Intent.createChooser(sendIntent, "Share Story"))
}

data class StoryViewerInfo(
    val profile: com.example.data.PublicProfile,
    val viewedAtMillis: Long?,
    val liked: Boolean
)

object StoryViewerPrivacyRules {
    val allowedExpiryHours: List<Long> = listOf(6L, 12L, 24L)

    fun shouldRecordStoryView(
        story: com.example.data.StoryItem,
        viewerUid: String,
        viewerReadReceiptsOn: Boolean
    ): Boolean {
        if (!viewerReadReceiptsOn) return false
        if (viewerUid.isBlank()) return false
        if (story.authorId == viewerUid) return false
        if (story.viewedBy.contains(viewerUid)) return false
        return true
    }

    fun recordFirstViewTimestamp(
        existing: Map<String, Long>,
        viewerUid: String,
        timestampMs: Long
    ): Map<String, Long> {
        if (viewerUid.isBlank() || existing.containsKey(viewerUid)) return existing
        return existing + (viewerUid to timestampMs)
    }

    fun visibleStoryViewers(
        story: com.example.data.StoryItem,
        myUserId: String,
        myReadReceiptsOn: Boolean,
        profilesByUid: Map<String, com.example.data.PublicProfile>,
        fallbackTimestampProvider: (storyId: String, viewerUid: String) -> Long? = { _, _ -> null }
    ): List<StoryViewerInfo> {
        if (!myReadReceiptsOn) return emptyList()
        return story.viewedBy
            .asSequence()
            .distinct()
            .filter { uid -> uid.isNotBlank() && uid != story.authorId && uid != myUserId }
            .mapNotNull { uid ->
                val profile = profilesByUid[uid] ?: com.example.data.PublicProfile(
                    userId = uid,
                    username = "Contact",
                    readReceipts = true
                )
                if (!profile.readReceipts) {
                    null
                } else {
                    val ts = story.viewerTimestamps[uid] ?: fallbackTimestampProvider(story.id, uid)
                    StoryViewerInfo(
                        profile = profile,
                        viewedAtMillis = ts,
                        liked = story.likedBy.contains(uid)
                    )
                }
            }
            .sortedByDescending { it.viewedAtMillis ?: 0L }
            .toList()
    }

    fun filterActiveStories(
        stories: List<com.example.data.StoryItem>,
        nowMs: Long = System.currentTimeMillis()
    ): List<com.example.data.StoryItem> = stories.filter { it.expiresAtMillis > nowMs }
}

