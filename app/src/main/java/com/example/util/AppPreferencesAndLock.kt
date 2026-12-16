package com.example.util

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.example.data.StoryItem
import com.google.firebase.Timestamp
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.Date
import java.util.UUID

@Serializable
data class SavedAccountSummary(
    val uid: String,
    val username: String,
    val phoneNumber: String = "",
    val lastActiveMs: Long = 0L,
    val rememberedDeviceName: String = ""
)

@Serializable
data class ArchivedStoryRecord(
    val id: String,
    val authorId: String,
    val authorName: String,
    val authorPhotoData: String? = null,
    val storyType: String = "text",
    val text: String = "",
    val mediaData: String? = null,
    val caption: String? = null,
    val backgroundColor: Long = 0xFF063B46,
    val fontStyle: String = "sans",
    val textAlign: String = "center",
    val bold: Boolean = false,
    val italic: Boolean = false,
    val audience: String = "all_contacts",
    val visibleToUids: List<String> = emptyList(),
    val allowSharing: Boolean = true,
    val likedBy: List<String> = emptyList(),
    val viewedBy: List<String> = emptyList(),
    val viewerTimestamps: Map<String, Long> = emptyMap(),
    val replyCount: Long = 0L,
    val taggedNames: List<String>? = null,
    val expiresAtMillis: Long = 0L,
    val createdAtMs: Long = 0L
) {
    fun toStoryItem(): StoryItem = StoryItem(
        id = id,
        authorId = authorId,
        authorName = authorName,
        authorPhotoData = authorPhotoData,
        storyType = storyType,
        text = text,
        mediaData = mediaData,
        caption = caption,
        backgroundColor = backgroundColor,
        fontStyle = fontStyle,
        textAlign = textAlign,
        bold = bold,
        italic = italic,
        audience = audience,
        visibleToUids = visibleToUids,
        allowSharing = allowSharing,
        likedBy = likedBy,
        viewedBy = viewedBy,
        viewerTimestamps = viewerTimestamps,
        replyCount = replyCount,
        taggedNames = taggedNames,
        expiresAtMillis = expiresAtMillis,
        createdAt = Timestamp(Date(createdAtMs.takeIf { it > 0L } ?: System.currentTimeMillis())),
        updatedAt = Timestamp(Date(createdAtMs.takeIf { it > 0L } ?: System.currentTimeMillis()))
    )
}

fun StoryItem.toArchivedRecord(): ArchivedStoryRecord = ArchivedStoryRecord(
    id = id,
    authorId = authorId,
    authorName = authorName,
    authorPhotoData = authorPhotoData,
    storyType = storyType,
    text = text,
    mediaData = mediaData,
    caption = caption,
    backgroundColor = backgroundColor,
    fontStyle = fontStyle,
    textAlign = textAlign,
    bold = bold,
    italic = italic,
    audience = audience,
    visibleToUids = visibleToUids,
    allowSharing = allowSharing,
    likedBy = likedBy,
    viewedBy = viewedBy,
    viewerTimestamps = viewerTimestamps,
    replyCount = replyCount,
    taggedNames = taggedNames,
    expiresAtMillis = expiresAtMillis,
    createdAtMs = createdAt?.toDate()?.time ?: System.currentTimeMillis()
)

class AppPreferencesStore(context: Context) {

    private val prefs = context.getSharedPreferences("kchat_local_prefs", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    var hasSeenWelcome: Boolean
        get() = prefs.getBoolean("has_seen_welcome", false)
        set(value) = prefs.edit().putBoolean("has_seen_welcome", value).apply()

    var isSessionActive: Boolean
        get() = prefs.getBoolean("is_session_active", false)
        set(value) = prefs.edit().putBoolean("is_session_active", value).apply()

    var rememberAccountAndDevice: Boolean
        get() = prefs.getBoolean("remember_account_and_device", true)
        set(value) = prefs.edit().putBoolean("remember_account_and_device", value).apply()

    var lastSignedInUid: String
        get() = prefs.getString("last_signed_in_uid", "") ?: ""
        set(value) = prefs.edit().putString("last_signed_in_uid", value).apply()

    val deviceId: String
        get() {
            val existing = prefs.getString("trusted_device_id", null)
            if (!existing.isNullOrBlank()) return existing
            val created = UUID.randomUUID().toString()
            prefs.edit().putString("trusted_device_id", created).apply()
            return created
        }

    var deviceTrustedSinceMs: Long
        get() {
            val existing = prefs.getLong("trusted_device_since_ms", 0L)
            if (existing > 0L) return existing
            val now = System.currentTimeMillis()
            prefs.edit().putLong("trusted_device_since_ms", now).apply()
            return now
        }
        set(value) = prefs.edit().putLong("trusted_device_since_ms", value).apply()

    fun getDeviceDisplayName(): String {
        val mfg = Build.MANUFACTURER.orEmpty().trim().replaceFirstChar { it.uppercase() }
        val model = Build.MODEL.orEmpty().trim()
        val hardware = when {
            model.isBlank() && mfg.isBlank() -> "Android Device"
            model.startsWith(mfg, ignoreCase = true) -> model
            mfg.isBlank() -> model
            else -> "$mfg $model"
        }
        val os = Build.VERSION.RELEASE?.takeIf { it.isNotBlank() } ?: "${Build.VERSION.SDK_INT}"
        return "$hardware · Android $os".take(60)
    }

    fun getTrustedDeviceLabel(): String {
        val shortTag = deviceId.take(4).uppercase()
        return "${getDeviceDisplayName()} [$shortTag]".take(75)
    }

    var appLockEnabled: Boolean
        get() = prefs.getBoolean("app_lock_enabled", false)
        set(value) = prefs.edit().putBoolean("app_lock_enabled", value).apply()

    var appLockPin: String
        get() = prefs.getString("app_lock_pin", "") ?: ""
        set(value) = prefs.edit().putString("app_lock_pin", value).apply()

    var enterToSend: Boolean
        get() = prefs.getBoolean("enter_to_send", false)
        set(value) = prefs.edit().putBoolean("enter_to_send", value).apply()

    var screenSecurityEnabled: Boolean
        get() = prefs.getBoolean("screen_security_enabled", false)
        set(value) = prefs.edit().putBoolean("screen_security_enabled", value).apply()

    var adaptiveMediaEnabled: Boolean
        get() = prefs.getBoolean("adaptive_media_enabled", true)
        set(value) = prefs.edit().putBoolean("adaptive_media_enabled", value).apply()

    var mutedGroupIds: Set<String>
        get() = prefs.getStringSet("muted_group_ids", emptySet()).orEmpty().toSet()
        set(value) = prefs.edit().putStringSet("muted_group_ids", value).apply()

    fun getSavedAccounts(): List<SavedAccountSummary> {
        val raw = prefs.getString("saved_accounts_json", "[]") ?: "[]"
        return try {
            json.decodeFromString(raw)
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun getPreferredSavedAccount(): SavedAccountSummary? {
        val accounts = getSavedAccounts()
        if (accounts.isEmpty()) return null
        val preferredUid = lastSignedInUid
        return accounts.firstOrNull { it.uid == preferredUid } ?: accounts.firstOrNull()
    }

    fun getOrCreateDeviceAccount(): SavedAccountSummary {
        val preferred = getPreferredSavedAccount()
        if (preferred != null) return preferred

        val anySaved = getSavedAccounts().firstOrNull()
        if (anySaved != null) {
            lastSignedInUid = anySaved.uid
            return anySaved
        }

        val deviceShortId = deviceId.filter(Char::isLetterOrDigit).take(8).ifBlank { "kchat" }
        val generatedUid = "device_$deviceShortId"
        val created = SavedAccountSummary(
            uid = generatedUid,
            username = "KCHAT User",
            phoneNumber = "",
            lastActiveMs = System.currentTimeMillis(),
            rememberedDeviceName = getDeviceDisplayName()
        )
        upsertSavedAccount(created)
        isSessionActive = true
        hasSeenWelcome = true
        return created
    }

    fun upsertSavedAccount(account: SavedAccountSummary) {
        val enriched = account.copy(
            lastActiveMs = if (account.lastActiveMs > 0L) account.lastActiveMs else System.currentTimeMillis(),
            rememberedDeviceName = account.rememberedDeviceName.ifBlank { getDeviceDisplayName() }
        )
        val current = getSavedAccounts().filter { it.uid != enriched.uid }.toMutableList()
        current.add(0, enriched)
        lastSignedInUid = enriched.uid
        deviceTrustedSinceMs
        prefs.edit().putString("saved_accounts_json", json.encodeToString(current.take(6))).apply()
    }

    fun removeSavedAccount(uid: String) {
        val current = getSavedAccounts().filter { it.uid != uid }
        if (lastSignedInUid == uid) {
            lastSignedInUid = current.firstOrNull()?.uid ?: ""
        }
        prefs.edit().putString("saved_accounts_json", json.encodeToString(current)).apply()
    }

    fun clearAllRememberedAccounts() {
        lastSignedInUid = ""
        isSessionActive = false
        prefs.edit().putString("saved_accounts_json", "[]").apply()
    }

    fun getOfflineChatSecondsToday(): Int {
        val todayStr = java.time.LocalDate.now().toString()
        val lastDate = prefs.getString("offline_pass_date", "") ?: ""
        if (lastDate != todayStr) {
            prefs.edit().putString("offline_pass_date", todayStr).putInt("offline_pass_seconds", 0).apply()
            return 0
        }
        return prefs.getInt("offline_pass_seconds", 0).coerceIn(0, 7200)
    }

    fun addOfflineChatSeconds(seconds: Int) {
        val todayStr = java.time.LocalDate.now().toString()
        val lastDate = prefs.getString("offline_pass_date", "") ?: ""
        val current = if (lastDate == todayStr) prefs.getInt("offline_pass_seconds", 0) else 0
        val next = (current + seconds).coerceAtMost(7200)
        prefs.edit()
            .putString("offline_pass_date", todayStr)
            .putInt("offline_pass_seconds", next)
            .apply()
    }

    fun hasOfflinePassTimeRemaining(): Boolean {
        return getOfflineChatSecondsToday() < 7200
    }

    fun getAiGeneratedPhotoCount(userId: String): Int {
        val key = "ai_photo_count_${userId.ifBlank { "default" }}"
        return prefs.getInt(key, 0)
    }

    fun incrementAiGeneratedPhotoCount(userId: String): Int {
        val key = "ai_photo_count_${userId.ifBlank { "default" }}"
        val current = prefs.getInt(key, 0)
        val updated = current + 1
        prefs.edit().putInt(key, updated).apply()
        return updated
    }

    var statusArchiveEnabled: Boolean
        get() = prefs.getBoolean("status_archive_enabled", false)
        set(value) = prefs.edit().putBoolean("status_archive_enabled", value).apply()

    fun getArchivedStories(userId: String): List<ArchivedStoryRecord> {
        val key = "archived_stories_${userId.ifBlank { "default" }}"
        val raw = prefs.getString(key, "[]") ?: "[]"
        return try {
            json.decodeFromString<List<ArchivedStoryRecord>>(raw)
                .sortedByDescending { it.createdAtMs }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun upsertArchivedStories(userId: String, activeOwnStories: List<StoryItem>) {
        if (activeOwnStories.isEmpty()) return
        val key = "archived_stories_${userId.ifBlank { "default" }}"
        val existingById = getArchivedStories(userId).associateBy { it.id }.toMutableMap()
        activeOwnStories.forEach { story ->
            val prev = existingById[story.id]
            val incoming = story.toArchivedRecord()
            // Preserve any previously recorded first-view timestamps
            val mergedTimestamps = buildMap {
                prev?.viewerTimestamps?.forEach { (u, ts) -> put(u, ts) }
                incoming.viewerTimestamps.forEach { (u, ts) -> putIfAbsent(u, ts) }
            }
            existingById[story.id] = incoming.copy(viewerTimestamps = mergedTimestamps)
        }
        val trimmed = existingById.values.sortedByDescending { it.createdAtMs }.take(30)
        prefs.edit().putString(key, json.encodeToString(trimmed)).apply()
    }

    fun removeArchivedStory(userId: String, storyId: String) {
        val key = "archived_stories_${userId.ifBlank { "default" }}"
        val remaining = getArchivedStories(userId).filterNot { it.id == storyId }
        prefs.edit().putString(key, json.encodeToString(remaining)).apply()
    }

    fun recordFirstViewTimeIfMissing(storyId: String, viewerUid: String, timestampMs: Long = System.currentTimeMillis()): Long {
        if (storyId.isBlank() || viewerUid.isBlank()) return timestampMs
        val prefKey = "story_view_ts_${storyId}_${viewerUid}"
        val existing = prefs.getLong(prefKey, 0L)
        if (existing > 0L) return existing
        prefs.edit().putLong(prefKey, timestampMs).apply()
        return timestampMs
    }

    fun getFirstViewTime(storyId: String, viewerUid: String): Long? {
        if (storyId.isBlank() || viewerUid.isBlank()) return null
        val value = prefs.getLong("story_view_ts_${storyId}_${viewerUid}", 0L)
        return value.takeIf { it > 0L }
    }

    // --- Settings > Chats Preferences ---
    private val appFilesDir = context.applicationContext.filesDir

    var themeModePref: String
        get() = prefs.getString("chat_theme_mode_pref", "") ?: ""
        set(value) = prefs.edit().putString("chat_theme_mode_pref", value).apply()

    var defaultChatTheme: String
        get() = prefs.getString("default_chat_theme", "default") ?: "default"
        set(value) = prefs.edit().putString("default_chat_theme", value.ifBlank { "default" }).apply()

    var defaultChatWallpaper: String
        get() = prefs.getString("default_chat_wallpaper", "") ?: ""
        set(value) = prefs.edit().putString("default_chat_wallpaper", value).apply()

    fun getDefaultCustomWallpaperData(): String? {
        return try {
            val f = java.io.File(appFilesDir, "default_chat_wallpaper.dat")
            if (f.exists()) f.readText().takeIf { it.isNotBlank() } else null
        } catch (_: Exception) {
            null
        }
    }

    fun saveDefaultCustomWallpaperData(dataUri: String?) {
        try {
            val f = java.io.File(appFilesDir, "default_chat_wallpaper.dat")
            if (dataUri.isNullOrBlank()) {
                if (f.exists()) f.delete()
            } else {
                f.writeText(dataUri.take(450_000))
            }
        } catch (_: Exception) {
        }
    }

    var mediaVisibilityEnabled: Boolean
        get() = prefs.getBoolean("media_visibility_enabled", true)
        set(value) = prefs.edit().putBoolean("media_visibility_enabled", value).apply()

    var chatFontSize: String
        get() = prefs.getString("chat_font_size", "medium") ?: "medium"
        set(value) = prefs.edit().putString("chat_font_size", value).apply()

    var voiceTranscriptsEnabled: Boolean
        get() = prefs.getBoolean("voice_transcripts_enabled", true)
        set(value) = prefs.edit().putBoolean("voice_transcripts_enabled", value).apply()

    var keepChatsArchived: Boolean
        get() = prefs.getBoolean("keep_chats_archived", true)
        set(value) = prefs.edit().putBoolean("keep_chats_archived", value).apply()

    fun setChatArchivedAt(peerUid: String, timestampMs: Long) {
        if (peerUid.isBlank()) return
        prefs.edit().putLong("archived_at_$peerUid", timestampMs).apply()
    }

    fun getChatArchivedAt(peerUid: String): Long {
        if (peerUid.isBlank()) return 0L
        return prefs.getLong("archived_at_$peerUid", 0L)
    }

    var backupProvider: String
        get() = prefs.getString("backup_provider", "Google Drive") ?: "Google Drive"
        set(value) = prefs.edit().putString("backup_provider", value).apply()

    var backupFrequency: String
        get() = prefs.getString("backup_frequency", "Manual only") ?: "Manual only"
        set(value) = prefs.edit().putString("backup_frequency", value).apply()

    var backupIncludeVideos: Boolean
        get() = prefs.getBoolean("backup_include_videos", true)
        set(value) = prefs.edit().putBoolean("backup_include_videos", value).apply()

    var backupEncrypted: Boolean
        get() = prefs.getBoolean("backup_e2ee_enabled", false)
        set(value) = prefs.edit().putBoolean("backup_e2ee_enabled", value).apply()

    var lastBackupTimestampMs: Long
        get() = prefs.getLong("last_backup_ts_ms", 0L)
        set(value) = prefs.edit().putLong("last_backup_ts_ms", value).apply()

    var lastBackupSummary: String
        get() = prefs.getString("last_backup_summary", "Not backed up yet") ?: "Not backed up yet"
        set(value) = prefs.edit().putString("last_backup_summary", value).apply()

    fun getVoiceTranscript(messageId: String): String? {
        if (messageId.isBlank()) return null
        return prefs.getString("voice_transcript_$messageId", null)
    }

    fun saveVoiceTranscript(messageId: String, transcript: String) {
        if (messageId.isBlank() || transcript.isBlank()) return
        prefs.edit().putString("voice_transcript_$messageId", transcript.take(600)).apply()
    }

    // --- Settings > Notifications Preferences ---
    var conversationTonesEnabled: Boolean
        get() = prefs.getBoolean("conversation_tones_enabled", true)
        set(value) = prefs.edit().putBoolean("conversation_tones_enabled", value).apply()

    var remindersEnabled: Boolean
        get() = prefs.getBoolean("reminders_enabled", true)
        set(value) = prefs.edit().putBoolean("reminders_enabled", value).apply()

    var messageNotificationTone: String
        get() = prefs.getString("message_notification_tone", "default") ?: "default"
        set(value) = prefs.edit().putString("message_notification_tone", value).apply()

    var messageVibration: String
        get() = prefs.getString("message_vibration", "default") ?: "default"
        set(value) = prefs.edit().putString("message_vibration", value).apply()

    var messagePopup: String
        get() = prefs.getString("message_popup", "no_popup") ?: "no_popup"
        set(value) = prefs.edit().putString("message_popup", value).apply()

    var messageLightColor: String
        get() = prefs.getString("message_light_color", "white") ?: "white"
        set(value) = prefs.edit().putString("message_light_color", value).apply()

    var messageHighPriority: Boolean
        get() = prefs.getBoolean("message_high_priority", true)
        set(value) = prefs.edit().putBoolean("message_high_priority", value).apply()

    var messageReactionNotifications: Boolean
        get() = prefs.getBoolean("message_reaction_notifications", true)
        set(value) = prefs.edit().putBoolean("message_reaction_notifications", value).apply()

    var groupNotificationTone: String
        get() = prefs.getString("group_notification_tone", "default") ?: "default"
        set(value) = prefs.edit().putString("group_notification_tone", value).apply()

    var groupVibration: String
        get() = prefs.getString("group_vibration", "default") ?: "default"
        set(value) = prefs.edit().putString("group_vibration", value).apply()

    var groupLightColor: String
        get() = prefs.getString("group_light_color", "white") ?: "white"
        set(value) = prefs.edit().putString("group_light_color", value).apply()

    var groupHighPriority: Boolean
        get() = prefs.getBoolean("group_high_priority", true)
        set(value) = prefs.edit().putBoolean("group_high_priority", value).apply()

    var groupReactionNotifications: Boolean
        get() = prefs.getBoolean("group_reaction_notifications", true)
        set(value) = prefs.edit().putBoolean("group_reaction_notifications", value).apply()

    var callRingtone: String
        get() = prefs.getString("call_ringtone", "default") ?: "default"
        set(value) = prefs.edit().putString("call_ringtone", value).apply()

    var callVibration: String
        get() = prefs.getString("call_vibration", "default") ?: "default"
        set(value) = prefs.edit().putString("call_vibration", value).apply()

    var statusNotificationsEnabled: Boolean
        get() = prefs.getBoolean("status_notifications_enabled", true)
        set(value) = prefs.edit().putBoolean("status_notifications_enabled", value).apply()

    fun resetNotificationPreferences() {
        conversationTonesEnabled = true
        remindersEnabled = true
        messageNotificationTone = "default"
        messageVibration = "default"
        messagePopup = "no_popup"
        messageLightColor = "white"
        messageHighPriority = true
        messageReactionNotifications = true
        groupNotificationTone = "default"
        groupVibration = "default"
        groupLightColor = "white"
        groupHighPriority = true
        groupReactionNotifications = true
        callRingtone = "default"
        callVibration = "default"
        statusNotificationsEnabled = true
    }

    // --- Settings > Storage and Data Preferences ---
    var useLessDataForCalls: Boolean
        get() = prefs.getBoolean("use_less_data_for_calls", false)
        set(value) = prefs.edit().putBoolean("use_less_data_for_calls", value).apply()

    var proxyEnabled: Boolean
        get() = prefs.getBoolean("proxy_enabled", false)
        set(value) = prefs.edit().putBoolean("proxy_enabled", value).apply()

    var proxyHost: String
        get() = prefs.getString("proxy_host", "") ?: ""
        set(value) = prefs.edit().putString("proxy_host", value).apply()

    var proxyChatPort: Int
        get() = prefs.getInt("proxy_chat_port", 443)
        set(value) = prefs.edit().putInt("proxy_chat_port", value).apply()

    var proxyMediaPort: Int
        get() = prefs.getInt("proxy_media_port", 5222)
        set(value) = prefs.edit().putInt("proxy_media_port", value).apply()

    var mediaUploadQuality: String
        get() = prefs.getString("media_upload_quality", "standard") ?: "standard"
        set(value) = prefs.edit().putString("media_upload_quality", value).apply()

    // Auto-download preferences: 3 states x 4 types
    var autoDownloadMobilePhotos: Boolean
        get() = prefs.getBoolean("auto_download_mobile_photos", true)
        set(value) = prefs.edit().putBoolean("auto_download_mobile_photos", value).apply()
    var autoDownloadMobileAudio: Boolean
        get() = prefs.getBoolean("auto_download_mobile_audio", false)
        set(value) = prefs.edit().putBoolean("auto_download_mobile_audio", value).apply()
    var autoDownloadMobileVideos: Boolean
        get() = prefs.getBoolean("auto_download_mobile_videos", false)
        set(value) = prefs.edit().putBoolean("auto_download_mobile_videos", value).apply()
    var autoDownloadMobileDocs: Boolean
        get() = prefs.getBoolean("auto_download_mobile_docs", false)
        set(value) = prefs.edit().putBoolean("auto_download_mobile_docs", value).apply()

    var autoDownloadWifiPhotos: Boolean
        get() = prefs.getBoolean("auto_download_wifi_photos", true)
        set(value) = prefs.edit().putBoolean("auto_download_wifi_photos", value).apply()
    var autoDownloadWifiAudio: Boolean
        get() = prefs.getBoolean("auto_download_wifi_audio", true)
        set(value) = prefs.edit().putBoolean("auto_download_wifi_audio", value).apply()
    var autoDownloadWifiVideos: Boolean
        get() = prefs.getBoolean("auto_download_wifi_videos", true)
        set(value) = prefs.edit().putBoolean("auto_download_wifi_videos", value).apply()
    var autoDownloadWifiDocs: Boolean
        get() = prefs.getBoolean("auto_download_wifi_docs", true)
        set(value) = prefs.edit().putBoolean("auto_download_wifi_docs", value).apply()

    var autoDownloadRoamingPhotos: Boolean
        get() = prefs.getBoolean("auto_download_roaming_photos", false)
        set(value) = prefs.edit().putBoolean("auto_download_roaming_photos", value).apply()
    var autoDownloadRoamingAudio: Boolean
        get() = prefs.getBoolean("auto_download_roaming_audio", false)
        set(value) = prefs.edit().putBoolean("auto_download_roaming_audio", value).apply()
    var autoDownloadRoamingVideos: Boolean
        get() = prefs.getBoolean("auto_download_roaming_videos", false)
        set(value) = prefs.edit().putBoolean("auto_download_roaming_videos", value).apply()
    var autoDownloadRoamingDocs: Boolean
        get() = prefs.getBoolean("auto_download_roaming_docs", false)
        set(value) = prefs.edit().putBoolean("auto_download_roaming_docs", value).apply()

    // Network usage stats
    fun getNetworkBytes(key: String, defaultBytes: Long = 0L): Long = prefs.getLong("net_$key", defaultBytes)
    fun addNetworkBytes(key: String, bytes: Long) {
        if (bytes <= 0L) return
        val cur = prefs.getLong("net_$key", 0L)
        prefs.edit().putLong("net_$key", cur + bytes).apply()
    }
    fun getNetworkCount(key: String, defaultCount: Long = 0L): Long = prefs.getLong("net_count_$key", defaultCount)
    fun addNetworkCount(key: String, count: Long = 1L) {
        if (count <= 0L) return
        val cur = prefs.getLong("net_count_$key", 0L)
        prefs.edit().putLong("net_count_$key", cur + count).apply()
    }
    fun resetNetworkStatistics() {
        val keysToRemove = prefs.all.keys.filter { it.startsWith("net_") }
        val editor = prefs.edit()
        keysToRemove.forEach { editor.remove(it) }
        editor.putLong("net_stats_reset_ms", System.currentTimeMillis())
        editor.apply()
    }
    fun getLastNetworkResetMs(): Long = prefs.getLong("net_stats_reset_ms", 0L)
}

object AppIconManager {
    enum class IconOption(val key: String, val label: String, val aliasSuffix: String) {
        DEFAULT("default", "Classic Midnight", "com.example.MainActivityDefault"),
        CYAN("cyan", "Electric Cyan", "com.example.MainActivityCyan"),
        OBSIDIAN("obsidian", "Obsidian Ring", "com.example.MainActivityObsidian")
    }

    fun applyIcon(context: Context, key: String) {
        val pm = context.packageManager
        val chosen = IconOption.entries.firstOrNull { it.key == key } ?: IconOption.DEFAULT
        IconOption.entries.forEach { opt ->
            val state = if (opt == chosen) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            } else {
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            }
            try {
                pm.setComponentEnabledSetting(
                    ComponentName(context.packageName, opt.aliasSuffix),
                    state,
                    PackageManager.DONT_KILL_APP
                )
            } catch (_: Exception) {
            }
        }
    }
}

data class KchatLocalizedLabels(
    val code: String,
    val displayName: String,
    val tabChats: String,
    val tabCalls: String,
    val tabStories: String,
    val tabContacts: String,
    val tabSettings: String,
    val searchPlaceholder: String,
    val askAiTitle: String,
    val settingsTitle: String,
    val welcomeHeadline: String,
    val welcomeCta: String
)

object KchatLocalization {
    val languages = listOf(
        KchatLocalizedLabels("en", "English", "Chats", "Calls", "Stories", "Contacts", "Settings", "Search chats...", "KCHAT AI Assistant", "Settings", "Welcome to KCHAT", "Get Started"),
        KchatLocalizedLabels("sw", "Kiswahili", "Gumzo", "Simu", "Hali", "Anwani", "Mipangilio", "Tafuta gumzo...", "Msaidizi wa KCHAT AI", "Mipangilio", "Karibu KCHAT", "Anza Sasa"),
        KchatLocalizedLabels("fr", "Français", "Chats", "Appels", "Statuts", "Contacts", "Paramètres", "Rechercher...", "Assistant KCHAT AI", "Paramètres", "Bienvenue sur KCHAT", "Commencer"),
        KchatLocalizedLabels("es", "Español", "Chats", "Llamadas", "Estados", "Contactos", "Ajustes", "Buscar chats...", "Asistente KCHAT AI", "Ajustes", "Bienvenido a KCHAT", "Comenzar"),
        KchatLocalizedLabels("ar", "العربية", "الدردشات", "المكالمات", "الحالات", "جهات الاتصال", "الإعدادات", "ابحث في الدردشات...", "مساعد KCHAT AI", "الإعدادات", "مرحباً بك في KCHAT", "ابدأ الآن"),
        KchatLocalizedLabels("lg", "Luganda", "Emboozi", "Amasimu", "Embeera", "Abantu", "Enteekateeka", "Noonya emboozi...", "Omuyambi KCHAT AI", "Enteekateeka", "Tukusanyukidde ku KCHAT", "Tandika")
    )

    fun forCode(code: String?): KchatLocalizedLabels =
        languages.firstOrNull { it.code == code } ?: languages.first()
}
