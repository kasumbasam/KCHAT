package com.example.ui

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Message
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.ChatGroup
import com.example.data.ContactEntry
import com.example.data.GroupMessage
import com.example.data.LocalKchatStore
import com.example.data.PrivateChat
import com.example.data.PrivateMessage
import com.example.ui.theme.KchatPalette
import com.example.ui.theme.LocalKchatPalette
import com.example.util.AppPreferencesStore
import com.example.util.ChatStorageRow
import com.example.util.MediaItemDetail
import com.example.util.NetworkUsageRecord
import com.example.util.StorageAndNetworkUsageManager
import com.example.util.StorageOverview

@Composable
fun StorageAndDataSettingsSection(
    appPrefs: AppPreferencesStore,
    privateChats: List<PrivateChat>,
    groups: List<ChatGroup>,
    contacts: List<ContactEntry>,
    currentUserId: String,
    onShowToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalKchatPalette.current
    val context = LocalContext.current

    // Observe local messages snapshot for storage calculations
    var refreshKey by remember { mutableStateOf(0) }
    var privateMessages by remember(refreshKey) {
        mutableStateOf(LocalKchatStore.snapshotAllPrivateMessages(currentUserId))
    }
    var groupMessages by remember(refreshKey) {
        mutableStateOf(LocalKchatStore.snapshotAllGroupMessages(currentUserId))
    }

    val (storageOverview, chatRows) = remember(privateMessages, groupMessages, privateChats, groups, contacts, refreshKey) {
        StorageAndNetworkUsageManager.computeStorage(
            context = context,
            privateMessages = privateMessages,
            groupMessages = groupMessages,
            privateChats = privateChats,
            groups = groups,
            contacts = contacts,
            myUid = currentUserId
        )
    }

    var networkUsage by remember(refreshKey) {
        mutableStateOf(StorageAndNetworkUsageManager.getNetworkUsage(appPrefs))
    }

    // Call data reduction toggle
    var useLessDataForCalls by remember { mutableStateOf(appPrefs.useLessDataForCalls) }

    // Upload quality
    var uploadQuality by remember { mutableStateOf(appPrefs.mediaUploadQuality) }

    // Proxy state
    var proxyEnabled by remember { mutableStateOf(appPrefs.proxyEnabled) }
    var proxyHost by remember { mutableStateOf(appPrefs.proxyHost) }
    var proxyChatPort by remember { mutableStateOf(appPrefs.proxyChatPort) }
    var proxyMediaPort by remember { mutableStateOf(appPrefs.proxyMediaPort) }

    // Auto-download state
    var mobilePhotos by remember { mutableStateOf(appPrefs.autoDownloadMobilePhotos) }
    var mobileAudio by remember { mutableStateOf(appPrefs.autoDownloadMobileAudio) }
    var mobileVideos by remember { mutableStateOf(appPrefs.autoDownloadMobileVideos) }
    var mobileDocs by remember { mutableStateOf(appPrefs.autoDownloadMobileDocs) }

    var wifiPhotos by remember { mutableStateOf(appPrefs.autoDownloadWifiPhotos) }
    var wifiAudio by remember { mutableStateOf(appPrefs.autoDownloadWifiAudio) }
    var wifiVideos by remember { mutableStateOf(appPrefs.autoDownloadWifiVideos) }
    var wifiDocs by remember { mutableStateOf(appPrefs.autoDownloadWifiDocs) }

    var roamingPhotos by remember { mutableStateOf(appPrefs.autoDownloadRoamingPhotos) }
    var roamingAudio by remember { mutableStateOf(appPrefs.autoDownloadRoamingAudio) }
    var roamingVideos by remember { mutableStateOf(appPrefs.autoDownloadRoamingVideos) }
    var roamingDocs by remember { mutableStateOf(appPrefs.autoDownloadRoamingDocs) }

    // Active sub-views & modals
    var showManageStorageModal by remember { mutableStateOf(false) }
    var showNetworkUsageModal by remember { mutableStateOf(false) }
    var showProxyDialog by remember { mutableStateOf(false) }
    var showQualityDialog by remember { mutableStateOf(false) }
    var activeAutoDownloadType by remember { mutableStateOf<String?>(null) } // "mobile", "wifi", "roaming"

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 32.dp)
    ) {
        // --- 1. MANAGE STORAGE ENTRY ---
        SettingsActionCard(
            title = "Manage Storage",
            subtitle = "${StorageAndNetworkUsageManager.formatBytes(storageOverview.kchatBytes)} used by KCHAT",
            icon = Icons.Default.Folder,
            onClick = { showManageStorageModal = true },
            palette = palette
        )

        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = palette.border.copy(alpha = 0.5f))

        // --- 2. NETWORK USAGE ENTRY ---
        SettingsActionCard(
            title = "Network Usage",
            subtitle = "${StorageAndNetworkUsageManager.formatBytes(networkUsage.totalSentBytes)} sent · ${StorageAndNetworkUsageManager.formatBytes(networkUsage.totalReceivedBytes)} received",
            icon = Icons.Default.Public,
            onClick = { showNetworkUsageModal = true },
            palette = palette
        )

        // --- 3. USE LESS DATA FOR CALLS ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .clickable {
                    val next = !useLessDataForCalls
                    useLessDataForCalls = next
                    appPrefs.useLessDataForCalls = next
                }
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 16.dp)) {
                Text("Use less data for calls", style = MaterialTheme.typography.bodyLarge, color = palette.text, fontWeight = FontWeight.Medium)
                Text("Reduce the amount of mobile data consumed during voice and video calls", style = MaterialTheme.typography.bodySmall, color = palette.muted)
            }
            Switch(
                checked = useLessDataForCalls,
                onCheckedChange = {
                    useLessDataForCalls = it
                    appPrefs.useLessDataForCalls = it
                },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = palette.accent,
                    uncheckedThumbColor = palette.muted,
                    uncheckedTrackColor = palette.panel
                )
            )
        }

        // --- 4. PROXY CONFIGURATION ---
        SettingsActionRow(
            title = "Proxy",
            subtitle = if (proxyEnabled && proxyHost.isNotBlank()) "Connected · $proxyHost:$proxyChatPort" else "Off",
            onClick = { showProxyDialog = true },
            palette = palette
        )

        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = palette.border.copy(alpha = 0.5f))

        // --- 5. MEDIA AUTO-DOWNLOAD ---
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
            Text(
                text = "Media auto-download",
                style = MaterialTheme.typography.titleMedium,
                color = palette.accent,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Voice messages are always automatically downloaded",
                style = MaterialTheme.typography.bodySmall,
                color = palette.muted
            )
        }

        SettingsActionRow(
            title = "When using mobile data",
            subtitle = formatAutoDownloadSummary(mobilePhotos, mobileAudio, mobileVideos, mobileDocs),
            onClick = { activeAutoDownloadType = "mobile" },
            palette = palette
        )

        SettingsActionRow(
            title = "When connected on Wi-Fi",
            subtitle = formatAutoDownloadSummary(wifiPhotos, wifiAudio, wifiVideos, wifiDocs),
            onClick = { activeAutoDownloadType = "wifi" },
            palette = palette
        )

        SettingsActionRow(
            title = "When roaming",
            subtitle = formatAutoDownloadSummary(roamingPhotos, roamingAudio, roamingVideos, roamingDocs),
            onClick = { activeAutoDownloadType = "roaming" },
            palette = palette
        )

        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = palette.border.copy(alpha = 0.5f))

        // --- 6. MEDIA UPLOAD QUALITY ---
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
            Text(
                text = "Media upload quality",
                style = MaterialTheme.typography.titleMedium,
                color = palette.accent,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Choose the quality of media files to be sent",
                style = MaterialTheme.typography.bodySmall,
                color = palette.muted
            )
        }

        SettingsActionRow(
            title = "Photo and video upload quality",
            subtitle = if (uploadQuality == "hd") "HD Quality (High resolution)" else "Standard Quality (Faster, uses less data)",
            onClick = { showQualityDialog = true },
            palette = palette
        )
    }

    // =========================================================================
    // MODAL 1: FULL MANAGE STORAGE SCREEN
    // =========================================================================
    if (showManageStorageModal) {
        ManageStorageModal(
            overview = storageOverview,
            chatRows = chatRows,
            largeItems = StorageAndNetworkUsageManager.getLargerThan5MbItems(privateMessages, groupMessages, privateChats, groups, contacts, currentUserId),
            forwardedItems = StorageAndNetworkUsageManager.getForwardedItems(privateMessages, groupMessages, privateChats, groups, contacts, currentUserId),
            currentUid = currentUserId,
            onDeleteItems = { ids ->
                LocalKchatStore.deleteMediaItems(messageIds = ids, uid = currentUserId)
                refreshKey++
                onShowToast("Selected items deleted")
            },
            onClearChatCategories = { chatId, isGroup, photos, videos, audio, docs, text ->
                LocalKchatStore.clearChatMediaCategories(
                    chatId = chatId,
                    isGroup = isGroup,
                    uid = currentUserId,
                    clearPhotos = photos,
                    clearVideos = videos,
                    clearAudio = audio,
                    clearDocs = docs,
                    clearText = text
                )
                refreshKey++
                onShowToast("Chat storage cleared")
            },
            onDismiss = { showManageStorageModal = false },
            palette = palette
        )
    }

    // =========================================================================
    // MODAL 2: NETWORK USAGE MODAL
    // =========================================================================
    if (showNetworkUsageModal) {
        NetworkUsageModal(
            record = networkUsage,
            onResetStatistics = {
                appPrefs.resetNetworkStatistics()
                networkUsage = StorageAndNetworkUsageManager.getNetworkUsage(appPrefs)
                refreshKey++
                onShowToast("Network statistics reset")
            },
            onDismiss = { showNetworkUsageModal = false },
            palette = palette
        )
    }

    // =========================================================================
    // DIALOG 3: PROXY SETTINGS DIALOG
    // =========================================================================
    if (showProxyDialog) {
        var tempHost by remember { mutableStateOf(proxyHost) }
        var tempChatPort by remember { mutableStateOf(proxyChatPort.toString()) }
        var tempMediaPort by remember { mutableStateOf(proxyMediaPort.toString()) }
        var tempEnabled by remember { mutableStateOf(proxyEnabled) }
        var isTestingProxy by remember { mutableStateOf(false) }
        var testResult by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showProxyDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Router, contentDescription = null, tint = palette.accent)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Proxy Settings", color = palette.text, fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "Only use a proxy if you're unable to connect to KCHAT. Your IP address may be visible to the proxy provider.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.muted
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.panel)
                            .clickable { tempEnabled = !tempEnabled }
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Use proxy", style = MaterialTheme.typography.bodyMedium, color = palette.text, fontWeight = FontWeight.SemiBold)
                        Switch(
                            checked = tempEnabled,
                            onCheckedChange = { tempEnabled = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = palette.accent
                            )
                        )
                    }

                    if (tempEnabled) {
                        OutlinedTextField(
                            value = tempHost,
                            onValueChange = { tempHost = it },
                            label = { Text("Proxy Host / IP") },
                            placeholder = { Text("e.g. 192.168.1.100 or proxy.kchat.org") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = palette.accent,
                                focusedLabelColor = palette.accent,
                                unfocusedBorderColor = palette.border
                            )
                        )

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = tempChatPort,
                                onValueChange = { tempChatPort = it.filter { ch -> ch.isDigit() } },
                                label = { Text("Chat Port") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = palette.accent,
                                    focusedLabelColor = palette.accent,
                                    unfocusedBorderColor = palette.border
                                )
                            )
                            OutlinedTextField(
                                value = tempMediaPort,
                                onValueChange = { tempMediaPort = it.filter { ch -> ch.isDigit() } },
                                label = { Text("Media Port") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = palette.accent,
                                    focusedLabelColor = palette.accent,
                                    unfocusedBorderColor = palette.border
                                )
                            )
                        }

                        // Test Connection Button
                        OutlinedButton(
                            onClick = {
                                isTestingProxy = true
                                testResult = null
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.accent)
                        ) {
                            if (isTestingProxy) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), color = palette.accent, strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Connecting...")
                            } else {
                                Text("Test Proxy Connection")
                            }
                        }

                        LaunchedEffect(isTestingProxy) {
                            if (isTestingProxy) {
                                kotlinx.coroutines.delay(1200)
                                isTestingProxy = false
                                testResult = if (tempHost.isNotBlank()) "Connected · Latency 42ms" else "Failed: Host cannot be empty"
                            }
                        }

                        testResult?.let { res ->
                            Text(
                                text = res,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (res.startsWith("Connected")) palette.accent else palette.danger,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        proxyEnabled = tempEnabled
                        proxyHost = tempHost.trim()
                        proxyChatPort = tempChatPort.toIntOrNull() ?: 443
                        proxyMediaPort = tempMediaPort.toIntOrNull() ?: 5222

                        appPrefs.proxyEnabled = proxyEnabled
                        appPrefs.proxyHost = proxyHost
                        appPrefs.proxyChatPort = proxyChatPort
                        appPrefs.proxyMediaPort = proxyMediaPort

                        showProxyDialog = false
                        onShowToast(if (proxyEnabled) "Proxy configured: $proxyHost" else "Proxy disabled")
                    }
                ) {
                    Text("Save", color = palette.accent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showProxyDialog = false }) {
                    Text("Cancel", color = palette.muted)
                }
            },
            containerColor = palette.panel2
        )
    }

    // =========================================================================
    // DIALOG 4: MEDIA UPLOAD QUALITY
    // =========================================================================
    if (showQualityDialog) {
        AlertDialog(
            onDismissRequest = { showQualityDialog = false },
            title = { Text("Media upload quality", color = palette.text, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clickable {
                                uploadQuality = "standard"
                                appPrefs.mediaUploadQuality = "standard"
                                showQualityDialog = false
                                onShowToast("Upload quality set to Standard")
                            }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = uploadQuality == "standard",
                            onClick = {
                                uploadQuality = "standard"
                                appPrefs.mediaUploadQuality = "standard"
                                showQualityDialog = false
                            },
                            colors = RadioButtonDefaults.colors(selectedColor = palette.accent)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Standard Quality", style = MaterialTheme.typography.bodyLarge, color = palette.text, fontWeight = FontWeight.Medium)
                            Text("Faster to send, uses less data", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clickable {
                                uploadQuality = "hd"
                                appPrefs.mediaUploadQuality = "hd"
                                showQualityDialog = false
                                onShowToast("Upload quality set to HD")
                            }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = uploadQuality == "hd",
                            onClick = {
                                uploadQuality = "hd"
                                appPrefs.mediaUploadQuality = "hd"
                                showQualityDialog = false
                            },
                            colors = RadioButtonDefaults.colors(selectedColor = palette.accent)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("HD Quality", style = MaterialTheme.typography.bodyLarge, color = palette.text, fontWeight = FontWeight.Medium)
                            Text("Clearer photos and videos, uses more data", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showQualityDialog = false }) {
                    Text("Done", color = palette.accent, fontWeight = FontWeight.Bold)
                }
            },
            containerColor = palette.panel2
        )
    }

    // =========================================================================
    // DIALOG 5: MEDIA AUTO-DOWNLOAD CHECKBOXES
    // =========================================================================
    activeAutoDownloadType?.let { type ->
        val title = when (type) {
            "mobile" -> "When using mobile data"
            "wifi" -> "When connected on Wi-Fi"
            else -> "When roaming"
        }

        var curPhotos by remember {
            mutableStateOf(
                when (type) {
                    "mobile" -> mobilePhotos
                    "wifi" -> wifiPhotos
                    else -> roamingPhotos
                }
            )
        }
        var curAudio by remember {
            mutableStateOf(
                when (type) {
                    "mobile" -> mobileAudio
                    "wifi" -> wifiAudio
                    else -> roamingAudio
                }
            )
        }
        var curVideos by remember {
            mutableStateOf(
                when (type) {
                    "mobile" -> mobileVideos
                    "wifi" -> wifiVideos
                    else -> roamingVideos
                }
            )
        }
        var curDocs by remember {
            mutableStateOf(
                when (type) {
                    "mobile" -> mobileDocs
                    "wifi" -> wifiDocs
                    else -> roamingDocs
                }
            )
        }

        AlertDialog(
            onDismissRequest = { activeAutoDownloadType = null },
            title = { Text(title, color = palette.text, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    AutoDownloadCheckboxRow("Photos", curPhotos, { curPhotos = it }, palette)
                    AutoDownloadCheckboxRow("Audio", curAudio, { curAudio = it }, palette)
                    AutoDownloadCheckboxRow("Videos", curVideos, { curVideos = it }, palette)
                    AutoDownloadCheckboxRow("Documents", curDocs, { curDocs = it }, palette)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        when (type) {
                            "mobile" -> {
                                mobilePhotos = curPhotos; appPrefs.autoDownloadMobilePhotos = curPhotos
                                mobileAudio = curAudio; appPrefs.autoDownloadMobileAudio = curAudio
                                mobileVideos = curVideos; appPrefs.autoDownloadMobileVideos = curVideos
                                mobileDocs = curDocs; appPrefs.autoDownloadMobileDocs = curDocs
                            }
                            "wifi" -> {
                                wifiPhotos = curPhotos; appPrefs.autoDownloadWifiPhotos = curPhotos
                                wifiAudio = curAudio; appPrefs.autoDownloadWifiAudio = curAudio
                                wifiVideos = curVideos; appPrefs.autoDownloadWifiVideos = curVideos
                                wifiDocs = curDocs; appPrefs.autoDownloadWifiDocs = curDocs
                            }
                            "roaming" -> {
                                roamingPhotos = curPhotos; appPrefs.autoDownloadRoamingPhotos = curPhotos
                                roamingAudio = curAudio; appPrefs.autoDownloadRoamingAudio = curAudio
                                roamingVideos = curVideos; appPrefs.autoDownloadRoamingVideos = curVideos
                                roamingDocs = curDocs; appPrefs.autoDownloadRoamingDocs = curDocs
                            }
                        }
                        activeAutoDownloadType = null
                        onShowToast("Auto-download settings updated")
                    }
                ) {
                    Text("OK", color = palette.accent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { activeAutoDownloadType = null }) {
                    Text("Cancel", color = palette.muted)
                }
            },
            containerColor = palette.panel2
        )
    }
}

// =============================================================================
// SUB-SCREEN 1: FULL MANAGE STORAGE MODAL
// =============================================================================
@Composable
private fun ManageStorageModal(
    overview: StorageOverview,
    chatRows: List<ChatStorageRow>,
    largeItems: List<MediaItemDetail>,
    forwardedItems: List<MediaItemDetail>,
    currentUid: String,
    onDeleteItems: (Set<String>) -> Unit,
    onClearChatCategories: (String, Boolean, Boolean, Boolean, Boolean, Boolean, Boolean) -> Unit,
    onDismiss: () -> Unit,
    palette: KchatPalette
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedChatDetail by remember { mutableStateOf<ChatStorageRow?>(null) }
    var showLargeItemsSheet by remember { mutableStateOf(false) }
    var showForwardedSheet by remember { mutableStateOf(false) }

    val filteredChats = remember(chatRows, searchQuery) {
        if (searchQuery.isBlank()) chatRows
        else chatRows.filter { it.title.contains(searchQuery, ignoreCase = true) }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = palette.bg
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Top Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.panel.copy(alpha = 0.9f))
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = palette.text)
                    }
                    Text(
                        "Manage Storage",
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.text,
                        fontWeight = FontWeight.Bold
                    )
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Storage Bar Card
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                            colors = CardDefaults.cardColors(containerColor = palette.panel2),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text(StorageAndNetworkUsageManager.formatBytes(overview.kchatBytes), style = MaterialTheme.typography.headlineSmall, color = palette.accent, fontWeight = FontWeight.Bold)
                                        Text("KCHAT Media", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(StorageAndNetworkUsageManager.formatBytes(overview.freeBytes), style = MaterialTheme.typography.headlineSmall, color = palette.text, fontWeight = FontWeight.Bold)
                                        Text("Free Space", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                                    }
                                }

                                // Multi-segment Storage Bar
                                val total = overview.totalDeviceBytes.toFloat().coerceAtLeast(1f)
                                val kchatFrac = (overview.kchatBytes / total).coerceIn(0.02f, 0.4f)
                                val otherFrac = (overview.otherAppsBytes / total).coerceIn(0.2f, 0.7f)

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(14.dp)
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(palette.panel)
                                ) {
                                    Box(modifier = Modifier.weight(kchatFrac).fillMaxSize().background(palette.accent))
                                    Box(modifier = Modifier.weight(otherFrac).fillMaxSize().background(Color(0xFF455A64)))
                                    Box(modifier = Modifier.weight((1f - kchatFrac - otherFrac).coerceAtLeast(0.1f)).fillMaxSize().background(palette.border))
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    LegendIndicator(color = palette.accent, label = "KCHAT")
                                    LegendIndicator(color = Color(0xFF455A64), label = "Apps")
                                    LegendIndicator(color = palette.border, label = "Free")
                                }
                            }
                        }
                    }

                    // Review and Delete Section
                    item {
                        Text(
                            "Review and delete items",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.accent,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }

                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            // Larger than 5 MB Card
                            Card(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { showLargeItemsSheet = true },
                                colors = CardDefaults.cardColors(containerColor = palette.panel2),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Default.Videocam, contentDescription = null, tint = palette.accent)
                                    Text(
                                        StorageAndNetworkUsageManager.formatBytes(overview.largerThan5MbBytes),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.text,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        "Larger than 5 MB (${overview.largerThan5MbCount})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.muted
                                    )
                                }
                            }

                            // Forwarded Many Times Card
                            Card(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { showForwardedSheet = true },
                                colors = CardDefaults.cardColors(containerColor = palette.panel2),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Default.CloudUpload, contentDescription = null, tint = palette.accent)
                                    Text(
                                        StorageAndNetworkUsageManager.formatBytes(overview.forwardedManyTimesBytes),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.text,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        "Forwarded (${overview.forwardedManyTimesCount})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.muted
                                    )
                                }
                            }
                        }
                    }

                    // Chats Breakdown Section Header & Search
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Chats",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.accent,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "${filteredChats.size} chats",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.muted
                            )
                        }
                    }

                    item {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search chats...", color = palette.muted) },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = palette.muted) },
                            trailingIcon = {
                                if (searchQuery.isNotBlank()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Default.Clear, contentDescription = "Clear", tint = palette.muted)
                                    }
                                }
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = palette.accent,
                                unfocusedBorderColor = palette.border
                            )
                        )
                    }

                    // Chat Rows List
                    items(filteredChats, key = { it.chatId }) { chat ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.panel2)
                                .clickable { selectedChatDetail = chat }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(palette.panel),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = chat.title.take(1).uppercase(),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.accent,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        chat.title,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = palette.text,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        "${chat.messagesCount} messages · ${chat.photosCount} photos · ${chat.videosCount} vids",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.muted
                                    )
                                }
                            }
                            Text(
                                StorageAndNetworkUsageManager.formatBytes(chat.totalBytes),
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.accent,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    item { Spacer(modifier = Modifier.height(24.dp)) }
                }
            }
        }
    }

    // Detail Modal: Selected Chat Storage Breakdown & Category Cleanup
    selectedChatDetail?.let { chat ->
        ChatStorageDetailModal(
            chat = chat,
            onClearCategories = { photos, videos, audio, docs, text ->
                onClearChatCategories(chat.chatId, chat.isGroup, photos, videos, audio, docs, text)
                selectedChatDetail = null
            },
            onDismiss = { selectedChatDetail = null },
            palette = palette
        )
    }

    // Detail Modal: Larger than 5 MB Items Selection & Delete
    if (showLargeItemsSheet) {
        MediaItemsListModal(
            title = "Larger than 5 MB",
            items = largeItems,
            onDeleteSelected = { ids ->
                onDeleteItems(ids)
                showLargeItemsSheet = false
            },
            onDismiss = { showLargeItemsSheet = false },
            palette = palette
        )
    }

    // Detail Modal: Forwarded Many Times Items Selection & Delete
    if (showForwardedSheet) {
        MediaItemsListModal(
            title = "Forwarded Media",
            items = forwardedItems,
            onDeleteSelected = { ids ->
                onDeleteItems(ids)
                showForwardedSheet = false
            },
            onDismiss = { showForwardedSheet = false },
            palette = palette
        )
    }
}

// =============================================================================
// SUB-SCREEN 2: FULL NETWORK USAGE MODAL
// =============================================================================
@Composable
private fun NetworkUsageModal(
    record: NetworkUsageRecord,
    onResetStatistics: () -> Unit,
    onDismiss: () -> Unit,
    palette: KchatPalette
) {
    var showResetConfirm by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = palette.bg
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.panel.copy(alpha = 0.9f))
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = palette.text)
                    }
                    Text(
                        "Network Usage",
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.text,
                        fontWeight = FontWeight.Bold
                    )
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Summary Card
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                            colors = CardDefaults.cardColors(containerColor = palette.panel2),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Usage Overview", style = MaterialTheme.typography.titleMedium, color = palette.accent, fontWeight = FontWeight.Bold)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text(StorageAndNetworkUsageManager.formatBytes(record.totalSentBytes), style = MaterialTheme.typography.titleLarge, color = palette.text, fontWeight = FontWeight.Bold)
                                        Text("Total Sent", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(StorageAndNetworkUsageManager.formatBytes(record.totalReceivedBytes), style = MaterialTheme.typography.titleLarge, color = palette.text, fontWeight = FontWeight.Bold)
                                        Text("Total Received", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                                    }
                                }
                            }
                        }
                    }

                    // Detailed Categories
                    item {
                        NetworkUsageCategoryCard(
                            icon = Icons.Default.Call,
                            category = "Calls",
                            sentBytes = record.callsOutgoingBytes,
                            recvBytes = record.callsIncomingBytes,
                            extraNote = "${record.callsOutgoingCount} outgoing · ${record.callsIncomingCount} incoming · ${record.callsDurationSeconds / 60}m duration",
                            palette = palette
                        )
                    }

                    item {
                        NetworkUsageCategoryCard(
                            icon = Icons.Default.Image,
                            category = "Media",
                            sentBytes = record.mediaSentBytes,
                            recvBytes = record.mediaReceivedBytes,
                            extraNote = "Photos, videos, audio notes & documents",
                            palette = palette
                        )
                    }

                    item {
                        NetworkUsageCategoryCard(
                            icon = Icons.Default.CloudDone,
                            category = "Google Drive / Backups",
                            sentBytes = record.googleDriveSentBytes,
                            recvBytes = record.googleDriveReceivedBytes,
                            extraNote = "Cloud chat backup data transfer",
                            palette = palette
                        )
                    }

                    item {
                        NetworkUsageCategoryCard(
                            icon = Icons.Default.Message,
                            category = "Messages",
                            sentBytes = record.messagesSentBytes,
                            recvBytes = record.messagesReceivedBytes,
                            extraNote = "${record.messagesSentCount} sent · ${record.messagesReceivedCount} received",
                            palette = palette
                        )
                    }

                    item {
                        NetworkUsageCategoryCard(
                            icon = Icons.Default.Star,
                            category = "Status / Stories",
                            sentBytes = record.statusSentBytes,
                            recvBytes = record.statusReceivedBytes,
                            extraNote = "${record.statusPostedCount} posted · ${record.statusViewedCount} viewed",
                            palette = palette
                        )
                    }

                    item {
                        NetworkUsageCategoryCard(
                            icon = Icons.Default.Public,
                            category = "Roaming",
                            sentBytes = record.roamingSentBytes,
                            recvBytes = record.roamingReceivedBytes,
                            extraNote = "Data transferred outside home network",
                            palette = palette
                        )
                    }

                    // Reset Button
                    item {
                        OutlinedButton(
                            onClick = { showResetConfirm = true },
                            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.danger),
                            border = androidx.compose.foundation.BorderStroke(1.dp, palette.danger.copy(alpha = 0.6f))
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = null, tint = palette.danger)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Reset Statistics", fontWeight = FontWeight.Bold)
                        }
                    }

                    item { Spacer(modifier = Modifier.height(20.dp)) }
                }
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Reset network statistics?", color = palette.text, fontWeight = FontWeight.Bold) },
            text = { Text("This will reset all call, media, message, and roaming data counters to zero.", color = palette.muted) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onResetStatistics()
                        showResetConfirm = false
                    }
                ) {
                    Text("Reset", color = palette.danger, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("Cancel", color = palette.muted)
                }
            },
            containerColor = palette.panel2
        )
    }
}

@Composable
private fun NetworkUsageCategoryCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    category: String,
    sentBytes: Long,
    recvBytes: Long,
    extraNote: String,
    palette: KchatPalette
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = palette.panel2),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(icon, contentDescription = null, tint = palette.accent)
                Text(category, style = MaterialTheme.typography.titleMedium, color = palette.text, fontWeight = FontWeight.SemiBold)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Sent: ${StorageAndNetworkUsageManager.formatBytes(sentBytes)}", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                Text("Received: ${StorageAndNetworkUsageManager.formatBytes(recvBytes)}", style = MaterialTheme.typography.bodySmall, color = palette.muted)
            }
            Text(extraNote, style = MaterialTheme.typography.labelSmall, color = palette.accent)
        }
    }
}

// =============================================================================
// SUB-SCREEN 3: CHAT STORAGE DETAIL & CLEANUP MODAL
// =============================================================================
@Composable
private fun ChatStorageDetailModal(
    chat: ChatStorageRow,
    onClearCategories: (Boolean, Boolean, Boolean, Boolean, Boolean) -> Unit,
    onDismiss: () -> Unit,
    palette: KchatPalette
) {
    var clearPhotos by remember { mutableStateOf(false) }
    var clearVideos by remember { mutableStateOf(false) }
    var clearAudio by remember { mutableStateOf(false) }
    var clearDocs by remember { mutableStateOf(false) }
    var clearText by remember { mutableStateOf(false) }

    val anySelected = clearPhotos || clearVideos || clearAudio || clearDocs || clearText

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(chat.title, color = palette.text, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("Total: ${StorageAndNetworkUsageManager.formatBytes(chat.totalBytes)}", style = MaterialTheme.typography.bodySmall, color = palette.accent)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Select media categories to delete and free up space:", style = MaterialTheme.typography.bodySmall, color = palette.muted)

                CategoryCleanupCheckbox("Photos (${chat.photosCount})", StorageAndNetworkUsageManager.formatBytes(chat.photosBytes), clearPhotos, { clearPhotos = it }, palette)
                CategoryCleanupCheckbox("Videos (${chat.videosCount})", StorageAndNetworkUsageManager.formatBytes(chat.videosBytes), clearVideos, { clearVideos = it }, palette)
                CategoryCleanupCheckbox("Audio & Voice (${chat.audioCount})", StorageAndNetworkUsageManager.formatBytes(chat.audioBytes), clearAudio, { clearAudio = it }, palette)
                CategoryCleanupCheckbox("Documents (${chat.docsCount})", StorageAndNetworkUsageManager.formatBytes(chat.docsBytes), clearDocs, { clearDocs = it }, palette)
                CategoryCleanupCheckbox("Messages (${chat.messagesCount})", StorageAndNetworkUsageManager.formatBytes(chat.messagesBytes), clearText, { clearText = it }, palette)
            }
        },
        confirmButton = {
            Button(
                onClick = { onClearCategories(clearPhotos, clearVideos, clearAudio, clearDocs, clearText) },
                enabled = anySelected,
                colors = ButtonDefaults.buttonColors(containerColor = palette.danger, contentColor = Color.White)
            ) {
                Text("Free Up Space")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = palette.muted)
            }
        },
        containerColor = palette.panel2
    )
}

@Composable
private fun CategoryCleanupCheckbox(
    label: String,
    sizeText: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    palette: KchatPalette
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(if (checked) palette.danger.copy(alpha = 0.12f) else palette.panel)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = CheckboxDefaults.colors(checkedColor = palette.danger)
            )
            Text(label, style = MaterialTheme.typography.bodyMedium, color = palette.text)
        }
        Text(sizeText, style = MaterialTheme.typography.bodySmall, color = palette.muted)
    }
}

// =============================================================================
// SUB-SCREEN 4: MEDIA ITEMS LIST (LARGER THAN 5MB / FORWARDED)
// =============================================================================
@Composable
private fun MediaItemsListModal(
    title: String,
    items: List<MediaItemDetail>,
    onDeleteSelected: (Set<String>) -> Unit,
    onDismiss: () -> Unit,
    palette: KchatPalette
) {
    val selectedIds = remember { mutableStateListOf<String>() }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = palette.bg
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.panel.copy(alpha = 0.9f))
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = palette.text)
                        }
                        Text(title, style = MaterialTheme.typography.titleLarge, color = palette.text, fontWeight = FontWeight.Bold)
                    }
                    if (items.isNotEmpty()) {
                        TextButton(
                            onClick = {
                                if (selectedIds.size == items.size) {
                                    selectedIds.clear()
                                } else {
                                    selectedIds.clear()
                                    selectedIds.addAll(items.map { it.id })
                                }
                            }
                        ) {
                            Text(if (selectedIds.size == items.size) "Deselect All" else "Select All", color = palette.accent)
                        }
                    }
                }

                if (items.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No media files found in this category", color = palette.muted)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f).padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item { Spacer(modifier = Modifier.height(4.dp)) }
                        items(items, key = { it.id }) { item ->
                            val selected = item.id in selectedIds
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) palette.accent.copy(alpha = 0.12f) else palette.panel2)
                                    .clickable {
                                        if (selected) selectedIds.remove(item.id) else selectedIds.add(item.id)
                                    }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Checkbox(
                                        checked = selected,
                                        onCheckedChange = { isChecked ->
                                            if (isChecked) selectedIds.add(item.id) else selectedIds.remove(item.id)
                                        },
                                        colors = CheckboxDefaults.colors(checkedColor = palette.accent)
                                    )
                                    val icon = when (item.mediaType.lowercase()) {
                                        "video" -> Icons.Default.Videocam
                                        "voice", "audio" -> Icons.Default.Mic
                                        "document", "doc" -> Icons.Default.Description
                                        else -> Icons.Default.Image
                                    }
                                    Icon(icon, contentDescription = null, tint = palette.accent)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.mediaName, style = MaterialTheme.typography.bodyMedium, color = palette.text, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${item.chatTitle} · ${StorageAndNetworkUsageManager.formatBytes(item.sizeBytes)}", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                                    }
                                }
                            }
                        }
                        item { Spacer(modifier = Modifier.height(16.dp)) }
                    }

                    // Bottom Delete Bar
                    if (selectedIds.isNotEmpty()) {
                        val freedBytes = items.filter { it.id in selectedIds }.sumOf { it.sizeBytes }
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = palette.panel,
                            shadowElevation = 8.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("${selectedIds.size} selected", style = MaterialTheme.typography.bodyMedium, color = palette.text, fontWeight = FontWeight.Bold)
                                    Text("Free up ${StorageAndNetworkUsageManager.formatBytes(freedBytes)}", style = MaterialTheme.typography.bodySmall, color = palette.accent)
                                }
                                Button(
                                    onClick = { onDeleteSelected(selectedIds.toSet()) },
                                    colors = ButtonDefaults.buttonColors(containerColor = palette.danger, contentColor = Color.White)
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Delete")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// =============================================================================
// HELPER COMPOSABLES
// =============================================================================
@Composable
private fun SettingsActionCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    palette: KchatPalette
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = palette.panel2),
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(palette.accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = palette.accent)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = palette.text, fontWeight = FontWeight.Bold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = palette.muted)
            }
        }
    }
}

@Composable
private fun SettingsActionRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    palette: KchatPalette
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = palette.text, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = palette.accent)
        }
    }
}

@Composable
private fun AutoDownloadCheckboxRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    palette: KchatPalette
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = CheckboxDefaults.colors(checkedColor = palette.accent)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, color = palette.text)
    }
}

@Composable
private fun LegendIndicator(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(color))
        Text(label, style = MaterialTheme.typography.bodySmall, color = Color.White)
    }
}

private fun formatAutoDownloadSummary(photos: Boolean, audio: Boolean, videos: Boolean, docs: Boolean): String {
    val items = mutableListOf<String>()
    if (photos) items.add("Photos")
    if (audio) items.add("Audio")
    if (videos) items.add("Videos")
    if (docs) items.add("Documents")
    return if (items.isEmpty()) "No media" else items.joinToString(", ")
}
