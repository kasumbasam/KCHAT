package com.example

import com.example.data.ChatGroup
import com.example.data.ContactEntry
import com.example.data.GroupMessage
import com.example.data.LocalKchatStore
import com.example.data.PrivateChat
import com.example.data.PrivateMessage
import com.example.data.PublicProfile
import com.example.ui.theme.ChatFontSize
import com.example.ui.theme.KchatThemeMode
import com.example.util.ChatBackupCrypto
import com.example.util.ChatBackupManager
import com.example.util.LocalWifiChatTransferManager
import com.example.util.WifiTransferStatus
import com.google.firebase.Timestamp
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.util.Date

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ChatBackupAndSettingsTest {

    @Test
    fun `aes gcm backup crypto encrypts decrypts and rejects wrong passphrase`() {
        val secret = "kchat_hello_backup_payload_123"
        val encrypted = ChatBackupCrypto.encrypt(secret, "myStrongKey9")

        assertTrue(ChatBackupCrypto.isEncrypted(encrypted))
        assertFalse(encrypted.contains(secret))

        val decrypted = ChatBackupCrypto.decrypt(encrypted, "myStrongKey9")
        assertEquals(secret, decrypted)

        var threw = false
        try {
            ChatBackupCrypto.decrypt(encrypted, "wrongPass")
        } catch (_: IllegalArgumentException) {
            threw = true
        }
        assertTrue(threw)
    }

    @Test
    fun `backup manager strips videos when excluded preserves when included and formats transcript`() {
        val ts = Timestamp(Date(1_765_880_000_000L))
        val msgs = listOf(
            PrivateMessage(
                id = "m1",
                participantUids = listOf("u1", "u2"),
                senderId = "u1",
                senderName = "Alice",
                text = "Check this clip",
                messageType = "video",
                mediaData = "data:video/mp4;base64,AAAA",
                createdAt = ts
            ),
            PrivateMessage(
                id = "m2",
                participantUids = listOf("u1", "u2"),
                senderId = "u2",
                senderName = "Bob",
                text = "Awesome!",
                messageType = "text",
                createdAt = ts
            )
        )
        val chat = PrivateChat(
            id = "u1_u2",
            participantUids = listOf("u1", "u2"),
            participantNames = listOf("Alice", "Bob"),
            lastMessageText = "Awesome!"
        )

        val excludedBundle = ChatBackupManager.buildBundle(
            ownerUid = "u1",
            ownerName = "Alice",
            contacts = emptyList(),
            privateChats = listOf(chat),
            privateMessagesByChat = mapOf("u1_u2" to msgs),
            groups = emptyList(),
            groupMessagesByGroup = emptyMap(),
            includeVideos = false,
            keepChatsArchived = true,
            defaultChatTheme = "ocean",
            defaultChatWallpaper = "aurora",
            chatFontSize = "large"
        )
        val decodedExcluded = ChatBackupManager.decodeBackup(
            ChatBackupManager.encodeBackup(excludedBundle, passphrase = "pin999"),
            passphrase = "pin999"
        )
        val excludedMsgs = decodedExcluded.privateMessages["u1_u2"].orEmpty()
        assertEquals(2, excludedMsgs.size)
        assertNull(excludedMsgs[0].mediaData)
        assertEquals("ocean", decodedExcluded.defaultChatTheme)
        assertEquals("large", decodedExcluded.chatFontSize)

        val includedBundle = ChatBackupManager.buildBundle(
            ownerUid = "u1",
            ownerName = "Alice",
            contacts = emptyList(),
            privateChats = listOf(chat),
            privateMessagesByChat = mapOf("u1_u2" to msgs),
            groups = emptyList(),
            groupMessagesByGroup = emptyMap(),
            includeVideos = true,
            keepChatsArchived = true,
            defaultChatTheme = "default",
            defaultChatWallpaper = "",
            chatFontSize = "medium"
        )
        assertEquals("data:video/mp4;base64,AAAA", includedBundle.privateMessages["u1_u2"]?.first()?.mediaData)

        val transcript = ChatBackupManager.formatSinglePrivateChatTranscript("Bob", msgs)
        assertTrue(transcript.contains("KCHAT Chat Export"))
        assertTrue(transcript.contains("Alice: Check this clip"))
        assertTrue(transcript.contains("Bob: Awesome!"))
    }

    @Test
    fun `wifi transfer server and client transfer bundle over loopback socket with pin verification`() = runBlocking {
        val bundle = ChatBackupManager.buildBundle(
            ownerUid = "sender_1",
            ownerName = "Sender",
            contacts = listOf(ContactEntry(id = "peer_1", ownerId = "sender_1", contactUid = "peer_1", contactUsername = "Peer")),
            privateChats = listOf(PrivateChat(id = "peer_1_sender_1", participantUids = listOf("peer_1", "sender_1"), lastMessageText = "Hi")),
            privateMessagesByChat = mapOf(
                "peer_1_sender_1" to listOf(
                    PrivateMessage(id = "pm_1", participantUids = listOf("peer_1", "sender_1"), senderId = "sender_1", senderName = "Sender", text = "Moved via Wi-Fi")
                )
            ),
            groups = listOf(ChatGroup(id = "grp_1", name = "Family", memberUids = listOf("sender_1", "peer_1"))),
            groupMessagesByGroup = mapOf(
                "grp_1" to listOf(GroupMessage(id = "gm_1", memberUids = listOf("sender_1", "peer_1"), senderId = "sender_1", senderName = "Sender", text = "Hello group"))
            ),
            includeVideos = true,
            keepChatsArchived = true,
            defaultChatTheme = "mint",
            defaultChatWallpaper = "ocean",
            chatFontSize = "large"
        )

        val pin = "482910"
        var lastStatus: WifiTransferStatus = WifiTransferStatus.Idle
        val handle = LocalWifiChatTransferManager.startSendServer(
            hostIp = "127.0.0.1",
            pin = pin,
            wifiActive = true,
            bundle = bundle,
            onStatus = { lastStatus = it }
        )
        try {
            assertTrue(lastStatus is WifiTransferStatus.Hosting)
            val wrongRes = LocalWifiChatTransferManager.receiveFromHost("127.0.0.1", handle.port, "000000")
            assertTrue(wrongRes.isFailure)

            val okRes = LocalWifiChatTransferManager.receiveFromHost("127.0.0.1", handle.port, pin)
            assertTrue(okRes.isSuccess)
            val received = okRes.getOrNull()
            assertNotNull(received)
            assertEquals("mint", received!!.defaultChatTheme)
            assertEquals(1, received.privateChats.size)
            assertEquals("Moved via Wi-Fi", received.privateMessages["peer_1_sender_1"]?.first()?.text)
            assertEquals(1, received.groups.size)
        } finally {
            handle.close()
        }
    }

    @Test
    fun `theme mode font size enums and local store history actions work cleanly`() {
        assertEquals(KchatThemeMode.SYSTEM, KchatThemeMode.fromKey("system"))
        assertEquals(KchatThemeMode.LIGHT, KchatThemeMode.fromKey("light"))
        assertEquals(KchatThemeMode.DARK, KchatThemeMode.fromKey("unknown"))

        assertEquals(ChatFontSize.SMALL, ChatFontSize.fromKey("small"))
        assertEquals(ChatFontSize.MEDIUM, ChatFontSize.fromKey("medium"))
        assertEquals(ChatFontSize.LARGE, ChatFontSize.fromKey("large"))
        assertTrue(ChatFontSize.LARGE.messageSp > ChatFontSize.MEDIUM.messageSp)
        assertTrue(ChatFontSize.MEDIUM.messageSp > ChatFontSize.SMALL.messageSp)

        val ctx = RuntimeEnvironment.getApplication()
        LocalKchatStore.init(ctx)
        val uid = "test_user_${System.currentTimeMillis()}"
        val peer = PublicProfile(userId = "peer_xyz", username = "Peer XYZ")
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

        LocalKchatStore.archiveAllPrivateChats(uid, listOf(peer))
        assertTrue(LocalKchatStore.snapshotContacts(uid).all { it.hidden })

        LocalKchatStore.clearAllPrivateChatsForMe(uid)
        assertTrue(LocalKchatStore.snapshotAllPrivateMessages(uid).isEmpty())

        LocalKchatStore.deleteAllChatsForUser(uid)
        assertTrue(LocalKchatStore.snapshotPrivateChats(uid).isEmpty())
    }
}
