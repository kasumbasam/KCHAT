package com.example.ui

import android.content.Intent
import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DataUsage
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.ChatGroup
import com.example.data.ContactEntry
import com.example.data.DeviceContactEntry
import com.example.data.GroupMessage
import com.example.data.PrivateChat
import com.example.data.PublicProfile
import com.example.data.SqlStorageStats
import com.example.data.UiState
import com.example.data.UserAccount
import com.example.ui.theme.KchatBubbleThemes
import com.example.ui.theme.KchatFontOption
import com.example.ui.theme.LocalKchatPalette
import com.example.util.DeviceDriverSnapshot
import com.example.util.KchatDriverCoordinator
import com.example.util.NetworkAdapterState
import com.example.util.SavedAccountSummary

enum class SettingsSection {
    HUB, PROFILE, PRIVACY, CHAT_SETTINGS, CHAT_FOLDERS, SOUNDS, AUTOMATION, GENERAL, DEVICES, BACKUP, SYSTEM_DRIVERS, SECURITY
}

@Composable
fun SettingsHubTabContent(
    userAccount: UserAccount?,
    myProfile: PublicProfile?,
    onOpenSection: (SettingsSection) -> Unit,
    onOpenMyQr: () -> Unit,
    onAddAnotherAccount: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalKchatPalette.current
    var showSearch by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    val primaryRows = remember {
        listOf(
            SettingsMenuRowData(SettingsSection.PROFILE, "Account", "Privacy, security, change number", Icons.Default.Person),
            SettingsMenuRowData(SettingsSection.CHAT_SETTINGS, "Chats", "Theme, wallpapers, chat history", Icons.AutoMirrored.Filled.Chat),
            SettingsMenuRowData(SettingsSection.SOUNDS, "Notifications", "Message, group & call tones", Icons.Default.Notifications),
            SettingsMenuRowData(SettingsSection.BACKUP, "Storage and Data", "Network usage, backups & export", Icons.Default.DataUsage),
            SettingsMenuRowData(SettingsSection.PRIVACY, "App Lock", "Lock KCHAT with PIN & privacy", Icons.Default.Lock),
            SettingsMenuRowData(SettingsSection.GENERAL, "Language", "Language, app icon & browser", Icons.Default.Language),
            SettingsMenuRowData(SettingsSection.SECURITY, "Help", "Recovery code, linked devices & FAQ", Icons.AutoMirrored.Filled.HelpOutline)
        )
    }

    val extraRows = remember {
        listOf(
            SettingsMenuRowData(SettingsSection.SYSTEM_DRIVERS, "Network & Drivers", "Live adapters, outbox sync & hardware", Icons.Default.Router),
            SettingsMenuRowData(SettingsSection.CHAT_FOLDERS, "Chat Folders", "Organize Work, Family & VIP tabs", Icons.AutoMirrored.Filled.List),
            SettingsMenuRowData(SettingsSection.AUTOMATION, "Chat Automation (AI Bot)", "Auto-reply persona & targets", Icons.Default.SmartToy),
            SettingsMenuRowData(SettingsSection.DEVICES, "Linked & Trusted Devices", "Remembered account & active sessions", Icons.Default.Devices)
        )
    }

    val filteredPrimary = remember(primaryRows, searchQuery) {
        if (searchQuery.isBlank()) primaryRows
        else primaryRows.filter {
            it.title.contains(searchQuery, ignoreCase = true) ||
                it.subtitle.contains(searchQuery, ignoreCase = true)
        }
    }
    val filteredExtra = remember(extraRows, searchQuery) {
        if (searchQuery.isBlank()) extraRows
        else extraRows.filter {
            it.title.contains(searchQuery, ignoreCase = true) ||
                it.subtitle.contains(searchQuery, ignoreCase = true)
        }
    }

    Column(
        modifier = modifier.fillMaxSize()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.panel.copy(alpha = 0.78f))
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineMedium,
                color = palette.text,
                fontWeight = FontWeight.Bold
            )
            IconButton(
                onClick = { showSearch = !showSearch; if (!showSearch) searchQuery = "" },
                modifier = Modifier.testTag("settings_search_toggle")
            ) {
                Icon(Icons.Default.Search, contentDescription = "Search settings", tint = palette.text)
            }
        }

        if (showSearch) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search settings...", color = palette.muted) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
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
                    .background(palette.panel.copy(alpha = 0.78f))
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            item {
                TechGlassCard(
                    highlighted = true,
                    onClick = { onOpenSection(SettingsSection.PROFILE) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        KchatAvatar(
                            name = userAccount?.username ?: "Me",
                            photoData = myProfile?.photoData,
                            size = 58.dp,
                            showOnlineDot = true,
                            isOnline = true
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = userAccount?.username?.ifBlank { "KCHAT User" } ?: "KCHAT User",
                                style = MaterialTheme.typography.titleLarge,
                                color = palette.text,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Online",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.onlineGreen,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        IconButton(
                            onClick = onOpenMyQr,
                            modifier = Modifier.testTag("settings_qr_button")
                        ) {
                            Icon(Icons.Default.QrCode2, contentDescription = "My QR Code", tint = palette.accent)
                        }
                    }
                }
            }

            items(filteredPrimary, key = { it.section.name }) { item ->
                SettingsHubRowItem(data = item, onClick = { onOpenSection(item.section) })
            }

            if (filteredExtra.isNotEmpty()) {
                item {
                    HorizontalDivider(color = palette.border, modifier = Modifier.padding(vertical = 4.dp))
                }
                items(filteredExtra, key = { it.section.name }) { item ->
                    SettingsHubRowItem(data = item, onClick = { onOpenSection(item.section) })
                }
            }

            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onAddAnotherAccount,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primaryBlue, contentColor = Color.White),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("switch_phone_account_button")
                    ) {
                        Icon(Icons.Default.AccountCircle, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Switch Phone Number", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onSignOut,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, tint = palette.danger)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Sign Out", color = palette.danger, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

private data class SettingsMenuRowData(
    val section: SettingsSection,
    val title: String,
    val subtitle: String,
    val icon: ImageVector
)

@Composable
private fun SettingsHubRowItem(
    data: SettingsMenuRowData,
    onClick: () -> Unit
) {
    val palette = LocalKchatPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Icon(
            imageVector = data.icon,
            contentDescription = null,
            tint = if (data.section == SettingsSection.PRIVACY) palette.onlineGreen else palette.primaryBlue,
            modifier = Modifier.size(24.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = data.title,
                style = MaterialTheme.typography.titleMedium,
                color = palette.text
            )
            Text(
                text = data.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = palette.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ProfileSettingsScreen(
    initialSection: SettingsSection = SettingsSection.HUB,
    userAccount: UserAccount?,
    myProfile: PublicProfile?,
    contacts: List<ContactEntry>,
    privateChats: List<PrivateChat>,
    groups: List<ChatGroup>,
    currentUserId: String,
    generatedRecoveryCode: String?,
    appLockEnabled: Boolean,
    screenSecurityEnabled: Boolean,
    enterToSend: Boolean,
    savedAccounts: List<SavedAccountSummary>,
    hasNotificationPermission: Boolean,
    onBack: () -> Unit,
    onUpdateProfile: (String, String, String, String?, Boolean) -> Unit,
    onUpdateUserPreferences: (Map<String, Any>, String?) -> Unit,
    onSetAppLock: (Boolean, String) -> Unit,
    onSetScreenSecurity: (Boolean) -> Unit,
    onSetEnterToSend: (Boolean) -> Unit,
    onApplyAppIcon: (String) -> Unit,
    onOpenTestUrl: (String) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onAddAnotherAccount: () -> Unit,
    onSwitchSavedAccount: (SavedAccountSummary) -> Unit = { onAddAnotherAccount() },
    onGenerateRecoveryCode: () -> Unit,
    onClearRecoveryCode: () -> Unit,
    onUnblockContact: (ContactEntry) -> Unit,
    onOpenMyQr: () -> Unit,
    onSignOut: () -> Unit,
    onSignOutAndForgetDevice: () -> Unit = onSignOut,
    onDeleteAccount: () -> Unit,
    rememberAccountAndDevice: Boolean = true,
    trustedDeviceLabel: String = "",
    onSetRememberAccountAndDevice: (Boolean) -> Unit = {},
    onRemoveLinkedDevice: (String) -> Unit = {},
    sqlStorageStats: SqlStorageStats = SqlStorageStats(),
    networkState: NetworkAdapterState = NetworkAdapterState(),
    driverSnapshot: DeviceDriverSnapshot? = null,
    pendingOutboxCount: Int = 0,
    isFlushingOutbox: Boolean = false,
    adaptiveMediaEnabled: Boolean = true,
    onRefreshAndFlush: () -> Unit = {},
    onSetAdaptiveMediaEnabled: (Boolean) -> Unit = {}
) {
    val palette = LocalKchatPalette.current
    val context = LocalContext.current
    var section by remember(initialSection) { mutableStateOf(initialSection) }
    var confirmDelete by remember { mutableStateOf(false) }
    var showSetPinDialog by remember { mutableStateOf(false) }

    BackHandler {
        if (section != SettingsSection.HUB && initialSection == SettingsSection.HUB) {
            section = SettingsSection.HUB
        } else {
            onBack()
        }
    }

    KchatTechAmbientBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            if (section != SettingsSection.HUB) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.panel.copy(alpha = 0.82f))
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            if (initialSection == SettingsSection.HUB) section = SettingsSection.HUB else onBack()
                        },
                        modifier = Modifier.testTag("settings_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = palette.text)
                    }
                    Text(
                        text = when (section) {
                            SettingsSection.HUB -> "Settings"
                            SettingsSection.PROFILE -> "Account & Profile"
                            SettingsSection.PRIVACY -> "App Lock & Privacy"
                            SettingsSection.CHAT_SETTINGS -> "Chat Settings & Fonts"
                            SettingsSection.CHAT_FOLDERS -> "Chat Folders"
                            SettingsSection.SOUNDS -> "Notifications & Voice FX"
                            SettingsSection.AUTOMATION -> "Chat Automation (AI Bot)"
                            SettingsSection.GENERAL -> "Language & General"
                            SettingsSection.DEVICES -> "Linked Devices"
                            SettingsSection.BACKUP -> "Storage, Data & Backups"
                            SettingsSection.SYSTEM_DRIVERS -> "Network Adapters & Drivers"
                            SettingsSection.SECURITY -> "Help & Account Security"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.text,
                        fontWeight = FontWeight.Bold
                    )
                }
                HorizontalDivider(color = palette.border)
            }

            when (section) {
                SettingsSection.HUB -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(palette.panel.copy(alpha = 0.82f))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = palette.text)
                        }
                        Text("KCHAT Settings", style = MaterialTheme.typography.titleLarge, color = palette.text)
                    }
                    SettingsHubTabContent(
                        userAccount = userAccount,
                        myProfile = myProfile,
                        onOpenSection = { section = it },
                        onOpenMyQr = onOpenMyQr,
                        onAddAnotherAccount = onAddAnotherAccount,
                        onSignOut = onSignOut
                    )
                }

            SettingsSection.PROFILE -> {
                var name by remember(userAccount?.username) { mutableStateOf(userAccount?.username.orEmpty()) }
                var about by remember(userAccount?.about) { mutableStateOf(userAccount?.about.orEmpty()) }
                var phone by remember(userAccount?.phoneNumber) { mutableStateOf(userAccount?.phoneNumber.orEmpty()) }
                var newPhotoData by remember(myProfile?.photoData) { mutableStateOf<String?>(null) }
                var clearPhoto by remember { mutableStateOf(false) }
                var editingAbout by remember { mutableStateOf(false) }
                var confirmDelete by remember { mutableStateOf(false) }

                val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
                    if (uri != null) {
                        newPhotoData = MediaCodecHelper.compressImageUriToDataUri(context, uri, maxBytes = 250_000)
                        clearPhoto = false
                        onUpdateProfile(name, about, phone, newPhotoData, false)
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Large Profile Photo & Camera Overlay
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(contentAlignment = Alignment.BottomEnd) {
                            KchatAvatar(
                                name = name.ifBlank { "K" },
                                photoData = if (clearPhoto) null else (newPhotoData ?: myProfile?.photoData),
                                size = 110.dp,
                                showOnlineDot = false
                            )
                            IconButton(
                                onClick = { avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(palette.primaryBlue)
                                    .border(2.dp, palette.bg, CircleShape)
                            ) {
                                Icon(Icons.Default.CameraAlt, contentDescription = "Change Photo", tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    // Name, Verification Badge & Online Status
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                        ) {
                            Text(
                                text = name.ifBlank { "KCHAT User" },
                                style = MaterialTheme.typography.headlineSmall,
                                color = palette.text,
                                fontWeight = FontWeight.Bold
                            )
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = "Verified",
                                tint = palette.primaryBlue,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(palette.onlineGreen)
                            )
                            Text(
                                text = "Online",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.onlineGreen,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    // Editable Bio / About Section Card
                    Surface(
                        color = palette.panel,
                        shape = RoundedCornerShape(14.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, palette.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            if (editingAbout) {
                                OutlinedTextField(
                                    value = about,
                                    onValueChange = { if (it.length <= 200) about = it },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = {
                                    editingAbout = false
                                    onUpdateProfile(name, about, phone, newPhotoData, clearPhoto)
                                }) {
                                    Text("Save", color = palette.accent, fontWeight = FontWeight.Bold)
                                }
                            } else {
                                Text(
                                    text = about.ifBlank { "Let's chat on KCHAT 💙" },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.text,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { editingAbout = true }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit Bio", tint = palette.accent, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }

                    // Settings Options List matching Screenshot
                    Surface(
                        color = palette.panel,
                        shape = RoundedCornerShape(16.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, palette.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            // 1. Account Information
                            SettingsHubRowItem(
                                data = SettingsMenuRowData(
                                    section = SettingsSection.PROFILE,
                                    title = "Account Information",
                                    subtitle = "Phone: ${phone.ifBlank { "+256 783 123 456" }}",
                                    icon = Icons.Default.Person
                                ),
                                onClick = {}
                            )
                            HorizontalDivider(color = palette.border.copy(alpha = 0.5f))

                            // 2. Privacy & Security
                            SettingsHubRowItem(
                                data = SettingsMenuRowData(
                                    section = SettingsSection.PRIVACY,
                                    title = "Privacy & Security",
                                    subtitle = "Last seen, profile photo, stories",
                                    icon = Icons.Default.Lock
                                ),
                                onClick = { section = SettingsSection.PRIVACY }
                            )
                            HorizontalDivider(color = palette.border.copy(alpha = 0.5f))

                            // 3. Notifications
                            SettingsHubRowItem(
                                data = SettingsMenuRowData(
                                    section = SettingsSection.SOUNDS,
                                    title = "Notifications",
                                    subtitle = "Messages, calls, groups",
                                    icon = Icons.Default.Notifications
                                ),
                                onClick = { section = SettingsSection.SOUNDS }
                            )
                            HorizontalDivider(color = palette.border.copy(alpha = 0.5f))

                            // 4. Chat Theme
                            SettingsHubRowItem(
                                data = SettingsMenuRowData(
                                    section = SettingsSection.CHAT_SETTINGS,
                                    title = "Chat Theme",
                                    subtitle = "Obsidian Blue",
                                    icon = Icons.AutoMirrored.Filled.Chat
                                ),
                                onClick = { section = SettingsSection.CHAT_SETTINGS }
                            )
                            HorizontalDivider(color = palette.border.copy(alpha = 0.5f))

                            // 5. Wallpaper
                            SettingsHubRowItem(
                                data = SettingsMenuRowData(
                                    section = SettingsSection.CHAT_SETTINGS,
                                    title = "Wallpaper",
                                    subtitle = "Change chat wallpaper",
                                    icon = Icons.Default.Image
                                ),
                                onClick = { section = SettingsSection.CHAT_SETTINGS }
                            )
                            HorizontalDivider(color = palette.border.copy(alpha = 0.5f))

                            // 6. App Lock (with Switch)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSetAppLock(!appLockEnabled, if (!appLockEnabled) "1234" else "") }
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Icon(Icons.Default.Security, contentDescription = null, tint = palette.primaryBlue, modifier = Modifier.size(24.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(text = "App Lock", style = MaterialTheme.typography.titleMedium, color = palette.text)
                                    Text(text = "Lock KCHAT with PIN", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                                }
                                androidx.compose.material3.Switch(
                                    checked = appLockEnabled,
                                    onCheckedChange = { onSetAppLock(it, if (it) "1234" else "") }
                                )
                            }
                            HorizontalDivider(color = palette.border.copy(alpha = 0.5f))

                            // 7. Data & Storage
                            SettingsHubRowItem(
                                data = SettingsMenuRowData(
                                    section = SettingsSection.BACKUP,
                                    title = "Data & Storage",
                                    subtitle = "Manage storage and data usage",
                                    icon = Icons.Default.DataUsage
                                ),
                                onClick = { section = SettingsSection.BACKUP }
                            )
                            HorizontalDivider(color = palette.border.copy(alpha = 0.5f))

                            // 8. About KCHAT
                            SettingsHubRowItem(
                                data = SettingsMenuRowData(
                                    section = SettingsSection.SECURITY,
                                    title = "About KCHAT",
                                    subtitle = "Version 1.0.0",
                                    icon = Icons.AutoMirrored.Filled.HelpOutline
                                ),
                                onClick = {}
                            )
                        }
                    }

                    // Bottom Log Out and Delete Account Buttons matching screenshot
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = onSignOut,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("log_out_profile_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, tint = palette.text)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Log Out", color = palette.text, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = { confirmDelete = true },
                            colors = ButtonDefaults.buttonColors(containerColor = palette.primaryBlue, contentColor = Color.White),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("delete_account_profile_button")
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Delete Account", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                if (confirmDelete) {
                    AlertDialog(
                        onDismissRequest = { confirmDelete = false },
                        title = { Text("Delete Account") },
                        text = { Text("Are you sure you want to delete your KCHAT account and all associated data permanently? This action cannot be undone.") },
                        confirmButton = {
                            Button(
                                onClick = {
                                    confirmDelete = false
                                    onDeleteAccount()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = palette.danger)
                            ) { Text("Delete") }
                        },
                        dismissButton = {
                            TextButton(onClick = { confirmDelete = false }) { Text("Cancel") }
                        }
                    )
                }
            }

            SettingsSection.CHAT_SETTINGS -> {
                val isLight = userAccount?.theme == "light"
                val currentFont = userAccount?.font ?: "sans"
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    PrivacySwitchRow(
                        title = "Enter Key Sends Message",
                        subtitle = "Send immediately with keyboard Enter/Send action",
                        checked = enterToSend,
                        onCheckedChange = onSetEnterToSend
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(palette.panel).padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Light Theme", style = MaterialTheme.typography.titleMedium, color = palette.text)
                            Text("Switch between Midnight Navy and Crisp Light", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                        }
                        Switch(
                            checked = isLight,
                            onCheckedChange = { checked ->
                                onUpdateUserPreferences(
                                    mapOf("theme" to if (checked) "light" else "dark"),
                                    "Theme updated"
                                )
                            }
                        )
                    }

                    Text("KCHAT Font Style", style = MaterialTheme.typography.titleMedium, color = palette.text)
                    KchatFontOption.entries.forEach { opt ->
                        val selected = currentFont == opt.key
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) palette.primaryBlue.copy(alpha = 0.18f) else palette.panel)
                                .border(1.dp, if (selected) palette.primaryBlue else palette.border, RoundedCornerShape(12.dp))
                                .clickable {
                                    onUpdateUserPreferences(mapOf("font" to opt.key), "Font set to ${opt.displayName}")
                                }
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = opt.displayName,
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = opt.fontFamily),
                                    color = palette.text
                                )
                                Text(
                                    text = "The quick cyan wave chats cleanly.",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = opt.fontFamily),
                                    color = palette.muted
                                )
                            }
                            if (selected) {
                                Icon(Icons.Default.Check, contentDescription = "Selected", tint = palette.accent)
                            }
                        }
                    }
                }
            }

            SettingsSection.PRIVACY -> {
                val acc = userAccount
                val blocked = contacts.filter { it.blocked }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(palette.panel).padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text("App Lock (4-Digit PIN)", style = MaterialTheme.typography.titleSmall, color = palette.text)
                            Text(
                                if (appLockEnabled) "Enabled — PIN required when opening KCHAT" else "Protect KCHAT with a 4-digit passcode",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.muted
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (appLockEnabled) {
                                TextButton(onClick = { showSetPinDialog = true }) { Text("PIN") }
                            }
                            Switch(
                                checked = appLockEnabled,
                                onCheckedChange = { enable ->
                                    if (enable) {
                                        showSetPinDialog = true
                                    } else {
                                        onSetAppLock(false, "")
                                    }
                                }
                            )
                        }
                    }

                    PrivacySwitchRow(
                        title = "Screen Security (Block Screenshots)",
                        subtitle = "Prevent screenshots and screen recording inside KCHAT",
                        checked = screenSecurityEnabled,
                        onCheckedChange = onSetScreenSecurity
                    )

                    PrivacyAudienceRow(
                        label = "Who Can Send Messages",
                        value = acc?.whoCanSendMessages ?: "everyone",
                        options = listOf("everyone" to "Everyone", "contacts" to "Contacts Only"),
                        onSelect = { onUpdateUserPreferences(mapOf("whoCanSendMessages" to it), null) }
                    )
                    PrivacyAudienceRow(
                        label = "Who Can View Profile",
                        value = acc?.whoCanViewProfile ?: "everyone",
                        onSelect = { onUpdateUserPreferences(mapOf("whoCanViewProfile" to it), null) }
                    )
                    PrivacyAudienceRow(
                        label = "Who Can Add To Groups (up to 5,000)",
                        value = acc?.whoCanAddToGroups ?: "everyone",
                        onSelect = { onUpdateUserPreferences(mapOf("whoCanAddToGroups" to it), null) }
                    )
                    PrivacyAudienceRow(
                        label = "Who Can Invite",
                        value = acc?.whoCanInvite ?: "everyone",
                        onSelect = { onUpdateUserPreferences(mapOf("whoCanInvite" to it), null) }
                    )
                    PrivacyAudienceRow(
                        label = "Last Seen & Online",
                        value = acc?.privacyLastSeen ?: "everyone",
                        onSelect = { onUpdateUserPreferences(mapOf("privacyLastSeen" to it, "privacyOnline" to it), null) }
                    )
                    PrivacyAudienceRow(
                        label = "Profile Photo",
                        value = acc?.privacyPhoto ?: "everyone",
                        onSelect = { onUpdateUserPreferences(mapOf("privacyPhoto" to it), null) }
                    )
                    PrivacyAudienceRow(
                        label = "About",
                        value = acc?.privacyAbout ?: "everyone",
                        onSelect = { onUpdateUserPreferences(mapOf("privacyAbout" to it), null) }
                    )
                    PrivacySwitchRow(
                        title = "Read Receipts",
                        subtitle = "Let others see blue double ticks",
                        checked = acc?.readReceipts ?: true,
                        onCheckedChange = { onUpdateUserPreferences(mapOf("readReceipts" to it), null) }
                    )
                    PrivacySwitchRow(
                        title = "Anti-Revoke Protection",
                        subtitle = "Keep deleted-for-everyone message text visible locally",
                        checked = acc?.antiRevoke ?: false,
                        onCheckedChange = { onUpdateUserPreferences(mapOf("antiRevoke" to it), null) }
                    )
                    PrivacySwitchRow(
                        title = "Do Not Disturb",
                        subtitle = "Mute contact online pop-up alerts",
                        checked = acc?.dndMode ?: false,
                        onCheckedChange = { onUpdateUserPreferences(mapOf("dndMode" to it), null) }
                    )

                    Text("Default Disappearing Timer", style = MaterialTheme.typography.titleMedium, color = palette.text)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        listOf(0L to "Off", 3600L to "1 hour", 86400L to "24 hours", 604800L to "7 days").forEach { (sec, lbl) ->
                            FilterChip(
                                selected = (acc?.defaultDisappearingSeconds ?: 0L) == sec,
                                onClick = { onUpdateUserPreferences(mapOf("defaultDisappearingSeconds" to sec), "Timer updated") },
                                label = { Text(lbl) }
                            )
                        }
                    }

                    Text("Blocked Contacts (${blocked.size})", style = MaterialTheme.typography.titleMedium, color = palette.text)
                    blocked.forEach { entry ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(palette.panel).padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(entry.contactUsername, color = palette.text)
                            TextButton(onClick = { onUnblockContact(entry) }) {
                                Text("Unblock", color = palette.accent)
                            }
                        }
                    }
                }
            }

            SettingsSection.CHAT_FOLDERS -> {
                var newTag by remember { mutableStateOf("") }
                val lists = userAccount?.customLists.orEmpty()
                Column(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "Create custom chat folders (e.g. Work, Family, VIP) to organize chats on Home.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.muted
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newTag,
                            onValueChange = { if (it.length <= 30) newTag = it },
                            placeholder = { Text("Folder name") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                val clean = newTag.trim()
                                if (clean.isNotEmpty() && !lists.contains(clean)) {
                                    onUpdateUserPreferences(mapOf("customLists" to (lists + clean).take(20)), "Folder created")
                                    newTag = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = palette.primaryBlue, contentColor = Color.White)
                        ) { Text("Add") }
                    }
                    lists.forEach { tag ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(palette.panel).padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(tag, color = palette.text)
                            IconButton(onClick = {
                                onUpdateUserPreferences(mapOf("customLists" to lists.filter { it != tag }), "Folder removed")
                            }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete folder", tint = palette.danger)
                            }
                        }
                    }
                }
            }

            SettingsSection.SOUNDS -> {
                SoundAndVoiceSettingsSection(
                    userAccount = userAccount,
                    onUpdateUserPreferences = onUpdateUserPreferences,
                    onRequestNotificationPermission = onRequestNotificationPermission,
                    hasNotificationPermission = hasNotificationPermission
                )
            }

            SettingsSection.AUTOMATION -> {
                ChatAutomationSection(
                    userAccount = userAccount,
                    privateChats = privateChats,
                    groups = groups,
                    currentUserId = currentUserId,
                    onUpdateUserPreferences = onUpdateUserPreferences
                )
            }

            SettingsSection.GENERAL -> {
                GeneralSettingsSection(
                    userAccount = userAccount,
                    savedAccounts = savedAccounts,
                    currentUserId = currentUserId,
                    enterToSend = enterToSend,
                    onEnterToSendChange = onSetEnterToSend,
                    rememberAccountAndDevice = rememberAccountAndDevice,
                    onRememberAccountAndDeviceChange = onSetRememberAccountAndDevice,
                    trustedDeviceLabel = trustedDeviceLabel,
                    onUpdateUserPreferences = onUpdateUserPreferences,
                    onUpdateProfileQuick = { uname, ph ->
                        onUpdateProfile(
                            uname.ifBlank { userAccount?.username ?: "KCHAT User" },
                            userAccount?.about ?: "",
                            ph,
                            null,
                            false
                        )
                    },
                    onApplyAppIcon = onApplyAppIcon,
                    onOpenTestUrl = onOpenTestUrl,
                    onAddAnotherAccount = onAddAnotherAccount,
                    onSwitchSavedAccount = onSwitchSavedAccount
                )
            }

            SettingsSection.DEVICES -> {
                val fallbackLabel = trustedDeviceLabel.ifBlank { "KCHAT Android · Active Now" }
                val devices = userAccount?.linkedDevices?.takeIf { it.isNotEmpty() } ?: listOf(fallbackLabel)
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TechGlassCard(highlighted = rememberAccountAndDevice, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = "Always Remember Account & Device",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.text,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (rememberAccountAndDevice) {
                                        "Trusted: ${trustedDeviceLabel.ifBlank { "This Android device" }} stays signed in automatically"
                                    } else {
                                        "Auto-resume disabled — login confirmation required when signed out"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.muted
                                )
                            }
                            Switch(
                                checked = rememberAccountAndDevice,
                                onCheckedChange = onSetRememberAccountAndDevice,
                                modifier = Modifier.testTag("remember_account_devices_switch")
                            )
                        }
                    }

                    Text(
                        text = "Synced Devices (${devices.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.accent,
                        fontWeight = FontWeight.Bold
                    )

                    devices.forEach { dev ->
                        val isThisDevice = trustedDeviceLabel.isNotBlank() && dev == trustedDeviceLabel
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.panel)
                                .border(
                                    1.dp,
                                    if (isThisDevice) palette.accent.copy(alpha = 0.55f) else palette.border,
                                    RoundedCornerShape(12.dp)
                                )
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                Icons.Default.Devices,
                                contentDescription = null,
                                tint = if (isThisDevice) palette.onlineGreen else palette.accent
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(dev, color = palette.text, style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    text = if (isThisDevice) "This device · Remembered & Active" else "Previously linked session",
                                    color = if (isThisDevice) palette.onlineGreen else palette.muted,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                            if (!isThisDevice) {
                                IconButton(onClick = { onRemoveLinkedDevice(dev) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Remove device", tint = palette.danger)
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = palette.border)

                    OutlinedButton(
                        onClick = onSignOutAndForgetDevice,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("forget_device_sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, tint = palette.danger)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Sign Out & Forget This Device", color = palette.danger, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            SettingsSection.BACKUP -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TechGlassCard(highlighted = true, modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = sqlStorageStats.engineName,
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.accent,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Saved Accounts on Device: ${sqlStorageStats.savedAccountsCount} · Extracted Contacts: ${sqlStorageStats.totalExtractedContacts} · Registered Matches: ${sqlStorageStats.registeredDeviceContactsCount}",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.text
                            )
                            if (sqlStorageStats.lastSyncTimestampMs > 0L) {
                                Text(
                                    text = "Last SQL Sync: ${android.text.format.DateFormat.format("MMM d, HH:mm", sqlStorageStats.lastSyncTimestampMs)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.muted
                                )
                            }
                        }
                    }
                    Text(
                        "Last export: ${userAccount?.lastBackupText ?: "Not backed up yet"}",
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.text
                    )
                    Text(
                        "Your KCHAT accounts, device-extracted registered contacts, messages, and settings are cached locally in the WAL relational SQL store and synced in real time with Cloud Firestore.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.muted
                    )
                    Button(
                        onClick = {
                            val summary = buildString {
                                appendLine("KCHAT Chat Backup Summary for ${userAccount?.username ?: "User"}")
                                appendLine("Contacts: ${contacts.size}")
                                appendLine("Registered Device Contacts: ${sqlStorageStats.registeredDeviceContactsCount}")
                                appendLine("Conversations: ${privateChats.size}")
                                privateChats.forEach { c ->
                                    appendLine("- ${c.participantNames.joinToString(" & ")}: ${c.lastMessageText}")
                                }
                            }
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                action = Intent.ACTION_SEND
                                putExtra(Intent.EXTRA_TEXT, summary)
                                type = "text/plain"
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Export KCHAT Summary"))
                            onUpdateUserPreferences(mapOf("lastBackupText" to "Exported on device"), "Backup exported")
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primaryBlue, contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Export Chat Summary") }
                }
            }

            SettingsSection.SYSTEM_DRIVERS -> {
                val resolvedSnapshot = driverSnapshot ?: remember(
                    networkState,
                    pendingOutboxCount,
                    screenSecurityEnabled,
                    appLockEnabled,
                    adaptiveMediaEnabled
                ) {
                    KchatDriverCoordinator.inspectSystemDrivers(
                        context = context,
                        networkState = networkState,
                        pendingOutboxCount = pendingOutboxCount,
                        screenSecurityEnabled = screenSecurityEnabled,
                        appLockEnabled = appLockEnabled,
                        adaptiveMediaEnabled = adaptiveMediaEnabled
                    )
                }
                SystemDriversScreenContent(
                    networkState = networkState,
                    driverSnapshot = resolvedSnapshot,
                    pendingOutboxCount = pendingOutboxCount,
                    isFlushingOutbox = isFlushingOutbox,
                    adaptiveMediaEnabled = adaptiveMediaEnabled,
                    onRefreshAndFlush = onRefreshAndFlush,
                    onSetAdaptiveMediaEnabled = onSetAdaptiveMediaEnabled
                )
            }

            SettingsSection.SECURITY -> {
                Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(
                        "Recovery Hint: ${userAccount?.recoveryCodeHint ?: "Not generated yet"}",
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.text
                    )
                    Button(
                        onClick = onGenerateRecoveryCode,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primaryBlue, contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Generate Account Recovery Code") }

                    HorizontalDivider(color = palette.border)
                    OutlinedButton(
                        onClick = { confirmDelete = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Delete My KCHAT Account", color = palette.danger)
                    }
                }
            }
        }
        }
    }

    if (generatedRecoveryCode != null) {
        AlertDialog(
            onDismissRequest = onClearRecoveryCode,
            title = { Text("Save Your Recovery Code") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Store this code safely offline:")
                    Text(generatedRecoveryCode, style = MaterialTheme.typography.titleLarge, color = palette.accent, fontWeight = FontWeight.Bold)
                }
            },
            confirmButton = { TextButton(onClick = onClearRecoveryCode) { Text("I Saved It") } }
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete Account?") },
            text = { Text("This deletes your KCHAT profile, contacts, and AI history and signs you out.") },
            confirmButton = {
                Button(
                    onClick = { confirmDelete = false; onDeleteAccount() },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.danger, contentColor = Color.White)
                ) { Text("Delete Permanently") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } }
        )
    }
    if (showSetPinDialog) {
        SetPinDialog(
            initialEnabled = appLockEnabled,
            onDismiss = { showSetPinDialog = false },
            onSavePin = { enabled, pin ->
                onSetAppLock(enabled, pin)
            }
        )
    }
}

@Composable
private fun PrivacyAudienceRow(
    label: String,
    value: String,
    options: List<Pair<String, String>> = listOf("everyone" to "Everyone", "contacts" to "Contacts", "nobody" to "Nobody"),
    onSelect: (String) -> Unit
) {
    val palette = LocalKchatPalette.current
    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(palette.panel).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(label, style = MaterialTheme.typography.titleSmall, color = palette.text)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { (k, l) ->
                FilterChip(selected = value == k, onClick = { onSelect(k) }, label = { Text(l) })
            }
        }
    }
}

@Composable
private fun PrivacySwitchRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val palette = LocalKchatPalette.current
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(palette.panel).padding(14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = palette.text)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = palette.muted)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun GroupInfoSheetDialog(
    group: ChatGroup,
    groupMessages: List<GroupMessage>,
    isMuted: Boolean,
    onDismiss: () -> Unit,
    onStartVoiceChat: () -> Unit,
    onOpenAddMembers: () -> Unit,
    onOpenMessageSearch: () -> Unit,
    onToggleMute: () -> Unit,
    onOpenThemeModal: () -> Unit,
    onUpdateGroupDetails: (name: String, description: String) -> Unit
) {
    val palette = LocalKchatPalette.current
    var showEditDetails by remember { mutableStateOf(false) }
    var showMediaSheet by remember { mutableStateOf(false) }
    val mediaCount = remember(groupMessages) {
        groupMessages.count { !it.mediaData.isNullOrBlank() || extractUrls(it.text).isNotEmpty() }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler(onBack = onDismiss)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.bg)
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            // Top bar matching screenshot 6
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.panel)
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("group_info_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = palette.text)
                }
                IconButton(onClick = { showEditDetails = true }) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit Group", tint = palette.accent)
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 28.dp)
            ) {
                // Hero Avatar + Name + Member Count + 4 Quick Action Circles
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(palette.panel)
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        KchatAvatar(
                            name = group.name,
                            photoData = null,
                            size = 86.dp,
                            isGroup = true
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = group.name,
                            style = MaterialTheme.typography.headlineSmall,
                            color = palette.text,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${group.memberUids.size} members",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.muted
                        )
                        Spacer(modifier = Modifier.height(18.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            GroupQuickCircleAction(
                                icon = Icons.Default.Call,
                                label = "Audio",
                                onClick = {
                                    onDismiss()
                                    onStartVoiceChat()
                                }
                            )
                            GroupQuickCircleAction(
                                icon = Icons.Default.Videocam,
                                label = "Voice Room",
                                onClick = {
                                    onDismiss()
                                    onStartVoiceChat()
                                }
                            )
                            GroupQuickCircleAction(
                                icon = Icons.Default.PersonAdd,
                                label = "Add",
                                onClick = {
                                    onDismiss()
                                    onOpenAddMembers()
                                }
                            )
                            GroupQuickCircleAction(
                                icon = Icons.Default.Search,
                                label = "Search",
                                onClick = {
                                    onDismiss()
                                    onOpenMessageSearch()
                                }
                            )
                        }
                    }
                    HorizontalDivider(color = palette.border)
                }

                // Group Description Row
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showEditDetails = true }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Group Description", style = MaterialTheme.typography.titleMedium, color = palette.text)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = group.description.ifBlank { "Tap to add a group description" },
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.muted
                            )
                        }
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = palette.muted)
                    }
                    HorizontalDivider(color = palette.border)
                }

                // Media, Links & Docs
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showMediaSheet = true }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Icon(Icons.Default.Image, contentDescription = null, tint = palette.primaryBlue)
                        Text("Media, Links & Docs", style = MaterialTheme.typography.titleMedium, color = palette.text, modifier = Modifier.weight(1f))
                        Text("$mediaCount", style = MaterialTheme.typography.bodyMedium, color = palette.muted)
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = palette.muted)
                    }
                    HorizontalDivider(color = palette.border.copy(alpha = 0.5f))
                }

                // Notifications Switch
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleMute() }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Icon(Icons.Default.Notifications, contentDescription = null, tint = palette.primaryBlue)
                        Text("Notifications", style = MaterialTheme.typography.titleMedium, color = palette.text, modifier = Modifier.weight(1f))
                        Text(if (isMuted) "Muted" else "On", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                        Switch(checked = !isMuted, onCheckedChange = { onToggleMute() })
                    }
                    HorizontalDivider(color = palette.border.copy(alpha = 0.5f))
                }

                // Chat Theme & Wallpaper Rows
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onDismiss()
                                onOpenThemeModal()
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Icon(Icons.Default.Palette, contentDescription = null, tint = palette.primaryBlue)
                        Text("Chat Theme", style = MaterialTheme.typography.titleMedium, color = palette.text, modifier = Modifier.weight(1f))
                        Text(
                            text = (group.theme ?: "default").replaceFirstChar { it.uppercase() },
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.muted
                        )
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = palette.muted)
                    }
                    HorizontalDivider(color = palette.border.copy(alpha = 0.5f))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onDismiss()
                                onOpenThemeModal()
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Icon(Icons.Default.Wallpaper, contentDescription = null, tint = palette.primaryBlue)
                        Text("Wallpaper", style = MaterialTheme.typography.titleMedium, color = palette.text, modifier = Modifier.weight(1f))
                        Text(
                            text = group.wallpaper?.ifBlank { "Default" }?.replaceFirstChar { it.uppercase() } ?: "Default",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.muted
                        )
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = palette.muted)
                    }
                    HorizontalDivider(color = palette.border)
                }

                // Encryption Card
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = palette.primaryBlue)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Encryption", style = MaterialTheme.typography.titleMedium, color = palette.text)
                            Text(
                                "Messages and calls are protected by KCHAT transport & App Check security.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.muted
                            )
                        }
                    }
                    HorizontalDivider(color = palette.border)
                }

                // Voice Room CTA + Members
                item {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = {
                                onDismiss()
                                onStartVoiceChat()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = palette.primaryBlue, contentColor = Color.White),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(50.dp)
                        ) {
                            Icon(Icons.Default.RecordVoiceOver, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (group.voiceChatActive) "Join Live Voice Chat" else "Start Group Voice Chat", fontWeight = FontWeight.Bold)
                        }
                        Text(
                            text = "Members (${group.memberNames.size} / 5,000)",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.text
                        )
                    }
                }

                items(group.memberNames) { memberName ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        KchatAvatar(name = memberName, photoData = null, size = 38.dp)
                        Text(memberName, style = MaterialTheme.typography.bodyLarge, color = palette.text)
                    }
                }
            }
        }
    }

    if (showEditDetails) {
        var nameInput by remember(group.name) { mutableStateOf(group.name) }
        var descInput by remember(group.description) { mutableStateOf(group.description) }
        AlertDialog(
            onDismissRequest = { showEditDetails = false },
            title = { Text("Edit Group Info") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { if (it.length <= 40) nameInput = it },
                        label = { Text("Group Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = descInput,
                        onValueChange = { if (it.length <= 300) descInput = it },
                        label = { Text("Group Description") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (nameInput.trim().length >= 2) {
                            onUpdateGroupDetails(nameInput.trim(), descInput.trim())
                            showEditDetails = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primaryBlue, contentColor = Color.White)
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showEditDetails = false }) { Text("Cancel") } }
        )
    }

    if (showMediaSheet) {
        val shared = remember(groupMessages) {
            groupMessages.filter { !it.mediaData.isNullOrBlank() || extractUrls(it.text).isNotEmpty() }
        }
        AlertDialog(
            onDismissRequest = { showMediaSheet = false },
            title = { Text("Media, Links & Docs (${shared.size})") },
            text = {
                if (shared.isEmpty()) {
                    Text("No photos, files, or links shared in this group yet.", color = palette.muted)
                } else {
                    LazyColumn(modifier = Modifier.height(220.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(shared, key = { it.id }) { m ->
                            Column(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(palette.panel2).padding(10.dp)
                            ) {
                                Text(m.senderName, style = MaterialTheme.typography.labelSmall, color = palette.accent)
                                Text(m.mediaName ?: m.text, style = MaterialTheme.typography.bodySmall, color = palette.text, maxLines = 2)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showMediaSheet = false }) { Text("Close") } }
        )
    }
}

@Composable
private fun GroupQuickCircleAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    val palette = LocalKchatPalette.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(palette.panel2)
                .border(1.dp, palette.border, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = palette.accent, modifier = Modifier.size(22.dp))
        }
        Text(label, style = MaterialTheme.typography.labelSmall, color = palette.muted)
    }
}

@Composable
fun QuickDialpadDialog(
    currentUserId: String,
    profiles: List<PublicProfile>,
    matchedPhoneContacts: Map<String, PublicProfile>,
    deviceContacts: List<DeviceContactEntry>,
    onDismiss: () -> Unit,
    onStartCall: (PublicProfile, String) -> Unit,
    onInvitePhoneNumber: (String) -> Unit
) {
    val palette = LocalKchatPalette.current
    var digits by remember { mutableStateOf("") }

    val matchingProfiles = remember(profiles, digits, currentUserId) {
        profiles.filter {
            it.userId != currentUserId &&
                (digits.isBlank() || it.username.contains(digits, ignoreCase = true))
        }.take(4)
    }

    val matchedByPhone = remember(deviceContacts, matchedPhoneContacts, digits) {
        if (digits.isBlank()) null
        else {
            val hitContact = deviceContacts.firstOrNull { c ->
                c.phoneNumber.filter { it.isDigit() }.contains(digits)
            }
            hitContact?.let { matchedPhoneContacts[it.contactId] }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("KCHAT Dialpad") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.panel2,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = digits.ifBlank { "Enter phone or pick contact" },
                            style = MaterialTheme.typography.titleLarge,
                            color = if (digits.isBlank()) palette.muted else palette.text
                        )
                        if (digits.isNotEmpty()) {
                            IconButton(onClick = { digits = digits.dropLast(1) }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = "Delete digit", tint = palette.muted)
                            }
                        }
                    }
                }

                if (matchedByPhone != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.primaryBlue.copy(alpha = 0.16f))
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("${matchedByPhone.username} is on KCHAT", color = palette.accent, style = MaterialTheme.typography.labelLarge)
                        IconButton(onClick = { onDismiss(); onStartCall(matchedByPhone, "audio") }) {
                            Icon(Icons.Default.Call, contentDescription = "Call", tint = palette.onlineGreen)
                        }
                    }
                } else if (digits.isBlank() && matchingProfiles.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                        matchingProfiles.forEach { p ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(palette.panel2)
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(p.username, style = MaterialTheme.typography.bodyMedium, color = palette.text)
                                Row {
                                    IconButton(onClick = { onDismiss(); onStartCall(p, "audio") }, modifier = Modifier.size(34.dp)) {
                                        Icon(Icons.Default.Call, contentDescription = "Voice Call", tint = palette.onlineGreen, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { onDismiss(); onStartCall(p, "video") }, modifier = Modifier.size(34.dp)) {
                                        Icon(Icons.Default.Videocam, contentDescription = "Video Call", tint = palette.accent, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                val keypad = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                    listOf("+", "0", "#")
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    keypad.forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            row.forEach { d ->
                                Surface(
                                    onClick = { if (digits.length < 18) digits += d },
                                    shape = CircleShape,
                                    color = palette.panel2,
                                    modifier = Modifier.size(54.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(d, style = MaterialTheme.typography.titleLarge, color = palette.text)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (matchedByPhone != null) {
                Button(
                    onClick = { onDismiss(); onStartCall(matchedByPhone, "audio") },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.onlineGreen, contentColor = Color.White)
                ) { Text("Call") }
            } else if (digits.length >= 4) {
                Button(
                    onClick = { onDismiss(); onInvitePhoneNumber(digits) },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primaryBlue, contentColor = Color.White)
                ) { Text("Invite via SMS") }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
fun NewChatPickerDialog(
    currentUserId: String,
    profiles: List<PublicProfile>,
    matchedPhoneContacts: Map<String, PublicProfile> = emptyMap(),
    deviceContacts: List<DeviceContactEntry> = emptyList(),
    onDismiss: () -> Unit,
    onSelectProfile: (PublicProfile) -> Unit,
    onInviteDeviceContact: (DeviceContactEntry) -> Unit = {}
) {
    val palette = LocalKchatPalette.current
    var query by remember { mutableStateOf("") }

    val matchedEntries = remember(deviceContacts, matchedPhoneContacts, query) {
        deviceContacts.mapNotNull { dc ->
            val p = matchedPhoneContacts[dc.contactId] ?: return@mapNotNull null
            if (p.userId == currentUserId) return@mapNotNull null
            if (query.isNotBlank() && !dc.displayName.contains(query, true) && !p.username.contains(query, true)) {
                return@mapNotNull null
            }
            dc to p
        }
    }

    val matchedUids = remember(matchedEntries) { matchedEntries.map { it.second.userId }.toSet() }
    val others = remember(profiles, matchedUids, currentUserId, query) {
        profiles.filter {
            it.userId != currentUserId &&
                it.userId !in matchedUids &&
                (query.isBlank() || it.username.contains(query, ignoreCase = true))
        }
    }

    val inviteEntries = remember(deviceContacts, matchedPhoneContacts, query) {
        deviceContacts.filter { dc ->
            matchedPhoneContacts[dc.contactId] == null &&
                (query.isBlank() || dc.displayName.contains(query, true) || dc.phoneNumber.contains(query))
        }.take(12)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Start New Chat") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Find KCHAT user or phone contact...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (matchedEntries.isEmpty() && others.isEmpty() && inviteEntries.isEmpty()) {
                    Text("No other KCHAT users or phone contacts found yet.", color = palette.muted)
                } else {
                    LazyColumn(modifier = Modifier.height(270.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (matchedEntries.isNotEmpty()) {
                            item {
                                Text("From Phone Contacts (On KCHAT)", style = MaterialTheme.typography.labelLarge, color = palette.accent)
                            }
                            items(matchedEntries, key = { "phone_${it.first.contactId}" }) { (dc, p) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(palette.primaryBlue.copy(alpha = 0.14f))
                                        .clickable { onSelectProfile(p); onDismiss() }
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    KchatAvatar(name = p.username, photoData = p.photoData, size = 40.dp, showOnlineDot = true, isOnline = p.onlineStatus)
                                    Column {
                                        Text(dc.displayName, color = palette.text, style = MaterialTheme.typography.titleSmall)
                                        Text("@${p.username} · ${dc.phoneNumber}", color = palette.accent, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                                    }
                                }
                            }
                        }

                        if (others.isNotEmpty()) {
                            item {
                                Text("KCHAT Users", style = MaterialTheme.typography.labelLarge, color = palette.muted)
                            }
                            items(others, key = { it.userId }) { p ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(palette.panel2)
                                        .clickable { onSelectProfile(p); onDismiss() }
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    KchatAvatar(name = p.username, photoData = p.photoData, size = 40.dp, showOnlineDot = true, isOnline = p.onlineStatus)
                                    Column {
                                        Text(p.username, color = palette.text, style = MaterialTheme.typography.titleSmall)
                                        Text(p.about, color = palette.muted, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                                    }
                                }
                            }
                        }

                        if (inviteEntries.isNotEmpty()) {
                            item {
                                Text("Invite to KCHAT", style = MaterialTheme.typography.labelLarge, color = palette.muted)
                            }
                            items(inviteEntries, key = { "inv_${it.contactId}" }) { dc ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(palette.panel2)
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(dc.displayName, color = palette.text, style = MaterialTheme.typography.titleSmall)
                                        Text(dc.phoneNumber, color = palette.muted, style = MaterialTheme.typography.bodySmall)
                                    }
                                    TextButton(onClick = { onInviteDeviceContact(dc) }) {
                                        Text("Invite", color = palette.accent)
                                    }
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
fun NewGroupDialog(
    currentUserId: String,
    profiles: List<PublicProfile>,
    onDismiss: () -> Unit,
    onCreateGroup: (String, List<PublicProfile>) -> Unit
) {
    val palette = LocalKchatPalette.current
    var name by remember { mutableStateOf("") }
    val selected = remember { mutableStateListOf<PublicProfile>() }
    val others = remember(profiles, currentUserId) { profiles.filter { it.userId != currentUserId } }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Group (Up to 5,000 Members)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 40) name = it },
                    label = { Text("Group Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Select Members (${selected.size} / 5,000)", style = MaterialTheme.typography.labelLarge, color = palette.muted)
                LazyColumn(modifier = Modifier.height(200.dp)) {
                    items(others, key = { it.userId }) { p ->
                        val isSel = selected.any { it.userId == p.userId }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (isSel) selected.removeAll { it.userId == p.userId } else selected.add(p)
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(checked = isSel, onCheckedChange = {
                                if (it) selected.add(p) else selected.removeAll { m -> m.userId == p.userId }
                            })
                            Text(p.username, color = palette.text)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreateGroup(name, selected.toList()); onDismiss() },
                enabled = name.trim().length >= 2,
                colors = ButtonDefaults.buttonColors(containerColor = palette.primaryBlue, contentColor = Color.White)
            ) { Text("Create Group") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun ContactInfoDialog(
    profile: PublicProfile,
    contact: ContactEntry?,
    customLists: List<String>,
    onDismiss: () -> Unit,
    onUpdateContact: (pinned: Boolean?, hidden: Boolean?, muted: Boolean?, favorite: Boolean?, blocked: Boolean?, listTag: String?, disappearingSec: Long?) -> Unit,
    onRemoveContact: () -> Unit,
    onStartCall: (PublicProfile, String) -> Unit = { _, _ -> },
    onOpenMessageSearch: () -> Unit = {}
) {
    val palette = LocalKchatPalette.current
    var isMuted by remember(contact?.muted) { mutableStateOf(contact?.muted == true) }
    var mediaVisibility by remember { mutableStateOf(true) }
    var disappearingOn by remember(contact?.disappearingSeconds) { mutableStateOf((contact?.disappearingSeconds ?: 0L) > 0L) }
    var chatLockOn by remember { mutableStateOf(false) }
    var isFavorite by remember(contact?.favorite) { mutableStateOf(contact?.favorite == true) }
    var isBlocked by remember(contact?.blocked) { mutableStateOf(contact?.blocked == true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.bg,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Contact Info", style = MaterialTheme.typography.titleLarge, color = palette.text, fontWeight = FontWeight.Bold)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Clear, contentDescription = "Close", tint = palette.text)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(520.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Profile Identity Header
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Box(contentAlignment = Alignment.BottomEnd) {
                        KchatAvatar(
                            name = profile.username,
                            photoData = profile.photoData,
                            size = 110.dp,
                            showOnlineDot = false
                        )
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(palette.onlineGreen)
                                .border(3.dp, palette.bg, CircleShape)
                        )
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                    ) {
                        Text(
                            text = profile.username,
                            style = MaterialTheme.typography.headlineSmall,
                            color = palette.text,
                            fontWeight = FontWeight.Bold
                        )
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "Verified",
                            tint = palette.primaryBlue,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Text(
                        text = "+256 789 123 456",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.muted
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(palette.onlineGreen)
                        )
                        Text(
                            text = if (profile.onlineStatus) "Online" else (profile.lastSeenLabel.ifBlank { "Offline" }),
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.onlineGreen,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        text = profile.about.ifBlank { "Always positive 😊" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.accent,
                        fontStyle = FontStyle.Italic
                    )
                }

                // Quick Actions (4 Buttons Row)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    QuickActionIconBtn(icon = Icons.AutoMirrored.Filled.Chat, label = "Message", onClick = onDismiss)
                    QuickActionIconBtn(icon = Icons.Default.Call, label = "Audio Call", onClick = { onDismiss(); onStartCall(profile, "audio") })
                    QuickActionIconBtn(icon = Icons.Default.Videocam, label = "Video Call", onClick = { onDismiss(); onStartCall(profile, "video") })
                    QuickActionIconBtn(icon = Icons.Default.Search, label = "Search", onClick = { onDismiss(); onOpenMessageSearch() })
                }

                // About Card
                Surface(
                    color = palette.panel,
                    shape = RoundedCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, palette.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("About", style = MaterialTheme.typography.titleSmall, color = palette.accent, fontWeight = FontWeight.Bold)
                        Text(profile.about.ifBlank { "Good vibes only 💙" }, style = MaterialTheme.typography.bodyMedium, color = palette.text)
                        Text("Last updated: Dec 13, 2026 at 9:24 AM", style = MaterialTheme.typography.labelSmall, color = palette.muted)
                    }
                }

                // Media, Links & Docs Card
                Surface(
                    color = palette.panel,
                    shape = RoundedCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, palette.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.Image, contentDescription = null, tint = palette.primaryBlue)
                                Text("Media, Links & Docs", style = MaterialTheme.typography.titleMedium, color = palette.text, fontWeight = FontWeight.Bold)
                            }
                            Text("124 >", style = MaterialTheme.typography.bodyMedium, color = palette.accent, fontWeight = FontWeight.Bold)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(modifier = Modifier.size(54.dp).clip(RoundedCornerShape(10.dp)).background(palette.panel2), contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Image, contentDescription = null, tint = palette.accent)
                            }
                            Box(modifier = Modifier.size(54.dp).clip(RoundedCornerShape(10.dp)).background(palette.panel2), contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Videocam, contentDescription = null, tint = palette.primaryBlue)
                            }
                            Box(modifier = Modifier.size(54.dp).clip(RoundedCornerShape(10.dp)).background(palette.panel2), contentAlignment = Alignment.Center) {
                                Text("PDF", color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                            }
                            Box(modifier = Modifier.size(54.dp).clip(RoundedCornerShape(10.dp)).background(palette.panel2), contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Image, contentDescription = null, tint = palette.accent)
                            }
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(palette.primaryBlue.copy(alpha = 0.3f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("+118", color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }

                // Settings & Toggles List Card
                Surface(
                    color = palette.panel,
                    shape = RoundedCornerShape(16.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, palette.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        // Notifications & Sounds
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Icon(Icons.Default.Notifications, contentDescription = null, tint = palette.primaryBlue, modifier = Modifier.size(24.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Notifications & Sounds", style = MaterialTheme.typography.titleMedium, color = palette.text)
                                Text("Custom tone: KCHAT Default", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                            }
                            Switch(checked = isMuted, onCheckedChange = { isMuted = it; onUpdateContact(null, null, it, null, null, null, null) })
                        }
                        HorizontalDivider(color = palette.border.copy(alpha = 0.5f))

                        // Media Visibility
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Icon(Icons.Default.Image, contentDescription = null, tint = palette.primaryBlue, modifier = Modifier.size(24.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Media Visibility", style = MaterialTheme.typography.titleMedium, color = palette.text)
                                Text("Show media in gallery", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                            }
                            Switch(checked = mediaVisibility, onCheckedChange = { mediaVisibility = it })
                        }
                        HorizontalDivider(color = palette.border.copy(alpha = 0.5f))

                        // Starred Messages
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable {}.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFFFACC15), modifier = Modifier.size(24.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Starred Messages", style = MaterialTheme.typography.titleMedium, color = palette.text)
                                Text("View bookmarked messages", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                            }
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = palette.muted)
                        }
                        HorizontalDivider(color = palette.border.copy(alpha = 0.5f))

                        // Encryption & Disappearing Messages
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable {}.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Icon(Icons.Default.Lock, contentDescription = null, tint = palette.onlineGreen, modifier = Modifier.size(24.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Encryption & Disappearing Messages", style = MaterialTheme.typography.titleMedium, color = palette.text)
                                Text("End-to-End Encrypted • Verify Code", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                            }
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = palette.muted)
                        }
                        HorizontalDivider(color = palette.border.copy(alpha = 0.5f))

                        // Disappearing Messages Switch
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Icon(Icons.Default.Timer, contentDescription = null, tint = palette.primaryBlue, modifier = Modifier.size(24.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Disappearing Messages", style = MaterialTheme.typography.titleMedium, color = palette.text)
                                Text(if (disappearingOn) "24 Hours" else "Off", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                            }
                            Switch(
                                checked = disappearingOn,
                                onCheckedChange = {
                                    disappearingOn = it
                                    onUpdateContact(null, null, null, null, null, null, if (it) 86400L else 0L)
                                }
                            )
                        }
                        HorizontalDivider(color = palette.border.copy(alpha = 0.5f))

                        // Chat Lock
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Icon(Icons.Default.Security, contentDescription = null, tint = palette.primaryBlue, modifier = Modifier.size(24.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Chat Lock", style = MaterialTheme.typography.titleMedium, color = palette.text)
                                Text("Hide this chat with biometrics or passcode", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                            }
                            Switch(checked = chatLockOn, onCheckedChange = { chatLockOn = it })
                        }
                    }
                }

                // Groups in Common Card
                Surface(
                    color = palette.panel,
                    shape = RoundedCornerShape(16.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, palette.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.Groups, contentDescription = null, tint = palette.primaryBlue)
                                Text("Groups in Common (2)", style = MaterialTheme.typography.titleMedium, color = palette.text, fontWeight = FontWeight.Bold)
                            }
                            Text("See All >", style = MaterialTheme.typography.bodyMedium, color = palette.accent, fontWeight = FontWeight.Bold)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                color = palette.panel2,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).padding(vertical = 4.dp)
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Default.Groups, contentDescription = null, tint = palette.primaryBlue, modifier = Modifier.size(24.dp))
                                    Text("Family Group", style = MaterialTheme.typography.titleSmall, color = palette.text, fontWeight = FontWeight.Bold)
                                    Text("245 members", style = MaterialTheme.typography.labelSmall, color = palette.muted)
                                }
                            }
                            Surface(
                                color = palette.panel2,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).padding(vertical = 4.dp)
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Default.School, contentDescription = null, tint = palette.accent, modifier = Modifier.size(24.dp))
                                    Text("School Friends", style = MaterialTheme.typography.titleSmall, color = palette.text, fontWeight = FontWeight.Bold)
                                    Text("128 members", style = MaterialTheme.typography.labelSmall, color = palette.muted)
                                }
                            }
                        }
                    }
                }

                // Safety Controls (3 Buttons at bottom)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            isFavorite = !isFavorite
                            onUpdateContact(null, null, null, isFavorite, null, null, null)
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, palette.danger),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Default.Star, contentDescription = null, tint = palette.danger)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (isFavorite) "Remove from Favorites" else "Add to Favorites", color = palette.danger, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = {
                            isBlocked = !isBlocked
                            onUpdateContact(null, null, null, null, isBlocked, null, null)
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, palette.danger),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Default.Block, contentDescription = null, tint = palette.danger)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (isBlocked) "Unblock Contact" else "Block Contact", color = palette.danger, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = { /* Report action */ },
                        shape = RoundedCornerShape(14.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, palette.danger),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = palette.danger)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Report Contact", color = palette.danger, fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = palette.primaryBlue, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth()
            ) { Text("Done", fontWeight = FontWeight.Bold) }
        }
    )
}

@Composable
private fun QuickActionIconBtn(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    val palette = LocalKchatPalette.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .background(palette.panel)
            .border(1.dp, palette.border, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = palette.primaryBlue, modifier = Modifier.size(22.dp))
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = palette.text)
    }
}

@Composable
private fun ToggleActionRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun ChatThemeAndWallpaperDialog(
    isGroup: Boolean,
    currentTheme: String,
    currentWallpaper: String,
    wallpaperState: UiState<Bitmap>?,
    onDismiss: () -> Unit,
    onApplyTheme: (themeKey: String, wallpaperKey: String, customWallpaperData: String?) -> Unit,
    onGenerateAiWallpaper: (String) -> Unit,
    onBitmapToDataUri: (Bitmap) -> String
) {
    val context = LocalContext.current
    val palette = LocalKchatPalette.current
    var tab by remember { mutableIntStateOf(0) }
    var chosenTheme by remember { mutableStateOf(currentTheme.ifBlank { "default" }) }
    var chosenWallpaper by remember { mutableStateOf(currentWallpaper) }
    var customData by remember { mutableStateOf<String?>(null) }
    var aiPrompt by remember { mutableStateOf("Bioluminescent ocean waves under night stars") }

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val encoded = MediaCodecHelper.compressImageUriToDataUri(context, uri, maxBytes = 320_000)
            if (encoded != null) {
                customData = encoded
                chosenWallpaper = "custom"
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Chat Theme & AI Wallpaper") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                TabRow(selectedTabIndex = tab) {
                    Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Bubbles") })
                    Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Wallpapers") })
                    if (!isGroup) {
                        Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("AI Art") })
                    }
                }

                when (tab) {
                    0 -> {
                        LazyColumn(modifier = Modifier.height(220.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(KchatBubbleThemes.all) { preset ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (chosenTheme == preset.key) palette.primaryBlue.copy(alpha = 0.2f) else palette.panel2)
                                        .clickable { chosenTheme = preset.key }
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(preset.label, color = palette.text)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Box(modifier = Modifier.size(22.dp).clip(CircleShape).background(preset.incomingBg).border(1.dp, palette.border, CircleShape))
                                        Box(modifier = Modifier.size(22.dp).clip(CircleShape).background(preset.outgoingBg).border(1.dp, palette.border, CircleShape))
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            val presets = listOf("" to "Default Pattern", "midnight" to "Midnight", "aurora" to "Aurora", "desert" to "Desert", "ocean" to "Ocean", "flowers" to "Flowers")
                            presets.forEach { (key, label) ->
                                FilterChip(
                                    selected = chosenWallpaper == key,
                                    onClick = { chosenWallpaper = key },
                                    label = { Text(label) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            if (!isGroup) {
                                OutlinedButton(
                                    onClick = { galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("Pick from Gallery") }
                            }
                        }
                    }

                    2 -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = aiPrompt,
                                onValueChange = { aiPrompt = it },
                                label = { Text("Describe wallpaper art") },
                                maxLines = 2,
                                modifier = Modifier.fillMaxWidth().testTag("ai_wallpaper_prompt")
                            )
                            Button(
                                onClick = { onGenerateAiWallpaper(aiPrompt) },
                                enabled = wallpaperState !is UiState.Loading,
                                colors = ButtonDefaults.buttonColors(containerColor = palette.primaryBlue, contentColor = Color.White),
                                modifier = Modifier.fillMaxWidth().testTag("generate_ai_wallpaper_button")
                            ) {
                                Text(if (wallpaperState is UiState.Loading) "Generating..." else "Generate AI Wallpaper")
                            }

                            when (wallpaperState) {
                                is UiState.Loading -> Box(modifier = Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(color = palette.accent)
                                }
                                is UiState.Success -> {
                                    Image(
                                        bitmap = wallpaperState.data.asImageBitmap(),
                                        contentDescription = "AI Generated Wallpaper",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxWidth().height(140.dp).clip(RoundedCornerShape(12.dp))
                                    )
                                    OutlinedButton(
                                        onClick = {
                                            customData = onBitmapToDataUri(wallpaperState.data)
                                            chosenWallpaper = "ai"
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) { Text("Use Generated Wallpaper") }
                                }
                                is UiState.Error -> Text(wallpaperState.message, color = palette.danger, style = MaterialTheme.typography.bodySmall)
                                null -> {}
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onApplyTheme(chosenTheme, chosenWallpaper, customData)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.primaryBlue, contentColor = Color.White)
            ) { Text("Apply") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun MessageSearchDialog(
    messages: List<Pair<String, String>>,
    onDismiss: () -> Unit
) {
    val palette = LocalKchatPalette.current
    var query by remember { mutableStateOf("") }
    val results = remember(messages, query) {
        if (query.isBlank()) messages.takeLast(20)
        else messages.filter { it.second.contains(query, ignoreCase = true) || it.first.contains(query, ignoreCase = true) }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Search Messages") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Keyword...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(modifier = Modifier.height(220.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(results) { (sender, text) ->
                        Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(palette.panel2).padding(8.dp)) {
                            Text(sender, style = MaterialTheme.typography.labelSmall, color = palette.accent)
                            Text(text, style = MaterialTheme.typography.bodySmall, color = palette.text)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}
