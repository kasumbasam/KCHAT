package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.ChatGroup
import com.example.data.ContactEntry
import com.example.data.GroupMessage
import com.example.data.PrivateChat
import com.example.data.PrivateMessage
import com.example.data.PublicProfile
import com.example.data.UserAccount
import com.example.ui.theme.ChatFontSize
import com.example.ui.theme.KchatBubbleThemes
import com.example.ui.theme.LocalKchatPalette
import com.example.util.AppPreferencesStore
import com.example.util.NetworkAdapterState
import com.example.util.NotificationAudioAndVibeHelper
import kotlinx.coroutines.delay

private data class UnifiedMessage(
    val id: String,
    val senderId: String,
    val senderName: String,
    val text: String,
    val messageType: String,
    val mediaData: String?,
    val mediaName: String?,
    val replyToText: String?,
    val replyToSender: String?,
    val status: String,
    val pinned: Boolean,
    val starred: Boolean,
    val edited: Boolean,
    val revoked: Boolean,
    val timeLabel: String,
    val rawPrivate: PrivateMessage? = null,
    val rawGroup: GroupMessage? = null
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChatDetailPane(
    currentUserId: String,
    target: ChatTarget,
    userAccount: UserAccount?,
    peerProfile: PublicProfile?,
    contactEntry: ContactEntry?,
    privateChat: PrivateChat?,
    privateMessages: List<PrivateMessage>,
    group: ChatGroup?,
    groupMessages: List<GroupMessage>,
    inlineAiNotes: List<InlineAiNote>,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onSendPrivate: (String, String, String?, String?, PrivateMessage?) -> Unit,
    onSendGroup: (String, String, String?, String?, GroupMessage?) -> Unit,
    onEditMessage: (String, String) -> Unit,
    onRevokeMessage: (String) -> Unit,
    onHideForMe: (String) -> Unit,
    onTogglePin: (UnifiedMessageWrapper) -> Unit,
    onToggleStar: (UnifiedMessageWrapper) -> Unit,
    onClearChat: () -> Unit,
    onStartCall: (PublicProfile, String) -> Unit,
    onAddContact: (PublicProfile) -> Unit,
    onBlockContact: (PublicProfile) -> Unit,
    onOpenInfo: () -> Unit,
    onOpenThemeModal: () -> Unit,
    onOpenMessageSearch: () -> Unit,
    onClearInlineAi: () -> Unit,
    onShowToast: (String) -> Unit,
    pendingOutboxCount: Int = 0,
    enterToSend: Boolean = false,
    networkState: NetworkAdapterState = NetworkAdapterState(),
    adaptiveMediaEnabled: Boolean = true,
    onStartGroupVoiceChat: (ChatGroup) -> Unit = {},
    onOpenUrl: (String) -> Unit = {},
    defaultChatTheme: String = "default",
    defaultChatWallpaper: String = "",
    defaultCustomWallpaperData: String? = null,
    chatFontSize: ChatFontSize = ChatFontSize.MEDIUM,
    voiceTranscriptsEnabled: Boolean = true,
    isArchived: Boolean = false,
    voiceTranscripts: Map<String, String> = emptyMap(),
    onRequestVoiceTranscript: (String, String) -> Unit = { _, _ -> },
    onSavePhotoMessage: (String, String) -> Unit = { _, _ -> },
    onToggleArchiveChat: (PublicProfile, Boolean) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    if (showBackButton) {
        BackHandler(onBack = onBack)
    }

    val context = LocalContext.current
    val palette = LocalKchatPalette.current
    val voiceManager = remember(context) { VoiceNoteManager(context) }
    DisposableEffect(voiceManager) {
        onDispose {
            voiceManager.stopPlayback()
            voiceManager.stopRecording(cancel = true)
        }
    }

    val appPrefs = remember(context) { AppPreferencesStore(context.applicationContext) }
    var offlineSecondsUsed by remember { mutableStateOf(appPrefs.getOfflineChatSecondsToday()) }
    val offlineRemainingSec = (7200 - offlineSecondsUsed).coerceAtLeast(0)

    LaunchedEffect(!networkState.isConnected) {
        if (!networkState.isConnected) {
            while (!networkState.isConnected && appPrefs.hasOfflinePassTimeRemaining()) {
                delay(15_000L)
                appPrefs.addOfflineChatSeconds(15)
                offlineSecondsUsed = appPrefs.getOfflineChatSecondsToday()
            }
        }
    }

    val isGroup = target is ChatTarget.Group
    val title = if (isGroup) group?.name ?: "Group" else peerProfile?.username ?: "Chat"
    val subtitle = if (isGroup) {
        "${group?.memberUids?.size ?: 0} members"
    } else if (peerProfile?.onlineStatus == true) {
        "Online"
    } else {
        peerProfile?.lastSeenLabel ?: "Offline"
    }

    val rawChatTheme = if (isGroup) group?.theme else contactEntry?.theme
    val effectiveThemeKey = rawChatTheme?.takeIf { it.isNotBlank() && it != "default" } ?: defaultChatTheme
    val bubbleTheme = KchatBubbleThemes.resolve(
        key = effectiveThemeKey,
        isLightMode = palette.isLight
    )
    val rawWallpaper = if (isGroup) group?.wallpaper else contactEntry?.wallpaper
    val wallpaperKey = rawWallpaper?.takeIf { it.isNotBlank() } ?: defaultChatWallpaper
    val customWallpaperData = if (isGroup) null else (contactEntry?.customWallpaperData ?: defaultCustomWallpaperData)

    val unifiedList = remember(target, privateMessages, groupMessages) {
        if (isGroup) {
            groupMessages.map { m ->
                UnifiedMessage(
                    id = m.id,
                    senderId = m.senderId,
                    senderName = m.senderName,
                    text = m.text,
                    messageType = m.messageType,
                    mediaData = m.mediaData,
                    mediaName = m.mediaName,
                    replyToText = m.replyToText,
                    replyToSender = m.replyToSender,
                    status = "read",
                    pinned = m.pinned,
                    starred = m.starred,
                    edited = m.edited,
                    revoked = m.revoked,
                    timeLabel = formatShortTime(m.createdAt),
                    rawGroup = m
                )
            }
        } else {
            privateMessages.map { m ->
                UnifiedMessage(
                    id = m.id,
                    senderId = m.senderId,
                    senderName = m.senderName,
                    text = m.text,
                    messageType = m.messageType,
                    mediaData = m.mediaData,
                    mediaName = m.mediaName,
                    replyToText = m.replyToText,
                    replyToSender = m.replyToSender,
                    status = m.status,
                    pinned = m.pinned,
                    starred = m.starred,
                    edited = m.edited,
                    revoked = m.revoked,
                    timeLabel = formatShortTime(m.createdAt),
                    rawPrivate = m
                )
            }
        }
    }

    var composerText by remember(target) { mutableStateOf("") }
    var replyingTo by remember(target) { mutableStateOf<UnifiedMessage?>(null) }
    var editingMsg by remember(target) { mutableStateOf<UnifiedMessage?>(null) }
    var actionTargetMsg by remember { mutableStateOf<UnifiedMessage?>(null) }
    var showMenu by remember { mutableStateOf(false) }
    var showAttachMenu by remember { mutableStateOf(false) }
    var showEmojiTray by remember { mutableStateOf(false) }
    var isRecording by remember { mutableStateOf(false) }
    var isRecordingPaused by remember { mutableStateOf(false) }
    var recordingSeconds by remember { mutableIntStateOf(0) }
    var playingVoiceId by remember { mutableStateOf<String?>(null) }
    var dismissedSafetyBanner by remember(target) { mutableStateOf(false) }
    var showGroupVoiceModal by remember { mutableStateOf(false) }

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

    val listState = rememberLazyListState()
    LaunchedEffect(unifiedList.size) {
        if (unifiedList.isNotEmpty()) {
            listState.animateScrollToItem(unifiedList.lastIndex)
        }
    }

    fun dispatchSend(text: String, type: String = "text", mediaData: String? = null, mediaName: String? = null) {
        val editing = editingMsg
        if (editing != null && type == "text") {
            if (text.isNotBlank()) onEditMessage(editing.id, text.trim())
            editingMsg = null
            composerText = ""
            return
        }
        val reply = replyingTo
        if (isGroup) {
            onSendGroup(text, type, mediaData, mediaName, reply?.rawGroup)
        } else {
            onSendPrivate(text, type, mediaData, mediaName, reply?.rawPrivate)
        }
        if (appPrefs.conversationTonesEnabled) {
            NotificationAudioAndVibeHelper.playConversationTone(outgoing = true)
        }
        if (!mediaData.isNullOrBlank()) {
            appPrefs.addNetworkBytes("media_sent", (mediaData.length * 3L / 4L).coerceAtLeast(1024L))
        } else {
            appPrefs.addNetworkBytes("msgs_sent", (text.length.toLong() * 2L).coerceAtLeast(64L))
        }
        appPrefs.addNetworkCount("msgs_sent_count", 1L)
        replyingTo = null
        composerText = ""
    }

    val isHd = appPrefs.mediaUploadQuality == "hd"
    val targetMaxDim = if (isHd) 1920 else if (adaptiveMediaEnabled) networkState.recommendedImageMaxDim else 720
    val targetMaxBytes = if (isHd) 900_000 else if (adaptiveMediaEnabled) networkState.recommendedImageMaxBytes else 280_000

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val encoded = MediaCodecHelper.compressImageUriToDataUri(
                context = context,
                uri = uri,
                maxBytes = targetMaxBytes,
                maxDim = targetMaxDim
            )
            if (encoded != null) {
                dispatchSend(composerText.trim(), "image", encoded, "photo.jpg")
            } else {
                onShowToast("Could not load selected photo")
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bmp ->
        if (bmp != null) {
            val encoded = MediaCodecHelper.compressBitmapToDataUri(
                bitmap = bmp,
                maxDim = targetMaxDim,
                maxBytes = targetMaxBytes
            )
            dispatchSend(composerText.trim(), "image", encoded, "camera.jpg")
        }
    }

    val docLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val res = MediaCodecHelper.readDocumentToDataUri(context, uri)
            if (res == null) {
                onShowToast("Could not read file")
            } else if (res.second == "SIZE_EXCEEDED") {
                onShowToast("File must be under 300 KB for chat sharing")
            } else {
                dispatchSend("Document: ${res.first}", "document", res.second, res.first)
            }
        }
    }

    val audioPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            if (voiceManager.startRecording()) isRecording = true
            else onShowToast("Microphone unavailable")
        } else {
            onShowToast("Microphone permission denied")
        }
    }

    val cameraPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            cameraLauncher.launch(null)
        } else {
            onShowToast("Camera permission denied")
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bg)
            .imePadding()
    ) {
        // Chat Top Bar matching screenshot 2
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.panel.copy(alpha = 0.92f))
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (showBackButton) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("chat_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = palette.text)
                }
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onOpenInfo)
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KchatAvatar(
                    name = title,
                    photoData = peerProfile?.photoData,
                    size = 42.dp,
                    showOnlineDot = !isGroup,
                    isOnline = peerProfile?.onlineStatus == true,
                    isGroup = isGroup
                )
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (!isGroup && peerProfile?.onlineStatus == true) palette.onlineGreen else palette.muted,
                        maxLines = 1
                    )
                }
            }
            if (!isGroup && peerProfile != null) {
                IconButton(
                    onClick = { onStartCall(peerProfile, "audio") },
                    modifier = Modifier.testTag("audio_call_button")
                ) {
                    Icon(Icons.Default.Call, contentDescription = "Voice Call", tint = palette.accent)
                }
                IconButton(
                    onClick = { onStartCall(peerProfile, "video") },
                    modifier = Modifier.testTag("video_call_button")
                ) {
                    Icon(Icons.Default.Videocam, contentDescription = "Video Call", tint = palette.accent)
                }
            } else if (isGroup && group != null) {
                IconButton(
                    onClick = { showGroupVoiceModal = true },
                    modifier = Modifier.testTag("group_voice_chat_icon")
                ) {
                    Icon(
                        imageVector = Icons.Default.RecordVoiceOver,
                        contentDescription = "Group Voice Chat",
                        tint = if (group.voiceChatActive) palette.onlineGreen else palette.primaryBlue
                    )
                }
            }
            Box {
                IconButton(onClick = { showMenu = true }, modifier = Modifier.testTag("chat_menu_button")) {
                    Icon(Icons.Default.MoreVert, contentDescription = "Chat Options", tint = palette.text)
                }
                DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                    DropdownMenuItem(
                        text = { Text("Info & Privacy") },
                        onClick = { showMenu = false; onOpenInfo() }
                    )
                    DropdownMenuItem(
                        text = { Text("Search Messages") },
                        onClick = { showMenu = false; onOpenMessageSearch() }
                    )
                    DropdownMenuItem(
                        text = { Text("Chat Theme & AI Wallpaper") },
                        onClick = { showMenu = false; onOpenThemeModal() }
                    )
                    if (!isGroup) {
                        if (peerProfile != null) {
                            DropdownMenuItem(
                                text = { Text(if (isArchived) "Unarchive Chat" else "Archive Chat") },
                                onClick = {
                                    showMenu = false
                                    onToggleArchiveChat(peerProfile, !isArchived)
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Clear Chat for Me", color = palette.danger) },
                            onClick = { showMenu = false; onClearChat() }
                        )
                    }
                }
            }
        }

        // Unsaved Contact Safety Banner
        if (!isGroup && contactEntry == null && peerProfile != null && !dismissedSafetyBanner) {
            Surface(
                color = palette.panel2,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                    Text(
                        text = "${peerProfile.username} is not in your contacts yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.text
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { onAddContact(peerProfile) }) {
                            Text("Add Contact", color = palette.accent)
                        }
                        TextButton(onClick = { dismissedSafetyBanner = true }) {
                            Text("Continue", color = palette.text)
                        }
                        TextButton(onClick = { onBlockContact(peerProfile) }) {
                            Text("Block", color = palette.danger)
                        }
                    }
                }
            }
            HorizontalDivider(color = palette.border)
        }

        // Offline / Pending Outbox Sync Banner & 2-Hour Free Pass
        if (!networkState.isConnected || pendingOutboxCount > 0) {
            val offlineHours = offlineRemainingSec / 3600
            val offlineMins = (offlineRemainingSec % 3600) / 60
            val bannerText = when {
                !networkState.isConnected && offlineRemainingSec > 0 && pendingOutboxCount > 0 ->
                    "Offline Free Pass (${offlineHours}h ${offlineMins}m left) · $pendingOutboxCount message(s) queued"
                !networkState.isConnected && offlineRemainingSec > 0 ->
                    "2-Hour Free Offline Chat Pass active · ${offlineHours}h ${offlineMins}m remaining today"
                !networkState.isConnected && pendingOutboxCount > 0 ->
                    "Offline · $pendingOutboxCount message(s) queued for automatic delivery"
                !networkState.isConnected ->
                    "Offline mode · Daily 2h pass completed · Messages queue for reconnect"
                else ->
                    "Syncing $pendingOutboxCount queued message(s) via ${networkState.transportType.label}..."
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        if (!networkState.isConnected) {
                            if (offlineRemainingSec > 0) palette.primaryBlue.copy(alpha = 0.22f)
                            else palette.danger.copy(alpha = 0.16f)
                        } else palette.accent.copy(alpha = 0.14f)
                    )
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = bannerText,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (!networkState.isConnected && offlineRemainingSec <= 0) palette.danger else palette.accent,
                    modifier = Modifier.weight(1f)
                )
                if (!networkState.isConnected && offlineRemainingSec > 0) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(palette.accent.copy(alpha = 0.25f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "OFFLINE FREE",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Pinned Message Banner
        val pinnedText = if (isGroup) group?.pinnedMessageText else privateChat?.pinnedMessageText
        if (!pinnedText.isNullOrBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.panel2)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.PushPin, contentDescription = "Pinned", tint = palette.accent, modifier = Modifier.size(16.dp))
                Text(
                    text = pinnedText,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Messages Canvas with Wallpaper
        ChatWallpaperBackground(
            wallpaperKey = wallpaperKey,
            customWallpaperData = customWallpaperData,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(unifiedList, key = { it.id }) { msg ->
                    val isMe = msg.senderId == currentUserId
                    val bgColor = if (isMe) bubbleTheme.outgoingBg else bubbleTheme.incomingBg
                    val txtColor = if (isMe) bubbleTheme.outgoingText else bubbleTheme.incomingText
                    val isStandaloneImage = msg.messageType == "image" && msg.text.isBlank() && !msg.revoked

                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = if (isMe) Alignment.CenterEnd else Alignment.CenterStart
                    ) {
                        if (isStandaloneImage) {
                            val bmp = remember(msg.mediaData) { decodeDataUriBitmap(msg.mediaData) }
                            Box(
                                modifier = Modifier
                                    .widthIn(max = 285.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .border(2.dp, palette.primaryBlue, RoundedCornerShape(16.dp))
                                    .combinedClickable(
                                        onClick = { actionTargetMsg = msg },
                                        onLongClick = { actionTargetMsg = msg }
                                    )
                            ) {
                                if (bmp != null) {
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = "Photo attachment",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(195.dp)
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(8.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color.Black.copy(alpha = 0.55f))
                                        .padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(msg.timeLabel, style = MaterialTheme.typography.labelSmall, color = Color.White)
                                    if (isMe && !isGroup) {
                                        DeliveryStatusTicks(msg.status, onBlueBubble = true)
                                    }
                                }
                            }
                        } else {
                            Column(
                                modifier = Modifier
                                    .widthIn(max = 310.dp)
                                    .clip(
                                        RoundedCornerShape(
                                            topStart = 18.dp,
                                            topEnd = 18.dp,
                                            bottomStart = if (isMe) 18.dp else 4.dp,
                                            bottomEnd = if (isMe) 4.dp else 18.dp
                                        )
                                    )
                                    .background(bgColor)
                                    .combinedClickable(
                                        onClick = { actionTargetMsg = msg },
                                        onLongClick = { actionTargetMsg = msg }
                                    )
                                    .padding(horizontal = 14.dp, vertical = 9.dp)
                            ) {
                                if (isGroup && !isMe) {
                                    Text(
                                        text = msg.senderName,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = palette.accent,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                if (!msg.replyToText.isNullOrBlank()) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(bottom = 4.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color.Black.copy(alpha = 0.22f))
                                            .padding(6.dp)
                                    ) {
                                        Text(
                                            text = msg.replyToSender ?: "Reply",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.accent
                                        )
                                        Text(
                                            text = msg.replyToText,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = txtColor.copy(alpha = 0.85f),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                if (msg.revoked && userAccount?.antiRevoke != true) {
                                    Text(
                                        text = "This message was deleted",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                                        color = txtColor.copy(alpha = 0.65f)
                                    )
                                } else {
                                    when (msg.messageType) {
                                        "image" -> {
                                            val bmp = remember(msg.mediaData) { decodeDataUriBitmap(msg.mediaData) }
                                            if (bmp != null) {
                                                Image(
                                                    bitmap = bmp.asImageBitmap(),
                                                    contentDescription = "Photo attachment",
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(190.dp)
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .border(1.5.dp, palette.primaryBlue, RoundedCornerShape(12.dp))
                                                )
                                                Spacer(modifier = Modifier.height(6.dp))
                                            }
                                            if (msg.text.isNotBlank()) {
                                                Text(
                                                    text = msg.text,
                                                    color = txtColor,
                                                    style = MaterialTheme.typography.bodyLarge.copy(
                                                        fontSize = chatFontSize.messageSp.sp,
                                                        lineHeight = chatFontSize.lineHeightSp.sp
                                                    )
                                                )
                                            }
                                        }

                                        "voice" -> {
                                            val playing = playingVoiceId == msg.id
                                            val voicePreset = userAccount?.voiceChangerPreset ?: "normal"
                                            if (!isMe && voiceTranscriptsEnabled && !msg.mediaData.isNullOrBlank()) {
                                                LaunchedEffect(msg.id, msg.mediaData, voiceTranscriptsEnabled) {
                                                    onRequestVoiceTranscript(msg.id, msg.mediaData)
                                                }
                                            }
                                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                    modifier = Modifier
                                                        .widthIn(min = 195.dp, max = 250.dp)
                                                        .clickable {
                                                            if (playing) {
                                                                voiceManager.stopPlayback()
                                                                playingVoiceId = null
                                                            } else if (!msg.mediaData.isNullOrBlank()) {
                                                                playingVoiceId = msg.id
                                                                voiceManager.playDataUri(msg.mediaData, voicePreset) {
                                                                    playingVoiceId = null
                                                                }
                                                            }
                                                        }
                                                        .padding(vertical = 4.dp)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(34.dp)
                                                            .clip(CircleShape)
                                                            .background(if (isMe) Color.White.copy(alpha = 0.22f) else palette.panel2),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = if (playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                                                            contentDescription = "Play voice message",
                                                            tint = if (isMe) Color.White else palette.text,
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                    }
                                                    VoiceWaveformBars(
                                                        tint = txtColor.copy(alpha = 0.45f),
                                                        activeTint = if (isMe) Color.White else palette.accent,
                                                        isPlaying = playing,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                }
                                                if (!isMe && voiceTranscriptsEnabled && !msg.mediaData.isNullOrBlank()) {
                                                    val transcriptText = voiceTranscripts[msg.id]
                                                    Surface(
                                                        color = Color.Black.copy(alpha = 0.20f),
                                                        shape = RoundedCornerShape(8.dp),
                                                        modifier = Modifier.widthIn(min = 195.dp, max = 250.dp)
                                                    ) {
                                                        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)) {
                                                            Text(
                                                                text = "Transcript",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = palette.accent,
                                                                fontWeight = FontWeight.Bold
                                                            )
                                                            Text(
                                                                text = transcriptText ?: "Transcribing on device...",
                                                                style = MaterialTheme.typography.bodySmall.copy(
                                                                    fontSize = (chatFontSize.messageSp - 1).sp,
                                                                    lineHeight = (chatFontSize.lineHeightSp - 2).sp
                                                                ),
                                                                color = txtColor.copy(alpha = 0.92f)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        "document" -> {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(Icons.Default.Description, contentDescription = null, tint = if (isMe) Color.White else palette.accent)
                                                Text(
                                                    text = msg.mediaName ?: msg.text,
                                                    color = txtColor,
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        fontSize = chatFontSize.messageSp.sp,
                                                        lineHeight = chatFontSize.lineHeightSp.sp
                                                    ),
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }

                                        else -> {
                                            Text(
                                                text = msg.text,
                                                color = txtColor,
                                                style = MaterialTheme.typography.bodyLarge.copy(
                                                    fontSize = chatFontSize.messageSp.sp,
                                                    lineHeight = chatFontSize.lineHeightSp.sp
                                                )
                                            )
                                            val links = remember(msg.text) { extractUrls(msg.text) }
                                            links.forEach { linkUrl ->
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                    modifier = Modifier
                                                        .padding(top = 4.dp)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(Color.Black.copy(alpha = 0.25f))
                                                        .clickable { onOpenUrl(linkUrl) }
                                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                                ) {
                                                    Icon(Icons.Default.Link, contentDescription = "Open Link", tint = palette.accent, modifier = Modifier.size(14.dp))
                                                    Text(
                                                        text = linkUrl,
                                                        color = palette.accent,
                                                        style = MaterialTheme.typography.bodySmall.copy(textDecoration = TextDecoration.Underline),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(3.dp))
                                Row(
                                    modifier = Modifier.align(Alignment.End),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (msg.pinned) {
                                        Icon(Icons.Default.PushPin, contentDescription = null, tint = if (isMe) Color.White else palette.accent, modifier = Modifier.size(12.dp))
                                    }
                                    if (msg.starred) {
                                        Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFFFACC15), modifier = Modifier.size(12.dp))
                                    }
                                    if (msg.edited) {
                                        Text("edited", style = MaterialTheme.typography.labelSmall, color = txtColor.copy(alpha = 0.72f))
                                    }
                                    Text(
                                        text = msg.timeLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = txtColor.copy(alpha = 0.78f)
                                    )
                                    if (isMe && !isGroup) {
                                        DeliveryStatusTicks(msg.status, onBlueBubble = true)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Private @KCHAT AI inline response cards (only visible to current user)
        if (inlineAiNotes.isNotEmpty()) {
            Surface(
                color = palette.panel,
                border = androidx.compose.foundation.BorderStroke(1.dp, palette.accent.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            KchatAiOrb(size = 18.dp)
                            Text(
                                text = "Private @KCHAT AI Helper (only visible to you)",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.accent
                            )
                        }
                        IconButton(onClick = onClearInlineAi, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Dismiss AI helper", tint = palette.muted, modifier = Modifier.size(16.dp))
                        }
                    }
                    val lastNote = inlineAiNotes.last()
                    if (lastNote.answer.contains("[Sample AI Response")) {
                        Text(
                            text = "Sample AI mode — live Gemini AI features require Firebase.",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accent
                        )
                    }
                    Text(
                        text = "Q: ${lastNote.question}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    KchatMarkdownText(
                        markdown = lastNote.answer,
                        textColor = palette.text,
                        style = MaterialTheme.typography.bodySmall,
                        onOpenUrl = onOpenUrl,
                        modifier = Modifier.testTag("inline_ai_markdown_answer")
                    )
                }
            }
        }

        // Reply / Edit Banner
        val activeReply = replyingTo
        val activeEdit = editingMsg
        if (activeReply != null || activeEdit != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.panel2)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (activeEdit != null) "Editing message" else "Replying to ${activeReply?.senderName}",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.accent
                    )
                    Text(
                        text = activeEdit?.text ?: activeReply?.text.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = { replyingTo = null; editingMsg = null }) {
                    Icon(Icons.Default.Close, contentDescription = "Cancel", tint = palette.muted)
                }
            }
        }

        // Optional Emoji Quick Tray
        if (showEmojiTray) {
            val emojis = listOf("😊", "😂", "❤️", "👍", "🔥", "🎉", "🙏", "😎", "🥳", "🤔", "💯", "✨")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.panel)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                emojis.forEach { em ->
                    Surface(
                        onClick = { composerText += em },
                        shape = RoundedCornerShape(10.dp),
                        color = palette.panel2
                    ) {
                        Text(em, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                    }
                }
            }
        }

        HorizontalDivider(color = palette.accent.copy(alpha = 0.20f))
        // Bottom Composer Row matching screenshot 2
        if (isRecording) {
            Surface(
                color = palette.panel2,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                shape = RoundedCornerShape(24.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, palette.danger.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                        tint = palette.danger.copy(alpha = 0.35f),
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
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(
                            imageVector = if (isRecordingPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                            contentDescription = if (isRecordingPaused) "Resume recording" else "Pause recording",
                            tint = palette.accent
                        )
                    }
                    IconButton(
                        onClick = {
                            isRecording = false
                            isRecordingPaused = false
                            voiceManager.stopRecording(cancel = true)
                        },
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Cancel recording", tint = palette.muted)
                    }
                    IconButton(
                        onClick = {
                            val dur = recordingSeconds.coerceAtLeast(1)
                            isRecording = false
                            isRecordingPaused = false
                            val audioData = voiceManager.stopRecording(cancel = false, durationSec = dur)
                            if (audioData != null) {
                                dispatchSend("Voice message", "voice", audioData, "voice.m4a")
                            } else {
                                onShowToast("Could not send voice message")
                            }
                        },
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(palette.primaryBlue)
                            .testTag("send_message_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send voice note", tint = Color.White)
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.panel.copy(alpha = 0.92f))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = composerText,
                    onValueChange = { composerText = it },
                    placeholder = {
                        Text("Type a message...", color = palette.muted)
                    },
                    leadingIcon = {
                        IconButton(onClick = { showEmojiTray = !showEmojiTray }) {
                            Icon(Icons.Default.EmojiEmotions, contentDescription = "Emoji picker", tint = palette.muted)
                        }
                    },
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box {
                                IconButton(onClick = { showAttachMenu = true }, modifier = Modifier.testTag("attach_button")) {
                                    Icon(Icons.Default.AttachFile, contentDescription = "Attach file or photo", tint = palette.muted)
                                }
                                DropdownMenu(expanded = showAttachMenu, onDismissRequest = { showAttachMenu = false }) {
                                    DropdownMenuItem(
                                        text = { Text("Photo from Gallery") },
                                        leadingIcon = { Icon(Icons.Default.Image, contentDescription = null) },
                                        onClick = {
                                            showAttachMenu = false
                                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Document (<300KB)") },
                                        leadingIcon = { Icon(Icons.Default.Description, contentDescription = null) },
                                        onClick = {
                                            showAttachMenu = false
                                            docLauncher.launch(arrayOf("*/*"))
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Ask @KCHAT AI privately") },
                                        leadingIcon = { KchatAiOrb(size = 20.dp) },
                                        onClick = {
                                            showAttachMenu = false
                                            if (!composerText.startsWith("@KCHAT AI")) {
                                                composerText = "@KCHAT AI $composerText"
                                            }
                                        }
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                                    if (granted) cameraLauncher.launch(null)
                                    else cameraPermLauncher.launch(Manifest.permission.CAMERA)
                                }
                            ) {
                                Icon(Icons.Default.CameraAlt, contentDescription = "Camera", tint = palette.muted)
                            }
                        }
                    },
                    enabled = true,
                    maxLines = 4,
                    keyboardOptions = KeyboardOptions(
                        imeAction = if (enterToSend) ImeAction.Send else ImeAction.Default
                    ),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (enterToSend && composerText.isNotBlank()) {
                                dispatchSend(composerText.trim())
                            }
                        }
                    ),
                    shape = RoundedCornerShape(26.dp),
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
                        .onPreviewKeyEvent { event ->
                            if (enterToSend && event.key == Key.Enter && event.type == KeyEventType.KeyDown && !event.isShiftPressed) {
                                if (composerText.isNotBlank()) {
                                    dispatchSend(composerText.trim())
                                }
                                true
                            } else {
                                false
                            }
                        }
                        .testTag("chat_message_input")
                )

                if (composerText.isNotBlank()) {
                    IconButton(
                        onClick = { dispatchSend(composerText.trim()) },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(palette.primaryBlue)
                            .testTag("send_message_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send message", tint = Color.White)
                    }
                } else {
                    IconButton(
                        onClick = {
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
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(palette.primaryBlue)
                            .testTag("voice_record_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = "Record voice note",
                            tint = Color.White
                        )
                    }
                }
            }
        }
    }

    // Message Action Dialog
    val targetMsg = actionTargetMsg
    if (targetMsg != null) {
        val isMine = targetMsg.senderId == currentUserId
        AlertDialog(
            onDismissRequest = { actionTargetMsg = null },
            title = { Text("Message Options") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = {
                            replyingTo = targetMsg
                            actionTargetMsg = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Reply") }

                    if (isMine && targetMsg.messageType == "text" && !targetMsg.revoked) {
                        OutlinedButton(
                            onClick = {
                                editingMsg = targetMsg
                                composerText = targetMsg.text
                                actionTargetMsg = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Edit Message") }
                    }

                    OutlinedButton(
                        onClick = {
                            onTogglePin(UnifiedMessageWrapper(targetMsg.rawPrivate, targetMsg.rawGroup))
                            actionTargetMsg = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(if (targetMsg.pinned) "Unpin" else "Pin to Chat") }

                    OutlinedButton(
                        onClick = {
                            onToggleStar(UnifiedMessageWrapper(targetMsg.rawPrivate, targetMsg.rawGroup))
                            actionTargetMsg = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(if (targetMsg.starred) "Unstar" else "Star Message") }

                    if (targetMsg.messageType == "image" && !targetMsg.mediaData.isNullOrBlank()) {
                        OutlinedButton(
                            onClick = {
                                onSavePhotoMessage(targetMsg.mediaData, targetMsg.mediaName ?: "kchat_photo.jpg")
                                actionTargetMsg = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Save Photo to Phone") }
                    }

                    if (!isGroup) {
                        OutlinedButton(
                            onClick = {
                                onHideForMe(targetMsg.id)
                                actionTargetMsg = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Delete for Me") }
                    }

                    if (isMine && !targetMsg.revoked) {
                        OutlinedButton(
                            onClick = {
                                onRevokeMessage(targetMsg.id)
                                actionTargetMsg = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Delete for Everyone", color = palette.danger) }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { actionTargetMsg = null }) { Text("Close") }
            }
        )
    }

    // Group Voice Chat Modal
    if (showGroupVoiceModal && isGroup && group != null) {
        AlertDialog(
            onDismissRequest = { showGroupVoiceModal = false },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.RecordVoiceOver, contentDescription = null, tint = palette.primaryBlue)
                    Text("Group Voice Chat")
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = group.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.text,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${group.memberUids.size} members in group (supports up to 5,000)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.muted
                    )
                    if (group.voiceChatActive) {
                        Text(
                            text = "Live now · ${group.voiceChatParticipantUids.size} participant(s) joined",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.onlineGreen,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Button(
                        onClick = {
                            showGroupVoiceModal = false
                            onStartGroupVoiceChat(group)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.primaryBlue,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("start_group_voice_chat_blue_button")
                    ) {
                        Icon(Icons.Default.RecordVoiceOver, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (group.voiceChatActive) "Join Voice Chat" else "Start Voice Chat",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showGroupVoiceModal = false }) { Text("Cancel") }
            }
        )
    }
}

data class UnifiedMessageWrapper(
    val privateMessage: PrivateMessage?,
    val groupMessage: GroupMessage?
)
