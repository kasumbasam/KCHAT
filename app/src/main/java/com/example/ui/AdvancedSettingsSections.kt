package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.ChatGroup
import com.example.data.PrivateChat
import com.example.data.PublicProfile
import com.example.data.UserAccount
import com.example.ui.theme.LocalKchatPalette
import com.example.util.AppIconManager
import com.example.util.KchatLocalization
import com.example.util.KchatSoundEngine
import com.example.util.SavedAccountSummary
import com.example.util.VoiceChangerPreset

@Composable
fun SoundAndVoiceSettingsSection(
    userAccount: UserAccount?,
    onUpdateUserPreferences: (Map<String, Any>, String?) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    hasNotificationPermission: Boolean
) {
    val palette = LocalKchatPalette.current
    val context = LocalContext.current
    val voiceManager = remember(context) { VoiceNoteManager(context) }
    var isRecordingTest by remember { mutableStateOf(false) }
    var testAudioUri by remember { mutableStateOf<String?>(null) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            isRecordingTest = voiceManager.startRecording()
        }
    }

    DisposableEffect(voiceManager) {
        onDispose {
            voiceManager.stopPlayback()
            voiceManager.stopRecording(cancel = true)
        }
    }

    val activePreset = userAccount?.voiceChangerPreset ?: "normal"
    val msgSoundEnabled = userAccount?.msgArrivedSoundEnabled ?: true
    val msgSoundStyle = userAccount?.msgArrivedSoundStyle ?: "crystal"
    val audiousEnabled = userAccount?.audiousArrivalSoundEnabled ?: true
    val audiousStyle = userAccount?.audiousArrivalSoundStyle ?: "aura"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Voice Changer Effect", style = MaterialTheme.typography.titleMedium, color = palette.accent, fontWeight = FontWeight.Bold)
        Text(
            "Transform voice notes across Man → Woman, Woman → Man, Child → Man, or Baby pitch when playing voice messages.",
            style = MaterialTheme.typography.bodySmall,
            color = palette.muted
        )

        VoiceChangerPreset.entries.forEach { preset ->
            val selected = activePreset == preset.key
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selected) palette.accent.copy(alpha = 0.16f) else palette.panel)
                    .border(1.dp, if (selected) palette.accent else palette.border, RoundedCornerShape(12.dp))
                    .clickable {
                        onUpdateUserPreferences(
                            mapOf("voiceChangerPreset" to preset.key),
                            "Voice effect: ${preset.label}"
                        )
                    }
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Default.GraphicEq, contentDescription = null, tint = palette.accent)
                    Column {
                        Text(preset.label, style = MaterialTheme.typography.titleSmall, color = palette.text)
                        Text("Pitch ${preset.pitch}x · Speed ${preset.speed}x", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                    }
                }
                if (selected) Icon(Icons.Default.Check, contentDescription = "Selected", tint = palette.accent)
            }
        }

        // Record & preview selected voice preset
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(palette.panel)
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = {
                    if (isRecordingTest) {
                        testAudioUri = voiceManager.stopRecording(cancel = false)
                        isRecordingTest = false
                    } else {
                        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                        if (granted) {
                            isRecordingTest = voiceManager.startRecording()
                        } else {
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isRecordingTest) palette.danger else palette.accent,
                    contentColor = Color(0xFF001419)
                ),
                modifier = Modifier.weight(1f)
            ) {
                Icon(if (isRecordingTest) Icons.Default.Stop else Icons.Default.Mic, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isRecordingTest) "Stop Sample" else "Record Test Voice")
            }
            OutlinedButton(
                onClick = {
                    val uri = testAudioUri ?: return@OutlinedButton
                    voiceManager.playDataUri(uri, activePreset) {}
                },
                enabled = testAudioUri != null && !isRecordingTest
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = "Play voice sample", tint = palette.accent)
                Spacer(modifier = Modifier.width(4.dp))
                Text("Play Effect")
            }
        }

        HorizontalDivider(color = palette.border)

        Text("In-Chat Sounds (App-Only Media Audio)", style = MaterialTheme.typography.titleMedium, color = palette.accent, fontWeight = FontWeight.Bold)
        Text(
            "Plays only when opening a group or private chat — completely independent of phone notification ringtones.",
            style = MaterialTheme.typography.bodySmall,
            color = palette.muted
        )

        Row(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(palette.panel).padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Message Arrived Sound", style = MaterialTheme.typography.titleSmall, color = palette.text)
                Text("Custom chime while reading an active chat", style = MaterialTheme.typography.bodySmall, color = palette.muted)
            }
            Switch(
                checked = msgSoundEnabled,
                onCheckedChange = { onUpdateUserPreferences(mapOf("msgArrivedSoundEnabled" to it), null) }
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
            KchatSoundEngine.messageArrivedStyles.forEach { (key, label) ->
                FilterChip(
                    selected = msgSoundStyle == key,
                    onClick = {
                        KchatSoundEngine.playMessageArrivedSound(key)
                        onUpdateUserPreferences(mapOf("msgArrivedSoundStyle" to key), "Message sound: $label")
                    },
                    label = { Text(label) }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(palette.panel).padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Audious Arrival Sound", style = MaterialTheme.typography.titleSmall, color = palette.text)
                Text("Plays exclusively when entering a group or private chat", style = MaterialTheme.typography.bodySmall, color = palette.muted)
            }
            Switch(
                checked = audiousEnabled,
                onCheckedChange = { onUpdateUserPreferences(mapOf("audiousArrivalSoundEnabled" to it), null) }
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
            KchatSoundEngine.audiousArrivalStyles.forEach { (key, label) ->
                FilterChip(
                    selected = audiousStyle == key,
                    onClick = {
                        KchatSoundEngine.playAudiousArrivalSound(key)
                        onUpdateUserPreferences(mapOf("audiousArrivalSoundStyle" to key), "Audious sound: $label")
                    },
                    label = { Text(label) }
                )
            }
        }

        HorizontalDivider(color = palette.border)

        Row(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(palette.panel).padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text("Offline >5m Unsent Alerts", style = MaterialTheme.typography.titleSmall, color = palette.text)
                Text(
                    if (hasNotificationPermission) "Active: alerts when any message stays unsent for 5+ mins."
                    else "Allow notifications so KCHAT can warn you if messages wait >5 mins.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.muted
                )
            }
            if (!hasNotificationPermission) {
                OutlinedButton(onClick = onRequestNotificationPermission) {
                    Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Allow")
                }
            } else {
                Icon(Icons.Default.Check, contentDescription = "Enabled", tint = palette.accent)
            }
        }
    }
}

@Composable
fun ChatAutomationSection(
    userAccount: UserAccount?,
    privateChats: List<PrivateChat>,
    groups: List<ChatGroup>,
    currentUserId: String,
    onUpdateUserPreferences: (Map<String, Any>, String?) -> Unit
) {
    val palette = LocalKchatPalette.current
    val enabled = userAccount?.automationEnabled ?: false
    val scope = userAccount?.automationScope ?: "all_private"
    val targetIds = userAccount?.automationTargetIds.orEmpty()
    var persona by remember(userAccount?.automationPersona) {
        mutableStateOf(userAccount?.automationPersona ?: "Reply politely and concisely on my behalf.")
    }

    val scopes = listOf(
        "all_private" to "All Private Chats",
        "all_groups" to "All Groups",
        "all_chats" to "All Chats",
        "manual" to "Manually Selected Chats"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(palette.panel).padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Default.SmartToy, contentDescription = null, tint = palette.accent)
                Column {
                    Text("AI Bot Auto-Responder", style = MaterialTheme.typography.titleSmall, color = palette.text)
                    Text("Automatically answer incoming messages on your behalf", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                }
            }
            Switch(
                checked = enabled,
                onCheckedChange = { onUpdateUserPreferences(mapOf("automationEnabled" to it), if (it) "Chat automation enabled" else "Chat automation paused") }
            )
        }

        Text("Step 1 · Choose Target Point Chat", style = MaterialTheme.typography.titleMedium, color = palette.accent, fontWeight = FontWeight.Bold)
        scopes.forEach { (key, label) ->
            val selected = scope == key
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selected) palette.accent.copy(alpha = 0.16f) else palette.panel)
                    .border(1.dp, if (selected) palette.accent else palette.border, RoundedCornerShape(12.dp))
                    .clickable { onUpdateUserPreferences(mapOf("automationScope" to key), "Scope: $label") }
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(label, style = MaterialTheme.typography.bodyLarge, color = palette.text)
                if (selected) Icon(Icons.Default.Check, contentDescription = "Selected", tint = palette.accent)
            }
        }

        if (scope == "manual") {
            Text("Select Chats & Groups for AI Bot", style = MaterialTheme.typography.titleSmall, color = palette.text)
            if (privateChats.isEmpty() && groups.isEmpty()) {
                Text("No conversations yet.", color = palette.muted, style = MaterialTheme.typography.bodySmall)
            }
            privateChats.forEach { chat ->
                val peerIdx = chat.participantUids.indexOfFirst { it != currentUserId }.coerceAtLeast(0)
                val peerName = chat.participantNames.getOrNull(peerIdx) ?: "Private Chat"
                val checked = targetIds.contains(chat.id)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.panel)
                        .clickable {
                            val next = if (checked) targetIds - chat.id else (targetIds + chat.id).distinct()
                            onUpdateUserPreferences(mapOf("automationTargetIds" to next), null)
                        }
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = checked, onCheckedChange = { isChecked ->
                        val next = if (isChecked) (targetIds + chat.id).distinct() else targetIds - chat.id
                        onUpdateUserPreferences(mapOf("automationTargetIds" to next), null)
                    })
                    Text("$peerName (Private)", color = palette.text)
                }
            }
            groups.forEach { grp ->
                val checked = targetIds.contains(grp.id)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.panel)
                        .clickable {
                            val next = if (checked) targetIds - grp.id else (targetIds + grp.id).distinct()
                            onUpdateUserPreferences(mapOf("automationTargetIds" to next), null)
                        }
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = checked, onCheckedChange = { isChecked ->
                        val next = if (isChecked) (targetIds + grp.id).distinct() else targetIds - grp.id
                        onUpdateUserPreferences(mapOf("automationTargetIds" to next), null)
                    })
                    Text("${grp.name} (Group)", color = palette.text)
                }
            }
        }

        Text("Step 2 · AI Bot Instructions", style = MaterialTheme.typography.titleMedium, color = palette.accent, fontWeight = FontWeight.Bold)
        OutlinedTextField(
            value = persona,
            onValueChange = { if (it.length <= 280) persona = it },
            label = { Text("Reply tone & instructions") },
            maxLines = 3,
            modifier = Modifier.fillMaxWidth()
        )
        Button(
            onClick = { onUpdateUserPreferences(mapOf("automationPersona" to persona.trim()), "Bot persona saved") },
            colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = Color(0xFF001419)),
            modifier = Modifier.fillMaxWidth()
        ) { Text("Save Automation Persona") }
    }
}

@Composable
fun GeneralSettingsSection(
    userAccount: UserAccount?,
    savedAccounts: List<SavedAccountSummary>,
    currentUserId: String,
    enterToSend: Boolean,
    onEnterToSendChange: (Boolean) -> Unit,
    rememberAccountAndDevice: Boolean = true,
    onRememberAccountAndDeviceChange: (Boolean) -> Unit = {},
    trustedDeviceLabel: String = "",
    onUpdateUserPreferences: (Map<String, Any>, String?) -> Unit,
    onUpdateProfileQuick: (String, String) -> Unit,
    onApplyAppIcon: (String) -> Unit,
    onOpenTestUrl: (String) -> Unit,
    onAddAnotherAccount: () -> Unit,
    onSwitchSavedAccount: (SavedAccountSummary) -> Unit = { onAddAnotherAccount() }
) {
    val palette = LocalKchatPalette.current
    val currentLang = userAccount?.language ?: "en"
    val currentIcon = userAccount?.appIcon ?: "default"
    val browserEnabled = userAccount?.inAppBrowserEnabled ?: true

    var usernameInput by remember(userAccount?.username) { mutableStateOf(userAccount?.username.orEmpty()) }
    var phoneInput by remember(userAccount?.phoneNumber) { mutableStateOf(userAccount?.phoneNumber.orEmpty()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Language", style = MaterialTheme.typography.titleMedium, color = palette.accent, fontWeight = FontWeight.Bold)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            KchatLocalization.languages.forEach { lang ->
                FilterChip(
                    selected = currentLang == lang.code,
                    onClick = { onUpdateUserPreferences(mapOf("language" to lang.code), "Language: ${lang.displayName}") },
                    leadingIcon = { Icon(Icons.Default.Language, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text(lang.displayName) }
                )
            }
        }

        HorizontalDivider(color = palette.border)

        Text("Change App Icon", style = MaterialTheme.typography.titleMedium, color = palette.accent, fontWeight = FontWeight.Bold)
        AppIconManager.IconOption.entries.forEach { opt ->
            val selected = currentIcon == opt.key
            val swatchColor = when (opt) {
                AppIconManager.IconOption.DEFAULT -> Color(0xFF0A1424)
                AppIconManager.IconOption.CYAN -> Color(0xFF00D9FF)
                AppIconManager.IconOption.OBSIDIAN -> Color(0xFF1F2937)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selected) palette.accent.copy(alpha = 0.16f) else palette.panel)
                    .border(1.dp, if (selected) palette.accent else palette.border, RoundedCornerShape(12.dp))
                    .clickable {
                        onApplyAppIcon(opt.key)
                        onUpdateUserPreferences(mapOf("appIcon" to opt.key), "App icon changed to ${opt.label}")
                    }
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(
                        modifier = Modifier.size(34.dp).clip(CircleShape).background(swatchColor).border(2.dp, palette.accent, CircleShape)
                    )
                    Text(opt.label, style = MaterialTheme.typography.titleSmall, color = palette.text)
                }
                if (selected) Icon(Icons.Default.Check, contentDescription = "Selected", tint = palette.accent)
            }
        }

        HorizontalDivider(color = palette.border)

        Text("Built-in In-App Browser", style = MaterialTheme.typography.titleMedium, color = palette.accent, fontWeight = FontWeight.Bold)
        Row(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(palette.panel).padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Open Links Inside KCHAT", style = MaterialTheme.typography.titleSmall, color = palette.text)
                Text("Open external web links smoothly inside the built-in browser", style = MaterialTheme.typography.bodySmall, color = palette.muted)
            }
            Switch(
                checked = browserEnabled,
                onCheckedChange = { onUpdateUserPreferences(mapOf("inAppBrowserEnabled" to it), null) }
            )
        }
        OutlinedButton(
            onClick = { onOpenTestUrl("https://www.wikipedia.org") },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.OpenInBrowser, contentDescription = null, tint = palette.accent)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Launch In-App Browser")
        }

        HorizontalDivider(color = palette.border)

        Row(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(palette.panel).padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Enter Key Sends Message", style = MaterialTheme.typography.titleSmall, color = palette.text)
                Text("Press keyboard Send/Enter to deliver right away", style = MaterialTheme.typography.bodySmall, color = palette.muted)
            }
            Switch(checked = enterToSend, onCheckedChange = onEnterToSendChange)
        }

        Row(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(palette.panel).padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Remember Account & This Device", style = MaterialTheme.typography.titleSmall, color = palette.text)
                Text(
                    if (trustedDeviceLabel.isNotBlank()) "Keep $trustedDeviceLabel signed in automatically"
                    else "Skip repeated sign-in prompts every time you open KCHAT",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.muted
                )
            }
            Switch(
                checked = rememberAccountAndDevice,
                onCheckedChange = onRememberAccountAndDeviceChange,
                modifier = Modifier.testTag("remember_account_general_switch")
            )
        }

        HorizontalDivider(color = palette.border)

        Text("Change Username & Number", style = MaterialTheme.typography.titleMedium, color = palette.accent, fontWeight = FontWeight.Bold)
        OutlinedTextField(
            value = usernameInput,
            onValueChange = { if (it.length <= 40) usernameInput = it },
            label = { Text("Username") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = phoneInput,
            onValueChange = { if (it.length <= 30) phoneInput = it },
            label = { Text("Phone Number") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Button(
            onClick = { onUpdateProfileQuick(usernameInput, phoneInput) },
            colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = Color(0xFF001419)),
            modifier = Modifier.fillMaxWidth()
        ) { Text("Update Username & Number") }

        HorizontalDivider(color = palette.border)

        Text("Accounts in Same App (${savedAccounts.size})", style = MaterialTheme.typography.titleMedium, color = palette.accent, fontWeight = FontWeight.Bold)
        savedAccounts.forEach { acc ->
            val isCurrent = acc.uid == currentUserId
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.panel)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Default.AccountCircle, contentDescription = null, tint = if (isCurrent) palette.accent else palette.muted)
                    Column {
                        Text(acc.username, color = palette.text, style = MaterialTheme.typography.titleSmall)
                        if (acc.phoneNumber.isNotBlank() && acc.phoneNumber != acc.username) {
                            Text(acc.phoneNumber, color = palette.muted, style = MaterialTheme.typography.bodySmall)
                        }
                        if (acc.rememberedDeviceName.isNotBlank()) {
                            Text("Remembered on ${acc.rememberedDeviceName}", color = palette.accent, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                if (isCurrent) {
                    Text("Active", color = palette.accent, style = MaterialTheme.typography.labelLarge)
                } else {
                    TextButton(onClick = { onSwitchSavedAccount(acc) }) { Text("Switch") }
                }
            }
        }
        Button(
            onClick = onAddAnotherAccount,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB), contentColor = Color.White),
            modifier = Modifier.fillMaxWidth().testTag("add_another_account_button")
        ) { Text("Use Another Phone Number") }
    }
}

@Composable
fun SetPinDialog(
    initialEnabled: Boolean,
    onDismiss: () -> Unit,
    onSavePin: (enabled: Boolean, pin: String) -> Unit
) {
    val palette = LocalKchatPalette.current
    var pin by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Set 4-Digit App Lock PIN") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Enter 4 digits required when opening KCHAT:", style = MaterialTheme.typography.bodyMedium)
                OutlinedTextField(
                    value = pin,
                    onValueChange = { next ->
                        val digits = next.filter { it.isDigit() }.take(4)
                        pin = digits
                    },
                    label = { Text("4-Digit PIN") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (pin.length == 4) {
                        onSavePin(true, pin)
                        onDismiss()
                    }
                },
                enabled = pin.length == 4,
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = Color(0xFF001419))
            ) { Text("Enable Lock") }
        },
        dismissButton = {
            Row {
                if (initialEnabled) {
                    TextButton(onClick = { onSavePin(false, ""); onDismiss() }) {
                        Text("Turn Off", color = palette.danger)
                    }
                }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        }
    )
}

@Composable
fun AddGroupMembersDialog(
    group: ChatGroup,
    allProfiles: List<PublicProfile>,
    onDismiss: () -> Unit,
    onAddMembers: (List<PublicProfile>) -> Unit
) {
    val palette = LocalKchatPalette.current
    val candidates = remember(group.memberUids, allProfiles) {
        allProfiles.filter { !group.memberUids.contains(it.userId) }
    }
    val selected = remember { mutableStateListOf<PublicProfile>() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Members (${group.memberUids.size} / 5,000)") },
        text = {
            if (candidates.isEmpty()) {
                Text("All visible KCHAT users are already in ${group.name}.", color = palette.muted)
            } else {
                Column(modifier = Modifier.height(240.dp).verticalScroll(rememberScrollState())) {
                    candidates.forEach { p ->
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
                onClick = {
                    onAddMembers(selected.toList())
                    onDismiss()
                },
                enabled = selected.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = Color(0xFF001419))
            ) { Text("Add Selected") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
