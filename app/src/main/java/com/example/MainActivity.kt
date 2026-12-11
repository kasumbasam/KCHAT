package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.KchatAiService
import com.example.auth.authStateFlow
import com.example.auth.onAddAnotherAccountClicked
import com.example.auth.signOut
import com.example.data.KchatRepository
import com.example.data.KchatSocialRepository
import com.example.data.PublicProfile
import com.example.data.StoryItem
import com.example.ui.AddGroupMembersDialog
import com.example.ui.AppLockScreen
import com.example.ui.AuthScreen
import com.example.ui.CallOverlayDialog
import com.example.ui.ChatDetailPane
import com.example.ui.ChatTarget
import com.example.ui.ChatThemeAndWallpaperDialog
import com.example.ui.ContactInfoDialog
import com.example.ui.CreateChannelDialog
import com.example.ui.GroupVoiceChatOverlayDialog
import com.example.ui.HomeTabsPane
import com.example.ui.InAppBrowserDialog
import com.example.ui.KchatAiOrb
import com.example.ui.KchatAiScreen
import com.example.ui.KchatViewModel
import com.example.ui.MessageSearchDialog
import com.example.ui.MyStatusDialog
import com.example.ui.NewChatPickerDialog
import com.example.ui.NewGroupDialog
import com.example.ui.PhotoStoryComposerDialog
import com.example.ui.ProfileSettingsScreen
import com.example.ui.StatusPrivacyDialog
import com.example.ui.StoryViewerDialog
import com.example.ui.TextStoryComposerDialog
import com.example.ui.WelcomeOnboardingScreen
import com.example.ui.theme.KchatFontOption
import com.example.ui.theme.KchatTheme
import com.example.ui.theme.KchatThemeMode
import com.example.ui.theme.LocalKchatPalette
import com.example.util.AppIconManager
import com.example.util.AppPreferencesStore
import com.example.util.PendingOutboxTracker
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            KchatRootApp()
        }
    }
}

private enum class SecondaryRoute {
    NONE, AI_ASSISTANT, SETTINGS
}

@Composable
fun KchatRootApp() {
    val context = LocalContext.current
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val appPrefs = remember(context) { AppPreferencesStore(context.applicationContext) }

    val authUser by Firebase.auth.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    var hasSeenWelcome by remember { mutableStateOf(appPrefs.hasSeenWelcome) }
    var unlockedThisSession by remember {
        mutableStateOf(!appPrefs.appLockEnabled || appPrefs.appLockPin.length != 4)
    }

    val user = authUser
    if (user == null) {
        KchatTheme {
            if (!hasSeenWelcome) {
                WelcomeOnboardingScreen(
                    onContinueToSignIn = {
                        appPrefs.hasSeenWelcome = true
                        hasSeenWelcome = true
                    }
                )
            } else {
                AuthScreen(onAuthSuccess = {})
            }
        }
    } else if (!unlockedThisSession && appPrefs.appLockEnabled && appPrefs.appLockPin.length == 4) {
        KchatTheme {
            AppLockScreen(
                expectedPin = appPrefs.appLockPin,
                onUnlocked = { unlockedThisSession = true }
            )
        }
    } else {
        key(user.uid) {
            AuthenticatedKchatShell(
                firebaseUser = user,
                credentialManager = credentialManager,
                appPrefs = appPrefs
            )
        }
    }
}

@Composable
private fun AuthenticatedKchatShell(
    firebaseUser: FirebaseUser,
    credentialManager: CredentialManager,
    appPrefs: AppPreferencesStore
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val outbox = remember(context) { PendingOutboxTracker(context.applicationContext) }
    val viewModel: KchatViewModel = viewModel(
        key = firebaseUser.uid,
        factory = viewModelFactory {
            initializer {
                KchatViewModel(
                    currentUserId = firebaseUser.uid,
                    repo = KchatRepository(context.applicationContext),
                    socialRepo = KchatSocialRepository(context.applicationContext),
                    aiService = KchatAiService(),
                    outbox = outbox,
                    appPrefs = appPrefs
                )
            }
        }
    )

    LaunchedEffect(firebaseUser.uid) {
        viewModel.ensureInitialized(firebaseUser)
    }

    val userAccount by viewModel.userAccount.collectAsStateWithLifecycle()
    val publicProfiles by viewModel.publicProfiles.collectAsStateWithLifecycle()
    val contacts by viewModel.contacts.collectAsStateWithLifecycle()
    val privateChats by viewModel.privateChats.collectAsStateWithLifecycle()
    val groups by viewModel.groups.collectAsStateWithLifecycle()
    val calls by viewModel.calls.collectAsStateWithLifecycle()
    val stories by viewModel.stories.collectAsStateWithLifecycle()
    val channels by viewModel.channels.collectAsStateWithLifecycle()
    val aiConversations by viewModel.aiConversations.collectAsStateWithLifecycle()
    val activeAiConvoId by viewModel.activeAiConversationId.collectAsStateWithLifecycle()
    val aiMessages by viewModel.activeAiMessages.collectAsStateWithLifecycle()
    val aiStreamingText by viewModel.aiStreamingText.collectAsStateWithLifecycle()
    val aiBusy by viewModel.aiBusy.collectAsStateWithLifecycle()
    val aiMemories by viewModel.aiMemories.collectAsStateWithLifecycle()
    val activeTarget by viewModel.activeTarget.collectAsStateWithLifecycle()
    val privateMessages by viewModel.activePrivateMessages.collectAsStateWithLifecycle()
    val groupMessages by viewModel.activeGroupMessages.collectAsStateWithLifecycle()
    val inlineAiMap by viewModel.inlineAiNotes.collectAsStateWithLifecycle()
    val activeCall by viewModel.activeCall.collectAsStateWithLifecycle()
    val callSeconds by viewModel.callSeconds.collectAsStateWithLifecycle()
    val activeVoiceGroupId by viewModel.activeVoiceGroupId.collectAsStateWithLifecycle()
    val groupVoiceSeconds by viewModel.groupVoiceSeconds.collectAsStateWithLifecycle()
    val pendingOutboxCount by viewModel.pendingOutboxCount.collectAsStateWithLifecycle()
    val wallpaperState by viewModel.wallpaperState.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
    val presenceToast by viewModel.presenceToast.collectAsStateWithLifecycle()
    val generatedRecoveryCode by viewModel.generatedRecoveryCode.collectAsStateWithLifecycle()
    val activeStoryReplies by viewModel.activeStoryReplies.collectAsStateWithLifecycle()

    var hasNotifPermission by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        )
    }
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
    }

    LaunchedEffect(Unit) {
        if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    var appLockEnabled by remember { mutableStateOf(appPrefs.appLockEnabled) }
    var enterToSend by remember { mutableStateOf(appPrefs.enterToSend) }
    var savedAccounts by remember(firebaseUser.uid) { mutableStateOf(appPrefs.getSavedAccounts()) }

    val themeMode = KchatThemeMode.fromKey(userAccount?.theme)
    val fontOption = KchatFontOption.fromKey(userAccount?.font)

    KchatTheme(themeMode = themeMode, fontOption = fontOption) {
        val palette = LocalKchatPalette.current
        val snackbarHostState = remember { SnackbarHostState() }

        LaunchedEffect(toastMessage) {
            val msg = toastMessage
            if (!msg.isNullOrBlank()) {
                snackbarHostState.showSnackbar(msg)
                viewModel.clearToast()
            }
        }

        LaunchedEffect(presenceToast) {
            if (presenceToast != null) {
                delay(2800L)
                viewModel.clearPresenceToast()
            }
        }

        var secondaryRoute by remember { mutableStateOf(SecondaryRoute.NONE) }
        var showNewChatPicker by remember { mutableStateOf(false) }
        var showNewGroupDialog by remember { mutableStateOf(false) }
        var showContactInfoDialog by remember { mutableStateOf(false) }
        var showGroupInfoDialog by remember { mutableStateOf(false) }
        var showAddGroupMembersDialog by remember { mutableStateOf(false) }
        var showThemeDialog by remember { mutableStateOf(false) }
        var showSearchDialog by remember { mutableStateOf(false) }
        var showTextStoryComposer by remember { mutableStateOf(false) }
        var showPhotoStoryComposer by remember { mutableStateOf(false) }
        var showMyStatusDialog by remember { mutableStateOf(false) }
        var showStoryPrivacyDialog by remember { mutableStateOf(false) }
        var showCreateChannelDialog by remember { mutableStateOf(false) }
        var viewingStoryId by remember { mutableStateOf<String?>(null) }
        var storyAudience by remember { mutableStateOf("all_contacts") }
        var browserUrl by remember { mutableStateOf<String?>(null) }

        val openExternalOrInAppUrl: (String) -> Unit = { url ->
            if (userAccount?.inAppBrowserEnabled ?: true) {
                browserUrl = url
            } else {
                try {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                } catch (_: Exception) {
                    viewModel.showToast("Could not open link")
                }
            }
        }

        val myProfile = remember(publicProfiles, firebaseUser.uid) {
            publicProfiles.firstOrNull { it.userId == firebaseUser.uid }
        }

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = palette.bg,
            contentWindowInsets = WindowInsets(0, 0, 0, 0)
        ) { _ ->
            Box(modifier = Modifier.fillMaxSize()) {
                when (secondaryRoute) {
                    SecondaryRoute.AI_ASSISTANT -> {
                        KchatAiScreen(
                            conversations = aiConversations,
                            activeConversationId = activeAiConvoId,
                            messages = aiMessages,
                            streamingText = aiStreamingText,
                            isBusy = aiBusy,
                            memories = aiMemories,
                            onBack = { secondaryRoute = SecondaryRoute.NONE },
                            onSendPrompt = viewModel::sendAiAssistantPrompt,
                            onSelectConversation = viewModel::selectAiConversation,
                            onNewChat = viewModel::startNewAiConversation,
                            onDeleteConversation = viewModel::deleteAiConversation,
                            onAddMemory = viewModel::addAiMemory,
                            onDeleteMemory = viewModel::deleteAiMemory
                        )
                    }

                    SecondaryRoute.SETTINGS -> {
                        ProfileSettingsScreen(
                            userAccount = userAccount,
                            myProfile = myProfile,
                            contacts = contacts,
                            privateChats = privateChats,
                            groups = groups,
                            currentUserId = firebaseUser.uid,
                            generatedRecoveryCode = generatedRecoveryCode,
                            appLockEnabled = appLockEnabled,
                            enterToSend = enterToSend,
                            savedAccounts = savedAccounts,
                            hasNotificationPermission = hasNotifPermission,
                            onBack = { secondaryRoute = SecondaryRoute.NONE },
                            onUpdateProfile = viewModel::updateProfile,
                            onUpdateUserPreferences = viewModel::updateUserPreferences,
                            onSetAppLock = { enabled, pin ->
                                appPrefs.appLockEnabled = enabled
                                appPrefs.appLockPin = pin
                                appLockEnabled = enabled
                                viewModel.showToast(if (enabled) "App Lock enabled" else "App Lock disabled")
                            },
                            onSetEnterToSend = { enabled ->
                                appPrefs.enterToSend = enabled
                                enterToSend = enabled
                            },
                            onApplyAppIcon = { key ->
                                AppIconManager.applyIcon(context, key)
                            },
                            onOpenTestUrl = openExternalOrInAppUrl,
                            onRequestNotificationPermission = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            },
                            onAddAnotherAccount = {
                                onAddAnotherAccountClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    onAuthSuccess = {
                                        savedAccounts = appPrefs.getSavedAccounts()
                                        secondaryRoute = SecondaryRoute.NONE
                                        viewModel.showToast("Account switched")
                                    },
                                    onAuthError = { msg -> viewModel.showToast(msg) },
                                    scope = scope
                                )
                            },
                            onGenerateRecoveryCode = viewModel::generateRecoveryCode,
                            onClearRecoveryCode = viewModel::clearRecoveryCode,
                            onUnblockContact = { entry ->
                                val p = publicProfiles.firstOrNull { it.userId == entry.contactUid }
                                    ?: PublicProfile(userId = entry.contactUid, username = entry.contactUsername)
                                viewModel.addOrUpdateContact(p, blocked = false, toastOnSuccess = "${entry.contactUsername} unblocked")
                            },
                            onSignOut = {
                                signOut(
                                    credentialManager = credentialManager,
                                    scope = scope,
                                    onBeforeSignOut = { viewModel.onBeforeSignOut() }
                                )
                            },
                            onDeleteAccount = {
                                viewModel.deleteAccount {
                                    signOut(credentialManager = credentialManager, scope = scope)
                                }
                            }
                        )
                    }

                    SecondaryRoute.NONE -> {
                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxSize()
                                .windowInsetsPadding(WindowInsets.safeDrawing)
                        ) {
                            val isTabletSplit = maxWidth >= 840.dp
                            val currentTarget = activeTarget

                            val homePane: @Composable (Modifier) -> Unit = { mod ->
                                HomeTabsPane(
                                    currentUserId = firebaseUser.uid,
                                    userAccount = userAccount,
                                    publicProfiles = publicProfiles,
                                    contacts = contacts,
                                    privateChats = privateChats,
                                    groups = groups,
                                    calls = calls,
                                    stories = stories,
                                    channels = channels,
                                    activeTarget = currentTarget,
                                    onOpenPrivateChat = viewModel::openPrivateChat,
                                    onOpenGroupChat = viewModel::openGroupChat,
                                    onOpenAiAssistant = { secondaryRoute = SecondaryRoute.AI_ASSISTANT },
                                    onOpenNewChatPicker = { showNewChatPicker = true },
                                    onOpenNewGroupDialog = { showNewGroupDialog = true },
                                    onOpenSettings = { secondaryRoute = SecondaryRoute.SETTINGS },
                                    onToggleDnd = { dnd ->
                                        viewModel.updateUserPreferences(
                                            mapOf("dndMode" to dnd),
                                            if (dnd) "Do Not Disturb enabled" else "Do Not Disturb off"
                                        )
                                    },
                                    onStartCall = viewModel::startCall,
                                    onOpenTextStoryComposer = { showTextStoryComposer = true },
                                    onOpenPhotoStoryComposer = { showPhotoStoryComposer = true },
                                    onOpenMyStatus = { showMyStatusDialog = true },
                                    onOpenStoryPrivacy = { showStoryPrivacyDialog = true },
                                    onOpenStoryViewer = { story ->
                                        viewModel.viewStory(story)
                                        viewingStoryId = story.id
                                    },
                                    onOpenCreateChannel = { showCreateChannelDialog = true },
                                    onToggleFollowChannel = viewModel::toggleFollowChannel,
                                    pendingOutboxCount = pendingOutboxCount,
                                    modifier = mod
                                )
                            }

                            val detailPane: @Composable (Modifier, Boolean) -> Unit = { mod, showBack ->
                                val target = currentTarget
                                if (target == null) {
                                    Box(
                                        modifier = mod.fillMaxSize().background(palette.bg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            KchatAiOrb(size = 72.dp)
                                            Spacer(modifier = Modifier.height(14.dp))
                                            Text("Select a chat to start messaging", style = MaterialTheme.typography.titleLarge, color = palette.text)
                                            Text("Messages, voice notes, stories & AI are synced in real time.", style = MaterialTheme.typography.bodyMedium, color = palette.muted)
                                        }
                                    }
                                } else {
                                    val peerProfile = if (target is ChatTarget.Private) {
                                        publicProfiles.firstOrNull { it.userId == target.peerUid }
                                            ?: PublicProfile(userId = target.peerUid, username = contacts.firstOrNull { it.contactUid == target.peerUid }?.contactUsername ?: "KCHAT User")
                                    } else null
                                    val contactEntry = if (target is ChatTarget.Private) {
                                        contacts.firstOrNull { it.contactUid == target.peerUid }
                                    } else null
                                    val pChat = if (target is ChatTarget.Private) {
                                        privateChats.firstOrNull { it.id == target.chatId }
                                    } else null
                                    val grp = if (target is ChatTarget.Group) {
                                        groups.firstOrNull { it.id == target.groupId }
                                    } else null
                                    val scopeKey = if (target is ChatTarget.Private) "chat_${target.peerUid}" else "group_${(target as ChatTarget.Group).groupId}"

                                    LaunchedEffect(privateMessages.size, target) {
                                        if (target is ChatTarget.Private) viewModel.markActiveChatReadIfNeeded()
                                    }

                                    ChatDetailPane(
                                        currentUserId = firebaseUser.uid,
                                        target = target,
                                        userAccount = userAccount,
                                        peerProfile = peerProfile,
                                        contactEntry = contactEntry,
                                        privateChat = pChat,
                                        privateMessages = privateMessages,
                                        group = grp,
                                        groupMessages = groupMessages,
                                        inlineAiNotes = inlineAiMap[scopeKey].orEmpty(),
                                        showBackButton = showBack,
                                        onBack = viewModel::closeActiveChat,
                                        onSendPrivate = { text, type, mediaData, mediaName, reply ->
                                            if (peerProfile != null) {
                                                viewModel.sendPrivateMessage(peerProfile, text, type, mediaData, mediaName, reply)
                                            }
                                        },
                                        onSendGroup = { text, type, mediaData, mediaName, reply ->
                                            if (grp != null) {
                                                viewModel.sendGroupMessage(grp, text, type, mediaData, mediaName, reply)
                                            }
                                        },
                                        onEditMessage = { msgId, newText ->
                                            when (target) {
                                                is ChatTarget.Private -> viewModel.editMessage(false, target.chatId, msgId, newText)
                                                is ChatTarget.Group -> viewModel.editMessage(true, target.groupId, msgId, newText)
                                            }
                                        },
                                        onRevokeMessage = { msgId ->
                                            when (target) {
                                                is ChatTarget.Private -> viewModel.revokeMessage(false, target.chatId, msgId)
                                                is ChatTarget.Group -> viewModel.revokeMessage(true, target.groupId, msgId)
                                            }
                                        },
                                        onHideForMe = { msgId ->
                                            if (target is ChatTarget.Private) viewModel.hidePrivateMessageForMe(target.chatId, msgId)
                                        },
                                        onTogglePin = { wrapper ->
                                            if (target is ChatTarget.Private && wrapper.privateMessage != null) {
                                                viewModel.togglePinPrivate(target.chatId, wrapper.privateMessage)
                                            } else if (target is ChatTarget.Group && wrapper.groupMessage != null) {
                                                viewModel.togglePinGroup(target.groupId, wrapper.groupMessage)
                                            }
                                        },
                                        onToggleStar = { wrapper ->
                                            if (target is ChatTarget.Private && wrapper.privateMessage != null) {
                                                viewModel.toggleStarPrivate(target.chatId, wrapper.privateMessage)
                                            } else if (target is ChatTarget.Group && wrapper.groupMessage != null) {
                                                viewModel.toggleStarGroup(target.groupId, wrapper.groupMessage)
                                            }
                                        },
                                        onClearChat = {
                                            if (target is ChatTarget.Private) viewModel.clearPrivateChat(target.chatId)
                                        },
                                        onStartCall = viewModel::startCall,
                                        onAddContact = { profile ->
                                            viewModel.addOrUpdateContact(profile, toastOnSuccess = "${profile.username} added to contacts")
                                        },
                                        onBlockContact = { profile ->
                                            viewModel.addOrUpdateContact(profile, blocked = true, toastOnSuccess = "${profile.username} blocked")
                                        },
                                        onOpenInfo = {
                                            if (target is ChatTarget.Private) showContactInfoDialog = true else showGroupInfoDialog = true
                                        },
                                        onOpenThemeModal = {
                                            viewModel.resetWallpaperState()
                                            showThemeDialog = true
                                        },
                                        onOpenMessageSearch = { showSearchDialog = true },
                                        onClearInlineAi = { viewModel.clearInlineAiNotes(scopeKey) },
                                        onShowToast = viewModel::showToast,
                                        pendingOutboxCount = pendingOutboxCount,
                                        enterToSend = enterToSend,
                                        onStartGroupVoiceChat = viewModel::startGroupVoiceChat,
                                        onOpenUrl = openExternalOrInAppUrl,
                                        modifier = mod
                                    )
                                }
                            }

                            if (isTabletSplit) {
                                Row(modifier = Modifier.fillMaxSize()) {
                                    homePane(Modifier.width(360.dp).fillMaxHeight())
                                    Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(palette.border))
                                    detailPane(Modifier.weight(1f).fillMaxHeight(), false)
                                }
                            } else {
                                if (currentTarget == null) {
                                    homePane(Modifier.fillMaxSize())
                                } else {
                                    detailPane(Modifier.fillMaxSize(), true)
                                }
                            }
                        }
                    }
                }

                // Online Presence Pop-up Toast
                AnimatedVisibility(
                    visible = presenceToast != null,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(top = 12.dp, start = 20.dp, end = 20.dp)
                ) {
                    Surface(
                        color = palette.panel,
                        shape = RoundedCornerShape(14.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, palette.accent)
                    ) {
                        Text(
                            text = presenceToast.orEmpty(),
                            color = palette.accent,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }

        // --- Dialogs & Overlays ---
        if (showNewChatPicker) {
            NewChatPickerDialog(
                currentUserId = firebaseUser.uid,
                profiles = publicProfiles,
                onDismiss = { showNewChatPicker = false },
                onSelectProfile = { profile ->
                    viewModel.addOrUpdateContact(profile)
                    viewModel.openPrivateChat(profile.userId)
                }
            )
        }

        if (showNewGroupDialog) {
            NewGroupDialog(
                currentUserId = firebaseUser.uid,
                profiles = publicProfiles,
                onDismiss = { showNewGroupDialog = false },
                onCreateGroup = { name, members ->
                    viewModel.createGroup(name, members) { groupId ->
                        viewModel.openGroupChat(groupId)
                    }
                }
            )
        }

        val currentTarget = activeTarget
        if (showContactInfoDialog && currentTarget is ChatTarget.Private) {
            val peer = publicProfiles.firstOrNull { it.userId == currentTarget.peerUid }
                ?: PublicProfile(userId = currentTarget.peerUid, username = "Contact")
            val entry = contacts.firstOrNull { it.contactUid == currentTarget.peerUid }
            ContactInfoDialog(
                profile = peer,
                contact = entry,
                customLists = userAccount?.customLists.orEmpty(),
                onDismiss = { showContactInfoDialog = false },
                onUpdateContact = { pinned, hidden, muted, favorite, blocked, listTag, disappearing ->
                    viewModel.addOrUpdateContact(
                        profile = peer,
                        pinned = pinned,
                        hidden = hidden,
                        muted = muted,
                        favorite = favorite,
                        blocked = blocked,
                        listTag = listTag,
                        disappearingSeconds = disappearing
                    )
                },
                onRemoveContact = { viewModel.removeContact(currentTarget.peerUid) }
            )
        }

        if (showGroupInfoDialog && currentTarget is ChatTarget.Group) {
            val grp = groups.firstOrNull { it.id == currentTarget.groupId }
            if (grp != null) {
                AlertDialog(
                    onDismissRequest = { showGroupInfoDialog = false },
                    title = { Text("${grp.name} (${grp.memberUids.size} / 5,000)") },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    showGroupInfoDialog = false
                                    viewModel.startGroupVoiceChat(grp)
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF2563EB),
                                    contentColor = Color.White
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Start Voice Chat", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = {
                                    showGroupInfoDialog = false
                                    showAddGroupMembersDialog = true
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Add Members") }
                            Text("Members (${grp.memberNames.size}):", fontWeight = FontWeight.Bold)
                            Column(modifier = Modifier.height(180.dp).verticalScroll(rememberScrollState())) {
                                grp.memberNames.forEach { memberName ->
                                    Text("• $memberName", color = palette.text)
                                }
                            }
                        }
                    },
                    confirmButton = { TextButton(onClick = { showGroupInfoDialog = false }) { Text("Close") } }
                )
            }
        }

        if (showAddGroupMembersDialog && currentTarget is ChatTarget.Group) {
            val grp = groups.firstOrNull { it.id == currentTarget.groupId }
            if (grp != null) {
                AddGroupMembersDialog(
                    group = grp,
                    allProfiles = publicProfiles,
                    onDismiss = { showAddGroupMembersDialog = false },
                    onAddMembers = { newMembers -> viewModel.addMembersToGroup(grp, newMembers) }
                )
            }
        }

        if (showThemeDialog && currentTarget != null) {
            val isGroup = currentTarget is ChatTarget.Group
            val contact = if (currentTarget is ChatTarget.Private) contacts.firstOrNull { it.contactUid == currentTarget.peerUid } else null
            val grp = if (currentTarget is ChatTarget.Group) groups.firstOrNull { it.id == currentTarget.groupId } else null

            ChatThemeAndWallpaperDialog(
                isGroup = isGroup,
                currentTheme = (if (isGroup) grp?.theme else contact?.theme) ?: "default",
                currentWallpaper = (if (isGroup) grp?.wallpaper else contact?.wallpaper).orEmpty(),
                wallpaperState = wallpaperState,
                onDismiss = { showThemeDialog = false },
                onApplyTheme = { themeKey, wallpaperKey, customData ->
                    if (currentTarget is ChatTarget.Private) {
                        val peer = publicProfiles.firstOrNull { it.userId == currentTarget.peerUid }
                            ?: PublicProfile(userId = currentTarget.peerUid, username = "Contact")
                        viewModel.addOrUpdateContact(
                            profile = peer,
                            theme = themeKey,
                            wallpaper = wallpaperKey,
                            customWallpaperData = customData,
                            toastOnSuccess = "Chat appearance updated"
                        )
                    } else if (currentTarget is ChatTarget.Group) {
                        viewModel.updateGroupTheme(currentTarget.groupId, themeKey, wallpaperKey)
                    }
                },
                onGenerateAiWallpaper = viewModel::generateAiWallpaper,
                onBitmapToDataUri = viewModel::bitmapToWallpaperDataUri
            )
        }

        if (showSearchDialog && currentTarget != null) {
            val pairs = if (currentTarget is ChatTarget.Private) {
                privateMessages.map { it.senderName to it.text }
            } else {
                groupMessages.map { it.senderName to it.text }
            }
            MessageSearchDialog(messages = pairs, onDismiss = { showSearchDialog = false })
        }

        if (showTextStoryComposer) {
            TextStoryComposerDialog(
                initialAudience = storyAudience,
                onDismiss = { showTextStoryComposer = false },
                onPublish = { text, bg, fontStyle, align, bold, italic, aud, allowShare ->
                    viewModel.createTextStory(text, bg, fontStyle, align, bold, italic, aud, allowShare, emptyList())
                }
            )
        }

        if (showPhotoStoryComposer) {
            PhotoStoryComposerDialog(
                initialAudience = storyAudience,
                onDismiss = { showPhotoStoryComposer = false },
                onPublish = { media, caption, aud, allowShare ->
                    viewModel.createPhotoStory(media, caption, aud, allowShare)
                }
            )
        }

        if (showMyStatusDialog) {
            val myStories = stories.filter { it.authorId == firebaseUser.uid }
            MyStatusDialog(
                myStories = myStories,
                onDismiss = { showMyStatusDialog = false },
                onViewStory = { story ->
                    showMyStatusDialog = false
                    viewModel.viewStory(story)
                    viewingStoryId = story.id
                },
                onDeleteStory = viewModel::deleteStory
            )
        }

        if (showStoryPrivacyDialog) {
            StatusPrivacyDialog(
                selectedAudience = storyAudience,
                onSelect = { storyAudience = it },
                onDismiss = { showStoryPrivacyDialog = false }
            )
        }

        if (showCreateChannelDialog) {
            CreateChannelDialog(
                onDismiss = { showCreateChannelDialog = false },
                onCreate = viewModel::createChannel
            )
        }

        val viewerStory: StoryItem? = viewingStoryId?.let { id -> stories.firstOrNull { it.id == id } }
        if (viewerStory != null) {
            StoryViewerDialog(
                story = viewerStory,
                currentUserId = firebaseUser.uid,
                replies = activeStoryReplies,
                onDismiss = { viewingStoryId = null },
                onToggleLike = { viewModel.toggleStoryLike(viewerStory) },
                onSendReply = { replyText -> viewModel.sendStoryReply(viewerStory, replyText) }
            )
        }

        val call = activeCall
        if (call != null) {
            CallOverlayDialog(
                call = call,
                currentUserId = firebaseUser.uid,
                elapsedSeconds = callSeconds,
                onEndCall = viewModel::endActiveCall
            )
        }

        val voiceGroup = activeVoiceGroupId?.let { vid -> groups.firstOrNull { it.id == vid } }
        if (voiceGroup != null) {
            GroupVoiceChatOverlayDialog(
                group = voiceGroup,
                currentUserId = firebaseUser.uid,
                elapsedSeconds = groupVoiceSeconds,
                onLeaveVoiceChat = { viewModel.leaveGroupVoiceChat(voiceGroup) }
            )
        }

        val openUrl = browserUrl
        if (openUrl != null) {
            InAppBrowserDialog(
                initialUrl = openUrl,
                onDismiss = { browserUrl = null }
            )
        }
    }
}
