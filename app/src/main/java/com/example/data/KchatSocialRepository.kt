package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class KchatSocialRepository(context: Context) {

    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(
        context.getString(R.string.firestore_database_id)
    )

    // --- Calls ---
    fun observeCalls(uid: String): Flow<List<CallRecord>> = callbackFlow {
        val reg = db.collection("calls")
            .whereArrayContains("participantUids", uid)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, "calls")
                    close(error)
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { it.toObject(CallRecord::class.java) }
                    ?.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L } ?: emptyList()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    suspend fun startCall(
        callerUid: String,
        callerName: String,
        calleeUid: String,
        calleeName: String,
        callType: String
    ): Result<CallRecord> = runCatching {
        val docRef = db.collection("calls").document()
        val participants = listOf(callerUid, calleeUid).sorted()
        val payload = mapOf(
            "callerId" to callerUid,
            "callerName" to callerName.take(40).ifBlank { "Caller" },
            "calleeId" to calleeUid,
            "calleeName" to calleeName.take(40).ifBlank { "Contact" },
            "participantUids" to participants,
            "callType" to if (callType == "video") "video" else "audio",
            "status" to "ringing",
            "durationSeconds" to 0L,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        docRef.set(payload).await()
        CallRecord(
            id = docRef.id,
            callerId = callerUid,
            callerName = callerName,
            calleeId = calleeUid,
            calleeName = calleeName,
            participantUids = participants,
            callType = callType,
            status = "ringing",
            durationSeconds = 0L
        )
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.CREATE, "calls")
    }

    suspend fun updateCallStatus(callId: String, status: String, durationSeconds: Long): Result<Unit> = runCatching {
        db.collection("calls").document(callId).update(
            mapOf(
                "status" to status,
                "durationSeconds" to durationSeconds.coerceAtLeast(0L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.UPDATE, "calls/$callId")
    }

    // --- Stories & Replies ---
    fun observeStories(uid: String): Flow<List<StoryItem>> = callbackFlow {
        val reg = db.collection("stories")
            .whereArrayContains("visibleToUids", uid)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, "stories")
                    close(error)
                    return@addSnapshotListener
                }
                val now = System.currentTimeMillis()
                val list = snap?.documents?.mapNotNull { it.toObject(StoryItem::class.java) }
                    ?.filter { it.expiresAtMillis > now }
                    ?.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L } ?: emptyList()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    suspend fun createStory(
        authorUid: String,
        authorName: String,
        authorPhotoData: String?,
        storyType: String,
        text: String,
        mediaData: String?,
        caption: String?,
        backgroundColor: Long,
        fontStyle: String,
        textAlign: String,
        bold: Boolean,
        italic: Boolean,
        audience: String,
        visibleToUids: List<String>,
        allowSharing: Boolean,
        taggedNames: List<String>?,
        expiryHours: Long
    ): Result<String> = runCatching {
        val docRef = db.collection("stories").document()
        val finalVisible = (listOf(authorUid) + visibleToUids).distinct().take(100)
        val expiresAt = System.currentTimeMillis() + expiryHours.coerceIn(1L, 168L) * 3600_000L
        val payload = mapOf(
            "authorId" to authorUid,
            "authorName" to authorName.take(40).ifBlank { "User" },
            "authorPhotoData" to authorPhotoData?.take(350000),
            "storyType" to storyType,
            "text" to text.take(700),
            "mediaData" to mediaData?.take(450000),
            "caption" to caption?.take(300),
            "backgroundColor" to backgroundColor,
            "fontStyle" to fontStyle.take(20),
            "textAlign" to textAlign.take(20),
            "bold" to bold,
            "italic" to italic,
            "audience" to audience.take(30),
            "visibleToUids" to finalVisible,
            "allowSharing" to allowSharing,
            "likedBy" to emptyList<String>(),
            "viewedBy" to listOf(authorUid),
            "replyCount" to 0L,
            "taggedNames" to taggedNames?.take(10),
            "expiresAtMillis" to expiresAt,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null }
        docRef.set(payload).await()
        docRef.id
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.CREATE, "stories")
    }

    suspend fun markStoryViewed(storyId: String, uid: String): Result<Unit> = runCatching {
        db.collection("stories").document(storyId).update(
            mapOf(
                "viewedBy" to FieldValue.arrayUnion(uid),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.UPDATE, "stories/$storyId")
    }

    suspend fun toggleStoryLike(story: StoryItem, uid: String): Result<Unit> = runCatching {
        val op = if (story.likedBy.contains(uid)) {
            FieldValue.arrayRemove(uid)
        } else {
            FieldValue.arrayUnion(uid)
        }
        db.collection("stories").document(story.id).update(
            mapOf("likedBy" to op, "updatedAt" to FieldValue.serverTimestamp())
        ).await()
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.UPDATE, "stories/${story.id}")
    }

    fun observeStoryReplies(storyId: String, storyAuthorId: String, currentUid: String): Flow<List<StoryReply>> =
        callbackFlow {
            val baseRef = db.collection("stories").document(storyId).collection("replies")
            val query = if (currentUid == storyAuthorId) {
                baseRef.whereEqualTo("storyAuthorId", currentUid)
            } else {
                baseRef.whereEqualTo("authorId", currentUid)
            }
            val reg = query.addSnapshotListener { snap, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, "stories/$storyId/replies")
                    close(error)
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { it.toObject(StoryReply::class.java) }
                    ?.sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE } ?: emptyList()
                trySend(list)
            }
            awaitClose { reg.remove() }
        }

    suspend fun sendStoryReply(
        story: StoryItem,
        authorUid: String,
        authorName: String,
        text: String
    ): Result<Unit> = runCatching {
        val cleanText = text.trim().take(1000)
        require(cleanText.isNotEmpty()) { "Reply cannot be empty" }
        val storyRef = db.collection("stories").document(story.id)
        storyRef.collection("replies").document().set(
            mapOf(
                "storyAuthorId" to story.authorId,
                "authorId" to authorUid,
                "authorName" to authorName.take(40).ifBlank { "User" },
                "text" to cleanText,
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
        storyRef.update(
            mapOf(
                "replyCount" to FieldValue.increment(1L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.CREATE, "stories/${story.id}/replies")
    }

    suspend fun deleteStory(storyId: String): Result<Unit> = runCatching {
        db.collection("stories").document(storyId).delete().await()
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.DELETE, "stories/$storyId")
    }

    // --- Broadcast Channels ---
    fun observeChannels(): Flow<List<ChannelItem>> = callbackFlow {
        val reg = db.collection("channels")
            .whereEqualTo("publicChannel", true)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, "channels")
                    close(error)
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { it.toObject(ChannelItem::class.java) }
                    ?.sortedByDescending { it.followerCount } ?: emptyList()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    suspend fun createChannel(
        creatorUid: String,
        creatorName: String,
        name: String,
        description: String
    ): Result<String> = runCatching {
        val cleanName = name.trim().take(60)
        require(cleanName.length >= 2) { "Channel name must be at least 2 characters" }
        val docRef = db.collection("channels").document()
        docRef.set(
            mapOf(
                "name" to cleanName,
                "description" to description.trim().take(300),
                "creatorId" to creatorUid,
                "creatorName" to creatorName.take(40).ifBlank { "Creator" },
                "publicChannel" to true,
                "followerUids" to listOf(creatorUid),
                "followerCount" to 1L,
                "lastUpdateText" to "Channel launched by ${creatorName.take(30)}",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        docRef.id
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.CREATE, "channels")
    }

    suspend fun toggleFollowChannel(channel: ChannelItem, uid: String): Result<Unit> = runCatching {
        val isFollowing = channel.followerUids.contains(uid)
        val nextCount = if (isFollowing) (channel.followerCount - 1L).coerceAtLeast(0L) else channel.followerCount + 1L
        val op = if (isFollowing) FieldValue.arrayRemove(uid) else FieldValue.arrayUnion(uid)
        db.collection("channels").document(channel.id).update(
            mapOf(
                "followerUids" to op,
                "followerCount" to nextCount,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.UPDATE, "channels/${channel.id}")
    }

    suspend fun postChannelUpdate(channelId: String, text: String): Result<Unit> = runCatching {
        db.collection("channels").document(channelId).update(
            mapOf(
                "lastUpdateText" to text.trim().take(500),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.UPDATE, "channels/$channelId")
    }

    // --- KCHAT AI Persistence ---
    fun observeAiConversations(uid: String): Flow<List<AiConversation>> = callbackFlow {
        val reg = db.collection("users").document(uid).collection("ai_conversations")
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, "users/$uid/ai_conversations")
                    close(error)
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { it.toObject(AiConversation::class.java) }
                    ?.sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L } ?: emptyList()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeAiMessages(uid: String, conversationId: String): Flow<List<AiMessage>> = callbackFlow {
        val reg = db.collection("users").document(uid)
            .collection("ai_conversations").document(conversationId)
            .collection("messages")
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, "users/$uid/ai_conversations/$conversationId/messages")
                    close(error)
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { it.toObject(AiMessage::class.java) }
                    ?.sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE } ?: emptyList()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeAiMemories(uid: String): Flow<List<AiMemory>> = callbackFlow {
        val reg = db.collection("users").document(uid).collection("ai_memories")
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, "users/$uid/ai_memories")
                    close(error)
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { it.toObject(AiMemory::class.java) }
                    ?.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L } ?: emptyList()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    suspend fun createAiConversation(uid: String, title: String, chatScope: String): Result<String> = runCatching {
        val docRef = db.collection("users").document(uid).collection("ai_conversations").document()
        docRef.set(
            mapOf(
                "ownerId" to uid,
                "title" to title.trim().take(120).ifBlank { "New conversation" },
                "chatScope" to chatScope.trim().take(80).ifBlank { "assistant" },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        docRef.id
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.CREATE, "users/$uid/ai_conversations")
    }

    suspend fun saveAiTurn(
        uid: String,
        conversationId: String,
        userText: String,
        modelText: String,
        newTitleIfFirst: String? = null
    ): Result<Unit> = runCatching {
        val convoRef = db.collection("users").document(uid)
            .collection("ai_conversations").document(conversationId)
        val userMsgRef = convoRef.collection("messages").document()
        val modelMsgRef = convoRef.collection("messages").document()

        userMsgRef.set(
            mapOf(
                "ownerId" to uid,
                "role" to "user",
                "content" to userText.take(30000).ifBlank { " " },
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()

        modelMsgRef.set(
            mapOf(
                "ownerId" to uid,
                "role" to "model",
                "content" to modelText.take(30000).ifBlank { "Done." },
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()

        val convoUpdates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
        if (!newTitleIfFirst.isNullOrBlank()) {
            convoUpdates["title"] = newTitleIfFirst.take(120)
        }
        convoRef.update(convoUpdates).await()
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.WRITE, "users/$uid/ai_conversations/$conversationId")
    }

    suspend fun deleteAiConversation(uid: String, conversationId: String): Result<Unit> = runCatching {
        val convoRef = db.collection("users").document(uid)
            .collection("ai_conversations").document(conversationId)
        val msgs = convoRef.collection("messages").get().await()
        for (doc in msgs.documents) doc.reference.delete().await()
        convoRef.delete().await()
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.DELETE, "users/$uid/ai_conversations/$conversationId")
    }

    suspend fun addAiMemory(uid: String, memory: String): Result<Unit> = runCatching {
        val clean = memory.trim().take(500)
        require(clean.isNotEmpty()) { "Memory text cannot be empty" }
        db.collection("users").document(uid).collection("ai_memories").document().set(
            mapOf(
                "ownerId" to uid,
                "memory" to clean,
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.CREATE, "users/$uid/ai_memories")
    }

    suspend fun deleteAiMemory(uid: String, memoryId: String): Result<Unit> = runCatching {
        db.collection("users").document(uid).collection("ai_memories").document(memoryId).delete().await()
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.DELETE, "users/$uid/ai_memories/$memoryId")
    }
}
