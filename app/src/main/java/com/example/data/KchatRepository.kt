package com.example.data

import android.content.Context
import android.util.Log
import com.example.R
import com.example.auth.KchatAuthUser
import com.example.auth.isFirebaseConfigured
import com.example.util.DeviceContactsHelper
import com.example.util.KchatChatBackupBundle
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class KchatRepository(context: Context) {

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

    suspend fun syncCloudConnection(): Result<Unit> = runCatching {
        if (!useFirebase) return@runCatching
        db.enableNetwork().await()
        db.waitForPendingWrites().await()
        Unit
    }.onFailure { e ->
        if (e is Exception) handleError(e, "sync", OperationType.WRITE)
    }

    companion object {
        private const val TAG = "KchatRepository"
        fun deterministicChatId(uidA: String, uidB: String): String =
            listOf(uidA, uidB).sorted().joinToString("_")
    }

    private fun handleError(e: Exception, path: String, op: OperationType) {
        if (e is CancellationException) throw e
        if (e is FirebaseFirestoreException) {
            handleFirestoreError(e, op, path)
        } else {
            Log.e(TAG, "Operation $op failed at $path: ${e.message}", e)
        }
    }

    suspend fun ensureUserInitialized(user: KchatAuthUser): Result<Unit> = runCatching {
        val uid = user.uid
        val cleanPhone = user.phoneNumber?.trim()?.take(30).orEmpty()
        val rawName = user.displayName?.trim().takeIf { !it.isNullOrBlank() }
            ?: cleanPhone.takeIf { it.isNotBlank() }
            ?: "KCHAT User"
        val cleanUsername = rawName.take(40)
        val appPrefs = com.example.util.AppPreferencesStore(appContext)
        val trustedDeviceLabel = appPrefs.getTrustedDeviceLabel()
        if (!useFirebase) {
            LocalKchatStore.ensureUserInitialized(user, trustedDeviceLabel)
            return@runCatching
        }
        val deviceTagToken = "[${appPrefs.deviceId.take(4).uppercase()}]"

        val userRef = db.collection("users").document(uid)
        val userSnap = userRef.get().await()
        if (!userSnap.exists()) {
            val initialUser = mapOf(
                "userId" to uid,
                "username" to cleanUsername,
                "about" to "Current mood · Available",
                "phoneNumber" to cleanPhone,
                "theme" to "dark",
                "font" to "sans",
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
                "linkedDevices" to listOf(trustedDeviceLabel),
                "language" to "en",
                "appIcon" to "default",
                "inAppBrowserEnabled" to true,
                "whoCanSendMessages" to "everyone",
                "whoCanViewProfile" to "everyone",
                "whoCanAddToGroups" to "everyone",
                "whoCanInvite" to "everyone",
                "voiceChangerPreset" to "normal",
                "msgArrivedSoundEnabled" to true,
                "msgArrivedSoundStyle" to "crystal",
                "audiousArrivalSoundEnabled" to true,
                "audiousArrivalSoundStyle" to "aura",
                "automationEnabled" to false,
                "automationScope" to "all_private",
                "automationTargetIds" to emptyList<String>(),
                "automationPersona" to "Reply politely and concisely on my behalf.",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            userRef.set(initialUser).await()
        } else {
            val existingDevices = (userSnap.get("linkedDevices") as? List<*>)
                ?.filterIsInstance<String>()
                .orEmpty()
                .filter { it != "KCHAT Android • Active Now" && !it.endsWith(deviceTagToken) }
            val updatedDevices = (listOf(trustedDeviceLabel) + existingDevices)
                .distinct()
                .take(10)
            if (userSnap.get("linkedDevices") != updatedDevices) {
                userRef.update(
                    mapOf(
                        "linkedDevices" to updatedDevices,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }

        val profileRef = db.collection("profiles").document(uid)
        val profileSnap = profileRef.get().await()
        if (!profileSnap.exists()) {
            val initialProfile = mapOf(
                "userId" to uid,
                "username" to cleanUsername,
                "usernameLower" to cleanUsername.lowercase(),
                "about" to "Current mood · Available",
                "onlineStatus" to true,
                "lastSeenLabel" to "Online",
                "whoCanSendMessages" to "everyone",
                "whoCanViewProfile" to "everyone",
                "whoCanAddToGroups" to "everyone",
                "whoCanInvite" to "everyone",
                "readReceipts" to true,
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
        if (e is Exception) handleError(e, "users/${user.uid}", OperationType.WRITE)
    }

    suspend fun removeLinkedDevice(uid: String, currentDevices: List<String>, deviceToRemove: String): Result<Unit> = runCatching {
        if (!useFirebase) {
            LocalKchatStore.removeLinkedDevice(uid, currentDevices, deviceToRemove)
            return@runCatching
        }
        val next = currentDevices.filter { it != deviceToRemove }.take(10)
        db.collection("users").document(uid).update(
            mapOf(
                "linkedDevices" to next,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }.onFailure { e ->
        if (e is Exception) handleError(e, "users/$uid", OperationType.UPDATE)
    }

    fun initialUserAccount(uid: String): UserAccount? =
        if (!useFirebase) LocalKchatStore.snapshotUserAccount(uid) else null

    fun initialPublicProfiles(): List<PublicProfile> =
        if (!useFirebase) LocalKchatStore.snapshotPublicProfiles() else emptyList()

    fun initialContacts(uid: String): List<ContactEntry> =
        if (!useFirebase) LocalKchatStore.snapshotContacts(uid) else emptyList()

    fun initialPrivateChats(uid: String): List<PrivateChat> =
        if (!useFirebase) LocalKchatStore.snapshotPrivateChats(uid) else emptyList()

    fun initialGroups(uid: String): List<ChatGroup> =
        if (!useFirebase) LocalKchatStore.snapshotGroups(uid) else emptyList()

    fun observeUserAccount(uid: String): Flow<UserAccount?> =
        if (!useFirebase) LocalKchatStore.observeUserAccount(uid)
        else db.collection("users").document(uid).snapshots().map { snap ->
            if (!snap.exists()) null
            else snap.toObject(UserAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }

    fun observePublicProfiles(): Flow<List<PublicProfile>> =
        if (!useFirebase) LocalKchatStore.observePublicProfiles()
        else db.collection("profiles").snapshots().map { qs ->
            qs.documents.mapNotNull { doc ->
                doc.toObject(PublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }.sortedBy { it.usernameLower }
        }

    fun observeContacts(uid: String): Flow<List<ContactEntry>> =
        if (!useFirebase) LocalKchatStore.observeContacts(uid)
        else db.collection("users").document(uid).collection("contacts").snapshots().map { qs ->
            qs.documents.mapNotNull { doc ->
                doc.toObject(ContactEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }.sortedBy { it.contactUsername.lowercase() }
        }

    fun observePrivateChats(uid: String): Flow<List<PrivateChat>> =
        if (!useFirebase) LocalKchatStore.observePrivateChats(uid)
        else db.collection("chats")
            .whereArrayContains("participantUids", uid)
            .snapshots()
            .map { qs ->
                qs.documents.mapNotNull { doc ->
                    doc.toObject(PrivateChat::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
            }

    fun observePrivateMessages(chatId: String, uid: String): Flow<List<PrivateMessage>> =
        if (!useFirebase) LocalKchatStore.observePrivateMessages(chatId, uid)
        else db.collection("chats").document(chatId).collection("messages")
            .whereArrayContains("participantUids", uid)
            .snapshots()
            .map { qs ->
                val now = System.currentTimeMillis()
                qs.documents.mapNotNull { doc ->
                    doc.toObject(PrivateMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.filter { msg ->
                    !msg.hiddenBy.contains(uid) &&
                        (msg.expiresAtMillis == null || msg.expiresAtMillis > now)
                }.sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
            }

    fun observeGroups(uid: String): Flow<List<ChatGroup>> =
        if (!useFirebase) LocalKchatStore.observeGroups(uid)
        else db.collection("groups")
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { qs ->
                qs.documents.mapNotNull { doc ->
                    doc.toObject(ChatGroup::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
            }

    fun observeGroupMessages(groupId: String, uid: String): Flow<List<GroupMessage>> =
        if (!useFirebase) LocalKchatStore.observeGroupMessages(groupId, uid)
        else db.collection("groups").document(groupId).collection("messages")
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { qs ->
                qs.documents.mapNotNull { doc ->
                    doc.toObject(GroupMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
            }

    suspend fun findProfilesByPhoneHashes(hashes: List<String>): Result<Map<String, PublicProfile>> = runCatching {
        if (!useFirebase) return@runCatching emptyMap()
        val unique = hashes.distinct().filter { it.matches(Regex("^[0-9a-f]{64}$")) }
        if (unique.isEmpty()) return@runCatching emptyMap()

        val foundEntries = mutableMapOf<String, PhoneIndexEntry>()
        coroutineScope {
            unique.chunked(20).forEach { chunk ->
                val snaps = chunk.map { hash ->
                    async {
                        runCatching { db.collection("phone_index").document(hash).get().await() }.getOrNull()
                    }
                }.awaitAll()
                snaps.forEach { snap ->
                    if (snap != null && snap.exists()) {
                        snap.toObject(PhoneIndexEntry::class.java)?.let { entry ->
                            foundEntries[snap.id] = entry
                        }
                    }
                }
            }
        }

        val profileCache = mutableMapOf<String, PublicProfile>()
        val targetUids = foundEntries.values.map { it.userId }.distinct()
        coroutineScope {
            targetUids.chunked(20).forEach { uidChunk ->
                val profSnaps = uidChunk.map { uid ->
                    async {
                        runCatching { db.collection("profiles").document(uid).get().await() }.getOrNull()
                    }
                }.awaitAll()
                profSnaps.forEach { snap ->
                    if (snap != null && snap.exists()) {
                        snap.toObject(PublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.let { p ->
                            profileCache[p.userId] = p
                        }
                    }
                }
            }
        }

        buildMap {
            foundEntries.forEach { (hash, entry) ->
                val profile = profileCache[entry.userId] ?: PublicProfile(
                    id = entry.userId,
                    userId = entry.userId,
                    username = entry.username,
                    usernameLower = entry.username.lowercase(),
                    about = entry.about,
                    photoData = entry.photoData
                )
                put(hash, profile)
            }
        }
    }.onFailure { e ->
        if (e is Exception) handleError(e, "phone_index", OperationType.GET)
    }

    suspend fun updateProfile(
        uid: String,
        username: String,
        about: String,
        phoneNumber: String,
        photoData: String? = null,
        clearPhoto: Boolean = false
    ): Result<Unit> = runCatching {
        if (!useFirebase) {
            LocalKchatStore.updateProfile(uid, username, about, phoneNumber, photoData, clearPhoto)
            return@runCatching
        }
        val cleanName = username.trim().take(40).ifBlank { "KCHAT User" }
        val cleanAbout = about.trim().take(500)
        val cleanPhone = phoneNumber.trim().take(30)

        val userRef = db.collection("users").document(uid)
        val profileRef = db.collection("profiles").document(uid)
        val oldPhone = runCatching { userRef.get().await().getString("phoneNumber").orEmpty() }.getOrDefault("")
        val existingPhoto = runCatching { profileRef.get().await().getString("photoData") }.getOrNull()

        userRef.update(
            mapOf(
                "username" to cleanName,
                "about" to cleanAbout,
                "phoneNumber" to cleanPhone,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        val resolvedPhoto = when {
            clearPhoto -> null
            photoData != null -> photoData.take(350_000)
            else -> existingPhoto
        }

        val profileUpdates = mutableMapOf<String, Any>(
            "username" to cleanName,
            "usernameLower" to cleanName.lowercase(),
            "about" to cleanAbout,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (clearPhoto) {
            profileUpdates["photoData"] = FieldValue.delete()
        } else if (photoData != null) {
            profileUpdates["photoData"] = photoData.take(350_000)
        }
        profileRef.update(profileUpdates).await()

        val oldHashes = DeviceContactsHelper.buildPhoneHashes(oldPhone).toSet()
        val newHashes = DeviceContactsHelper.buildPhoneHashes(cleanPhone)
        val staleHashes = oldHashes - newHashes.toSet()

        staleHashes.forEach { h ->
            runCatching { db.collection("phone_index").document(h).delete().await() }
        }
        if (newHashes.isNotEmpty()) {
            val indexPayload = mapOf<String, Any?>(
                "ownerId" to uid,
                "userId" to uid,
                "username" to cleanName,
                "about" to cleanAbout,
                "photoData" to resolvedPhoto,
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            newHashes.forEach { h ->
                db.collection("phone_index").document(h).set(indexPayload).await()
            }
        }
        Unit
    }.onFailure { e ->
        if (e is Exception) handleError(e, "users/$uid", OperationType.UPDATE)
    }

    suspend fun updateOnlinePresence(uid: String, online: Boolean, lastSeenLabel: String = "Online"): Result<Unit> =
        runCatching {
            if (!useFirebase) {
                LocalKchatStore.updateOnlinePresence(uid, online, lastSeenLabel)
                return@runCatching
            }
            db.collection("profiles").document(uid).update(
                mapOf(
                    "onlineStatus" to online,
                    "lastSeenLabel" to lastSeenLabel.take(80),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Unit
        }.onFailure { e ->
            if (e is Exception) handleError(e, "profiles/$uid", OperationType.UPDATE)
        }

    suspend fun updateUserFields(uid: String, updates: Map<String, Any>): Result<Unit> = runCatching {
        if (updates.isEmpty()) return@runCatching
        if (!useFirebase) {
            LocalKchatStore.updateUserFields(uid, updates)
            return@runCatching
        }
        val payload = updates.toMutableMap()
        payload["updatedAt"] = FieldValue.serverTimestamp()
        db.collection("users").document(uid).update(payload).await()

        val publicKeys = setOf("whoCanSendMessages", "whoCanViewProfile", "whoCanAddToGroups", "whoCanInvite", "readReceipts")
        val publicPatch = updates.filterKeys { it in publicKeys }.toMutableMap()
        if (publicPatch.isNotEmpty()) {
            publicPatch["updatedAt"] = FieldValue.serverTimestamp()
            db.collection("profiles").document(uid).update(publicPatch).await()
        }
        Unit
    }.onFailure { e ->
        if (e is Exception) handleError(e, "users/$uid", OperationType.UPDATE)
    }

    suspend fun generateRecoveryHint(uid: String): Result<String> = runCatching {
        if (!useFirebase) return@runCatching LocalKchatStore.generateRecoveryHint(uid)
        val code = "KCHAT-${UUID.randomUUID().toString().take(8).uppercase()}"
        val hint = "Code ending in ${code.takeLast(4)} (saved)"
        db.collection("users").document(uid).update(
            mapOf(
                "recoveryCodeHint" to hint,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        code
    }.onFailure { e ->
        if (e is Exception) handleError(e, "users/$uid", OperationType.UPDATE)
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
        if (!useFirebase) {
            LocalKchatStore.addOrUpdateContact(
                ownerUid, targetProfile, pinned, hidden, muted, favorite, blocked,
                listTag, theme, wallpaper, customWallpaperData, disappearingSeconds
            )
            return@runCatching
        }
        val ref = db.collection("users").document(ownerUid).collection("contacts").document(targetProfile.userId)
        val snap = ref.get().await()
        val cur = if (snap.exists()) {
            snap.toObject(ContactEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        } else null

        if (cur == null) {
            val payload = mapOf<String, Any?>(
                "ownerId" to ownerUid,
                "contactUid" to targetProfile.userId,
                "contactUsername" to targetProfile.username.take(40).ifBlank { "Contact" },
                "contactAbout" to targetProfile.about.take(500),
                "contactPhotoData" to targetProfile.photoData?.take(350_000),
                "pinned" to (pinned ?: false),
                "hidden" to (hidden ?: false),
                "muted" to (muted ?: false),
                "favorite" to (favorite ?: false),
                "blocked" to (blocked ?: false),
                "listTag" to (listTag?.take(40) ?: ""),
                "theme" to (theme?.take(30)?.ifBlank { "default" } ?: "default"),
                "wallpaper" to (wallpaper?.take(80) ?: ""),
                "customWallpaperData" to customWallpaperData?.take(450_000),
                "disappearingSeconds" to (disappearingSeconds ?: 0L).coerceAtLeast(0L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
        } else {
            val patch = mutableMapOf<String, Any?>(
                "contactUsername" to targetProfile.username.take(40).ifBlank { cur.contactUsername.ifBlank { "Contact" } },
                "contactAbout" to targetProfile.about.take(500),
                "contactPhotoData" to (targetProfile.photoData?.take(350_000) ?: cur.contactPhotoData),
                "pinned" to (pinned ?: cur.pinned),
                "hidden" to (hidden ?: cur.hidden),
                "muted" to (muted ?: cur.muted),
                "favorite" to (favorite ?: cur.favorite),
                "blocked" to (blocked ?: cur.blocked),
                "listTag" to (listTag?.take(40) ?: cur.listTag),
                "theme" to (theme?.take(30)?.ifBlank { "default" } ?: cur.theme),
                "wallpaper" to (wallpaper?.take(80) ?: cur.wallpaper),
                "customWallpaperData" to (customWallpaperData?.take(450_000) ?: cur.customWallpaperData),
                "disappearingSeconds" to (disappearingSeconds ?: cur.disappearingSeconds).coerceAtLeast(0L),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.update(patch).await()
        }
        Unit
    }.onFailure { e ->
        if (e is Exception) handleError(e, "users/$ownerUid/contacts/${targetProfile.userId}", OperationType.WRITE)
    }

    suspend fun removeContact(ownerUid: String, contactUid: String): Result<Unit> = runCatching {
        if (!useFirebase) {
            LocalKchatStore.removeContact(ownerUid, contactUid)
            return@runCatching
        }
        db.collection("users").document(ownerUid).collection("contacts").document(contactUid).delete().await()
        Unit
    }.onFailure { e ->
        if (e is Exception) handleError(e, "users/$ownerUid/contacts/$contactUid", OperationType.DELETE)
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
        if (!useFirebase) {
            return@runCatching LocalKchatStore.sendPrivateMessage(
                senderUid, senderName, recipientUid, recipientName, text,
                messageType, mediaData, mediaName, replyTo, disappearingSeconds
            )
        }
        val chatId = deterministicChatId(senderUid, recipientUid)
        val msgId = UUID.randomUUID().toString()
        val pair = listOf(
            senderUid to senderName.take(40).ifBlank { "User" },
            recipientUid to recipientName.take(40).ifBlank { "User" }
        ).sortedBy { it.first }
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

        val chatRef = db.collection("chats").document(chatId)
        val chatSnap = chatRef.get().await()
        if (!chatSnap.exists()) {
            val chatPayload = mapOf<String, Any?>(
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
            ).filterValues { it != null }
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

        val msgPayload = mapOf<String, Any?>(
            "participantUids" to sortedUids,
            "senderId" to senderUid,
            "senderName" to senderName.take(40).ifBlank { "User" },
            "text" to text.take(10_000),
            "messageType" to messageType,
            "mediaData" to mediaData?.take(450_000),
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
        chatRef.collection("messages").document(msgId).set(msgPayload).await()
        chatId
    }.onFailure { e ->
        if (e is Exception) handleError(e, "chats", OperationType.WRITE)
    }

    suspend fun markIncomingMessagesRead(chatId: String, currentUid: String, sendReadReceipts: Boolean): Result<Unit> =
        runCatching {
            if (!useFirebase) {
                LocalKchatStore.markIncomingMessagesRead(chatId, currentUid, sendReadReceipts)
                return@runCatching
            }
            val targetStatus = if (sendReadReceipts) "read" else "delivered"
            val chatRef = db.collection("chats").document(chatId)
            val qs = chatRef.collection("messages")
                .whereArrayContains("participantUids", currentUid)
                .get()
                .await()

            val toUpdate = qs.documents.filter { doc ->
                val senderId = doc.getString("senderId")
                val status = doc.getString("status") ?: "sent"
                senderId != null &&
                    senderId != currentUid &&
                    status != targetStatus &&
                    !(status == "read" && targetStatus == "delivered")
            }

            if (toUpdate.isNotEmpty()) {
                val batch = db.batch()
                toUpdate.forEach { doc ->
                    batch.update(
                        doc.reference,
                        mapOf("status" to targetStatus, "updatedAt" to FieldValue.serverTimestamp())
                    )
                }
                batch.update(
                    chatRef,
                    mapOf("lastMessageStatus" to targetStatus, "updatedAt" to FieldValue.serverTimestamp())
                )
                batch.commit().await()
            }
            Unit
        }.onFailure { e ->
            if (e is Exception) handleError(e, "chats/$chatId/messages", OperationType.UPDATE)
        }

    suspend fun markIncomingMessagesDelivered(chatId: String, currentUid: String): Result<Unit> =
        markIncomingMessagesRead(chatId = chatId, currentUid = currentUid, sendReadReceipts = false)

    suspend fun editPrivateMessage(chatId: String, messageId: String, newText: String): Result<Unit> = runCatching {
        if (!useFirebase) {
            LocalKchatStore.editPrivateMessage(chatId, messageId, newText)
            return@runCatching
        }
        db.collection("chats").document(chatId).collection("messages").document(messageId)
            .update(
                mapOf(
                    "text" to newText.take(10_000),
                    "edited" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        Unit
    }.onFailure { e ->
        if (e is Exception) handleError(e, "chats/$chatId/messages/$messageId", OperationType.UPDATE)
    }

    suspend fun revokePrivateMessage(chatId: String, messageId: String): Result<Unit> = runCatching {
        if (!useFirebase) {
            LocalKchatStore.revokePrivateMessage(chatId, messageId)
            return@runCatching
        }
        val chatRef = db.collection("chats").document(chatId)
        chatRef.collection("messages").document(messageId)
            .update(
                mapOf(
                    "text" to "This message was deleted",
                    "revoked" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        chatRef.update(
            mapOf(
                "lastMessageText" to "This message was deleted",
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }.onFailure { e ->
        if (e is Exception) handleError(e, "chats/$chatId/messages/$messageId", OperationType.UPDATE)
    }

    suspend fun hidePrivateMessageForMe(chatId: String, messageId: String, uid: String): Result<Unit> = runCatching {
        if (!useFirebase) {
            LocalKchatStore.hidePrivateMessageForMe(chatId, messageId, uid)
            return@runCatching
        }
        db.collection("chats").document(chatId).collection("messages").document(messageId)
            .update(
                mapOf(
                    "hiddenBy" to FieldValue.arrayUnion(uid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        Unit
    }.onFailure { e ->
        if (e is Exception) handleError(e, "chats/$chatId/messages/$messageId", OperationType.UPDATE)
    }

    suspend fun togglePinPrivateMessage(chatId: String, message: PrivateMessage): Result<Unit> = runCatching {
        if (!useFirebase) {
            LocalKchatStore.togglePinPrivateMessage(chatId, message)
            return@runCatching
        }
        val nextPin = !message.pinned
        val chatRef = db.collection("chats").document(chatId)
        chatRef.collection("messages").document(message.id)
            .update(mapOf("pinned" to nextPin, "updatedAt" to FieldValue.serverTimestamp()))
            .await()
        chatRef.update(
            mapOf(
                "pinnedMessageId" to if (nextPin) message.id else "",
                "pinnedMessageText" to if (nextPin) message.text.take(300) else "",
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }.onFailure { e ->
        if (e is Exception) handleError(e, "chats/$chatId/messages/${message.id}", OperationType.UPDATE)
    }

    suspend fun toggleStarPrivateMessage(chatId: String, message: PrivateMessage): Result<Unit> = runCatching {
        if (!useFirebase) {
            LocalKchatStore.toggleStarPrivateMessage(chatId, message)
            return@runCatching
        }
        db.collection("chats").document(chatId).collection("messages").document(message.id)
            .update(mapOf("starred" to !message.starred, "updatedAt" to FieldValue.serverTimestamp()))
            .await()
        Unit
    }.onFailure { e ->
        if (e is Exception) handleError(e, "chats/$chatId/messages/${message.id}", OperationType.UPDATE)
    }

    suspend fun clearPrivateChatForMe(chatId: String, uid: String): Result<Unit> = runCatching {
        if (!useFirebase) {
            LocalKchatStore.clearPrivateChatForMe(chatId, uid)
            return@runCatching
        }
        val qs = db.collection("chats").document(chatId).collection("messages")
            .whereArrayContains("participantUids", uid)
            .get()
            .await()
        if (!qs.isEmpty) {
            qs.documents.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { doc ->
                    batch.update(
                        doc.reference,
                        mapOf(
                            "hiddenBy" to FieldValue.arrayUnion(uid),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }
        }
        Unit
    }.onFailure { e ->
        if (e is Exception) handleError(e, "chats/$chatId/messages", OperationType.UPDATE)
    }

    suspend fun fetchPrivateMessagesSnapshot(chatId: String, uid: String): List<PrivateMessage> {
        if (!useFirebase) {
            return LocalKchatStore.snapshotAllPrivateMessages(uid)[chatId].orEmpty()
        }
        return runCatching {
            db.collection("chats").document(chatId).collection("messages")
                .whereArrayContains("participantUids", uid)
                .get()
                .await()
                .documents
                .mapNotNull { it.toObject(PrivateMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .filter { !it.hiddenBy.contains(uid) }
                .sortedBy { it.createdAt?.toDate()?.time ?: 0L }
        }.getOrDefault(emptyList())
    }

    suspend fun fetchGroupMessagesSnapshot(groupId: String, uid: String): List<GroupMessage> {
        if (!useFirebase) {
            return LocalKchatStore.snapshotAllGroupMessages(uid)[groupId].orEmpty()
        }
        return runCatching {
            db.collection("groups").document(groupId).collection("messages")
                .whereArrayContains("memberUids", uid)
                .get()
                .await()
                .documents
                .mapNotNull { it.toObject(GroupMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .sortedBy { it.createdAt?.toDate()?.time ?: 0L }
        }.getOrDefault(emptyList())
    }

    suspend fun archiveAllPrivateChats(uid: String, allProfilesToEnsure: List<PublicProfile>): Result<Unit> = runCatching {
        if (!useFirebase) {
            LocalKchatStore.archiveAllPrivateChats(uid, allProfilesToEnsure)
            return@runCatching
        }
        val contactsCol = db.collection("users").document(uid).collection("contacts")
        val existingSnap = contactsCol.get().await()
        val existingIds = existingSnap.documents.map { it.id }.toSet()
        existingSnap.documents.forEach { doc ->
            doc.reference.update(mapOf("hidden" to true, "updatedAt" to FieldValue.serverTimestamp())).await()
        }
        allProfilesToEnsure.forEach { prof ->
            if (prof.userId != uid && !existingIds.contains(prof.userId)) {
                addOrUpdateContact(ownerUid = uid, targetProfile = prof, hidden = true)
            }
        }
        Unit
    }.onFailure { e ->
        if (e is Exception) handleError(e, "users/$uid/contacts", OperationType.WRITE)
    }

    suspend fun clearAllPrivateChats(uid: String, chatIds: List<String>): Result<Unit> = runCatching {
        if (!useFirebase) {
            LocalKchatStore.clearAllPrivateChatsForMe(uid)
            return@runCatching
        }
        chatIds.forEach { chatId ->
            clearPrivateChatForMe(chatId, uid)
            runCatching {
                db.collection("chats").document(chatId).update(
                    mapOf(
                        "lastMessageText" to "",
                        "lastMessageType" to "text",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }
        Unit
    }.onFailure { e ->
        if (e is Exception) handleError(e, "chats", OperationType.UPDATE)
    }

    suspend fun deleteAllPrivateChats(uid: String, chatIds: List<String>, nonBlockedContactUids: List<String>): Result<Unit> = runCatching {
        if (!useFirebase) {
            LocalKchatStore.deleteAllChatsForUser(uid)
            return@runCatching
        }
        chatIds.forEach { chatId ->
            clearPrivateChatForMe(chatId, uid)
            runCatching {
                db.collection("chats").document(chatId).delete().await()
            }
        }
        nonBlockedContactUids.forEach { peerUid ->
            runCatching {
                db.collection("users").document(uid).collection("contacts").document(peerUid).delete().await()
            }
        }
        Unit
    }.onFailure { e ->
        if (e is Exception) handleError(e, "chats", OperationType.DELETE)
    }

    suspend fun importBackupBundle(uid: String, myName: String, bundle: KchatChatBackupBundle): Result<Unit> = runCatching {
        if (!useFirebase) {
            LocalKchatStore.importBackupBundle(uid, bundle)
            return@runCatching
        }
        bundle.contacts.forEach { cDto ->
            if (cDto.contactUid.isNotBlank() && cDto.contactUid != uid) {
                val prof = PublicProfile(
                    id = cDto.contactUid,
                    userId = cDto.contactUid,
                    username = cDto.contactUsername.ifBlank { "Contact" },
                    usernameLower = cDto.contactUsername.lowercase(),
                    about = cDto.contactAbout,
                    photoData = cDto.contactPhotoData
                )
                addOrUpdateContact(
                    ownerUid = uid,
                    targetProfile = prof,
                    pinned = cDto.pinned,
                    hidden = cDto.hidden,
                    muted = cDto.muted,
                    favorite = cDto.favorite,
                    blocked = cDto.blocked,
                    listTag = cDto.listTag,
                    theme = cDto.theme,
                    wallpaper = cDto.wallpaper,
                    customWallpaperData = cDto.customWallpaperData,
                    disappearingSeconds = cDto.disappearingSeconds
                )
            }
        }
        val oldOwner = bundle.ownerUid
        bundle.privateChats.forEach { chatDto ->
            val mappedUids = if (oldOwner.isNotBlank() && oldOwner != uid) {
                chatDto.participantUids.map { if (it == oldOwner) uid else it }.sorted()
            } else chatDto.participantUids
            if (!mappedUids.contains(uid) || mappedUids.size < 2) return@forEach
            val newChatId = deterministicChatId(mappedUids[0], mappedUids[1])
            val chatRef = db.collection("chats").document(newChatId)
            val snap = runCatching { chatRef.get().await() }.getOrNull()
            if (snap == null || !snap.exists()) {
                val payload = mapOf(
                    "participantUids" to mappedUids,
                    "participantNames" to chatDto.participantNames.ifEmpty { listOf(myName, "Contact") },
                    "lastMessageText" to chatDto.lastMessageText.take(500),
                    "lastMessageType" to (chatDto.lastMessageType ?: "text"),
                    "lastMessageSenderId" to (if (chatDto.lastMessageSenderId == oldOwner) uid else chatDto.lastMessageSenderId).ifBlank { uid },
                    "lastMessageSenderName" to chatDto.lastMessageSenderName.ifBlank { myName },
                    "lastMessageStatus" to chatDto.lastMessageStatus.ifBlank { "sent" },
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                runCatching { chatRef.set(payload).await() }
            }
            bundle.privateMessages[chatDto.id].orEmpty().forEach { mDto ->
                val sender = if (oldOwner.isNotBlank() && oldOwner != uid && mDto.senderId == oldOwner) uid else mDto.senderId
                if (sender == uid) {
                    val mPayload = mapOf<String, Any?>(
                        "participantUids" to mappedUids,
                        "senderId" to uid,
                        "senderName" to mDto.senderName.ifBlank { myName },
                        "text" to mDto.text.take(10_000),
                        "messageType" to mDto.messageType,
                        "mediaData" to mDto.mediaData?.take(450_000),
                        "mediaName" to mDto.mediaName?.take(150),
                        "status" to mDto.status.ifBlank { "sent" },
                        "pinned" to mDto.pinned,
                        "starred" to mDto.starred,
                        "edited" to mDto.edited,
                        "revoked" to mDto.revoked,
                        "hiddenBy" to emptyList<String>(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ).filterValues { it != null }
                    runCatching { chatRef.collection("messages").document(mDto.id).set(mPayload).await() }
                }
            }
        }
        Unit
    }.onFailure { e ->
        if (e is Exception) handleError(e, "backup_import", OperationType.WRITE)
    }

    suspend fun createGroup(
        creatorUid: String,
        creatorName: String,
        groupName: String,
        members: List<PublicProfile>
    ): Result<String> = runCatching {
        if (!useFirebase) return@runCatching LocalKchatStore.createGroup(creatorUid, creatorName, groupName, members)
        val cleanName = groupName.trim().take(40)
        require(cleanName.length >= 2) { "Group name must be at least 2 characters" }
        val groupId = UUID.randomUUID().toString()
        val distinctMembers = members.filter { it.userId != creatorUid }.take(4999)
        val memberUids = listOf(creatorUid) + distinctMembers.map { it.userId }
        val memberNames = listOf(creatorName.take(40).ifBlank { "Creator" }) +
            distinctMembers.map { it.username.take(40).ifBlank { "Member" } }

        val payload = mapOf(
            "name" to cleanName,
            "description" to "",
            "creatorId" to creatorUid,
            "memberUids" to memberUids,
            "memberNames" to memberNames,
            "lastMessageText" to "Group created",
            "lastMessageSenderName" to creatorName.take(40),
            "theme" to "default",
            "wallpaper" to "",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        db.collection("groups").document(groupId).set(payload).await()
        groupId
    }.onFailure { e ->
        if (e is Exception) handleError(e, "groups", OperationType.CREATE)
    }

    suspend fun updateGroupDetails(groupId: String, name: String, description: String): Result<Unit> = runCatching {
        if (!useFirebase) {
            LocalKchatStore.updateGroupDetails(groupId, name, description)
            return@runCatching
        }
        val cleanName = name.trim().take(40)
        require(cleanName.length >= 2) { "Group name must be at least 2 characters" }
        db.collection("groups").document(groupId).update(
            mapOf(
                "name" to cleanName,
                "description" to description.trim().take(300),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }.onFailure { e ->
        if (e is Exception) handleError(e, "groups/$groupId", OperationType.UPDATE)
    }

    suspend fun addMembersToGroup(group: ChatGroup, newMembers: List<PublicProfile>): Result<Unit> = runCatching {
        if (!useFirebase) {
            LocalKchatStore.addMembersToGroup(group, newMembers)
            return@runCatching
        }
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
        if (e is Exception) handleError(e, "groups/${group.id}", OperationType.UPDATE)
    }

    suspend fun startOrJoinGroupVoiceChat(group: ChatGroup, uid: String, starterName: String): Result<Unit> = runCatching {
        if (!useFirebase) {
            LocalKchatStore.startOrJoinGroupVoiceChat(group, uid, starterName)
            return@runCatching
        }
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
        if (e is Exception) handleError(e, "groups/${group.id}", OperationType.UPDATE)
    }

    suspend fun leaveGroupVoiceChat(group: ChatGroup, uid: String): Result<Unit> = runCatching {
        if (!useFirebase) {
            LocalKchatStore.leaveGroupVoiceChat(group, uid)
            return@runCatching
        }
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
        if (e is Exception) handleError(e, "groups/${group.id}", OperationType.UPDATE)
    }

    suspend fun updateGroupTheme(groupId: String, theme: String, wallpaper: String): Result<Unit> = runCatching {
        if (!useFirebase) {
            LocalKchatStore.updateGroupTheme(groupId, theme, wallpaper)
            return@runCatching
        }
        db.collection("groups").document(groupId).update(
            mapOf(
                "theme" to theme.take(30).ifBlank { "default" },
                "wallpaper" to wallpaper.take(80),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }.onFailure { e ->
        if (e is Exception) handleError(e, "groups/$groupId", OperationType.UPDATE)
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
        if (!useFirebase) {
            LocalKchatStore.sendGroupMessage(group, senderUid, senderName, text, messageType, mediaData, mediaName, replyTo)
            return@runCatching
        }
        val msgId = UUID.randomUUID().toString()
        val preview = when (messageType) {
            "image" -> if (text.isNotBlank()) "Photo · ${text.take(80)}" else "Photo"
            "voice" -> "Voice message"
            "document" -> "Document · ${(mediaName ?: "file").take(60)}"
            else -> text.take(450)
        }
        val groupRef = db.collection("groups").document(group.id)
        val msgPayload = mapOf<String, Any?>(
            "memberUids" to group.memberUids.take(5000),
            "senderId" to senderUid,
            "senderName" to senderName.take(40).ifBlank { "Member" },
            "text" to text.take(10_000),
            "messageType" to messageType,
            "mediaData" to mediaData?.take(450_000),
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
        groupRef.collection("messages").document(msgId).set(msgPayload).await()
        groupRef.update(
            mapOf(
                "lastMessageText" to preview.take(500),
                "lastMessageSenderName" to senderName.take(40).ifBlank { "Member" },
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }.onFailure { e ->
        if (e is Exception) handleError(e, "groups/${group.id}/messages", OperationType.WRITE)
    }

    suspend fun editGroupMessage(groupId: String, messageId: String, newText: String): Result<Unit> = runCatching {
        if (!useFirebase) {
            LocalKchatStore.editGroupMessage(groupId, messageId, newText)
            return@runCatching
        }
        db.collection("groups").document(groupId).collection("messages").document(messageId)
            .update(
                mapOf(
                    "text" to newText.take(10_000),
                    "edited" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        Unit
    }.onFailure { e ->
        if (e is Exception) handleError(e, "groups/$groupId/messages/$messageId", OperationType.UPDATE)
    }

    suspend fun revokeGroupMessage(groupId: String, messageId: String): Result<Unit> = runCatching {
        if (!useFirebase) {
            LocalKchatStore.revokeGroupMessage(groupId, messageId)
            return@runCatching
        }
        db.collection("groups").document(groupId).collection("messages").document(messageId)
            .update(
                mapOf(
                    "text" to "This message was deleted",
                    "revoked" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        Unit
    }.onFailure { e ->
        if (e is Exception) handleError(e, "groups/$groupId/messages/$messageId", OperationType.UPDATE)
    }

    suspend fun togglePinGroupMessage(groupId: String, message: GroupMessage): Result<Unit> = runCatching {
        if (!useFirebase) {
            LocalKchatStore.togglePinGroupMessage(groupId, message)
            return@runCatching
        }
        val nextPin = !message.pinned
        val grpRef = db.collection("groups").document(groupId)
        grpRef.collection("messages").document(message.id)
            .update(mapOf("pinned" to nextPin, "updatedAt" to FieldValue.serverTimestamp()))
            .await()
        grpRef.update(
            mapOf(
                "pinnedMessageText" to if (nextPin) message.text.take(300) else "",
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }.onFailure { e ->
        if (e is Exception) handleError(e, "groups/$groupId/messages/${message.id}", OperationType.UPDATE)
    }

    suspend fun toggleStarGroupMessage(groupId: String, message: GroupMessage): Result<Unit> = runCatching {
        if (!useFirebase) {
            LocalKchatStore.toggleStarGroupMessage(groupId, message)
            return@runCatching
        }
        db.collection("groups").document(groupId).collection("messages").document(message.id)
            .update(mapOf("starred" to !message.starred, "updatedAt" to FieldValue.serverTimestamp()))
            .await()
        Unit
    }.onFailure { e ->
        if (e is Exception) handleError(e, "groups/$groupId/messages/${message.id}", OperationType.UPDATE)
    }

    suspend fun deleteAccountData(uid: String): Result<Unit> = runCatching {
        if (!useFirebase) {
            LocalKchatStore.deleteAccountData(uid)
            return@runCatching
        }
        val userRef = db.collection("users").document(uid)
        val phone = runCatching { userRef.get().await().getString("phoneNumber").orEmpty() }.getOrDefault("")
        DeviceContactsHelper.buildPhoneHashes(phone).forEach { hash ->
            runCatching { db.collection("phone_index").document(hash).delete().await() }
        }
        runCatching {
            val contactsQs = userRef.collection("contacts").get().await()
            contactsQs.documents.forEach { it.reference.delete().await() }
        }
        runCatching {
            val memQs = userRef.collection("ai_memories").get().await()
            memQs.documents.forEach { it.reference.delete().await() }
        }
        runCatching {
            val convQs = userRef.collection("ai_conversations").get().await()
            convQs.documents.forEach { c ->
                val msgs = c.reference.collection("messages").get().await()
                msgs.documents.forEach { it.reference.delete().await() }
                c.reference.delete().await()
            }
        }
        runCatching { db.collection("profiles").document(uid).delete().await() }
        userRef.delete().await()
        Unit
    }.onFailure { e ->
        if (e is Exception) handleError(e, "users/$uid", OperationType.DELETE)
    }
}
