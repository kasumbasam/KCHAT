package com.example.ui

import android.content.Context
import android.graphics.Bitmap
import android.util.Base64
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiRepository
import com.example.auth.KchatAuthUser
import com.example.data.AiConversation
import com.example.data.AiMemory
import com.example.data.AiMessage
import com.example.data.CallRecord
import com.example.data.ChannelItem
import com.example.data.ChatGroup
import com.example.data.ContactEntry
import com.example.data.DeviceContactEntry
import com.example.data.GroupMessage
import com.example.data.KchatRepository
import com.example.data.KchatSocialRepository
import com.example.data.PrivateChat
import com.example.data.PrivateMessage
import com.example.data.PublicProfile
import com.example.data.KchatSqlDatabase
import com.example.data.SqlStorageStats
import com.example.data.StoryItem
import com.example.data.StoryReply
import com.example.data.UiState
import com.example.data.UserAccount
import com.example.util.AppPreferencesStore
import com.example.util.DeviceContactsHelper
import com.example.util.DeviceDriverSnapshot
import com.example.util.KchatDriverCoordinator
import com.example.util.KchatNetworkAdapter
import com.example.util.KchatSoundEngine
import com.example.util.NetworkAdapterState
import com.example.util.PendingOutboxTracker
import com.example.util.QueuedOutgoingMessage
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
    private val appContext: Context,
    private val repo: KchatRepository,
    private val socialRepo: KchatSocialRepository,
    private val aiService: AiRepository,
    private val outbox: PendingOutboxTracker,
    private val appPrefs: AppPreferencesStore,
    private val networkAdapter: KchatNetworkAdapter
) : ViewModel() {

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _presenceToast = MutableStateFlow<String?>(null)
    val presenceToast: StateFlow<String?> = _presenceToast.asStateFlow()

    private val _pendingOutboxCount = MutableStateFlow(outbox.pendingCount())
    val pendingOutboxCount: StateFlow<Int> = _pendingOutboxCount.asStateFlow()

    private val _isFlushingOutbox = MutableStateFlow(false)
    val isFlushingOutbox: StateFlow<Boolean> = _isFlushingOutbox.asStateFlow()

    private val _adaptiveMediaEnabled = MutableStateFlow(appPrefs.adaptiveMediaEnabled)
    val adaptiveMediaEnabled: StateFlow<Boolean> = _adaptiveMediaEnabled.asStateFlow()

    val networkState: StateFlow<NetworkAdapterState> = networkAdapter.state

    private val sqlDb = KchatSqlDatabase.getInstance(appContext)
    val deviceId = appPrefs.deviceId
    val sqlStorageStats: StateFlow<SqlStorageStats> = sqlDb.stats

    private val _driverSnapshot = MutableStateFlow(
        KchatDriverCoordinator.inspectSystemDrivers(
            context = appContext,
            networkState = networkAdapter.state.value,
            pendingOutboxCount = _pendingOutboxCount.value,
            screenSecurityEnabled = appPrefs.screenSecurityEnabled,
            appLockEnabled = appPrefs.appLockEnabled,
            adaptiveMediaEnabled = appPrefs.adaptiveMediaEnabled
        )
    )
    val driverSnapshot: StateFlow<DeviceDriverSnapshot> = _driverSnapshot.asStateFlow()

    private fun <T> Flow<T>.guardFirestore(defaultValue: T): Flow<T> = catch { e ->
        if (e is CancellationException) throw e
        _toastMessage.value = e.localizedMessage ?: "Sync error occurred"
        emit(defaultValue)
    }

    val userAccount: StateFlow<UserAccount?> = repo.observeUserAccount(currentUserId)
        .guardFirestore(null)
        .stateIn(viewModelScope, SharingStarted.Eagerly, repo.initialUserAccount(currentUserId))

    val publicProfiles: StateFlow<List<PublicProfile>> = repo.observePublicProfiles()
        .guardFirestore(emptyList())
        .stateIn(viewModelScope, SharingStarted.Eagerly, repo.initialPublicProfiles())

    val contacts: StateFlow<List<ContactEntry>> = repo.observeContacts(currentUserId)
        .guardFirestore(emptyList())
        .stateIn(viewModelScope, SharingStarted.Eagerly, repo.initialContacts(currentUserId))

    val privateChats: StateFlow<List<PrivateChat>> = repo.observePrivateChats(currentUserId)
        .guardFirestore(emptyList())
        .stateIn(viewModelScope, SharingStarted.Eagerly, repo.initialPrivateChats(currentUserId))

    val groups: StateFlow<List<ChatGroup>> = repo.observeGroups(currentUserId)
        .guardFirestore(emptyList())
        .stateIn(viewModelScope, SharingStarted.Eagerly, repo.initialGroups(currentUserId))

    val calls: StateFlow<List<CallRecord>> = socialRepo.observeCalls(currentUserId)
        .guardFirestore(emptyList())
        .stateIn(viewModelScope, SharingStarted.Eagerly, socialRepo.initialCalls(currentUserId))

    val stories: StateFlow<List<StoryItem>> = socialRepo.observeStories(currentUserId)
        .guardFirestore(emptyList())
        .stateIn(viewModelScope, SharingStarted.Eagerly, socialRepo.initialStories(currentUserId))

    val channels: StateFlow<List<ChannelItem>> = socialRepo.observeChannels()
        .guardFirestore(emptyList())
        .stateIn(viewModelScope, SharingStarted.Eagerly, socialRepo.initialChannels())

    val aiConversations: StateFlow<List<AiConversation>> = socialRepo.observeAiConversations(currentUserId)
        .guardFirestore(emptyList())
        .stateIn(viewModelScope, SharingStarted.Eagerly, socialRepo.initialAiConversations(currentUserId))

    val aiMemories: StateFlow<List<AiMemory>> = socialRepo.observeAiMemories(currentUserId)
        .guardFirestore(emptyList())
        .stateIn(viewModelScope, SharingStarted.Eagerly, socialRepo.initialAiMemories(currentUserId))

    val allAiMessagesByConversation: StateFlow<Map<String, List<AiMessage>>> =
        socialRepo.observeAllAiMessagesByConversation(currentUserId)
            .guardFirestore(emptyMap())
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val aiPhotoLimit: Int = 3
    private val _aiGeneratedPhotoCount = MutableStateFlow<Int>(appPrefs.getAiGeneratedPhotoCount(currentUserId))
    val aiGeneratedPhotoCount: StateFlow<Int> = _aiGeneratedPhotoCount.asStateFlow()

    private val _deviceContacts = MutableStateFlow<List<DeviceContactEntry>>(emptyList())
    val deviceContacts: StateFlow<List<DeviceContactEntry>> = _deviceContacts.asStateFlow()

    private val _matchedPhoneContacts = MutableStateFlow<Map<String, PublicProfile>>(emptyMap())
    val matchedPhoneContacts: StateFlow<Map<String, PublicProfile>> = _matchedPhoneContacts.asStateFlow()

    private val _syncingContacts = MutableStateFlow(false)
    val syncingContacts: StateFlow<Boolean> = _syncingContacts.asStateFlow()

    private val _screenSecurityEnabled = MutableStateFlow(appPrefs.screenSecurityEnabled)
    val screenSecurityEnabled: StateFlow<Boolean> = _screenSecurityEnabled.asStateFlow()

    private val _mutedGroupIds = MutableStateFlow(appPrefs.mutedGroupIds)
    val mutedGroupIds: StateFlow<Set<String>> = _mutedGroupIds.asStateFlow()

    private val _rememberAccountAndDevice = MutableStateFlow(appPrefs.rememberAccountAndDevice)
    val rememberAccountAndDevice: StateFlow<Boolean> = _rememberAccountAndDevice.asStateFlow()

    val trustedDeviceLabel: String = appPrefs.getTrustedDeviceLabel()
    val deviceDisplayName: String = appPrefs.getDeviceDisplayName()

    private val _activeTarget = MutableStateFlow<ChatTarget?>(null)
    val activeTarget: StateFlow<ChatTarget?> = _activeTarget.asStateFlow()

    val activePrivateMessages: StateFlow<List<PrivateMessage>> = _activeTarget.flatMapLatest { target ->
        if (target is ChatTarget.Private) {
            repo.observePrivateMessages(target.chatId, currentUserId).guardFirestore(emptyList())
        } else {
            flowOf(emptyList())
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val activeGroupMessages: StateFlow<List<GroupMessage>> = _activeTarget.flatMapLatest { target ->
        if (target is ChatTarget.Group) {
            repo.observeGroupMessages(target.groupId, currentUserId).guardFirestore(emptyList())
        } else {
            flowOf(emptyList())
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _activeAiConversationId = MutableStateFlow<String?>(null)
    val activeAiConversationId: StateFlow<String?> = _activeAiConversationId.asStateFlow()

    val activeAiMessages: StateFlow<List<AiMessage>> = _activeAiConversationId.flatMapLatest { convoId ->
        if (convoId != null) {
            socialRepo.observeAiMessages(currentUserId, convoId).guardFirestore(emptyList())
        } else {
            flowOf(emptyList())
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _aiStreamingText = MutableStateFlow("")
    val aiStreamingText: StateFlow<String> = _aiStreamingText.asStateFlow()

    private val _aiBusy = MutableStateFlow(false)
    val aiBusy: StateFlow<Boolean> = _aiBusy.asStateFlow()

    private val _aiImageState = MutableStateFlow<UiState<Bitmap>?>(null)
    val aiImageState: StateFlow<UiState<Bitmap>?> = _aiImageState.asStateFlow()

    private val _inlineAiNotes = MutableStateFlow<Map<String, List<InlineAiNote>>>(emptyMap())
    val inlineAiNotes: StateFlow<Map<String, List<InlineAiNote>>> = _inlineAiNotes.asStateFlow()

    private val _activeStoryForReplies = MutableStateFlow<StoryItem?>(null)
    val activeStoryReplies: StateFlow<List<StoryReply>> = _activeStoryForReplies.flatMapLatest { story ->
        if (story != null) {
            socialRepo.observeStoryReplies(story.id, story.authorId, currentUserId).guardFirestore(emptyList())
        } else {
            flowOf(emptyList())
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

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
        viewModelScope.launch {
            val cachedContacts = sqlDb.getAllDeviceContacts(currentUserId, deviceId)
            if (cachedContacts.isNotEmpty()) {
                _deviceContacts.value = cachedContacts.map { c ->
                    DeviceContactEntry(
                        contactId = c.contactId,
                        displayName = c.displayName,
                        phoneNumber = c.phoneNumber,
                        phoneHashes = c.phoneHashes
                    )
                }
                _matchedPhoneContacts.value = cachedContacts.mapNotNull { c ->
                    c.matchedProfile?.let { p -> c.contactId to p }
                }.toMap()
            }
            scanDeviceContacts(appContext, silent = true)
        }
        viewModelScope.launch {
            networkAdapter.state.collect { netState ->
                refreshDriverSnapshot()
                if (netState.isConnected && netState.isValidated) {
                    repo.syncCloudConnection()
                    flushPendingOutbox(silent = true)
                }
            }
        }
        viewModelScope.launch {
            combine(privateChats, userAccount, networkState) { chats, acc, net ->
                Triple(chats, acc, net)
            }.collect { (chats, acc, net) ->
                if (net.isConnected && acc?.deliveryReceipts != false) {
                    chats.filter {
                        it.lastMessageSenderId != currentUserId &&
                            it.lastMessageStatus == "sent" &&
                            (activeTarget.value as? ChatTarget.Private)?.chatId != it.id
                    }.forEach { chat ->
                        repo.markIncomingMessagesDelivered(chat.id, currentUserId)
                    }
                }
            }
        }
        viewModelScope.launch {
            while (true) {
                outbox.checkOverdueAndNotify()
                _pendingOutboxCount.value = outbox.pendingCount()
                refreshDriverSnapshot()
                delay(20_000L)
            }
        }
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
            } catch (e: CancellationException) {
                throw e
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
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            }
        }
    }

    fun ensureInitialized(user: KchatAuthUser) {
        appPrefs.hasSeenWelcome = true
        appPrefs.isSessionActive = true
        val cleanPhone = user.phoneNumber?.trim().orEmpty()
        val resolvedName = user.displayName?.trim()?.takeIf { it.isNotBlank() }
            ?: cleanPhone.takeIf { it.isNotBlank() }
            ?: "KCHAT User"
        appPrefs.upsertSavedAccount(
            SavedAccountSummary(
                uid = user.uid,
                username = resolvedName,
                phoneNumber = cleanPhone,
                lastActiveMs = System.currentTimeMillis(),
                rememberedDeviceName = deviceDisplayName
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

    fun setRememberAccountAndDevice(enabled: Boolean, currentUser: KchatAuthUser?) {
        appPrefs.rememberAccountAndDevice = enabled
        _rememberAccountAndDevice.value = enabled
        if (enabled && currentUser != null) {
            val cleanPhone = userAccount.value?.phoneNumber?.trim()?.takeIf { it.isNotBlank() }
                ?: currentUser.phoneNumber?.trim().orEmpty()
            appPrefs.upsertSavedAccount(
                SavedAccountSummary(
                    uid = currentUser.uid,
                    username = userAccount.value?.username?.ifBlank { currentUser.displayName ?: cleanPhone.ifBlank { "KCHAT User" } }
                        ?: currentUser.displayName?.takeIf { it.isNotBlank() }
                        ?: cleanPhone.takeIf { it.isNotBlank() }
                        ?: "KCHAT User",
                    phoneNumber = cleanPhone,
                    lastActiveMs = System.currentTimeMillis(),
                    rememberedDeviceName = deviceDisplayName
                )
            )
            _toastMessage.value = "Account & this device will stay remembered"
        } else if (!enabled) {
            _toastMessage.value = "Auto sign-in paused for this device"
        }
    }

    fun removeLinkedDevice(deviceLabel: String) {
        val currentList = userAccount.value?.linkedDevices.orEmpty()
        viewModelScope.launch {
            repo.removeLinkedDevice(currentUserId, currentList, deviceLabel)
                .onSuccess { _toastMessage.value = "Removed device from session list" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Could not remove device" }
        }
    }

    fun scanDeviceContacts(context: Context, silent: Boolean = false) {
        if (_syncingContacts.value) return
        _syncingContacts.value = true
        viewModelScope.launch {
            try {
                val localContacts = DeviceContactsHelper.readPhoneContacts(context)
                _deviceContacts.value = localContacts
                val hashes = localContacts.flatMap { it.phoneHashes }.distinct()
                val matchedByContact = if (hashes.isNotEmpty()) {
                    val matchedByHash = repo.findProfilesByPhoneHashes(hashes).getOrThrow()
                    buildMap {
                        localContacts.forEach { entry ->
                            val found = entry.phoneHashes.firstNotNullOfOrNull { h ->
                                matchedByHash[h]?.takeIf { it.userId != currentUserId }
                            }
                            if (found != null) {
                                put(entry.contactId, found)
                            }
                        }
                    }
                } else {
                    emptyMap()
                }
                _matchedPhoneContacts.value = matchedByContact
                if (!silent) {
                    if (hashes.isNotEmpty()) {
                        _toastMessage.value = "Synced ${localContacts.size} phone contacts (${matchedByContact.size} on KCHAT)"
                    } else {
                        _toastMessage.value = "No phone numbers found on device"
                    }
                }
                sqlDb.replaceDeviceContacts(currentUserId, deviceId, localContacts, matchedByContact)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!silent) {
                    _toastMessage.value = e.localizedMessage ?: "Could not scan phone contacts"
                }
            } finally {
                _syncingContacts.value = false
            }
        }
    }

    fun setScreenSecurityEnabled(enabled: Boolean) {
        appPrefs.screenSecurityEnabled = enabled
        _screenSecurityEnabled.value = enabled
        refreshDriverSnapshot()
        _toastMessage.value = if (enabled) "Screen security enabled" else "Screen security disabled"
    }

    fun setAdaptiveMediaEnabled(enabled: Boolean) {
        appPrefs.adaptiveMediaEnabled = enabled
        _adaptiveMediaEnabled.value = enabled
        refreshDriverSnapshot()
        _toastMessage.value = if (enabled) "Smart adaptive compression enabled" else "Full media preset enabled"
    }

    fun refreshNetworkAndDrivers(silent: Boolean = false) {
        networkAdapter.refreshNow()
        refreshDriverSnapshot()
        viewModelScope.launch {
            repo.syncCloudConnection()
            flushPendingOutbox(silent = silent)
        }
    }

    private fun refreshDriverSnapshot() {
        _driverSnapshot.value = KchatDriverCoordinator.inspectSystemDrivers(
            context = appContext,
            networkState = networkAdapter.state.value,
            pendingOutboxCount = _pendingOutboxCount.value,
            screenSecurityEnabled = _screenSecurityEnabled.value,
            appLockEnabled = appPrefs.appLockEnabled,
            adaptiveMediaEnabled = _adaptiveMediaEnabled.value
        )
    }

    fun flushPendingOutbox(silent: Boolean = false) {
        if (_isFlushingOutbox.value) return
        val queued = outbox.getQueuedMessages()
        if (queued.isEmpty()) {
            _pendingOutboxCount.value = outbox.pendingCount()
            refreshDriverSnapshot()
            if (!silent) {
                _toastMessage.value = "Network & messaging engine synced"
            }
            return
        }
        _isFlushingOutbox.value = true
        viewModelScope.launch {
            try {
                var delivered = 0
                val meName = userAccount.value?.username?.ifBlank { "Me" } ?: "Me"
                for (item in queued) {
                    val result = if (item.isGroup) {
                        val grp = groups.value.firstOrNull { it.id == item.targetId }
                        if (grp != null) {
                            repo.sendGroupMessage(
                                group = grp,
                                senderUid = currentUserId,
                                senderName = meName,
                                text = item.text,
                                messageType = item.messageType,
                                mediaData = item.mediaData,
                                mediaName = item.mediaName
                            ).map { item.targetId }
                        } else {
                            Result.failure(IllegalStateException("Group unavailable"))
                        }
                    } else {
                        repo.sendPrivateMessage(
                            senderUid = currentUserId,
                            senderName = meName,
                            recipientUid = item.targetId,
                            recipientName = item.targetName,
                            text = item.text,
                            messageType = item.messageType,
                            mediaData = item.mediaData,
                            mediaName = item.mediaName,
                            disappearingSeconds = item.disappearingSeconds
                        )
                    }
                    if (result.isSuccess) {
                        outbox.markSent(item.key)
                        delivered++
                    }
                }
                _pendingOutboxCount.value = outbox.pendingCount()
                refreshDriverSnapshot()
                if (!silent && delivered > 0) {
                    _toastMessage.value = "Delivered $delivered queued message(s)"
                }
            } finally {
                _isFlushingOutbox.value = false
            }
        }
    }

    override fun onCleared() {
        networkAdapter.unregister()
        super.onCleared()
    }

    fun toggleGroupMuted(groupId: String) {
        val next = _mutedGroupIds.value.toMutableSet()
        val nowMuted = if (next.contains(groupId)) {
            next.remove(groupId)
            false
        } else {
            next.add(groupId)
            true
        }
        appPrefs.mutedGroupIds = next
        _mutedGroupIds.value = next
        _toastMessage.value = if (nowMuted) "Group notifications muted" else "Group notifications on"
    }

    fun clearToast() { _toastMessage.value = null }
    fun showToast(message: String) { _toastMessage.value = message }
    fun clearPresenceToast() { _presenceToast.value = null }
    fun clearRecoveryCode() { _generatedRecoveryCode.value = null }
    fun resetWallpaperState() { _wallpaperState.value = null }
    fun clearAiImage() { _aiImageState.value = null }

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
        outbox.enqueueOutgoing(
            QueuedOutgoingMessage(
                key = pendingKey,
                isGroup = false,
                targetId = peerProfile.userId,
                targetName = peerProfile.username,
                text = text,
                messageType = messageType,
                mediaData = mediaData,
                mediaName = mediaName,
                disappearingSeconds = disappearing
            )
        )
        _pendingOutboxCount.value = outbox.pendingCount()
        refreshDriverSnapshot()
        if (!networkAdapter.state.value.isConnected) {
            _toastMessage.value = "Offline — queued for instant auto-delivery when connected"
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
                refreshDriverSnapshot()
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Message queued in smart outbox"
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
        outbox.enqueueOutgoing(
            QueuedOutgoingMessage(
                key = pendingKey,
                isGroup = true,
                targetId = group.id,
                targetName = group.name,
                text = text,
                messageType = messageType,
                mediaData = mediaData,
                mediaName = mediaName
            )
        )
        _pendingOutboxCount.value = outbox.pendingCount()
        refreshDriverSnapshot()
        if (!networkAdapter.state.value.isConnected) {
            _toastMessage.value = "Offline — queued for instant auto-delivery when connected"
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
                refreshDriverSnapshot()
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Group message queued in smart outbox"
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

    fun updateGroupDetails(groupId: String, name: String, description: String) {
        viewModelScope.launch {
            repo.updateGroupDetails(groupId, name, description)
                .onSuccess { _toastMessage.value = "Group details updated" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Could not update group" }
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

    fun updateProfile(username: String, about: String, phone: String, photoData: String?, clearPhoto: Boolean = false) {
        viewModelScope.launch {
            repo.updateProfile(currentUserId, username, about, phone, photoData, clearPhoto)
                .onSuccess {
                    val cleanName = username.trim().take(40).ifBlank {
                        userAccount.value?.username ?: "KCHAT User"
                    }
                    val cleanPhone = phone.trim().take(30).ifBlank {
                        userAccount.value?.phoneNumber.orEmpty()
                    }
                    appPrefs.upsertSavedAccount(
                        SavedAccountSummary(
                            uid = currentUserId,
                            username = cleanName,
                            phoneNumber = cleanPhone,
                            lastActiveMs = System.currentTimeMillis(),
                            rememberedDeviceName = deviceDisplayName
                        )
                    )
                    _toastMessage.value = "Profile updated"
                }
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
                .onSuccess {
                    sqlDb.clearAccountSession(currentUserId, deviceId)
                    onComplete()
                }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Account deletion failed" }
        }
    }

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
            ).onSuccess { _toastMessage.value = "Story published!" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Could not post story" }
        }
    }

    fun createPhotoStory(
        mediaData: String,
        caption: String,
        audience: String,
        allowSharing: Boolean,
        taggedNames: List<String>? = null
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
                text = caption.ifBlank { "Media story" },
                mediaData = mediaData,
                caption = caption.ifBlank { null },
                backgroundColor = 0xFF070B14L,
                fontStyle = "sans",
                textAlign = "center",
                bold = false,
                italic = false,
                audience = audience,
                visibleToUids = visibleUids,
                allowSharing = allowSharing,
                taggedNames = taggedNames?.ifEmpty { null },
                expiryHours = me?.storyExpiryHours ?: 24L
            ).onSuccess { _toastMessage.value = "Story published!" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Could not publish story" }
        }
    }

    fun createVoiceStory(
        audioData: String,
        caption: String,
        audience: String,
        allowSharing: Boolean,
        taggedNames: List<String>? = null
    ) {
        val me = userAccount.value
        val myProfile = publicProfiles.value.firstOrNull { it.userId == currentUserId }
        val visibleUids = computeStoryAudienceUids(audience)
        viewModelScope.launch {
            socialRepo.createStory(
                authorUid = currentUserId,
                authorName = me?.username ?: "Me",
                authorPhotoData = myProfile?.photoData,
                storyType = "voice",
                text = caption.ifBlank { "Voice note story" },
                mediaData = audioData,
                caption = caption.ifBlank { null },
                backgroundColor = 0xFF0B6CF5L,
                fontStyle = "sans",
                textAlign = "center",
                bold = false,
                italic = false,
                audience = audience,
                visibleToUids = visibleUids,
                allowSharing = allowSharing,
                taggedNames = taggedNames?.ifEmpty { null },
                expiryHours = me?.storyExpiryHours ?: 24L
            ).onSuccess { _toastMessage.value = "Voice story published!" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Could not publish voice story" }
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

    fun selectAiConversation(conversationId: String?) {
        _activeAiConversationId.value = conversationId
    }

    fun startNewAiConversation() {
        _activeAiConversationId.value = null
        _aiStreamingText.value = ""
        _aiImageState.value = null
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

    fun sendAiVoiceMessage(audioDataUri: String, durationSec: Int) {
        if (audioDataUri.isBlank() || _aiBusy.value) return
        _aiBusy.value = true
        _aiStreamingText.value = ""
        val sec = durationSec.coerceAtLeast(1)
        val label = "Voice message (0:${sec.toString().padStart(2, '0')})"

        viewModelScope.launch {
            try {
                var convoId = _activeAiConversationId.value
                val isFirstTurn = convoId == null
                if (convoId == null) {
                    val created = socialRepo.createAiConversation(
                        uid = currentUserId,
                        title = label,
                        chatScope = "assistant"
                    )
                    convoId = created.getOrThrow()
                    _activeAiConversationId.value = convoId
                }

                val history = activeAiMessages.value.map { it.role to it.content }
                val memories = aiMemories.value.map { it.memory }

                val fullReply = aiService.streamAssistantReply(
                    prompt = label,
                    historyPairs = history,
                    memories = memories,
                    chatScopeLabel = null,
                    voiceDurationSec = sec,
                    onChunk = { partial -> _aiStreamingText.value = partial }
                )

                socialRepo.saveAiTurn(
                    uid = currentUserId,
                    conversationId = convoId,
                    userText = label,
                    modelText = fullReply,
                    newTitleIfFirst = if (isFirstTurn) label else null,
                    userMediaType = "voice",
                    userMediaData = audioDataUri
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

    fun sendAiImageMessage(imageDataUri: String, imageBitmap: Bitmap, promptText: String) {
        if (_aiBusy.value) return
        val cleanPrompt = promptText.trim()
        val displayPrompt = cleanPrompt.ifBlank { "Please interpret this picture" }
        _aiBusy.value = true
        _aiStreamingText.value = ""

        viewModelScope.launch {
            try {
                var convoId = _activeAiConversationId.value
                val isFirstTurn = convoId == null
                if (convoId == null) {
                    val created = socialRepo.createAiConversation(
                        uid = currentUserId,
                        title = displayPrompt.take(45),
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
                    imageBitmap = imageBitmap,
                    onChunk = { partial -> _aiStreamingText.value = partial }
                )

                socialRepo.saveAiTurn(
                    uid = currentUserId,
                    conversationId = convoId,
                    userText = displayPrompt,
                    modelText = fullReply,
                    newTitleIfFirst = if (isFirstTurn) "Photo · ${displayPrompt.take(36)}" else null,
                    userMediaType = "image",
                    userMediaData = imageDataUri
                ).getOrThrow()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _toastMessage.value = e.localizedMessage ?: "KCHAT AI could not interpret this picture right now"
            } finally {
                _aiBusy.value = false
                _aiStreamingText.value = ""
            }
        }
    }

    fun generateAiImage(prompt: String) {
        val clean = prompt.trim()
        if (clean.isEmpty()) return
        val currentCount = appPrefs.getAiGeneratedPhotoCount(currentUserId)
        _aiGeneratedPhotoCount.value = currentCount
        if (currentCount >= aiPhotoLimit) {
            val limitMsg = "You have used all $aiPhotoLimit generated photos for your account."
            _aiImageState.value = UiState.Error(limitMsg)
            _toastMessage.value = limitMsg
            return
        }
        _aiImageState.value = UiState.Loading
        viewModelScope.launch {
            try {
                val bmp = aiService.generateImage(clean)
                val updatedCount = appPrefs.incrementAiGeneratedPhotoCount(currentUserId)
                _aiGeneratedPhotoCount.value = updatedCount
                _aiImageState.value = UiState.Success(bmp)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _aiImageState.value = UiState.Error(e.localizedMessage ?: "Image generation failed")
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
