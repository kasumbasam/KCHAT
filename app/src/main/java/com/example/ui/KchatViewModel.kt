package com.example.ui

import android.graphics.Bitmap
import android.util.Base64
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.KchatAiService
import com.example.data.AiConversation
import com.example.data.AiMemory
import com.example.data.AiMessage
import com.example.data.CallRecord
import com.example.data.ChannelItem
import com.example.data.ChatGroup
import com.example.data.ContactEntry
import com.example.data.GroupMessage
import com.example.data.KchatRepository
import com.example.data.KchatSocialRepository
import com.example.data.PrivateChat
import com.example.data.PrivateMessage
import com.example.data.PublicProfile
import com.example.data.StoryItem
import com.example.data.StoryReply
import com.example.data.UiState
import com.example.data.UserAccount
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import com.example.util.AppPreferencesStore
import com.example.util.KchatSoundEngine
import com.example.util.PendingOutboxTracker
import com.example.util.SavedAccountSummary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream

sealed interface ChatTarget {
    data class Private(val peerUid: String, val chatId: String) : ChatTarget
    data class Group(val groupId: String) : ChatTarget
}

data class InlineAiNote(
    val id: String,
    val question: String,
    val answer: String,
    val isPending: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class KchatViewModel(
    val currentUserId: String,
    private val repo: KchatRepository,
    private val socialRepo: KchatSocialRepository,
    private val aiService: KchatAiService,
    private val outbox: PendingOutboxTracker,
    private val appPrefs: AppPreferencesStore
) : ViewModel() {

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _presenceToast = MutableStateFlow<String?>(null)
    val presenceToast: StateFlow<String?> = _presenceToast.asStateFlow()

    private val _pendingOutboxCount = MutableStateFlow(outbox.pendingCount())
    val pendingOutboxCount: StateFlow<Int> = _pendingOutboxCount.asStateFlow()

    private fun <T> Flow<T>.guardFirestore(defaultValue: T): Flow<T> = catch { e ->
        if (e is CancellationException) {
            val fsEx = generateSequence(e as Throwable) { it.cause }
                .firstOrNull { it is FirebaseFirestoreException }
            if (fsEx == null) throw e
        }
        _toastMessage.value = e.localizedMessage ?: "Sync error occurred"
        emit(defaultValue)
    }

    val userAccount: StateFlow<UserAccount?> = repo.observeUserAccount(currentUserId)
        .guardFirestore(null)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val publicProfiles: StateFlow<List<PublicProfile>> = repo.observePublicProfiles()
        .guardFirestore(emptyList())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val contacts: StateFlow<List<ContactEntry>> = repo.observeContacts(currentUserId)
        .guardFirestore(emptyList())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val privateChats: StateFlow<List<PrivateChat>> = repo.observePrivateChats(currentUserId)
        .guardFirestore(emptyList())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val groups: StateFlow<List<ChatGroup>> = repo.observeGroups(currentUserId)
        .guardFirestore(emptyList())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val calls: StateFlow<List<CallRecord>> = socialRepo.observeCalls(currentUserId)
        .guardFirestore(emptyList())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val stories: StateFlow<List<StoryItem>> = socialRepo.observeStories(currentUserId)
        .guardFirestore(emptyList())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val channels: StateFlow<List<ChannelItem>> = socialRepo.observeChannels()
        .guardFirestore(emptyList())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val aiConversations: StateFlow<List<AiConversation>> = socialRepo.observeAiConversations(currentUserId)
        .guardFirestore(emptyList())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val aiMemories: StateFlow<List<AiMemory>> = socialRepo.observeAiMemories(currentUserId)
        .guardFirestore(emptyList())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _activeTarget = MutableStateFlow<ChatTarget?>(null)
    val activeTarget: StateFlow<ChatTarget?> = _activeTarget.asStateFlow()

    val activePrivateMessages: StateFlow<List<PrivateMessage>> = _activeTarget.flatMapLatest { target ->
        if (target is ChatTarget.Private) {
            repo.observePrivateMessages(target.chatId, currentUserId).guardFirestore(emptyList())
        } else {
            flowOf(emptyList())
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val activeGroupMessages: StateFlow<List<GroupMessage>> = _activeTarget.flatMapLatest { target ->
        if (target is ChatTarget.Group) {
            repo.observeGroupMessages(target.groupId, currentUserId).guardFirestore(emptyList())
        } else {
            flowOf(emptyList())
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _activeAiConversationId = MutableStateFlow<String?>(null)
    val activeAiConversationId: StateFlow<String?> = _activeAiConversationId.asStateFlow()

    val activeAiMessages: StateFlow<List<AiMessage>> = _activeAiConversationId.flatMapLatest { convoId ->
        if (convoId != null) {
            socialRepo.observeAiMessages(currentUserId, convoId).guardFirestore(emptyList())
        } else {
            flowOf(emptyList())
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _aiStreamingText = MutableStateFlow("")
    val aiStreamingText: StateFlow<String> = _aiStreamingText.asStateFlow()

    private val _aiBusy = MutableStateFlow(false)
    val aiBusy: StateFlow<Boolean> = _aiBusy.asStateFlow()

    private val _inlineAiNotes = MutableStateFlow<Map<String, List<InlineAiNote>>>(emptyMap())
    val inlineAiNotes: StateFlow<Map<String, List<InlineAiNote>>> = _inlineAiNotes.asStateFlow()

    private val _activeStoryForReplies = MutableStateFlow<StoryItem?>(null)
    val activeStoryReplies: StateFlow<List<StoryReply>> = _activeStoryForReplies.flatMapLatest { story ->
        if (story != null) {
            socialRepo.observeStoryReplies(story.id, story.authorId, currentUserId).guardFirestore(emptyList())
        } else {
            flowOf(emptyList())
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _activeCall = MutableStateFlow<CallRecord?>(null)
    val activeCall: StateFlow<CallRecord?> = _activeCall.asStateFlow()

    private val _callSeconds = MutableStateFlow(0L)
    val callSeconds: StateFlow<Long> = _callSeconds.asStateFlow()

    private var callTimerJob: Job? = null

    private val _wallpaperState = MutableStateFlow<UiState<Bitmap>?>(null)
    val wallpaperState: StateFlow<UiState<Bitmap>?> = _wallpaperState.asStateFlow()

    private val _generatedRecoveryCode = MutableStateFlow<String?>(null)
    val generatedRecoveryCode: StateFlow<String?> = _generatedRecoveryCode.asStateFlow()

    private val _activeVoiceGroupId = MutableStateFlow<String?>(null)
    val activeVoiceGroupId: StateFlow<String?> = _activeVoiceGroupId.asStateFlow()

    private val _groupVoiceSeconds = MutableStateFlow(0L)
    val groupVoiceSeconds: StateFlow<Long> = _groupVoiceSeconds.asStateFlow()

    private var groupVoiceTimerJob: Job? = null

    private val _initialized = MutableStateFlow(false)
    private var previousOnlineState: Map<String, Boolean> = emptyMap()
    private val handledAutomationKeys = mutableSetOf<String>()
    private var automationWarmupDone = false
    private var lastOpenChatMessageCount = -1
    private var lastOpenChatKey = ""

    init {
        viewModelScope.launch {
            repo.updateOnlinePresence(currentUserId, true, "Online")
        }
        // Periodic check for offline/unsent messages > 5 minutes
        viewModelScope.launch {
            while (true) {
                outbox.checkOverdueAndNotify()
                _pendingOutboxCount.value = outbox.pendingCount()
                delay(20_000L)
            }
        }
        // Online presence toast monitor
        viewModelScope.launch {
            combine(publicProfiles, contacts, userAccount) { profiles, contactList, account ->
                Triple(profiles, contactList, account)
            }.collect { (profiles, contactList, account) ->
                val contactUids = contactList.filter { !it.blocked && !it.muted }.map { it.contactUid }.toSet()
                val nextMap = profiles.associate { it.userId to it.onlineStatus }
                if (previousOnlineState.isNotEmpty() && account?.dndMode != true) {
                    val wentOnline = profiles.firstOrNull { profile ->
                        profile.userId != currentUserId &&
                            contactUids.contains(profile.userId) &&
                            profile.onlineStatus &&
                            previousOnlineState[profile.userId] == false
                    }
                    if (wentOnline != null) {
                        _presenceToast.value = "${wentOnline.username} is now online"
                    }
                }
                previousOnlineState = nextMap
            }
        }
        // In-chat Message Arrived Sound (ONLY when user has private or group chat open!)
        viewModelScope.launch {
            combine(activeTarget, activePrivateMessages, activeGroupMessages, userAccount) { target, priv, grp, acc ->
                listOf(target, priv, grp, acc)
            }.collect { tuple ->
                val target = tuple[0] as? ChatTarget ?: run {
                    lastOpenChatKey = ""
                    lastOpenChatMessageCount = -1
                    return@collect
                }
                @Suppress("UNCHECKED_CAST")
                val priv = tuple[1] as List<PrivateMessage>
                @Suppress("UNCHECKED_CAST")
                val grp = tuple[2] as List<GroupMessage>
                val acc = tuple[3] as? UserAccount
                val key = when (target) {
                    is ChatTarget.Private -> "p_${target.chatId}"
                    is ChatTarget.Group -> "g_${target.groupId}"
                }
                val count = if (target is ChatTarget.Private) priv.size else grp.size
                val lastSender = if (target is ChatTarget.Private) priv.lastOrNull()?.senderId else grp.lastOrNull()?.senderId
                if (lastOpenChatKey != key) {
                    lastOpenChatKey = key
                    lastOpenChatMessageCount = count
                } else if (count > lastOpenChatMessageCount) {
                    lastOpenChatMessageCount = count
                    if (lastSender != null && lastSender != currentUserId && acc?.msgArrivedSoundEnabled != false) {
                        KchatSoundEngine.playMessageArrivedSound(acc?.msgArrivedSoundStyle ?: "crystal")
                    }
                }
            }
        }
        // Chat Automation AI Auto-Reply Bot
        viewModelScope.launch {
            combine(userAccount, privateChats, groups, publicProfiles) { acc, chats, grpList, profiles ->
                listOf(acc, chats, grpList, profiles)
            }.collect { tuple ->
                val acc = tuple[0] as? UserAccount ?: return@collect
                @Suppress("UNCHECKED_CAST")
                val chats = tuple[1] as List<PrivateChat>
                @Suppress("UNCHECKED_CAST")
                val grpList = tuple[2] as List<ChatGroup>
                @Suppress("UNCHECKED_CAST")
                val profiles = tuple[3] as List<PublicProfile>

                if (!automationWarmupDone) {
                    automationWarmupDone = true
                    chats.forEach { c -> handledAutomationKeys.add("c_${c.id}_${c.updatedAt?.seconds ?: 0}") }
                    grpList.forEach { g -> handledAutomationKeys.add("g_${g.id}_${g.updatedAt?.seconds ?: 0}") }
                    return@collect
                }
                if (!acc.automationEnabled) return@collect

                val targets = acc.automationTargetIds.toSet()
                val myName = acc.username.ifBlank { "Me" }

                if (acc.automationScope == "all_private" || acc.automationScope == "all_chats" || acc.automationScope == "manual") {
                    for (chat in chats) {
                        val eventKey = "c_${chat.id}_${chat.updatedAt?.seconds ?: 0}_${chat.lastMessageText.hashCode()}"
                        val peerUid = chat.participantUids.firstOrNull { it != currentUserId } ?: continue
                        val covered = acc.automationScope != "manual" || targets.contains(chat.id) || targets.contains(peerUid)
                        if (covered && chat.lastMessageSenderId != currentUserId &&
                            chat.lastMessageText.isNotBlank() &&
                            !chat.lastMessageText.startsWith("[AI Bot]") &&
                            handledAutomationKeys.add(eventKey)
                        ) {
                            val peerProfile = profiles.firstOrNull { it.userId == peerUid }
                                ?: PublicProfile(userId = peerUid, username = chat.lastMessageSenderName)
                            triggerAutoReplyPrivate(acc, peerProfile, chat.lastMessageText)
                        }
                    }
                }
                if (acc.automationScope == "all_groups" || acc.automationScope == "all_chats" || acc.automationScope == "manual") {
                    for (grp in grpList) {
                        val eventKey = "g_${grp.id}_${grp.updatedAt?.seconds ?: 0}_${grp.lastMessageText.hashCode()}"
                        val covered = acc.automationScope != "manual" || targets.contains(grp.id)
                        if (covered && grp.lastMessageSenderName != myName &&
                            grp.lastMessageText.isNotBlank() &&
                            !grp.lastMessageText.startsWith("[AI Bot]") &&
                            handledAutomationKeys.add(eventKey)
                        ) {
                            triggerAutoReplyGroup(acc, grp, grp.lastMessageText)
                        }
                    }
                }
            }
        }
    }

    private fun triggerAutoReplyPrivate(acc: UserAccount, peer: PublicProfile, incomingText: String) {
        viewModelScope.launch {
            try {
                val prompt = "Incoming message from ${peer.username}: \"$incomingText\". " +
                    "Follow this persona instruction to reply briefly on behalf of ${acc.username}: ${acc.automationPersona}"
                val reply = aiService.streamAssistantReply(prompt, emptyList(), emptyList(), peer.username) {}
                val cleanReply = "[AI Bot] ${reply.take(400)}"
                repo.sendPrivateMessage(currentUserId, acc.username, peer.userId, peer.username, cleanReply)
            } catch (_: Exception) {
            }
        }
    }

    private fun triggerAutoReplyGroup(acc: UserAccount, group: ChatGroup, incomingText: String) {
        viewModelScope.launch {
            try {
                val prompt = "Incoming group message in '${group.name}': \"$incomingText\". " +
                    "Follow this persona instruction to reply briefly on behalf of ${acc.username}: ${acc.automationPersona}"
                val reply = aiService.streamAssistantReply(prompt, emptyList(), emptyList(), group.name) {}
                val cleanReply = "[AI Bot] ${reply.take(400)}"
                repo.sendGroupMessage(group, currentUserId, acc.username, cleanReply)
            } catch (_: Exception) {
            }
        }
    }

    fun ensureInitialized(user: FirebaseUser) {
        appPrefs.hasSeenWelcome = true
        appPrefs.upsertSavedAccount(
            SavedAccountSummary(
                uid = user.uid,
                username = user.displayName ?: user.email?.substringBefore('@') ?: "KCHAT User",
                email = user.email ?: ""
            )
        )
        if (_initialized.value) return
        _initialized.value = true
        viewModelScope.launch {
            repo.ensureUserInitialized(user).onFailure {
                _toastMessage.value = it.localizedMessage ?: "Failed to initialize profile"
            }
        }
    }

    fun clearToast() { _toastMessage.value = null }
    fun showToast(message: String) { _toastMessage.value = message }
    fun clearPresenceToast() { _presenceToast.value = null }
    fun clearRecoveryCode() { _generatedRecoveryCode.value = null }
    fun resetWallpaperState() { _wallpaperState.value = null }

    fun openPrivateChat(peerUid: String) {
        val chatId = KchatRepository.deterministicChatId(currentUserId, peerUid)
        _activeTarget.value = ChatTarget.Private(peerUid, chatId)
        val acc = userAccount.value
        if (acc?.audiousArrivalSoundEnabled != false) {
            KchatSoundEngine.playAudiousArrivalSound(acc?.audiousArrivalSoundStyle ?: "aura")
        }
        viewModelScope.launch {
            val readReceipts = userAccount.value?.readReceipts ?: true
            repo.markIncomingMessagesRead(chatId, currentUserId, readReceipts)
        }
    }

    fun openGroupChat(groupId: String) {
        _activeTarget.value = ChatTarget.Group(groupId)
        val acc = userAccount.value
        if (acc?.audiousArrivalSoundEnabled != false) {
            KchatSoundEngine.playAudiousArrivalSound(acc?.audiousArrivalSoundStyle ?: "aura")
        }
    }

    fun closeActiveChat() {
        _activeTarget.value = null
    }

    fun markActiveChatReadIfNeeded() {
        val target = _activeTarget.value as? ChatTarget.Private ?: return
        val readReceipts = userAccount.value?.readReceipts ?: true
        viewModelScope.launch {
            repo.markIncomingMessagesRead(target.chatId, currentUserId, readReceipts)
        }
    }

    fun sendPrivateMessage(
        peerProfile: PublicProfile,
        text: String,
        messageType: String = "text",
        mediaData: String? = null,
        mediaName: String? = null,
        replyTo: PrivateMessage? = null
    ) {
        val me = userAccount.value
        val senderName = me?.username?.ifBlank { "Me" } ?: "Me"
        val contact = contacts.value.firstOrNull { it.contactUid == peerProfile.userId }
        val disappearing = (contact?.disappearingSeconds ?: 0L).takeIf { it > 0L }
            ?: (me?.defaultDisappearingSeconds ?: 0L)

        if (contact?.blocked == true) {
            _toastMessage.value = "Unblock this contact before sending messages"
            return
        }

        if (peerProfile.whoCanSendMessages == "contacts" && contact == null) {
            _toastMessage.value = "${peerProfile.username} only accepts messages from contacts"
            return
        }

        if (messageType == "text" && text.trim().startsWith("@KCHAT AI", ignoreCase = true)) {
            val question = text.trim().removePrefix("@KCHAT AI").removePrefix("@kchat ai").trim()
                .ifBlank { "Help me reply in this chat." }
            askInlineAi("chat_${peerProfile.userId}", peerProfile.username, question)
            return
        }

        val pendingKey = "pm_${peerProfile.userId}_${System.currentTimeMillis()}"
        outbox.markPending(pendingKey, text)
        _pendingOutboxCount.value = outbox.pendingCount()
        if (!outbox.isOnline()) {
            _toastMessage.value = "Offline — queued. You'll be notified if unsent after 5 mins."
        }

        viewModelScope.launch {
            repo.sendPrivateMessage(
                senderUid = currentUserId,
                senderName = senderName,
                recipientUid = peerProfile.userId,
                recipientName = peerProfile.username,
                text = text,
                messageType = messageType,
                mediaData = mediaData,
                mediaName = mediaName,
                replyTo = replyTo,
                disappearingSeconds = disappearing
            ).onSuccess {
                outbox.markSent(pendingKey)
                _pendingOutboxCount.value = outbox.pendingCount()
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Message pending in outbox"
            }
        }
    }

    fun sendGroupMessage(
        group: ChatGroup,
        text: String,
        messageType: String = "text",
        mediaData: String? = null,
        mediaName: String? = null,
        replyTo: GroupMessage? = null
    ) {
        val senderName = userAccount.value?.username?.ifBlank { "Member" } ?: "Member"
        if (messageType == "text" && text.trim().startsWith("@KCHAT AI", ignoreCase = true)) {
            val question = text.trim().removePrefix("@KCHAT AI").removePrefix("@kchat ai").trim()
                .ifBlank { "Summarize or help with this group conversation." }
            askInlineAi("group_${group.id}", group.name, question)
            return
        }
        val pendingKey = "gm_${group.id}_${System.currentTimeMillis()}"
        outbox.markPending(pendingKey, text)
        _pendingOutboxCount.value = outbox.pendingCount()
        if (!outbox.isOnline()) {
            _toastMessage.value = "Offline — queued. You'll be notified if unsent after 5 mins."
        }

        viewModelScope.launch {
            repo.sendGroupMessage(
                group = group,
                senderUid = currentUserId,
                senderName = senderName,
                text = text,
                messageType = messageType,
                mediaData = mediaData,
                mediaName = mediaName,
                replyTo = replyTo
            ).onSuccess {
                outbox.markSent(pendingKey)
                _pendingOutboxCount.value = outbox.pendingCount()
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Group message pending in outbox"
            }
        }
    }

    fun editMessage(isGroup: Boolean, targetId: String, messageId: String, newText: String) {
        viewModelScope.launch {
            val res = if (isGroup) {
                repo.editGroupMessage(targetId, messageId, newText)
            } else {
                repo.editPrivateMessage(targetId, messageId, newText)
            }
            res.onFailure { _toastMessage.value = it.localizedMessage ?: "Could not edit message" }
        }
    }

    fun revokeMessage(isGroup: Boolean, targetId: String, messageId: String) {
        viewModelScope.launch {
            val res = if (isGroup) {
                repo.revokeGroupMessage(targetId, messageId)
            } else {
                repo.revokePrivateMessage(targetId, messageId)
            }
            res.onFailure { _toastMessage.value = it.localizedMessage ?: "Could not delete for everyone" }
        }
    }

    fun hidePrivateMessageForMe(chatId: String, messageId: String) {
        viewModelScope.launch {
            repo.hidePrivateMessageForMe(chatId, messageId, currentUserId)
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to delete" }
        }
    }

    fun togglePinPrivate(chatId: String, message: PrivateMessage) {
        viewModelScope.launch {
            repo.togglePinPrivateMessage(chatId, message)
        }
    }

    fun toggleStarPrivate(chatId: String, message: PrivateMessage) {
        viewModelScope.launch {
            repo.toggleStarPrivateMessage(chatId, message)
        }
    }

    fun togglePinGroup(groupId: String, message: GroupMessage) {
        viewModelScope.launch {
            repo.togglePinGroupMessage(groupId, message)
        }
    }

    fun toggleStarGroup(groupId: String, message: GroupMessage) {
        viewModelScope.launch {
            repo.toggleStarGroupMessage(groupId, message)
        }
    }

    fun clearPrivateChat(chatId: String) {
        viewModelScope.launch {
            repo.clearPrivateChatForMe(chatId, currentUserId)
                .onSuccess { _toastMessage.value = "Chat cleared" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to clear chat" }
        }
    }

    // --- Contacts & Chat Settings ---
    fun addOrUpdateContact(
        profile: PublicProfile,
        pinned: Boolean? = null,
        hidden: Boolean? = null,
        muted: Boolean? = null,
        favorite: Boolean? = null,
        blocked: Boolean? = null,
        listTag: String? = null,
        theme: String? = null,
        wallpaper: String? = null,
        customWallpaperData: String? = null,
        disappearingSeconds: Long? = null,
        toastOnSuccess: String? = null
    ) {
        viewModelScope.launch {
            repo.addOrUpdateContact(
                ownerUid = currentUserId,
                targetProfile = profile,
                pinned = pinned,
                hidden = hidden,
                muted = muted,
                favorite = favorite,
                blocked = blocked,
                listTag = listTag,
                theme = theme,
                wallpaper = wallpaper,
                customWallpaperData = customWallpaperData,
                disappearingSeconds = disappearingSeconds
            ).onSuccess {
                if (toastOnSuccess != null) _toastMessage.value = toastOnSuccess
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Could not update contact"
            }
        }
    }

    fun removeContact(contactUid: String) {
        viewModelScope.launch {
            repo.removeContact(currentUserId, contactUid)
                .onSuccess { _toastMessage.value = "Contact removed" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to remove contact" }
        }
    }

    fun createGroup(name: String, members: List<PublicProfile>, onCreated: (String) -> Unit) {
        val myName = userAccount.value?.username ?: "Me"
        val allowedMembers = members.filter { it.whoCanAddToGroups != "nobody" }
        viewModelScope.launch {
            repo.createGroup(currentUserId, myName, name, allowedMembers)
                .onSuccess { groupId ->
                    _toastMessage.value = "Group \"$name\" created"
                    onCreated(groupId)
                }
                .onFailure {
                    _toastMessage.value = it.localizedMessage ?: "Could not create group"
                }
        }
    }

    fun addMembersToGroup(group: ChatGroup, newMembers: List<PublicProfile>) {
        val allowed = newMembers.filter { it.whoCanAddToGroups != "nobody" }
        if (allowed.isEmpty()) {
            _toastMessage.value = "Selected users do not allow group invites"
            return
        }
        viewModelScope.launch {
            repo.addMembersToGroup(group, allowed)
                .onSuccess { _toastMessage.value = "Added ${allowed.size} member(s)" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Could not add members" }
        }
    }

    fun startGroupVoiceChat(group: ChatGroup) {
        val myName = userAccount.value?.username?.ifBlank { "Member" } ?: "Member"
        viewModelScope.launch {
            repo.startOrJoinGroupVoiceChat(group, currentUserId, myName)
                .onSuccess {
                    _activeVoiceGroupId.value = group.id
                    _groupVoiceSeconds.value = 0L
                    groupVoiceTimerJob?.cancel()
                    groupVoiceTimerJob = viewModelScope.launch {
                        while (_activeVoiceGroupId.value == group.id) {
                            delay(1000L)
                            _groupVoiceSeconds.value += 1L
                        }
                    }
                }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Could not start group voice chat" }
        }
    }

    fun leaveGroupVoiceChat(group: ChatGroup) {
        groupVoiceTimerJob?.cancel()
        _activeVoiceGroupId.value = null
        _groupVoiceSeconds.value = 0L
        viewModelScope.launch {
            repo.leaveGroupVoiceChat(group, currentUserId)
        }
    }

    fun updateGroupTheme(groupId: String, theme: String, wallpaper: String) {
        viewModelScope.launch {
            repo.updateGroupTheme(groupId, theme, wallpaper)
                .onSuccess { _toastMessage.value = "Group appearance updated" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Update failed" }
        }
    }

    // --- Profile, Privacy, Appearance & Security ---
    fun updateProfile(username: String, about: String, phone: String, photoData: String?, clearPhoto: Boolean = false) {
        viewModelScope.launch {
            repo.updateProfile(currentUserId, username, about, phone, photoData, clearPhoto)
                .onSuccess { _toastMessage.value = "Profile updated" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Could not update profile" }
        }
    }

    fun updateUserPreferences(updates: Map<String, Any>, toast: String? = null) {
        viewModelScope.launch {
            repo.updateUserFields(currentUserId, updates)
                .onSuccess { if (toast != null) _toastMessage.value = toast }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to save setting" }
        }
    }

    fun generateRecoveryCode() {
        viewModelScope.launch {
            repo.generateRecoveryHint(currentUserId)
                .onSuccess { code -> _generatedRecoveryCode.value = code }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to generate code" }
        }
    }

    suspend fun onBeforeSignOut() {
        repo.updateOnlinePresence(currentUserId, false, "Offline")
    }

    fun deleteAccount(onComplete: () -> Unit) {
        viewModelScope.launch {
            repo.deleteAccountData(currentUserId)
                .onSuccess { onComplete() }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Account deletion failed" }
        }
    }

    // --- Calls ---
    fun startCall(peer: PublicProfile, callType: String) {
        val myName = userAccount.value?.username?.ifBlank { "Caller" } ?: "Caller"
        viewModelScope.launch {
            socialRepo.startCall(currentUserId, myName, peer.userId, peer.username, callType)
                .onSuccess { call ->
                    _activeCall.value = call
                    _callSeconds.value = 0L
                    callTimerJob?.cancel()
                    callTimerJob = viewModelScope.launch {
                        delay(2000L)
                        val connected = call.copy(status = "connected")
                        _activeCall.value = connected
                        socialRepo.updateCallStatus(call.id, "connected", 0L)
                        while (_activeCall.value != null) {
                            delay(1000L)
                            _callSeconds.value += 1L
                        }
                    }
                }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Could not start call" }
        }
    }

    fun endActiveCall() {
        val call = _activeCall.value ?: return
        val duration = _callSeconds.value
        callTimerJob?.cancel()
        _activeCall.value = null
        _callSeconds.value = 0L
        viewModelScope.launch {
            val finalStatus = if (duration > 0L) "ended" else "missed"
            socialRepo.updateCallStatus(call.id, finalStatus, duration)
        }
    }

    // --- Stories & Channels ---
    fun createTextStory(
        text: String,
        bgColor: Long,
        fontStyle: String,
        textAlign: String,
        bold: Boolean,
        italic: Boolean,
        audience: String,
        allowSharing: Boolean,
        taggedNames: List<String>
    ) {
        val me = userAccount.value
        val myProfile = publicProfiles.value.firstOrNull { it.userId == currentUserId }
        val visibleUids = computeStoryAudienceUids(audience)
        viewModelScope.launch {
            socialRepo.createStory(
                authorUid = currentUserId,
                authorName = me?.username ?: "Me",
                authorPhotoData = myProfile?.photoData,
                storyType = "text",
                text = text,
                mediaData = null,
                caption = null,
                backgroundColor = bgColor,
                fontStyle = fontStyle,
                textAlign = textAlign,
                bold = bold,
                italic = italic,
                audience = audience,
                visibleToUids = visibleUids,
                allowSharing = allowSharing,
                taggedNames = taggedNames.ifEmpty { null },
                expiryHours = me?.storyExpiryHours ?: 24L
            ).onSuccess { _toastMessage.value = "Status published!" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Could not post status" }
        }
    }

    fun createPhotoStory(
        mediaData: String,
        caption: String,
        audience: String,
        allowSharing: Boolean
    ) {
        val me = userAccount.value
        val myProfile = publicProfiles.value.firstOrNull { it.userId == currentUserId }
        val visibleUids = computeStoryAudienceUids(audience)
        viewModelScope.launch {
            socialRepo.createStory(
                authorUid = currentUserId,
                authorName = me?.username ?: "Me",
                authorPhotoData = myProfile?.photoData,
                storyType = "image",
                text = caption.ifBlank { "Photo status" },
                mediaData = mediaData,
                caption = caption.ifBlank { null },
                backgroundColor = 0xFF000000L,
                fontStyle = "sans",
                textAlign = "center",
                bold = false,
                italic = false,
                audience = audience,
                visibleToUids = visibleUids,
                allowSharing = allowSharing,
                taggedNames = null,
                expiryHours = me?.storyExpiryHours ?: 24L
            ).onSuccess { _toastMessage.value = "Photo status published!" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Could not publish photo status" }
        }
    }

    private fun computeStoryAudienceUids(audience: String): List<String> {
        val allContactUids = contacts.value.filter { !it.blocked }.map { it.contactUid }
        val allProfileUids = publicProfiles.value.map { it.userId }
        return when (audience) {
            "only_me" -> listOf(currentUserId)
            "close_friends" -> listOf(currentUserId) + contacts.value.filter { it.favorite && !it.blocked }.map { it.contactUid }
            "everyone" -> (listOf(currentUserId) + allProfileUids).distinct()
            else -> (listOf(currentUserId) + allContactUids + allProfileUids).distinct()
        }
    }

    fun viewStory(story: StoryItem) {
        _activeStoryForReplies.value = story
        if (!story.viewedBy.contains(currentUserId)) {
            viewModelScope.launch {
                socialRepo.markStoryViewed(story.id, currentUserId)
            }
        }
    }

    fun toggleStoryLike(story: StoryItem) {
        viewModelScope.launch {
            socialRepo.toggleStoryLike(story, currentUserId)
        }
    }

    fun sendStoryReply(story: StoryItem, text: String) {
        val myName = userAccount.value?.username ?: "User"
        viewModelScope.launch {
            socialRepo.sendStoryReply(story, currentUserId, myName, text)
                .onSuccess { _toastMessage.value = "Reply sent" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to reply" }
        }
    }

    fun deleteStory(storyId: String) {
        viewModelScope.launch {
            socialRepo.deleteStory(storyId)
                .onSuccess { _toastMessage.value = "Status deleted" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Delete failed" }
        }
    }

    fun createChannel(name: String, description: String) {
        val myName = userAccount.value?.username ?: "Creator"
        viewModelScope.launch {
            socialRepo.createChannel(currentUserId, myName, name, description)
                .onSuccess { _toastMessage.value = "Channel \"$name\" created" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Could not create channel" }
        }
    }

    fun toggleFollowChannel(channel: ChannelItem) {
        viewModelScope.launch {
            socialRepo.toggleFollowChannel(channel, currentUserId)
        }
    }

    // --- KCHAT AI Assistant, Inline @KCHAT AI & Wallpaper AI ---
    fun selectAiConversation(conversationId: String?) {
        _activeAiConversationId.value = conversationId
    }

    fun startNewAiConversation() {
        _activeAiConversationId.value = null
        _aiStreamingText.value = ""
    }

    fun sendAiAssistantPrompt(promptText: String) {
        val cleanPrompt = promptText.trim()
        if (cleanPrompt.isEmpty() || _aiBusy.value) return
        _aiBusy.value = true
        _aiStreamingText.value = ""

        viewModelScope.launch {
            try {
                var convoId = _activeAiConversationId.value
                val isFirstTurn = convoId == null
                if (convoId == null) {
                    val created = socialRepo.createAiConversation(
                        uid = currentUserId,
                        title = cleanPrompt.take(45),
                        chatScope = "assistant"
                    )
                    convoId = created.getOrThrow()
                    _activeAiConversationId.value = convoId
                }

                val history = activeAiMessages.value.map { it.role to it.content }
                val memories = aiMemories.value.map { it.memory }

                val fullReply = aiService.streamAssistantReply(
                    prompt = cleanPrompt,
                    historyPairs = history,
                    memories = memories,
                    chatScopeLabel = null,
                    onChunk = { partial -> _aiStreamingText.value = partial }
                )

                socialRepo.saveAiTurn(
                    uid = currentUserId,
                    conversationId = convoId,
                    userText = cleanPrompt,
                    modelText = fullReply,
                    newTitleIfFirst = if (isFirstTurn) cleanPrompt.take(48) else null
                ).getOrThrow()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _toastMessage.value = e.localizedMessage ?: "KCHAT AI could not respond right now"
            } finally {
                _aiBusy.value = false
                _aiStreamingText.value = ""
            }
        }
    }

    fun deleteAiConversation(conversationId: String) {
        viewModelScope.launch {
            if (_activeAiConversationId.value == conversationId) {
                _activeAiConversationId.value = null
            }
            socialRepo.deleteAiConversation(currentUserId, conversationId)
        }
    }

    fun addAiMemory(text: String) {
        viewModelScope.launch {
            socialRepo.addAiMemory(currentUserId, text)
                .onSuccess { _toastMessage.value = "Saved to KCHAT AI memory" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Could not save memory" }
        }
    }

    fun deleteAiMemory(memoryId: String) {
        viewModelScope.launch {
            socialRepo.deleteAiMemory(currentUserId, memoryId)
        }
    }

    fun askInlineAi(scopeKey: String, scopeLabel: String, question: String) {
        val clean = question.trim()
        if (clean.isEmpty()) return
        val noteId = "${System.currentTimeMillis()}"
        val currentList = _inlineAiNotes.value[scopeKey].orEmpty()
        _inlineAiNotes.value = _inlineAiNotes.value + (
            scopeKey to (currentList + InlineAiNote(noteId, clean, "Thinking...", isPending = true))
        )

        viewModelScope.launch {
            try {
                val memories = aiMemories.value.map { it.memory }
                val reply = aiService.streamAssistantReply(
                    prompt = clean,
                    historyPairs = currentList.takeLast(4).flatMap {
                        listOf("user" to it.question, "model" to it.answer)
                    },
                    memories = memories,
                    chatScopeLabel = scopeLabel,
                    onChunk = { partial ->
                        val updated = _inlineAiNotes.value[scopeKey].orEmpty().map {
                            if (it.id == noteId) it.copy(answer = partial, isPending = true) else it
                        }
                        _inlineAiNotes.value = _inlineAiNotes.value + (scopeKey to updated)
                    }
                )
                val finalUpdated = _inlineAiNotes.value[scopeKey].orEmpty().map {
                    if (it.id == noteId) it.copy(answer = reply, isPending = false) else it
                }
                _inlineAiNotes.value = _inlineAiNotes.value + (scopeKey to finalUpdated)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val errList = _inlineAiNotes.value[scopeKey].orEmpty().map {
                    if (it.id == noteId) it.copy(answer = "AI error: ${e.localizedMessage ?: "Try again"}", isPending = false) else it
                }
                _inlineAiNotes.value = _inlineAiNotes.value + (scopeKey to errList)
            }
        }
    }

    fun clearInlineAiNotes(scopeKey: String) {
        _inlineAiNotes.value = _inlineAiNotes.value - scopeKey
    }

    fun generateAiWallpaper(prompt: String) {
        _wallpaperState.value = UiState.Loading
        viewModelScope.launch {
            try {
                val bitmap = aiService.generateWallpaper(prompt)
                _wallpaperState.value = UiState.Success(bitmap)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _wallpaperState.value = UiState.Error(e.localizedMessage ?: "Wallpaper generation failed")
            }
        }
    }

    fun bitmapToWallpaperDataUri(bitmap: Bitmap): String {
        val scaled = if (bitmap.width > 720) {
            val h = (bitmap.height * (720f / bitmap.width)).toInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(bitmap, 720, h, true)
        } else bitmap
        val baos = ByteArrayOutputStream()
        var quality = 75
        scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos)
        while (baos.size() > 300_000 && quality > 30) {
            baos.reset()
            quality -= 15
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos)
        }
        val b64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
        return "data:image/jpeg;base64,$b64"
    }
}
