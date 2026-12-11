package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallMissed
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CallRecord
import com.example.data.ChannelItem
import com.example.data.ChatGroup
import com.example.data.ContactEntry
import com.example.data.KchatRepository
import com.example.data.PrivateChat
import com.example.data.PublicProfile
import com.example.data.StoryItem
import com.example.data.UserAccount
import com.example.ui.theme.LocalKchatPalette
import com.example.util.KchatLocalization

@Composable
fun HomeTabsPane(
    currentUserId: String,
    userAccount: UserAccount?,
    publicProfiles: List<PublicProfile>,
    contacts: List<ContactEntry>,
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
    onOpenSettings: () -> Unit,
    onToggleDnd: (Boolean) -> Unit,
    onStartCall: (PublicProfile, String) -> Unit,
    onOpenTextStoryComposer: () -> Unit,
    onOpenPhotoStoryComposer: () -> Unit,
    onOpenMyStatus: () -> Unit,
    onOpenStoryPrivacy: () -> Unit,
    onOpenStoryViewer: (StoryItem) -> Unit,
    onOpenCreateChannel: () -> Unit,
    onToggleFollowChannel: (ChannelItem) -> Unit,
    pendingOutboxCount: Int = 0,
    modifier: Modifier = Modifier
) {
    val palette = LocalKchatPalette.current
    val labels = remember(userAccount?.language) { KchatLocalization.forCode(userAccount?.language) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var chatFilter by remember { mutableStateOf("All") }
    var callFilter by remember { mutableStateOf("All") }

    val myProfile = remember(publicProfiles, currentUserId) {
        publicProfiles.firstOrNull { it.userId == currentUserId }
    }
    val profileByUid = remember(publicProfiles) { publicProfiles.associateBy { it.userId } }
    val contactByUid = remember(contacts) { contacts.associateBy { it.contactUid } }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = palette.bg,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    when (selectedTab) {
                        0 -> onOpenNewChatPicker()
                        1 -> onOpenNewGroupDialog()
                        2 -> onOpenNewChatPicker()
                        else -> onOpenTextStoryComposer()
                    }
                },
                containerColor = palette.accent,
                contentColor = Color(0xFF001419),
                shape = CircleShape,
                modifier = Modifier.testTag("home_fab")
            ) {
                Icon(
                    imageVector = when (selectedTab) {
                        1 -> Icons.Default.GroupAdd
                        2 -> Icons.Default.Call
                        else -> Icons.Default.Add
                    },
                    contentDescription = "Primary action"
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Top App Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.panel)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "KCHAT",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            letterSpacing = 2.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = palette.accent
                    )
                    if (pendingOutboxCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = palette.danger.copy(alpha = 0.2f),
                            modifier = Modifier.testTag("home_pending_outbox_badge")
                        ) {
                            Text(
                                text = "$pendingOutboxCount pending",
                                color = palette.danger,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = { onToggleDnd(!(userAccount?.dndMode ?: false)) },
                        modifier = Modifier.testTag("dnd_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (userAccount?.dndMode == true) Icons.Default.NotificationsOff else Icons.Default.Notifications,
                            contentDescription = "Toggle Do Not Disturb",
                            tint = if (userAccount?.dndMode == true) palette.danger else palette.muted
                        )
                    }
                    IconButton(
                        onClick = onOpenNewGroupDialog,
                        modifier = Modifier.testTag("top_new_group_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.GroupAdd,
                            contentDescription = "Create Group",
                            tint = palette.text
                        )
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Profile & Settings",
                            tint = palette.text
                        )
                    }
                }
            }

            // Search + KCHAT AI Entry Pill
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.panel)
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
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
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.accent,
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

                Surface(
                    onClick = onOpenAiAssistant,
                    shape = RoundedCornerShape(14.dp),
                    color = palette.panel2,
                    border = androidx.compose.foundation.BorderStroke(1.dp, palette.accent.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("kchat_ai_launcher")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        KchatAiOrb(size = 28.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = labels.askAiTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.accent,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Brainstorm, draft messages & save personal memories",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // 4-Tab Bar matching KCHAT
            val tabs = listOf(labels.tabChat, labels.tabGroup, labels.tabCall, labels.tabStories)
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = palette.panel,
                contentColor = palette.accent,
                indicator = { positions ->
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(positions[selectedTab]),
                        color = palette.accent
                    )
                }
            ) {
                tabs.forEachIndexed { idx, title ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = {
                            Text(
                                text = title,
                                fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Medium,
                                color = if (selectedTab == idx) palette.accent else palette.muted,
                                maxLines = 1
                            )
                        },
                        modifier = Modifier.testTag("tab_${title.lowercase()}")
                    )
                }
            }

            Box(modifier = Modifier.weight(1f)) {
                when (selectedTab) {
                    0 -> {
                        val baseFilters = listOf("All", "Unread", "Favorites", "Hidden")
                        val customTags = userAccount?.customLists.orEmpty()
                        val allFilters = baseFilters + customTags

                        Column(modifier = Modifier.fillMaxSize()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                allFilters.forEach { chip ->
                                    FilterChip(
                                        selected = chatFilter == chip,
                                        onClick = { chatFilter = chip },
                                        label = { Text(chip) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = palette.accent,
                                            selectedLabelColor = Color(0xFF001419),
                                            containerColor = palette.panel2,
                                            labelColor = palette.text
                                        )
                                    )
                                }
                            }

                            val mergedRows = remember(
                                privateChats, contacts, profileByUid, contactByUid,
                                currentUserId, searchQuery, chatFilter
                            ) {
                                val chatByPeer = mutableMapOf<String, PrivateChat>()
                                for (chat in privateChats) {
                                    val peer = chat.participantUids.firstOrNull { it != currentUserId }
                                    if (peer != null) chatByPeer[peer] = chat
                                }
                                val allPeerUids = (chatByPeer.keys + contacts.map { it.contactUid }).distinct()
                                allPeerUids.mapNotNull { peerUid ->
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

                                    if (searchQuery.isNotBlank() &&
                                        !displayName.contains(searchQuery, ignoreCase = true) &&
                                        !(chat?.lastMessageText?.contains(searchQuery, ignoreCase = true) == true)
                                    ) {
                                        return@mapNotNull null
                                    }

                                    when (chatFilter) {
                                        "Hidden" -> if (contact?.hidden != true) return@mapNotNull null
                                        "Favorites" -> if (contact?.favorite != true || contact.hidden) return@mapNotNull null
                                        "Unread" -> if (!isUnread || contact?.hidden == true) return@mapNotNull null
                                        "All" -> if (contact?.hidden == true) return@mapNotNull null
                                        else -> if (contact?.listTag != chatFilter) return@mapNotNull null
                                    }

                                    val canViewProfile = when (profile?.whoCanViewProfile) {
                                        "nobody" -> false
                                        "contacts" -> contact != null
                                        else -> true
                                    }

                                    ChatRowModel(
                                        peerUid = peerUid,
                                        displayName = displayName,
                                        photoData = if (canViewProfile) (profile?.photoData ?: contact?.contactPhotoData) else null,
                                        online = profile?.onlineStatus == true,
                                        pinned = contact?.pinned == true,
                                        favorite = contact?.favorite == true,
                                        blocked = contact?.blocked == true,
                                        unread = isUnread,
                                        lastText = chat?.lastMessageText ?: if (canViewProfile) (contact?.contactAbout ?: "Tap to start chatting") else "Private profile",
                                        lastSenderIsMe = chat?.lastMessageSenderId == currentUserId,
                                        lastStatus = chat?.lastMessageStatus ?: "sent",
                                        updatedAt = chat?.updatedAt ?: contact?.updatedAt
                                    )
                                }.sortedWith(
                                    compareByDescending<ChatRowModel> { it.pinned }
                                        .thenByDescending { it.updatedAt?.toDate()?.time ?: 0L }
                                )
                            }

                            if (mergedRows.isEmpty()) {
                                EmptyHomePlaceholder(
                                    title = if (chatFilter == "All") "No conversations yet" else "No chats in $chatFilter",
                                    subtitle = "Tap + to find people on KCHAT and start messaging.",
                                    onAction = onOpenNewChatPicker
                                )
                            } else {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(bottom = 84.dp)
                                ) {
                                    items(mergedRows, key = { it.peerUid }) { row ->
                                        val isSelected = (activeTarget as? ChatTarget.Private)?.peerUid == row.peerUid
                                        PrivateChatRowItem(
                                            row = row,
                                            isSelected = isSelected,
                                            onClick = { onOpenPrivateChat(row.peerUid) }
                                        )
                                        HorizontalDivider(color = palette.border.copy(alpha = 0.5f))
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        val filteredGroups = remember(groups, searchQuery) {
                            groups.filter {
                                searchQuery.isBlank() || it.name.contains(searchQuery, ignoreCase = true)
                            }
                        }
                        if (filteredGroups.isEmpty()) {
                            EmptyHomePlaceholder(
                                title = "No groups yet",
                                subtitle = "Create a group to chat with multiple friends at once.",
                                onAction = onOpenNewGroupDialog
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(bottom = 84.dp)
                            ) {
                                items(filteredGroups, key = { it.id }) { group ->
                                    val isSelected = (activeTarget as? ChatTarget.Group)?.groupId == group.id
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(if (isSelected) palette.accent.copy(alpha = 0.12f) else Color.Transparent)
                                            .clickable { onOpenGroupChat(group.id) }
                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        KchatAvatar(
                                            name = group.name,
                                            photoData = null,
                                            size = 50.dp,
                                            isGroup = true
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = group.name,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = palette.text,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Text(
                                                    text = formatShortTime(group.updatedAt),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = palette.muted
                                                )
                                            }
                                            Text(
                                                text = if (group.lastMessageSenderName.isNotBlank()) {
                                                    "${group.lastMessageSenderName}: ${group.lastMessageText}"
                                                } else group.lastMessageText,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = palette.muted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${group.memberUids.size} members",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.accent
                                            )
                                        }
                                    }
                                    HorizontalDivider(color = palette.border.copy(alpha = 0.5f))
                                }
                            }
                        }
                    }

                    2 -> {
                        val filters = listOf("All", "Missed", "Incoming", "Outgoing")
                        Column(modifier = Modifier.fillMaxSize()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                filters.forEach { f ->
                                    FilterChip(
                                        selected = callFilter == f,
                                        onClick = { callFilter = f },
                                        label = { Text(f) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = palette.accent,
                                            selectedLabelColor = Color(0xFF001419),
                                            containerColor = palette.panel2,
                                            labelColor = palette.text
                                        )
                                    )
                                }
                            }

                            val filteredCalls = remember(calls, callFilter, currentUserId, searchQuery) {
                                calls.filter { c ->
                                    val otherName = if (c.callerId == currentUserId) c.calleeName else c.callerName
                                    val matchSearch = searchQuery.isBlank() || otherName.contains(searchQuery, ignoreCase = true)
                                    val matchFilter = when (callFilter) {
                                        "Missed" -> c.status == "missed"
                                        "Incoming" -> c.calleeId == currentUserId
                                        "Outgoing" -> c.callerId == currentUserId
                                        else -> true
                                    }
                                    matchSearch && matchFilter
                                }
                            }

                            if (filteredCalls.isEmpty()) {
                                EmptyHomePlaceholder(
                                    title = "No calls logged",
                                    subtitle = "Start an audio or video call from any chat.",
                                    onAction = onOpenNewChatPicker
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
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            KchatAvatar(
                                                name = peerName,
                                                photoData = peerProfile.photoData,
                                                size = 48.dp
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = peerName,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = if (call.status == "missed") palette.danger else palette.text
                                                )
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = when {
                                                            call.status == "missed" -> Icons.AutoMirrored.Filled.CallMissed
                                                            outgoing -> Icons.AutoMirrored.Filled.CallMade
                                                            else -> Icons.AutoMirrored.Filled.CallReceived
                                                        },
                                                        contentDescription = null,
                                                        tint = if (call.status == "missed") palette.danger else palette.onlineGreen,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    val dur = if (call.durationSeconds > 0L) {
                                                        " · ${call.durationSeconds / 60}m ${call.durationSeconds % 60}s"
                                                    } else ""
                                                    Text(
                                                        text = "${call.status.replaceFirstChar { it.uppercase() }}$dur · ${formatShortTime(call.createdAt)}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = palette.muted
                                                    )
                                                }
                                            }
                                            IconButton(onClick = { onStartCall(peerProfile, call.callType) }) {
                                                Icon(
                                                    imageVector = if (call.callType == "video") Icons.Default.Videocam else Icons.Default.Call,
                                                    contentDescription = "Call back",
                                                    tint = palette.accent
                                                )
                                            }
                                        }
                                        HorizontalDivider(color = palette.border.copy(alpha = 0.5f))
                                    }
                                }
                            }
                        }
                    }

                    3 -> {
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
                            onToggleFollowChannel = onToggleFollowChannel
                        )
                    }
                }
            }

            // Bottom Profile Strip
            HorizontalDivider(color = palette.border)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.panel)
                    .clickable(onClick = onOpenSettings)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .testTag("bottom_profile_strip"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                KchatAvatar(
                    name = userAccount?.username ?: "Me",
                    photoData = myProfile?.photoData,
                    size = 42.dp,
                    showOnlineDot = true,
                    isOnline = true
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = userAccount?.username?.ifBlank { "My Profile" } ?: "Loading...",
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = userAccount?.about ?: "Current mood · Available",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "Profile",
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.accent
                )
            }
        }
    }
}

private data class ChatRowModel(
    val peerUid: String,
    val displayName: String,
    val photoData: String?,
    val online: Boolean,
    val pinned: Boolean,
    val favorite: Boolean,
    val blocked: Boolean,
    val unread: Boolean,
    val lastText: String,
    val lastSenderIsMe: Boolean,
    val lastStatus: String,
    val updatedAt: com.google.firebase.Timestamp?
)

@Composable
private fun PrivateChatRowItem(
    row: ChatRowModel,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalKchatPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isSelected) palette.accent.copy(alpha = 0.12f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        KchatAvatar(
            name = row.displayName,
            photoData = row.photoData,
            size = 50.dp,
            showOnlineDot = true,
            isOnline = row.online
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
            Spacer(modifier = Modifier.height(2.dp))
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
                    if (row.lastSenderIsMe) {
                        DeliveryStatusTicks(row.lastStatus)
                    }
                    Text(
                        text = if (row.blocked) "Blocked contact" else row.lastText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (row.blocked) palette.danger else palette.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (row.unread) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(palette.accent)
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
            color = palette.accent,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.minimumInteractiveComponentSize()
        ) {
            Text(
                text = "Get Started",
                color = Color(0xFF001419),
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
            )
        }
    }
}
