package com.example.util

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class SavedAccountSummary(
    val uid: String,
    val username: String,
    val email: String
)

class AppPreferencesStore(context: Context) {

    private val prefs = context.getSharedPreferences("kchat_local_prefs", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    var hasSeenWelcome: Boolean
        get() = prefs.getBoolean("has_seen_welcome", false)
        set(value) = prefs.edit().putBoolean("has_seen_welcome", value).apply()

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

    fun upsertSavedAccount(account: SavedAccountSummary) {
        val current = getSavedAccounts().filter { it.uid != account.uid }.toMutableList()
        current.add(0, account)
        prefs.edit().putString("saved_accounts_json", json.encodeToString(current.take(6))).apply()
    }

    fun removeSavedAccount(uid: String) {
        val current = getSavedAccounts().filter { it.uid != uid }
        prefs.edit().putString("saved_accounts_json", json.encodeToString(current)).apply()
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
