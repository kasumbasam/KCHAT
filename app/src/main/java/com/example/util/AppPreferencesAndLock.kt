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
    val tabChat: String,
    val tabGroup: String,
    val tabCall: String,
    val tabStories: String,
    val searchPlaceholder: String,
    val askAiTitle: String,
    val settingsTitle: String,
    val welcomeHeadline: String,
    val welcomeCta: String
)

object KchatLocalization {
    val languages = listOf(
        KchatLocalizedLabels("en", "English", "CHAT", "GROUP", "CALL", "STORIES", "Search chats, groups, people...", "Ask KCHAT AI", "Settings", "Welcome to KCHAT", "Continue to Sign In"),
        KchatLocalizedLabels("sw", "Kiswahili", "GUMZO", "KUNDI", "SIMU", "HALI", "Tafuta gumzo, vikundi, watu...", "Uliza KCHAT AI", "Mipangilio", "Karibu KCHAT", "Endelea Kuingia"),
        KchatLocalizedLabels("fr", "Français", "DISCUSSIONS", "GROUPES", "APPELS", "STATUTS", "Rechercher discussions, groupes...", "Demander à KCHAT AI", "Paramètres", "Bienvenue sur KCHAT", "Continuer vers la connexion"),
        KchatLocalizedLabels("es", "Español", "CHATS", "GRUPOS", "LLAMADAS", "ESTADOS", "Buscar chats, grupos, personas...", "Preguntar a KCHAT AI", "Ajustes", "Bienvenido a KCHAT", "Continuar para iniciar sesión"),
        KchatLocalizedLabels("ar", "العربية", "الدردشة", "المجموعات", "المكالمات", "الحالات", "ابحث في المحادثات والمجموعات...", "اسأل KCHAT AI", "الإعدادات", "مرحباً بك في KCHAT", "المتابعة لتسجيل الدخول"),
        KchatLocalizedLabels("lg", "Luganda", "EMBOOZI", "EBIBINA", "AMASIMU", "EMBEERA", "Noonya emboozi, ebibina, abantu...", "Buuza KCHAT AI", "Enteekateeka", "Tukusanyukidde ku KCHAT", "Weyongereyo Okuyingira")
    )

    fun forCode(code: String?): KchatLocalizedLabels =
        languages.firstOrNull { it.code == code } ?: languages.first()
}
