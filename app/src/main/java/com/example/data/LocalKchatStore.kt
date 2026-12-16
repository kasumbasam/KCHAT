package com.example.data

import android.content.Context
import com.example.auth.KchatAuthUser
import com.example.util.KchatChatBackupBundle
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.util.UUID

/**
 * Local device data store used when Firebase is not configured.
 * Hydrates synchronously from disk and persists all chats, groups, contacts,
 * calls, stories, channels, and AI history across app closes.
 */
object LocalKchatStore {
    private fun nowTs(): Timestamp = Timestamp.now()

    @Volatile
    private var appContext: Context? = null
    @Volatile
    private var hydrated = false

    private val users = MutableStateFlow<Map<String, UserAccount>>(emptyMap())
    private val profiles = MutableStateFlow(seedProfiles())
    private val contactsByOwner = MutableStateFlow<Map<String, Map<String, ContactEntry>>>(emptyMap())
    private val privateChats = MutableStateFlow<Map<String, PrivateChat>>(emptyMap())
    private val privateMessages = MutableStateFlow<Map<String, List<PrivateMessage>>>(emptyMap())
    private val groups = MutableStateFlow<Map<String, ChatGroup>>(emptyMap())
    private val groupMessages = MutableStateFlow<Map<String, List<GroupMessage>>>(emptyMap())
    private val calls = MutableStateFlow<Map<String, CallRecord>>(emptyMap())
    private val stories = MutableStateFlow<Map<String, StoryItem>>(seedStories())
    private val storyReplies = MutableStateFlow<Map<String, List<StoryReply>>>(emptyMap())
    private val channels = MutableStateFlow<Map<String, ChannelItem>>(seedChannels())
    private val aiConversations = MutableStateFlow<Map<String, Map<String, AiConversation>>>(emptyMap())
    private val aiMessages = MutableStateFlow<Map<String, Map<String, List<AiMessage>>>>(emptyMap())
    private val aiMemories = MutableStateFlow<Map<String, List<AiMemory>>>(emptyMap())

    @Synchronized
    fun init(context: Context) {
        val ctx = context.applicationContext
        appContext = ctx
        if (hydrated) return
        hydrated = true
        val snapshot = LocalKchatPersistence.load(ctx) ?: return
        users.value = snapshot.users.mapValues { it.value.toModel() }
        if (snapshot.profiles.isNotEmpty()) {
            profiles.value = snapshot.profiles.mapValues { it.value.toModel() }
        }
        contactsByOwner.value = snapshot.contactsByOwner.mapValues { (_, m) -> m.mapValues { it.value.toModel() } }
        privateChats.value = snapshot.privateChats.mapValues { it.value.toModel() }
        privateMessages.value = snapshot.privateMessages.mapValues { (_, list) -> list.map { it.toModel() } }
        groups.value = snapshot.groups.mapValues { it.value.toModel() }
        groupMessages.value = snapshot.groupMessages.mapValues { (_, list) -> list.map { it.toModel() } }
        calls.value = snapshot.calls.mapValues { it.value.toModel() }
        if (snapshot.stories.isNotEmpty()) {
            stories.value = snapshot.stories.mapValues { it.value.toModel() }
        }
        storyReplies.value = snapshot.storyReplies.mapValues { (_, list) -> list.map { it.toModel() } }
        if (snapshot.channels.isNotEmpty()) {
            channels.value = snapshot.channels.mapValues { it.value.toModel() }
        }
        aiConversations.value = snapshot.aiConversations.mapValues { (_, m) -> m.mapValues { it.value.toModel() } }
        aiMessages.value = snapshot.aiMessages.mapValues { (_, m) -> m.mapValues { (_, list) -> list.map { it.toModel() } } }
        aiMemories.value = snapshot.aiMemories.mapValues { (_, list) -> list.map { it.toModel() } }
    }

    private fun persistAsync() {
        val ctx = appContext ?: return
        val snapshot = LocalKchatSnapshot(
            users = users.value.mapValues { it.value.toDto() },
            profiles = profiles.value.mapValues { it.value.toDto() },
            contactsByOwner = contactsByOwner.value.mapValues { (_, m) -> m.mapValues { it.value.toDto() } },
            privateChats = privateChats.value.mapValues { it.value.toDto() },
            privateMessages = privateMessages.value.mapValues { (_, list) -> list.map { it.toDto() } },
            groups = groups.value.mapValues { it.value.toDto() },
            groupMessages = groupMessages.value.mapValues { (_, list) -> list.map { it.toDto() } },
            calls = calls.value.mapValues { it.value.toDto() },
            stories = stories.value.mapValues { it.value.toDto() },
            storyReplies = storyReplies.value.mapValues { (_, list) -> list.map { it.toDto() } },
            channels = channels.value.mapValues { it.value.toDto() },
            aiConversations = aiConversations.value.mapValues { (_, m) -> m.mapValues { it.value.toDto() } },
            aiMessages = aiMessages.value.mapValues { (_, m) -> m.mapValues { (_, list) -> list.map { it.toDto() } } },
            aiMemories = aiMemories.value.mapValues { (_, list) -> list.map { it.toDto() } }
        )
        LocalKchatPersistence.saveAsync(ctx, snapshot)
    }

    private fun seedProfiles(): Map<String, PublicProfile> {
        val ts = nowTs()
        return listOf(
            PublicProfile(
                id = "demo_alex",
                userId = "demo_alex",
                username = "Alex Rivera",
                usernameLower = "alex rivera",
                about = "Building cool apps · Available",
                onlineStatus = true,
                lastSeenLabel = "Online",
                createdAt = ts,
                updatedAt = ts
            ),
            PublicProfile(
                id = "demo_maya",
                userId = "demo_maya",
                username = "Maya Chen",
                usernameLower = "maya chen",
                about = "Design & photography",
                onlineStatus = true,
                lastSeenLabel = "Online",
                createdAt = ts,
                updatedAt = ts
            ),
            PublicProfile(
                id = "demo_sam",
                userId = "demo_sam",
                username = "Sam Patel",
                usernameLower = "sam patel",
                about = "Coffee & code",
                onlineStatus = false,
                lastSeenLabel = "Last seen recently",
                createdAt = ts,
                updatedAt = ts
            )
        ).associateBy { it.userId }
    }

    private fun seedStories(): Map<String, StoryItem> {
        val ts = nowTs()
        val exp = System.currentTimeMillis() + 24L * 3600_000L
        return mapOf(
            "story_demo_1" to StoryItem(
                id = "story_demo_1",
                authorId = "demo_alex",
                authorName = "Alex Rivera",
                storyType = "text",
                text = "Welcome to KCHAT! Running in local preview mode.",
                backgroundColor = 0xFF063B46,
                audience = "all_contacts",
                visibleToUids = listOf("demo_alex"),
                expiresAtMillis = exp,
                createdAt = ts,
                updatedAt = ts
            )
        )
    }

    private fun seedChannels(): Map<String, ChannelItem> {
        val ts = nowTs()
        return mapOf(
            "channel_kchat_updates" to ChannelItem(
                id = "channel_kchat_updates",
                name = "KCHAT Announcements",
                description = "Product updates, tips, and release highlights.",
                creatorId = "demo_alex",
                creatorName = "Alex Rivera",
                publicChannel = true,
                followerUids = listOf("demo_alex", "demo_maya"),
                followerCount = 2L,
                lastUpdateText = "Local preview mode active — enable Firebase for real-time cloud sync.",
                createdAt = ts,
                updatedAt = ts
            )
        )
    }

    @Synchronized
    fun ensureUserInitialized(user: KchatAuthUser, trustedDeviceLabel: String) {
        val uid = user.uid
        val cleanPhone = user.phoneNumber?.trim()?.take(30).orEmpty()
        val rawName = user.displayName?.trim().takeIf { !it.isNullOrBlank() }
            ?: cleanPhone.takeIf { it.isNotBlank() }
            ?: "KCHAT User"
        val cleanName = rawName.take(40)
        val ts = nowTs()

        val existingUser = users.value[uid]
        if (existingUser == null) {
            users.value = users.value + (uid to UserAccount(
                id = uid,
                userId = uid,
                username = cleanName,
                phoneNumber = cleanPhone,
                linkedDevices = listOf(trustedDeviceLabel),
                createdAt = ts,
                updatedAt = ts
            ))
        } else {
            val updatedDevices = (listOf(trustedDeviceLabel) + existingUser.linkedDevices).distinct().take(10)
            val updatedPhone = existingUser.phoneNumber.ifBlank { cleanPhone }
            users.value = users.value + (uid to existingUser.copy(
                phoneNumber = updatedPhone,
                linkedDevices = updatedDevices,
                updatedAt = ts
            ))
        }

        val existingProfile = profiles.value[uid]
        if (existingProfile == null) {
            profiles.value = profiles.value + (uid to PublicProfile(
                id = uid,
                userId = uid,
                username = cleanName,
                usernameLower = cleanName.lowercase(),
                onlineStatus = true,
                lastSeenLabel = "Online",
                createdAt = ts,
                updatedAt = ts
            ))
        } else {
            profiles.value = profiles.value + (uid to existingProfile.copy(
                onlineStatus = true,
                lastSeenLabel = "Online",
                updatedAt = ts
            ))
        }

        // Seed initial contacts, chat, and group once per user
        if (contactsByOwner.value[uid] == null) {
            val alex = profiles.value["demo_alex"]
            val maya = profiles.value["demo_maya"]
            val initialContacts = buildMap {
                if (alex != null && alex.userId != uid) {
                    put(alex.userId, ContactEntry(
                        id = alex.userId,
                        ownerId = uid,
                        contactUid = alex.userId,
                        contactUsername = alex.username,
                        contactAbout = alex.about,
                        createdAt = ts,
                        updatedAt = ts
                    ))
                }
                if (maya != null && maya.userId != uid) {
                    put(maya.userId, ContactEntry(
                        id = maya.userId,
                        ownerId = uid,
                        contactUid = maya.userId,
                        contactUsername = maya.username,
                        contactAbout = maya.about,
                        createdAt = ts,
                        updatedAt = ts
                    ))
                }
            }
            contactsByOwner.value = contactsByOwner.value + (uid to initialContacts)

            if (alex != null && alex.userId != uid) {
                val chatId = KchatRepository.deterministicChatId(uid, alex.userId)
                if (!privateChats.value.containsKey(chatId)) {
                    val welcomeMsg = PrivateMessage(
                        id = "welcome_${uid}_${alex.userId}",
                        participantUids = listOf(uid, alex.userId).sorted(),
                        senderId = alex.userId,
                        senderName = alex.username,
                        text = "Hey! Welcome to KCHAT local preview mode. Messages here are stored in memory.",
                        status = "read",
                        createdAt = ts,
                        updatedAt = ts
                    )
                    privateChats.value = privateChats.value + (chatId to PrivateChat(
                        id = chatId,
                        participantUids = listOf(uid, alex.userId).sorted(),
                        participantNames = listOf(cleanName, alex.username),
                        lastMessageText = welcomeMsg.text,
                        lastMessageType = "text",
                        lastMessageSenderId = alex.userId,
                        lastMessageSenderName = alex.username,
                        lastMessageStatus = "read",
                        createdAt = ts,
                        updatedAt = ts
                    ))
                    privateMessages.value = privateMessages.value + (chatId to listOf(welcomeMsg))
                }
            }

            // Ensure demo story is visible to this user
            stories.value = stories.value.mapValues { (_, st) ->
                if (st.audience == "all_contacts" && !st.visibleToUids.contains(uid)) {
                    st.copy(visibleToUids = st.visibleToUids + uid)
                } else st
            }
        }
        persistAsync()
    }

    fun removeLinkedDevice(uid: String, currentDevices: List<String>, deviceToRemove: String) {
        val next = currentDevices.filter { it != deviceToRemove }.take(10)
        users.value[uid]?.let { cur ->
            users.value = users.value + (uid to cur.copy(linkedDevices = next, updatedAt = nowTs()))
            persistAsync()
        }
    }

    fun snapshotUserAccount(uid: String): UserAccount? = users.value[uid]
    fun snapshotPublicProfiles(): List<PublicProfile> = profiles.value.values.sortedBy { it.usernameLower }
    fun snapshotContacts(uid: String): List<ContactEntry> =
        contactsByOwner.value[uid].orEmpty().values.sortedBy { it.contactUsername.lowercase() }
    fun snapshotPrivateChats(uid: String): List<PrivateChat> =
        privateChats.value.values.filter { it.participantUids.contains(uid) }
            .sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
    fun snapshotGroups(uid: String): List<ChatGroup> =
        groups.value.values.filter { it.memberUids.contains(uid) }
            .sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
    fun snapshotCalls(uid: String): List<CallRecord> =
        calls.value.values.filter { it.participantUids.contains(uid) }
            .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
    fun snapshotStories(uid: String): List<StoryItem> {
        val now = System.currentTimeMillis()
        return stories.value.values.filter { it.visibleToUids.contains(uid) && it.expiresAtMillis > now }
            .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
    }
    fun snapshotChannels(): List<ChannelItem> =
        channels.value.values.filter { it.publicChannel }.sortedByDescending { it.followerCount }
    fun snapshotAiConversations(uid: String): List<AiConversation> =
        aiConversations.value[uid].orEmpty().values.sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
    fun snapshotAiMemories(uid: String): List<AiMemory> =
        aiMemories.value[uid].orEmpty().sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }

    fun observeUserAccount(uid: String): Flow<UserAccount?> = users.map { it[uid] }

    fun observePublicProfiles(): Flow<List<PublicProfile>> =
        profiles.map { map -> map.values.sortedBy { it.usernameLower } }

    fun observeContacts(uid: String): Flow<List<ContactEntry>> =
        contactsByOwner.map { map ->
            map[uid].orEmpty().values.sortedBy { it.contactUsername.lowercase() }
        }

    fun observePrivateChats(uid: String): Flow<List<PrivateChat>> =
        privateChats.map { map ->
            map.values.filter { it.participantUids.contains(uid) }
                .sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
        }

    fun observePrivateMessages(chatId: String, uid: String): Flow<List<PrivateMessage>> =
        privateMessages.map { map ->
            val now = System.currentTimeMillis()
            map[chatId].orEmpty().filter { msg ->
                msg.participantUids.contains(uid) &&
                    !msg.hiddenBy.contains(uid) &&
                    (msg.expiresAtMillis == null || msg.expiresAtMillis > now)
            }.sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
        }

    fun observeGroups(uid: String): Flow<List<ChatGroup>> =
        groups.map { map ->
            map.values.filter { it.memberUids.contains(uid) }
                .sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
        }

    fun observeGroupMessages(groupId: String, uid: String): Flow<List<GroupMessage>> =
        groupMessages.map { map ->
            map[groupId].orEmpty().filter { it.memberUids.contains(uid) }
                .sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
        }

    fun updateProfile(
        uid: String,
        username: String,
        about: String,
        phoneNumber: String,
        photoData: String?,
        clearPhoto: Boolean
    ) {
        val cleanName = username.trim().take(40).ifBlank { "KCHAT User" }
        val cleanAbout = about.trim().take(500)
        val cleanPhone = phoneNumber.trim().take(30)
        val ts = nowTs()
        users.value[uid]?.let { cur ->
            users.value = users.value + (uid to cur.copy(
                username = cleanName,
                about = cleanAbout,
                phoneNumber = cleanPhone,
                updatedAt = ts
            ))
        }
        profiles.value[uid]?.let { cur ->
            val resolvedPhoto = when {
                clearPhoto -> null
                photoData != null -> photoData.take(350_000)
                else -> cur.photoData
            }
            profiles.value = profiles.value + (uid to cur.copy(
                username = cleanName,
                usernameLower = cleanName.lowercase(),
                about = cleanAbout,
                photoData = resolvedPhoto,
                updatedAt = ts
            ))
        }
        persistAsync()
    }

    fun updateOnlinePresence(uid: String, online: Boolean, lastSeenLabel: String) {
        profiles.value[uid]?.let { cur ->
            profiles.value = profiles.value + (uid to cur.copy(
                onlineStatus = online,
                lastSeenLabel = lastSeenLabel.take(80),
                updatedAt = nowTs()
            ))
            persistAsync()
        }
    }

    @Suppress("UNCHECKED_CAST")
    fun updateUserFields(uid: String, updates: Map<String, Any>) {
        val cur = users.value[uid] ?: return
        val ts = nowTs()
        var next = cur.copy(updatedAt = ts)
        updates.forEach { (k, v) ->
            next = when (k) {
                "theme" -> next.copy(theme = v as? String ?: next.theme)
                "font" -> next.copy(font = v as? String ?: next.font)
                "dndMode" -> next.copy(dndMode = v as? Boolean ?: next.dndMode)
                "storyExpiryHours" -> next.copy(storyExpiryHours = (v as? Number)?.toLong() ?: next.storyExpiryHours)
                "privacyLastSeen" -> next.copy(privacyLastSeen = v as? String ?: next.privacyLastSeen)
                "privacyOnline" -> next.copy(privacyOnline = v as? String ?: next.privacyOnline)
                "privacyPhoto" -> next.copy(privacyPhoto = v as? String ?: next.privacyPhoto)
                "privacyAbout" -> next.copy(privacyAbout = v as? String ?: next.privacyAbout)
                "readReceipts" -> next.copy(readReceipts = v as? Boolean ?: next.readReceipts)
                "deliveryReceipts" -> next.copy(deliveryReceipts = v as? Boolean ?: next.deliveryReceipts)
                "antiRevoke" -> next.copy(antiRevoke = v as? Boolean ?: next.antiRevoke)
                "defaultDisappearingSeconds" -> next.copy(defaultDisappearingSeconds = (v as? Number)?.toLong() ?: next.defaultDisappearingSeconds)
                "customLists" -> next.copy(customLists = (v as? List<*>)?.filterIsInstance<String>() ?: next.customLists)
                "recoveryCodeHint" -> next.copy(recoveryCodeHint = v as? String ?: next.recoveryCodeHint)
                "lastBackupText" -> next.copy(lastBackupText = v as? String ?: next.lastBackupText)
                "language" -> next.copy(language = v as? String ?: next.language)
                "appIcon" -> next.copy(appIcon = v as? String ?: next.appIcon)
                "inAppBrowserEnabled" -> next.copy(inAppBrowserEnabled = v as? Boolean ?: next.inAppBrowserEnabled)
                "whoCanSendMessages" -> next.copy(whoCanSendMessages = v as? String ?: next.whoCanSendMessages)
                "whoCanViewProfile" -> next.copy(whoCanViewProfile = v as? String ?: next.whoCanViewProfile)
                "whoCanAddToGroups" -> next.copy(whoCanAddToGroups = v as? String ?: next.whoCanAddToGroups)
                "whoCanInvite" -> next.copy(whoCanInvite = v as? String ?: next.whoCanInvite)
                "voiceChangerPreset" -> next.copy(voiceChangerPreset = v as? String ?: next.voiceChangerPreset)
                "msgArrivedSoundEnabled" -> next.copy(msgArrivedSoundEnabled = v as? Boolean ?: next.msgArrivedSoundEnabled)
                "msgArrivedSoundStyle" -> next.copy(msgArrivedSoundStyle = v as? String ?: next.msgArrivedSoundStyle)
                "audiousArrivalSoundEnabled" -> next.copy(audiousArrivalSoundEnabled = v as? Boolean ?: next.audiousArrivalSoundEnabled)
                "audiousArrivalSoundStyle" -> next.copy(audiousArrivalSoundStyle = v as? String ?: next.audiousArrivalSoundStyle)
                "automationEnabled" -> next.copy(automationEnabled = v as? Boolean ?: next.automationEnabled)
                "automationScope" -> next.copy(automationScope = v as? String ?: next.automationScope)
                "automationTargetIds" -> next.copy(automationTargetIds = (v as? List<*>)?.filterIsInstance<String>() ?: next.automationTargetIds)
                "automationPersona" -> next.copy(automationPersona = v as? String ?: next.automationPersona)
                else -> next
            }
        }
        users.value = users.value + (uid to next)
        (updates["readReceipts"] as? Boolean)?.let { rr ->
            profiles.value[uid]?.let { prof ->
                profiles.value = profiles.value + (uid to prof.copy(readReceipts = rr, updatedAt = ts))
            }
        }
        persistAsync()
    }

    fun generateRecoveryHint(uid: String): String {
        val code = "KCHAT-${UUID.randomUUID().toString().take(8).uppercase()}"
        val hint = "Code ending in ${code.takeLast(4)} (saved)"
        users.value[uid]?.let { cur ->
            users.value = users.value + (uid to cur.copy(recoveryCodeHint = hint, updatedAt = nowTs()))
            persistAsync()
        }
        return code
    }

    fun addOrUpdateContact(
        ownerUid: String,
        targetProfile: PublicProfile,
        pinned: Boolean?,
        hidden: Boolean?,
        muted: Boolean?,
        favorite: Boolean?,
        blocked: Boolean?,
        listTag: String?,
        theme: String?,
        wallpaper: String?,
        customWallpaperData: String?,
        disappearingSeconds: Long?
    ) {
        val ownerMap = contactsByOwner.value[ownerUid].orEmpty()
        val cur = ownerMap[targetProfile.userId]
        val ts = nowTs()
        val updated = if (cur == null) {
            ContactEntry(
                id = targetProfile.userId,
                ownerId = ownerUid,
                contactUid = targetProfile.userId,
                contactUsername = targetProfile.username.take(40).ifBlank { "Contact" },
                contactAbout = targetProfile.about.take(500),
                contactPhotoData = targetProfile.photoData?.take(350_000),
                pinned = pinned ?: false,
                hidden = hidden ?: false,
                muted = muted ?: false,
                favorite = favorite ?: false,
                blocked = blocked ?: false,
                listTag = listTag?.take(40) ?: "",
                theme = theme?.take(30)?.ifBlank { "default" } ?: "default",
                wallpaper = wallpaper?.take(80) ?: "",
                customWallpaperData = customWallpaperData?.take(450_000),
                disappearingSeconds = (disappearingSeconds ?: 0L).coerceAtLeast(0L),
                createdAt = ts,
                updatedAt = ts
            )
        } else {
            cur.copy(
                contactUsername = targetProfile.username.take(40).ifBlank { cur.contactUsername.ifBlank { "Contact" } },
                contactAbout = targetProfile.about.take(500),
                contactPhotoData = targetProfile.photoData?.take(350_000) ?: cur.contactPhotoData,
                pinned = pinned ?: cur.pinned,
                hidden = hidden ?: cur.hidden,
                muted = muted ?: cur.muted,
                favorite = favorite ?: cur.favorite,
                blocked = blocked ?: cur.blocked,
                listTag = listTag?.take(40) ?: cur.listTag,
                theme = theme?.take(30)?.ifBlank { "default" } ?: cur.theme,
                wallpaper = wallpaper?.take(80) ?: cur.wallpaper,
                customWallpaperData = customWallpaperData?.take(450_000) ?: cur.customWallpaperData,
                disappearingSeconds = (disappearingSeconds ?: cur.disappearingSeconds).coerceAtLeast(0L),
                updatedAt = ts
            )
        }
        contactsByOwner.value = contactsByOwner.value + (ownerUid to (ownerMap + (targetProfile.userId to updated)))
        persistAsync()
    }

    fun removeContact(ownerUid: String, contactUid: String) {
        val ownerMap = contactsByOwner.value[ownerUid].orEmpty()
        contactsByOwner.value = contactsByOwner.value + (ownerUid to (ownerMap - contactUid))
        persistAsync()
    }

    fun sendPrivateMessage(
        senderUid: String,
        senderName: String,
        recipientUid: String,
        recipientName: String,
        text: String,
        messageType: String,
        mediaData: String?,
        mediaName: String?,
        replyTo: PrivateMessage?,
        disappearingSeconds: Long
    ): String {
        val chatId = KchatRepository.deterministicChatId(senderUid, recipientUid)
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
        val expiresAt = if (disappearingSeconds > 0L) System.currentTimeMillis() + disappearingSeconds * 1000L else null
        val ts = nowTs()

        val existingChat = privateChats.value[chatId]
        val updatedChat = (existingChat ?: PrivateChat(
            id = chatId,
            participantUids = sortedUids,
            disappearingSeconds = disappearingSeconds,
            createdAt = ts
        )).copy(
            participantNames = sortedNames,
            lastMessageText = preview.take(500),
            lastMessageType = messageType,
            lastMessageSenderId = senderUid,
            lastMessageSenderName = senderName.take(40).ifBlank { "User" },
            lastMessageStatus = "sent",
            updatedAt = ts
        )
        privateChats.value = privateChats.value + (chatId to updatedChat)

        val msg = PrivateMessage(
            id = msgId,
            participantUids = sortedUids,
            senderId = senderUid,
            senderName = senderName.take(40).ifBlank { "User" },
            text = text.take(10_000),
            messageType = messageType,
            mediaData = mediaData?.take(450_000),
            mediaName = mediaName?.take(150),
            replyToId = replyTo?.id,
            replyToText = replyTo?.text?.take(300),
            replyToSender = replyTo?.senderName?.take(60),
            status = "sent",
            expiresAtMillis = expiresAt,
            createdAt = ts,
            updatedAt = ts
        )
        privateMessages.value = privateMessages.value + (chatId to (privateMessages.value[chatId].orEmpty() + msg))
        persistAsync()
        return chatId
    }

    fun markIncomingMessagesRead(chatId: String, currentUid: String, sendReadReceipts: Boolean) {
        val targetStatus = if (sendReadReceipts) "read" else "delivered"
        val ts = nowTs()
        val msgs = privateMessages.value[chatId].orEmpty()
        var changed = false
        val updated = msgs.map { m ->
            if (m.senderId != currentUid && m.status != targetStatus && !(m.status == "read" && targetStatus == "delivered")) {
                changed = true
                m.copy(status = targetStatus, updatedAt = ts)
            } else m
        }
        if (changed) {
            privateMessages.value = privateMessages.value + (chatId to updated)
            privateChats.value[chatId]?.let { chat ->
                privateChats.value = privateChats.value + (chatId to chat.copy(lastMessageStatus = targetStatus, updatedAt = ts))
            }
            persistAsync()
        }
    }

    fun editPrivateMessage(chatId: String, messageId: String, newText: String) {
        val ts = nowTs()
        privateMessages.value = privateMessages.value + (chatId to privateMessages.value[chatId].orEmpty().map {
            if (it.id == messageId) it.copy(text = newText.take(10_000), edited = true, updatedAt = ts) else it
        })
        persistAsync()
    }

    fun revokePrivateMessage(chatId: String, messageId: String) {
        val ts = nowTs()
        privateMessages.value = privateMessages.value + (chatId to privateMessages.value[chatId].orEmpty().map {
            if (it.id == messageId) it.copy(text = "This message was deleted", revoked = true, updatedAt = ts) else it
        })
        privateChats.value[chatId]?.let { chat ->
            privateChats.value = privateChats.value + (chatId to chat.copy(lastMessageText = "This message was deleted", updatedAt = ts))
        }
        persistAsync()
    }

    fun hidePrivateMessageForMe(chatId: String, messageId: String, uid: String) {
        val ts = nowTs()
        privateMessages.value = privateMessages.value + (chatId to privateMessages.value[chatId].orEmpty().map {
            if (it.id == messageId) it.copy(hiddenBy = (it.hiddenBy + uid).distinct(), updatedAt = ts) else it
        })
        persistAsync()
    }

    fun togglePinPrivateMessage(chatId: String, message: PrivateMessage) {
        val nextPin = !message.pinned
        val ts = nowTs()
        privateMessages.value = privateMessages.value + (chatId to privateMessages.value[chatId].orEmpty().map {
            if (it.id == message.id) it.copy(pinned = nextPin, updatedAt = ts) else it
        })
        privateChats.value[chatId]?.let { chat ->
            privateChats.value = privateChats.value + (chatId to chat.copy(
                pinnedMessageId = if (nextPin) message.id else "",
                pinnedMessageText = if (nextPin) message.text.take(300) else "",
                updatedAt = ts
            ))
        }
        persistAsync()
    }

    fun toggleStarPrivateMessage(chatId: String, message: PrivateMessage) {
        val ts = nowTs()
        privateMessages.value = privateMessages.value + (chatId to privateMessages.value[chatId].orEmpty().map {
            if (it.id == message.id) it.copy(starred = !message.starred, updatedAt = ts) else it
        })
        persistAsync()
    }

    fun clearPrivateChatForMe(chatId: String, uid: String) {
        val ts = nowTs()
        privateMessages.value = privateMessages.value + (chatId to privateMessages.value[chatId].orEmpty().map {
            it.copy(hiddenBy = (it.hiddenBy + uid).distinct(), updatedAt = ts)
        })
        persistAsync()
    }

    fun deleteMediaItems(messageIds: Set<String>, uid: String) {
        val ts = nowTs()
        privateMessages.value = privateMessages.value.mapValues { (_, list) ->
            list.map { msg ->
                if (msg.id in messageIds) {
                    msg.copy(mediaData = null, mediaName = null, text = if (msg.text.isBlank()) "[Media deleted]" else msg.text, updatedAt = ts)
                } else msg
            }
        }
        groupMessages.value = groupMessages.value.mapValues { (_, list) ->
            list.map { msg ->
                if (msg.id in messageIds) {
                    msg.copy(mediaData = null, mediaName = null, text = if (msg.text.isBlank()) "[Media deleted]" else msg.text, updatedAt = ts)
                } else msg
            }
        }
        persistAsync()
    }

    fun clearChatMediaCategories(
        chatId: String,
        isGroup: Boolean,
        uid: String,
        clearPhotos: Boolean,
        clearVideos: Boolean,
        clearAudio: Boolean,
        clearDocs: Boolean,
        clearText: Boolean
    ) {
        val ts = nowTs()
        val typesToRemove = mutableSetOf<String>()
        if (clearPhotos) typesToRemove.add("photo")
        if (clearVideos) typesToRemove.add("video")
        if (clearAudio) {
            typesToRemove.add("voice")
            typesToRemove.add("audio")
        }
        if (clearDocs) {
            typesToRemove.add("document")
            typesToRemove.add("doc")
            typesToRemove.add("file")
        }

        if (isGroup) {
            val list = groupMessages.value[chatId].orEmpty()
            val filtered = list.mapNotNull { msg ->
                val type = msg.messageType.lowercase()
                val isText = type == "text" || (msg.mediaData == null && type !in typesToRemove)
                if (isText && clearText) return@mapNotNull null
                if (type in typesToRemove) {
                    if (msg.text.isNotBlank() && !clearText) {
                        msg.copy(mediaData = null, mediaName = null, updatedAt = ts)
                    } else null
                } else msg
            }
            groupMessages.value = groupMessages.value + (chatId to filtered)
        } else {
            val list = privateMessages.value[chatId].orEmpty()
            val filtered = list.mapNotNull { msg ->
                val type = msg.messageType.lowercase()
                val isText = type == "text" || (msg.mediaData == null && type !in typesToRemove)
                if (isText && clearText) return@mapNotNull null
                if (type in typesToRemove) {
                    if (msg.text.isNotBlank() && !clearText) {
                        msg.copy(mediaData = null, mediaName = null, updatedAt = ts)
                    } else null
                } else msg
            }
            privateMessages.value = privateMessages.value + (chatId to filtered)
        }
        persistAsync()
    }

    fun snapshotAllPrivateMessages(uid: String): Map<String, List<PrivateMessage>> =
        privateMessages.value.filterValues { list -> list.any { it.participantUids.contains(uid) && !it.hiddenBy.contains(uid) } }
            .mapValues { (_, list) -> list.filter { it.participantUids.contains(uid) && !it.hiddenBy.contains(uid) } }

    fun snapshotAllGroupMessages(uid: String): Map<String, List<GroupMessage>> =
        groupMessages.value.filterValues { list -> list.any { it.memberUids.contains(uid) } }
            .mapValues { (_, list) -> list.filter { it.memberUids.contains(uid) } }

    fun archiveAllPrivateChats(ownerUid: String, targets: List<PublicProfile>) {
        val ts = nowTs()
        val existing = contactsByOwner.value[ownerUid].orEmpty().toMutableMap()
        existing.keys.toList().forEach { uid ->
            val cur = existing[uid] ?: return@forEach
            existing[uid] = cur.copy(hidden = true, updatedAt = ts)
        }
        targets.forEach { p ->
            if (p.userId != ownerUid && !existing.containsKey(p.userId)) {
                existing[p.userId] = ContactEntry(
                    id = p.userId,
                    ownerId = ownerUid,
                    contactUid = p.userId,
                    contactUsername = p.username.take(40).ifBlank { "Contact" },
                    contactAbout = p.about.take(500),
                    contactPhotoData = p.photoData?.take(350_000),
                    hidden = true,
                    createdAt = ts,
                    updatedAt = ts
                )
            }
        }
        contactsByOwner.value = contactsByOwner.value + (ownerUid to existing)
        persistAsync()
    }

    fun clearAllPrivateChatsForMe(uid: String) {
        val ts = nowTs()
        val userChatIds = privateChats.value.values.filter { it.participantUids.contains(uid) }.map { it.id }.toSet()
        privateMessages.value = privateMessages.value.mapValues { (chatId, list) ->
            if (chatId in userChatIds) {
                list.map { it.copy(hiddenBy = (it.hiddenBy + uid).distinct(), updatedAt = ts) }
            } else list
        }
        privateChats.value = privateChats.value.mapValues { (chatId, chat) ->
            if (chatId in userChatIds) chat.copy(lastMessageText = "", lastMessageType = "text", updatedAt = ts) else chat
        }
        persistAsync()
    }

    fun deleteAllChatsForUser(uid: String) {
        val ts = nowTs()
        val userChatIds = privateChats.value.values.filter { it.participantUids.contains(uid) }.map { it.id }.toSet()
        privateMessages.value = privateMessages.value.mapValues { (chatId, list) ->
            if (chatId in userChatIds) {
                list.map { it.copy(hiddenBy = (it.hiddenBy + uid).distinct(), updatedAt = ts) }
            } else list
        }
        privateChats.value = privateChats.value.filterKeys { it !in userChatIds }
        // Keep blocked contacts for safety, remove ordinary non-blocked chat contacts so Chats list is empty
        val existingContacts = contactsByOwner.value[uid].orEmpty()
        contactsByOwner.value = contactsByOwner.value + (uid to existingContacts.filterValues { it.blocked })
        persistAsync()
    }

    fun importBackupBundle(targetUid: String, bundle: KchatChatBackupBundle) {
        val ts = nowTs()
        val curContacts = contactsByOwner.value[targetUid].orEmpty().toMutableMap()
        bundle.contacts.forEach { dto ->
            val model = dto.toModel().copy(ownerId = targetUid, updatedAt = ts)
            if (model.contactUid.isNotBlank() && model.contactUid != targetUid) {
                curContacts[model.contactUid] = model
            }
        }
        contactsByOwner.value = contactsByOwner.value + (targetUid to curContacts)

        val nextChats = privateChats.value.toMutableMap()
        val nextMsgs = privateMessages.value.toMutableMap()
        val oldOwner = bundle.ownerUid
        bundle.privateChats.forEach { chatDto ->
            val rawChat = chatDto.toModel()
            val mappedUids = if (oldOwner.isNotBlank() && oldOwner != targetUid) {
                rawChat.participantUids.map { if (it == oldOwner) targetUid else it }.sorted()
            } else rawChat.participantUids
            if (!mappedUids.contains(targetUid)) return@forEach
            val newChatId = if (mappedUids.size >= 2) {
                KchatRepository.deterministicChatId(mappedUids[0], mappedUids[1])
            } else rawChat.id
            nextChats[newChatId] = rawChat.copy(id = newChatId, participantUids = mappedUids)

            val rawMsgs = bundle.privateMessages[chatDto.id].orEmpty().map { mDto ->
                val m = mDto.toModel()
                val mappedSender = if (oldOwner.isNotBlank() && oldOwner != targetUid && m.senderId == oldOwner) targetUid else m.senderId
                m.copy(participantUids = mappedUids, senderId = mappedSender)
            }
            val merged = (nextMsgs[newChatId].orEmpty() + rawMsgs)
                .distinctBy { it.id }
                .sortedBy { it.createdAt?.toDate()?.time ?: 0L }
            nextMsgs[newChatId] = merged
        }
        privateChats.value = nextChats
        privateMessages.value = nextMsgs

        val nextGroups = groups.value.toMutableMap()
        val nextGroupMsgs = groupMessages.value.toMutableMap()
        bundle.groups.forEach { grpDto ->
            val grp = grpDto.toModel()
            val mappedMembers = if (oldOwner.isNotBlank() && oldOwner != targetUid) {
                (grp.memberUids.map { if (it == oldOwner) targetUid else it }).distinct()
            } else grp.memberUids
            val finalMembers = if (mappedMembers.contains(targetUid)) mappedMembers else (mappedMembers + targetUid)
            nextGroups[grp.id] = grp.copy(memberUids = finalMembers)
            val msgs = bundle.groupMessages[grpDto.id].orEmpty().map { gmDto ->
                val gm = gmDto.toModel()
                val mappedSender = if (oldOwner.isNotBlank() && oldOwner != targetUid && gm.senderId == oldOwner) targetUid else gm.senderId
                gm.copy(memberUids = finalMembers, senderId = mappedSender)
            }
            val mergedGm = (nextGroupMsgs[grp.id].orEmpty() + msgs)
                .distinctBy { it.id }
                .sortedBy { it.createdAt?.toDate()?.time ?: 0L }
            nextGroupMsgs[grp.id] = mergedGm
        }
        groups.value = nextGroups
        groupMessages.value = nextGroupMsgs
        persistAsync()
    }

    fun createGroup(creatorUid: String, creatorName: String, groupName: String, members: List<PublicProfile>): String {
        val cleanName = groupName.trim().take(40)
        require(cleanName.length >= 2) { "Group name must be at least 2 characters" }
        val groupId = UUID.randomUUID().toString()
        val distinctMembers = members.filter { it.userId != creatorUid }.take(4999)
        val memberUids = listOf(creatorUid) + distinctMembers.map { it.userId }
        val memberNames = listOf(creatorName.take(40).ifBlank { "Creator" }) +
            distinctMembers.map { it.username.take(40).ifBlank { "Member" } }
        val ts = nowTs()
        groups.value = groups.value + (groupId to ChatGroup(
            id = groupId,
            name = cleanName,
            creatorId = creatorUid,
            memberUids = memberUids,
            memberNames = memberNames,
            lastMessageText = "Group created",
            lastMessageSenderName = creatorName.take(40),
            theme = "default",
            wallpaper = "",
            createdAt = ts,
            updatedAt = ts
        ))
        persistAsync()
        return groupId
    }

    fun updateGroupDetails(groupId: String, name: String, description: String) {
        val cleanName = name.trim().take(40)
        require(cleanName.length >= 2) { "Group name must be at least 2 characters" }
        groups.value[groupId]?.let { cur ->
            groups.value = groups.value + (groupId to cur.copy(
                name = cleanName,
                description = description.trim().take(300),
                updatedAt = nowTs()
            ))
            persistAsync()
        }
    }

    fun addMembersToGroup(group: ChatGroup, newMembers: List<PublicProfile>) {
        val existing = group.memberUids.toSet()
        val toAdd = newMembers.filter { it.userId !in existing }.take((5000 - group.memberUids.size).coerceAtLeast(0))
        if (toAdd.isNotEmpty()) {
            groups.value[group.id]?.let { cur ->
                groups.value = groups.value + (group.id to cur.copy(
                    memberUids = cur.memberUids + toAdd.map { it.userId },
                    memberNames = cur.memberNames + toAdd.map { it.username.take(40).ifBlank { "Member" } },
                    updatedAt = nowTs()
                ))
                persistAsync()
            }
        }
    }

    fun startOrJoinGroupVoiceChat(group: ChatGroup, uid: String, starterName: String) {
        groups.value[group.id]?.let { cur ->
            val participants = (cur.voiceChatParticipantUids + uid).distinct().take(5000)
            val startedBy = if (cur.voiceChatActive && cur.voiceChatStartedBy.isNotBlank()) cur.voiceChatStartedBy else starterName.take(60)
            groups.value = groups.value + (group.id to cur.copy(
                voiceChatActive = true,
                voiceChatStartedBy = startedBy,
                voiceChatParticipantUids = participants,
                updatedAt = nowTs()
            ))
            persistAsync()
        }
    }

    fun leaveGroupVoiceChat(group: ChatGroup, uid: String) {
        groups.value[group.id]?.let { cur ->
            val remaining = cur.voiceChatParticipantUids.filter { it != uid }
            groups.value = groups.value + (group.id to cur.copy(
                voiceChatActive = remaining.isNotEmpty(),
                voiceChatStartedBy = if (remaining.isEmpty()) "" else cur.voiceChatStartedBy,
                voiceChatParticipantUids = remaining,
                updatedAt = nowTs()
            ))
            persistAsync()
        }
    }

    fun updateGroupTheme(groupId: String, theme: String, wallpaper: String) {
        groups.value[groupId]?.let { cur ->
            groups.value = groups.value + (groupId to cur.copy(
                theme = theme.take(30).ifBlank { "default" },
                wallpaper = wallpaper.take(80),
                updatedAt = nowTs()
            ))
            persistAsync()
        }
    }

    fun sendGroupMessage(
        group: ChatGroup,
        senderUid: String,
        senderName: String,
        text: String,
        messageType: String,
        mediaData: String?,
        mediaName: String?,
        replyTo: GroupMessage?
    ) {
        val msgId = UUID.randomUUID().toString()
        val preview = when (messageType) {
            "image" -> if (text.isNotBlank()) "Photo · ${text.take(80)}" else "Photo"
            "voice" -> "Voice message"
            "document" -> "Document · ${(mediaName ?: "file").take(60)}"
            else -> text.take(450)
        }
        val ts = nowTs()
        val msg = GroupMessage(
            id = msgId,
            memberUids = group.memberUids.take(5000),
            senderId = senderUid,
            senderName = senderName.take(40).ifBlank { "Member" },
            text = text.take(10_000),
            messageType = messageType,
            mediaData = mediaData?.take(450_000),
            mediaName = mediaName?.take(150),
            replyToId = replyTo?.id,
            replyToText = replyTo?.text?.take(300),
            replyToSender = replyTo?.senderName?.take(60),
            createdAt = ts,
            updatedAt = ts
        )
        groupMessages.value = groupMessages.value + (group.id to (groupMessages.value[group.id].orEmpty() + msg))
        groups.value[group.id]?.let { cur ->
            groups.value = groups.value + (group.id to cur.copy(
                lastMessageText = preview.take(500),
                lastMessageSenderName = senderName.take(40).ifBlank { "Member" },
                updatedAt = ts
            ))
        }
        persistAsync()
    }

    fun editGroupMessage(groupId: String, messageId: String, newText: String) {
        val ts = nowTs()
        groupMessages.value = groupMessages.value + (groupId to groupMessages.value[groupId].orEmpty().map {
            if (it.id == messageId) it.copy(text = newText.take(10_000), edited = true, updatedAt = ts) else it
        })
        persistAsync()
    }

    fun revokeGroupMessage(groupId: String, messageId: String) {
        val ts = nowTs()
        groupMessages.value = groupMessages.value + (groupId to groupMessages.value[groupId].orEmpty().map {
            if (it.id == messageId) it.copy(text = "This message was deleted", revoked = true, updatedAt = ts) else it
        })
        persistAsync()
    }

    fun togglePinGroupMessage(groupId: String, message: GroupMessage) {
        val nextPin = !message.pinned
        val ts = nowTs()
        groupMessages.value = groupMessages.value + (groupId to groupMessages.value[groupId].orEmpty().map {
            if (it.id == message.id) it.copy(pinned = nextPin, updatedAt = ts) else it
        })
        groups.value[groupId]?.let { cur ->
            groups.value = groups.value + (groupId to cur.copy(
                pinnedMessageText = if (nextPin) message.text.take(300) else "",
                updatedAt = ts
            ))
        }
        persistAsync()
    }

    fun toggleStarGroupMessage(groupId: String, message: GroupMessage) {
        val ts = nowTs()
        groupMessages.value = groupMessages.value + (groupId to groupMessages.value[groupId].orEmpty().map {
            if (it.id == message.id) it.copy(starred = !message.starred, updatedAt = ts) else it
        })
        persistAsync()
    }

    fun deleteAccountData(uid: String) {
        contactsByOwner.value = contactsByOwner.value - uid
        aiConversations.value = aiConversations.value - uid
        aiMessages.value = aiMessages.value - uid
        aiMemories.value = aiMemories.value - uid
        profiles.value = profiles.value - uid
        users.value = users.value - uid
        persistAsync()
    }

    // --- Social: Calls, Stories, Channels, AI Persistence ---
    fun observeCalls(uid: String): Flow<List<CallRecord>> =
        calls.map { map ->
            map.values.filter { it.participantUids.contains(uid) }
                .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
        }

    fun startCall(callerUid: String, callerName: String, calleeUid: String, calleeName: String, callType: String): CallRecord {
        val id = UUID.randomUUID().toString()
        val ts = nowTs()
        val record = CallRecord(
            id = id,
            callerId = callerUid,
            callerName = callerName.take(40).ifBlank { "Caller" },
            calleeId = calleeUid,
            calleeName = calleeName.take(40).ifBlank { "Contact" },
            participantUids = listOf(callerUid, calleeUid).sorted(),
            callType = if (callType == "video") "video" else "audio",
            status = "ringing",
            durationSeconds = 0L,
            createdAt = ts,
            updatedAt = ts
        )
        calls.value = calls.value + (id to record)
        persistAsync()
        return record
    }

    fun updateCallStatus(callId: String, status: String, durationSeconds: Long) {
        calls.value[callId]?.let { cur ->
            calls.value = calls.value + (callId to cur.copy(
                status = status,
                durationSeconds = durationSeconds.coerceAtLeast(0L),
                updatedAt = nowTs()
            ))
            persistAsync()
        }
    }

    fun observeStories(uid: String): Flow<List<StoryItem>> =
        stories.map { map ->
            val now = System.currentTimeMillis()
            map.values.filter { it.visibleToUids.contains(uid) && it.expiresAtMillis > now }
                .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
        }

    fun createStory(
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
    ): String {
        val id = UUID.randomUUID().toString()
        val ts = nowTs()
        val finalVisible = (listOf(authorUid) + visibleToUids).distinct().take(100)
        val expiresAt = System.currentTimeMillis() + expiryHours.coerceIn(1L, 168L) * 3600_000L
        val item = StoryItem(
            id = id,
            authorId = authorUid,
            authorName = authorName.take(40).ifBlank { "User" },
            authorPhotoData = authorPhotoData?.take(350_000),
            storyType = storyType,
            text = text.take(700),
            mediaData = mediaData?.take(450_000),
            caption = caption?.take(300),
            backgroundColor = backgroundColor,
            fontStyle = fontStyle.take(20),
            textAlign = textAlign.take(20),
            bold = bold,
            italic = italic,
            audience = audience.take(30),
            visibleToUids = finalVisible,
            allowSharing = allowSharing,
            likedBy = emptyList(),
            viewedBy = emptyList(),
            viewerTimestamps = emptyMap(),
            replyCount = 0L,
            taggedNames = taggedNames?.take(10),
            expiresAtMillis = expiresAt,
            createdAt = ts,
            updatedAt = ts
        )
        stories.value = stories.value + (id to item)
        persistAsync()
        return id
    }

    fun markStoryViewed(storyId: String, uid: String) {
        stories.value[storyId]?.let { cur ->
            if (cur.authorId == uid || cur.viewedBy.contains(uid)) return@let
            val nextTimestamps = if (cur.viewerTimestamps.containsKey(uid)) {
                cur.viewerTimestamps
            } else {
                cur.viewerTimestamps + (uid to System.currentTimeMillis())
            }
            stories.value = stories.value + (
                storyId to cur.copy(
                    viewedBy = (cur.viewedBy + uid).distinct(),
                    viewerTimestamps = nextTimestamps,
                    updatedAt = nowTs()
                )
            )
            persistAsync()
        }
    }

    fun toggleStoryLike(story: StoryItem, uid: String) {
        stories.value[story.id]?.let { cur ->
            val next = if (cur.likedBy.contains(uid)) cur.likedBy - uid else (cur.likedBy + uid).distinct()
            stories.value = stories.value + (story.id to cur.copy(likedBy = next.take(100), updatedAt = nowTs()))
            persistAsync()
        }
    }

    fun observeStoryReplies(storyId: String, storyAuthorId: String, currentUid: String): Flow<List<StoryReply>> =
        storyReplies.map { map ->
            map[storyId].orEmpty().filter { reply ->
                if (currentUid == storyAuthorId) reply.storyAuthorId == currentUid else reply.authorId == currentUid
            }.sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
        }

    fun sendStoryReply(story: StoryItem, authorUid: String, authorName: String, text: String) {
        val cleanText = text.trim().take(1000)
        require(cleanText.isNotEmpty()) { "Reply cannot be empty" }
        val ts = nowTs()
        val reply = StoryReply(
            id = UUID.randomUUID().toString(),
            storyAuthorId = story.authorId,
            authorId = authorUid,
            authorName = authorName.take(40).ifBlank { "User" },
            text = cleanText,
            createdAt = ts
        )
        storyReplies.value = storyReplies.value + (story.id to (storyReplies.value[story.id].orEmpty() + reply))
        stories.value[story.id]?.let { cur ->
            stories.value = stories.value + (story.id to cur.copy(replyCount = cur.replyCount + 1L, updatedAt = ts))
        }
        persistAsync()
    }

    fun deleteStory(storyId: String) {
        stories.value = stories.value - storyId
        storyReplies.value = storyReplies.value - storyId
        persistAsync()
    }

    fun observeChannels(): Flow<List<ChannelItem>> =
        channels.map { map ->
            map.values.filter { it.publicChannel }.sortedByDescending { it.followerCount }
        }

    fun createChannel(creatorUid: String, creatorName: String, name: String, description: String): String {
        val cleanName = name.trim().take(60)
        require(cleanName.length >= 2) { "Channel name must be at least 2 characters" }
        val id = UUID.randomUUID().toString()
        val ts = nowTs()
        channels.value = channels.value + (id to ChannelItem(
            id = id,
            name = cleanName,
            description = description.trim().take(300),
            creatorId = creatorUid,
            creatorName = creatorName.take(40).ifBlank { "Creator" },
            publicChannel = true,
            followerUids = listOf(creatorUid),
            followerCount = 1L,
            lastUpdateText = "Channel launched by ${creatorName.take(30)}",
            createdAt = ts,
            updatedAt = ts
        ))
        persistAsync()
        return id
    }

    fun toggleFollowChannel(channel: ChannelItem, uid: String) {
        channels.value[channel.id]?.let { cur ->
            val isFollowing = cur.followerUids.contains(uid)
            val nextCount = if (isFollowing) (cur.followerCount - 1L).coerceAtLeast(0L) else cur.followerCount + 1L
            val nextUids = if (isFollowing) cur.followerUids - uid else (cur.followerUids + uid).distinct().take(200)
            channels.value = channels.value + (channel.id to cur.copy(
                followerUids = nextUids,
                followerCount = nextCount,
                updatedAt = nowTs()
            ))
            persistAsync()
        }
    }

    fun postChannelUpdate(channelId: String, text: String) {
        channels.value[channelId]?.let { cur ->
            channels.value = channels.value + (channelId to cur.copy(
                lastUpdateText = text.trim().take(500),
                updatedAt = nowTs()
            ))
            persistAsync()
        }
    }

    fun observeAiConversations(uid: String): Flow<List<AiConversation>> =
        aiConversations.map { map ->
            map[uid].orEmpty().values.sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
        }

    fun observeAiMessages(uid: String, conversationId: String): Flow<List<AiMessage>> =
        aiMessages.map { map ->
            map[uid].orEmpty()[conversationId].orEmpty()
                .sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
        }

    fun observeAiMemories(uid: String): Flow<List<AiMemory>> =
        aiMemories.map { map ->
            map[uid].orEmpty().sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
        }

    fun createAiConversation(uid: String, title: String, chatScope: String): String {
        val id = UUID.randomUUID().toString()
        val ts = nowTs()
        val convo = AiConversation(
            id = id,
            ownerId = uid,
            title = title.trim().take(120).ifBlank { "New conversation" },
            chatScope = chatScope.trim().take(80).ifBlank { "assistant" },
            createdAt = ts,
            updatedAt = ts
        )
        val userConvos = aiConversations.value[uid].orEmpty()
        aiConversations.value = aiConversations.value + (uid to (userConvos + (id to convo)))
        persistAsync()
        return id
    }

    fun saveAiTurn(
        uid: String,
        conversationId: String,
        userText: String,
        modelText: String,
        newTitleIfFirst: String?,
        userMediaType: String = "text",
        userMediaData: String? = null
    ) {
        val ts = nowTs()
        val userMsg = AiMessage(
            id = UUID.randomUUID().toString(),
            ownerId = uid,
            role = "user",
            content = userText.take(30_000).ifBlank { " " },
            mediaType = userMediaType.take(20).ifBlank { "text" },
            mediaData = userMediaData?.take(450_000),
            createdAt = ts
        )
        val modelMsg = AiMessage(
            id = UUID.randomUUID().toString(),
            ownerId = uid,
            role = "model",
            content = modelText.take(30_000).ifBlank { "Done." },
            mediaType = "text",
            mediaData = null,
            createdAt = Timestamp(ts.seconds, (ts.nanoseconds + 1000).coerceAtMost(999_999_999))
        )
        val userMap = aiMessages.value[uid].orEmpty()
        val nextList = userMap[conversationId].orEmpty() + userMsg + modelMsg
        aiMessages.value = aiMessages.value + (uid to (userMap + (conversationId to nextList)))

        val userConvos = aiConversations.value[uid].orEmpty()
        userConvos[conversationId]?.let { cur ->
            val updated = cur.copy(
                title = if (!newTitleIfFirst.isNullOrBlank()) newTitleIfFirst.take(120) else cur.title,
                updatedAt = ts
            )
            aiConversations.value = aiConversations.value + (uid to (userConvos + (conversationId to updated)))
        }
        persistAsync()
    }

    fun observeAllAiMessagesForUser(uid: String): Flow<Map<String, List<AiMessage>>> =
        aiMessages.map { it[uid].orEmpty() }

    fun deleteAiConversation(uid: String, conversationId: String) {
        aiConversations.value = aiConversations.value + (uid to (aiConversations.value[uid].orEmpty() - conversationId))
        aiMessages.value = aiMessages.value + (uid to (aiMessages.value[uid].orEmpty() - conversationId))
        persistAsync()
    }

    fun addAiMemory(uid: String, memory: String) {
        val clean = memory.trim().take(500)
        require(clean.isNotEmpty()) { "Memory text cannot be empty" }
        val entry = AiMemory(
            id = UUID.randomUUID().toString(),
            ownerId = uid,
            memory = clean,
            createdAt = nowTs()
        )
        aiMemories.value = aiMemories.value + (uid to (aiMemories.value[uid].orEmpty() + entry))
        persistAsync()
    }

    fun deleteAiMemory(uid: String, memoryId: String) {
        aiMemories.value = aiMemories.value + (uid to aiMemories.value[uid].orEmpty().filterNot { it.id == memoryId })
        persistAsync()
    }
}
