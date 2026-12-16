package com.example

import com.example.data.ChatGroup
import com.example.data.ContactEntry
import com.example.data.GroupMessage
import com.example.data.KchatRepository
import com.example.data.LocalKchatStore
import com.example.data.PrivateChat
import com.example.data.PrivateMessage
import com.example.data.PublicProfile
import com.example.util.AppPreferencesStore
import com.example.util.NotificationAudioAndVibeHelper
import com.example.util.StorageAndNetworkUsageManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NotificationsAndStorageSettingsTest {

    @Test
    fun `notification preferences store and reset to defaults correctly`() {
        val ctx = RuntimeEnvironment.getApplication()
        val prefs = AppPreferencesStore(ctx)

        // Verify default values
        assertTrue(prefs.conversationTonesEnabled)
        assertTrue(prefs.remindersEnabled)
        assertEquals("default", prefs.messageNotificationTone)
        assertEquals("default", prefs.messageVibration)
        assertEquals("no_popup", prefs.messagePopup)
        assertEquals("white", prefs.messageLightColor)
        assertTrue(prefs.messageHighPriority)
        assertTrue(prefs.messageReactionNotifications)
        assertEquals("default", prefs.groupNotificationTone)
        assertEquals("default", prefs.callRingtone)
        assertTrue(prefs.statusNotificationsEnabled)

        // Mutate
        prefs.conversationTonesEnabled = false
        prefs.remindersEnabled = false
        prefs.messageNotificationTone = "chime"
        prefs.messageVibration = "long"
        prefs.messageLightColor = "cyan"
        prefs.callRingtone = "melody"
        prefs.statusNotificationsEnabled = false

        assertFalse(prefs.conversationTonesEnabled)
        assertFalse(prefs.remindersEnabled)
        assertEquals("chime", prefs.messageNotificationTone)
        assertEquals("long", prefs.messageVibration)
        assertEquals("cyan", prefs.messageLightColor)
        assertEquals("melody", prefs.callRingtone)
        assertFalse(prefs.statusNotificationsEnabled)

        // Reset
        prefs.resetNotificationPreferences()
        assertTrue(prefs.conversationTonesEnabled)
        assertTrue(prefs.remindersEnabled)
        assertEquals("default", prefs.messageNotificationTone)
        assertEquals("default", prefs.messageVibration)
        assertEquals("white", prefs.messageLightColor)
        assertEquals("default", prefs.callRingtone)
        assertTrue(prefs.statusNotificationsEnabled)
    }

    @Test
    fun `notification tone labels and options are fully defined`() {
        assertEquals("KCHAT Classic", NotificationAudioAndVibeHelper.getNotificationToneLabel("default"))
        assertEquals("Cyber Chime", NotificationAudioAndVibeHelper.getNotificationToneLabel("chime"))
        assertEquals("Cosmic Pulse", NotificationAudioAndVibeHelper.getNotificationToneLabel("cosmic"))
        assertEquals("Soft Pop", NotificationAudioAndVibeHelper.getNotificationToneLabel("pop"))

        assertEquals("KCHAT Ring", NotificationAudioAndVibeHelper.getCallRingtoneLabel("default"))
        assertEquals("Warm Arpeggio", NotificationAudioAndVibeHelper.getCallRingtoneLabel("melody"))
        assertEquals("Neon Synth Pulse", NotificationAudioAndVibeHelper.getCallRingtoneLabel("synth"))

        assertEquals("Short", NotificationAudioAndVibeHelper.getVibrationLabel("short"))
        assertEquals("Long", NotificationAudioAndVibeHelper.getVibrationLabel("long"))
        assertEquals("Off", NotificationAudioAndVibeHelper.getVibrationLabel("off"))

        assertEquals("White", NotificationAudioAndVibeHelper.getLightColorItem("white").label)
        assertEquals("Cyan", NotificationAudioAndVibeHelper.getLightColorItem("cyan").label)
    }

    @Test
    fun `storage calculation and format bytes work cleanly`() {
        assertEquals("0 B", StorageAndNetworkUsageManager.formatBytes(0L))
        assertEquals("512 B", StorageAndNetworkUsageManager.formatBytes(512L))
        assertEquals("840 KB", StorageAndNetworkUsageManager.formatBytes(840L * 1024L))
        assertEquals("15.2 MB", StorageAndNetworkUsageManager.formatBytes(15_938_355L))
        assertEquals("2.4 GB", StorageAndNetworkUsageManager.formatBytes(2_576_980_377L))

        val ctx = RuntimeEnvironment.getApplication()
        val uid = "user_test_storage"

        val privateChats = listOf(
            PrivateChat(id = "chat_1", participantUids = listOf(uid, "peer_1"), participantNames = listOf("You", "Alice"))
        )
        val privateMsgs = mapOf(
            "chat_1" to listOf(
                PrivateMessage(id = "m1", participantUids = listOf(uid, "peer_1"), senderId = "peer_1", text = "Hi"),
                PrivateMessage(id = "m2", participantUids = listOf(uid, "peer_1"), senderId = "peer_1", messageType = "photo", mediaData = "fake_base64_data_for_photo", text = ""),
                PrivateMessage(id = "m3", participantUids = listOf(uid, "peer_1"), senderId = "peer_1", messageType = "video", mediaData = "fake_video_data_longer_stream_bytes", text = "")
            )
        )
        val groups = listOf(
            ChatGroup(id = "grp_1", name = "Test Group", memberUids = listOf(uid, "peer_1"))
        )
        val groupMsgs = mapOf(
            "grp_1" to listOf(
                GroupMessage(id = "gm1", memberUids = listOf(uid, "peer_1"), senderId = "peer_1", text = "Welcome", messageType = "text")
            )
        )

        val (overview, rows) = StorageAndNetworkUsageManager.computeStorage(
            context = ctx,
            privateMessages = privateMsgs,
            groupMessages = groupMsgs,
            privateChats = privateChats,
            groups = groups,
            contacts = listOf(ContactEntry(id = "peer_1", ownerId = uid, contactUid = "peer_1", contactUsername = "Alice")),
            myUid = uid
        )

        assertTrue(overview.kchatBytes > 0L)
        assertTrue(overview.freeBytes > 0L)
        assertEquals(2, rows.size)

        val aliceRow = rows.firstOrNull { it.chatId == "chat_1" }
        assertNotNull(aliceRow)
        assertEquals("Alice", aliceRow!!.title)
        assertEquals(1, aliceRow.photosCount)
        assertEquals(1, aliceRow.videosCount)
        assertTrue(aliceRow.photosBytes > 0L)
        assertTrue(aliceRow.videosBytes > 0L)
    }

    @Test
    fun `network usage statistics add and reset functions accurately`() {
        val ctx = RuntimeEnvironment.getApplication()
        val prefs = AppPreferencesStore(ctx)
        prefs.resetNetworkStatistics()

        assertEquals(0L, prefs.getNetworkBytes("calls_sent"))
        assertEquals(0L, prefs.getNetworkBytes("media_sent"))
        assertEquals(0L, prefs.getNetworkCount("msgs_sent_count"))

        prefs.addNetworkBytes("calls_sent", 4096L)
        prefs.addNetworkBytes("media_sent", 102400L)
        prefs.addNetworkCount("msgs_sent_count", 5L)

        assertEquals(4096L, prefs.getNetworkBytes("calls_sent"))
        assertEquals(102400L, prefs.getNetworkBytes("media_sent"))
        assertEquals(5L, prefs.getNetworkCount("msgs_sent_count"))

        val record = StorageAndNetworkUsageManager.getNetworkUsage(prefs)
        assertEquals(4096L, record.callsOutgoingBytes)
        assertEquals(102400L, record.mediaSentBytes)
        assertEquals(5L, record.messagesSentCount)

        prefs.resetNetworkStatistics()
        assertEquals(0L, prefs.getNetworkBytes("calls_sent"))
        assertEquals(0L, prefs.getNetworkBytes("media_sent"))
        assertEquals(0L, prefs.getNetworkCount("msgs_sent_count"))
    }

    @Test
    fun `local store delete media items and clear chat categories clean up data`() {
        val ctx = RuntimeEnvironment.getApplication()
        LocalKchatStore.init(ctx)

        val uid = "user_${System.currentTimeMillis()}"
        val peer = PublicProfile(userId = "peer_media", username = "Media Peer")
        LocalKchatStore.addOrUpdateContact(
            ownerUid = uid,
            targetProfile = peer,
            pinned = false,
            hidden = false,
            muted = false,
            favorite = false,
            blocked = false,
            listTag = null,
            theme = null,
            wallpaper = null,
            customWallpaperData = null,
            disappearingSeconds = null
        )

        val chatId = KchatRepository.deterministicChatId(uid, "peer_media")
        LocalKchatStore.sendPrivateMessage(
            senderUid = uid,
            senderName = "Me",
            recipientUid = "peer_media",
            recipientName = "Media Peer",
            text = "Photo caption",
            messageType = "photo",
            mediaData = "base64imagecontent",
            mediaName = "pic.jpg",
            replyTo = null,
            disappearingSeconds = 0L
        )
        LocalKchatStore.sendPrivateMessage(
            senderUid = uid,
            senderName = "Me",
            recipientUid = "peer_media",
            recipientName = "Media Peer",
            text = "Video message",
            messageType = "video",
            mediaData = "base64videocontent",
            mediaName = "vid.mp4",
            replyTo = null,
            disappearingSeconds = 0L
        )

        val before = LocalKchatStore.snapshotAllPrivateMessages(uid)[chatId].orEmpty()
        assertEquals(2, before.size)
        assertTrue(before.any { it.messageType == "photo" && it.mediaData != null })
        assertTrue(before.any { it.messageType == "video" && it.mediaData != null })

        // Clear only videos
        LocalKchatStore.clearChatMediaCategories(
            chatId = chatId,
            isGroup = false,
            uid = uid,
            clearPhotos = false,
            clearVideos = true,
            clearAudio = false,
            clearDocs = false,
            clearText = false
        )

        val afterVideos = LocalKchatStore.snapshotAllPrivateMessages(uid)[chatId].orEmpty()
        assertTrue(afterVideos.any { it.messageType == "photo" && it.mediaData != null })
        assertFalse(afterVideos.any { it.messageType == "video" && it.mediaData != null })

        // Delete photo item media
        val photoMsg = afterVideos.first { it.messageType == "photo" }
        LocalKchatStore.deleteMediaItems(setOf(photoMsg.id), uid)

        val afterDelete = LocalKchatStore.snapshotAllPrivateMessages(uid)[chatId].orEmpty()
        val cleanedPhoto = afterDelete.first { it.id == photoMsg.id }
        assertEquals(null, cleanedPhoto.mediaData)
    }
}
