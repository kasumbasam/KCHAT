package com.example.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import com.example.util.AppPreferencesStore
import com.example.util.SavedAccountSummary
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class KchatAuthUser(
    val uid: String,
    val displayName: String? = null,
    val phoneNumber: String? = null
)

fun FirebaseUser.toKchatAuthUser(): KchatAuthUser = KchatAuthUser(
    uid = uid,
    displayName = displayName,
    phoneNumber = phoneNumber
)

fun isFirebaseConfigured(context: Context): Boolean =
    runCatching { FirebaseApp.getApps(context.applicationContext).isNotEmpty() }.getOrDefault(false)

object LocalAuthSession {
    private val _currentUser = MutableStateFlow<KchatAuthUser?>(null)
    val currentUser: StateFlow<KchatAuthUser?> = _currentUser.asStateFlow()

    fun setLocalUser(user: KchatAuthUser?) {
        _currentUser.value = user
    }

    fun signInWithPhone(phoneNumber: String, displayName: String? = null): KchatAuthUser {
        val normalized = phoneNumber.trim().replace(" ", "").replace("-", "")
        val digits = normalized.filter(Char::isDigit).ifBlank { "user" }
        val user = KchatAuthUser(
            uid = "local_phone_$digits",
            displayName = displayName?.trim()?.takeIf { it.isNotBlank() } ?: normalized,
            phoneNumber = normalized
        )
        _currentUser.value = user
        return user
    }

    fun signInWithSavedAccount(saved: SavedAccountSummary): KchatAuthUser {
        val cleanPhone = saved.phoneNumber.trim()
        val label = saved.username.trim().ifBlank { cleanPhone.ifBlank { "KCHAT User" } }
        val user = KchatAuthUser(
            uid = saved.uid,
            displayName = label,
            phoneNumber = cleanPhone.ifBlank { null }
        )
        _currentUser.value = user
        return user
    }
}

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun restoreActiveLocalSessionIfPresent(context: Context): KchatAuthUser {
    LocalAuthSession.currentUser.value?.let { return it }
    val prefs = AppPreferencesStore(context.applicationContext)
    val account = prefs.getOrCreateDeviceAccount()
    prefs.isSessionActive = true
    prefs.hasSeenWelcome = true
    return LocalAuthSession.signInWithSavedAccount(account)
}

fun attemptAutoSignIn(
    context: Context,
    rememberAccountAndDevice: Boolean = true,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit
) {
    if (!isFirebaseConfigured(context)) {
        restoreActiveLocalSessionIfPresent(context)
        onAuthSuccess()
        return
    }
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
    } else {
        restoreActiveLocalSessionIfPresent(context)
        onAuthSuccess()
    }
}

fun signOut(
    context: Context,
    scope: CoroutineScope,
    onBeforeSignOut: suspend () -> Unit = {},
    onSignOutComplete: () -> Unit = {}
) {
    AppPreferencesStore(context.applicationContext).isSessionActive = false
    if (!isFirebaseConfigured(context)) {
        scope.launch {
            withContext(NonCancellable) {
                try {
                    onBeforeSignOut()
                } catch (_: Exception) {
                }
                LocalAuthSession.setLocalUser(null)
                onSignOutComplete()
            }
        }
        return
    }
    scope.launch {
        withContext(NonCancellable) {
            try {
                onBeforeSignOut()
            } catch (_: Exception) {
            }
            try {
                Firebase.auth.signOut()
            } finally {
                onSignOutComplete()
            }
        }
    }
}
