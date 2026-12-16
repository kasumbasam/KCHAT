package com.example.ui

import android.content.Context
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.data.ContactEntry
import com.example.ui.theme.KchatPalette
import com.example.ui.theme.LocalKchatPalette
import com.example.util.AppPreferencesStore
import com.example.util.CallRingtoneItem
import com.example.util.LightColorItem
import com.example.util.NotificationAudioAndVibeHelper
import com.example.util.NotificationToneItem
import com.example.util.PopupItem
import com.example.util.VibrationItem

@Composable
fun NotificationsSettingsSection(
    appPrefs: AppPreferencesStore,
    contacts: List<ContactEntry>,
    onShowToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalKchatPalette.current
    val context = LocalContext.current

    // State bindings
    var conversationTones by remember { mutableStateOf(appPrefs.conversationTonesEnabled) }
    var reminders by remember { mutableStateOf(appPrefs.remindersEnabled) }

    // Messages
    var msgTone by remember { mutableStateOf(appPrefs.messageNotificationTone) }
    var msgVibe by remember { mutableStateOf(appPrefs.messageVibration) }
    var msgPopup by remember { mutableStateOf(appPrefs.messagePopup) }
    var msgLight by remember { mutableStateOf(appPrefs.messageLightColor) }
    var msgHighPriority by remember { mutableStateOf(appPrefs.messageHighPriority) }
    var msgReactions by remember { mutableStateOf(appPrefs.messageReactionNotifications) }

    // Groups
    var grpTone by remember { mutableStateOf(appPrefs.groupNotificationTone) }
    var grpVibe by remember { mutableStateOf(appPrefs.groupVibration) }
    var grpLight by remember { mutableStateOf(appPrefs.groupLightColor) }
    var grpHighPriority by remember { mutableStateOf(appPrefs.groupHighPriority) }
    var grpReactions by remember { mutableStateOf(appPrefs.groupReactionNotifications) }

    // Calls
    var callRingtone by remember { mutableStateOf(appPrefs.callRingtone) }
    var callVibe by remember { mutableStateOf(appPrefs.callVibration) }

    // Status
    var statusNotifs by remember { mutableStateOf(appPrefs.statusNotificationsEnabled) }

    // Dialog state controllers
    var activeDialogType by remember { mutableStateOf<String?>(null) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showResetConfirmDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 32.dp)
    ) {
        // Top Toolbar action row for Overflow Menu (Reset Notification Settings)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Notification Preferences",
                style = MaterialTheme.typography.titleMedium,
                color = palette.accent,
                fontWeight = FontWeight.Bold
            )
            Box {
                IconButton(
                    onClick = { showOverflowMenu = true },
                    modifier = Modifier.testTag("notification_settings_overflow")
                ) {
                    Icon(Icons.Default.MoreVert, contentDescription = "More options", tint = palette.text)
                }
                DropdownMenu(
                    expanded = showOverflowMenu,
                    onDismissRequest = { showOverflowMenu = false },
                    modifier = Modifier.background(palette.panel2)
                ) {
                    DropdownMenuItem(
                        text = { Text("Reset notification settings", color = palette.text) },
                        onClick = {
                            showOverflowMenu = false
                            showResetConfirmDialog = true
                        }
                    )
                }
            }
        }

        // --- CONVERSATION TONES ---
        NotificationSwitchRow(
            title = "Conversation tones",
            subtitle = "Play sounds for incoming and outgoing messages while a chat is open",
            checked = conversationTones,
            onCheckedChange = {
                conversationTones = it
                appPrefs.conversationTonesEnabled = it
                if (it) NotificationAudioAndVibeHelper.playConversationTone(outgoing = true)
            },
            palette = palette
        )

        // --- REMINDERS ---
        NotificationSwitchRow(
            title = "Reminders",
            subtitle = "Get occasional reminders about unread messages and unseen status updates",
            checked = reminders,
            onCheckedChange = {
                reminders = it
                appPrefs.remindersEnabled = it
            },
            palette = palette
        )

        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = palette.border.copy(alpha = 0.5f))

        // --- SECTION: MESSAGES ---
        SectionHeader(title = "Messages", subtitle = "Single & direct chat notifications", palette = palette)

        NotificationValueRow(
            title = "Notification tone",
            value = NotificationAudioAndVibeHelper.getNotificationToneLabel(msgTone),
            onClick = { activeDialogType = "msg_tone" },
            palette = palette
        )

        NotificationValueRow(
            title = "Vibrate",
            value = NotificationAudioAndVibeHelper.getVibrationLabel(msgVibe),
            onClick = { activeDialogType = "msg_vibe" },
            palette = palette
        )

        NotificationValueRow(
            title = "Popup notification",
            value = NotificationAudioAndVibeHelper.getPopupLabel(msgPopup),
            onClick = { activeDialogType = "msg_popup" },
            palette = palette
        )

        NotificationColorValueRow(
            title = "Light",
            item = NotificationAudioAndVibeHelper.getLightColorItem(msgLight),
            onClick = { activeDialogType = "msg_light" },
            palette = palette
        )

        NotificationSwitchRow(
            title = "Use high priority notifications",
            subtitle = "Show previews of notifications at the top of the screen",
            checked = msgHighPriority,
            onCheckedChange = {
                msgHighPriority = it
                appPrefs.messageHighPriority = it
            },
            palette = palette
        )

        NotificationSwitchRow(
            title = "Reaction notifications",
            subtitle = "Show notifications for reactions to messages you send",
            checked = msgReactions,
            onCheckedChange = {
                msgReactions = it
                appPrefs.messageReactionNotifications = it
            },
            palette = palette
        )

        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = palette.border.copy(alpha = 0.5f))

        // --- SECTION: GROUPS ---
        SectionHeader(title = "Groups", subtitle = "Group message & member alerts", palette = palette)

        NotificationValueRow(
            title = "Notification tone",
            value = NotificationAudioAndVibeHelper.getNotificationToneLabel(grpTone),
            onClick = { activeDialogType = "grp_tone" },
            palette = palette
        )

        NotificationValueRow(
            title = "Vibrate",
            value = NotificationAudioAndVibeHelper.getVibrationLabel(grpVibe),
            onClick = { activeDialogType = "grp_vibe" },
            palette = palette
        )

        NotificationColorValueRow(
            title = "Light",
            item = NotificationAudioAndVibeHelper.getLightColorItem(grpLight),
            onClick = { activeDialogType = "grp_light" },
            palette = palette
        )

        NotificationSwitchRow(
            title = "Use high priority notifications",
            subtitle = "Show previews of group notifications at the top of the screen",
            checked = grpHighPriority,
            onCheckedChange = {
                grpHighPriority = it
                appPrefs.groupHighPriority = it
            },
            palette = palette
        )

        NotificationSwitchRow(
            title = "Reaction notifications",
            subtitle = "Show notifications for reactions to group messages you send",
            checked = grpReactions,
            onCheckedChange = {
                grpReactions = it
                appPrefs.groupReactionNotifications = it
            },
            palette = palette
        )

        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = palette.border.copy(alpha = 0.5f))

        // --- SECTION: CALLS ---
        SectionHeader(title = "Calls", subtitle = "Voice & video call ringtone", palette = palette)

        NotificationValueRow(
            title = "Ringtone",
            value = NotificationAudioAndVibeHelper.getCallRingtoneLabel(callRingtone),
            onClick = { activeDialogType = "call_ringtone" },
            palette = palette
        )

        NotificationValueRow(
            title = "Vibrate",
            value = NotificationAudioAndVibeHelper.getVibrationLabel(callVibe),
            onClick = { activeDialogType = "call_vibe" },
            palette = palette
        )

        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = palette.border.copy(alpha = 0.5f))

        // --- SECTION: STATUS ---
        SectionHeader(title = "Status", subtitle = "Stories & updates from contacts", palette = palette)

        NotificationSwitchRow(
            title = "Status notifications",
            subtitle = "Get notified when contacts share new stories or status updates",
            checked = statusNotifs,
            onCheckedChange = {
                statusNotifs = it
                appPrefs.statusNotificationsEnabled = it
            },
            palette = palette
        )
    }

    // --- DIALOGS ---

    // 1. Message Tone Picker
    if (activeDialogType == "msg_tone") {
        SingleSelectDialog(
            title = "Notification tone",
            items = NotificationAudioAndVibeHelper.notificationTones.map { it.key to it.label },
            selectedKey = msgTone,
            onSelect = {
                msgTone = it
                appPrefs.messageNotificationTone = it
                NotificationAudioAndVibeHelper.playNotificationTone(it)
            },
            onDismiss = { activeDialogType = null },
            palette = palette
        )
    }

    // 2. Message Vibration Picker
    if (activeDialogType == "msg_vibe") {
        SingleSelectDialog(
            title = "Vibrate",
            items = NotificationAudioAndVibeHelper.vibrationOptions.map { it.key to it.label },
            selectedKey = msgVibe,
            onSelect = {
                msgVibe = it
                appPrefs.messageVibration = it
                NotificationAudioAndVibeHelper.vibrate(context, it)
            },
            onDismiss = { activeDialogType = null },
            palette = palette
        )
    }

    // 3. Message Popup Picker
    if (activeDialogType == "msg_popup") {
        SingleSelectDialog(
            title = "Popup notification",
            items = NotificationAudioAndVibeHelper.popupOptions.map { it.key to it.label },
            selectedKey = msgPopup,
            onSelect = {
                msgPopup = it
                appPrefs.messagePopup = it
            },
            onDismiss = { activeDialogType = null },
            palette = palette
        )
    }

    // 4. Message Light Picker
    if (activeDialogType == "msg_light") {
        ColorSelectDialog(
            title = "Light",
            items = NotificationAudioAndVibeHelper.lightColorOptions,
            selectedKey = msgLight,
            onSelect = {
                msgLight = it
                appPrefs.messageLightColor = it
            },
            onDismiss = { activeDialogType = null },
            palette = palette
        )
    }

    // 5. Group Tone Picker
    if (activeDialogType == "grp_tone") {
        SingleSelectDialog(
            title = "Group notification tone",
            items = NotificationAudioAndVibeHelper.notificationTones.map { it.key to it.label },
            selectedKey = grpTone,
            onSelect = {
                grpTone = it
                appPrefs.groupNotificationTone = it
                NotificationAudioAndVibeHelper.playNotificationTone(it)
            },
            onDismiss = { activeDialogType = null },
            palette = palette
        )
    }

    // 6. Group Vibration Picker
    if (activeDialogType == "grp_vibe") {
        SingleSelectDialog(
            title = "Group vibrate",
            items = NotificationAudioAndVibeHelper.vibrationOptions.map { it.key to it.label },
            selectedKey = grpVibe,
            onSelect = {
                grpVibe = it
                appPrefs.groupVibration = it
                NotificationAudioAndVibeHelper.vibrate(context, it)
            },
            onDismiss = { activeDialogType = null },
            palette = palette
        )
    }

    // 7. Group Light Picker
    if (activeDialogType == "grp_light") {
        ColorSelectDialog(
            title = "Group light",
            items = NotificationAudioAndVibeHelper.lightColorOptions,
            selectedKey = grpLight,
            onSelect = {
                grpLight = it
                appPrefs.groupLightColor = it
            },
            onDismiss = { activeDialogType = null },
            palette = palette
        )
    }

    // 8. Call Ringtone Picker
    if (activeDialogType == "call_ringtone") {
        SingleSelectDialog(
            title = "Call ringtone",
            items = NotificationAudioAndVibeHelper.callRingtones.map { it.key to it.label },
            selectedKey = callRingtone,
            onSelect = {
                callRingtone = it
                appPrefs.callRingtone = it
                NotificationAudioAndVibeHelper.playCallRingtone(it)
            },
            onDismiss = { activeDialogType = null },
            palette = palette
        )
    }

    // 9. Call Vibration Picker
    if (activeDialogType == "call_vibe") {
        SingleSelectDialog(
            title = "Call vibrate",
            items = NotificationAudioAndVibeHelper.vibrationOptions.map { it.key to it.label },
            selectedKey = callVibe,
            onSelect = {
                callVibe = it
                appPrefs.callVibration = it
                NotificationAudioAndVibeHelper.vibrate(context, it)
            },
            onDismiss = { activeDialogType = null },
            palette = palette
        )
    }

    // 10. Reset Confirmation Dialog
    if (showResetConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showResetConfirmDialog = false },
            title = { Text("Reset notification settings?", color = palette.text, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Reset all notification settings, including custom notification tones, vibrations, popup rules, and light colors to default?",
                    color = palette.muted
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        appPrefs.resetNotificationPreferences()
                        conversationTones = appPrefs.conversationTonesEnabled
                        reminders = appPrefs.remindersEnabled
                        msgTone = appPrefs.messageNotificationTone
                        msgVibe = appPrefs.messageVibration
                        msgPopup = appPrefs.messagePopup
                        msgLight = appPrefs.messageLightColor
                        msgHighPriority = appPrefs.messageHighPriority
                        msgReactions = appPrefs.messageReactionNotifications
                        grpTone = appPrefs.groupNotificationTone
                        grpVibe = appPrefs.groupVibration
                        grpLight = appPrefs.groupLightColor
                        grpHighPriority = appPrefs.groupHighPriority
                        grpReactions = appPrefs.groupReactionNotifications
                        callRingtone = appPrefs.callRingtone
                        callVibe = appPrefs.callVibration
                        statusNotifs = appPrefs.statusNotificationsEnabled
                        showResetConfirmDialog = false
                        onShowToast("Notification settings reset to defaults")
                    }
                ) {
                    Text("Reset", color = palette.accent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirmDialog = false }) {
                    Text("Cancel", color = palette.muted)
                }
            },
            containerColor = palette.panel2
        )
    }
}

@Composable
private fun SectionHeader(title: String, subtitle: String, palette: KchatPalette) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = palette.accent,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = palette.muted
        )
    }
}

@Composable
private fun NotificationSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    palette: KchatPalette
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 16.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = palette.text, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = palette.muted)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = palette.accent,
                uncheckedThumbColor = palette.muted,
                uncheckedTrackColor = palette.panel
            )
        )
    }
}

@Composable
private fun NotificationValueRow(
    title: String,
    value: String,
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
            Text(value, style = MaterialTheme.typography.bodySmall, color = palette.accent)
        }
    }
}

@Composable
private fun NotificationColorValueRow(
    title: String,
    item: LightColorItem,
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
            Text(item.label, style = MaterialTheme.typography.bodySmall, color = palette.accent)
        }
        if (item.key != "none") {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(item.color)
                    .border(1.dp, palette.border, CircleShape)
            )
        }
    }
}

@Composable
private fun SingleSelectDialog(
    title: String,
    items: List<Pair<String, String>>,
    selectedKey: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
    palette: KchatPalette
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, color = palette.text, fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                items.forEach { (key, label) ->
                    val selected = key == selectedKey
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clickable {
                                onSelect(key)
                            }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selected,
                            onClick = { onSelect(key) },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = palette.accent,
                                unselectedColor = palette.muted
                            )
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (selected) palette.accent else palette.text,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done", color = palette.accent, fontWeight = FontWeight.Bold)
            }
        },
        containerColor = palette.panel2
    )
}

@Composable
private fun ColorSelectDialog(
    title: String,
    items: List<LightColorItem>,
    selectedKey: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
    palette: KchatPalette
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, color = palette.text, fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                items.forEach { item ->
                    val selected = item.key == selectedKey
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clickable {
                                onSelect(item.key)
                            }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selected,
                            onClick = { onSelect(item.key) },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = palette.accent,
                                unselectedColor = palette.muted
                            )
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        if (item.key != "none") {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(item.color)
                                    .border(1.dp, palette.border, CircleShape)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                        }
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (selected) palette.accent else palette.text,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done", color = palette.accent, fontWeight = FontWeight.Bold)
            }
        },
        containerColor = palette.panel2
    )
}
