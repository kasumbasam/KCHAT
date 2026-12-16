package com.example.data

import android.content.Context
import android.util.Log
import com.google.firebase.Timestamp
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.concurrent.Executors

@Serializable
data class TimestampDto(
    val seconds: Long = 0L,
    val nanoseconds: Int = 0
)

private fun Timestamp?.toDto(): TimestampDto? = this?.let { TimestampDto(it.seconds, it.nanoseconds) }
private fun TimestampDto?.toTimestamp(): Timestamp? = this?.let { Timestamp(it.seconds, it.nanoseconds) }

@Serializable
data class UserAccountDto(
    val id: String = "",
    val userId: String = "",
    val username: String = "",
    val about: String = "Current mood · Available",
    val phoneNumber: String = "",
    val theme: String = "dark",
    val font: String = "sans",
    val dndMode: Boolean = false,
    val storyExpiryHours: Long = 24L,
    val privacyLastSeen: String = "everyone",
    val privacyOnline: String = "everyone",
    val privacyPhoto: String = "everyone",
    val privacyAbout: String = "everyone",
    val readReceipts: Boolean = true,
    val deliveryReceipts: Boolean = true,
    val antiRevoke: Boolean = false,
    val defaultDisappearingSeconds: Long = 0L,
    val customLists: List<String> = emptyList(),
    val recoveryCodeHint: String = "",
    val lastBackupText: String = "Not backed up yet",
    val linkedDevices: List<String> = listOf("KCHAT Android • Active Now"),
    val language: String = "en",
    val appIcon: String = "default",
    val inAppBrowserEnabled: Boolean = true,
    val whoCanSendMessages: String = "everyone",
    val whoCanViewProfile: String = "everyone",
    val whoCanAddToGroups: String = "everyone",
    val whoCanInvite: String = "everyone",
    val voiceChangerPreset: String = "normal",
    val msgArrivedSoundEnabled: Boolean = true,
    val msgArrivedSoundStyle: String = "crystal",
    val audiousArrivalSoundEnabled: Boolean = true,
    val audiousArrivalSoundStyle: String = "aura",
    val automationEnabled: Boolean = false,
    val automationScope: String = "all_private",
    val automationTargetIds: List<String> = emptyList(),
    val automationPersona: String = "Reply politely and concisely on my behalf.",
    val createdAt: TimestampDto? = null,
    val updatedAt: TimestampDto? = null
)

@Serializable
data class PublicProfileDto(
    val id: String = "",
    val userId: String = "",
    val username: String = "",
    val usernameLower: String = "",
    val about: String = "Current mood · Available",
    val photoData: String? = null,
    val onlineStatus: Boolean = true,
    val lastSeenLabel: String = "Online",
    val whoCanSendMessages: String = "everyone",
    val whoCanViewProfile: String = "everyone",
    val whoCanAddToGroups: String = "everyone",
    val whoCanInvite: String = "everyone",
    val readReceipts: Boolean = true,
    val createdAt: TimestampDto? = null,
    val updatedAt: TimestampDto? = null
)

@Serializable
data class ContactEntryDto(
    val id: String = "",
    val ownerId: String = "",
    val contactUid: String = "",
    val contactUsername: String = "",
    val contactAbout: String = "",
    val contactPhotoData: String? = null,
    val pinned: Boolean = false,
    val hidden: Boolean = false,
    val muted: Boolean = false,
    val favorite: Boolean = false,
    val blocked: Boolean = false,
    val listTag: String = "",
    val theme: String = "default",
    val wallpaper: String = "",
    val customWallpaperData: String? = null,
    val disappearingSeconds: Long = 0L,
    val createdAt: TimestampDto? = null,
    val updatedAt: TimestampDto? = null
)

@Serializable
data class PrivateChatDto(
    val id: String = "",
    val participantUids: List<String> = emptyList(),
    val participantNames: List<String> = emptyList(),
    val lastMessageText: String = "",
    val lastMessageType: String? = null,
    val lastMessageSenderId: String = "",
    val lastMessageSenderName: String = "",
    val lastMessageStatus: String = "sent",
    val pinnedMessageId: String? = null,
    val pinnedMessageText: String? = null,
    val disappearingSeconds: Long? = null,
    val createdAt: TimestampDto? = null,
    val updatedAt: TimestampDto? = null
)

@Serializable
data class PrivateMessageDto(
    val id: String = "",
    val participantUids: List<String> = emptyList(),
    val senderId: String = "",
    val senderName: String = "",
    val text: String = "",
    val messageType: String = "text",
    val mediaData: String? = null,
    val mediaName: String? = null,
    val replyToId: String? = null,
    val replyToText: String? = null,
    val replyToSender: String? = null,
    val status: String = "sent",
    val pinned: Boolean = false,
    val starred: Boolean = false,
    val edited: Boolean = false,
    val revoked: Boolean = false,
    val hiddenBy: List<String> = emptyList(),
    val expiresAtMillis: Long? = null,
    val createdAt: TimestampDto? = null,
    val updatedAt: TimestampDto? = null
)

@Serializable
data class ChatGroupDto(
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val creatorId: String = "",
    val memberUids: List<String> = emptyList(),
    val memberNames: List<String> = emptyList(),
    val lastMessageText: String = "",
    val lastMessageSenderName: String = "",
    val pinnedMessageText: String? = null,
    val theme: String? = null,
    val wallpaper: String? = null,
    val voiceChatActive: Boolean = false,
    val voiceChatStartedBy: String = "",
    val voiceChatParticipantUids: List<String> = emptyList(),
    val createdAt: TimestampDto? = null,
    val updatedAt: TimestampDto? = null
)

@Serializable
data class GroupMessageDto(
    val id: String = "",
    val memberUids: List<String> = emptyList(),
    val senderId: String = "",
    val senderName: String = "",
    val text: String = "",
    val messageType: String = "text",
    val mediaData: String? = null,
    val mediaName: String? = null,
    val replyToId: String? = null,
    val replyToText: String? = null,
    val replyToSender: String? = null,
    val pinned: Boolean = false,
    val starred: Boolean = false,
    val edited: Boolean = false,
    val revoked: Boolean = false,
    val createdAt: TimestampDto? = null,
    val updatedAt: TimestampDto? = null
)

@Serializable
data class CallRecordDto(
    val id: String = "",
    val callerId: String = "",
    val callerName: String = "",
    val calleeId: String = "",
    val calleeName: String = "",
    val participantUids: List<String> = emptyList(),
    val callType: String = "audio",
    val status: String = "ringing",
    val durationSeconds: Long = 0L,
    val createdAt: TimestampDto? = null,
    val updatedAt: TimestampDto? = null
)

@Serializable
data class StoryItemDto(
    val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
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
    val createdAt: TimestampDto? = null,
    val updatedAt: TimestampDto? = null
)

@Serializable
data class StoryReplyDto(
    val id: String = "",
    val storyAuthorId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val text: String = "",
    val createdAt: TimestampDto? = null
)

@Serializable
data class ChannelItemDto(
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val creatorId: String = "",
    val creatorName: String = "",
    val publicChannel: Boolean = true,
    val followerUids: List<String> = emptyList(),
    val followerCount: Long = 0L,
    val lastUpdateText: String = "",
    val createdAt: TimestampDto? = null,
    val updatedAt: TimestampDto? = null
)

@Serializable
data class AiConversationDto(
    val id: String = "",
    val ownerId: String = "",
    val title: String = "New conversation",
    val chatScope: String = "assistant",
    val createdAt: TimestampDto? = null,
    val updatedAt: TimestampDto? = null
)

@Serializable
data class AiMessageDto(
    val id: String = "",
    val ownerId: String = "",
    val role: String = "user",
    val content: String = "",
    val mediaType: String = "text",
    val mediaData: String? = null,
    val createdAt: TimestampDto? = null
)

@Serializable
data class AiMemoryDto(
    val id: String = "",
    val ownerId: String = "",
    val memory: String = "",
    val createdAt: TimestampDto? = null
)

@Serializable
data class LocalKchatSnapshot(
    val users: Map<String, UserAccountDto> = emptyMap(),
    val profiles: Map<String, PublicProfileDto> = emptyMap(),
    val contactsByOwner: Map<String, Map<String, ContactEntryDto>> = emptyMap(),
    val privateChats: Map<String, PrivateChatDto> = emptyMap(),
    val privateMessages: Map<String, List<PrivateMessageDto>> = emptyMap(),
    val groups: Map<String, ChatGroupDto> = emptyMap(),
    val groupMessages: Map<String, List<GroupMessageDto>> = emptyMap(),
    val calls: Map<String, CallRecordDto> = emptyMap(),
    val stories: Map<String, StoryItemDto> = emptyMap(),
    val storyReplies: Map<String, List<StoryReplyDto>> = emptyMap(),
    val channels: Map<String, ChannelItemDto> = emptyMap(),
    val aiConversations: Map<String, Map<String, AiConversationDto>> = emptyMap(),
    val aiMessages: Map<String, Map<String, List<AiMessageDto>>> = emptyMap(),
    val aiMemories: Map<String, List<AiMemoryDto>> = emptyMap()
)

internal object LocalKchatPersistence {
    private const val TAG = "LocalKchatPersistence"
    private const val FILE_NAME = "kchat_local_store_v1.json"
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val ioExecutor = Executors.newSingleThreadExecutor()

    fun load(context: Context): LocalKchatSnapshot? {
        val file = File(context.applicationContext.filesDir, FILE_NAME)
        if (!file.exists()) return null
        return runCatching {
            json.decodeFromString<LocalKchatSnapshot>(file.readText())
        }.onFailure { e ->
            Log.w(TAG, "Failed to read local store snapshot: ${e.message}")
        }.getOrNull()
    }

    fun saveAsync(context: Context, snapshot: LocalKchatSnapshot) {
        val appContext = context.applicationContext
        ioExecutor.execute {
            runCatching {
                val target = File(appContext.filesDir, FILE_NAME)
                val tmp = File(appContext.filesDir, "$FILE_NAME.tmp")
                tmp.writeText(json.encodeToString(snapshot))
                if (!tmp.renameTo(target)) {
                    target.writeText(tmp.readText())
                    tmp.delete()
                }
            }.onFailure { e ->
                Log.w(TAG, "Failed to persist local store snapshot: ${e.message}")
            }
        }
    }
}

internal fun UserAccount.toDto() = UserAccountDto(
    id, userId, username, about, phoneNumber, theme, font, dndMode, storyExpiryHours,
    privacyLastSeen, privacyOnline, privacyPhoto, privacyAbout, readReceipts, deliveryReceipts,
    antiRevoke, defaultDisappearingSeconds, customLists, recoveryCodeHint, lastBackupText,
    linkedDevices, language, appIcon, inAppBrowserEnabled, whoCanSendMessages, whoCanViewProfile,
    whoCanAddToGroups, whoCanInvite, voiceChangerPreset, msgArrivedSoundEnabled, msgArrivedSoundStyle,
    audiousArrivalSoundEnabled, audiousArrivalSoundStyle, automationEnabled, automationScope,
    automationTargetIds, automationPersona, createdAt.toDto(), updatedAt.toDto()
)

internal fun UserAccountDto.toModel() = UserAccount(
    id, userId, username, about, phoneNumber, theme, font, dndMode, storyExpiryHours,
    privacyLastSeen, privacyOnline, privacyPhoto, privacyAbout, readReceipts, deliveryReceipts,
    antiRevoke, defaultDisappearingSeconds, customLists, recoveryCodeHint, lastBackupText,
    linkedDevices, language, appIcon, inAppBrowserEnabled, whoCanSendMessages, whoCanViewProfile,
    whoCanAddToGroups, whoCanInvite, voiceChangerPreset, msgArrivedSoundEnabled, msgArrivedSoundStyle,
    audiousArrivalSoundEnabled, audiousArrivalSoundStyle, automationEnabled, automationScope,
    automationTargetIds, automationPersona, createdAt.toTimestamp(), updatedAt.toTimestamp()
)

internal fun PublicProfile.toDto() = PublicProfileDto(
    id, userId, username, usernameLower, about, photoData, onlineStatus, lastSeenLabel,
    whoCanSendMessages, whoCanViewProfile, whoCanAddToGroups, whoCanInvite, readReceipts,
    createdAt.toDto(), updatedAt.toDto()
)

internal fun PublicProfileDto.toModel() = PublicProfile(
    id, userId, username, usernameLower, about, photoData, onlineStatus, lastSeenLabel,
    whoCanSendMessages, whoCanViewProfile, whoCanAddToGroups, whoCanInvite, readReceipts,
    createdAt.toTimestamp(), updatedAt.toTimestamp()
)

internal fun ContactEntry.toDto() = ContactEntryDto(
    id, ownerId, contactUid, contactUsername, contactAbout, contactPhotoData,
    pinned, hidden, muted, favorite, blocked, listTag, theme, wallpaper,
    customWallpaperData, disappearingSeconds, createdAt.toDto(), updatedAt.toDto()
)

internal fun ContactEntryDto.toModel() = ContactEntry(
    id, ownerId, contactUid, contactUsername, contactAbout, contactPhotoData,
    pinned, hidden, muted, favorite, blocked, listTag, theme, wallpaper,
    customWallpaperData, disappearingSeconds, createdAt.toTimestamp(), updatedAt.toTimestamp()
)

internal fun PrivateChat.toDto() = PrivateChatDto(
    id, participantUids, participantNames, lastMessageText, lastMessageType,
    lastMessageSenderId, lastMessageSenderName, lastMessageStatus,
    pinnedMessageId, pinnedMessageText, disappearingSeconds, createdAt.toDto(), updatedAt.toDto()
)

internal fun PrivateChatDto.toModel() = PrivateChat(
    id, participantUids, participantNames, lastMessageText, lastMessageType,
    lastMessageSenderId, lastMessageSenderName, lastMessageStatus,
    pinnedMessageId, pinnedMessageText, disappearingSeconds, createdAt.toTimestamp(), updatedAt.toTimestamp()
)

internal fun PrivateMessage.toDto() = PrivateMessageDto(
    id, participantUids, senderId, senderName, text, messageType, mediaData, mediaName,
    replyToId, replyToText, replyToSender, status, pinned, starred, edited, revoked,
    hiddenBy, expiresAtMillis, createdAt.toDto(), updatedAt.toDto()
)

internal fun PrivateMessageDto.toModel() = PrivateMessage(
    id, participantUids, senderId, senderName, text, messageType, mediaData, mediaName,
    replyToId, replyToText, replyToSender, status, pinned, starred, edited, revoked,
    hiddenBy, expiresAtMillis, createdAt.toTimestamp(), updatedAt.toTimestamp()
)

internal fun ChatGroup.toDto() = ChatGroupDto(
    id, name, description, creatorId, memberUids, memberNames, lastMessageText,
    lastMessageSenderName, pinnedMessageText, theme, wallpaper, voiceChatActive,
    voiceChatStartedBy, voiceChatParticipantUids, createdAt.toDto(), updatedAt.toDto()
)

internal fun ChatGroupDto.toModel() = ChatGroup(
    id, name, description, creatorId, memberUids, memberNames, lastMessageText,
    lastMessageSenderName, pinnedMessageText, theme, wallpaper, voiceChatActive,
    voiceChatStartedBy, voiceChatParticipantUids, createdAt.toTimestamp(), updatedAt.toTimestamp()
)

internal fun GroupMessage.toDto() = GroupMessageDto(
    id, memberUids, senderId, senderName, text, messageType, mediaData, mediaName,
    replyToId, replyToText, replyToSender, pinned, starred, edited, revoked,
    createdAt.toDto(), updatedAt.toDto()
)

internal fun GroupMessageDto.toModel() = GroupMessage(
    id, memberUids, senderId, senderName, text, messageType, mediaData, mediaName,
    replyToId, replyToText, replyToSender, pinned, starred, edited, revoked,
    createdAt.toTimestamp(), updatedAt.toTimestamp()
)

internal fun CallRecord.toDto() = CallRecordDto(
    id, callerId, callerName, calleeId, calleeName, participantUids, callType, status,
    durationSeconds, createdAt.toDto(), updatedAt.toDto()
)

internal fun CallRecordDto.toModel() = CallRecord(
    id, callerId, callerName, calleeId, calleeName, participantUids, callType, status,
    durationSeconds, createdAt.toTimestamp(), updatedAt.toTimestamp()
)

internal fun StoryItem.toDto() = StoryItemDto(
    id, authorId, authorName, authorPhotoData, storyType, text, mediaData, caption,
    backgroundColor, fontStyle, textAlign, bold, italic, audience, visibleToUids,
    allowSharing, likedBy, viewedBy, viewerTimestamps, replyCount, taggedNames, expiresAtMillis,
    createdAt.toDto(), updatedAt.toDto()
)

internal fun StoryItemDto.toModel() = StoryItem(
    id, authorId, authorName, authorPhotoData, storyType, text, mediaData, caption,
    backgroundColor, fontStyle, textAlign, bold, italic, audience, visibleToUids,
    allowSharing, likedBy, viewedBy, viewerTimestamps, replyCount, taggedNames, expiresAtMillis,
    createdAt.toTimestamp(), updatedAt.toTimestamp()
)

internal fun StoryReply.toDto() = StoryReplyDto(
    id, storyAuthorId, authorId, authorName, text, createdAt.toDto()
)

internal fun StoryReplyDto.toModel() = StoryReply(
    id, storyAuthorId, authorId, authorName, text, createdAt.toTimestamp()
)

internal fun ChannelItem.toDto() = ChannelItemDto(
    id, name, description, creatorId, creatorName, publicChannel, followerUids,
    followerCount, lastUpdateText, createdAt.toDto(), updatedAt.toDto()
)

internal fun ChannelItemDto.toModel() = ChannelItem(
    id, name, description, creatorId, creatorName, publicChannel, followerUids,
    followerCount, lastUpdateText, createdAt.toTimestamp(), updatedAt.toTimestamp()
)

internal fun AiConversation.toDto() = AiConversationDto(
    id, ownerId, title, chatScope, createdAt.toDto(), updatedAt.toDto()
)

internal fun AiConversationDto.toModel() = AiConversation(
    id, ownerId, title, chatScope, createdAt.toTimestamp(), updatedAt.toTimestamp()
)

internal fun AiMessage.toDto() = AiMessageDto(
    id, ownerId, role, content, mediaType, mediaData, createdAt.toDto()
)

internal fun AiMessageDto.toModel() = AiMessage(
    id, ownerId, role, content, mediaType, mediaData, createdAt.toTimestamp()
)

internal fun AiMemory.toDto() = AiMemoryDto(
    id, ownerId, memory, createdAt.toDto()
)

internal fun AiMemoryDto.toModel() = AiMemory(
    id, ownerId, memory, createdAt.toTimestamp()
)
