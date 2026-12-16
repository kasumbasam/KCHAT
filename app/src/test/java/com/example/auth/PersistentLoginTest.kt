package com.example.auth

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.util.AppPreferencesStore
import com.example.util.SavedAccountSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PersistentLoginTest {

    @Test
    fun `session restores automatically and remains identical on unchanged device without prompt`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = AppPreferencesStore(context)
        prefs.clearAllRememberedAccounts()

        // First startup on device: automatically provisions device account without forcing login
        val user1 = restoreActiveLocalSessionIfPresent(context)
        assertNotNull("User must not be null on unchanged device", user1)
        assertTrue("User UID should not be blank", user1.uid.isNotBlank())
        assertTrue("Session must be marked active", prefs.isSessionActive)
        assertTrue("Welcome must be marked seen", prefs.hasSeenWelcome)

        // Clear in-memory session to simulate closing and reopening the app
        LocalAuthSession.setLocalUser(null)

        // Second startup (app reopened on same device): must restore identical user
        val user2 = restoreActiveLocalSessionIfPresent(context)
        assertNotNull("User must be restored on reopen", user2)
        assertEquals("User UID must match across app reopens on unchanged device", user1.uid, user2.uid)
    }

    @Test
    fun `signing in with phone persists across simulated app restarts`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = AppPreferencesStore(context)

        val phoneUser = LocalAuthSession.signInWithPhone("+256701234567", "Kasumba")
        prefs.upsertSavedAccount(
            SavedAccountSummary(
                uid = phoneUser.uid,
                username = "Kasumba",
                phoneNumber = "+256701234567",
                lastActiveMs = System.currentTimeMillis()
            )
        )
        prefs.isSessionActive = true
        prefs.hasSeenWelcome = true

        // Simulate closing app
        LocalAuthSession.setLocalUser(null)

        // App reopened
        val restored = restoreActiveLocalSessionIfPresent(context)
        assertNotNull(restored)
        assertEquals(phoneUser.uid, restored.uid)
        assertEquals("+256701234567", restored.phoneNumber)
    }

    @Test
    fun `two hour daily offline pass tracks correctly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = AppPreferencesStore(context)

        val initial = prefs.getOfflineChatSecondsToday()
        assertTrue(initial in 0..7200)

        prefs.addOfflineChatSeconds(60)
        assertEquals(initial + 60, prefs.getOfflineChatSecondsToday())
        assertTrue(prefs.hasOfflinePassTimeRemaining())
    }

    @Test
    fun `voice note manager supports pause resume and generates valid audio on send`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val voiceManager = com.example.ui.VoiceNoteManager(context)

        assertTrue(voiceManager.startRecording())
        voiceManager.pauseRecording()
        assertTrue(voiceManager.isPaused())
        voiceManager.resumeRecording()
        org.junit.Assert.assertFalse(voiceManager.isPaused())

        val audioData = voiceManager.stopRecording(cancel = false, durationSec = 4)
        assertNotNull("Recorded audio data must never be null on send", audioData)
        assertTrue("Must be a valid audio data URI", audioData!!.startsWith("data:audio/"))
    }
}
