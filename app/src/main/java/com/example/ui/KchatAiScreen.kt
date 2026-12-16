package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.AiConversation
import com.example.data.AiMemory
import com.example.data.AiMessage
import com.example.data.UiState
import com.example.ui.theme.LocalKchatPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun KchatAiScreen(
    conversations: List<AiConversation>,
    activeConversationId: String?,
    messages: List<AiMessage>,
    streamingText: String,
    isBusy: Boolean,
    aiImageState: UiState<Bitmap>?,
    memories: List<AiMemory>,
    onBack: () -> Unit,
    onSendPrompt: (String) -> Unit,
    onGenerateImage: (String) -> Unit,
    onClearAiImage: () -> Unit,
    onSelectConversation: (String?) -> Unit,
    onNewChat: () -> Unit,
    onDeleteConversation: (String) -> Unit,
    onAddMemory: (String) -> Unit,
    onDeleteMemory: (String) -> Unit,
    onOpenUrl: (String) -> Unit = {},
    showFirebaseNotice: Boolean = false,
    generatedPhotoCount: Int = 0,
    maxGeneratedPhotos: Int = 3,
    allConversationMessages: Map<String, List<AiMessage>> = emptyMap(),
    onSendVoiceMessage: (String, Int) -> Unit = { _, _ -> },
    onSendImageMessage: (String, Bitmap, String) -> Unit = { _, _, _ -> },
    onShowToast: (String) -> Unit = {}
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val palette = LocalKchatPalette.current
    val scope = rememberCoroutineScope()
    val voiceManager = remember(context) { VoiceNoteManager(context) }
    DisposableEffect(voiceManager) {
        onDispose {
            voiceManager.stopRecording(cancel = true)
            voiceManager.stopPlayback()
        }
    }

    var prompt by remember { mutableStateOf("") }
    var showAiMemoryDialog by remember { mutableStateOf(false) }
    var aiMemoryInitialTab by remember { mutableIntStateOf(0) }
    var showImagePromptDialog by remember { mutableStateOf(false) }
    var imagePromptText by remember { mutableStateOf("Futuristic glowing cyberpunk city reflected in calm water") }
    var isRecording by remember { mutableStateOf(false) }
    var isRecordingPaused by remember { mutableStateOf(false) }
    var recordingSeconds by remember { mutableIntStateOf(0) }
    var playingVoiceId by remember { mutableStateOf<String?>(null) }
    var attachedImageDataUri by remember { mutableStateOf<String?>(null) }
    var attachedImageBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var showAttachMenu by remember { mutableStateOf(false) }
    var showDeviceAlbums by remember { mutableStateOf(false) }
    var showCameraCapture by remember { mutableStateOf(false) }

    val remainingPhotos = (maxGeneratedPhotos - generatedPhotoCount).coerceAtLeast(0)
    val listState = rememberLazyListState()

    LaunchedEffect(isRecording) {
        if (isRecording) {
            recordingSeconds = 0
            while (isRecording) {
                delay(1000L)
                if (isRecording && !isRecordingPaused) {
                    recordingSeconds++
                }
            }
        }
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val loaded = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.use { stream ->
                            BitmapFactory.decodeStream(stream)
                        }?.let { bmp ->
                            val dataUri = MediaCodecHelper.compressBitmapToDataUri(bmp, maxDim = 960, maxBytes = 280_000)
                            dataUri to bmp
                        }
                    }.getOrNull()
                }
                if (loaded != null) {
                    attachedImageDataUri = loaded.first
                    attachedImageBitmap = loaded.second
                } else {
                    onShowToast("Could not load selected picture")
                }
            }
        }
    }

    val audioPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            if (voiceManager.startRecording()) {
                isRecording = true
            } else {
                onShowToast("Microphone is currently unavailable")
            }
        } else {
            onShowToast("Microphone permission is needed to record voice messages")
        }
    }

    LaunchedEffect(messages.size, streamingText, aiImageState) {
        val total = messages.size + if (streamingText.isNotBlank()) 1 else 0
        if (total > 0) listState.animateScrollToItem(total - 1)
    }

    KchatTechAmbientBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.panel.copy(alpha = 0.80f))
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("ai_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = palette.text)
                }
                Image(
                    painter = painterResource(id = R.drawable.img_kchat_ai_robot),
                    contentDescription = "KCHAT AI Mascot",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .border(1.dp, palette.accent.copy(alpha = 0.5f), CircleShape)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "KCHAT AI",
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.text,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "$remainingPhotos/$maxGeneratedPhotos AI photos left · ${memories.size} memories",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = { showImagePromptDialog = true }, modifier = Modifier.testTag("ai_image_gen_button")) {
                    Icon(Icons.Default.Image, contentDescription = "Generate Image", tint = palette.accent)
                }
                IconButton(
                    onClick = {
                        aiMemoryInitialTab = 1
                        showAiMemoryDialog = true
                    },
                    modifier = Modifier.testTag("ai_memories_button")
                ) {
                    Icon(Icons.Default.Bookmark, contentDescription = "AI Memory", tint = palette.accent)
                }
                IconButton(
                    onClick = {
                        aiMemoryInitialTab = 0
                        showAiMemoryDialog = true
                    },
                    modifier = Modifier.testTag("ai_history_button")
                ) {
                    Icon(Icons.Default.History, contentDescription = "AI Memory History", tint = palette.text)
                }
                IconButton(onClick = onNewChat, modifier = Modifier.testTag("ai_new_chat_button")) {
                    Icon(Icons.Default.Add, contentDescription = "New AI Chat", tint = palette.text)
                }
            }

            HorizontalDivider(color = palette.border)

            if (messages.isEmpty() && streamingText.isBlank() && aiImageState == null) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(160.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        palette.primaryBlue.copy(alpha = 0.32f),
                                        palette.accent.copy(alpha = 0.12f),
                                        Color.Transparent
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_kchat_ai_robot),
                            contentDescription = "KCHAT AI Robot",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(128.dp)
                                .clip(CircleShape)
                                .border(2.dp, palette.accent.copy(alpha = 0.45f), CircleShape)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "Welcome to KCHAT AI",
                        style = MaterialTheme.typography.headlineSmall,
                        color = palette.text,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Chat, open camera, browse device albums, or share a photo for me to interpret.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.muted,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(22.dp))

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AiQuickPromptCard(
                                label = "Open Camera",
                                onClick = { showCameraCapture = true },
                                modifier = Modifier.weight(1f)
                            )
                            AiQuickPromptCard(
                                label = "Device Albums",
                                onClick = { showDeviceAlbums = true },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AiQuickPromptCard(
                                label = if (remainingPhotos > 0) "Generate photo ($remainingPhotos left)" else "Photo limit (3/3)",
                                onClick = { showImagePromptDialog = true },
                                modifier = Modifier.weight(1f)
                            )
                            AiQuickPromptCard(
                                label = "Open AI Memory",
                                onClick = {
                                    aiMemoryInitialTab = 0
                                    showAiMemoryDialog = true
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(messages, key = { it.id }) { msg ->
                        val isUser = msg.role == "user"
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart
                        ) {
                            Column(
                                modifier = Modifier
                                    .widthIn(max = 320.dp)
                                    .clip(
                                        RoundedCornerShape(
                                            topStart = 18.dp,
                                            topEnd = 18.dp,
                                            bottomStart = if (isUser) 18.dp else 4.dp,
                                            bottomEnd = if (isUser) 4.dp else 18.dp
                                        )
                                    )
                                    .background(if (isUser) palette.primaryBlue else palette.panel2)
                                    .border(
                                        1.dp,
                                        if (isUser) palette.primaryBlue else palette.border,
                                        RoundedCornerShape(18.dp)
                                    )
                                    .padding(12.dp)
                            ) {
                                if (!isUser) {
                                    Text(
                                        text = "KCHAT AI",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.accent,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                }

                                if (isUser) {
                                    if (msg.mediaType == "image" && !msg.mediaData.isNullOrBlank()) {
                                        val bmp = remember(msg.mediaData) { decodeDataUriBitmap(msg.mediaData) }
                                        if (bmp != null) {
                                            Image(
                                                bitmap = bmp.asImageBitmap(),
                                                contentDescription = "Sent picture",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(170.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                            )
                                            Spacer(modifier = Modifier.height(6.dp))
                                        }
                                    }
                                    if (msg.mediaType == "voice" && !msg.mediaData.isNullOrBlank()) {
                                        val playing = playingVoiceId == msg.id
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier
                                                .widthIn(min = 185.dp, max = 250.dp)
                                                .clickable {
                                                    if (playing) {
                                                        voiceManager.stopPlayback()
                                                        playingVoiceId = null
                                                    } else {
                                                        playingVoiceId = msg.id
                                                        voiceManager.playDataUri(msg.mediaData) {
                                                            playingVoiceId = null
                                                        }
                                                    }
                                                }
                                                .padding(vertical = 2.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(CircleShape)
                                                    .background(Color.White.copy(alpha = 0.22f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = if (playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                                                    contentDescription = "Play recorded voice message",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                            VoiceWaveformBars(
                                                tint = Color.White.copy(alpha = 0.48f),
                                                activeTint = Color.White,
                                                isPlaying = playing,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                    }
                                    if (msg.content.isNotBlank()) {
                                        Text(
                                            text = msg.content,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = Color.White
                                        )
                                    }
                                } else {
                                    KchatMarkdownText(
                                        markdown = msg.content,
                                        textColor = palette.text,
                                        style = MaterialTheme.typography.bodyLarge,
                                        onOpenUrl = onOpenUrl,
                                        modifier = Modifier.testTag("ai_markdown_message")
                                    )
                                }
                            }
                        }
                    }

                    if (streamingText.isNotBlank() || isBusy) {
                        item {
                            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                                Column(
                                    modifier = Modifier
                                        .widthIn(max = 320.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(palette.panel2)
                                        .border(1.dp, palette.accent.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                                        .padding(12.dp)
                                ) {
                                    Text(
                                        text = "KCHAT AI",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.accent,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    if (streamingText.isBlank()) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            strokeWidth = 2.dp,
                                            color = palette.accent
                                        )
                                    } else {
                                        KchatMarkdownText(
                                            markdown = streamingText,
                                            textColor = palette.text,
                                            style = MaterialTheme.typography.bodyLarge,
                                            onOpenUrl = onOpenUrl,
                                            modifier = Modifier.testTag("ai_markdown_streaming")
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (aiImageState != null) {
                        item {
                            Surface(
                                color = palette.panel2,
                                shape = RoundedCornerShape(18.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, palette.primaryBlue.copy(alpha = 0.55f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "KCHAT AI Photo Studio ($generatedPhotoCount/$maxGeneratedPhotos)",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = palette.accent,
                                            fontWeight = FontWeight.Bold
                                        )
                                        IconButton(onClick = onClearAiImage, modifier = Modifier.size(28.dp)) {
                                            Icon(Icons.Default.Close, contentDescription = "Dismiss image", tint = palette.muted, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    when (aiImageState) {
                                        is UiState.Loading -> Box(
                                            modifier = Modifier.fillMaxWidth().height(160.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                CircularProgressIndicator(color = palette.accent)
                                                Spacer(modifier = Modifier.height(8.dp))
                                                Text("Creating photo...", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                                            }
                                        }
                                        is UiState.Success -> {
                                            Image(
                                                bitmap = aiImageState.data.asImageBitmap(),
                                                contentDescription = "Generated AI photo",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(220.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                            )
                                            OutlinedButton(
                                                onClick = { showImagePromptDialog = true },
                                                enabled = remainingPhotos > 0,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    text = if (remainingPhotos > 0) "Generate Another ($remainingPhotos left)" else "3-Photo Limit Reached",
                                                    color = if (remainingPhotos > 0) palette.accent else palette.muted
                                                )
                                            }
                                        }
                                        is UiState.Error -> {
                                            Text(
                                                text = aiImageState.message,
                                                color = palette.danger,
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                            if (remainingPhotos > 0) {
                                                OutlinedButton(onClick = { showImagePromptDialog = true }) {
                                                    Text("Try Again", color = palette.accent)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (isRecording) {
                Surface(
                    color = palette.danger.copy(alpha = 0.16f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(if (isRecordingPaused) palette.accent else palette.danger)
                        )
                        Text(
                            text = "0:${recordingSeconds.toString().padStart(2, '0')}",
                            color = palette.danger,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        VoiceWaveformBars(
                            tint = palette.danger.copy(alpha = 0.4f),
                            activeTint = palette.danger,
                            isPlaying = !isRecordingPaused,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                if (isRecordingPaused) {
                                    voiceManager.resumeRecording()
                                    isRecordingPaused = false
                                } else {
                                    voiceManager.pauseRecording()
                                    isRecordingPaused = true
                                }
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = if (isRecordingPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                                contentDescription = if (isRecordingPaused) "Resume recording" else "Pause recording",
                                tint = palette.accent
                            )
                        }
                        IconButton(
                            onClick = {
                                val dur = recordingSeconds.coerceAtLeast(1)
                                isRecording = false
                                isRecordingPaused = false
                                val audioData = voiceManager.stopRecording(cancel = false, durationSec = dur)
                                if (audioData != null) {
                                    onSendVoiceMessage(audioData, dur)
                                } else {
                                    onShowToast("Could not send voice message")
                                }
                            },
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(palette.primaryBlue)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send recording", tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                        TextButton(
                            onClick = {
                                isRecording = false
                                isRecordingPaused = false
                                voiceManager.stopRecording(cancel = true)
                            }
                        ) {
                            Text("Cancel", color = palette.muted)
                        }
                    }
                }
            }

            val previewBmp = attachedImageBitmap
            if (previewBmp != null && attachedImageDataUri != null) {
                Surface(
                    color = palette.panel2,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Image(
                            bitmap = previewBmp.asImageBitmap(),
                            contentDescription = "Attached picture preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                        Text(
                            text = "Picture ready to interpret — add a question or tap Send",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.text,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                attachedImageDataUri = null
                                attachedImageBitmap = null
                            },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Remove picture", tint = palette.muted, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.panel.copy(alpha = 0.84f))
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box {
                    IconButton(
                        onClick = { showAttachMenu = true },
                        modifier = Modifier.testTag("ai_attach_menu_button")
                    ) {
                        Icon(Icons.Default.AddPhotoAlternate, contentDescription = "Attach photo or camera", tint = palette.accent, modifier = Modifier.size(24.dp))
                    }
                    DropdownMenu(
                        expanded = showAttachMenu,
                        onDismissRequest = { showAttachMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Open Camera (Front / Back)") },
                            leadingIcon = { Icon(Icons.Default.CameraAlt, contentDescription = null, tint = palette.accent) },
                            onClick = {
                                showAttachMenu = false
                                showCameraCapture = true
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Device Albums & Photos") },
                            leadingIcon = { Icon(Icons.Default.Image, contentDescription = null, tint = palette.accent) },
                            onClick = {
                                showAttachMenu = false
                                showDeviceAlbums = true
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Gallery Picker") },
                            leadingIcon = { Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, tint = palette.accent) },
                            onClick = {
                                showAttachMenu = false
                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                        )
                    }
                }

                OutlinedTextField(
                    value = prompt,
                    onValueChange = { prompt = it },
                    placeholder = {
                        Text(
                            if (attachedImageBitmap != null) "Ask about this picture..." else "Ask me anything...",
                            color = palette.muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    enabled = !isRecording,
                    trailingIcon = {
                        IconButton(onClick = { showImagePromptDialog = true }) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = "Generate AI Photo", tint = palette.accent, modifier = Modifier.size(20.dp))
                        }
                    },
                    maxLines = 4,
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.primaryBlue,
                        unfocusedBorderColor = palette.border,
                        focusedContainerColor = palette.panel2,
                        unfocusedContainerColor = palette.panel2,
                        focusedTextColor = palette.text,
                        unfocusedTextColor = palette.text
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_prompt_input")
                )

                IconButton(
                    onClick = {
                        if (isRecording) {
                            val dur = recordingSeconds.coerceAtLeast(1)
                            isRecording = false
                            isRecordingPaused = false
                            val audioData = voiceManager.stopRecording(cancel = false, durationSec = dur)
                            if (audioData != null) {
                                onSendVoiceMessage(audioData, dur)
                            } else {
                                onShowToast("Could not send voice message")
                            }
                        } else {
                            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                if (voiceManager.startRecording()) {
                                    isRecording = true
                                    isRecordingPaused = false
                                } else {
                                    onShowToast("Could not start audio recording")
                                }
                            } else {
                                audioPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                    },
                    enabled = !isBusy,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (isRecording) palette.danger else palette.panel2)
                        .border(1.dp, if (isRecording) palette.danger else palette.accent.copy(alpha = 0.5f), CircleShape)
                        .testTag("ai_mic_button")
                ) {
                    Icon(
                        imageVector = if (isRecording) Icons.Default.Stop else Icons.Default.Mic,
                        contentDescription = if (isRecording) "Stop and send voice message" else "Record voice message",
                        tint = if (isRecording) Color.White else palette.accent
                    )
                }

                IconButton(
                    onClick = {
                        if (isRecording) {
                            val dur = recordingSeconds.coerceAtLeast(1)
                            isRecording = false
                            isRecordingPaused = false
                            val audioData = voiceManager.stopRecording(cancel = false, durationSec = dur)
                            if (audioData != null) {
                                onSendVoiceMessage(audioData, dur)
                            } else {
                                onShowToast("Could not send voice message")
                            }
                        } else {
                            val imgUri = attachedImageDataUri
                            val imgBmp = attachedImageBitmap
                            val p = prompt.trim()
                            if (imgUri != null && imgBmp != null && !isBusy) {
                                attachedImageDataUri = null
                                attachedImageBitmap = null
                                prompt = ""
                                onSendImageMessage(imgUri, imgBmp, p)
                            } else if (p.isNotEmpty() && !isBusy) {
                                prompt = ""
                                onSendPrompt(p)
                            }
                        }
                    },
                    enabled = !isBusy && (isRecording || prompt.isNotBlank() || attachedImageBitmap != null),
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(palette.primaryBlue)
                        .testTag("ai_send_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send prompt", tint = Color.White)
                }
            }
        }
    }

    if (showCameraCapture) {
        InlineCameraCaptureDialog(
            onDismiss = { showCameraCapture = false },
            onCaptured = { bmp ->
                showCameraCapture = false
                scope.launch {
                    val encoded = withContext(Dispatchers.IO) {
                        MediaCodecHelper.compressBitmapToDataUri(bmp, maxDim = 960, maxBytes = 280_000)
                    }
                    attachedImageDataUri = encoded
                    attachedImageBitmap = bmp
                }
            }
        )
    }

    if (showDeviceAlbums) {
        DeviceAlbumGalleryDialog(
            onDismiss = { showDeviceAlbums = false },
            onSelectImage = { uri, bmp ->
                showDeviceAlbums = false
                scope.launch {
                    val encoded = withContext(Dispatchers.IO) {
                        MediaCodecHelper.compressBitmapToDataUri(bmp, maxDim = 960, maxBytes = 280_000)
                    }
                    attachedImageDataUri = encoded
                    attachedImageBitmap = bmp
                }
            }
        )
    }

    if (showImagePromptDialog) {
        AlertDialog(
            onDismissRequest = { showImagePromptDialog = false },
            title = { Text("Generate Photo with KCHAT AI") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        color = if (remainingPhotos > 0) palette.primaryBlue.copy(alpha = 0.14f) else palette.danger.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (remainingPhotos > 0) {
                                "$remainingPhotos of $maxGeneratedPhotos generated photos remaining for your account."
                            } else {
                                "Photo generation limit reached ($generatedPhotoCount/$maxGeneratedPhotos used). You can still attach pictures from your gallery for KCHAT AI to interpret."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (remainingPhotos > 0) palette.accent else palette.danger,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    OutlinedTextField(
                        value = imagePromptText,
                        onValueChange = { imagePromptText = it },
                        label = { Text("Photo description") },
                        enabled = remainingPhotos > 0,
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val p = imagePromptText.trim()
                        if (p.isNotEmpty() && remainingPhotos > 0) {
                            showImagePromptDialog = false
                            onGenerateImage(p)
                        }
                    },
                    enabled = remainingPhotos > 0 && imagePromptText.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primaryBlue, contentColor = Color.White)
                ) {
                    Text(if (remainingPhotos > 0) "Generate ($remainingPhotos left)" else "Limit Reached")
                }
            },
            dismissButton = {
                TextButton(onClick = { showImagePromptDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showAiMemoryDialog) {
        var selectedMemoryTab by remember(aiMemoryInitialTab) { mutableIntStateOf(aiMemoryInitialTab) }
        var newMem by remember { mutableStateOf("") }
        var expandedConvoId by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showAiMemoryDialog = false },
            title = { Text("KCHAT AI Memory") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    TabRow(
                        selectedTabIndex = selectedMemoryTab,
                        containerColor = palette.panel2,
                        contentColor = palette.accent
                    ) {
                        Tab(
                            selected = selectedMemoryTab == 0,
                            onClick = { selectedMemoryTab = 0 },
                            text = { Text("Previous Chats (${conversations.size})") }
                        )
                        Tab(
                            selected = selectedMemoryTab == 1,
                            onClick = { selectedMemoryTab = 1 },
                            text = { Text("Saved Facts (${memories.size})") }
                        )
                    }

                    if (selectedMemoryTab == 0) {
                        if (conversations.isEmpty()) {
                            Text(
                                "No previous conversations saved yet. Past chats stay hidden until you open AI Memory.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.muted
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier.height(260.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(conversations, key = { it.id }) { convo ->
                                    val convoMsgs = allConversationMessages[convo.id].orEmpty()
                                    val isExpanded = expandedConvoId == convo.id
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                if (convo.id == activeConversationId) palette.primaryBlue.copy(alpha = 0.20f)
                                                else palette.panel2
                                            )
                                            .clickable {
                                                expandedConvoId = if (isExpanded) null else convo.id
                                            }
                                            .padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = convo.title,
                                                    color = palette.text,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (convoMsgs.isNotEmpty()) {
                                                    Text(
                                                        text = "${convoMsgs.size} messages · Tap to ${if (isExpanded) "hide" else "preview"}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = palette.muted
                                                    )
                                                }
                                            }
                                            TextButton(onClick = {
                                                onSelectConversation(convo.id)
                                                showAiMemoryDialog = false
                                            }) {
                                                Text("Open", color = palette.accent)
                                            }
                                            IconButton(
                                                onClick = { onDeleteConversation(convo.id) },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(Icons.Default.Delete, contentDescription = "Delete conversation", tint = palette.danger, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                        if (isExpanded && convoMsgs.isNotEmpty()) {
                                            HorizontalDivider(color = palette.border)
                                            convoMsgs.takeLast(6).forEach { m ->
                                                val who = if (m.role == "user") "You" else "KCHAT AI"
                                                Text(
                                                    text = "$who: ${m.content}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = if (m.role == "user") palette.accent else palette.text,
                                                    maxLines = 3,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        Text(
                            "Facts you save here personalize future KCHAT AI replies.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.muted
                        )
                        OutlinedTextField(
                            value = newMem,
                            onValueChange = { newMem = it },
                            placeholder = { Text("e.g. I prefer concise bullet points") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                if (newMem.isNotBlank()) {
                                    onAddMemory(newMem)
                                    newMem = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = palette.primaryBlue, contentColor = Color.White),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Save Memory") }

                        LazyColumn(
                            modifier = Modifier.height(170.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(memories, key = { it.id }) { mem ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(palette.panel2)
                                        .padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(mem.memory, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                    IconButton(onClick = { onDeleteMemory(mem.id) }, modifier = Modifier.size(28.dp)) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete memory", tint = palette.danger, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAiMemoryDialog = false }) { Text("Done") }
            }
        )
    }
}

@Composable
private fun AiQuickPromptCard(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalKchatPalette.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = palette.panel.copy(alpha = 0.78f),
        border = androidx.compose.foundation.BorderStroke(1.dp, palette.accent.copy(alpha = 0.35f)),
        modifier = modifier.height(54.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.AutoAwesome,
                contentDescription = null,
                tint = Color(0xFFFACC15),
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = palette.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
