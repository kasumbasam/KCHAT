package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallMissed
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.PhoneMissed
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.util.AppPreferencesStore
import kotlinx.coroutines.delay
import com.example.R
import com.example.data.CallRecord
import com.example.data.ChannelItem
import com.example.data.ChatGroup
import com.example.data.ContactEntry
import com.example.data.DeviceContactEntry
import com.example.data.PrivateChat
import com.example.data.PublicProfile
import com.example.data.SqlStorageStats
import com.example.data.StoryItem
import com.example.data.UserAccount
import com.example.ui.theme.LocalKchatPalette
import com.example.util.KchatLocalization
import com.example.util.NetworkAdapterState
import com.google.firebase.Timestamp

@Composable
fun HomeTabsPane(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    currentUserId: String,
    userAccount: UserAccount?,
    publicProfiles: List<PublicProfile>,
    contacts: List<ContactEntry>,
    deviceContacts: List<DeviceContactEntry>,
    matchedPhoneContacts: Map<String, PublicProfile>,
    syncingContacts: Boolean,
    privateChats: List<PrivateChat>,
    groups: List<ChatGroup>,
    calls: List<CallRecord>,
    stories: List<StoryItem>,
    channels: List<ChannelItem>,
    activeTarget: ChatTarget?,
    onOpenPrivateChat: (String) -> Unit,
    onOpenGroupChat: (String) -> Unit,
    onOpenAiAssistant: () -> Unit,
    onOpenNewChatPicker: () -> Unit,
    onOpenNewGroupDialog: () -> Unit,
    onOpenSettingsSection: (SettingsSection) -> Unit,
    onOpenMyQr: () -> Unit,
    onOpenDialpad: () -> Unit,
    onScanPhoneContacts: (silent: Boolean) -> Unit,
    onInvitePhoneContact: (DeviceContactEntry) -> Unit,
    onToggleDnd: (Boolean) -> Unit,
    onStartCall: (PublicProfile, String) -> Unit,
    onOpenTextStoryComposer: () -> Unit,
    onOpenPhotoStoryComposer: () -> Unit,
    onOpenMyStatus: () -> Unit,
    onOpenStoryPrivacy: () -> Unit,
    onOpenStoryViewer: (StoryItem) -> Unit,
    onOpenCreateChannel: () -> Unit,
    onToggleFollowChannel: (ChannelItem) -> Unit,
    onAddAnotherAccount: () -> Unit,
    onSignOut: () -> Unit,
    onPublishTextStory: ((text: String, bg: Long, font: String, align: String, bold: Boolean, italic: Boolean, aud: String, allowShare: Boolean, tags: List<String>, mediaData: String?) -> Unit)? = null,
    onPublishPhotoStory: ((media: String, caption: String, aud: String, allowShare: Boolean, tags: List<String>) -> Unit)? = null,
    onPublishVoiceStory: ((audio: String, caption: String, aud: String, allowShare: Boolean, tags: List<String>) -> Unit)? = null,
    onGenerateStoryAiImage: ((prompt: String, onSuccess: (String) -> Unit, onError: (String) -> Unit) -> Unit)? = null,
    pendingOutboxCount: Int = 0,
    networkState: NetworkAdapterState = NetworkAdapterState(),
    isFlushingOutbox: Boolean = false,
    onOpenSystemDrivers: () -> Unit = { onOpenSettingsSection(SettingsSection.SYSTEM_DRIVERS) },
    sqlStorageStats: SqlStorageStats = SqlStorageStats(),
    trustedDeviceLabel: String = "",
    statusArchiveEnabled: Boolean = false,
    archivedStoriesCount: Int = 0,
    onOpenStatusArchive: () -> Unit = {},
    onSetChatArchived: (PublicProfile, Boolean) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val palette = LocalKchatPalette.current
    val labels = remember(userAccount?.language) { KchatLocalization.forCode(userAccount?.language) }
    var searchQuery by remember { mutableStateOf("") }
    var chatFilter by remember { mutableStateOf("All") }
    var missedOnlyCalls by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var archiveActionTarget by remember { mutableStateOf<HomeChatListRow?>(null) }

    var hasContactsPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
        )
    }
    val contactsPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasContactsPerm = granted
        if (granted) {
            onScanPhoneContacts(false)
        }
    }

    LaunchedEffect(hasContactsPerm) {
        if (hasContactsPerm && deviceContacts.isEmpty()) {
            onScanPhoneContacts(true)
        }
    }

    val myProfile = remember(publicProfiles, currentUserId) {
        publicProfiles.firstOrNull { it.userId == currentUserId }
    }
    val profileByUid = remember(publicProfiles) { publicProfiles.associateBy { it.userId } }
    val contactByUid = remember(contacts) { contacts.associateBy { it.contactUid } }

    val unreadPrivateCount = remember(privateChats, contacts, currentUserId) {
        privateChats.count { chat ->
            val peer = chat.participantUids.firstOrNull { it != currentUserId }
            val hidden = peer != null && contacts.firstOrNull { it.contactUid == peer }?.hidden == true
            !hidden && chat.lastMessageSenderId != currentUserId && chat.lastMessageStatus != "read"
        }
    }
    val missedCallCount = remember(calls) {
        calls.count { it.status == "missed" }
    }

    KchatTechAmbientBackground(modifier = modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            floatingActionButton = {
                when (selectedTab) {
                    0 -> FloatingActionButton(
                        onClick = onOpenNewChatPicker,
                        containerColor = palette.primaryBlue,
                        contentColor = Color.White,
                        shape = CircleShape,
                        modifier = Modifier.testTag("home_fab")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = "Start New Chat")
                    }
                    1 -> FloatingActionButton(
                        onClick = onOpenDialpad,
                        containerColor = palette.primaryBlue,
                        contentColor = Color.White,
                        shape = CircleShape,
                        modifier = Modifier.testTag("calls_dialpad_fab")
                    ) {
                        Icon(Icons.Default.Dialpad, contentDescription = "Open Dialpad")
                    }
                    3 -> FloatingActionButton(
                        onClick = onOpenNewChatPicker,
                        containerColor = palette.primaryBlue,
                        contentColor = Color.White,
                        shape = CircleShape,
                        modifier = Modifier.testTag("contacts_new_chat_fab")
                    ) {
                        Icon(Icons.Default.GroupAdd, contentDescription = "New Chat or Group")
                    }
                }
            },
            bottomBar = {
                Column {
                    HorizontalDivider(color = palette.accent.copy(alpha = 0.22f))
                    NavigationBar(
                        containerColor = palette.panel.copy(alpha = 0.88f),
                        contentColor = palette.text,
                        windowInsets = WindowInsets.navigationBars,
                        tonalElevation = 0.dp
                    ) {
                        val navItems = listOf(
                            Triple(0, labels.tabChats, Icons.AutoMirrored.Filled.Chat to Icons.Outlined.ChatBubbleOutline),
                            Triple(1, labels.tabCalls, Icons.Filled.Call to Icons.Outlined.Call),
                            Triple(2, labels.tabStories, Icons.Filled.AutoStories to Icons.Outlined.AutoStories),
                            Triple(3, labels.tabContacts, Icons.Filled.Contacts to Icons.Outlined.Contacts),
                            Triple(4, labels.tabSettings, Icons.Filled.Settings to Icons.Outlined.Settings)
                        )
                        navItems.forEach { (idx, title, icons) ->
                            val selected = selectedTab == idx
                            NavigationBarItem(
                                selected = selected,
                                onClick = { onSelectTab(idx) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) icons.first else icons.second,
                                        contentDescription = title
                                    )
                                },
                                label = {
                                    Text(
                                        text = title,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = palette.accent,
                                    selectedTextColor = palette.accent,
                                    unselectedIconColor = palette.muted,
                                    unselectedTextColor = palette.muted,
                                    indicatorColor = palette.primaryBlue.copy(alpha = 0.20f)
                                ),
                                modifier = Modifier.testTag("bottom_tab_${title.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .windowInsetsPadding(WindowInsets.statusBars)
        ) {
            when (selectedTab) {
                // TAB 0: CHATS
                0 -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(palette.panel.copy(alpha = 0.78f))
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "KCHAT",
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        letterSpacing = 1.5.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    ),
                                    color = palette.accent
                                )
                                NetworkStatusChip(
                                    networkState = networkState,
                                    pendingOutboxCount = pendingOutboxCount,
                                    isFlushing = isFlushingOutbox,
                                    onClick = onOpenSystemDrivers
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = onOpenMyQr,
                                    modifier = Modifier.testTag("chats_qr_button")
                                ) {
                                    Icon(Icons.Default.QrCode2, contentDescription = "My QR Code", tint = palette.text)
                                }
                                Box {
                                    IconButton(
                                        onClick = { showOverflowMenu = true },
                                        modifier = Modifier.testTag("chats_overflow_button")
                                    ) {
                                        Icon(Icons.Default.MoreVert, contentDescription = "More options", tint = palette.text)
                                    }
                                    DropdownMenu(
                                        expanded = showOverflowMenu,
                                        onDismissRequest = { showOverflowMenu = false }
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("New Group") },
                                            leadingIcon = { Icon(Icons.Default.GroupAdd, contentDescription = null) },
                                            onClick = { showOverflowMenu = false; onOpenNewGroupDialog() }
                                        )
                                        DropdownMenuItem(
                                            text = {
                                                Text(if (userAccount?.dndMode == true) "Disable Do Not Disturb" else "Enable Do Not Disturb")
                                            },
                                            leadingIcon = { Icon(Icons.Default.NotificationsOff, contentDescription = null) },
                                            onClick = {
                                                showOverflowMenu = false
                                                onToggleDnd(!(userAccount?.dndMode ?: false))
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Chat Folders") },
                                            onClick = {
                                                showOverflowMenu = false
                                                onOpenSettingsSection(SettingsSection.CHAT_FOLDERS)
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Linked Devices") },
                                            onClick = {
                                                showOverflowMenu = false
                                                onOpenSettingsSection(SettingsSection.DEVICES)
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // Search Bar + Electric Blue KCHAT AI Card
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(palette.panel.copy(alpha = 0.68f))
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text(labels.searchPlaceholder, color = palette.muted) },
                                leadingIcon = {
                                    Icon(Icons.Default.Search, contentDescription = "Search", tint = palette.muted)
                                },
                                trailingIcon = {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { searchQuery = "" }) {
                                            Icon(Icons.Default.Close, contentDescription = "Clear search", tint = palette.muted)
                                        }
                                    }
                                },
                                singleLine = true,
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
                                    .fillMaxWidth()
                                    .testTag("home_search_input")
                            )

                            val appPrefs = remember(context) { AppPreferencesStore(context.applicationContext) }
                            var offlineSecondsUsed by remember { mutableStateOf(appPrefs.getOfflineChatSecondsToday()) }
                            val offlineRemainingSec = (7200 - offlineSecondsUsed).coerceAtLeast(0)
                            val offlineRemHours = offlineRemainingSec / 3600
                            val offlineRemMins = (offlineRemainingSec % 3600) / 60

                            LaunchedEffect(!networkState.isConnected) {
                                if (!networkState.isConnected) {
                                    while (!networkState.isConnected && appPrefs.hasOfflinePassTimeRemaining()) {
                                        delay(30_000L)
                                        appPrefs.addOfflineChatSeconds(30)
                                        offlineSecondsUsed = appPrefs.getOfflineChatSecondsToday()
                                    }
                                }
                            }

                            Surface(
                                color = palette.panel2,
                                shape = RoundedCornerShape(12.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, palette.accent.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "2-Hour Free Offline Chat Pass",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = palette.accent,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = if (offlineRemainingSec > 0) {
                                                "Active today · $offlineRemHours hrs $offlineRemMins mins remaining offline"
                                            } else {
                                                "Daily 2-hour free offline pass used up. Resets tomorrow."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.muted
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(palette.primaryBlue.copy(alpha = 0.2f))
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = if (offlineRemainingSec > 0) "OFFLINE FREE" else "LIMIT",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.accent,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        Brush.horizontalGradient(
                                            colors = listOf(
                                                Color(0xFF0A4FD6),
                                                palette.primaryBlue,
                                                Color(0xFF00B4D8)
                                            )
                                        )
                                    )
                                    .border(1.dp, palette.accent.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                                    .clickable(onClick = onOpenAiAssistant)
                                    .minimumInteractiveComponentSize()
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                                    .testTag("kchat_ai_launcher")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.img_kchat_ai_robot),
                                        contentDescription = "KCHAT AI Assistant",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .border(1.5.dp, Color.White.copy(alpha = 0.45f), CircleShape)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = labels.askAiTitle,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Let me solve the problem for u!",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.White.copy(alpha = 0.88f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = Color.White
                                    )
                                }
                            }
                        }

                        // Filter Chips: All | Unread | Favorites | Groups | Archived | Custom Folders
                        val archivedCount = remember(contacts) { contacts.count { it.hidden } }
                        val baseFilters = listOf("All", "Unread", "Favorites", "Groups", "Archived")
                        val customTags = userAccount?.customLists.orEmpty()
                        val allFilters = baseFilters + customTags

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(palette.panel.copy(alpha = 0.62f))
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            allFilters.forEach { chip ->
                                val selected = chatFilter == chip
                                FilterChip(
                                    selected = selected,
                                    onClick = { chatFilter = chip },
                                    shape = RoundedCornerShape(20.dp),
                                    label = {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(chip, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
                                            if (chip == "Unread" && unreadPrivateCount > 0) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(CircleShape)
                                                        .background(if (selected) Color.White else palette.primaryBlue)
                                                        .padding(horizontal = 6.dp, vertical = 1.dp)
                                                ) {
                                                    Text(
                                                        text = "$unreadPrivateCount",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (selected) palette.primaryBlue else Color.White,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = palette.primaryBlue,
                                        selectedLabelColor = Color.White,
                                        containerColor = palette.panel2,
                                        labelColor = palette.muted
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        borderColor = palette.border,
                                        selectedBorderColor = palette.primaryBlue
                                    )
                                )
                            }
                        }

                        // Merged Private Chats & Groups Feed
                        val unifiedRows = remember(
                            privateChats, groups, contacts, profileByUid, contactByUid,
                            currentUserId, searchQuery, chatFilter
                        ) {
                            val items = mutableListOf<HomeChatListRow>()
                            if (chatFilter != "Groups") {
                                val chatByPeer = mutableMapOf<String, PrivateChat>()
                                for (chat in privateChats) {
                                    val peer = chat.participantUids.firstOrNull { it != currentUserId }
                                    if (peer != null) chatByPeer[peer] = chat
                                }
                                val allPeerUids = (chatByPeer.keys + contacts.map { it.contactUid }).distinct()
                                allPeerUids.forEach { peerUid ->
                                    val profile = profileByUid[peerUid]
                                    val contact = contactByUid[peerUid]
                                    val chat = chatByPeer[peerUid]
                                    val displayName = contact?.contactUsername?.ifBlank { null }
                                        ?: profile?.username
                                        ?: chat?.participantNames?.getOrNull(
                                            chat.participantUids.indexOf(peerUid).coerceAtLeast(0)
                                        )
                                        ?: "KCHAT User"
                                    val isUnread = chat != null &&
                                        chat.lastMessageSenderId != currentUserId &&
                                        chat.lastMessageStatus != "read"

                                    val matchesSearch = searchQuery.isBlank() ||
                                        displayName.contains(searchQuery, ignoreCase = true) ||
                                        (chat?.lastMessageText?.contains(searchQuery, ignoreCase = true) == true)

                                    val matchesFilter = when (chatFilter) {
                                        "Archived" -> contact?.hidden == true
                                        "Favorites" -> contact?.favorite == true && !contact.hidden
                                        "Unread" -> isUnread && contact?.hidden != true
                                        "All" -> contact?.hidden != true
                                        else -> contact?.listTag == chatFilter
                                    }

                                    if (matchesSearch && matchesFilter) {
                                        val canViewProfile = when (profile?.whoCanViewProfile) {
                                            "nobody" -> false
                                            "contacts" -> contact != null
                                            else -> true
                                        }
                                        items.add(
                                            HomeChatListRow(
                                                id = "p_$peerUid",
                                                targetId = peerUid,
                                                isGroup = false,
                                                displayName = displayName,
                                                photoData = if (canViewProfile) (profile?.photoData ?: contact?.contactPhotoData) else null,
                                                online = profile?.onlineStatus == true,
                                                pinned = contact?.pinned == true,
                                                favorite = contact?.favorite == true,
                                                blocked = contact?.blocked == true,
                                                archived = contact?.hidden == true,
                                                unread = isUnread,
                                                subtitle = chat?.lastMessageText
                                                    ?: if (canViewProfile) (contact?.contactAbout ?: "Tap to start chatting") else "Private profile",
                                                lastSenderIsMe = chat?.lastMessageSenderId == currentUserId,
                                                lastStatus = chat?.lastMessageStatus ?: "sent",
                                                memberCount = 0,
                                                updatedAt = chat?.updatedAt ?: contact?.updatedAt
                                            )
                                        )
                                    }
                                }
                            }

                            if (chatFilter == "All" || chatFilter == "Groups") {
                                groups.forEach { grp ->
                                    val matchesSearch = searchQuery.isBlank() ||
                                        grp.name.contains(searchQuery, ignoreCase = true) ||
                                        grp.lastMessageText.contains(searchQuery, ignoreCase = true)
                                    if (matchesSearch) {
                                        val sub = if (grp.lastMessageSenderName.isNotBlank()) {
                                            "${grp.lastMessageSenderName}: ${grp.lastMessageText}"
                                        } else {
                                            grp.lastMessageText.ifBlank { "${grp.memberUids.size} members" }
                                        }
                                        items.add(
                                            HomeChatListRow(
                                                id = "g_${grp.id}",
                                                targetId = grp.id,
                                                isGroup = true,
                                                displayName = grp.name,
                                                photoData = null,
                                                online = grp.voiceChatActive,
                                                pinned = false,
                                                favorite = false,
                                                blocked = false,
                                                unread = false,
                                                subtitle = sub,
                                                lastSenderIsMe = false,
                                                lastStatus = "sent",
                                                memberCount = grp.memberUids.size,
                                                updatedAt = grp.updatedAt
                                            )
                                        )
                                    }
                                }
                            }

                            items.sortedWith(
                                compareByDescending<HomeChatListRow> { it.pinned }
                                    .thenByDescending { it.updatedAt?.toDate()?.time ?: 0L }
                            )
                        }

                        if (chatFilter == "All" && searchQuery.isBlank() && archivedCount > 0) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clickable { chatFilter = "Archived" }
                                    .background(palette.panel2.copy(alpha = 0.6f))
                                    .padding(horizontal = 16.dp, vertical = 10.dp)
                                    .testTag("archived_chats_banner"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(Icons.Default.Archive, contentDescription = "Archived chats", tint = palette.accent, modifier = Modifier.size(20.dp))
                                Text("Archived", style = MaterialTheme.typography.titleSmall, color = palette.text, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                Text("$archivedCount", style = MaterialTheme.typography.labelMedium, color = palette.accent, fontWeight = FontWeight.Bold)
                            }
                            HorizontalDivider(color = palette.border.copy(alpha = 0.45f))
                        }

                        if (unifiedRows.isEmpty()) {
                            EmptyHomePlaceholder(
                                title = if (chatFilter == "All") "No conversations yet" else "No chats in $chatFilter",
                                subtitle = if (chatFilter == "Groups") "Create a group to chat with friends & family." else "Tap the chat button to connect with friends on KCHAT.",
                                actionLabel = if (chatFilter == "Groups") "Create Group" else "Start Chat",
                                onAction = if (chatFilter == "Groups") onOpenNewGroupDialog else onOpenNewChatPicker
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(bottom = 84.dp)
                            ) {
                                items(
                                    items = unifiedRows,
                                    key = { it.id },
                                    contentType = { if (it.isGroup) "group_chat" else "private_chat" }
                                ) { row ->
                                    val isSelected = if (row.isGroup) {
                                        (activeTarget as? ChatTarget.Group)?.groupId == row.targetId
                                    } else {
                                        (activeTarget as? ChatTarget.Private)?.peerUid == row.targetId
                                    }
                                    HomeChatRowItem(
                                        row = row,
                                        isSelected = isSelected,
                                        onClick = {
                                            if (row.isGroup) onOpenGroupChat(row.targetId)
                                            else onOpenPrivateChat(row.targetId)
                                        },
                                        onLongClick = if (!row.isGroup) {
                                            { archiveActionTarget = row }
                                        } else null
                                    )
                                    HorizontalDivider(color = palette.border.copy(alpha = 0.45f))
                                }
                            }
                        }
                        val archRow = archiveActionTarget
                        if (archRow != null) {
                            val prof = profileByUid[archRow.targetId] ?: PublicProfile(userId = archRow.targetId, username = archRow.displayName)
                            AlertDialog(
                                onDismissRequest = { archiveActionTarget = null },
                                title = { Text(archRow.displayName) },
                                text = {
                                    Text(if (archRow.archived) "Move this conversation back to your main Chats list?" else "Move this conversation to the Archived folder?")
                                },
                                confirmButton = {
                                    Button(
                                        onClick = {
                                            archiveActionTarget = null
                                            onSetChatArchived(prof, !archRow.archived)
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = palette.primaryBlue, contentColor = Color.White)
                                    ) {
                                        Text(if (archRow.archived) "Unarchive Chat" else "Archive Chat")
                                    }
                                },
                                dismissButton = {
                                    TextButton(onClick = { archiveActionTarget = null }) { Text("Cancel") }
                                }
                            )
                        }
                    }
                }

                // TAB 1: CALLS
                1 -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(palette.panel.copy(alpha = 0.78f))
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "KCHAT",
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        letterSpacing = 1.5.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    ),
                                    color = palette.accent
                                )
                            }
                            IconButton(onClick = onOpenNewChatPicker) {
                                Icon(Icons.Default.Search, contentDescription = "Find contact to call", tint = palette.text)
                            }
                        }

                        // Segmented Calls | Missed Pill Header matching screenshot 3
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(palette.panel.copy(alpha = 0.68f))
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                onClick = { missedOnlyCalls = false },
                                shape = RoundedCornerShape(14.dp),
                                color = if (!missedOnlyCalls) palette.primaryBlue else palette.panel2,
                                modifier = Modifier.weight(1f).height(44.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        Icons.Default.Call,
                                        contentDescription = null,
                                        tint = if (!missedOnlyCalls) Color.White else palette.muted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Calls",
                                        color = if (!missedOnlyCalls) Color.White else palette.muted,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            Surface(
                                onClick = { missedOnlyCalls = true },
                                shape = RoundedCornerShape(14.dp),
                                color = if (missedOnlyCalls) palette.primaryBlue else palette.panel2,
                                modifier = Modifier.weight(1f).height(44.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.PhoneMissed,
                                        contentDescription = null,
                                        tint = if (missedOnlyCalls) Color.White else palette.muted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Missed",
                                        color = if (missedOnlyCalls) Color.White else palette.muted,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (missedCallCount > 0) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(palette.danger)
                                                .padding(horizontal = 6.dp, vertical = 1.dp)
                                        ) {
                                            Text(
                                                text = "$missedCallCount",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        val filteredCalls = remember(calls, missedOnlyCalls, currentUserId, searchQuery) {
                            calls.filter { c ->
                                val otherName = if (c.callerId == currentUserId) c.calleeName else c.callerName
                                val matchSearch = searchQuery.isBlank() || otherName.contains(searchQuery, ignoreCase = true)
                                val matchFilter = !missedOnlyCalls || c.status == "missed"
                                matchSearch && matchFilter
                            }
                        }

                        if (filteredCalls.isEmpty()) {
                            EmptyHomePlaceholder(
                                title = if (missedOnlyCalls) "No missed calls" else "No calls yet",
                                subtitle = "Tap the dialpad or open any chat to start an audio or video call.",
                                actionLabel = "Open Dialpad",
                                onAction = onOpenDialpad
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(bottom = 84.dp)
                            ) {
                                items(filteredCalls, key = { it.id }) { call ->
                                    val outgoing = call.callerId == currentUserId
                                    val peerUid = if (outgoing) call.calleeId else call.callerId
                                    val peerName = if (outgoing) call.calleeName else call.callerName
                                    val peerProfile = profileByUid[peerUid] ?: PublicProfile(
                                        userId = peerUid,
                                        username = peerName
                                    )
                                    val isMissed = call.status == "missed"
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onStartCall(peerProfile, call.callType) }
                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        KchatAvatar(
                                            name = peerName,
                                            photoData = peerProfile.photoData,
                                            size = 50.dp,
                                            showOnlineDot = true,
                                            isOnline = peerProfile.onlineStatus
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = peerName,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = if (isMissed) palette.danger else palette.text,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Icon(
                                                    imageVector = when {
                                                        isMissed -> Icons.AutoMirrored.Filled.CallMissed
                                                        outgoing -> Icons.AutoMirrored.Filled.CallMade
                                                        else -> Icons.AutoMirrored.Filled.CallReceived
                                                    },
                                                    contentDescription = null,
                                                    tint = if (isMissed) palette.danger else palette.onlineGreen,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                val directionLabel = when {
                                                    isMissed -> "Missed call"
                                                    outgoing -> "Outgoing call"
                                                    else -> "Incoming call"
                                                }
                                                Text(
                                                    text = directionLabel,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = if (isMissed) palette.danger else palette.muted
                                                )
                                            }
                                        }
                                        Text(
                                            text = formatShortTime(call.createdAt),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = palette.muted
                                        )
                                        IconButton(onClick = { onStartCall(peerProfile, call.callType) }) {
                                            Icon(
                                                imageVector = if (call.callType == "video") Icons.Default.Videocam else Icons.Default.Call,
                                                contentDescription = "Call back",
                                                tint = if (isMissed) palette.danger else if (call.callType == "video") palette.accent else palette.onlineGreen
                                            )
                                        }
                                    }
                                    HorizontalDivider(color = palette.border.copy(alpha = 0.45f))
                                }
                            }
                        }
                    }
                }

                // TAB 2: STORIES
                2 -> {
                    StoriesAndChannelsTab(
                        currentUserId = currentUserId,
                        myProfile = myProfile,
                        stories = stories,
                        channels = channels,
                        searchQuery = searchQuery,
                        onOpenTextStoryComposer = onOpenTextStoryComposer,
                        onOpenPhotoStoryComposer = onOpenPhotoStoryComposer,
                        onOpenMyStatus = onOpenMyStatus,
                        onOpenStoryPrivacy = onOpenStoryPrivacy,
                        onOpenStoryViewer = onOpenStoryViewer,
                        onOpenCreateChannel = onOpenCreateChannel,
                        onToggleFollowChannel = onToggleFollowChannel,
                        onPublishTextStory = onPublishTextStory,
                        onPublishPhotoStory = onPublishPhotoStory,
                        onPublishVoiceStory = onPublishVoiceStory,
                        onGenerateStoryAiImage = onGenerateStoryAiImage,
                        statusArchiveEnabled = statusArchiveEnabled,
                        archivedStoriesCount = archivedStoriesCount,
                        onOpenStatusArchive = onOpenStatusArchive
                    )
                }

                // TAB 3: DEVICE-SCOPED REGISTERED PHONE CONTACTS
                3 -> {
                    ContactsTabContent(
                        currentUserId = currentUserId,
                        hasContactsPermission = hasContactsPerm,
                        syncingContacts = syncingContacts,
                        deviceContacts = deviceContacts,
                        matchedPhoneContacts = matchedPhoneContacts,
                        sqlStorageStats = sqlStorageStats,
                        trustedDeviceLabel = trustedDeviceLabel,
                        onRequestContactsPermission = {
                            contactsPermLauncher.launch(Manifest.permission.READ_CONTACTS)
                        },
                        onSyncNow = { onScanPhoneContacts(false) },
                        onOpenPrivateChat = onOpenPrivateChat,
                        onStartCall = onStartCall,
                        onInvitePhoneContact = onInvitePhoneContact
                    )
                }

                // TAB 4: SETTINGS
                else -> {
                    SettingsHubTabContent(
                        userAccount = userAccount,
                        myProfile = myProfile,
                        onOpenSection = onOpenSettingsSection,
                        onOpenMyQr = onOpenMyQr,
                        onAddAnotherAccount = onAddAnotherAccount,
                        onSignOut = onSignOut
                    )
                }
            }
        }
        }
    }
}

@Composable
private fun ContactsTabContent(
    currentUserId: String,
    hasContactsPermission: Boolean,
    syncingContacts: Boolean,
    deviceContacts: List<DeviceContactEntry>,
    matchedPhoneContacts: Map<String, PublicProfile>,
    sqlStorageStats: SqlStorageStats,
    trustedDeviceLabel: String,
    onRequestContactsPermission: () -> Unit,
    onSyncNow: () -> Unit,
    onOpenPrivateChat: (String) -> Unit,
    onStartCall: (PublicProfile, String) -> Unit,
    onInvitePhoneContact: (DeviceContactEntry) -> Unit
) {
    val palette = LocalKchatPalette.current
    var query by remember { mutableStateOf("") }
    var showInviteTab by remember { mutableStateOf(false) }

    val matchedList = remember(deviceContacts, matchedPhoneContacts, query, currentUserId) {
        deviceContacts.mapNotNull { dc ->
            val prof = matchedPhoneContacts[dc.contactId] ?: return@mapNotNull null
            if (prof.userId == currentUserId) return@mapNotNull null
            if (query.isNotBlank() &&
                !dc.displayName.contains(query, true) &&
                !prof.username.contains(query, true) &&
                !dc.phoneNumber.contains(query)
            ) {
                return@mapNotNull null
            }
            dc to prof
        }
    }
    val inviteList = remember(deviceContacts, matchedPhoneContacts, query) {
        deviceContacts.filter { dc ->
            matchedPhoneContacts[dc.contactId] == null &&
                (query.isBlank() || dc.displayName.contains(query, true) || dc.phoneNumber.contains(query))
        }
    }

    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.panel.copy(alpha = 0.78f))
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Contacts",
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.text,
                    fontWeight = FontWeight.Bold
                )
                if (trustedDeviceLabel.isNotBlank()) {
                    Text(
                        text = "Registered on $trustedDeviceLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (hasContactsPermission) {
                TextButton(onClick = onSyncNow, enabled = !syncingContacts) {
                    if (syncingContacts) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = palette.accent)
                    } else {
                        Icon(Icons.Default.Refresh, contentDescription = "Sync contacts", tint = palette.accent, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (syncingContacts) "Syncing" else "Sync", color = palette.accent)
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.panel.copy(alpha = 0.68f))
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search registered device contacts...", color = palette.muted) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = palette.muted) },
                singleLine = true,
                shape = RoundedCornerShape(22.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.primaryBlue,
                    unfocusedBorderColor = palette.border,
                    focusedContainerColor = palette.panel2,
                    unfocusedContainerColor = palette.panel2,
                    focusedTextColor = palette.text,
                    unfocusedTextColor = palette.text
                ),
                modifier = Modifier.fillMaxWidth()
            )
            if (hasContactsPermission) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = !showInviteTab,
                        onClick = { showInviteTab = false },
                        label = { Text("Registered (${matchedList.size})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = palette.primaryBlue,
                            selectedLabelColor = Color.White,
                            containerColor = palette.panel2,
                            labelColor = palette.muted
                        )
                    )
                    if (inviteList.isNotEmpty()) {
                        FilterChip(
                            selected = showInviteTab,
                            onClick = { showInviteTab = true },
                            label = { Text("Invite (${inviteList.size})") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.primaryBlue,
                                selectedLabelColor = Color.White,
                                containerColor = palette.panel2,
                                labelColor = palette.muted
                            )
                        )
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 90.dp)
        ) {
            if (!hasContactsPermission) {
                item {
                    Surface(
                        color = palette.panel.copy(alpha = 0.84f),
                        shape = RoundedCornerShape(16.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, palette.accent.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Default.Sync, contentDescription = null, tint = palette.accent)
                                Text(
                                    text = "Auto-Sync Device Contacts",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.text,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "Allow Contacts access so KCHAT can automatically extract contacts from this device, save them in the local SQL store, and list only your registered KCHAT contacts.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.muted
                            )
                            Button(
                                onClick = onRequestContactsPermission,
                                colors = ButtonDefaults.buttonColors(containerColor = palette.primaryBlue, contentColor = Color.White),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().testTag("allow_contacts_permission_button")
                            ) {
                                Text("Allow & Auto-Sync Contacts", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else {
                item {
                    Text(
                        text = "SQL Auto-Sync · ${matchedList.size} registered on KCHAT (from ${sqlStorageStats.totalExtractedContacts.coerceAtLeast(deviceContacts.size)} device contacts)",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.accent,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
            }

            if (!showInviteTab) {
                if (matchedList.isNotEmpty()) {
                    item {
                        Text(
                            text = "Registered Accounts in Your Device Contacts",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.muted,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                        )
                    }
                    items(
                        items = matchedList,
                        key = { "match_${it.first.contactId}" },
                        contentType = { "registered_contact" }
                    ) { (dc, prof) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenPrivateChat(prof.userId) }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            KchatAvatar(
                                name = prof.username,
                                photoData = prof.photoData,
                                size = 48.dp,
                                showOnlineDot = true,
                                isOnline = prof.onlineStatus
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(dc.displayName, style = MaterialTheme.typography.titleMedium, color = palette.text)
                                Text(
                                    text = "@${prof.username} · ${dc.phoneNumber}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.accent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = { onStartCall(prof, "audio") }) {
                                Icon(Icons.Default.Call, contentDescription = "Audio Call", tint = palette.onlineGreen)
                            }
                            IconButton(onClick = { onStartCall(prof, "video") }) {
                                Icon(Icons.Default.Videocam, contentDescription = "Video Call", tint = palette.accent)
                            }
                        }
                        HorizontalDivider(color = palette.border.copy(alpha = 0.45f))
                    }
                } else if (hasContactsPermission) {
                    item {
                        TechGlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = if (syncingContacts) "Scanning device contacts..." else "No registered device contacts yet",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.text,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Only phone contacts from this specific device that have a registered KCHAT account appear here. New contacts added to your phone sync automatically.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.muted
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = onSyncNow,
                                        enabled = !syncingContacts,
                                        colors = ButtonDefaults.buttonColors(containerColor = palette.primaryBlue, contentColor = Color.White)
                                    ) {
                                        Text(if (syncingContacts) "Syncing..." else "Sync Contacts Now")
                                    }
                                    if (inviteList.isNotEmpty()) {
                                        OutlinedButton(onClick = { showInviteTab = true }) {
                                            Text("Invite (${inviteList.size})", color = palette.accent)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (inviteList.isNotEmpty()) {
                item {
                    Text(
                        text = "Unregistered Device Contacts",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.muted,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
                items(
                    items = inviteList,
                    key = { "inv_${it.contactId}" },
                    contentType = { "invite_contact" }
                ) { dc ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        KchatAvatar(name = dc.displayName, photoData = null, size = 44.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(dc.displayName, style = MaterialTheme.typography.titleSmall, color = palette.text)
                            Text(dc.phoneNumber, style = MaterialTheme.typography.bodySmall, color = palette.muted)
                        }
                        OutlinedButton(onClick = { onInvitePhoneContact(dc) }) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp), tint = palette.accent)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Invite", color = palette.accent)
                        }
                    }
                    HorizontalDivider(color = palette.border.copy(alpha = 0.45f))
                }
            }
        }
    }
}

private data class HomeChatListRow(
    val id: String,
    val targetId: String,
    val isGroup: Boolean,
    val displayName: String,
    val photoData: String?,
    val online: Boolean,
    val pinned: Boolean,
    val favorite: Boolean,
    val blocked: Boolean,
    val archived: Boolean = false,
    val unread: Boolean,
    val subtitle: String,
    val lastSenderIsMe: Boolean,
    val lastStatus: String,
    val memberCount: Int,
    val updatedAt: Timestamp?
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HomeChatRowItem(
    row: HomeChatListRow,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null
) {
    val palette = LocalKchatPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isSelected) palette.primaryBlue.copy(alpha = 0.14f) else Color.Transparent)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        KchatAvatar(
            name = row.displayName,
            photoData = row.photoData,
            size = 52.dp,
            showOnlineDot = true,
            isOnline = row.online,
            isGroup = row.isGroup
        )
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = row.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.text,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (row.pinned) {
                        Icon(
                            Icons.Default.PushPin,
                            contentDescription = "Pinned",
                            tint = palette.accent,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    if (row.favorite) {
                        Icon(
                            Icons.Default.Star,
                            contentDescription = "Favorite",
                            tint = Color(0xFFFACC15),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Text(
                    text = formatShortTime(row.updatedAt),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (row.unread) palette.accent else palette.muted
                )
            }
            Spacer(modifier = Modifier.height(3.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (!row.isGroup && row.lastSenderIsMe) {
                        DeliveryStatusTicks(row.lastStatus)
                    }
                    Text(
                        text = if (row.blocked) "Blocked contact" else row.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (row.blocked) palette.danger else palette.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (row.unread) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(palette.primaryBlue),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "1",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else if (row.isGroup) {
                    Text(
                        text = "${row.memberCount}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accent
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyHomePlaceholder(
    title: String,
    subtitle: String,
    actionLabel: String = "Get Started",
    onAction: () -> Unit
) {
    val palette = LocalKchatPalette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = palette.text
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.muted
        )
        Spacer(modifier = Modifier.height(16.dp))
        Surface(
            onClick = onAction,
            color = palette.primaryBlue,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.minimumInteractiveComponentSize()
        ) {
            Text(
                text = actionLabel,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 22.dp, vertical = 12.dp)
            )
        }
    }
}
