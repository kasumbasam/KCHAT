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
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SmartToy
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ChatGroup
import com.example.data.ContactEntry
import com.example.data.GroupMessage
import com.example.data.PrivateChat
import com.example.data.PrivateMessage
import com.example.data.PublicProfile
import com.example.data.UiState
import com.example.data.UserAccount
import com.example.ui.theme.KchatBubbleThemes
import com.example.ui.theme.KchatFontOption
import com.example.ui.theme.LocalKchatPalette
import com.example.util.SavedAccountSummary

private enum class SettingsSection {
    HUB, PROFILE, PRIVACY, CHAT_SETTINGS, CHAT_FOLDERS, SOUNDS, AUTOMATION, GENERAL, DEVICES, BACKUP, SECURITY
}

@Composable
fun ProfileSettingsScreen(
    userAccount: UserAccount?,
    myProfile: PublicProfile?,
    contacts: List<ContactEntry>,
    privateChats: List<PrivateChat>,
    groups: List<ChatGroup>,
    currentUserId: String,
    generatedRecoveryCode: String?,
    appLockEnabled: Boolean,
    enterToSend: Boolean,
    savedAccounts: List<SavedAccountSummary>,
    hasNotificationPermission: Boolean,
    onBack: () -> Unit,
    onUpdateProfile: (String, String, String, String?, Boolean) -> Unit,
    onUpdateUserPreferences: (Map<String, Any>, String?) -> Unit,
    onSetAppLock: (Boolean, String) -> Unit,
    onSetEnterToSend: (Boolean) -> Unit,
    onApplyAppIcon: (String) -> Unit,
    onOpenTestUrl: (String) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onAddAnotherAccount: () -> Unit,
    onGenerateRecoveryCode: () -> Unit,
    onClearRecoveryCode: () -> Unit,
    onUnblockContact: (ContactEntry) -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit
) {
    val palette = LocalKchatPalette.current
    val context = LocalContext.current
    var section by remember { mutableStateOf(SettingsSection.HUB) }
    var confirmDelete by remember { mutableStateOf(false) }
    var showSetPinDialog by remember { mutableStateOf(false) }

    BackHandler {
        if (section != SettingsSection.HUB) {
            section = SettingsSection.HUB
        } else {
            onBack()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.panel)
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    if (section != SettingsSection.HUB) section = SettingsSection.HUB else onBack()
                },
                modifier = Modifier.testTag("settings_back_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = palette.text)
            }
            Text(
                text = when (section) {
                    SettingsSection.HUB -> "KCHAT Settings"
                    SettingsSection.PROFILE -> "My Profile"
                    SettingsSection.PRIVACY -> "Privacy & App Lock"
                    SettingsSection.CHAT_SETTINGS -> "Chat Settings & Fonts"
                    SettingsSection.CHAT_FOLDERS -> "Chat Folders"
                    SettingsSection.SOUNDS -> "Sound & Voice Changer"
                    SettingsSection.AUTOMATION -> "Chat Automation (AI Bot)"
                    SettingsSection.GENERAL -> "General Settings"
                    SettingsSection.DEVICES -> "Linked Devices"
                    SettingsSection.BACKUP -> "Chats & Backups"
                    SettingsSection.SECURITY -> "Account & Security"
                },
                style = MaterialTheme.typography.titleLarge,
                color = palette.text,
                fontWeight = FontWeight.Bold
            )
        }
        HorizontalDivider(color = palette.border)

        when (section) {
            SettingsSection.HUB -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(palette.panel)
                                .clickable { section = SettingsSection.PROFILE }
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            KchatAvatar(
                                name = userAccount?.username ?: "Me",
                                photoData = myProfile?.photoData,
                                size = 60.dp,
                                showOnlineDot = true,
                                isOnline = true
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(userAccount?.username ?: "User", style = MaterialTheme.typography.titleLarge, color = palette.text)
                                Text(userAccount?.about ?: "Current mood · Available", style = MaterialTheme.typography.bodyMedium, color = palette.muted)
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    val items = listOf(
                        Triple(SettingsSection.PROFILE, "My Profile (Username & Number)", Icons.Default.Person),
                        Triple(SettingsSection.PRIVACY, "Privacy & App Lock", Icons.Default.Lock),
                        Triple(SettingsSection.CHAT_SETTINGS, "Chat Settings & Fonts", Icons.AutoMirrored.Filled.Chat),
                        Triple(SettingsSection.CHAT_FOLDERS, "Chat Folders", Icons.AutoMirrored.Filled.List),
                        Triple(SettingsSection.SOUNDS, "Sound, Voice Changer & Alerts", Icons.Default.GraphicEq),
                        Triple(SettingsSection.AUTOMATION, "Chat Automation (AI Bot)", Icons.Default.SmartToy),
                        Triple(SettingsSection.GENERAL, "General (Language, App Icon, Browser)", Icons.Default.Settings),
                        Triple(SettingsSection.DEVICES, "Linked Devices", Icons.Default.Devices),
                        Triple(SettingsSection.BACKUP, "Chats & Backups", Icons.Default.Backup),
                        Triple(SettingsSection.SECURITY, "Account & Security", Icons.Default.Security)
                    )
                    items(items) { (target, title, icon) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.panel)
                                .clickable { section = target }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Icon(icon, contentDescription = null, tint = palette.accent)
                            Text(title, style = MaterialTheme.typography.titleMedium, color = palette.text)
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(6.dp))
                        Button(
                            onClick = onAddAnotherAccount,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB), contentColor = Color.White),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.AccountCircle, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Add Another Account in App")
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = onSignOut,
                            modifier = Modifier.fillMaxWidth().testTag("sign_out_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, tint = palette.danger)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Sign Out", color = palette.danger)
                        }
                    }
                }
            }

            SettingsSection.PROFILE -> {
                var name by remember(userAccount?.username) { mutableStateOf(userAccount?.username.orEmpty()) }
                var about by remember(userAccount?.about) { mutableStateOf(userAccount?.about.orEmpty()) }
                var phone by remember(userAccount?.phoneNumber) { mutableStateOf(userAccount?.phoneNumber.orEmpty()) }
                var newPhotoData by remember(myProfile?.photoData) { mutableStateOf<String?>(null) }
                var clearPhoto by remember { mutableStateOf(false) }

                val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
                    if (uri != null) {
                        newPhotoData = MediaCodecHelper.compressImageUriToDataUri(context, uri, maxBytes = 250_000)
                        clearPhoto = false
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        KchatAvatar(
                            name = name.ifBlank { "K" },
                            photoData = if (clearPhoto) null else (newPhotoData ?: myProfile?.photoData),
                            size = 72.dp
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = { avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                            ) { Text("Change Photo") }
                            TextButton(onClick = { clearPhoto = true; newPhotoData = null }) {
                                Text("Remove Photo", color = palette.danger)
                            }
                        }
                    }

                    OutlinedTextField(
                        value = name,
                        onValueChange = { if (it.length <= 40) name = it },
                        label = { Text("Display Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = about,
                        onValueChange = { if (it.length <= 500) about = it },
                        label = { Text("About / Current Mood") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { if (it.length <= 30) phone = it },
                        label = { Text("Phone Number (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = { onUpdateProfile(name, about, phone, newPhotoData, clearPhoto) },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = Color(0xFF001419)),
                        modifier = Modifier.fillMaxWidth().testTag("save_profile_button")
                    ) { Text("Save Profile") }
                }
            }

            SettingsSection.CHAT_SETTINGS -> {
                val isLight = userAccount?.theme == "light"
                val currentFont = userAccount?.font ?: "caveat"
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
                            Text("Switch between Obsidian Dark and Crisp Light", style = MaterialTheme.typography.bodySmall, color = palette.muted)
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
                                .background(if (selected) palette.accent.copy(alpha = 0.16f) else palette.panel)
                                .border(1.dp, if (selected) palette.accent else palette.border, RoundedCornerShape(12.dp))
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
                                    text = "The quick cyan orb chats cleanly.",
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
                        label = "About Status",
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
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = Color(0xFF001419))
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
                    onAddAnotherAccount = onAddAnotherAccount
                )
            }

            SettingsSection.DEVICES -> {
                val devices = userAccount?.linkedDevices ?: listOf("KCHAT Android • Active Now")
                Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    devices.forEach { dev ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(palette.panel).padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Default.Devices, contentDescription = null, tint = palette.accent)
                            Text(dev, color = palette.text, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }

            SettingsSection.BACKUP -> {
                Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "Last export: ${userAccount?.lastBackupText ?: "Not backed up yet"}",
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.text
                    )
                    Text(
                        "Your messages stay synced in Firebase Firestore. You can also export a readable summary to any app.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.muted
                    )
                    Button(
                        onClick = {
                            val summary = buildString {
                                appendLine("KCHAT Chat Backup Summary for ${userAccount?.username ?: "User"}")
                                appendLine("Contacts: ${contacts.size}")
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
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = Color(0xFF001419)),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Export Chat Summary") }
                }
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
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = Color(0xFF001419)),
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
fun NewChatPickerDialog(
    currentUserId: String,
    profiles: List<PublicProfile>,
    onDismiss: () -> Unit,
    onSelectProfile: (PublicProfile) -> Unit
) {
    val palette = LocalKchatPalette.current
    var query by remember { mutableStateOf("") }
    val others = remember(profiles, currentUserId, query) {
        profiles.filter {
            it.userId != currentUserId &&
                (query.isBlank() || it.username.contains(query, ignoreCase = true))
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Start New Chat") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Find KCHAT user...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (others.isEmpty()) {
                    Text("No other signed-in KCHAT users found yet.", color = palette.muted)
                } else {
                    LazyColumn(modifier = Modifier.height(240.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = Color(0xFF001419))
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
    onRemoveContact: () -> Unit
) {
    val palette = LocalKchatPalette.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(profile.username) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(profile.about, color = palette.muted, style = MaterialTheme.typography.bodyMedium)
                HorizontalDivider(color = palette.border)
                ToggleActionRow("Pinned to top", contact?.pinned == true) { onUpdateContact(it, null, null, null, null, null, null) }
                ToggleActionRow("Favorite", contact?.favorite == true) { onUpdateContact(null, null, null, it, null, null, null) }
                ToggleActionRow("Muted notifications", contact?.muted == true) { onUpdateContact(null, null, it, null, null, null, null) }
                ToggleActionRow("Hidden chat", contact?.hidden == true) { onUpdateContact(null, it, null, null, null, null, null) }
                ToggleActionRow("Blocked", contact?.blocked == true) { onUpdateContact(null, null, null, null, it, null, null) }

                Text("Disappearing messages", style = MaterialTheme.typography.labelLarge, color = palette.muted)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    listOf(0L to "Off", 3600L to "1h", 86400L to "24h", 604800L to "7d").forEach { (sec, lbl) ->
                        FilterChip(
                            selected = (contact?.disappearingSeconds ?: 0L) == sec,
                            onClick = { onUpdateContact(null, null, null, null, null, null, sec) },
                            label = { Text(lbl) }
                        )
                    }
                }

                if (customLists.isNotEmpty()) {
                    Text("Custom List Tag", style = MaterialTheme.typography.labelLarge, color = palette.muted)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        (listOf("") + customLists).forEach { tag ->
                            FilterChip(
                                selected = (contact?.listTag.orEmpty()) == tag,
                                onClick = { onUpdateContact(null, null, null, null, null, tag, null) },
                                label = { Text(tag.ifBlank { "None" }) }
                            )
                        }
                    }
                }

                if (contact != null) {
                    TextButton(onClick = { onRemoveContact(); onDismiss() }) {
                        Text("Remove from Contacts", color = palette.danger)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } }
    )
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
                        Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("Use AI") })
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
                                        .background(if (chosenTheme == preset.key) palette.accent.copy(alpha = 0.18f) else palette.panel2)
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
                                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = Color(0xFF001419)),
                                modifier = Modifier.fillMaxWidth().testTag("generate_ai_wallpaper_button")
                            ) {
                                Text(if (wallpaperState is UiState.Loading) "Generating..." else "Generate Wallpaper")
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
                                    ) { Text("Select Generated Wallpaper") }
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
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = Color(0xFF001419))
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
