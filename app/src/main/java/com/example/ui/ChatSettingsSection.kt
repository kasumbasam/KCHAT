package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ChatGroup
import com.example.data.ContactEntry
import com.example.data.PrivateChat
import com.example.data.PublicProfile
import com.example.data.UserAccount
import com.example.ui.theme.ChatFontSize
import com.example.ui.theme.KchatBubbleThemes
import com.example.ui.theme.KchatFontOption
import com.example.ui.theme.KchatThemeMode
import com.example.ui.theme.LocalKchatPalette
import com.example.util.ChatBackupCrypto
import com.example.util.WifiTransferStatus
import java.nio.charset.StandardCharsets

@Composable
fun ChatsSettingsDetailSection(
    currentUserId: String,
    userAccount: UserAccount?,
    contacts: List<ContactEntry>,
    privateChats: List<PrivateChat>,
    groups: List<ChatGroup>,
    publicProfiles: List<PublicProfile>,
    themeModePreference: String,
    defaultChatTheme: String,
    defaultChatWallpaper: String,
    defaultCustomWallpaperData: String?,
    enterToSend: Boolean,
    mediaVisibilityEnabled: Boolean,
    chatFontSize: ChatFontSize,
    voiceTranscriptsEnabled: Boolean,
    keepChatsArchived: Boolean,
    backupConfig: ChatBackupConfig,
    wifiTransferStatus: WifiTransferStatus,
    onSetThemeMode: (String) -> Unit,
    onSetDefaultChatAppearance: (themeKey: String, wallpaperKey: String, customWallpaperData: String?, clearCustom: Boolean) -> Unit,
    onUpdateUserPreferences: (Map<String, Any>, String?) -> Unit,
    onSetEnterToSend: (Boolean) -> Unit,
    onSetMediaVisibility: (Boolean) -> Unit,
    onSetChatFontSize: (ChatFontSize) -> Unit,
    onSetVoiceTranscripts: (Boolean) -> Unit,
    onSetKeepChatsArchived: (Boolean) -> Unit,
    onUpdateBackupConfig: (provider: String?, frequency: String?, includeVideos: Boolean?, encrypted: Boolean?) -> Unit,
    onCreateAndSaveBackup: (passphrase: String?, onExportReady: (String, String) -> Unit) -> Unit,
    onRestoreBackupPayload: (rawPayload: String, passphrase: String?, onNeedPassphrase: () -> Unit, onCompleted: () -> Unit) -> Unit,
    onStartWifiTransferHosting: () -> Unit,
    onStopWifiTransferHosting: () -> Unit,
    onReceiveWifiTransfer: (hostIp: String, portText: String, pin: String) -> Unit,
    onResetWifiTransferState: () -> Unit,
    onExportIndividualChat: (isGroup: Boolean, targetId: String, title: String, onReady: (String, String) -> Unit) -> Unit,
    onArchiveAllChats: () -> Unit,
    onClearAllMessages: () -> Unit,
    onDeleteAllChats: () -> Unit,
    onShowToast: (String) -> Unit
) {
    val palette = LocalKchatPalette.current
    val context = LocalContext.current

    val effectiveThemeKey = themeModePreference.ifBlank { userAccount?.theme ?: "dark" }
    val currentFontKey = userAccount?.font ?: "sans"
    val activeBubbleTheme = remember(defaultChatTheme, palette.isLight) {
        KchatBubbleThemes.resolve(defaultChatTheme, palette.isLight)
    }

    var showDefaultAppearanceDialog by remember { mutableStateOf(false) }
    var showFontsDialog by remember { mutableStateOf(false) }
    var showBackupPassphraseDialog by remember { mutableStateOf(false) }
    var pendingRestoreRaw by remember { mutableStateOf<String?>(null) }
    var showRestorePassphraseDialog by remember { mutableStateOf(false) }
    var showTransferDialog by remember { mutableStateOf(false) }
    var showExportPickerDialog by remember { mutableStateOf(false) }
    var confirmHistoryAction by remember { mutableStateOf<String?>(null) }
    var pendingExportText by remember { mutableStateOf<String?>(null) }
    var pendingBackupFilePayload by remember { mutableStateOf<String?>(null) }

    val saveBackupDocLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        val payload = pendingBackupFilePayload
        pendingBackupFilePayload = null
        if (uri != null && payload != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(payload.toByteArray(StandardCharsets.UTF_8))
                }
            }.onSuccess {
                onShowToast("Backup saved to ${backupConfig.provider} / Files")
            }.onFailure {
                onShowToast("Could not write backup file")
            }
        }
    }

    val restoreBackupDocLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val raw = runCatching {
                context.contentResolver.openInputStream(uri)?.use {
                    it.bufferedReader(StandardCharsets.UTF_8).readText()
                }
            }.getOrNull()
            if (raw.isNullOrBlank()) {
                onShowToast("Selected file is empty or unreadable")
            } else if (ChatBackupCrypto.isEncrypted(raw)) {
                pendingRestoreRaw = raw
                showRestorePassphraseDialog = true
            } else {
                onRestoreBackupPayload(raw, null, {
                    pendingRestoreRaw = raw
                    showRestorePassphraseDialog = true
                }, {})
            }
        }
    }

    val saveTranscriptLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        val text = pendingExportText
        pendingExportText = null
        if (uri != null && text != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(text.toByteArray(StandardCharsets.UTF_8))
                }
            }.onSuccess {
                onShowToast("Chat transcript exported")
            }.onFailure {
                onShowToast("Could not export chat file")
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. DISPLAY (Theme & Wallpaper)
        ChatSettingsSectionTitle("Display")
        Surface(
            color = palette.panel,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("App Theme", style = MaterialTheme.typography.titleSmall, color = palette.text, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    KchatThemeMode.entries.forEach { mode ->
                        val selected = effectiveThemeKey == mode.key
                        FilterChip(
                            selected = selected,
                            onClick = { onSetThemeMode(mode.key) },
                            label = { Text(mode.label, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.primaryBlue,
                                selectedLabelColor = Color.White,
                                containerColor = palette.panel2,
                                labelColor = palette.text
                            ),
                            modifier = Modifier.testTag("chat_theme_mode_${mode.key}")
                        )
                    }
                }

                HorizontalDivider(color = palette.border.copy(alpha = 0.5f))

                SettingsActionRow(
                    icon = Icons.Default.Palette,
                    title = "Default Chat Colors & Wallpaper",
                    subtitle = "Colors: ${activeBubbleTheme.label} · Wallpaper: ${
                        when {
                            defaultCustomWallpaperData != null -> "Custom Photo"
                            defaultChatWallpaper.isBlank() -> "Default Pattern"
                            else -> defaultChatWallpaper.replaceFirstChar { it.uppercase() }
                        }
                    }",
                    trailing = {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(16.dp).clip(CircleShape).background(activeBubbleTheme.incomingBg).border(1.dp, palette.border, CircleShape))
                            Box(modifier = Modifier.size(16.dp).clip(CircleShape).background(activeBubbleTheme.outgoingBg).border(1.dp, palette.border, CircleShape))
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = palette.muted)
                        }
                    },
                    onClick = { showDefaultAppearanceDialog = true },
                    testTag = "chat_default_appearance_row"
                )

                HorizontalDivider(color = palette.border.copy(alpha = 0.5f))

                SettingsActionRow(
                    icon = Icons.Default.FormatSize,
                    title = "KCHAT App Font",
                    subtitle = KchatFontOption.fromKey(currentFontKey).displayName,
                    trailing = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = palette.muted) },
                    onClick = { showFontsDialog = true },
                    testTag = "chat_app_font_row"
                )
            }
        }

        // 2. CHAT SETTINGS
        ChatSettingsSectionTitle("Chat Settings")
        Surface(
            color = palette.panel,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ChatSettingsSwitchRow(
                    icon = Icons.AutoMirrored.Filled.Send,
                    title = "Enter is Send",
                    subtitle = "Keyboard Enter key sends your message immediately instead of adding a new line",
                    checked = enterToSend,
                    onCheckedChange = onSetEnterToSend,
                    testTag = "chat_enter_is_send_switch"
                )

                HorizontalDivider(color = palette.border.copy(alpha = 0.5f))

                ChatSettingsSwitchRow(
                    icon = Icons.Default.PhotoLibrary,
                    title = "Media Visibility",
                    subtitle = "Show newly saved photos and videos in your phone's main gallery",
                    checked = mediaVisibilityEnabled,
                    onCheckedChange = onSetMediaVisibility,
                    testTag = "chat_media_visibility_switch"
                )

                HorizontalDivider(color = palette.border.copy(alpha = 0.5f))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Font Size", style = MaterialTheme.typography.titleSmall, color = palette.text, fontWeight = FontWeight.SemiBold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ChatFontSize.entries.forEach { fSize ->
                            val selected = chatFontSize == fSize
                            FilterChip(
                                selected = selected,
                                onClick = { onSetChatFontSize(fSize) },
                                label = { Text(fSize.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = palette.primaryBlue,
                                    selectedLabelColor = Color.White,
                                    containerColor = palette.panel2,
                                    labelColor = palette.text
                                ),
                                modifier = Modifier.weight(1f).testTag("chat_font_size_${fSize.key}")
                            )
                        }
                    }
                    Surface(
                        color = palette.panel2,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Preview message text at ${chatFontSize.label} size (${chatFontSize.messageSp}sp)",
                            fontSize = chatFontSize.messageSp.sp,
                            lineHeight = chatFontSize.lineHeightSp.sp,
                            color = palette.text,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                HorizontalDivider(color = palette.border.copy(alpha = 0.5f))

                ChatSettingsSwitchRow(
                    icon = Icons.Default.GraphicEq,
                    title = "Voice Message Transcripts",
                    subtitle = "Automatically convert incoming voice notes into readable text on your device",
                    checked = voiceTranscriptsEnabled,
                    onCheckedChange = onSetVoiceTranscripts,
                    testTag = "chat_voice_transcripts_switch"
                )
            }
        }

        // 3. ARCHIVED CHATS
        ChatSettingsSectionTitle("Archived Chats")
        Surface(
            color = palette.panel,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                ChatSettingsSwitchRow(
                    icon = Icons.Default.Archive,
                    title = "Keep Chats Archived",
                    subtitle = "Muted archived conversations stay hidden in the Archived folder even when new messages arrive",
                    checked = keepChatsArchived,
                    onCheckedChange = onSetKeepChatsArchived,
                    testTag = "chat_keep_archived_switch"
                )
            }
        }

        // 4. CHAT BACKUP
        ChatSettingsSectionTitle("Chat Backup")
        Surface(
            color = palette.panel,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Default.Backup, contentDescription = null, tint = palette.primaryBlue)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Last Backup", style = MaterialTheme.typography.titleSmall, color = palette.text, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = if (backupConfig.lastBackupMillis > 0L) {
                                "${android.text.format.DateFormat.format("MMM d, yyyy · h:mm a", backupConfig.lastBackupMillis)} (${backupConfig.lastBackupSummary})"
                            } else {
                                userAccount?.lastBackupText?.takeIf { it.isNotBlank() } ?: "Not backed up yet"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.muted
                        )
                    }
                }

                Text("Cloud Destination", style = MaterialTheme.typography.labelLarge, color = palette.muted)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("Google Drive", "iCloud Archive", "KCHAT Cloud Sync").forEach { provider ->
                        val selected = backupConfig.provider == provider
                        FilterChip(
                            selected = selected,
                            onClick = { onUpdateBackupConfig(provider, null, null, null) },
                            label = { Text(provider) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.primaryBlue,
                                selectedLabelColor = Color.White,
                                containerColor = palette.panel2,
                                labelColor = palette.text
                            )
                        )
                    }
                }

                Text("Backup Schedule", style = MaterialTheme.typography.labelLarge, color = palette.muted)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("Manual only", "Daily", "Weekly", "Monthly").forEach { freq ->
                        val selected = backupConfig.frequency == freq
                        FilterChip(
                            selected = selected,
                            onClick = { onUpdateBackupConfig(null, freq, null, null) },
                            label = { Text(freq) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.primaryBlue,
                                selectedLabelColor = Color.White,
                                containerColor = palette.panel2,
                                labelColor = palette.text
                            )
                        )
                    }
                }

                ChatSettingsSwitchRow(
                    icon = Icons.Default.CloudUpload,
                    title = "Include Videos",
                    subtitle = "Include video clips when creating chat backups",
                    checked = backupConfig.includeVideos,
                    onCheckedChange = { onUpdateBackupConfig(null, null, it, null) },
                    testTag = "backup_include_videos_switch"
                )

                ChatSettingsSwitchRow(
                    icon = Icons.Default.Lock,
                    title = "End-to-End Encrypted Backup",
                    subtitle = if (backupConfig.encrypted) "Protected with AES-256-GCM passphrase" else "Encrypt cloud & file backups with your own passphrase",
                    checked = backupConfig.encrypted,
                    onCheckedChange = { onUpdateBackupConfig(null, null, null, it) },
                    testTag = "backup_e2ee_switch"
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            if (backupConfig.encrypted) {
                                showBackupPassphraseDialog = true
                            } else {
                                onCreateAndSaveBackup(null) { fileName, payload ->
                                    pendingBackupFilePayload = payload
                                    saveBackupDocLauncher.launch(fileName)
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primaryBlue, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).testTag("chat_backup_now_button")
                    ) {
                        Text("Back Up Now", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { restoreBackupDocLauncher.launch(arrayOf("*/*")) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).testTag("chat_restore_backup_button")
                    ) {
                        Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Restore")
                    }
                }
            }
        }

        // 5. TRANSFER CHATS
        ChatSettingsSectionTitle("Transfer Chats")
        Surface(
            color = palette.panel,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Default.SwapHoriz, contentDescription = null, tint = palette.accent, modifier = Modifier.size(26.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Transfer Chats to Another Phone", style = MaterialTheme.typography.titleSmall, color = palette.text, fontWeight = FontWeight.Bold)
                        Text(
                            "Move your complete chat history directly over local Wi-Fi without using cloud storage.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.muted
                        )
                    }
                }
                Button(
                    onClick = {
                        onResetWifiTransferState()
                        showTransferDialog = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primaryBlue, contentColor = Color.White),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("open_wifi_transfer_button")
                ) {
                    Icon(Icons.Default.Wifi, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Transfer Over Local Wi-Fi", fontWeight = FontWeight.Bold)
                }
            }
        }

        // 6. CHAT HISTORY
        ChatSettingsSectionTitle("Chat History")
        Surface(
            color = palette.panel,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                SettingsActionRow(
                    icon = Icons.Default.Download,
                    title = "Export Chat",
                    subtitle = "Export any individual chat or group as a text transcript",
                    trailing = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = palette.muted) },
                    onClick = { showExportPickerDialog = true },
                    testTag = "history_export_chat_row"
                )
                HorizontalDivider(color = palette.border.copy(alpha = 0.5f))
                SettingsActionRow(
                    icon = Icons.Default.Archive,
                    title = "Archive All Chats",
                    subtitle = "Move all conversations into the Archived folder",
                    trailing = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = palette.muted) },
                    onClick = { confirmHistoryAction = "archive_all" },
                    testTag = "history_archive_all_row"
                )
                HorizontalDivider(color = palette.border.copy(alpha = 0.5f))
                SettingsActionRow(
                    icon = Icons.Default.DeleteSweep,
                    title = "Clear All Messages",
                    subtitle = "Erase messages across all chats while keeping chat threads",
                    trailing = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = palette.muted) },
                    onClick = { confirmHistoryAction = "clear_all" },
                    testTag = "history_clear_all_row"
                )
                HorizontalDivider(color = palette.border.copy(alpha = 0.5f))
                SettingsActionRow(
                    icon = Icons.Default.DeleteForever,
                    title = "Delete All Chats",
                    subtitle = "Permanently remove all chat threads and message history",
                    titleColor = palette.danger,
                    iconTint = palette.danger,
                    trailing = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = palette.danger) },
                    onClick = { confirmHistoryAction = "delete_all" },
                    testTag = "history_delete_all_row"
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))
    }

    // --- Dialogs ---
    if (showDefaultAppearanceDialog) {
        DefaultChatAppearanceDialog(
            currentTheme = defaultChatTheme,
            currentWallpaper = defaultChatWallpaper,
            currentCustomWallpaper = defaultCustomWallpaperData,
            onDismiss = { showDefaultAppearanceDialog = false },
            onApply = { tKey, wKey, customData, clearCustom ->
                onSetDefaultChatAppearance(tKey, wKey, customData, clearCustom)
                showDefaultAppearanceDialog = false
            }
        )
    }

    if (showFontsDialog) {
        AlertDialog(
            onDismissRequest = { showFontsDialog = false },
            title = { Text("KCHAT Font Style") },
            text = {
                LazyColumn(modifier = Modifier.height(300.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(KchatFontOption.entries) { opt ->
                        val selected = currentFontKey == opt.key
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) palette.primaryBlue.copy(alpha = 0.18f) else palette.panel2)
                                .border(1.dp, if (selected) palette.primaryBlue else palette.border, RoundedCornerShape(12.dp))
                                .clickable {
                                    onUpdateUserPreferences(mapOf("font" to opt.key), "Font set to ${opt.displayName}")
                                    showFontsDialog = false
                                }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(opt.displayName, style = MaterialTheme.typography.titleSmall.copy(fontFamily = opt.fontFamily), color = palette.text)
                                Text("The quick cyan wave chats cleanly.", style = MaterialTheme.typography.bodySmall.copy(fontFamily = opt.fontFamily), color = palette.muted)
                            }
                            if (selected) {
                                Icon(Icons.Default.Check, contentDescription = "Selected", tint = palette.accent)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showFontsDialog = false }) { Text("Close") } }
        )
    }

    if (showBackupPassphraseDialog) {
        PassphraseEntryDialog(
            title = "Encrypt Chat Backup",
            subtitle = "Enter a passphrase to protect your backup with End-to-End AES-256-GCM encryption. You will need this passphrase to restore.",
            confirmLabel = "Encrypt & Back Up",
            onDismiss = { showBackupPassphraseDialog = false },
            onConfirm = { pass ->
                showBackupPassphraseDialog = false
                onCreateAndSaveBackup(pass) { fileName, payload ->
                    pendingBackupFilePayload = payload
                    saveBackupDocLauncher.launch(fileName)
                }
            }
        )
    }

    if (showRestorePassphraseDialog && pendingRestoreRaw != null) {
        PassphraseEntryDialog(
            title = "Unlock Encrypted Backup",
            subtitle = "This backup is end-to-end encrypted. Enter your passphrase to decrypt and restore your chats.",
            confirmLabel = "Decrypt & Restore",
            onDismiss = {
                showRestorePassphraseDialog = false
                pendingRestoreRaw = null
            },
            onConfirm = { pass ->
                val raw = pendingRestoreRaw.orEmpty()
                onRestoreBackupPayload(raw, pass, {}, {
                    showRestorePassphraseDialog = false
                    pendingRestoreRaw = null
                })
            }
        )
    }

    if (showTransferDialog) {
        WifiTransferChatsDialog(
            status = wifiTransferStatus,
            onStartHosting = onStartWifiTransferHosting,
            onStopHosting = onStopWifiTransferHosting,
            onReceive = onReceiveWifiTransfer,
            onDismiss = {
                onStopWifiTransferHosting()
                showTransferDialog = false
            }
        )
    }

    if (showExportPickerDialog) {
        ExportIndividualChatDialog(
            currentUserId = currentUserId,
            privateChats = privateChats,
            groups = groups,
            publicProfiles = publicProfiles,
            contacts = contacts,
            onDismiss = { showExportPickerDialog = false },
            onExportSaveFile = { isGroup, targetId, title ->
                showExportPickerDialog = false
                onExportIndividualChat(isGroup, targetId, title) { fileName, content ->
                    pendingExportText = content
                    saveTranscriptLauncher.launch(fileName)
                }
            },
            onExportShareSheet = { isGroup, targetId, title ->
                showExportPickerDialog = false
                onExportIndividualChat(isGroup, targetId, title) { _, content ->
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, "KCHAT Export — $title")
                        putExtra(Intent.EXTRA_TEXT, content)
                    }
                    runCatching { context.startActivity(Intent.createChooser(intent, "Export Chat")) }
                }
            }
        )
    }

    val confirmAction = confirmHistoryAction
    if (confirmAction != null) {
        val (title, body, btnLabel, danger) = when (confirmAction) {
            "archive_all" -> Quad("Archive All Chats?", "All private chats will move to the Archived folder.", "Archive All", false)
            "clear_all" -> Quad("Clear All Messages?", "All messages in your chats will be erased, while keeping your chat list.", "Clear All", true)
            else -> Quad("Delete All Chats?", "All chat threads and message history will be permanently deleted from your chats list.", "Delete All", true)
        }
        AlertDialog(
            onDismissRequest = { confirmHistoryAction = null },
            title = { Text(title) },
            text = { Text(body) },
            confirmButton = {
                Button(
                    onClick = {
                        confirmHistoryAction = null
                        when (confirmAction) {
                            "archive_all" -> onArchiveAllChats()
                            "clear_all" -> onClearAllMessages()
                            "delete_all" -> onDeleteAllChats()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (danger) palette.danger else palette.primaryBlue,
                        contentColor = Color.White
                    )
                ) { Text(btnLabel) }
            },
            dismissButton = { TextButton(onClick = { confirmHistoryAction = null }) { Text("Cancel") } }
        )
    }
}

private data class Quad(val a: String, val b: String, val c: String, val d: Boolean)

@Composable
private fun ChatSettingsSectionTitle(text: String) {
    val palette = LocalKchatPalette.current
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = palette.accent,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(horizontal = 4.dp)
    )
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    titleColor: Color? = null,
    iconTint: Color? = null,
    trailing: @Composable () -> Unit = {},
    onClick: () -> Unit,
    testTag: String? = null
) {
    val palette = LocalKchatPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = iconTint ?: palette.primaryBlue, modifier = Modifier.size(22.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = titleColor ?: palette.text, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = palette.muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        trailing()
    }
}

@Composable
private fun ChatSettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val palette = LocalKchatPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = palette.primaryBlue, modifier = Modifier.size(22.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = palette.text, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = palette.muted)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun DefaultChatAppearanceDialog(
    currentTheme: String,
    currentWallpaper: String,
    currentCustomWallpaper: String?,
    onDismiss: () -> Unit,
    onApply: (themeKey: String, wallpaperKey: String, customWallpaperData: String?, clearCustom: Boolean) -> Unit
) {
    val context = LocalContext.current
    val palette = LocalKchatPalette.current
    var tab by remember { mutableIntStateOf(0) }
    var chosenTheme by remember { mutableStateOf(currentTheme.ifBlank { "default" }) }
    var chosenWallpaper by remember { mutableStateOf(currentWallpaper) }
    var customData by remember { mutableStateOf(currentCustomWallpaper) }
    var clearCustom by remember { mutableStateOf(false) }

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val encoded = MediaCodecHelper.compressImageUriToDataUri(context, uri, maxBytes = 320_000)
            if (encoded != null) {
                customData = encoded
                chosenWallpaper = "custom"
                clearCustom = false
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Default Chat Theme & Wallpaper") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                TabRow(selectedTabIndex = tab) {
                    Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Chat Colors") })
                    Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Wallpaper") })
                }
                if (tab == 0) {
                    LazyColumn(modifier = Modifier.height(240.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                } else {
                    Column(
                        modifier = Modifier.height(260.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val presets = listOf("" to "Default Pattern", "midnight" to "Midnight", "aurora" to "Aurora", "desert" to "Desert", "ocean" to "Ocean", "flowers" to "Flowers")
                        presets.forEach { (key, label) ->
                            FilterChip(
                                selected = chosenWallpaper == key && customData == null,
                                onClick = {
                                    chosenWallpaper = key
                                    customData = null
                                    clearCustom = true
                                },
                                label = { Text(label) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (customData != null) {
                            val bmp = remember(customData) { decodeDataUriBitmap(customData) }
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "Selected custom wallpaper",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxWidth().height(90.dp).clip(RoundedCornerShape(10.dp))
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = { galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Wallpaper, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Choose Custom Photo Wallpaper")
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onApply(chosenTheme, chosenWallpaper, customData, clearCustom) },
                colors = ButtonDefaults.buttonColors(containerColor = palette.primaryBlue, contentColor = Color.White)
            ) { Text("Apply Default") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun PassphraseEntryDialog(
    title: String,
    subtitle: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val palette = LocalKchatPalette.current
    var pass by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = palette.muted)
                OutlinedTextField(
                    value = pass,
                    onValueChange = { if (it.length <= 64) pass = it },
                    label = { Text("Passphrase (min 4 characters)") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(pass) },
                enabled = pass.length >= 4,
                colors = ButtonDefaults.buttonColors(containerColor = palette.primaryBlue, contentColor = Color.White)
            ) { Text(confirmLabel) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun WifiTransferChatsDialog(
    status: WifiTransferStatus,
    onStartHosting: () -> Unit,
    onStopHosting: () -> Unit,
    onReceive: (hostIp: String, portText: String, pin: String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalKchatPalette.current
    val context = LocalContext.current
    var tab by remember { mutableIntStateOf(0) }
    var hostIp by remember { mutableStateOf("") }
    var portText by remember { mutableStateOf("") }
    var pinInput by remember { mutableStateOf("") }

    DisposableEffect(Unit) {
        onDispose { onStopHosting() }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Transfer Chats (Local Wi-Fi)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                TabRow(selectedTabIndex = tab) {
                    Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Send (Old Phone)") })
                    Tab(selected = tab == 1, onClick = { tab = 1; onStopHosting() }, text = { Text("Receive (New Phone)") })
                }

                if (tab == 0) {
                    Text(
                        "Connect both phones to the same Wi-Fi network. Start hosting below, then enter these pairing details on the new phone.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.muted
                    )
                    when (status) {
                        is WifiTransferStatus.Hosting -> {
                            Surface(
                                color = palette.panel2,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = if (status.wifiActive) "Wi-Fi Server Listening" else "Local Socket Listening",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = palette.onlineGreen,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text("Wi-Fi IP: ${status.hostIp}", color = palette.text, fontWeight = FontWeight.SemiBold)
                                    Text("Port: ${status.port}", color = palette.text, fontWeight = FontWeight.SemiBold)
                                    Text("6-Digit PIN: ${status.pin}", color = palette.accent, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                                    OutlinedButton(
                                        onClick = {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                            cm?.setPrimaryClip(ClipData.newPlainText("KCHAT Transfer", "${status.hostIp}:${status.port} PIN ${status.pin}"))
                                        },
                                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                                    ) {
                                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Copy Pairing Details")
                                    }
                                }
                            }
                            OutlinedButton(onClick = onStopHosting, modifier = Modifier.fillMaxWidth()) {
                                Text("Stop Hosting")
                            }
                        }
                        is WifiTransferStatus.Completed -> {
                            Text(status.message, color = palette.onlineGreen, fontWeight = FontWeight.Bold)
                        }
                        is WifiTransferStatus.Error -> {
                            Text(status.message, color = palette.danger, style = MaterialTheme.typography.bodySmall)
                            Button(
                                onClick = onStartHosting,
                                colors = ButtonDefaults.buttonColors(containerColor = palette.primaryBlue, contentColor = Color.White),
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Retry Wi-Fi Send") }
                        }
                        else -> {
                            Button(
                                onClick = onStartHosting,
                                colors = ButtonDefaults.buttonColors(containerColor = palette.primaryBlue, contentColor = Color.White),
                                modifier = Modifier.fillMaxWidth().testTag("wifi_transfer_start_host")
                            ) { Text("Start Local Wi-Fi Transfer") }
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = hostIp,
                        onValueChange = { hostIp = it },
                        label = { Text("Sender Wi-Fi IP (e.g. 192.168.1.25)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = portText,
                        onValueChange = { portText = it.filter(Char::isDigit).take(5) },
                        label = { Text("Port") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { pinInput = it.filter(Char::isDigit).take(6) },
                        label = { Text("6-Digit PIN") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    when (status) {
                        is WifiTransferStatus.Receiving -> {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Text("Receiving encrypted history...", color = palette.accent, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        is WifiTransferStatus.Completed -> {
                            Text(status.message, color = palette.onlineGreen, fontWeight = FontWeight.Bold)
                        }
                        is WifiTransferStatus.Error -> {
                            Text(status.message, color = palette.danger, style = MaterialTheme.typography.bodySmall)
                        }
                        else -> Unit
                    }
                    Button(
                        onClick = { onReceive(hostIp, portText, pinInput) },
                        enabled = hostIp.isNotBlank() && portText.isNotBlank() && pinInput.length == 6 && status !is WifiTransferStatus.Receiving,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primaryBlue, contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Connect & Import Chats") }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
private fun ExportIndividualChatDialog(
    currentUserId: String,
    privateChats: List<PrivateChat>,
    groups: List<ChatGroup>,
    publicProfiles: List<PublicProfile>,
    contacts: List<ContactEntry>,
    onDismiss: () -> Unit,
    onExportSaveFile: (isGroup: Boolean, targetId: String, title: String) -> Unit,
    onExportShareSheet: (isGroup: Boolean, targetId: String, title: String) -> Unit
) {
    val palette = LocalKchatPalette.current
    val itemsList = remember(privateChats, groups, publicProfiles, contacts, currentUserId) {
        val priv = privateChats.map { c ->
            val peerUid = c.participantUids.firstOrNull { it != currentUserId }.orEmpty()
            val name = contacts.firstOrNull { it.contactUid == peerUid }?.contactUsername?.ifBlank { null }
                ?: publicProfiles.firstOrNull { it.userId == peerUid }?.username
                ?: "Private Chat"
            Triple(false, c.id, name)
        }
        val grp = groups.map { g -> Triple(true, g.id, g.name) }
        priv + grp
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Export Individual Chat") },
        text = {
            if (itemsList.isEmpty()) {
                Text("No chats available to export yet.", color = palette.muted)
            } else {
                LazyColumn(modifier = Modifier.height(260.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(itemsList, key = { "${it.first}_${it.second}" }) { (isGrp, id, name) ->
                        Surface(
                            color = palette.panel2,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(name, color = palette.text, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(if (isGrp) "Group chat" else "Direct chat", color = palette.muted, style = MaterialTheme.typography.labelSmall)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    TextButton(onClick = { onExportSaveFile(isGrp, id, name) }) {
                                        Text("Save .txt", color = palette.accent)
                                    }
                                    TextButton(onClick = { onExportShareSheet(isGrp, id, name) }) {
                                        Text("Share", color = palette.primaryBlue)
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
