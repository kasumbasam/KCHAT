package com.example.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Base64
import com.example.data.ChatGroup
import com.example.data.ChatGroupDto
import com.example.data.ContactEntry
import com.example.data.ContactEntryDto
import com.example.data.GroupMessage
import com.example.data.GroupMessageDto
import com.example.data.PrivateChat
import com.example.data.PrivateChatDto
import com.example.data.PrivateMessage
import com.example.data.PrivateMessageDto
import com.example.data.toDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.nio.charset.StandardCharsets
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

@Serializable
data class KchatChatBackupBundle(
    val version: Int = 1,
    val createdAtMs: Long = System.currentTimeMillis(),
    val ownerUid: String = "",
    val ownerName: String = "",
    val includeVideos: Boolean = true,
    val contacts: List<ContactEntryDto> = emptyList(),
    val privateChats: List<PrivateChatDto> = emptyList(),
    val privateMessages: Map<String, List<PrivateMessageDto>> = emptyMap(),
    val groups: List<ChatGroupDto> = emptyList(),
    val groupMessages: Map<String, List<GroupMessageDto>> = emptyMap(),
    val keepChatsArchived: Boolean = true,
    val defaultChatTheme: String = "default",
    val defaultChatWallpaper: String = "",
    val chatFontSize: String = "medium"
)

object ChatBackupCrypto {
    const val E2EE_PREFIX = "KCHAT_E2EE_V1:"
    private const val SALT_LEN = 16
    private const val IV_LEN = 12
    private const val PBKDF2_ITERATIONS = 40_000
    private val secureRandom = SecureRandom()

    fun isEncrypted(raw: String): Boolean = raw.trimStart().startsWith(E2EE_PREFIX)

    fun encrypt(plainText: String, passphrase: String): String {
        require(passphrase.isNotEmpty()) { "Passphrase cannot be empty" }
        val salt = ByteArray(SALT_LEN).also { secureRandom.nextBytes(it) }
        val iv = ByteArray(IV_LEN).also { secureRandom.nextBytes(it) }
        val key = deriveAesKey(passphrase, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
        val encrypted = cipher.doFinal(plainText.toByteArray(StandardCharsets.UTF_8))
        val combined = ByteArray(SALT_LEN + IV_LEN + encrypted.size)
        System.arraycopy(salt, 0, combined, 0, SALT_LEN)
        System.arraycopy(iv, 0, combined, SALT_LEN, IV_LEN)
        System.arraycopy(encrypted, 0, combined, SALT_LEN + IV_LEN, encrypted.size)
        return E2EE_PREFIX + Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    fun decrypt(payload: String, passphrase: String): String {
        val trimmed = payload.trim()
        require(trimmed.startsWith(E2EE_PREFIX)) { "Invalid encrypted backup header" }
        require(passphrase.isNotEmpty()) { "Passphrase required to unlock backup" }
        val encoded = trimmed.removePrefix(E2EE_PREFIX)
        val combined = Base64.decode(encoded, Base64.DEFAULT)
        require(combined.size > SALT_LEN + IV_LEN) { "Corrupted encrypted backup payload" }
        val salt = combined.copyOfRange(0, SALT_LEN)
        val iv = combined.copyOfRange(SALT_LEN, SALT_LEN + IV_LEN)
        val ciphertext = combined.copyOfRange(SALT_LEN + IV_LEN, combined.size)
        val key = deriveAesKey(passphrase, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
        val decrypted = try {
            cipher.doFinal(ciphertext)
        } catch (_: Exception) {
            throw IllegalArgumentException("Incorrect encryption key or passphrase")
        }
        return String(decrypted, StandardCharsets.UTF_8)
    }

    private fun deriveAesKey(passphrase: String, salt: ByteArray): SecretKeySpec {
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, PBKDF2_ITERATIONS, 256)
        val bytes = factory.generateSecret(spec).encoded
        return SecretKeySpec(bytes, "AES")
    }
}

object ChatBackupManager {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    fun buildBundle(
        ownerUid: String,
        ownerName: String,
        contacts: List<ContactEntry>,
        privateChats: List<PrivateChat>,
        privateMessagesByChat: Map<String, List<PrivateMessage>>,
        groups: List<ChatGroup>,
        groupMessagesByGroup: Map<String, List<GroupMessage>>,
        includeVideos: Boolean,
        keepChatsArchived: Boolean,
        defaultChatTheme: String,
        defaultChatWallpaper: String,
        chatFontSize: String
    ): KchatChatBackupBundle {
        val filteredPrivate = privateMessagesByChat.mapValues { (_, list) ->
            list.map { msg ->
                val isVid = msg.messageType == "video" || msg.mediaData?.startsWith("data:video/") == true
                if (!includeVideos && isVid) msg.copy(mediaData = null).toDto() else msg.toDto()
            }
        }
        val filteredGroup = groupMessagesByGroup.mapValues { (_, list) ->
            list.map { msg ->
                val isVid = msg.messageType == "video" || msg.mediaData?.startsWith("data:video/") == true
                if (!includeVideos && isVid) msg.copy(mediaData = null).toDto() else msg.toDto()
            }
        }
        return KchatChatBackupBundle(
            createdAtMs = System.currentTimeMillis(),
            ownerUid = ownerUid,
            ownerName = ownerName,
            includeVideos = includeVideos,
            contacts = contacts.map { it.toDto() },
            privateChats = privateChats.map { it.toDto() },
            privateMessages = filteredPrivate,
            groups = groups.map { it.toDto() },
            groupMessages = filteredGroup,
            keepChatsArchived = keepChatsArchived,
            defaultChatTheme = defaultChatTheme,
            defaultChatWallpaper = defaultChatWallpaper,
            chatFontSize = chatFontSize
        )
    }

    fun encodeBackup(bundle: KchatChatBackupBundle, passphrase: String?): String {
        val raw = json.encodeToString(bundle)
        return if (!passphrase.isNullOrEmpty()) {
            ChatBackupCrypto.encrypt(raw, passphrase)
        } else {
            raw
        }
    }

    fun decodeBackup(rawPayload: String, passphrase: String?): KchatChatBackupBundle {
        val plainJson = if (ChatBackupCrypto.isEncrypted(rawPayload)) {
            ChatBackupCrypto.decrypt(rawPayload, passphrase.orEmpty())
        } else {
            rawPayload.trim()
        }
        return json.decodeFromString(plainJson)
    }

    fun formatSinglePrivateChatTranscript(
        chatTitle: String,
        messages: List<PrivateMessage>
    ): String = buildString {
        val dateFmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        appendLine("KCHAT Chat Export — $chatTitle")
        appendLine("Exported on ${dateFmt.format(Date())}")
        appendLine("Total messages: ${messages.size}")
        appendLine("----------------------------------------")
        messages.forEach { m ->
            val ts = m.createdAt?.toDate()?.let { dateFmt.format(it) } ?: ""
            val body = when {
                m.revoked -> "[Message deleted]"
                m.messageType == "image" -> "[Photo] ${m.text}".trim()
                m.messageType == "voice" -> "[Voice message]"
                m.messageType == "document" -> "[File: ${m.mediaName ?: "attachment"}] ${m.text}".trim()
                else -> m.text
            }
            appendLine("[$ts] ${m.senderName}: $body")
        }
    }

    fun formatGroupTranscript(
        groupName: String,
        messages: List<GroupMessage>
    ): String = buildString {
        val dateFmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        appendLine("KCHAT Group Export — $groupName")
        appendLine("Exported on ${dateFmt.format(Date())}")
        appendLine("Total messages: ${messages.size}")
        appendLine("----------------------------------------")
        messages.forEach { m ->
            val ts = m.createdAt?.toDate()?.let { dateFmt.format(it) } ?: ""
            val body = when {
                m.revoked -> "[Message deleted]"
                m.messageType == "image" -> "[Photo] ${m.text}".trim()
                m.messageType == "voice" -> "[Voice message]"
                m.messageType == "document" -> "[File: ${m.mediaName ?: "attachment"}] ${m.text}".trim()
                else -> m.text
            }
            appendLine("[$ts] ${m.senderName}: $body")
        }
    }
}

sealed interface WifiTransferStatus {
    data object Idle : WifiTransferStatus
    data class Hosting(
        val hostIp: String,
        val port: Int,
        val pin: String,
        val wifiActive: Boolean
    ) : WifiTransferStatus
    data class Receiving(val hostIp: String, val port: Int) : WifiTransferStatus
    data class Completed(val message: String) : WifiTransferStatus
    data class Error(val message: String) : WifiTransferStatus
}

class WifiTransferServerHandle(
    private val serverSocket: ServerSocket
) {
    val port: Int get() = serverSocket.localPort
    fun close() {
        runCatching { serverSocket.close() }
    }
}

object LocalWifiChatTransferManager {
    private val secureRandom = SecureRandom()

    fun generateSixDigitPin(): String = (100_000 + secureRandom.nextInt(900_000)).toString()

    fun isWifiConnected(context: Context): Boolean {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
            val net = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(net) ?: return false
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
        } catch (_: Exception) {
            false
        }
    }

    fun discoverLocalWifiIpv4(): String {
        return try {
            val interfaces = NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
            val candidates = mutableListOf<Pair<Int, String>>()
            for (iface in interfaces) {
                if (!iface.isUp || iface.isLoopback) continue
                val namePriority = when {
                    iface.name.startsWith("wlan", ignoreCase = true) -> 0
                    iface.name.startsWith("eth", ignoreCase = true) -> 1
                    else -> 2
                }
                for (addr in iface.inetAddresses.toList()) {
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        val ip = addr.hostAddress ?: continue
                        val prio = if (addr.isSiteLocalAddress) namePriority else namePriority + 10
                        candidates.add(prio to ip)
                    }
                }
            }
            candidates.minByOrNull { it.first }?.second ?: "127.0.0.1"
        } catch (_: Exception) {
            "127.0.0.1"
        }
    }

    fun startSendServer(
        hostIp: String,
        pin: String,
        wifiActive: Boolean,
        bundle: KchatChatBackupBundle,
        onStatus: (WifiTransferStatus) -> Unit
    ): WifiTransferServerHandle {
        val server = ServerSocket(0).apply {
            reuseAddress = true
        }
        onStatus(
            WifiTransferStatus.Hosting(
                hostIp = hostIp,
                port = server.localPort,
                pin = pin,
                wifiActive = wifiActive
            )
        )
        val encryptedPayload = ChatBackupManager.encodeBackup(bundle, passphrase = pin)
        Thread {
            try {
                while (!server.isClosed) {
                    val client = server.accept()
                    client.use { sock ->
                        sock.soTimeout = 10_000
                        val writer = OutputStreamWriter(sock.getOutputStream(), StandardCharsets.UTF_8)
                        writer.write(encryptedPayload)
                        writer.write("\n")
                        writer.flush()
                        val reader = BufferedReader(InputStreamReader(sock.getInputStream(), StandardCharsets.UTF_8))
                        val ack = reader.readLine()
                        if (ack == "KCHAT_TRANSFER_OK") {
                            onStatus(WifiTransferStatus.Completed("Chats transferred cleanly to new phone over local Wi-Fi"))
                            runCatching { server.close() }
                        } else if (ack?.startsWith("ERR:") == true) {
                            onStatus(WifiTransferStatus.Error("Receiver rejected PIN: ${ack.removePrefix("ERR:")}"))
                        }
                    }
                }
            } catch (e: Exception) {
                if (!server.isClosed) {
                    onStatus(WifiTransferStatus.Error(e.localizedMessage ?: "Wi-Fi transfer stopped"))
                }
            }
        }.apply {
            isDaemon = true
            start()
        }
        return WifiTransferServerHandle(server)
    }

    suspend fun receiveFromHost(
        hostIp: String,
        port: Int,
        pin: String
    ): Result<KchatChatBackupBundle> = withContext(Dispatchers.IO) {
        runCatching {
            require(hostIp.isNotBlank()) { "Enter sender Wi-Fi IP address" }
            require(port in 1..65535) { "Enter valid transfer port" }
            require(pin.trim().length == 6) { "Enter the 6-digit pairing PIN" }

            Socket().use { socket ->
                socket.connect(InetSocketAddress(hostIp.trim(), port), 6_000)
                socket.soTimeout = 10_000
                val reader = BufferedReader(InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))
                val writer = OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8)
                val line = reader.readLine() ?: error("No transfer payload received from sender")
                val bundle = try {
                    ChatBackupManager.decodeBackup(line, passphrase = pin.trim())
                } catch (e: Exception) {
                    runCatching {
                        writer.write("ERR:Invalid PIN\n")
                        writer.flush()
                    }
                    throw e
                }
                writer.write("KCHAT_TRANSFER_OK\n")
                writer.flush()
                bundle
            }
        }
    }
}
