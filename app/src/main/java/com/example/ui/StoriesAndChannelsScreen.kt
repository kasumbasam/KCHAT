package com.example.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Forward
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.CallRecord
import com.example.data.ChannelItem
import com.example.data.ChatGroup
import com.example.data.PublicProfile
import com.example.data.StoryItem
import com.example.data.StoryReply
import com.example.ui.theme.LocalKchatPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun StoriesAndChannelsTab(
    currentUserId: String,
    myProfile: PublicProfile?,
    stories: List<StoryItem>,
    channels: List<ChannelItem>,
    searchQuery: String,
    onOpenTextStoryComposer: () -> Unit,
    onOpenPhotoStoryComposer: () -> Unit,
    onOpenMyStatus: () -> Unit,
    onOpenStoryPrivacy: () -> Unit,
    onOpenStoryViewer: (StoryItem) -> Unit,
    onOpenCreateChannel: () -> Unit,
    onToggleFollowChannel: (ChannelItem) -> Unit,
    onPublishTextStory: ((text: String, bg: Long, font: String, align: String, bold: Boolean, italic: Boolean, aud: String, allowShare: Boolean, tags: List<String>, mediaData: String?) -> Unit)? = null,
    onPublishPhotoStory: ((media: String, caption: String, aud: String, allowShare: Boolean, tags: List<String>) -> Unit)? = null,
    onPublishVoiceStory: ((audio: String, caption: String, aud: String, allowShare: Boolean, tags: List<String>) -> Unit)? = null,
    onGenerateStoryAiImage: ((prompt: String, onSuccess: (String) -> Unit, onError: (String) -> Unit) -> Unit)? = null,
    statusArchiveEnabled: Boolean = false,
    archivedStoriesCount: Int = 0,
    onOpenStatusArchive: () -> Unit = {}
) {
    val palette = LocalKchatPalette.current
    val context = LocalContext.current
    var showStoryMenu by remember { mutableStateOf(false) }
    var showCreationMenu by remember { mutableStateOf(false) }
    var showCameraAndGalleryPicker by remember { mutableStateOf(false) }

    // Full screen editor states
    var editorMode by remember { mutableStateOf<String?>(null) } // "photo", "text", "voice"
    var editorPhotoData by remember { mutableStateOf<String?>(null) }
    var editorMediaKind by remember { mutableStateOf("photo") } // "photo", "video", "gif"
    var editorVideoDurationSec by remember { mutableIntStateOf(35) }
    var initialOpenMusicOnEditor by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val kind = StoryMediaHelper.detectMediaKind(context, uri)
            when (kind) {
                "video" -> {
                    val stored = StoryMediaHelper.copyUriToInternalStoryFile(context, uri, "mp4") ?: uri.toString()
                    editorMediaKind = "video"
                    editorVideoDurationSec = StoryMediaHelper.getVideoDurationSeconds(context, stored).coerceIn(15, 90)
                    editorPhotoData = stored
                    editorMode = "photo"
                }
                "gif" -> {
                    val encoded = StoryMediaHelper.compressGifUriToDataUri(context, uri)
                    if (encoded != null) {
                        editorMediaKind = "gif"
                        editorVideoDurationSec = 35
                        editorPhotoData = encoded
                        editorMode = "photo"
                    }
                }
                else -> {
                    val encoded = MediaCodecHelper.compressImageUriToDataUri(context, uri)
                    if (encoded != null) {
                        editorMediaKind = "photo"
                        editorVideoDurationSec = 35
                        editorPhotoData = encoded
                        editorMode = "photo"
                    }
                }
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bmp ->
        if (bmp != null) {
            val encoded = MediaCodecHelper.compressBitmapToDataUri(bmp, maxDim = 1080, maxBytes = 400_000)
            if (encoded != null) {
                editorMediaKind = "photo"
                editorVideoDurationSec = 35
                editorPhotoData = encoded
                editorMode = "photo"
            }
        }
    }

    val myStories = remember(stories, currentUserId) { stories.filter { it.authorId == currentUserId } }
    val othersStories = remember(stories, currentUserId, searchQuery) {
        stories.filter {
            it.authorId != currentUserId &&
                (searchQuery.isBlank() || it.authorName.contains(searchQuery, ignoreCase = true) ||
                    it.text.contains(searchQuery, ignoreCase = true))
        }
    }
    val distinctAuthors = remember(othersStories) {
        othersStories.distinctBy { it.authorId }
    }
    val filteredChannels = remember(channels, searchQuery) {
        channels.filter {
            searchQuery.isBlank() || it.name.contains(searchQuery, ignoreCase = true)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
        // Updates Screen Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.panel.copy(alpha = 0.78f))
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Updates",
                style = MaterialTheme.typography.headlineMedium,
                color = palette.text,
                fontWeight = FontWeight.Bold
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { showCameraAndGalleryPicker = true },
                    modifier = Modifier.testTag("photo_story_button")
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = "Camera & Gallery", tint = palette.accent)
                }
                IconButton(
                    onClick = {
                        editorMediaKind = "photo"
                        editorPhotoData = null
                        editorVideoDurationSec = 35
                        initialOpenMusicOnEditor = false
                        editorMode = "text"
                    },
                    modifier = Modifier.testTag("text_story_button")
                ) {
                    Icon(Icons.Default.Edit, contentDescription = "Text, Voice & Music Story", tint = palette.text)
                }
                Box {
                    IconButton(
                        onClick = { showStoryMenu = true },
                        modifier = Modifier.testTag("story_privacy_button")
                    ) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Story Options", tint = palette.text)
                    }
                    DropdownMenu(expanded = showStoryMenu, onDismissRequest = { showStoryMenu = false }) {
                        DropdownMenuItem(
                            text = { Text("My stories (${myStories.size})") },
                            onClick = { showStoryMenu = false; onOpenMyStatus() }
                        )
                        DropdownMenuItem(
                            text = { Text("Story privacy") },
                            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                            onClick = { showStoryMenu = false; onOpenStoryPrivacy() }
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    if (statusArchiveEnabled) "Status archive ($archivedStoriesCount)" else "Status archive (Off)"
                                )
                            },
                            leadingIcon = { Icon(Icons.Default.Visibility, contentDescription = null) },
                            onClick = { showStoryMenu = false; onOpenStatusArchive() }
                        )
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Horizontal Scrolling Tray of Vertical Rectangular Preview Cards
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.panel.copy(alpha = 0.50f))
                        .padding(vertical = 12.dp)
                ) {
                    Text(
                        text = "Stories",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = palette.text,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )

                    MyStatusCircularPreviewRow(
                        myProfile = myProfile,
                        myStories = myStories,
                        onRowClick = {
                            val first = myStories.firstOrNull()
                            if (first != null) {
                                onOpenStoryViewer(first)
                            } else {
                                showCameraAndGalleryPicker = true
                            }
                        },
                        onMoreClick = onOpenMyStatus
                    )

                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Card 1: My Stories with + Badge (Far Left)
                        // Opens Add story picker if no stories yet; otherwise opens auto-sliding viewer
                        item {
                            MyStatusPreviewCard(
                                myProfile = myProfile,
                                myStories = myStories,
                                onOpenMyStatus = {
                                    val first = myStories.firstOrNull()
                                    if (first != null) {
                                        onOpenStoryViewer(first)
                                    } else {
                                        showCameraAndGalleryPicker = true
                                    }
                                },
                                onOpenCreationMenu = { showCameraAndGalleryPicker = true }
                            )
                        }

                        // Cards 2+: Contact Status Preview Cards
                        items(distinctAuthors, key = { it.id }) { story ->
                            val viewed = story.viewedBy.contains(currentUserId)
                            ContactStatusPreviewCard(
                                story = story,
                                isViewed = viewed,
                                onClick = { onOpenStoryViewer(story) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val latestText = myStories.lastOrNull()?.let { it.caption ?: it.text }
                                    ?.takeIf { it.isNotBlank() } ?: "Check out my KCHAT story!"
                                val shareIntent = Intent().apply {
                                    action = Intent.ACTION_SEND
                                    putExtra(Intent.EXTRA_TEXT, latestText)
                                    type = "text/plain"
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Share to Facebook Story"))
                            }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "SHARE TO FACEBOOK STORY",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = palette.onlineGreen
                        )
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Share to Facebook Story",
                            tint = palette.muted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = palette.muted,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Your story updates are end-to-end encrypted",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.muted
                        )
                    }
                }
            }

            // Recent Updates Section Header
            if (distinctAuthors.isNotEmpty()) {
                item {
                    Text(
                        text = "Recent updates",
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.muted,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
                    )
                }

                items(distinctAuthors, key = { "row_${it.id}" }) { story ->
                    val viewed = story.viewedBy.contains(currentUserId)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenStoryViewer(story) }
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .border(
                                    width = 2.5.dp,
                                    color = if (viewed) palette.border else palette.onlineGreen,
                                    shape = CircleShape
                                )
                                .padding(3.dp)
                        ) {
                            KchatAvatar(
                                name = story.authorName,
                                photoData = story.authorPhotoData,
                                size = 48.dp
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = story.authorName,
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.text,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = formatShortTime(story.createdAt),
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.muted
                            )
                        }
                    }
                }
            }

            // Public Channels Section
            item {
                HorizontalDivider(color = palette.border.copy(alpha = 0.5f), modifier = Modifier.padding(top = 8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Channels", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = palette.text)
                    TextButton(onClick = onOpenCreateChannel, modifier = Modifier.testTag("create_channel_button")) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp), tint = palette.accent)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Explore", color = palette.accent, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (filteredChannels.isEmpty()) {
                item {
                    Text(
                        text = "Stay updated on topics you care about. Find channels to follow below.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.muted,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            } else {
                items(filteredChannels, key = { it.id }) { channel ->
                    val following = channel.followerUids.contains(currentUserId)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.panel.copy(alpha = 0.78f))
                            .border(1.dp, palette.border.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        KchatAvatar(name = channel.name, photoData = null, size = 46.dp, isGroup = true)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(channel.name, style = MaterialTheme.typography.titleMedium, color = palette.text, fontWeight = FontWeight.Bold)
                            Text(
                                text = channel.lastUpdateText.ifBlank { channel.description },
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${channel.followerCount} followers",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.accent
                            )
                        }
                        OutlinedButton(onClick = { onToggleFollowChannel(channel) }) {
                            Text(if (following) "Following" else "Follow", color = if (following) palette.muted else palette.accent)
                        }
                    }
                }
            }
        }
    }

        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Smaller light-green Pen / Pencil button stacked above Camera
            SmallFloatingActionButton(
                onClick = {
                    editorMediaKind = "photo"
                    editorPhotoData = null
                    editorVideoDurationSec = 35
                    initialOpenMusicOnEditor = false
                    editorMode = "text"
                },
                containerColor = Color(0xFFD9FDD3),
                contentColor = Color(0xFF075E54),
                shape = CircleShape,
                modifier = Modifier.testTag("story_fab_text")
            ) {
                Icon(Icons.Default.Edit, contentDescription = "Text, Voice & Music Story")
            }
            // Larger dark-green Camera button at the very bottom
            FloatingActionButton(
                onClick = { showCameraAndGalleryPicker = true },
                containerColor = Color(0xFF008069),
                contentColor = Color.White,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.testTag("story_fab_camera")
            ) {
                Icon(Icons.Default.CameraAlt, contentDescription = "Camera & Gallery Picker")
            }
        }
    }

    if (showCameraAndGalleryPicker) {
        LiveCameraAndGalleryPickerDialog(
            onDismiss = { showCameraAndGalleryPicker = false },
            onOpenTextMode = {
                showCameraAndGalleryPicker = false
                editorMediaKind = "photo"
                editorPhotoData = null
                editorVideoDurationSec = 35
                initialOpenMusicOnEditor = false
                editorMode = "text"
            },
            onOpenMusicMode = {
                showCameraAndGalleryPicker = false
                editorMediaKind = "photo"
                editorPhotoData = null
                editorVideoDurationSec = 35
                initialOpenMusicOnEditor = true
                editorMode = "text"
            },
            onOpenVoiceMode = {
                showCameraAndGalleryPicker = false
                editorMediaKind = "photo"
                editorPhotoData = null
                editorVideoDurationSec = 35
                initialOpenMusicOnEditor = false
                editorMode = "voice"
            },
            onGenerateAiImage = onGenerateStoryAiImage,
            onMediaReady = { kind, data, durSec ->
                showCameraAndGalleryPicker = false
                editorMediaKind = kind
                editorPhotoData = data
                editorVideoDurationSec = durSec
                initialOpenMusicOnEditor = false
                editorMode = "photo"
            }
        )
    }

    // Creation Menu Picker (Camera, Gallery, Text, Voice)
    if (showCreationMenu) {
        StatusCreationMenuDialog(
            onDismiss = { showCreationMenu = false },
            onSelectCamera = {
                showCreationMenu = false
                showCameraAndGalleryPicker = true
            },
            onSelectGallery = {
                showCreationMenu = false
                photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
            },
            onSelectText = {
                showCreationMenu = false
                editorMediaKind = "photo"
                editorPhotoData = null
                initialOpenMusicOnEditor = false
                editorMode = "text"
            },
            onSelectVoice = {
                showCreationMenu = false
                editorMediaKind = "photo"
                editorPhotoData = null
                initialOpenMusicOnEditor = false
                editorMode = "voice"
            }
        )
    }

    // Full-Screen Story Editor
    val activeMode = editorMode
    if (activeMode != null) {
        FullScreenStatusEditorDialog(
            initialMode = activeMode,
            initialMediaData = editorPhotoData,
            initialMediaKind = editorMediaKind,
            initialVideoDurationSec = editorVideoDurationSec,
            initialOpenMusicPicker = initialOpenMusicOnEditor,
            onGenerateAiImage = onGenerateStoryAiImage,
            onDismiss = {
                editorMode = null
                editorPhotoData = null
                editorMediaKind = "photo"
                initialOpenMusicOnEditor = false
            },
            onPublishStatus = { mode, media, text, bg, font, align, bold, italic, aud, share, tags ->
                when (mode) {
                    "photo" -> {
                        if (media != null) {
                            if (onPublishPhotoStory != null) {
                                onPublishPhotoStory(media, text, aud, share, tags)
                            } else {
                                onOpenPhotoStoryComposer()
                            }
                        }
                    }
                    "voice" -> {
                        if (media != null) {
                            if (onPublishVoiceStory != null) {
                                onPublishVoiceStory(media, text, aud, share, tags)
                            } else if (onPublishTextStory != null) {
                                onPublishTextStory("Voice story: $text", bg, font, align, bold, italic, aud, share, tags, media)
                            }
                        }
                    }
                    else -> {
                        if (onPublishTextStory != null) {
                            onPublishTextStory(text, bg, font, align, bold, italic, aud, share, tags, media)
                        } else {
                            onOpenTextStoryComposer()
                        }
                    }
                }
                editorMode = null
                editorPhotoData = null
                editorMediaKind = "photo"
                initialOpenMusicOnEditor = false
            }
        )
    }
}

// Vertical Rectangular Preview Card for "My status"
@Composable
private fun MyStatusPreviewCard(
    myProfile: PublicProfile?,
    myStories: List<StoryItem>,
    onOpenMyStatus: () -> Unit,
    onOpenCreationMenu: () -> Unit
) {
    val palette = LocalKchatPalette.current
    val latestStory = myStories.lastOrNull()
    val hasStatus = myStories.isNotEmpty()

    Box(
        modifier = Modifier
            .width(108.dp)
            .height(168.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(palette.panel2)
            .border(1.dp, palette.border, RoundedCornerShape(16.dp))
            .clickable {
                if (hasStatus) onOpenMyStatus() else onOpenCreationMenu()
            }
    ) {
        if (hasStatus && latestStory != null) {
            val latestMeta = remember(latestStory.id, latestStory.text, latestStory.caption) {
                StoryAttachmentCodec.parse(latestStory.text, latestStory.caption)
            }
            val latestPrimaryMedia = remember(latestStory.id, latestStory.mediaData) {
                StoryMediaHelper.splitMediaAndSticker(latestStory.mediaData).first
            }
            if (latestStory.storyType == "image" && !latestPrimaryMedia.isNullOrBlank()) {
                if (latestMeta.mediaKind == "video") {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFF0A1628)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Videocam, contentDescription = "Video story", tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(34.dp))
                    }
                } else {
                    val bmp = remember(latestPrimaryMedia) { decodeDataUriBitmap(latestPrimaryMedia) }
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "My story preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else if (latestMeta.mediaKind == "gif") {
                        StoryGifView(
                            mediaData = latestPrimaryMedia,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(latestStory.backgroundColor))
                        .padding(8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val cardPreviewText = latestMeta.cleanText.ifBlank {
                        latestMeta.music?.let { "♪ ${it.track.title}" } ?: "Voice note"
                    }
                    Text(
                        text = cardPreviewText.take(40),
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            // Placeholder background with profile picture in center
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(palette.panel),
                contentAlignment = Alignment.Center
            ) {
                Box(contentAlignment = Alignment.BottomEnd) {
                    KchatAvatar(
                        name = myProfile?.username ?: "Me",
                        photoData = myProfile?.photoData,
                        size = 52.dp
                    )
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .offset(x = 2.dp, y = 2.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF25D366))
                            .border(1.5.dp, palette.panel, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add", tint = Color.White, modifier = Modifier.size(14.dp))
                    }
                }
            }
        }

        // Dark gradient overlay for bottom label
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color(0x66000000), Color(0xCC070B14))
                    )
                )
        )

        // Top Left small avatar ring
        if (hasStatus) {
            Box(
                modifier = Modifier
                    .padding(8.dp)
                    .align(Alignment.TopStart)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .border(2.dp, palette.onlineGreen, CircleShape)
                        .padding(2.dp)
                ) {
                    KchatAvatar(
                        name = myProfile?.username ?: "Me",
                        photoData = myProfile?.photoData,
                        size = 30.dp
                    )
                }
            }
        }

        // Bottom labels
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (hasStatus) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF25D366))
                            .clickable { onOpenCreationMenu() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add more", tint = Color.White, modifier = Modifier.size(12.dp))
                    }
                }
                Text(
                    text = "My status",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
            Text(
                text = if (hasStatus && latestStory != null) formatRelativeStoryTime(latestStory.createdAt) else "Tap to add",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.75f)
            )
        }
    }
}

@Composable
private fun MyStatusCircularPreviewRow(
    myProfile: PublicProfile?,
    myStories: List<StoryItem>,
    onRowClick: () -> Unit,
    onMoreClick: () -> Unit
) {
    val palette = LocalKchatPalette.current
    val latestStory = myStories.lastOrNull()
    val hasStatus = myStories.isNotEmpty()
    val ringColor = if (hasStatus) Color(0xFF25D366) else palette.border

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onRowClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(contentAlignment = Alignment.BottomEnd) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .border(
                        width = if (hasStatus) 3.dp else 1.5.dp,
                        color = ringColor,
                        shape = CircleShape
                    )
                    .padding(3.dp),
                contentAlignment = Alignment.Center
            ) {
                if (hasStatus && latestStory != null) {
                    StoryThumbnailBadge(
                        story = latestStory,
                        size = 50.dp,
                        fallbackName = myProfile?.username ?: "Me",
                        fallbackPhotoData = myProfile?.photoData
                    )
                } else {
                    KchatAvatar(
                        name = myProfile?.username ?: "Me",
                        photoData = myProfile?.photoData,
                        size = 50.dp
                    )
                }
            }
            if (!hasStatus) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF25D366))
                        .border(1.5.dp, palette.panel, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                }
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "My status",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = palette.text
            )
            Text(
                text = if (hasStatus && latestStory != null) {
                    formatRelativeStoryTime(latestStory.createdAt)
                } else {
                    "Tap to add story update"
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (hasStatus) Color(0xFF25D366) else palette.muted
            )
        }

        IconButton(
            onClick = onMoreClick,
            modifier = Modifier.testTag("my_status_more_button")
        ) {
            Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = "Manage active stories",
                tint = palette.text
            )
        }
    }
}

@Composable
private fun StoryThumbnailBadge(
    story: StoryItem,
    size: Dp = 48.dp,
    fallbackName: String = "KCHAT",
    fallbackPhotoData: String? = null
) {
    val meta = remember(story.id, story.text, story.caption) {
        StoryAttachmentCodec.parse(story.text, story.caption)
    }
    val (primaryMedia, stickerMedia) = remember(story.id, story.mediaData) {
        StoryMediaHelper.splitMediaAndSticker(story.mediaData)
    }
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(Color(story.backgroundColor)),
        contentAlignment = Alignment.Center
    ) {
        when {
            story.storyType == "image" && !primaryMedia.isNullOrBlank() -> {
                when (meta.mediaKind) {
                    "video" -> {
                        Icon(Icons.Default.Videocam, contentDescription = "Video story", tint = Color.White, modifier = Modifier.size(size * 0.48f))
                    }
                    "gif" -> {
                        StoryGifView(
                            mediaData = primaryMedia,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    else -> {
                        val bmp = remember(primaryMedia) { decodeDataUriBitmap(primaryMedia) }
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Story thumbnail",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            KchatAvatar(name = fallbackName, photoData = fallbackPhotoData, size = size)
                        }
                    }
                }
            }
            story.storyType == "voice" -> {
                Icon(Icons.Default.Mic, contentDescription = "Voice story", tint = Color.White, modifier = Modifier.size(size * 0.48f))
            }
            !stickerMedia.isNullOrBlank() -> {
                val bmp = remember(stickerMedia) { decodeDataUriBitmap(stickerMedia) }
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Story sticker thumbnail",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = meta.cleanText.ifBlank { "♪" }.take(6),
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1
                    )
                }
            }
            else -> {
                val label = meta.cleanText.ifBlank { meta.music?.track?.title ?: "♪" }
                Text(
                    text = label.take(6),
                    color = Color.White,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }
    }
}

@Composable
fun ForwardStoryPickerDialog(
    story: StoryItem,
    publicProfiles: List<PublicProfile>,
    currentUserId: String,
    onDismiss: () -> Unit,
    onSelectPeer: (PublicProfile) -> Unit
) {
    val palette = LocalKchatPalette.current
    val peers = remember(publicProfiles, currentUserId) {
        publicProfiles.filter { it.userId != currentUserId }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.panel,
        title = { Text("Forward story to...", color = palette.text, fontWeight = FontWeight.Bold) },
        text = {
            if (peers.isEmpty()) {
                Text("No contacts available to forward to yet.", color = palette.muted)
            } else {
                LazyColumn(
                    modifier = Modifier.height(260.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(peers, key = { it.userId }) { peer ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.panel2)
                                .clickable { onSelectPeer(peer) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            KchatAvatar(name = peer.username, photoData = peer.photoData, size = 40.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(peer.username, color = palette.text, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                if (peer.about.isNotBlank()) {
                                    Text(peer.about, color = palette.muted, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = palette.accent, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

// Vertical Rectangular Preview Card for Contacts' Statuses
@Composable
private fun ContactStatusPreviewCard(
    story: StoryItem,
    isViewed: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalKchatPalette.current

    Box(
        modifier = Modifier
            .width(108.dp)
            .height(168.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(palette.panel2)
            .border(1.dp, palette.border, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        val storyMeta = remember(story.id, story.text, story.caption) {
            StoryAttachmentCodec.parse(story.text, story.caption)
        }
        val primaryStoryMedia = remember(story.id, story.mediaData) {
            StoryMediaHelper.splitMediaAndSticker(story.mediaData).first
        }
        if (story.storyType == "image" && !primaryStoryMedia.isNullOrBlank()) {
            if (storyMeta.mediaKind == "video") {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF0B1424)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Videocam, contentDescription = "Video story", tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(34.dp))
                }
            } else {
                val bmp = remember(primaryStoryMedia) { decodeDataUriBitmap(primaryStoryMedia) }
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = story.authorName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else if (storyMeta.mediaKind == "gif") {
                    StoryGifView(
                        mediaData = primaryStoryMedia,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(story.backgroundColor))
                    .padding(8.dp),
                contentAlignment = Alignment.Center
            ) {
                val preview = storyMeta.cleanText.ifBlank {
                    storyMeta.music?.let { "♪ ${it.track.title}" } ?: "Story"
                }
                Text(
                    text = preview.take(35),
                    color = Color.White,
                    style = MaterialTheme.typography.labelSmall,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Gradient overlay
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0x55000000), Color.Transparent, Color(0xD9070B14))
                    )
                )
        )

        // Top Left Profile ring
        Box(
            modifier = Modifier
                .padding(8.dp)
                .align(Alignment.TopStart)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .border(
                        width = 2.5.dp,
                        color = if (isViewed) palette.border else palette.onlineGreen,
                        shape = CircleShape
                    )
                    .padding(2.dp)
            ) {
                KchatAvatar(
                    name = story.authorName,
                    photoData = story.authorPhotoData,
                    size = 32.dp
                )
            }
        }

        // Bottom Author Name & Time
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(10.dp)
        ) {
            Text(
                text = story.authorName.substringBefore(" "),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = formatShortTime(story.createdAt),
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.8f)
            )
        }
    }
}

// Creation Menu Bottom Sheet / Dialog
@Composable
fun StatusCreationMenuDialog(
    onDismiss: () -> Unit,
    onSelectCamera: () -> Unit,
    onSelectGallery: () -> Unit,
    onSelectText: () -> Unit,
    onSelectVoice: () -> Unit
) {
    val palette = LocalKchatPalette.current

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.panel,
        title = {
            Text("Add Story", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = palette.text)
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CreationMenuItem(
                    icon = Icons.Default.CameraAlt,
                    label = "Camera",
                    subLabel = "Capture photo or video",
                    iconColor = Color(0xFF25D366),
                    onClick = onSelectCamera
                )
                CreationMenuItem(
                    icon = Icons.Default.Image,
                    label = "Gallery",
                    subLabel = "Choose from your phone files",
                    iconColor = palette.primaryBlue,
                    onClick = onSelectGallery
                )
                CreationMenuItem(
                    icon = Icons.Default.Edit,
                    label = "Text",
                    subLabel = "Colored card with fonts & styles",
                    iconColor = palette.accent,
                    onClick = onSelectText
                )
                CreationMenuItem(
                    icon = Icons.Default.Mic,
                    label = "Voice",
                    subLabel = "Record voice note up to 90s",
                    iconColor = Color(0xFFFACC15),
                    onClick = onSelectVoice
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun CreationMenuItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    subLabel: String,
    iconColor: Color,
    onClick: () -> Unit
) {
    val palette = LocalKchatPalette.current
    Surface(
        onClick = onClick,
        color = palette.panel2,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(iconColor.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(24.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = palette.text)
                Text(subLabel, style = MaterialTheme.typography.bodySmall, color = palette.muted)
            }
        }
    }
}

private data class DrawStroke(
    val points: List<Offset>,
    val color: Color
)

// Full-Screen Story Editor Dialog (Text / Voice / Music-Only / Photo / Video / GIF)
@Composable
fun FullScreenStatusEditorDialog(
    initialMode: String, // "photo", "text", "voice"
    initialMediaData: String?,
    initialMediaKind: String = "photo", // "photo", "video", "gif"
    initialVideoDurationSec: Int = 35,
    initialOpenMusicPicker: Boolean = false,
    onGenerateAiImage: ((prompt: String, onSuccess: (String) -> Unit, onError: (String) -> Unit) -> Unit)? = null,
    onDismiss: () -> Unit,
    onPublishStatus: (
        mode: String,
        mediaData: String?,
        captionOrText: String,
        bgColor: Long,
        fontStyle: String,
        textAlign: String,
        bold: Boolean,
        italic: Boolean,
        audience: String,
        allowSharing: Boolean,
        taggedNames: List<String>
    ) -> Unit
) {
    val context = LocalContext.current
    val palette = LocalKchatPalette.current
    val scope = rememberCoroutineScope()

    var currentMode by remember { mutableStateOf(initialMode) }
    var mediaData by remember { mutableStateOf(initialMediaData) }
    var mediaKind by remember { mutableStateOf(initialMediaKind) }
    var videoDurationSec by remember { mutableIntStateOf(initialVideoDurationSec) }
    var captionText by remember { mutableStateOf("") }
    var isCroppedFit by remember { mutableStateOf(false) }
    var showCameraGalleryInside by remember { mutableStateOf(false) }

    // Text card states
    val bgPalette = listOf(0xFF070B14L, 0xFF0B6CF5L, 0xFF14532DL, 0xFF7C2D12L, 0xFF581C87L, 0xFF831843L, 0xFF0F766EL)
    var bgColor by remember { mutableLongStateOf(bgPalette.first()) }
    var fontStyle by remember { mutableStateOf("sans") }
    var textAlign by remember { mutableStateOf("center") }
    var bold by remember { mutableStateOf(false) }
    var italic by remember { mutableStateOf(false) }

    // Drawing overlay states
    var isDrawingMode by remember { mutableStateOf(false) }
    var drawColor by remember { mutableStateOf(Color(0xFF25D366)) }
    val drawStrokes = remember { mutableStateListOf<DrawStroke>() }
    var currentStrokePoints by remember { mutableStateOf<List<Offset>>(emptyList()) }

    // Music, zoomable emoji overlays, photo sticker overlay, and mentions
    var attachedMusic by remember { mutableStateOf<StoryMusicAttachment?>(null) }
    val emojiStickers = remember { mutableStateListOf<StoryEmojiSticker>() }
    var selectedEmojiId by remember { mutableStateOf<String?>(null) }
    var attachedPhotoStickerData by remember { mutableStateOf<String?>(null) }
    var photoStickerTransform by remember { mutableStateOf(StoryPhotoStickerTransform()) }
    val taggedNames = remember { mutableStateListOf<String>() }

    // Toolbar drawers
    var showStickerTray by remember { mutableStateOf(false) }
    var showMusicPicker by remember { mutableStateOf(initialOpenMusicPicker) }
    var showMentionDialog by remember { mutableStateOf(false) }
    var showAudienceDialog by remember { mutableStateOf(false) }
    var selectedAudience by remember { mutableStateOf("all_contacts") } // "all_contacts", "except", "only_with"

    // Voice recording manager (Hold Microphone up to 30 sec inside Text/Voice composer)
    val voiceManager = remember(context) { VoiceNoteManager(context) }
    var isRecordingVoice by remember { mutableStateOf(false) }
    var recordedVoiceData by remember { mutableStateOf<String?>(null) }
    var voiceSeconds by remember { mutableIntStateOf(0) }
    var isPlayingVoice by remember { mutableStateOf(false) }

    val recordAudioLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            Toast.makeText(context, "Mic ready — hold the microphone button to record up to 30s", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "Microphone permission needed for voice notes", Toast.LENGTH_SHORT).show()
        }
    }

    val photoStickerPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val encoded = MediaCodecHelper.compressImageUriToDataUri(context, uri, maxBytes = 25_000, maxDim = 300)
            if (encoded != null) {
                attachedPhotoStickerData = encoded
                photoStickerTransform = StoryPhotoStickerTransform()
                showStickerTray = false
            } else {
                Toast.makeText(context, "Could not attach image sticker", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val musicForbiddenReason = when {
        mediaKind == "gif" && currentMode == "photo" -> "Music cannot be added to GIFs"
        isRecordingVoice || recordedVoiceData != null || currentMode == "voice" -> "Music cannot be added to voice notes"
        else -> null
    }

    DisposableEffect(voiceManager) {
        onDispose {
            voiceManager.stopPlayback()
            voiceManager.stopRecording(cancel = true)
        }
    }

    LaunchedEffect(isRecordingVoice) {
        if (isRecordingVoice) {
            voiceSeconds = 0
            while (isRecordingVoice && voiceSeconds < 30) {
                delay(1000L)
                voiceSeconds++
            }
            if (voiceSeconds >= 30 && isRecordingVoice) {
                isRecordingVoice = false
                recordedVoiceData = voiceManager.stopRecording(cancel = false)
            }
        }
    }

    if (showCameraGalleryInside) {
        LiveCameraAndGalleryPickerDialog(
            onDismiss = { showCameraGalleryInside = false },
            onOpenTextMode = {
                showCameraGalleryInside = false
                currentMode = "text"
            },
            onOpenMusicMode = {
                showCameraGalleryInside = false
                if (musicForbiddenReason == null) {
                    showMusicPicker = true
                } else {
                    Toast.makeText(context, musicForbiddenReason, Toast.LENGTH_SHORT).show()
                }
            },
            onOpenVoiceMode = {
                showCameraGalleryInside = false
                currentMode = "voice"
            },
            onGenerateAiImage = onGenerateAiImage,
            onMediaReady = { kind, data, dur ->
                showCameraGalleryInside = false
                mediaKind = kind
                mediaData = data
                videoDurationSec = dur
                currentMode = "photo"
                recordedVoiceData = null
                if (kind == "gif") {
                    attachedMusic = null
                }
            }
        )
    }

    if (showMusicPicker) {
        val maxClipSec = if (currentMode == "photo" && mediaKind == "video") {
            videoDurationSec.coerceIn(60, 90)
        } else {
            35
        }
        StoryMusicCatalogDialog(
            maxClipDurationSec = maxClipSec,
            initialAttachment = attachedMusic,
            onDismiss = { showMusicPicker = false },
            onAttach = { attachment ->
                attachedMusic = attachment
                showMusicPicker = false
            }
        )
    }

    val canSendStory = when {
        recordedVoiceData != null -> true
        currentMode == "photo" -> !mediaData.isNullOrBlank()
        currentMode == "voice" -> recordedVoiceData != null
        else -> captionText.isNotBlank() ||
            attachedMusic != null ||
            emojiStickers.isNotEmpty() ||
            !attachedPhotoStickerData.isNullOrBlank()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(if (currentMode == "photo") Color.Black else Color(bgColor))
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            // Main Canvas Area
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 64.dp, bottom = 148.dp),
                contentAlignment = Alignment.Center
            ) {
                when {
                    currentMode == "photo" && !mediaData.isNullOrBlank() -> {
                        when (mediaKind) {
                            "video" -> {
                                StoryVideoPlayer(
                                    uriString = mediaData!!,
                                    muted = attachedMusic != null,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Surface(
                                    color = Color.Black.copy(alpha = 0.65f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(12.dp)
                                ) {
                                    Text(
                                        text = "VIDEO · ${videoDurationSec}s",
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            "gif" -> {
                                StoryGifView(
                                    mediaData = mediaData!!,
                                    contentScale = if (isCroppedFit) ContentScale.Fit else ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Surface(
                                    color = Color.Black.copy(alpha = 0.65f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(12.dp)
                                ) {
                                    Text(
                                        text = "GIF",
                                        color = Color(0xFF25D366),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            else -> {
                                val bmp = remember(mediaData) { decodeDataUriBitmap(mediaData) }
                                if (bmp != null) {
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = "Story photo preview",
                                        contentScale = if (isCroppedFit) ContentScale.Fit else ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }
                    }
                    recordedVoiceData != null || isRecordingVoice || currentMode == "voice" -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Surface(
                                color = if (isRecordingVoice) Color(0xFFEF4444).copy(alpha = 0.25f) else Color.White.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(24.dp),
                                border = BorderStroke(1.5.dp, if (isRecordingVoice) Color(0xFFEF4444) else Color.White.copy(alpha = 0.4f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isRecordingVoice) Icons.Default.GraphicEq else Icons.Default.Mic,
                                        contentDescription = "Voice note story",
                                        tint = if (isRecordingVoice) Color(0xFFEF4444) else Color(0xFF25D366),
                                        modifier = Modifier.size(48.dp)
                                    )
                                    Text(
                                        text = when {
                                            isRecordingVoice -> "Recording Voice Note... ${30 - voiceSeconds}s left"
                                            recordedVoiceData != null -> "Voice Note Ready (${voiceSeconds.coerceAtLeast(1)}s)"
                                            else -> "Hold Microphone button below (up to 30s)"
                                        },
                                        color = Color.White,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (recordedVoiceData != null && !isRecordingVoice) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            OutlinedButton(
                                                onClick = {
                                                    if (isPlayingVoice) {
                                                        voiceManager.stopPlayback()
                                                        isPlayingVoice = false
                                                    } else {
                                                        isPlayingVoice = true
                                                        voiceManager.playDataUri(recordedVoiceData!!) { isPlayingVoice = false }
                                                    }
                                                }
                                            ) {
                                                Icon(if (isPlayingVoice) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = null, tint = Color.White)
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(if (isPlayingVoice) "Pause" else "Play", color = Color.White)
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    voiceManager.stopPlayback()
                                                    isPlayingVoice = false
                                                    recordedVoiceData = null
                                                    voiceSeconds = 0
                                                    if (currentMode == "voice") currentMode = "text"
                                                }
                                            ) {
                                                Icon(Icons.Default.Delete, contentDescription = null, tint = Color(0xFFFCA5A5))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Remove", color = Color(0xFFFCA5A5))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    else -> { // "text" & Music-Only Canvas
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            OutlinedTextField(
                                value = captionText,
                                onValueChange = { if (it.length <= 700) captionText = it },
                                placeholder = {
                                    Text(
                                        text = if (attachedMusic != null) "Add text or send music-only story..." else "Type a story...",
                                        color = Color.White.copy(alpha = 0.55f),
                                        style = MaterialTheme.typography.headlineSmall
                                    )
                                },
                                textStyle = MaterialTheme.typography.headlineMedium.copy(
                                    color = Color.White,
                                    fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
                                    fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal,
                                    fontFamily = when (fontStyle) {
                                        "serif" -> FontFamily.Serif
                                        "cursive" -> FontFamily.Cursive
                                        "mono" -> FontFamily.Monospace
                                        else -> FontFamily.Default
                                    },
                                    textAlign = when (textAlign) {
                                        "left" -> TextAlign.Start
                                        "right" -> TextAlign.End
                                        else -> TextAlign.Center
                                    }
                                ),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color.Transparent,
                                    unfocusedBorderColor = Color.Transparent
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                // Freehand Drawing Canvas Overlay
                val drawModifier = if (isDrawingMode) {
                    Modifier
                        .fillMaxSize()
                        .pointerInput(drawColor) {
                            detectDragGestures(
                                onDragStart = { start ->
                                    currentStrokePoints = listOf(start)
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    currentStrokePoints = currentStrokePoints + change.position
                                },
                                onDragEnd = {
                                    if (currentStrokePoints.isNotEmpty()) {
                                        drawStrokes.add(DrawStroke(currentStrokePoints, drawColor))
                                    }
                                    currentStrokePoints = emptyList()
                                },
                                onDragCancel = {
                                    currentStrokePoints = emptyList()
                                }
                            )
                        }
                } else {
                    Modifier.fillMaxSize()
                }
                if (drawStrokes.isNotEmpty() || currentStrokePoints.isNotEmpty() || isDrawingMode) {
                    Canvas(modifier = drawModifier) {
                        fun drawPathFor(pts: List<Offset>, col: Color) {
                            if (pts.size < 2) return
                            val path = Path().apply {
                                moveTo(pts.first().x, pts.first().y)
                                pts.drop(1).forEach { lineTo(it.x, it.y) }
                            }
                            drawPath(
                                path = path,
                                color = col,
                                style = Stroke(width = 10f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                        }
                        drawStrokes.forEach { s -> drawPathFor(s.points, s.color) }
                        drawPathFor(currentStrokePoints, drawColor)
                    }
                }

                // Interactive Draggable & Resizable Music Sticker Overlay
                val curMusic = attachedMusic
                if (curMusic != null) {
                    StoryMusicStickerCard(
                        attachment = curMusic,
                        interactive = true,
                        onUpdateTransform = { nx, ny, nScale ->
                            attachedMusic = curMusic.copy(offsetX = nx, offsetY = ny, scale = nScale)
                        },
                        onTapSticker = { showMusicPicker = true },
                        onRemove = { attachedMusic = null },
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                // Zoomable & Draggable Photo Sticker Overlay (Works on Word, Photo, Video, GIF, Audio)
                val stickerPic = attachedPhotoStickerData
                if (!stickerPic.isNullOrBlank()) {
                    ZoomablePhotoStickerOverlay(
                        stickerDataUri = stickerPic,
                        transform = photoStickerTransform,
                        editable = true,
                        onUpdateTransform = { nx, ny, nScale ->
                            photoStickerTransform = StoryPhotoStickerTransform(nx, ny, nScale)
                        },
                        onRemove = { attachedPhotoStickerData = null },
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                // Zoomable & Draggable Emoji Overlays
                emojiStickers.forEach { emojiItem ->
                    ZoomableEmojiStickerOverlay(
                        sticker = emojiItem,
                        editable = true,
                        selected = selectedEmojiId == emojiItem.id,
                        onSelect = { selectedEmojiId = emojiItem.id },
                        onUpdateTransform = { nx, ny, nScale ->
                            val idx = emojiStickers.indexOfFirst { it.id == emojiItem.id }
                            if (idx >= 0) {
                                emojiStickers[idx] = emojiStickers[idx].copy(
                                    offsetX = nx,
                                    offsetY = ny,
                                    scale = nScale
                                )
                            }
                        },
                        onRemove = {
                            emojiStickers.removeAll { it.id == emojiItem.id }
                            if (selectedEmojiId == emojiItem.id) selectedEmojiId = null
                        },
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                // Overlays: Tagged Contacts
                Column(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 48.dp, start = 16.dp, end = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (taggedNames.isNotEmpty()) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            taggedNames.forEach { name ->
                                Surface(
                                    color = palette.primaryBlue.copy(alpha = 0.8f),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text("@$name", color = Color.White, style = MaterialTheme.typography.labelSmall)
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(12.dp).clickable { taggedNames.remove(name) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Top Toolbar: Close, Crop, Stickers, Photo Sticker, Font (T), Draw, Palette, Music (♪), Camera/Gallery, Share
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .background(Color.Black.copy(alpha = 0.55f))
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Cancel", tint = Color.White)
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    if (currentMode == "photo" && mediaKind != "video") {
                        IconButton(onClick = { isCroppedFit = !isCroppedFit }) {
                            Icon(Icons.Default.Crop, contentDescription = "Crop", tint = if (isCroppedFit) palette.accent else Color.White)
                        }
                    }
                    IconButton(onClick = { showStickerTray = !showStickerTray }) {
                        Icon(
                            Icons.Default.EmojiEmotions,
                            contentDescription = "Zoomable Emoji & Stickers",
                            tint = if (showStickerTray || emojiStickers.isNotEmpty()) Color(0xFF25D366) else Color.White
                        )
                    }
                    IconButton(
                        onClick = {
                            photoStickerPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.testTag("attach_photo_sticker_button")
                    ) {
                        Icon(
                            Icons.Default.PhotoLibrary,
                            contentDescription = "Attach Picture as Sticker",
                            tint = if (!attachedPhotoStickerData.isNullOrBlank()) Color(0xFF25D366) else Color.White
                        )
                    }
                    // (T) Font switcher & Bold
                    IconButton(onClick = {
                        fontStyle = when (fontStyle) {
                            "sans" -> "serif"
                            "serif" -> "cursive"
                            "cursive" -> "mono"
                            else -> "sans"
                        }
                    }) {
                        Icon(Icons.Default.TextFields, contentDescription = "Change Font", tint = Color.White)
                    }
                    if (currentMode == "text") {
                        // Color Palette cycler
                        IconButton(onClick = {
                            val idx = bgPalette.indexOf(bgColor)
                            bgColor = bgPalette[(idx + 1) % bgPalette.size]
                        }) {
                            Icon(Icons.Default.Palette, contentDescription = "Background Color", tint = Color.White)
                        }
                    }
                    if (currentMode == "photo") {
                        IconButton(onClick = { isDrawingMode = !isDrawingMode }) {
                            Icon(Icons.Default.Brush, contentDescription = "Draw", tint = if (isDrawingMode) palette.accent else Color.White)
                        }
                        if (drawStrokes.isNotEmpty()) {
                            IconButton(onClick = { drawStrokes.removeAt(drawStrokes.lastIndex) }) {
                                Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo Draw", tint = Color.White)
                            }
                        }
                    }
                    // Music Note (♪) icon at top of BOTH Pen & Camera composers
                    IconButton(
                        onClick = {
                            if (musicForbiddenReason != null) {
                                Toast.makeText(context, musicForbiddenReason, Toast.LENGTH_SHORT).show()
                            } else {
                                showMusicPicker = true
                            }
                        },
                        modifier = Modifier.testTag("story_music_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.MusicNote,
                            contentDescription = "Add Music",
                            tint = when {
                                musicForbiddenReason != null -> Color.White.copy(alpha = 0.35f)
                                attachedMusic != null -> Color(0xFF25D366)
                                else -> Color.White
                            }
                        )
                    }
                    IconButton(onClick = { showCameraGalleryInside = true }) {
                        Icon(Icons.Default.CameraAlt, contentDescription = "Camera or Gallery", tint = Color.White)
                    }
                    IconButton(onClick = {
                        val musicSummary = attachedMusic?.let { " ♪ ${it.track.title} - ${it.track.artist}" }.orEmpty()
                        val shareBody = (captionText.ifBlank { "Check out my KCHAT story!" }) + musicSummary
                        val sendIntent = Intent().apply {
                            action = Intent.ACTION_SEND
                            putExtra(Intent.EXTRA_TEXT, shareBody)
                            type = "text/plain"
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Share to Facebook Story"))
                    }) {
                        Icon(Icons.Default.Share, contentDescription = "Share to Facebook Story", tint = Color.White)
                    }
                }
            }

            // Color Palette Selector when in Text mode (solid colored canvas)
            if (currentMode == "text" && recordedVoiceData == null) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = 62.dp)
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    bgPalette.forEach { col ->
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(col))
                                .border(2.dp, if (bgColor == col) Color.White else Color.Transparent, CircleShape)
                                .clickable { bgColor = col }
                        )
                    }
                }
            } else if (isDrawingMode && currentMode == "photo") {
                val drawPalette = listOf(Color(0xFF25D366), Color(0xFF00B4D8), Color(0xFFFACC15), Color(0xFFEF4444), Color.White)
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = 62.dp)
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    drawPalette.forEach { col ->
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(col)
                                .border(2.dp, if (drawColor == col) Color.Black else Color.Transparent, CircleShape)
                                .clickable { drawColor = col }
                        )
                    }
                    Surface(
                        onClick = { isDrawingMode = false },
                        color = Color.Black.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Done", color = Color.White, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                    }
                }
            }

            // Stickers & Zoomable Emoji + Photo Sticker Tray Pop-up
            if (showStickerTray) {
                val stickers = listOf("❤️", "🔥", "😂", "🎉", "✨", "💯", "😎", "🥳", "💙", "🙏", "⭐", "🚀")
                Surface(
                    color = Color.Black.copy(alpha = 0.88f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = 66.dp)
                        .padding(horizontal = 16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                onClick = {
                                    photoStickerPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                color = Color(0xFF008069),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    Text("Pic Sticker", color = Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                }
                            }
                            stickers.forEach { s ->
                                Text(
                                    text = s,
                                    style = MaterialTheme.typography.titleLarge,
                                    modifier = Modifier.clickable {
                                        val count = emojiStickers.size
                                        val newId = "em_${System.currentTimeMillis()}_$count"
                                        val offsetStep = (count % 4 - 1.5f) * 0.08f
                                        emojiStickers.add(
                                            StoryEmojiSticker(
                                                id = newId,
                                                emoji = s,
                                                offsetX = offsetStep,
                                                offsetY = -0.10f + (count % 3) * 0.06f,
                                                scale = 1.25f
                                            )
                                        )
                                        selectedEmojiId = newId
                                        showStickerTray = false
                                    }
                                )
                            }
                        }
                        Text(
                            text = "Pinch or drag any emoji or picture sticker to resize & move",
                            color = Color.White.copy(alpha = 0.72f),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }

            // Bottom Area: Caption / Voice Hold-to-Record Bar, Pill Privacy Selector & Green Send Button
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(Color.Black.copy(alpha = 0.72f))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color(0xFF1E293B).copy(alpha = 0.90f))
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { showMentionDialog = true }) {
                        Icon(Icons.Default.AlternateEmail, contentDescription = "Mention", tint = palette.accent, modifier = Modifier.size(20.dp))
                    }
                    OutlinedTextField(
                        value = captionText,
                        onValueChange = { captionText = it },
                        placeholder = {
                            Text(
                                text = if (currentMode == "text" && attachedMusic == null) "Add caption or hold mic (30s)..." else "Add a caption...",
                                color = Color.White.copy(alpha = 0.6f)
                            )
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    // Hold Microphone to record voice note (up to 30 sec) in Pen/Text composer
                    if (currentMode != "photo") {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(if (isRecordingVoice) Color(0xFFEF4444) else Color(0xFF008069))
                                .pointerInput(Unit) {
                                    detectTapGestures(
                                        onPress = {
                                            val hasMic = ContextCompat.checkSelfPermission(
                                                context,
                                                Manifest.permission.RECORD_AUDIO
                                            ) == PackageManager.PERMISSION_GRANTED
                                            if (!hasMic) {
                                                recordAudioLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                                return@detectTapGestures
                                            }
                                            val downTime = System.currentTimeMillis()
                                            attachedMusic = null // Music cannot be added to voice notes
                                            if (voiceManager.startRecording()) {
                                                isRecordingVoice = true
                                                tryAwaitRelease()
                                                val elapsed = System.currentTimeMillis() - downTime
                                                if (isRecordingVoice) {
                                                    isRecordingVoice = false
                                                    if (elapsed >= 350L) {
                                                        recordedVoiceData = voiceManager.stopRecording(cancel = false)
                                                    } else {
                                                        voiceManager.stopRecording(cancel = true)
                                                        scope.launch {
                                                            Toast.makeText(
                                                                context,
                                                                "Hold the Microphone button to record (up to 30s)",
                                                                Toast.LENGTH_SHORT
                                                            ).show()
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    )
                                }
                                .testTag("hold_voice_story_mic"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isRecordingVoice) Icons.Default.Stop else Icons.Default.Mic,
                                contentDescription = "Hold to record voice story up to 30s",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                // Bottom row: Pill-shaped Privacy Selector (Left) + Circular Green Send Button (Right)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val audienceLabel = when (selectedAudience) {
                        "except" -> "My contacts except..."
                        "only_with" -> "Only share with..."
                        else -> "Stories (Contacts)"
                    }
                    Surface(
                        onClick = { showAudienceDialog = true },
                        shape = RoundedCornerShape(20.dp),
                        color = Color(0xFF1E293B).copy(alpha = 0.9f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.Lock, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Text(audienceLabel, color = Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    // Circular Green Send Button
                    IconButton(
                        enabled = canSendStory,
                        onClick = {
                            val finalMode = when {
                                recordedVoiceData != null -> "voice"
                                currentMode == "photo" && mediaData != null -> "photo"
                                else -> "text"
                            }
                            val primaryMedia = when (finalMode) {
                                "photo" -> mediaData
                                "voice" -> recordedVoiceData
                                else -> null
                            }
                            val mediaToPublish = StoryMediaHelper.packMediaWithSticker(
                                primaryMedia = primaryMedia,
                                stickerPhotoData = attachedPhotoStickerData
                            )
                            val encodedCaptionOrText = StoryAttachmentCodec.encode(
                                cleanText = captionText.trim(),
                                mediaKind = if (finalMode == "photo") mediaKind else "photo",
                                music = if (finalMode == "voice" || mediaKind == "gif") null else attachedMusic,
                                emojis = emojiStickers.toList(),
                                photoSticker = if (!attachedPhotoStickerData.isNullOrBlank()) photoStickerTransform else null
                            )
                            onPublishStatus(
                                finalMode,
                                mediaToPublish,
                                encodedCaptionOrText,
                                bgColor,
                                fontStyle,
                                textAlign,
                                bold,
                                italic,
                                selectedAudience,
                                true,
                                taggedNames.toList()
                            )
                        },
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(if (canSendStory) Color(0xFF25D366) else Color(0xFF334155))
                            .testTag("publish_story_send_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send Story", tint = Color.White, modifier = Modifier.size(24.dp))
                    }
                }
            }
        }
    }

    // Mention Dialog (Up to 5 contacts)
    if (showMentionDialog) {
        val friends = listOf("Joyce", "David", "Sarah", "Samuel", "Family Group", "School Friends")
        AlertDialog(
            onDismissRequest = { showMentionDialog = false },
            title = { Text("Mention Contacts (Max 5)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    friends.forEach { friend ->
                        val isTagged = taggedNames.contains(friend)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (isTagged) taggedNames.remove(friend)
                                    else if (taggedNames.size < 5) taggedNames.add(friend)
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(friend, color = palette.text, fontWeight = FontWeight.Medium)
                            Text(if (isTagged) "Added" else "Add", color = if (isTagged) palette.onlineGreen else palette.accent)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showMentionDialog = false }) { Text("Done") } }
        )
    }

    // Audience Privacy Picker Dialog
    if (showAudienceDialog) {
        AlertDialog(
            onDismissRequest = { showAudienceDialog = false },
            title = { Text("Story Privacy") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "all_contacts" to "My contacts",
                        "except" to "My contacts except...",
                        "only_with" to "Only share with..."
                    ).forEach { (code, label) ->
                        FilterChip(
                            selected = selectedAudience == code,
                            onClick = {
                                selectedAudience = code
                                showAudienceDialog = false
                            },
                            label = { Text(label) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showAudienceDialog = false }) { Text("Close") } }
        )
    }
}

// Viewer & Analytics View Dialog
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StoryViewerDialog(
    story: StoryItem,
    currentUserId: String,
    replies: List<StoryReply>,
    allStories: List<StoryItem> = emptyList(),
    publicProfiles: List<PublicProfile> = emptyList(),
    myReadReceiptsEnabled: Boolean = true,
    storyExpiryHours: Long = 24L,
    statusArchiveEnabled: Boolean = false,
    resolveFirstViewMillis: (StoryItem, String) -> Long? = { s, uid -> s.viewerTimestamps[uid] },
    onDismiss: () -> Unit,
    onMarkViewed: (StoryItem) -> Unit = {},
    onToggleLike: (StoryItem) -> Unit,
    onSendReply: (StoryItem, String) -> Unit,
    onForwardStory: (StoryItem, PublicProfile) -> Unit = { _, _ -> },
    onDeleteStory: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val palette = LocalKchatPalette.current
    var replyText by remember { mutableStateOf("") }

    // Sequence of slides for the author
    val authorSequence = remember(allStories, story.authorId) {
        val list = allStories.filter { it.authorId == story.authorId }
        if (list.isNotEmpty()) list else listOf(story)
    }
    var currentSlideIndex by remember(story.id) {
        mutableIntStateOf(authorSequence.indexOfFirst { it.id == story.id }.coerceAtLeast(0))
    }
    val currentStory = authorSequence.getOrElse(currentSlideIndex) { story }
    val liked = currentStory.likedBy.contains(currentUserId)
    val isMyStory = currentStory.authorId == currentUserId

    var showAnalyticsSheet by remember { mutableStateOf(false) }
    var confirmDeleteDialog by remember { mutableStateOf(false) }
    var showViewerMenu by remember { mutableStateOf(false) }
    var forwardTargetStory by remember { mutableStateOf<StoryItem?>(null) }

    LaunchedEffect(currentStory.id) {
        onMarkViewed(currentStory)
    }

    // Parse Music, Media Kind, Clean Caption, Zoomable Emojis & Photo Sticker Transform
    val storyMeta = remember(currentStory.id, currentStory.text, currentStory.caption) {
        StoryAttachmentCodec.parse(currentStory.text, currentStory.caption)
    }
    val (primaryMediaData, stickerPhotoData) = remember(currentStory.id, currentStory.mediaData) {
        StoryMediaHelper.splitMediaAndSticker(currentStory.mediaData)
    }

    // Auto-slide progression & hold-to-pause state
    var slideProgress by remember(currentStory.id) { mutableStateOf(0f) }
    var isPaused by remember(currentStory.id) { mutableStateOf(false) }
    var contentAreaSize by remember { mutableStateOf(IntSize.Zero) }
    val slideDurationMs = remember(currentStory.id, storyMeta.mediaKind) {
        when {
            currentStory.storyType == "voice" -> 12_000L
            currentStory.storyType == "image" && storyMeta.mediaKind == "video" -> 12_000L
            else -> 6_000L
        }
    }

    LaunchedEffect(
        currentStory.id,
        isPaused,
        showAnalyticsSheet,
        confirmDeleteDialog,
        showViewerMenu,
        forwardTargetStory,
        replyText
    ) {
        val tickMs = 50L
        while (slideProgress < 1f) {
            delay(tickMs)
            val pausedByModal = isPaused ||
                showAnalyticsSheet ||
                confirmDeleteDialog ||
                showViewerMenu ||
                forwardTargetStory != null ||
                replyText.isNotEmpty()
            if (!pausedByModal) {
                slideProgress = (slideProgress + tickMs.toFloat() / slideDurationMs.toFloat()).coerceAtMost(1f)
            }
        }
        if (currentSlideIndex < authorSequence.size - 1) {
            currentSlideIndex++
        } else {
            onDismiss()
        }
    }

    // Voice playback support for Audio stories
    val viewerVoiceManager = remember(context) { VoiceNoteManager(context) }
    var isPlayingVoice by remember(currentStory.id) { mutableStateOf(false) }
    DisposableEffect(currentStory.id) {
        if (currentStory.storyType == "voice" && !primaryMediaData.isNullOrBlank()) {
            isPlayingVoice = true
            viewerVoiceManager.playDataUri(primaryMediaData) {
                isPlayingVoice = false
            }
        } else {
            viewerVoiceManager.stopPlayback()
            isPlayingVoice = false
        }
        onDispose {
            viewerVoiceManager.stopPlayback()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(if (currentStory.storyType == "image") Color.Black else Color(currentStory.backgroundColor))
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(16.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Segmented Thin Progress Bars across top indicating auto-sliding progress
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    authorSequence.forEachIndexed { idx, _ ->
                        val progress = when {
                            idx < currentSlideIndex -> 1f
                            idx == currentSlideIndex -> slideProgress
                            else -> 0f
                        }
                        LinearProgressIndicator(
                            progress = { progress },
                            color = palette.accent,
                            trackColor = Color.White.copy(alpha = 0.25f),
                            modifier = Modifier
                                .weight(1f)
                                .height(3.dp)
                                .clip(RoundedCornerShape(2.dp))
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Top Header: Back arrow, Profile photo, "My status" (or contact name), Exact time posted, Three-dot menu
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("story_viewer_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = Color.White
                            )
                        }
                        KchatAvatar(
                            name = if (isMyStory) "My status" else currentStory.authorName,
                            photoData = currentStory.authorPhotoData,
                            size = 40.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isMyStory) "My status" else currentStory.authorName,
                                color = Color.White,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = formatExactStoryTime(currentStory.createdAt),
                                color = Color.White.copy(alpha = 0.78f),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (isPaused) {
                            Surface(
                                color = Color.Black.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = "Paused",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Box {
                            IconButton(
                                onClick = { showViewerMenu = true },
                                modifier = Modifier.testTag("story_viewer_more_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MoreVert,
                                    contentDescription = "Story menu",
                                    tint = Color.White
                                )
                            }
                            DropdownMenu(
                                expanded = showViewerMenu,
                                onDismissRequest = { showViewerMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Forward") },
                                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.Forward, contentDescription = null) },
                                    onClick = {
                                        showViewerMenu = false
                                        forwardTargetStory = currentStory
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Share") },
                                    leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) },
                                    onClick = {
                                        showViewerMenu = false
                                        shareStoryExternally(context, currentStory)
                                    }
                                )
                                if (isMyStory) {
                                    DropdownMenuItem(
                                        text = { Text("Delete", color = palette.danger) },
                                        leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = palette.danger) },
                                        onClick = {
                                            showViewerMenu = false
                                            confirmDeleteDialog = true
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                val viewerAudioEngine = remember { StoryMusicAudioEngine() }
                DisposableEffect(currentStory.id) {
                    val m = storyMeta.music
                    if (m != null) {
                        viewerAudioEngine.play(m.track, m.startSec, m.clipDurationSec)
                    } else {
                        viewerAudioEngine.stop()
                    }
                    onDispose { viewerAudioEngine.stop() }
                }

                // Interactive Content Area (Hold to pause; Tap Left = previous slide, Tap Right = next slide)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .onSizeChanged { contentAreaSize = it },
                    contentAlignment = Alignment.Center
                ) {
                    if (currentStory.storyType == "image") {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            when (storyMeta.mediaKind) {
                                "video" -> {
                                    if (!primaryMediaData.isNullOrBlank()) {
                                        StoryVideoPlayer(
                                            uriString = primaryMediaData,
                                            muted = storyMeta.music != null,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(420.dp)
                                        )
                                    }
                                }
                                "gif" -> {
                                    if (!primaryMediaData.isNullOrBlank()) {
                                        StoryGifView(
                                            mediaData = primaryMediaData,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(420.dp)
                                        )
                                    }
                                }
                                else -> {
                                    val bmp = remember(primaryMediaData) { decodeDataUriBitmap(primaryMediaData) }
                                    if (bmp != null) {
                                        Image(
                                            bitmap = bmp.asImageBitmap(),
                                            contentDescription = "Story photo",
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(420.dp)
                                        )
                                    }
                                }
                            }
                            if (storyMeta.cleanText.isNotBlank()) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(storyMeta.cleanText, color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    } else if (currentStory.storyType == "voice") {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Default.RecordVoiceOver, contentDescription = null, tint = palette.accent, modifier = Modifier.size(64.dp))
                            Text("Voice story", color = Color.White, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                            if (!primaryMediaData.isNullOrBlank()) {
                                OutlinedButton(
                                    onClick = {
                                        if (isPlayingVoice) {
                                            viewerVoiceManager.stopPlayback()
                                            isPlayingVoice = false
                                        } else {
                                            isPlayingVoice = true
                                            viewerVoiceManager.playDataUri(primaryMediaData) { isPlayingVoice = false }
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (isPlayingVoice) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = if (isPlayingVoice) "Pause voice" else "Play voice",
                                        tint = Color.White
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (isPlayingVoice) "Playing Audio..." else "Play Audio", color = Color.White)
                                }
                            }
                            if (storyMeta.cleanText.isNotBlank()) {
                                Text(storyMeta.cleanText, color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    } else {
                        val align = when (currentStory.textAlign) {
                            "left" -> TextAlign.Start
                            "right" -> TextAlign.End
                            else -> TextAlign.Center
                        }
                        val family = when (currentStory.fontStyle) {
                            "serif" -> FontFamily.Serif
                            "cursive" -> FontFamily.Cursive
                            "mono" -> FontFamily.Monospace
                            else -> MaterialTheme.typography.headlineMedium.fontFamily
                        }
                        if (storyMeta.cleanText.isNotBlank()) {
                            Text(
                                text = storyMeta.cleanText,
                                color = Color.White,
                                textAlign = align,
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFamily = family,
                                    fontWeight = if (currentStory.bold) FontWeight.Bold else FontWeight.Normal,
                                    fontStyle = if (currentStory.italic) FontStyle.Italic else FontStyle.Normal
                                ),
                                modifier = Modifier.padding(20.dp)
                            )
                        }
                    }

                    // Full-area Gesture Layer behind zoomable stickers: Hold to Pause + Tap Left/Right
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(currentStory.id, currentSlideIndex, authorSequence.size) {
                                detectTapGestures(
                                    onPress = {
                                        isPaused = true
                                        try {
                                            tryAwaitRelease()
                                        } finally {
                                            isPaused = false
                                        }
                                    },
                                    onTap = { offset ->
                                        val widthPx = contentAreaSize.width.takeIf { it > 0 } ?: size.width
                                        val goPrev = offset.x < widthPx * 0.35f
                                        if (goPrev) {
                                            if (currentSlideIndex > 0) {
                                                currentSlideIndex--
                                            } else {
                                                slideProgress = 0f
                                            }
                                        } else {
                                            if (currentSlideIndex < authorSequence.size - 1) {
                                                currentSlideIndex++
                                            } else {
                                                onDismiss()
                                            }
                                        }
                                    }
                                )
                            }
                    )

                    // Render Music Sticker if attached (pinch-to-zoom supported)
                    if (storyMeta.music != null) {
                        StoryMusicStickerCard(
                            attachment = storyMeta.music,
                            interactive = false,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }

                    // Render Zoomable Photo Sticker (works on Word, Photo, Video, GIF, Audio)
                    if (!stickerPhotoData.isNullOrBlank()) {
                        ZoomablePhotoStickerOverlay(
                            stickerDataUri = stickerPhotoData,
                            transform = storyMeta.photoSticker ?: StoryPhotoStickerTransform(),
                            editable = false,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }

                    // Render Zoomable Emojis (pinch-to-zoom supported in viewer)
                    storyMeta.emojis.forEach { em ->
                        ZoomableEmojiStickerOverlay(
                            sticker = em,
                            editable = false,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                }

                val profilesByUid = remember(publicProfiles) { publicProfiles.associateBy { it.userId } }
                val visibleViewers = remember(currentStory, currentUserId, myReadReceiptsEnabled, profilesByUid) {
                    StoryViewerPrivacyRules.visibleStoryViewers(
                        story = currentStory,
                        myUserId = currentUserId,
                        myReadReceiptsOn = myReadReceiptsEnabled,
                        profilesByUid = profilesByUid,
                        fallbackTimestampProvider = { _, viewerUid -> resolveFirstViewMillis(currentStory, viewerUid) }
                    )
                }

                // Bottom Bar: Eye + View Count (Own Story) OR Quick Reactions + Like Heart + Reply Bar (Contact's Story)
                if (isMyStory) {
                    // Swiping up or tapping the eye opens the "Viewed by" drawer
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                            .pointerInput(currentStory.id) {
                                detectVerticalDragGestures { _, dragAmount ->
                                    if (dragAmount < -18f) {
                                        showAnalyticsSheet = true
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            onClick = { showAnalyticsSheet = true },
                            color = Color.Black.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier.testTag("story_viewer_eye_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.Visibility, contentDescription = "Viewers", tint = Color.White, modifier = Modifier.size(22.dp))
                                Text(
                                    text = "${visibleViewers.size}",
                                    color = Color.White,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                } else {
                    // Quick Reactions Row
                    val reactionEmojis = listOf("❤️", "😂", "😮", "😢", "👏", "🔥")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        reactionEmojis.forEach { em ->
                            Text(
                                text = em,
                                style = MaterialTheme.typography.headlineMedium,
                                modifier = Modifier
                                    .clickable { onSendReply(currentStory, em) }
                                    .padding(4.dp)
                            )
                        }
                    }

                    // Reply bar + Heart icon
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(onClick = { onToggleLike(currentStory) }) {
                            Icon(
                                imageVector = if (liked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = "Like story",
                                tint = if (liked) Color(0xFF25D366) else Color.White
                            )
                        }
                        OutlinedTextField(
                            value = replyText,
                            onValueChange = { replyText = it },
                            placeholder = { Text("Reply...", color = Color.White.copy(alpha = 0.6f)) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                if (replyText.isNotBlank()) {
                                    onSendReply(currentStory, replyText)
                                    replyText = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366), contentColor = Color.White)
                        ) { Text("Send") }
                    }
                }
            }
        }
    }

    // "Viewed by" Drawer (Own story analytics with Forward & Delete icons)
    if (showAnalyticsSheet) {
        val profilesByUid = remember(publicProfiles) { publicProfiles.associateBy { it.userId } }
        val visibleViewers = remember(currentStory, currentUserId, myReadReceiptsEnabled, profilesByUid) {
            StoryViewerPrivacyRules.visibleStoryViewers(
                story = currentStory,
                myUserId = currentUserId,
                myReadReceiptsOn = myReadReceiptsEnabled,
                profilesByUid = profilesByUid,
                fallbackTimestampProvider = { _, viewerUid -> resolveFirstViewMillis(currentStory, viewerUid) }
            )
        }

        ModalBottomSheet(
            onDismissRequest = { showAnalyticsSheet = false },
            sheetState = rememberModalBottomSheetState(),
            containerColor = palette.panel
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Visibility, contentDescription = null, tint = Color(0xFF25D366))
                        Text(
                            text = "Viewed by ${visibleViewers.size}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = palette.text
                        )
                    }
                    Row {
                        IconButton(
                            onClick = { forwardTargetStory = currentStory },
                            modifier = Modifier.testTag("viewed_by_forward_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Forward, contentDescription = "Forward Story", tint = palette.accent)
                        }
                        IconButton(
                            onClick = { confirmDeleteDialog = true },
                            modifier = Modifier.testTag("viewed_by_delete_button")
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete Story", tint = palette.danger)
                        }
                    }
                }

                HorizontalDivider(color = palette.border)

                if (!myReadReceiptsEnabled) {
                    Text(
                        text = "Read receipts are turned off. Turn on Read receipts in Settings > Privacy to see who viewed your story.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.muted,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else if (visibleViewers.isEmpty()) {
                    Text(
                        text = "No contact views yet. Viewer lists disappear after ${storyExpiryHours} hours${if (statusArchiveEnabled) " unless saved in Status Archive" else ""}.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.muted,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.height(220.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(visibleViewers, key = { it.profile.userId }) { viewer ->
                            val viewedTs = viewer.viewedAtMillis?.let { ms ->
                                com.google.firebase.Timestamp(java.util.Date(ms))
                            } ?: currentStory.createdAt
                            val exactTimeLabel = formatExactStoryTime(viewedTs)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                KchatAvatar(name = viewer.profile.username, photoData = viewer.profile.photoData, size = 42.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(viewer.profile.username, color = palette.text, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(exactTimeLabel, color = palette.muted, style = MaterialTheme.typography.labelSmall)
                                }
                                if (viewer.liked) {
                                    Icon(Icons.Default.Favorite, contentDescription = "Liked story", tint = Color(0xFF25D366), modifier = Modifier.size(18.dp))
                                } else {
                                    Icon(Icons.Default.Visibility, contentDescription = null, tint = palette.onlineGreen, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }

                Text(
                    text = "Only first-time views are counted · ${storyExpiryHours}h limit${if (statusArchiveEnabled) " · Status Archive On" else ""}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.muted,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }
        }
    }

    val forwardTarget = forwardTargetStory
    if (forwardTarget != null) {
        ForwardStoryPickerDialog(
            story = forwardTarget,
            publicProfiles = publicProfiles,
            currentUserId = currentUserId,
            onDismiss = { forwardTargetStory = null },
            onSelectPeer = { peer ->
                onForwardStory(forwardTarget, peer)
                forwardTargetStory = null
            }
        )
    }

    if (confirmDeleteDialog) {
        AlertDialog(
            onDismissRequest = { confirmDeleteDialog = false },
            title = { Text("Delete Story?") },
            text = { Text("This story will be deleted for everyone.") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDeleteDialog = false
                        showAnalyticsSheet = false
                        onDeleteStory(currentStory.id)
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.danger)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun TextStoryComposerDialog(
    initialAudience: String,
    onDismiss: () -> Unit,
    onPublish: (
        text: String,
        bgColor: Long,
        fontStyle: String,
        textAlign: String,
        bold: Boolean,
        italic: Boolean,
        audience: String,
        allowSharing: Boolean
    ) -> Unit
) {
    FullScreenStatusEditorDialog(
        initialMode = "text",
        initialMediaData = null,
        onDismiss = onDismiss,
        onPublishStatus = { _, _, text, bg, font, align, bold, italic, aud, share, _ ->
            onPublish(text, bg, font, align, bold, italic, aud, share)
        }
    )
}

@Composable
fun PhotoStoryComposerDialog(
    initialAudience: String,
    onDismiss: () -> Unit,
    onPublish: (mediaData: String, caption: String, audience: String, allowSharing: Boolean) -> Unit
) {
    val context = LocalContext.current
    var encodedPhoto by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            encodedPhoto = MediaCodecHelper.compressImageUriToDataUri(context, uri)
        }
    }

    LaunchedEffect(Unit) {
        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    if (encodedPhoto != null) {
        FullScreenStatusEditorDialog(
            initialMode = "photo",
            initialMediaData = encodedPhoto,
            onDismiss = onDismiss,
            onPublishStatus = { _, media, caption, _, _, _, _, _, aud, share, _ ->
                if (media != null) {
                    onPublish(media, caption, aud, share)
                }
            }
        )
    }
}

@Composable
fun MyStatusDialog(
    myStories: List<StoryItem>,
    publicProfiles: List<PublicProfile> = emptyList(),
    currentUserId: String = "",
    myReadReceiptsEnabled: Boolean = true,
    storyExpiryHours: Long = 24L,
    onDismiss: () -> Unit,
    onViewStory: (StoryItem) -> Unit,
    onForwardStory: (StoryItem, PublicProfile) -> Unit = { _, _ -> },
    onDeleteStory: (String) -> Unit
) {
    val context = LocalContext.current
    val palette = LocalKchatPalette.current
    var forwardTarget by remember { mutableStateOf<StoryItem?>(null) }
    val profilesByUid = remember(publicProfiles) { publicProfiles.associateBy { it.userId } }
    val activeStories = remember(myStories) {
        val now = System.currentTimeMillis()
        myStories.filter { item -> item.expiresAtMillis > now }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.panel,
        title = {
            Column {
                Text("My status", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = palette.text)
                Text("Active stories (${storyExpiryHours}h limit)", style = MaterialTheme.typography.labelSmall, color = palette.muted)
            }
        },
        text = {
            if (activeStories.isEmpty()) {
                Text("No active story updates right now.", color = palette.muted)
            } else {
                LazyColumn(modifier = Modifier.height(280.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(activeStories, key = { it.id }) { s ->
                        var itemMenuExpanded by remember(s.id) { mutableStateOf(false) }
                        val parsed = StoryAttachmentCodec.parse(s.text, s.caption)
                        val title = parsed.cleanText.ifBlank {
                            parsed.music?.let { "♪ ${it.track.title} - ${it.track.artist}" }
                                ?: when (s.storyType) {
                                    "voice" -> "Voice story"
                                    "image" -> if (parsed.mediaKind == "video") "Video story" else "Photo story"
                                    else -> "Story update"
                                }
                        }
                        val visibleViewers = StoryViewerPrivacyRules.visibleStoryViewers(
                            story = s,
                            myUserId = currentUserId,
                            myReadReceiptsOn = myReadReceiptsEnabled,
                            profilesByUid = profilesByUid
                        )
                        val hasLikes = visibleViewers.any { it.liked } || (myReadReceiptsEnabled && s.likedBy.isNotEmpty())
                        val likesCount = if (myReadReceiptsEnabled) s.likedBy.size else 0
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.panel2)
                                .clickable { onViewStory(s) }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .border(2.dp, Color(0xFF25D366), CircleShape)
                                    .padding(2.dp)
                            ) {
                                StoryThumbnailBadge(story = s, size = 44.dp)
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(title, color = palette.text, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "${visibleViewers.size} views",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.accent,
                                        fontWeight = FontWeight.Medium
                                    )
                                    if (hasLikes) {
                                        Icon(
                                            imageVector = Icons.Default.Favorite,
                                            contentDescription = "Liked",
                                            tint = Color(0xFF25D366),
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "$likesCount",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFF25D366),
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        text = "· ${formatRelativeStoryTime(s.createdAt)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.muted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Box {
                                IconButton(
                                    onClick = { itemMenuExpanded = true },
                                    modifier = Modifier.testTag("story_item_more_${s.id}")
                                ) {
                                    Icon(Icons.Default.MoreVert, contentDescription = "Story item actions", tint = palette.text)
                                }
                                DropdownMenu(
                                    expanded = itemMenuExpanded,
                                    onDismissRequest = { itemMenuExpanded = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Forward") },
                                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.Forward, contentDescription = null) },
                                        onClick = {
                                            itemMenuExpanded = false
                                            forwardTarget = s
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Share") },
                                        leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) },
                                        onClick = {
                                            itemMenuExpanded = false
                                            shareStoryExternally(context, s)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Delete", color = palette.danger) },
                                        leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = palette.danger) },
                                        onClick = {
                                            itemMenuExpanded = false
                                            onDeleteStory(s.id)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )

    val pendingForward = forwardTarget
    if (pendingForward != null) {
        ForwardStoryPickerDialog(
            story = pendingForward,
            publicProfiles = publicProfiles,
            currentUserId = currentUserId,
            onDismiss = { forwardTarget = null },
            onSelectPeer = { peer ->
                onForwardStory(pendingForward, peer)
                forwardTarget = null
            }
        )
    }
}

@Composable
fun StatusPrivacyDialog(
    selectedAudience: String,
    selectedExpiryHours: Long = 24L,
    statusArchiveEnabled: Boolean = false,
    archivedStoriesCount: Int = 0,
    onSelect: (String) -> Unit,
    onSelectExpiryHours: (Long) -> Unit = {},
    onToggleStatusArchive: (Boolean) -> Unit = {},
    onOpenStatusArchive: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val palette = LocalKchatPalette.current
    val options = listOf(
        "all_contacts" to "My Contacts",
        "except" to "My Contacts Except...",
        "only_with" to "Only Share With...",
        "everyone" to "Everyone on KCHAT"
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.panel,
        title = { Text("Story Privacy & Expiry", color = palette.text) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Who can see my stories", style = MaterialTheme.typography.labelLarge, color = palette.accent, fontWeight = FontWeight.Bold)
                options.forEach { (key, label) ->
                    FilterChip(
                        selected = selectedAudience == key,
                        onClick = { onSelect(key) },
                        label = { Text(label) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                HorizontalDivider(color = palette.border)
                Text("Story expiry limit", style = MaterialTheme.typography.labelLarge, color = palette.accent, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StoryViewerPrivacyRules.allowedExpiryHours.forEach { hrs ->
                        FilterChip(
                            selected = selectedExpiryHours == hrs,
                            onClick = { onSelectExpiryHours(hrs) },
                            label = { Text("${hrs}h") },
                            modifier = Modifier.testTag("story_expiry_chip_${hrs}h")
                        )
                    }
                }
                Text(
                    text = "Viewer lists disappear after ${selectedExpiryHours} hours unless Status Archive is enabled.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.muted
                )

                HorizontalDivider(color = palette.border)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text("Status Archive", style = MaterialTheme.typography.titleSmall, color = palette.text, fontWeight = FontWeight.Bold)
                        Text(
                            text = "Keep expired stories and their viewer lists saved locally",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.muted
                        )
                    }
                    Switch(
                        checked = statusArchiveEnabled,
                        onCheckedChange = onToggleStatusArchive,
                        modifier = Modifier.testTag("story_privacy_archive_switch")
                    )
                }
                if (statusArchiveEnabled) {
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onOpenStatusArchive()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("View Status Archive ($archivedStoriesCount)")
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } }
    )
}

@Composable
fun StatusArchiveDialog(
    archivedStories: List<StoryItem>,
    statusArchiveEnabled: Boolean,
    publicProfiles: List<PublicProfile>,
    currentUserId: String,
    myReadReceiptsEnabled: Boolean,
    onToggleStatusArchive: (Boolean) -> Unit,
    onViewStory: (StoryItem) -> Unit,
    onDeleteStory: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalKchatPalette.current
    val profilesByUid = remember(publicProfiles) { publicProfiles.associateBy { it.userId } }
    val nowMs = System.currentTimeMillis()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.panel,
        title = {
            Column {
                Text("Status Archive", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = palette.text)
                Text(
                    text = if (statusArchiveEnabled) "Saved stories & viewer lists after expiry" else "Turn on Status Archive to keep viewer lists after expiry",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.muted
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.panel2)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Enable Status Archive", color = palette.text, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Switch(
                        checked = statusArchiveEnabled,
                        onCheckedChange = onToggleStatusArchive,
                        modifier = Modifier.testTag("status_archive_dialog_switch")
                    )
                }
                if (!statusArchiveEnabled) {
                    Text(
                        text = "Stories and viewer lists disappear once their 6h, 12h, or 24h limit ends.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.muted
                    )
                } else if (archivedStories.isEmpty()) {
                    Text(
                        text = "No archived stories yet. Your stories will appear here automatically.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.muted
                    )
                } else {
                    LazyColumn(modifier = Modifier.height(260.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(archivedStories, key = { it.id }) { s ->
                            val parsed = StoryAttachmentCodec.parse(s.text, s.caption)
                            val title = parsed.cleanText.ifBlank {
                                parsed.music?.let { "♪ ${it.track.title} - ${it.track.artist}" }
                                    ?: when (s.storyType) {
                                        "voice" -> "Voice story"
                                        "image" -> if (parsed.mediaKind == "video") "Video story" else "Photo story"
                                        else -> "Story update"
                                    }
                            }
                            val expired = s.expiresAtMillis <= nowMs
                            val viewers = StoryViewerPrivacyRules.visibleStoryViewers(
                                story = s,
                                myUserId = currentUserId,
                                myReadReceiptsOn = myReadReceiptsEnabled,
                                profilesByUid = profilesByUid
                            )
                            val likesCount = if (myReadReceiptsEnabled) s.likedBy.size else 0
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.panel2)
                                    .clickable { onViewStory(s) }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                StoryThumbnailBadge(story = s, size = 44.dp)
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(title, color = palette.text, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text("${viewers.size} views", style = MaterialTheme.typography.labelSmall, color = palette.accent)
                                        if (likesCount > 0) {
                                            Icon(Icons.Default.Favorite, contentDescription = "Liked", tint = Color(0xFF25D366), modifier = Modifier.size(13.dp))
                                            Text("$likesCount", style = MaterialTheme.typography.labelSmall, color = Color(0xFF25D366), fontWeight = FontWeight.Bold)
                                        }
                                        Text(
                                            text = if (expired) "· Expired" else "· Active",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (expired) palette.muted else Color(0xFF25D366)
                                        )
                                    }
                                    Text(formatExactStoryTime(s.createdAt), style = MaterialTheme.typography.labelSmall, color = palette.muted)
                                }
                                IconButton(onClick = { onDeleteStory(s.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete archived story", tint = palette.danger)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
fun CreateChannelDialog(
    onDismiss: () -> Unit,
    onCreate: (String, String) -> Unit
) {
    val palette = LocalKchatPalette.current
    var name by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Public Channel") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Channel Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("Description") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.trim().length >= 2) {
                        onCreate(name, desc)
                        onDismiss()
                    }
                },
                enabled = name.trim().length >= 2,
                colors = ButtonDefaults.buttonColors(containerColor = palette.primaryBlue, contentColor = Color.White)
            ) { Text("Launch") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun CallOverlayDialog(
    call: CallRecord,
    currentUserId: String,
    elapsedSeconds: Long,
    onEndCall: () -> Unit
) {
    val palette = LocalKchatPalette.current
    var muted by remember { mutableStateOf(false) }
    var speaker by remember { mutableStateOf(false) }
    val peerName = if (call.callerId == currentUserId) call.calleeName else call.callerName

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF070B14))
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (call.callType == "video") "KCHAT Video Call" else "KCHAT Voice Call",
                    color = palette.accent,
                    style = MaterialTheme.typography.labelLarge
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(peerName, color = Color.White, style = MaterialTheme.typography.headlineMedium)
                Spacer(modifier = Modifier.height(6.dp))
                val mm = elapsedSeconds / 60
                val ss = elapsedSeconds % 60
                Text(
                    text = if (call.status == "ringing") "Ringing..." else String.format("%02d:%02d", mm, ss),
                    color = palette.muted,
                    style = MaterialTheme.typography.titleMedium
                )
            }

            KchatAvatar(name = peerName, photoData = null, size = 128.dp)

            Row(
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { muted = !muted },
                    modifier = Modifier.size(56.dp).clip(CircleShape).background(if (muted) palette.primaryBlue else Color(0xFF131E33))
                ) {
                    Icon(
                        imageVector = if (muted) Icons.Default.MicOff else Icons.Default.Mic,
                        contentDescription = "Mute microphone",
                        tint = Color.White
                    )
                }
                IconButton(
                    onClick = onEndCall,
                    modifier = Modifier.size(68.dp).clip(CircleShape).background(palette.danger).testTag("end_call_button")
                ) {
                    Icon(Icons.Default.CallEnd, contentDescription = "End Call", tint = Color.White)
                }
                IconButton(
                    onClick = { speaker = !speaker },
                    modifier = Modifier.size(56.dp).clip(CircleShape).background(if (speaker) palette.primaryBlue else Color(0xFF131E33))
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = "Toggle speaker",
                        tint = Color.White
                    )
                }
            }
        }
    }
}

@Composable
fun GroupVoiceChatOverlayDialog(
    group: ChatGroup,
    currentUserId: String,
    elapsedSeconds: Long,
    onLeaveVoiceChat: () -> Unit
) {
    val palette = LocalKchatPalette.current
    var muted by remember { mutableStateOf(false) }
    var speaker by remember { mutableStateOf(true) }
    val activeParticipants = group.voiceChatParticipantUids

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF070B14))
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = palette.primaryBlue.copy(alpha = 0.25f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.RecordVoiceOver, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                        Text("KCHAT GROUP VOICE CHAT", color = Color(0xFF93C5FD), style = MaterialTheme.typography.labelLarge)
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(group.name, color = Color.White, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${group.memberUids.size} members · ${activeParticipants.size} active in voice room",
                    color = Color(0xFF93C5FD),
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(6.dp))
                val mm = elapsedSeconds / 60
                val ss = elapsedSeconds % 60
                Text(
                    text = String.format("%02d:%02d", mm, ss),
                    color = Color.White.copy(alpha = 0.8f),
                    style = MaterialTheme.typography.titleMedium
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier
                        .size(132.dp)
                        .clip(CircleShape)
                        .background(palette.primaryBlue.copy(alpha = 0.22f))
                        .border(3.dp, palette.primaryBlue, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Groups,
                        contentDescription = "Group Voice Chat",
                        tint = palette.accent,
                        modifier = Modifier.size(64.dp)
                    )
                }
                if (group.voiceChatStartedBy.isNotBlank()) {
                    Text(
                        text = "Started by ${group.voiceChatStartedBy}",
                        color = Color.White.copy(alpha = 0.75f),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { muted = !muted },
                    modifier = Modifier.size(56.dp).clip(CircleShape).background(if (muted) palette.primaryBlue else Color(0xFF131E33))
                ) {
                    Icon(
                        imageVector = if (muted) Icons.Default.MicOff else Icons.Default.Mic,
                        contentDescription = "Mute microphone",
                        tint = Color.White
                    )
                }
                IconButton(
                    onClick = onLeaveVoiceChat,
                    modifier = Modifier.size(68.dp).clip(CircleShape).background(palette.danger).testTag("leave_group_voice_button")
                ) {
                    Icon(Icons.Default.CallEnd, contentDescription = "Leave Voice Chat", tint = Color.White)
                }
                IconButton(
                    onClick = { speaker = !speaker },
                    modifier = Modifier.size(56.dp).clip(CircleShape).background(if (speaker) palette.primaryBlue else Color(0xFF131E33))
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = "Toggle speaker",
                        tint = Color.White
                    )
                }
            }
        }
    }
}
