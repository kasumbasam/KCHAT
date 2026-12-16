package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.FirebaseAiRepository
import com.example.ai.PlaceholderAiRepository
import com.example.auth.KchatAuthUser
import com.example.auth.LocalAuthSession
import com.example.auth.attemptAutoSignIn
import com.example.auth.findActivity
import com.example.auth.isFirebaseConfigured
import com.example.auth.restoreActiveLocalSessionIfPresent
import com.example.auth.signOut
import com.example.auth.toKchatAuthUser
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
import com.example.ui.GroupInfoSheetDialog
import com.example.ui.GroupVoiceChatOverlayDialog
import com.example.ui.HomeTabsPane
import com.example.ui.InAppBrowserDialog
import com.example.ui.KchatAiOrb
import com.example.ui.KchatAiScreen
import com.example.ui.KchatTechAmbientBackground
import com.example.ui.KchatViewModel
import com.example.ui.MessageSearchDialog
import com.example.ui.MyQrCodeDialog
import com.example.ui.MyStatusDialog
import com.example.ui.NewChatPickerDialog
import com.example.ui.NewGroupDialog
import com.example.ui.PhotoStoryComposerDialog
import com.example.ui.ProfileSettingsScreen
import com.example.ui.QuickDialpadDialog
import com.example.ui.SettingsSection
import com.example.ui.StatusArchiveDialog
import com.example.ui.StatusPrivacyDialog
import com.example.ui.StoryViewerDialog
import com.example.ui.TextStoryComposerDialog
import com.example.ui.NeonWelcomeScreen
import com.example.ui.theme.KchatFontOption
import com.example.ui.theme.KchatTheme
import com.example.ui.theme.KchatThemeMode
import com.example.ui.theme.LocalKchatPalette
import com.example.util.AppIconManager
import com.example.util.AppPreferencesStore
import com.example.util.KchatNetworkAdapter
import com.example.util.PendingOutboxTracker
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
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
    val scope = rememberCoroutineScope()
    val appPrefs = remember(context) { AppPreferencesStore(context.applicationContext) }
    val firebaseReady = remember(context) { isFirebaseConfigured(context) }
    val firebaseAuth = remember(firebaseReady) { if (firebaseReady) Firebase.auth else null }
    val localAuthUser by LocalAuthSession.currentUser.collectAsStateWithLifecycle()

    val initialAuthUser = remember {
        if (firebaseReady) firebaseAuth?.currentUser?.toKchatAuthUser() ?: restoreActiveLocalSessionIfPresent(context)
        else restoreActiveLocalSessionIfPresent(context)
    }
    var authUser by remember { mutableStateOf<KchatAuthUser?>(initialAuthUser) }
    var rememberAccountAndDevice by remember { mutableStateOf(appPrefs.rememberAccountAndDevice) }
    var rememberedAccount by remember { mutableStateOf(appPrefs.getPreferredSavedAccount()) }
    var suppressAutoSignInOnce by remember { mutableStateOf(false) }
    var isCheckingSession by remember { mutableStateOf(false) }

    LaunchedEffect(firebaseReady, localAuthUser) {
        if (!firebaseReady) {
            authUser = localAuthUser ?: restoreActiveLocalSessionIfPresent(context)
            if (authUser != null) {
                isCheckingSession = false
                suppressAutoSignInOnce = false
                rememberedAccount = appPrefs.getPreferredSavedAccount()
            }
        }
    }

    DisposableEffect(firebaseAuth) {
        val authInstance = firebaseAuth
        if (authInstance == null) {
            onDispose { }
        } else {
            val listener = FirebaseAuth.AuthStateListener { auth ->
                authUser = auth.currentUser?.toKchatAuthUser() ?: restoreActiveLocalSessionIfPresent(context)
                if (authUser != null) {
                    appPrefs.isSessionActive = true
                    appPrefs.hasSeenWelcome = true
                    isCheckingSession = false
                    suppressAutoSignInOnce = false
                    rememberedAccount = appPrefs.getPreferredSavedAccount()
                }
            }
            authInstance.addAuthStateListener(listener)
            onDispose { authInstance.removeAuthStateListener(listener) }
        }
    }

    LaunchedEffect(Unit) {
        if (authUser == null && !suppressAutoSignInOnce) {
            val restored = restoreActiveLocalSessionIfPresent(context)
            if (restored != null) {
                authUser = restored
                isCheckingSession = false
            } else {
                attemptAutoSignIn(
                    context = context,
                    rememberAccountAndDevice = appPrefs.rememberAccountAndDevice,
                    onAuthSuccess = {
                        val signedIn = if (firebaseReady) firebaseAuth?.currentUser?.toKchatAuthUser() else LocalAuthSession.currentUser.value
                        authUser = signedIn ?: restoreActiveLocalSessionIfPresent(context)
                        isCheckingSession = false
                    },
                    onUnauthenticated = {
                        isCheckingSession = false
                    }
                )
            }
        } else {
            isCheckingSession = false
        }
    }

    // Skip welcome & login automatically once signed in on this install (until uninstall, data clear, or account deletion).
    var hasSeenWelcome by remember {
        mutableStateOf(appPrefs.hasSeenWelcome || initialAuthUser != null || appPrefs.getSavedAccounts().isNotEmpty() || appPrefs.lastSignedInUid.isNotBlank())
    }
    var unlockedThisSession by remember {
        mutableStateOf(!appPrefs.appLockEnabled || appPrefs.appLockPin.length != 4)
    }

    val user = authUser
    if (!hasSeenWelcome && user == null) {
        KchatTheme {
            NeonWelcomeScreen(
                onContinueToSignIn = {
                    appPrefs.hasSeenWelcome = true
                    hasSeenWelcome = true
                }
            )
        }
    } else if (isCheckingSession && user == null) {
        KchatTheme {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(LocalKchatPalette.current.bg),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = LocalKchatPalette.current.accent)
            }
        }
    } else if (user == null) {
        KchatTheme {
            AuthScreen(
                onAuthSuccess = {
                    suppressAutoSignInOnce = false
                    val logged = if (firebaseReady) firebaseAuth?.currentUser?.toKchatAuthUser() else LocalAuthSession.currentUser.value
                    authUser = logged ?: restoreActiveLocalSessionIfPresent(context)
                    rememberedAccount = appPrefs.getPreferredSavedAccount()
                },
                rememberedAccount = if (rememberAccountAndDevice) rememberedAccount else null,
                deviceDisplayName = appPrefs.getDeviceDisplayName(),
                rememberAccountAndDevice = rememberAccountAndDevice,
                onRememberAccountAndDeviceChange = { enabled ->
                    appPrefs.rememberAccountAndDevice = enabled
                    rememberAccountAndDevice = enabled
                },
                onForgetRememberedAccount = {
                    appPrefs.clearAllRememberedAccounts()
                    rememberedAccount = null
                }
            )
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
                appPrefs = appPrefs,
                onSessionSignedOut = { forgotDevice, accountDeleted ->
                    suppressAutoSignInOnce = true
                    appPrefs.isSessionActive = false
                    authUser = null
                    if (accountDeleted) {
                        appPrefs.hasSeenWelcome = false
                        hasSeenWelcome = false
                    }
                    if (forgotDevice) {
                        appPrefs.clearAllRememberedAccounts()
                        rememberedAccount = null
                    } else {
                        rememberedAccount = appPrefs.getPreferredSavedAccount()
                    }
                    rememberAccountAndDevice = appPrefs.rememberAccountAndDevice
                }
            )
        }
    }
}

@Composable
private fun AuthenticatedKchatShell(
    firebaseUser: KchatAuthUser,
    appPrefs: AppPreferencesStore,
    onSessionSignedOut: (Boolean, Boolean) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val outbox = remember(context) { PendingOutboxTracker(context.applicationContext) }
    val networkAdapter = remember(context) { KchatNetworkAdapter(context.applicationContext) }
    val firebaseReady = remember(context) { isFirebaseConfigured(context) }
    val viewModel: KchatViewModel = viewModel(
        key = firebaseUser.uid,
        factory = viewModelFactory {
            initializer {
                KchatViewModel(
                    currentUserId = firebaseUser.uid,
                    appContext = context.applicationContext,
                    repo = KchatRepository(context.applicationContext),
                    socialRepo = KchatSocialRepository(context.applicationContext),
                    aiService = if (firebaseReady) FirebaseAiRepository() else PlaceholderAiRepository(),
                    outbox = outbox,
                    appPrefs = appPrefs,
                    networkAdapter = networkAdapter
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
    val deviceContacts by viewModel.deviceContacts.collectAsStateWithLifecycle()
    val matchedPhoneContacts by viewModel.matchedPhoneContacts.collectAsStateWithLifecycle()
    val syncingContacts by viewModel.syncingContacts.collectAsStateWithLifecycle()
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
    val aiImageState by viewModel.aiImageState.collectAsStateWithLifecycle()
    val aiMemories by viewModel.aiMemories.collectAsStateWithLifecycle()
    val aiGeneratedPhotoCount by viewModel.aiGeneratedPhotoCount.collectAsStateWithLifecycle()
    val allAiMessagesByConversation by viewModel.allAiMessagesByConversation.collectAsStateWithLifecycle()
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
    val screenSecurityEnabled by viewModel.screenSecurityEnabled.collectAsStateWithLifecycle()
    val mutedGroupIds by viewModel.mutedGroupIds.collectAsStateWithLifecycle()
    val networkState by viewModel.networkState.collectAsStateWithLifecycle()
    val driverSnapshot by viewModel.driverSnapshot.collectAsStateWithLifecycle()
    val isFlushingOutbox by viewModel.isFlushingOutbox.collectAsStateWithLifecycle()
    val adaptiveMediaEnabled by viewModel.adaptiveMediaEnabled.collectAsStateWithLifecycle()
    val rememberAccountAndDevice by viewModel.rememberAccountAndDevice.collectAsStateWithLifecycle()
    val sqlStorageStats by viewModel.sqlStorageStats.collectAsStateWithLifecycle()
    val statusArchiveEnabled by viewModel.statusArchiveEnabled.collectAsStateWithLifecycle()
    val archivedStories by viewModel.archivedStories.collectAsStateWithLifecycle()
    val themeModePreference by viewModel.themeModePreference.collectAsStateWithLifecycle()
    val defaultChatTheme by viewModel.defaultChatTheme.collectAsStateWithLifecycle()
    val defaultChatWallpaper by viewModel.defaultChatWallpaper.collectAsStateWithLifecycle()
    val defaultCustomWallpaperData by viewModel.defaultCustomWallpaperData.collectAsStateWithLifecycle()
    val mediaVisibilityEnabled by viewModel.mediaVisibilityEnabled.collectAsStateWithLifecycle()
    val chatFontSize by viewModel.chatFontSize.collectAsStateWithLifecycle()
    val voiceTranscriptsEnabled by viewModel.voiceTranscriptsEnabled.collectAsStateWithLifecycle()
    val keepChatsArchived by viewModel.keepChatsArchived.collectAsStateWithLifecycle()
    val backupConfig by viewModel.backupConfig.collectAsStateWithLifecycle()
    val wifiTransferStatus by viewModel.wifiTransferStatus.collectAsStateWithLifecycle()
    val voiceTranscripts by viewModel.voiceTranscripts.collectAsStateWithLifecycle()

    // Apply FLAG_SECURE dynamically when user enables Screen Security
    SideEffect {
        val window = context.findActivity()?.window ?: return@SideEffect
        if (screenSecurityEnabled) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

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

    var appLockEnabled by remember { mutableStateOf(appPrefs.appLockEnabled) }
    var enterToSend by remember { mutableStateOf(appPrefs.enterToSend) }
    var savedAccounts by remember(firebaseUser.uid) { mutableStateOf(appPrefs.getSavedAccounts()) }

    val themeMode = KchatThemeMode.fromKey(themeModePreference.ifBlank { userAccount?.theme })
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

        var selectedHomeTab by remember { mutableIntStateOf(0) }
        var secondaryRoute by remember { mutableStateOf(SecondaryRoute.NONE) }
        var selectedSettingsSection by remember { mutableStateOf(SettingsSection.HUB) }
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
        var showStatusArchiveDialog by remember { mutableStateOf(false) }
        var showCreateChannelDialog by remember { mutableStateOf(false) }
        var showMyQrDialog by remember { mutableStateOf(false) }
        var showDialpadDialog by remember { mutableStateOf(false) }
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

        val shareInviteToContact: (String, String?) -> Unit = { recipientLabel, phone ->
            val targetName = recipientLabel.ifBlank { phone ?: "friend" }
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(
                    Intent.EXTRA_TEXT,
                    "Hey $targetName! Join me on KCHAT so we can message and call in real time."
                )
            }
            try {
                context.startActivity(Intent.createChooser(sendIntent, "Invite to KCHAT"))
            } catch (_: Exception) {
                viewModel.showToast("No sharing app available")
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
                            aiImageState = aiImageState,
                            memories = aiMemories,
                            onBack = {
                                viewModel.startNewAiConversation()
                                secondaryRoute = SecondaryRoute.NONE
                            },
                            onSendPrompt = viewModel::sendAiAssistantPrompt,
                            onGenerateImage = viewModel::generateAiImage,
                            onClearAiImage = viewModel::clearAiImage,
                            onSelectConversation = viewModel::selectAiConversation,
                            onNewChat = viewModel::startNewAiConversation,
                            onDeleteConversation = viewModel::deleteAiConversation,
                            onAddMemory = viewModel::addAiMemory,
                            onDeleteMemory = viewModel::deleteAiMemory,
                            onOpenUrl = openExternalOrInAppUrl,
                            showFirebaseNotice = false,
                            generatedPhotoCount = aiGeneratedPhotoCount,
                            maxGeneratedPhotos = viewModel.aiPhotoLimit,
                            allConversationMessages = allAiMessagesByConversation,
                            onSendVoiceMessage = viewModel::sendAiVoiceMessage,
                            onSendImageMessage = viewModel::sendAiImageMessage,
                            onShowToast = viewModel::showToast
                        )
                    }

                    SecondaryRoute.SETTINGS -> {
                        ProfileSettingsScreen(
                            initialSection = selectedSettingsSection,
                            userAccount = userAccount,
                            myProfile = myProfile,
                            contacts = contacts,
                            privateChats = privateChats,
                            groups = groups,
                            currentUserId = firebaseUser.uid,
                            generatedRecoveryCode = generatedRecoveryCode,
                            appLockEnabled = appLockEnabled,
                            screenSecurityEnabled = screenSecurityEnabled,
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
                            onSetScreenSecurity = viewModel::setScreenSecurityEnabled,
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
                                    val alreadyGranted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.POST_NOTIFICATIONS
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (alreadyGranted) {
                                        hasNotifPermission = true
                                    } else {
                                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                } else {
                                    hasNotifPermission = true
                                }
                            },
                            onAddAnotherAccount = {
                                signOut(
                                    context = context,
                                    scope = scope,
                                    onBeforeSignOut = { viewModel.onBeforeSignOut() },
                                    onSignOutComplete = { onSessionSignedOut(false, false) }
                                )
                            },
                            onSwitchSavedAccount = { acc ->
                                if (!firebaseReady) {
                                    appPrefs.isSessionActive = true
                                    LocalAuthSession.signInWithSavedAccount(acc)
                                    savedAccounts = appPrefs.getSavedAccounts()
                                    secondaryRoute = SecondaryRoute.NONE
                                    viewModel.showToast("Switched to ${acc.phoneNumber.ifBlank { acc.username }}")
                                } else {
                                    signOut(
                                        context = context,
                                        scope = scope,
                                        onBeforeSignOut = { viewModel.onBeforeSignOut() },
                                        onSignOutComplete = { onSessionSignedOut(false, false) }
                                    )
                                }
                            },
                            onGenerateRecoveryCode = viewModel::generateRecoveryCode,
                            onClearRecoveryCode = viewModel::clearRecoveryCode,
                            onUnblockContact = { entry ->
                                val p = publicProfiles.firstOrNull { it.userId == entry.contactUid }
                                    ?: PublicProfile(userId = entry.contactUid, username = entry.contactUsername)
                                viewModel.addOrUpdateContact(p, blocked = false, toastOnSuccess = "${entry.contactUsername} unblocked")
                            },
                            onOpenMyQr = { showMyQrDialog = true },
                            onSignOut = {
                                signOut(
                                    context = context,
                                    scope = scope,
                                    onBeforeSignOut = { viewModel.onBeforeSignOut() },
                                    onSignOutComplete = { onSessionSignedOut(false, false) }
                                )
                            },
                            onSignOutAndForgetDevice = {
                                signOut(
                                    context = context,
                                    scope = scope,
                                    onBeforeSignOut = { viewModel.onBeforeSignOut() },
                                    onSignOutComplete = { onSessionSignedOut(true, false) }
                                )
                            },
                            onDeleteAccount = {
                                viewModel.deleteAccount {
                                    signOut(
                                        context = context,
                                        scope = scope,
                                        onSignOutComplete = {
                                            onSessionSignedOut(true, true)
                                        }
                                    )
                                }
                            },
                            rememberAccountAndDevice = rememberAccountAndDevice,
                            trustedDeviceLabel = viewModel.trustedDeviceLabel,
                            onSetRememberAccountAndDevice = { enabled ->
                                viewModel.setRememberAccountAndDevice(enabled, firebaseUser)
                                savedAccounts = appPrefs.getSavedAccounts()
                            },
                            onRemoveLinkedDevice = viewModel::removeLinkedDevice,
                            sqlStorageStats = sqlStorageStats,
                            networkState = networkState,
                            driverSnapshot = driverSnapshot,
                            pendingOutboxCount = pendingOutboxCount,
                            isFlushingOutbox = isFlushingOutbox,
                            adaptiveMediaEnabled = adaptiveMediaEnabled,
                            onRefreshAndFlush = { viewModel.refreshNetworkAndDrivers(silent = false) },
                            onSetAdaptiveMediaEnabled = viewModel::setAdaptiveMediaEnabled,
                            statusArchiveEnabled = statusArchiveEnabled,
                            archivedStoriesCount = archivedStories.size,
                            onSetStatusArchive = viewModel::setStatusArchiveEnabled,
                            onOpenStatusArchive = { showStatusArchiveDialog = true },
                            publicProfiles = publicProfiles,
                            themeModePreference = themeModePreference,
                            defaultChatTheme = defaultChatTheme,
                            defaultChatWallpaper = defaultChatWallpaper,
                            defaultCustomWallpaperData = defaultCustomWallpaperData,
                            mediaVisibilityEnabled = mediaVisibilityEnabled,
                            chatFontSize = chatFontSize,
                            voiceTranscriptsEnabled = voiceTranscriptsEnabled,
                            keepChatsArchived = keepChatsArchived,
                            backupConfig = backupConfig,
                            wifiTransferStatus = wifiTransferStatus,
                            onSetThemeMode = viewModel::setThemeModePreference,
                            onSetDefaultChatAppearance = viewModel::setDefaultChatAppearance,
                            onSetMediaVisibility = viewModel::setMediaVisibilityEnabled,
                            onSetChatFontSize = viewModel::setChatFontSize,
                            onSetVoiceTranscripts = viewModel::setVoiceTranscriptsEnabled,
                            onSetKeepChatsArchived = viewModel::setKeepChatsArchived,
                            onUpdateBackupConfig = viewModel::updateBackupConfig,
                            onCreateAndSaveBackup = viewModel::createAndSaveBackup,
                            onRestoreBackupPayload = viewModel::restoreBackupPayload,
                            onStartWifiTransferHosting = viewModel::startWifiTransferHosting,
                            onStopWifiTransferHosting = viewModel::stopWifiTransferHosting,
                            onReceiveWifiTransfer = viewModel::receiveWifiTransferFromSender,
                            onResetWifiTransferState = viewModel::resetWifiTransferState,
                            onExportIndividualChat = viewModel::exportIndividualChatTranscript,
                            onArchiveAllChats = viewModel::archiveAllChats,
                            onClearAllMessages = viewModel::clearAllMessages,
                            onDeleteAllChats = viewModel::deleteAllChats,
                            onShowToast = viewModel::showToast
                        )
                    }

                    SecondaryRoute.NONE -> {
                        BoxWithConstraints(
                            modifier = Modifier.fillMaxSize()
                        ) {
                            val isTabletSplit = maxWidth >= 840.dp
                            val currentTarget = activeTarget

                            val homePane: @Composable (Modifier) -> Unit = { mod ->
                                HomeTabsPane(
                                    selectedTab = selectedHomeTab,
                                    onSelectTab = { selectedHomeTab = it },
                                    currentUserId = firebaseUser.uid,
                                    userAccount = userAccount,
                                    publicProfiles = publicProfiles,
                                    contacts = contacts,
                                    deviceContacts = deviceContacts,
                                    matchedPhoneContacts = matchedPhoneContacts,
                                    syncingContacts = syncingContacts,
                                    privateChats = privateChats,
                                    groups = groups,
                                    calls = calls,
                                    stories = stories,
                                    channels = channels,
                                    activeTarget = currentTarget,
                                    onOpenPrivateChat = viewModel::openPrivateChat,
                                    onOpenGroupChat = viewModel::openGroupChat,
                                    onOpenAiAssistant = {
                                        viewModel.startNewAiConversation()
                                        secondaryRoute = SecondaryRoute.AI_ASSISTANT
                                    },
                                    onOpenNewChatPicker = { showNewChatPicker = true },
                                    onOpenNewGroupDialog = { showNewGroupDialog = true },
                                    onOpenSettingsSection = { sec ->
                                        selectedSettingsSection = sec
                                        secondaryRoute = SecondaryRoute.SETTINGS
                                    },
                                    onOpenMyQr = { showMyQrDialog = true },
                                    onOpenDialpad = { showDialpadDialog = true },
                                    onScanPhoneContacts = { silent ->
                                        viewModel.scanDeviceContacts(context, silent = silent)
                                    },
                                    onInvitePhoneContact = { dc ->
                                        shareInviteToContact(dc.displayName, dc.phoneNumber)
                                    },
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
                                    onPublishTextStory = { text, bg, font, align, bold, italic, aud, allowShare, tags, stickerMedia ->
                                        viewModel.createTextStory(text, bg, font, align, bold, italic, aud, allowShare, tags, stickerMedia)
                                    },
                                    onPublishPhotoStory = { media, caption, aud, allowShare, tags ->
                                        viewModel.createPhotoStory(media, caption, aud, allowShare, tags)
                                    },
                                    onPublishVoiceStory = { audio, caption, aud, allowShare, tags ->
                                        viewModel.createVoiceStory(audio, caption, aud, allowShare, tags)
                                    },
                                    onGenerateStoryAiImage = { prompt, onSuccess, onError ->
                                        viewModel.generateStoryAiImage(prompt, onSuccess, onError)
                                    },
                                    onAddAnotherAccount = {
                                        signOut(
                                            context = context,
                                            scope = scope,
                                            onBeforeSignOut = { viewModel.onBeforeSignOut() },
                                            onSignOutComplete = { onSessionSignedOut(false, false) }
                                        )
                                    },
                                    onSignOut = {
                                        signOut(
                                            context = context,
                                            scope = scope,
                                            onBeforeSignOut = { viewModel.onBeforeSignOut() },
                                            onSignOutComplete = { onSessionSignedOut(false, false) }
                                        )
                                    },
                                    pendingOutboxCount = pendingOutboxCount,
                                    networkState = networkState,
                                    isFlushingOutbox = isFlushingOutbox,
                                    onOpenSystemDrivers = {
                                        selectedSettingsSection = SettingsSection.SYSTEM_DRIVERS
                                        secondaryRoute = SecondaryRoute.SETTINGS
                                    },
                                    sqlStorageStats = sqlStorageStats,
                                    trustedDeviceLabel = viewModel.trustedDeviceLabel,
                                    statusArchiveEnabled = statusArchiveEnabled,
                                    archivedStoriesCount = archivedStories.size,
                                    onOpenStatusArchive = { showStatusArchiveDialog = true },
                                    onSetChatArchived = viewModel::setChatArchived,
                                    modifier = mod
                                )
                            }

                            val detailPane: @Composable (Modifier, Boolean) -> Unit = { mod, showBack ->
                                val target = currentTarget
                                if (target == null) {
                                    KchatTechAmbientBackground(modifier = mod.fillMaxSize()) {
                                        Column(
                                            modifier = Modifier.align(Alignment.Center),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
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
                                        networkState = networkState,
                                        adaptiveMediaEnabled = adaptiveMediaEnabled,
                                        onStartGroupVoiceChat = viewModel::startGroupVoiceChat,
                                        onOpenUrl = openExternalOrInAppUrl,
                                        defaultChatTheme = defaultChatTheme,
                                        defaultChatWallpaper = defaultChatWallpaper,
                                        defaultCustomWallpaperData = defaultCustomWallpaperData,
                                        chatFontSize = chatFontSize,
                                        voiceTranscriptsEnabled = voiceTranscriptsEnabled,
                                        isArchived = contactEntry?.hidden == true,
                                        voiceTranscripts = voiceTranscripts,
                                        onRequestVoiceTranscript = viewModel::requestVoiceTranscript,
                                        onSavePhotoMessage = viewModel::savePhotoMessage,
                                        onToggleArchiveChat = viewModel::setChatArchived,
                                        modifier = mod.windowInsetsPadding(WindowInsets.safeDrawing)
                                    )
                                }
                            }

                            if (isTabletSplit) {
                                Row(modifier = Modifier.fillMaxSize()) {
                                    homePane(Modifier.width(380.dp).fillMaxHeight())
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
        if (showMyQrDialog) {
            MyQrCodeDialog(
                username = userAccount?.username ?: firebaseUser.displayName ?: "KCHAT User",
                uid = firebaseUser.uid,
                phoneNumber = userAccount?.phoneNumber.orEmpty(),
                photoData = myProfile?.photoData,
                onDismiss = { showMyQrDialog = false }
            )
        }

        if (showDialpadDialog) {
            QuickDialpadDialog(
                currentUserId = firebaseUser.uid,
                profiles = publicProfiles,
                matchedPhoneContacts = matchedPhoneContacts,
                deviceContacts = deviceContacts,
                onDismiss = { showDialpadDialog = false },
                onStartCall = viewModel::startCall,
                onInvitePhoneNumber = { num ->
                    shareInviteToContact(num, num)
                }
            )
        }

        if (showNewChatPicker) {
            NewChatPickerDialog(
                currentUserId = firebaseUser.uid,
                profiles = publicProfiles,
                matchedPhoneContacts = matchedPhoneContacts,
                deviceContacts = deviceContacts,
                onDismiss = { showNewChatPicker = false },
                onSelectProfile = { profile ->
                    viewModel.addOrUpdateContact(profile)
                    viewModel.openPrivateChat(profile.userId)
                },
                onInviteDeviceContact = { dc ->
                    shareInviteToContact(dc.displayName, dc.phoneNumber)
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
                onRemoveContact = { viewModel.removeContact(currentTarget.peerUid) },
                onStartCall = viewModel::startCall,
                onOpenMessageSearch = {
                    showContactInfoDialog = false
                    showSearchDialog = true
                }
            )
        }

        if (showGroupInfoDialog && currentTarget is ChatTarget.Group) {
            val grp = groups.firstOrNull { it.id == currentTarget.groupId }
            if (grp != null) {
                GroupInfoSheetDialog(
                    group = grp,
                    groupMessages = groupMessages,
                    isMuted = mutedGroupIds.contains(grp.id),
                    onDismiss = { showGroupInfoDialog = false },
                    onStartVoiceChat = { viewModel.startGroupVoiceChat(grp) },
                    onOpenAddMembers = { showAddGroupMembersDialog = true },
                    onOpenMessageSearch = { showSearchDialog = true },
                    onToggleMute = { viewModel.toggleGroupMuted(grp.id) },
                    onOpenThemeModal = {
                        viewModel.resetWallpaperState()
                        showThemeDialog = true
                    },
                    onUpdateGroupDetails = { newName, newDesc ->
                        viewModel.updateGroupDetails(grp.id, newName, newDesc)
                    }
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
                publicProfiles = publicProfiles,
                currentUserId = firebaseUser.uid,
                myReadReceiptsEnabled = userAccount?.readReceipts ?: true,
                storyExpiryHours = userAccount?.storyExpiryHours ?: 24L,
                onDismiss = { showMyStatusDialog = false },
                onViewStory = { story ->
                    showMyStatusDialog = false
                    viewModel.viewStory(story)
                    viewingStoryId = story.id
                },
                onForwardStory = { targetStory, peer ->
                    viewModel.forwardStory(targetStory, peer)
                },
                onDeleteStory = viewModel::deleteStory
            )
        }

        if (showStoryPrivacyDialog) {
            StatusPrivacyDialog(
                selectedAudience = storyAudience,
                selectedExpiryHours = userAccount?.storyExpiryHours ?: 24L,
                statusArchiveEnabled = statusArchiveEnabled,
                archivedStoriesCount = archivedStories.size,
                onSelect = { storyAudience = it },
                onSelectExpiryHours = { hrs ->
                    viewModel.updateUserPreferences(
                        mapOf("storyExpiryHours" to hrs),
                        "Story limit set to ${hrs}h"
                    )
                },
                onToggleStatusArchive = viewModel::setStatusArchiveEnabled,
                onOpenStatusArchive = { showStatusArchiveDialog = true },
                onDismiss = { showStoryPrivacyDialog = false }
            )
        }

        if (showStatusArchiveDialog) {
            StatusArchiveDialog(
                archivedStories = archivedStories,
                statusArchiveEnabled = statusArchiveEnabled,
                publicProfiles = publicProfiles,
                currentUserId = firebaseUser.uid,
                myReadReceiptsEnabled = userAccount?.readReceipts ?: true,
                onToggleStatusArchive = viewModel::setStatusArchiveEnabled,
                onViewStory = { archivedStory ->
                    showStatusArchiveDialog = false
                    viewingStoryId = archivedStory.id
                },
                onDeleteStory = viewModel::deleteStory,
                onDismiss = { showStatusArchiveDialog = false }
            )
        }

        if (showCreateChannelDialog) {
            CreateChannelDialog(
                onDismiss = { showCreateChannelDialog = false },
                onCreate = viewModel::createChannel
            )
        }

        val viewerStory: StoryItem? = viewingStoryId?.let { id ->
            stories.firstOrNull { it.id == id } ?: archivedStories.firstOrNull { it.id == id }
        }
        if (viewerStory != null) {
            val viewerStoryList = if (stories.any { it.id == viewerStory.id }) stories else archivedStories
            StoryViewerDialog(
                story = viewerStory,
                currentUserId = firebaseUser.uid,
                replies = activeStoryReplies,
                allStories = viewerStoryList,
                publicProfiles = publicProfiles,
                myReadReceiptsEnabled = userAccount?.readReceipts ?: true,
                storyExpiryHours = userAccount?.storyExpiryHours ?: 24L,
                statusArchiveEnabled = statusArchiveEnabled,
                resolveFirstViewMillis = viewModel::resolveStoryFirstViewMillis,
                onDismiss = { viewingStoryId = null },
                onMarkViewed = { targetStory -> viewModel.viewStory(targetStory) },
                onToggleLike = { targetStory -> viewModel.toggleStoryLike(targetStory) },
                onSendReply = { targetStory, replyText -> viewModel.sendStoryReply(targetStory, replyText) },
                onForwardStory = { targetStory, peer -> viewModel.forwardStory(targetStory, peer) },
                onDeleteStory = { storyId ->
                    viewModel.deleteStory(storyId)
                    viewingStoryId = null
                }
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
