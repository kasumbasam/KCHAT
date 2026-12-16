package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserAccount(
    @DocumentId val id: String = "",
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
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PublicProfile(
    @DocumentId val id: String = "",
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
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PhoneIndexEntry(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val userId: String = "",
    val username: String = "",
    val about: String = "",
    val photoData: String? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class DeviceContactEntry(
    val contactId: String,
    val displayName: String,
    val phoneNumber: String,
    val phoneHashes: List<String>
)

@Keep
@IgnoreExtraProperties
data class ContactEntry(
    @DocumentId val id: String = "",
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
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PrivateChat(
    @DocumentId val id: String = "",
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
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PrivateMessage(
    @DocumentId val id: String = "",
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
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatGroup(
    @DocumentId val id: String = "",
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
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GroupMessage(
    @DocumentId val id: String = "",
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
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CallRecord(
    @DocumentId val id: String = "",
    val callerId: String = "",
    val callerName: String = "",
    val calleeId: String = "",
    val calleeName: String = "",
    val participantUids: List<String> = emptyList(),
    val callType: String = "audio",
    val status: String = "ringing",
    val durationSeconds: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StoryItem(
    @DocumentId val id: String = "",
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
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StoryReply(
    @DocumentId val id: String = "",
    val storyAuthorId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChannelItem(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val creatorId: String = "",
    val creatorName: String = "",
    val publicChannel: Boolean = true,
    val followerUids: List<String> = emptyList(),
    val followerCount: Long = 0L,
    val lastUpdateText: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AiConversation(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val title: String = "New conversation",
    val chatScope: String = "assistant",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AiMessage(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val role: String = "user",
    val content: String = "",
    val mediaType: String = "text",
    val mediaData: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AiMemory(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val memory: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)
