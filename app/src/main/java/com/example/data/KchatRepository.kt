package com.example.data

import android.content.Context
import android.util.Log
import com.example.R
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.UUID

class KchatRepository(context: Context) {

    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(
        context.getString(R.string.firestore_database_id)
    )

    companion object {
        private const val TAG = "KchatRepository"
        fun deterministicChatId(uidA: String, uidB: String): String =
            listOf(uidA, uidB).sorted().joinToString("_")
    }

    suspend fun ensureUserInitialized(user: FirebaseUser): Result<Unit> = runCatching {
        val uid = user.uid
        val userRef = db.collection("users").document(uid)
        val profileRef = db.collection("profiles").document(uid)
        val rawName = user.displayName?.trim().takeIf { !it.isNullOrBlank() }
            ?: user.email?.substringBefore('@')?.trim().takeIf { !it.isNullOrBlank() }
            ?: "KCHAT User"
        val cleanUsername = rawName.take(40)

        val userSnap = userRef.get().await()
        if (!userSnap.exists()) {
            val initialUser = mapOf(
                "userId" to uid,
                "username" to cleanUsername,
                "about" to "Current mood · Available",
                "phoneNumber" to "",
                "theme" to "dark",
                "font" to "caveat",
                "dndMode" to false,
                "storyExpiryHours" to 24L,
                "privacyLastSeen" to "everyone",
                "privacyOnline" to "everyone",
                "privacyPhoto" to "everyone",
                "privacyAbout" to "everyone",
                "readReceipts" to true,
                "deliveryReceipts" to true,
                "antiRevoke" to false,
                "defaultDisappearingSeconds" to 0L,
                "customLists" to emptyList<String>(),
                "recoveryCodeHint" to "Not generated yet",
                "lastBackupText" to "Not backed up yet",
                "linkedDevices" to listOf("KCHAT Android • Active Now"),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            userRef.set(initialUser).await()
        }

        val profileSnap = profileRef.get().await()
        if (!profileSnap.exists()) {
            val initialProfile = mapOf(
                "userId" to uid,
                "username" to cleanUsername,
                "usernameLower" to cleanUsername.lowercase(),
                "about" to "Current mood · Available",
                "onlineStatus" to true,
                "lastSeenLabel" to "Online",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            profileRef.set(initialProfile).await()
        } else {
            profileRef.update(
                mapOf(
                    "onlineStatus" to true,
                    "lastSeenLabel" to "Online",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.WRITE, "users/${user.uid}")
    }

    fun observeUserAccount(uid: String): Flow<UserAccount?> = callbackFlow {
        val reg: ListenerRegistration = db.collection("users").document(uid)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.GET, "users/$uid")
                    close(error)
                    return@addSnapshotListener
                }
                val account = snap?.toObject(UserAccount::class.java)
                trySend(account)
            }
        awaitClose { reg.remove() }
    }

    fun observePublicProfiles(): Flow<List<PublicProfile>> = callbackFlow {
        val reg = db.collection("profiles")
            .whereNotEqualTo("userId", "")
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, "profiles")
                    close(error)
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { doc ->
                    doc.toObject(PublicProfile::class.java)
                }?.sortedBy { it.usernameLower } ?: emptyList()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeContacts(uid: String): Flow<List<ContactEntry>> = callbackFlow {
        val reg = db.collection("users").document(uid).collection("contacts")
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, "users/$uid/contacts")
                    close(error)
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { doc ->
                    doc.toObject(ContactEntry::class.java)
                }?.sortedBy { it.contactUsername.lowercase() } ?: emptyList()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observePrivateChats(uid: String): Flow<List<PrivateChat>> = callbackFlow {
        val reg = db.collection("chats")
            .whereArrayContains("participantUids", uid)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, "chats")
                    close(error)
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { doc ->
                    doc.toObject(PrivateChat::class.java)
                }?.sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L } ?: emptyList()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observePrivateMessages(chatId: String, uid: String): Flow<List<PrivateMessage>> = callbackFlow {
        val reg = db.collection("chats").document(chatId).collection("messages")
            .whereArrayContains("participantUids", uid)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, "chats/$chatId/messages")
                    close(error)
                    return@addSnapshotListener
                }
                val now = System.currentTimeMillis()
                val list = snap?.documents?.mapNotNull { doc ->
                    doc.toObject(PrivateMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }?.filter { msg ->
                    !msg.hiddenBy.contains(uid) &&
                        (msg.expiresAtMillis == null || msg.expiresAtMillis > now)
                }?.sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE } ?: emptyList()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeGroups(uid: String): Flow<List<ChatGroup>> = callbackFlow {
        val reg = db.collection("groups")
            .whereArrayContains("memberUids", uid)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, "groups")
                    close(error)
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { doc ->
                    doc.toObject(ChatGroup::class.java)
                }?.sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L } ?: emptyList()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeGroupMessages(groupId: String, uid: String): Flow<List<GroupMessage>> = callbackFlow {
        val reg = db.collection("groups").document(groupId).collection("messages")
            .whereArrayContains("memberUids", uid)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, "groups/$groupId/messages")
                    close(error)
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { doc ->
                    doc.toObject(GroupMessage::class.java)
                }?.sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE } ?: emptyList()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    suspend fun updateProfile(
        uid: String,
        username: String,
        about: String,
        phoneNumber: String,
        photoData: String? = null,
        clearPhoto: Boolean = false
    ): Result<Unit> = runCatching {
        val cleanName = username.trim().take(40).ifBlank { "KCHAT User" }
        val cleanAbout = about.trim().take(500)
        val cleanPhone = phoneNumber.trim().take(30)

        db.collection("users").document(uid).update(
            mapOf(
                "username" to cleanName,
                "about" to cleanAbout,
                "phoneNumber" to cleanPhone,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        val profileUpdates = mutableMapOf<String, Any>(
            "username" to cleanName,
            "usernameLower" to cleanName.lowercase(),
            "about" to cleanAbout,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (clearPhoto) {
            profileUpdates["photoData"] = ""
        } else if (photoData != null) {
            profileUpdates["photoData"] = photoData.take(350000)
        }
        db.collection("profiles").document(uid).update(profileUpdates).await()
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
    }

    suspend fun updateOnlinePresence(uid: String, online: Boolean, lastSeenLabel: String = "Online"): Result<Unit> =
        runCatching {
            db.collection("profiles").document(uid).update(
                mapOf(
                    "onlineStatus" to online,
                    "lastSeenLabel" to lastSeenLabel.take(80),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Unit
        }.onFailure { e ->
            if (e is CancellationException) throw e
            Log.w(TAG, "Presence update skipped: ${e.message}")
        }

    suspend fun updateUserFields(uid: String, updates: Map<String, Any>): Result<Unit> = runCatching {
        val payload = updates.toMutableMap().apply {
            put("updatedAt", FieldValue.serverTimestamp())
        }
        db.collection("users").document(uid).update(payload).await()

        val publicPrivacyKeys = setOf("whoCanSendMessages", "whoCanViewProfile", "whoCanAddToGroups", "whoCanInvite")
        val mirrored = updates.filterKeys { it in publicPrivacyKeys }.toMutableMap()
        if (mirrored.isNotEmpty()) {
            mirrored["updatedAt"] = FieldValue.serverTimestamp()
            db.collection("profiles").document(uid).update(mirrored).await()
        }
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
    }

    suspend fun generateRecoveryHint(uid: String): Result<String> = runCatching {
        val code = "KCHAT-${UUID.randomUUID().toString().take(8).uppercase()}"
        val hint = "Code ending in ${code.takeLast(4)} (saved just now)"
        db.collection("users").document(uid).update(
            mapOf(
                "recoveryCodeHint" to hint,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        code
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
    }

    suspend fun addOrUpdateContact(
        ownerUid: String,
        targetProfile: PublicProfile,
        pinned: Boolean? = null,
        hidden: Boolean? = null,
        muted: Boolean? = null,
        favorite: Boolean? = null,
        blocked: Boolean? = null,
        listTag: String? = null,
        theme: String? = null,
        wallpaper: String? = null,
        customWallpaperData: String? = null,
        disappearingSeconds: Long? = null
    ): Result<Unit> = runCatching {
        val contactRef = db.collection("users").document(ownerUid)
            .collection("contacts").document(targetProfile.userId)
        val snap = contactRef.get().await()
        if (!snap.exists()) {
            val payload = mapOf(
                "ownerId" to ownerUid,
                "contactUid" to targetProfile.userId,
                "contactUsername" to targetProfile.username.take(40).ifBlank { "Contact" },
                "contactAbout" to targetProfile.about.take(500),
                "contactPhotoData" to (targetProfile.photoData?.take(350000)),
                "pinned" to (pinned ?: false),
                "hidden" to (hidden ?: false),
                "muted" to (muted ?: false),
                "favorite" to (favorite ?: false),
                "blocked" to (blocked ?: false),
                "listTag" to (listTag ?: "").take(40),
                "theme" to (theme ?: "default").take(30).ifBlank { "default" },
                "wallpaper" to (wallpaper ?: "").take(80),
                "customWallpaperData" to customWallpaperData?.take(450000),
                "disappearingSeconds" to (disappearingSeconds ?: 0L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            contactRef.set(payload).await()
        } else {
            val updates = mutableMapOf<String, Any>(
                "contactUsername" to targetProfile.username.take(40).ifBlank { "Contact" },
                "contactAbout" to targetProfile.about.take(500),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (targetProfile.photoData != null) updates["contactPhotoData"] = targetProfile.photoData.take(350000)
            if (pinned != null) updates["pinned"] = pinned
            if (hidden != null) updates["hidden"] = hidden
            if (muted != null) updates["muted"] = muted
            if (favorite != null) updates["favorite"] = favorite
            if (blocked != null) updates["blocked"] = blocked
            if (listTag != null) updates["listTag"] = listTag.take(40)
            if (theme != null) updates["theme"] = theme.take(30).ifBlank { "default" }
            if (wallpaper != null) updates["wallpaper"] = wallpaper.take(80)
            if (customWallpaperData != null) updates["customWallpaperData"] = customWallpaperData.take(450000)
            if (disappearingSeconds != null) updates["disappearingSeconds"] = disappearingSeconds
            contactRef.update(updates).await()
        }
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.WRITE, "users/$ownerUid/contacts/${targetProfile.userId}")
    }

    suspend fun removeContact(ownerUid: String, contactUid: String): Result<Unit> = runCatching {
        db.collection("users").document(ownerUid).collection("contacts").document(contactUid).delete().await()
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.DELETE, "users/$ownerUid/contacts/$contactUid")
    }

    suspend fun sendPrivateMessage(
        senderUid: String,
        senderName: String,
        recipientUid: String,
        recipientName: String,
        text: String,
        messageType: String = "text",
        mediaData: String? = null,
        mediaName: String? = null,
        replyTo: PrivateMessage? = null,
        disappearingSeconds: Long = 0L
    ): Result<String> = runCatching {
        val chatId = deterministicChatId(senderUid, recipientUid)
        val chatRef = db.collection("chats").document(chatId)
        val msgRef = chatRef.collection("messages").document()
        val pair = listOf(senderUid to senderName.take(40).ifBlank { "User" }, recipientUid to recipientName.take(40).ifBlank { "User" })
            .sortedBy { it.first }
        val sortedUids = pair.map { it.first }
        val sortedNames = pair.map { it.second }

        val preview = when (messageType) {
            "image" -> if (text.isNotBlank()) "Photo · ${text.take(80)}" else "Photo"
            "voice" -> "Voice message"
            "document" -> "Document · ${(mediaName ?: "file").take(60)}"
            else -> text.take(450)
        }
        val expiresAt = if (disappearingSeconds > 0L) {
            System.currentTimeMillis() + disappearingSeconds * 1000L
        } else null

        val chatSnap = chatRef.get().await()
        if (!chatSnap.exists()) {
            val chatPayload = mapOf(
                "participantUids" to sortedUids,
                "participantNames" to sortedNames,
                "lastMessageText" to preview.take(500),
                "lastMessageType" to messageType,
                "lastMessageSenderId" to senderUid,
                "lastMessageSenderName" to senderName.take(40).ifBlank { "User" },
                "lastMessageStatus" to "sent",
                "disappearingSeconds" to disappearingSeconds,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            chatRef.set(chatPayload).await()
        } else {
            chatRef.update(
                mapOf(
                    "participantNames" to sortedNames,
                    "lastMessageText" to preview.take(500),
                    "lastMessageType" to messageType,
                    "lastMessageSenderId" to senderUid,
                    "lastMessageSenderName" to senderName.take(40).ifBlank { "User" },
                    "lastMessageStatus" to "sent",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

        val msgPayload = mapOf(
            "participantUids" to sortedUids,
            "senderId" to senderUid,
            "senderName" to senderName.take(40).ifBlank { "User" },
            "text" to text.take(10000),
            "messageType" to messageType,
            "mediaData" to mediaData?.take(450000),
            "mediaName" to mediaName?.take(150),
            "replyToId" to replyTo?.id,
            "replyToText" to replyTo?.text?.take(300),
            "replyToSender" to replyTo?.senderName?.take(60),
            "status" to "sent",
            "pinned" to false,
            "starred" to false,
            "edited" to false,
            "revoked" to false,
            "hiddenBy" to emptyList<String>(),
            "expiresAtMillis" to expiresAt,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null }

        msgRef.set(msgPayload).await()
        chatId
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.WRITE, "chats/${deterministicChatId(senderUid, recipientUid)}/messages")
    }

    suspend fun markIncomingMessagesRead(chatId: String, currentUid: String, sendReadReceipts: Boolean): Result<Unit> =
        runCatching {
            val msgs = db.collection("chats").document(chatId).collection("messages")
                .whereArrayContains("participantUids", currentUid)
                .get().await()
            val targetStatus = if (sendReadReceipts) "read" else "delivered"
            val batch = db.batch()
            var changed = false
            for (doc in msgs.documents) {
                val senderId = doc.getString("senderId") ?: continue
                val status = doc.getString("status") ?: "sent"
                if (senderId != currentUid && status != targetStatus && !(status == "read" && targetStatus == "delivered")) {
                    batch.update(doc.reference, mapOf("status" to targetStatus, "updatedAt" to FieldValue.serverTimestamp()))
                    changed = true
                }
            }
            if (changed) {
                batch.update(
                    db.collection("chats").document(chatId),
                    mapOf("lastMessageStatus" to targetStatus, "updatedAt" to FieldValue.serverTimestamp())
                )
                batch.commit().await()
            }
            Unit
        }.onFailure { e ->
            if (e is CancellationException) throw e
            Log.w(TAG, "markIncomingMessagesRead error: ${e.message}")
        }

    suspend fun editPrivateMessage(chatId: String, messageId: String, newText: String): Result<Unit> = runCatching {
        db.collection("chats").document(chatId).collection("messages").document(messageId).update(
            mapOf(
                "text" to newText.take(10000),
                "edited" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.UPDATE, "chats/$chatId/messages/$messageId")
    }

    suspend fun revokePrivateMessage(chatId: String, messageId: String): Result<Unit> = runCatching {
        db.collection("chats").document(chatId).collection("messages").document(messageId).update(
            mapOf(
                "text" to "This message was deleted",
                "revoked" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        db.collection("chats").document(chatId).update(
            mapOf(
                "lastMessageText" to "This message was deleted",
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.UPDATE, "chats/$chatId/messages/$messageId")
    }

    suspend fun hidePrivateMessageForMe(chatId: String, messageId: String, uid: String): Result<Unit> = runCatching {
        db.collection("chats").document(chatId).collection("messages").document(messageId).update(
            mapOf(
                "hiddenBy" to FieldValue.arrayUnion(uid),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.UPDATE, "chats/$chatId/messages/$messageId")
    }

    suspend fun togglePinPrivateMessage(chatId: String, message: PrivateMessage): Result<Unit> = runCatching {
        val nextPin = !message.pinned
        db.collection("chats").document(chatId).collection("messages").document(message.id).update(
            mapOf("pinned" to nextPin, "updatedAt" to FieldValue.serverTimestamp())
        ).await()
        db.collection("chats").document(chatId).update(
            mapOf(
                "pinnedMessageId" to if (nextPin) message.id else "",
                "pinnedMessageText" to if (nextPin) message.text.take(300) else "",
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.UPDATE, "chats/$chatId/messages/${message.id}")
    }

    suspend fun toggleStarPrivateMessage(chatId: String, message: PrivateMessage): Result<Unit> = runCatching {
        db.collection("chats").document(chatId).collection("messages").document(message.id).update(
            mapOf("starred" to !message.starred, "updatedAt" to FieldValue.serverTimestamp())
        ).await()
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.UPDATE, "chats/$chatId/messages/${message.id}")
    }

    suspend fun clearPrivateChatForMe(chatId: String, uid: String): Result<Unit> = runCatching {
        val msgs = db.collection("chats").document(chatId).collection("messages")
            .whereArrayContains("participantUids", uid)
            .get().await()
        val batch = db.batch()
        for (doc in msgs.documents) {
            batch.update(
                doc.reference,
                mapOf("hiddenBy" to FieldValue.arrayUnion(uid), "updatedAt" to FieldValue.serverTimestamp())
            )
        }
        batch.commit().await()
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.UPDATE, "chats/$chatId/messages")
    }

    suspend fun createGroup(
        creatorUid: String,
        creatorName: String,
        groupName: String,
        members: List<PublicProfile>
    ): Result<String> = runCatching {
        val cleanName = groupName.trim().take(40)
        require(cleanName.length >= 2) { "Group name must be at least 2 characters" }
        val groupRef = db.collection("groups").document()
        val distinctMembers = members.filter { it.userId != creatorUid }.take(4999)
        val memberUids = listOf(creatorUid) + distinctMembers.map { it.userId }
        val memberNames = listOf(creatorName.take(40).ifBlank { "Creator" }) +
            distinctMembers.map { it.username.take(40).ifBlank { "Member" } }

        groupRef.set(
            mapOf(
                "name" to cleanName,
                "creatorId" to creatorUid,
                "memberUids" to memberUids,
                "memberNames" to memberNames,
                "lastMessageText" to "Group created",
                "lastMessageSenderName" to creatorName.take(40),
                "theme" to "default",
                "wallpaper" to "",
                "voiceChatActive" to false,
                "voiceChatStartedBy" to "",
                "voiceChatParticipantUids" to emptyList<String>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        groupRef.id
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.CREATE, "groups")
    }

    suspend fun addMembersToGroup(
        group: ChatGroup,
        newMembers: List<PublicProfile>
    ): Result<Unit> = runCatching {
        val existingSet = group.memberUids.toSet()
        val toAdd = newMembers.filter { it.userId !in existingSet }
        val availableSlots = (5000 - group.memberUids.size).coerceAtLeast(0)
        val clipped = toAdd.take(availableSlots)
        if (clipped.isNotEmpty()) {
            val updatedUids = group.memberUids + clipped.map { it.userId }
            val updatedNames = group.memberNames + clipped.map { it.username.take(40).ifBlank { "Member" } }
            db.collection("groups").document(group.id).update(
                mapOf(
                    "memberUids" to updatedUids,
                    "memberNames" to updatedNames,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.UPDATE, "groups/${group.id}")
    }

    suspend fun startOrJoinGroupVoiceChat(
        group: ChatGroup,
        uid: String,
        starterName: String
    ): Result<Unit> = runCatching {
        val participants = (group.voiceChatParticipantUids + uid).distinct().take(5000)
        val startedBy = if (group.voiceChatActive && group.voiceChatStartedBy.isNotBlank()) {
            group.voiceChatStartedBy
        } else starterName.take(60)
        db.collection("groups").document(group.id).update(
            mapOf(
                "voiceChatActive" to true,
                "voiceChatStartedBy" to startedBy,
                "voiceChatParticipantUids" to participants,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.UPDATE, "groups/${group.id}")
    }

    suspend fun leaveGroupVoiceChat(group: ChatGroup, uid: String): Result<Unit> = runCatching {
        val remaining = group.voiceChatParticipantUids.filter { it != uid }
        db.collection("groups").document(group.id).update(
            mapOf(
                "voiceChatActive" to remaining.isNotEmpty(),
                "voiceChatStartedBy" to if (remaining.isEmpty()) "" else group.voiceChatStartedBy,
                "voiceChatParticipantUids" to remaining,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.UPDATE, "groups/${group.id}")
    }

    suspend fun updateGroupTheme(groupId: String, theme: String, wallpaper: String): Result<Unit> = runCatching {
        db.collection("groups").document(groupId).update(
            mapOf(
                "theme" to theme.take(30).ifBlank { "default" },
                "wallpaper" to wallpaper.take(80),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.UPDATE, "groups/$groupId")
    }

    suspend fun sendGroupMessage(
        group: ChatGroup,
        senderUid: String,
        senderName: String,
        text: String,
        messageType: String = "text",
        mediaData: String? = null,
        mediaName: String? = null,
        replyTo: GroupMessage? = null
    ): Result<Unit> = runCatching {
        val groupRef = db.collection("groups").document(group.id)
        val msgRef = groupRef.collection("messages").document()
        val preview = when (messageType) {
            "image" -> if (text.isNotBlank()) "Photo · ${text.take(80)}" else "Photo"
            "voice" -> "Voice message"
            "document" -> "Document · ${(mediaName ?: "file").take(60)}"
            else -> text.take(450)
        }
        val payload = mapOf(
            "memberUids" to group.memberUids.take(5000),
            "senderId" to senderUid,
            "senderName" to senderName.take(40).ifBlank { "Member" },
            "text" to text.take(10000),
            "messageType" to messageType,
            "mediaData" to mediaData?.take(450000),
            "mediaName" to mediaName?.take(150),
            "replyToId" to replyTo?.id,
            "replyToText" to replyTo?.text?.take(300),
            "replyToSender" to replyTo?.senderName?.take(60),
            "pinned" to false,
            "starred" to false,
            "edited" to false,
            "revoked" to false,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null }
        msgRef.set(payload).await()
        groupRef.update(
            mapOf(
                "lastMessageText" to preview.take(500),
                "lastMessageSenderName" to senderName.take(40).ifBlank { "Member" },
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.WRITE, "groups/${group.id}/messages")
    }

    suspend fun editGroupMessage(groupId: String, messageId: String, newText: String): Result<Unit> = runCatching {
        db.collection("groups").document(groupId).collection("messages").document(messageId).update(
            mapOf("text" to newText.take(10000), "edited" to true, "updatedAt" to FieldValue.serverTimestamp())
        ).await()
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.UPDATE, "groups/$groupId/messages/$messageId")
    }

    suspend fun revokeGroupMessage(groupId: String, messageId: String): Result<Unit> = runCatching {
        db.collection("groups").document(groupId).collection("messages").document(messageId).update(
            mapOf("text" to "This message was deleted", "revoked" to true, "updatedAt" to FieldValue.serverTimestamp())
        ).await()
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.UPDATE, "groups/$groupId/messages/$messageId")
    }

    suspend fun togglePinGroupMessage(groupId: String, message: GroupMessage): Result<Unit> = runCatching {
        val nextPin = !message.pinned
        db.collection("groups").document(groupId).collection("messages").document(message.id).update(
            mapOf("pinned" to nextPin, "updatedAt" to FieldValue.serverTimestamp())
        ).await()
        db.collection("groups").document(groupId).update(
            mapOf(
                "pinnedMessageText" to if (nextPin) message.text.take(300) else "",
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.UPDATE, "groups/$groupId/messages/${message.id}")
    }

    suspend fun toggleStarGroupMessage(groupId: String, message: GroupMessage): Result<Unit> = runCatching {
        db.collection("groups").document(groupId).collection("messages").document(message.id).update(
            mapOf("starred" to !message.starred, "updatedAt" to FieldValue.serverTimestamp())
        ).await()
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.UPDATE, "groups/$groupId/messages/${message.id}")
    }

    suspend fun deleteAccountData(uid: String): Result<Unit> = runCatching {
        val contacts = db.collection("users").document(uid).collection("contacts").get().await()
        val memories = db.collection("users").document(uid).collection("ai_memories").get().await()
        val convos = db.collection("users").document(uid).collection("ai_conversations").get().await()
        for (doc in contacts.documents) doc.reference.delete().await()
        for (doc in memories.documents) doc.reference.delete().await()
        for (doc in convos.documents) {
            val msgs = doc.reference.collection("messages").get().await()
            for (m in msgs.documents) m.reference.delete().await()
            doc.reference.delete().await()
        }
        db.collection("profiles").document(uid).delete().await()
        db.collection("users").document(uid).delete().await()
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.DELETE, "users/$uid")
    }
}
