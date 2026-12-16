package com.example.data

import android.content.Context
import android.util.Log
import com.example.R
import com.example.auth.isFirebaseConfigured
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class KchatSocialRepository(context: Context) {

    private val appContext = context.applicationContext
    private val useFirebase: Boolean
        get() = isFirebaseConfigured(appContext)

    init {
        if (!useFirebase) {
            LocalKchatStore.init(appContext)
        }
    }

    private val db: FirebaseFirestore by lazy {
        KchatFirestoreProvider.getDatabase(appContext)
    }

    companion object {
        private const val TAG = "KchatSocialRepository"
    }

    private fun handleError(e: Exception, path: String, op: OperationType) {
        if (e is CancellationException) throw e
        if (e is FirebaseFirestoreException) {
            handleFirestoreError(e, op, path)
        } else {
            Log.e(TAG, "Operation $op failed at $path: ${e.message}", e)
        }
    }

    fun initialCalls(uid: String): List<CallRecord> =
        if (!useFirebase) LocalKchatStore.snapshotCalls(uid) else emptyList()

    fun initialStories(uid: String): List<StoryItem> =
        if (!useFirebase) LocalKchatStore.snapshotStories(uid) else emptyList()

    fun initialChannels(): List<ChannelItem> =
        if (!useFirebase) LocalKchatStore.snapshotChannels() else emptyList()

    fun initialAiConversations(uid: String): List<AiConversation> =
        if (!useFirebase) LocalKchatStore.snapshotAiConversations(uid) else emptyList()

    fun initialAiMemories(uid: String): List<AiMemory> =
        if (!useFirebase) LocalKchatStore.snapshotAiMemories(uid) else emptyList()

    // --- Calls ---
    fun observeCalls(uid: String): Flow<List<CallRecord>> =
        if (!useFirebase) LocalKchatStore.observeCalls(uid)
        else db.collection("calls")
            .whereArrayContains("participantUids", uid)
            .snapshots()
            .map { qs ->
                qs.documents.mapNotNull { doc ->
                    doc.toObject(CallRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }

    suspend fun startCall(
        callerUid: String,
        callerName: String,
        calleeUid: String,
        calleeName: String,
        callType: String
    ): Result<CallRecord> = runCatching {
        if (!useFirebase) return@runCatching LocalKchatStore.startCall(callerUid, callerName, calleeUid, calleeName, callType)
        val id = UUID.randomUUID().toString()
        val participants = listOf(callerUid, calleeUid).sorted()
        val cleanCaller = callerName.take(40).ifBlank { "Caller" }
        val cleanCallee = calleeName.take(40).ifBlank { "Contact" }
        val cleanType = if (callType == "video") "video" else "audio"

        val payload = mapOf(
            "callerId" to callerUid,
            "callerName" to cleanCaller,
            "calleeId" to calleeUid,
            "calleeName" to cleanCallee,
            "participantUids" to participants,
            "callType" to cleanType,
            "status" to "ringing",
            "durationSeconds" to 0L,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        db.collection("calls").document(id).set(payload).await()
        CallRecord(
            id = id,
            callerId = callerUid,
            callerName = cleanCaller,
            calleeId = calleeUid,
            calleeName = cleanCallee,
            participantUids = participants,
            callType = cleanType,
            status = "ringing",
            durationSeconds = 0L
        )
    }.onFailure { e ->
        if (e is Exception) handleError(e, "calls", OperationType.CREATE)
    }

    suspend fun updateCallStatus(callId: String, status: String, durationSeconds: Long): Result<Unit> = runCatching {
        if (!useFirebase) {
            LocalKchatStore.updateCallStatus(callId, status, durationSeconds)
            return@runCatching
        }
        db.collection("calls").document(callId).update(
            mapOf(
                "status" to status,
                "durationSeconds" to durationSeconds.coerceAtLeast(0L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }.onFailure { e ->
        if (e is Exception) handleError(e, "calls/$callId", OperationType.UPDATE)
    }

    // --- Stories & Replies ---
    fun observeStories(uid: String): Flow<List<StoryItem>> =
        if (!useFirebase) LocalKchatStore.observeStories(uid)
        else db.collection("stories")
            .whereArrayContains("visibleToUids", uid)
            .snapshots()
            .map { qs ->
                val now = System.currentTimeMillis()
                qs.documents.mapNotNull { doc ->
                    doc.toObject(StoryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.filter { it.expiresAtMillis > now }
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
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
        if (!useFirebase) {
            return@runCatching LocalKchatStore.createStory(
                authorUid, authorName, authorPhotoData, storyType, text, mediaData, caption,
                backgroundColor, fontStyle, textAlign, bold, italic, audience, visibleToUids,
                allowSharing, taggedNames, expiryHours
            )
        }
        val id = UUID.randomUUID().toString()
        val finalVisible = (listOf(authorUid) + visibleToUids).distinct().take(100)
        val expiresAt = System.currentTimeMillis() + expiryHours.coerceIn(1L, 168L) * 3600_000L

        val payload = mapOf<String, Any?>(
            "authorId" to authorUid,
            "authorName" to authorName.take(40).ifBlank { "User" },
            "authorPhotoData" to authorPhotoData?.take(350_000),
            "storyType" to storyType,
            "text" to text.take(700),
            "mediaData" to mediaData?.take(450_000),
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
            "viewedBy" to emptyList<String>(),
            "viewerTimestamps" to emptyMap<String, Long>(),
            "replyCount" to 0L,
            "taggedNames" to taggedNames?.take(10),
            "expiresAtMillis" to expiresAt,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null }

        db.collection("stories").document(id).set(payload).await()
        id
    }.onFailure { e ->
        if (e is Exception) handleError(e, "stories", OperationType.CREATE)
    }

    suspend fun markStoryViewed(story: StoryItem, uid: String): Result<Unit> = runCatching {
        if (story.authorId == uid || story.viewedBy.contains(uid)) return@runCatching
        if (!useFirebase) {
            LocalKchatStore.markStoryViewed(story.id, uid)
            return@runCatching
        }
        val firstViewMs = story.viewerTimestamps[uid] ?: System.currentTimeMillis()
        db.collection("stories").document(story.id).update(
            mapOf(
                "viewedBy" to FieldValue.arrayUnion(uid),
                "viewerTimestamps.$uid" to firstViewMs,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }.onFailure { e ->
        if (e is Exception) handleError(e, "stories/${story.id}", OperationType.UPDATE)
    }

    suspend fun toggleStoryLike(story: StoryItem, uid: String): Result<Unit> = runCatching {
        if (!useFirebase) {
            LocalKchatStore.toggleStoryLike(story, uid)
            return@runCatching
        }
        val nextLikes = if (story.likedBy.contains(uid)) story.likedBy - uid else (story.likedBy + uid).distinct()
        db.collection("stories").document(story.id).update(
            mapOf(
                "likedBy" to nextLikes.take(100),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }.onFailure { e ->
        if (e is Exception) handleError(e, "stories/${story.id}", OperationType.UPDATE)
    }

    fun observeStoryReplies(storyId: String, storyAuthorId: String, currentUid: String): Flow<List<StoryReply>> {
        if (!useFirebase) return LocalKchatStore.observeStoryReplies(storyId, storyAuthorId, currentUid)
        val base = db.collection("stories").document(storyId).collection("replies")
        val query = if (currentUid == storyAuthorId) {
            base.whereEqualTo("storyAuthorId", currentUid)
        } else {
            base.whereEqualTo("authorId", currentUid)
        }
        return query.snapshots().map { qs ->
            qs.documents.mapNotNull { doc ->
                doc.toObject(StoryReply::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }.sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
        }
    }

    suspend fun sendStoryReply(
        story: StoryItem,
        authorUid: String,
        authorName: String,
        text: String
    ): Result<Unit> = runCatching {
        if (!useFirebase) {
            LocalKchatStore.sendStoryReply(story, authorUid, authorName, text)
            return@runCatching
        }
        val cleanText = text.trim().take(1000)
        require(cleanText.isNotEmpty()) { "Reply cannot be empty" }
        val replyId = UUID.randomUUID().toString()
        val storyRef = db.collection("stories").document(story.id)
        val payload = mapOf(
            "storyAuthorId" to story.authorId,
            "authorId" to authorUid,
            "authorName" to authorName.take(40).ifBlank { "User" },
            "text" to cleanText,
            "createdAt" to FieldValue.serverTimestamp()
        )
        storyRef.collection("replies").document(replyId).set(payload).await()
        storyRef.update(
            mapOf(
                "replyCount" to FieldValue.increment(1L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }.onFailure { e ->
        if (e is Exception) handleError(e, "stories/${story.id}/replies", OperationType.CREATE)
    }

    suspend fun deleteStory(storyId: String): Result<Unit> = runCatching {
        if (!useFirebase) {
            LocalKchatStore.deleteStory(storyId)
            return@runCatching
        }
        db.collection("stories").document(storyId).delete().await()
        Unit
    }.onFailure { e ->
        if (e is Exception) handleError(e, "stories/$storyId", OperationType.DELETE)
    }

    // --- Broadcast Channels ---
    fun observeChannels(): Flow<List<ChannelItem>> =
        if (!useFirebase) LocalKchatStore.observeChannels()
        else db.collection("channels")
            .whereEqualTo("publicChannel", true)
            .snapshots()
            .map { qs ->
                qs.documents.mapNotNull { doc ->
                    doc.toObject(ChannelItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.sortedByDescending { it.followerCount }
            }

    suspend fun createChannel(
        creatorUid: String,
        creatorName: String,
        name: String,
        description: String
    ): Result<String> = runCatching {
        if (!useFirebase) return@runCatching LocalKchatStore.createChannel(creatorUid, creatorName, name, description)
        val cleanName = name.trim().take(60)
        require(cleanName.length >= 2) { "Channel name must be at least 2 characters" }
        val id = UUID.randomUUID().toString()
        val payload = mapOf(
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
        db.collection("channels").document(id).set(payload).await()
        id
    }.onFailure { e ->
        if (e is Exception) handleError(e, "channels", OperationType.CREATE)
    }

    suspend fun toggleFollowChannel(channel: ChannelItem, uid: String): Result<Unit> = runCatching {
        if (!useFirebase) {
            LocalKchatStore.toggleFollowChannel(channel, uid)
            return@runCatching
        }
        val isFollowing = channel.followerUids.contains(uid)
        val nextCount = if (isFollowing) (channel.followerCount - 1L).coerceAtLeast(0L) else channel.followerCount + 1L
        val nextUids = if (isFollowing) channel.followerUids - uid else (channel.followerUids + uid).distinct().take(200)
        db.collection("channels").document(channel.id).update(
            mapOf(
                "followerUids" to nextUids,
                "followerCount" to nextCount,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }.onFailure { e ->
        if (e is Exception) handleError(e, "channels/${channel.id}", OperationType.UPDATE)
    }

    suspend fun postChannelUpdate(channelId: String, text: String): Result<Unit> = runCatching {
        if (!useFirebase) {
            LocalKchatStore.postChannelUpdate(channelId, text)
            return@runCatching
        }
        db.collection("channels").document(channelId).update(
            mapOf(
                "lastUpdateText" to text.trim().take(500),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }.onFailure { e ->
        if (e is Exception) handleError(e, "channels/$channelId", OperationType.UPDATE)
    }

    // --- KCHAT AI Persistence ---
    fun observeAiConversations(uid: String): Flow<List<AiConversation>> =
        if (!useFirebase) LocalKchatStore.observeAiConversations(uid)
        else db.collection("users").document(uid).collection("ai_conversations")
            .snapshots()
            .map { qs ->
                qs.documents.mapNotNull { doc ->
                    doc.toObject(AiConversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
            }

    fun observeAiMessages(uid: String, conversationId: String): Flow<List<AiMessage>> =
        if (!useFirebase) LocalKchatStore.observeAiMessages(uid, conversationId)
        else db.collection("users").document(uid).collection("ai_conversations")
            .document(conversationId).collection("messages")
            .snapshots()
            .map { qs ->
                qs.documents.mapNotNull { doc ->
                    doc.toObject(AiMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
            }

    fun observeAiMemories(uid: String): Flow<List<AiMemory>> =
        if (!useFirebase) LocalKchatStore.observeAiMemories(uid)
        else db.collection("users").document(uid).collection("ai_memories")
            .snapshots()
            .map { qs ->
                qs.documents.mapNotNull { doc ->
                    doc.toObject(AiMemory::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }

    suspend fun createAiConversation(uid: String, title: String, chatScope: String): Result<String> = runCatching {
        if (!useFirebase) return@runCatching LocalKchatStore.createAiConversation(uid, title, chatScope)
        val id = UUID.randomUUID().toString()
        val payload = mapOf(
            "ownerId" to uid,
            "title" to title.trim().take(120).ifBlank { "New conversation" },
            "chatScope" to chatScope.trim().take(80).ifBlank { "assistant" },
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        db.collection("users").document(uid).collection("ai_conversations").document(id).set(payload).await()
        id
    }.onFailure { e ->
        if (e is Exception) handleError(e, "users/$uid/ai_conversations", OperationType.CREATE)
    }

    suspend fun saveAiTurn(
        uid: String,
        conversationId: String,
        userText: String,
        modelText: String,
        newTitleIfFirst: String? = null,
        userMediaType: String = "text",
        userMediaData: String? = null
    ): Result<Unit> = runCatching {
        if (!useFirebase) {
            LocalKchatStore.saveAiTurn(
                uid = uid,
                conversationId = conversationId,
                userText = userText,
                modelText = modelText,
                newTitleIfFirst = newTitleIfFirst,
                userMediaType = userMediaType,
                userMediaData = userMediaData
            )
            return@runCatching
        }
        val convoRef = db.collection("users").document(uid)
            .collection("ai_conversations").document(conversationId)
        val userMsgRef = convoRef.collection("messages").document(UUID.randomUUID().toString())
        val modelMsgRef = convoRef.collection("messages").document(UUID.randomUUID().toString())

        val userPayload = mutableMapOf<String, Any>(
            "ownerId" to uid,
            "role" to "user",
            "content" to userText.take(30_000).ifBlank { " " },
            "mediaType" to userMediaType.take(20).ifBlank { "text" },
            "createdAt" to FieldValue.serverTimestamp()
        )
        if (!userMediaData.isNullOrBlank()) {
            userPayload["mediaData"] = userMediaData.take(450_000)
        }
        userMsgRef.set(userPayload).await()
        modelMsgRef.set(
            mapOf(
                "ownerId" to uid,
                "role" to "model",
                "content" to modelText.take(30_000).ifBlank { "Done." },
                "mediaType" to "text",
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()

        val convoPatch = mutableMapOf<String, Any>(
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (!newTitleIfFirst.isNullOrBlank()) {
            convoPatch["title"] = newTitleIfFirst.take(120)
        }
        convoRef.update(convoPatch).await()
        Unit
    }.onFailure { e ->
        if (e is Exception) handleError(e, "users/$uid/ai_conversations/$conversationId/messages", OperationType.CREATE)
    }

    fun observeAllAiMessagesByConversation(uid: String): Flow<Map<String, List<AiMessage>>> =
        if (!useFirebase) LocalKchatStore.observeAllAiMessagesForUser(uid)
        else kotlinx.coroutines.flow.flowOf(emptyMap())

    suspend fun deleteAiConversation(uid: String, conversationId: String): Result<Unit> = runCatching {
        if (!useFirebase) {
            LocalKchatStore.deleteAiConversation(uid, conversationId)
            return@runCatching
        }
        val convoRef = db.collection("users").document(uid)
            .collection("ai_conversations").document(conversationId)
        val msgs = convoRef.collection("messages").get().await()
        msgs.documents.forEach { it.reference.delete().await() }
        convoRef.delete().await()
        Unit
    }.onFailure { e ->
        if (e is Exception) handleError(e, "users/$uid/ai_conversations/$conversationId", OperationType.DELETE)
    }

    suspend fun addAiMemory(uid: String, memory: String): Result<Unit> = runCatching {
        if (!useFirebase) {
            LocalKchatStore.addAiMemory(uid, memory)
            return@runCatching
        }
        val clean = memory.trim().take(500)
        require(clean.isNotEmpty()) { "Memory text cannot be empty" }
        val id = UUID.randomUUID().toString()
        db.collection("users").document(uid).collection("ai_memories").document(id)
            .set(
                mapOf(
                    "ownerId" to uid,
                    "memory" to clean,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        Unit
    }.onFailure { e ->
        if (e is Exception) handleError(e, "users/$uid/ai_memories", OperationType.CREATE)
    }

    suspend fun deleteAiMemory(uid: String, memoryId: String): Result<Unit> = runCatching {
        if (!useFirebase) {
            LocalKchatStore.deleteAiMemory(uid, memoryId)
            return@runCatching
        }
        db.collection("users").document(uid).collection("ai_memories").document(memoryId).delete().await()
        Unit
    }.onFailure { e ->
        if (e is Exception) handleError(e, "users/$uid/ai_memories/$memoryId", OperationType.DELETE)
    }
}
