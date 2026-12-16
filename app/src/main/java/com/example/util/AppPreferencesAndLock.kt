package com.example.util

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

@Serializable
data class SavedAccountSummary(
    val uid: String,
    val username: String,
    val phoneNumber: String = "",
    val lastActiveMs: Long = 0L,
    val rememberedDeviceName: String = ""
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
