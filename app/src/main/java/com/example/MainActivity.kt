package com.example

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.AuthScreen
import com.example.auth.authStateFlow
import com.example.auth.signOutUser
import com.example.core.PreferencesRepository
import com.example.core.UserPreferences
import com.example.core.configureAppCheck
import com.example.data.repository.ConnectSphereRepository
import com.example.data.repository.SmartAiRepository
import com.example.ui.components.PinLockGateScreen
import com.example.ui.screens.ActiveCallOverlay
import com.example.ui.screens.CallsTabScreen
import com.example.ui.screens.ChannelDetailScreen
import com.example.ui.screens.ChatsTabScreen
import com.example.ui.screens.CommunitiesTabScreen
import com.example.ui.screens.ConversationScreen
import com.example.ui.screens.SettingsTabScreen
import com.example.ui.screens.UpdatesTabScreen
import com.example.ui.screens.UserProfileScreen
import com.example.ui.theme.ConnectSphereTheme
import com.example.viewmodel.ConnectSphereViewModel
import com.example.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private data class NavDestination(
    val title: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val MAIN_TABS = listOf(
    NavDestination("Chats", Icons.AutoMirrored.Filled.Chat, Icons.AutoMirrored.Outlined.Chat, "nav_tab_chats"),
    NavDestination("Calls", Icons.Filled.Call, Icons.Outlined.Call, "nav_tab_calls"),
    NavDestination("Updates", Icons.Filled.TrackChanges, Icons.Outlined.TrackChanges, "nav_tab_updates"),
    NavDestination("Communities", Icons.Filled.Groups, Icons.Outlined.Groups, "nav_tab_communities"),
    NavDestination("Settings", Icons.Filled.Settings, Icons.Outlined.Settings, "nav_tab_settings")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before any UI, ViewModel, or Firebase call
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        val prefsRepo = PreferencesRepository(applicationContext)

        setContent {
            val prefs by prefsRepo.preferencesFlow.collectAsStateWithLifecycle(initialValue = UserPreferences())

            // Enforce FLAG_SECURE dynamically when user enables Screenshot Protection
            LaunchedEffect(prefs.screenshotProtection) {
                if (prefs.screenshotProtection) {
                    window.setFlags(
                        WindowManager.LayoutParams.FLAG_SECURE,
                        WindowManager.LayoutParams.FLAG_SECURE
                    )
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            ConnectSphereTheme(
                themeMode = prefs.themeMode,
                fontScaleOption = prefs.fontScale
            ) {
                ConnectSphereRoot(prefsRepo = prefsRepo)
            }
        }
    }
}

@Composable
private fun ConnectSphereRoot(prefsRepo: PreferencesRepository) {
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            AuthenticatedConnectSphereShell(
                currentUserId = user.uid,
                prefsRepo = prefsRepo
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedConnectSphereShell(
    currentUserId: String,
    prefsRepo: PreferencesRepository
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: ConnectSphereViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                ConnectSphereViewModel(
                    repository = ConnectSphereRepository(db),
                    aiRepository = SmartAiRepository(),
                    prefsRepository = prefsRepo,
                    currentUserId = currentUserId
                )
            }
        }
    )

    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val userProfileState by viewModel.userProfile.collectAsStateWithLifecycle()
    val directoryState by viewModel.directory.collectAsStateWithLifecycle()
    val conversationsState by viewModel.conversations.collectAsStateWithLifecycle()
    val channelsState by viewModel.channels.collectAsStateWithLifecycle()
    val statusesState by viewModel.statusUpdates.collectAsStateWithLifecycle()
    val callsState by viewModel.calls.collectAsStateWithLifecycle()
    val blockedUsersState by viewModel.blockedUsers.collectAsStateWithLifecycle()
    val selectedConversationId by viewModel.selectedConversationId.collectAsStateWithLifecycle()
    val activeMessagesState by viewModel.activeMessages.collectAsStateWithLifecycle()
    val activeTypingUsers by viewModel.activeTypingUsers.collectAsStateWithLifecycle()
    val selectedChannelId by viewModel.selectedChannelId.collectAsStateWithLifecycle()
    val activeChannelPostsState by viewModel.activeChannelPosts.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val aiTaskState by viewModel.aiTaskState.collectAsStateWithLifecycle()
    val smartReplies by viewModel.smartReplies.collectAsStateWithLifecycle()
    val activeCall by viewModel.activeCall.collectAsStateWithLifecycle()

    var appUnlocked by rememberSaveable(currentUserId) { mutableStateOf(false) }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showNewChatSheet by remember { mutableStateOf(false) }
    var showUserProfile by rememberSaveable { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarMessage) {
        if (!snackbarMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(snackbarMessage!!)
            viewModel.clearSnackbar()
        }
    }

    // App-level PIN lock gate
    if (preferences.appLockEnabled && preferences.appLockPinHash.isNotBlank() && !appUnlocked) {
        PinLockGateScreen(
            expectedPinHash = preferences.appLockPinHash,
            onUnlocked = { appUnlocked = true }
        )
        return
    }

    // Active Call Overlay takes full priority
    val currentCall = activeCall
    if (currentCall != null) {
        ActiveCallOverlay(
            session = currentCall,
            onToggleMute = viewModel::toggleCallMute,
            onToggleSpeaker = viewModel::toggleCallSpeaker,
            onToggleVideo = viewModel::toggleCallVideo,
            onToggleNoiseSuppression = viewModel::toggleCallNoiseSuppression,
            onEndCall = viewModel::endActiveCall
        )
        return
    }

    val activeConversation = remember(conversationsState, selectedConversationId) {
        val list = (conversationsState as? UiState.Success)?.data ?: emptyList()
        list.firstOrNull { it.id == selectedConversationId }
    }
    val activeChannel = remember(channelsState, selectedChannelId) {
        val list = (channelsState as? UiState.Success)?.data ?: emptyList()
        list.firstOrNull { it.id == selectedChannelId }
    }
    val currentUserStatus = (userProfileState as? UiState.Success)?.data?.onlineStatus ?: "online"
    val directoryById = remember(directoryState) {
        ((directoryState as? UiState.Success)?.data ?: emptyList()).associateBy { it.userId }
    }
    val activePeerStatus = activeConversation?.peerUserId?.takeIf { it.isNotBlank() }?.let { directoryById[it]?.onlineStatus }

    // 3-tier Adaptive Layout: Compact (Phone), Medium (Foldable/Portrait Tablet), Expanded (Desktop/Multi-Window >=840dp)
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp
        val useExpandedSplitPane = maxWidth >= 840.dp

        // Compact / Medium screens push full-screen Conversation or Channel detail views
        if (!useExpandedSplitPane && activeConversation != null) {
            ConversationScreen(
                conversation = activeConversation,
                currentUserId = currentUserId,
                messagesState = activeMessagesState,
                preferences = preferences,
                aiTaskState = aiTaskState,
                smartReplies = smartReplies,
                safetyNumber = viewModel.computeConversationSafetyNumber(activeConversation),
                decryptMessage = { msg -> viewModel.decryptMessageText(activeConversation, msg) },
                onBack = { viewModel.selectConversation(null) },
                onSendMessage = { text, type, reply, attLabel, attUri, voiceSec, pollQ, pollOpts, silent, viewOnce ->
                    viewModel.sendMessage(
                        conversation = activeConversation,
                        plaintext = text,
                        messageType = type,
                        replyTo = reply,
                        attachmentLabel = attLabel,
                        attachmentUri = attUri,
                        voiceDurationSec = voiceSec,
                        pollQuestion = pollQ,
                        pollOptions = pollOpts,
                        silent = silent,
                        viewOnce = viewOnce
                    )
                },
                onEditMessage = { msg, newText -> viewModel.editMessage(activeConversation, msg, newText) },
                onDeleteForEveryone = { msgId -> viewModel.deleteMessageForEveryone(activeConversation.id, msgId) },
                onToggleReaction = { msg, emoji -> viewModel.toggleReaction(activeConversation.id, msg, emoji) },
                onToggleStar = { msg -> viewModel.toggleStar(activeConversation.id, msg) },
                onVotePoll = { msg, idx -> viewModel.votePoll(activeConversation.id, msg, idx) },
                onOpenViewOnce = { msgId -> viewModel.openViewOnce(activeConversation.id, msgId) },
                onPinMessage = { preview -> viewModel.pinMessage(activeConversation.id, preview) },
                onSaveDraft = { text -> viewModel.saveDraft(activeConversation.id, text) },
                onStartVoiceCall = {
                    viewModel.startCall(
                        activeConversation.peerUserId.ifBlank { activeConversation.id },
                        activeConversation.title,
                        if (activeConversation.kind == "group") "group_voice" else "voice"
                    )
                },
                onStartVideoCall = {
                    viewModel.startCall(
                        activeConversation.peerUserId.ifBlank { activeConversation.id },
                        activeConversation.title,
                        if (activeConversation.kind == "group") "group_video" else "video"
                    )
                },
                onUpdateDisappearing = { sec ->
                    viewModel.updateConversationPrefs(activeConversation.id, disappearingSeconds = sec)
                },
                onRequestSmartReplies = { msgs -> viewModel.requestSmartReplies(activeConversation, msgs) },
                onRewriteDraft = viewModel::rewriteDraftWithAi,
                onTranslateText = viewModel::translateWithAi,
                onSummarizeChat = { msgs -> viewModel.summarizeConversationWithAi(activeConversation, msgs) },
                onAnalyzeSafety = viewModel::analyzeMessageSafetyWithAi,
                onDismissAiTask = viewModel::dismissAiTask,
                onEnableAiConsent = { viewModel.setAiConsent(true) },
                onSubmitReport = viewModel::submitReport,
                onMarkMessagesRead = { msgs -> viewModel.markConversationRead(activeConversation.id, msgs) },
                onShowNotice = viewModel::showMessage,
                snackbarHostState = snackbarHostState,
                embeddedPane = false,
                peerAvailabilityStatus = activePeerStatus,
                typingUsers = activeTypingUsers,
                onTypingChanged = { typing -> viewModel.setTypingStatus(activeConversation, typing) },
                onSendVoiceMessage = { audioDataUri, durationSec, waveformCsv, reply, silent ->
                    viewModel.sendMessage(
                        conversation = activeConversation,
                        plaintext = "Voice message (${durationSec}s)",
                        messageType = "voice",
                        replyTo = reply,
                        attachmentLabel = "Voice Note",
                        attachmentUri = audioDataUri,
                        voiceDurationSec = durationSec,
                        voiceWaveform = waveformCsv,
                        silent = silent
                    )
                }
            )
            return@BoxWithConstraints
        }

        if (!useExpandedSplitPane && activeChannel != null) {
            ChannelDetailScreen(
                channel = activeChannel,
                currentUserId = currentUserId,
                postsState = activeChannelPostsState,
                onBack = { viewModel.selectChannel(null) },
                onPublishPost = { content -> viewModel.publishChannelPost(activeChannel, content) },
                onReactPost = { post, emoji -> viewModel.reactChannelPost(activeChannel.id, post, emoji) },
                snackbarHostState = snackbarHostState,
                embeddedPane = false
            )
            return@BoxWithConstraints
        }

        if (!useExpandedSplitPane && showUserProfile) {
            UserProfileScreen(
                userProfileState = userProfileState,
                onBack = { showUserProfile = false },
                onUpdateProfile = viewModel::updateProfile,
                onUpdateStatus = viewModel::updateAvailabilityStatus,
                embeddedPane = false
            )
            return@BoxWithConstraints
        }

        BackHandler(enabled = selectedTab != 0) {
            selectedTab = 0
        }

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    ),
                    title = {
                        Text(
                            text = if (selectedTab == 0) stringResource(R.string.app_name) else MAIN_TABS[selectedTab].title,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                )
            },
            floatingActionButton = {
                if (selectedTab == 0 && !useExpandedSplitPane) {
                    FloatingActionButton(
                        onClick = { showNewChatSheet = true },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("fab_new_conversation")
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = "New conversation")
                    }
                }
            },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        MAIN_TABS.forEachIndexed { index, item ->
                            val selected = selectedTab == index
                            NavigationBarItem(
                                selected = selected,
                                onClick = { selectedTab = index },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.title
                                    )
                                },
                                label = { Text(item.title, maxLines = 1) },
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        header = {
                            if (selectedTab == 0 && useExpandedSplitPane) {
                                FloatingActionButton(
                                    onClick = { showNewChatSheet = true },
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier
                                        .padding(vertical = 8.dp)
                                        .testTag("fab_new_conversation")
                                ) {
                                    Icon(Icons.Filled.Edit, contentDescription = "New conversation")
                                }
                            }
                        }
                    ) {
                        MAIN_TABS.forEachIndexed { index, item ->
                            val selected = selectedTab == index
                            NavigationRailItem(
                                selected = selected,
                                onClick = { selectedTab = index },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.title
                                    )
                                },
                                label = { Text(item.title) },
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    when (selectedTab) {
                        0 -> {
                            val chatsListPane: @Composable (Modifier) -> Unit = { paneModifier ->
                                Box(modifier = paneModifier) {
                                    ChatsTabScreen(
                                        currentUserId = currentUserId,
                                        conversationsState = conversationsState,
                                        directoryState = directoryState,
                                        blockedUsers = (blockedUsersState as? UiState.Success)?.data ?: emptyList(),
                                        preferences = preferences,
                                        showNewChatSheet = showNewChatSheet,
                                        onDismissNewChatSheet = { showNewChatSheet = false },
                                        onOpenNewChatSheet = { showNewChatSheet = true },
                                        onSelectConversation = { conv -> viewModel.selectConversation(conv.id) },
                                        onStartDirectChat = { peer -> viewModel.startDirectChat(peer) {} },
                                        onCreateGroupChat = { title, members, folder, disappear, slow ->
                                            viewModel.createGroupChat(title, members, folder, disappear, slow)
                                        },
                                        onUpdateConvPrefs = viewModel::updateConversationPrefs,
                                        currentUserStatus = currentUserStatus,
                                        onUpdateUserStatus = viewModel::updateAvailabilityStatus
                                    )
                                }
                            }

                            if (useExpandedSplitPane) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .testTag("desktop_split_pane_layout")
                                ) {
                                    chatsListPane(
                                        Modifier
                                            .width(360.dp)
                                            .fillMaxHeight()
                                    )
                                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                    ) {
                                        if (activeConversation != null) {
                                            ConversationScreen(
                                                conversation = activeConversation,
                                                currentUserId = currentUserId,
                                                messagesState = activeMessagesState,
                                                preferences = preferences,
                                                aiTaskState = aiTaskState,
                                                smartReplies = smartReplies,
                                                safetyNumber = viewModel.computeConversationSafetyNumber(activeConversation),
                                                decryptMessage = { msg -> viewModel.decryptMessageText(activeConversation, msg) },
                                                onBack = { viewModel.selectConversation(null) },
                                                onSendMessage = { text, type, reply, attLabel, attUri, voiceSec, pollQ, pollOpts, silent, viewOnce ->
                                                    viewModel.sendMessage(
                                                        conversation = activeConversation,
                                                        plaintext = text,
                                                        messageType = type,
                                                        replyTo = reply,
                                                        attachmentLabel = attLabel,
                                                        attachmentUri = attUri,
                                                        voiceDurationSec = voiceSec,
                                                        pollQuestion = pollQ,
                                                        pollOptions = pollOpts,
                                                        silent = silent,
                                                        viewOnce = viewOnce
                                                    )
                                                },
                                                onEditMessage = { msg, newText -> viewModel.editMessage(activeConversation, msg, newText) },
                                                onDeleteForEveryone = { msgId -> viewModel.deleteMessageForEveryone(activeConversation.id, msgId) },
                                                onToggleReaction = { msg, emoji -> viewModel.toggleReaction(activeConversation.id, msg, emoji) },
                                                onToggleStar = { msg -> viewModel.toggleStar(activeConversation.id, msg) },
                                                onVotePoll = { msg, idx -> viewModel.votePoll(activeConversation.id, msg, idx) },
                                                onOpenViewOnce = { msgId -> viewModel.openViewOnce(activeConversation.id, msgId) },
                                                onPinMessage = { preview -> viewModel.pinMessage(activeConversation.id, preview) },
                                                onSaveDraft = { text -> viewModel.saveDraft(activeConversation.id, text) },
                                                onStartVoiceCall = {
                                                    viewModel.startCall(
                                                        activeConversation.peerUserId.ifBlank { activeConversation.id },
                                                        activeConversation.title,
                                                        if (activeConversation.kind == "group") "group_voice" else "voice"
                                                    )
                                                },
                                                onStartVideoCall = {
                                                    viewModel.startCall(
                                                        activeConversation.peerUserId.ifBlank { activeConversation.id },
                                                        activeConversation.title,
                                                        if (activeConversation.kind == "group") "group_video" else "video"
                                                    )
                                                },
                                                onUpdateDisappearing = { sec ->
                                                    viewModel.updateConversationPrefs(activeConversation.id, disappearingSeconds = sec)
                                                },
                                                onRequestSmartReplies = { msgs -> viewModel.requestSmartReplies(activeConversation, msgs) },
                                                onRewriteDraft = viewModel::rewriteDraftWithAi,
                                                onTranslateText = viewModel::translateWithAi,
                                                onSummarizeChat = { msgs -> viewModel.summarizeConversationWithAi(activeConversation, msgs) },
                                                onAnalyzeSafety = viewModel::analyzeMessageSafetyWithAi,
                                                onDismissAiTask = viewModel::dismissAiTask,
                                                onEnableAiConsent = { viewModel.setAiConsent(true) },
                                                onSubmitReport = viewModel::submitReport,
                                                onMarkMessagesRead = { msgs -> viewModel.markConversationRead(activeConversation.id, msgs) },
                                                onShowNotice = viewModel::showMessage,
                                                snackbarHostState = snackbarHostState,
                                                embeddedPane = true,
                                                peerAvailabilityStatus = activePeerStatus,
                                                typingUsers = activeTypingUsers,
                                                onTypingChanged = { typing -> viewModel.setTypingStatus(activeConversation, typing) },
                                                onSendVoiceMessage = { audioDataUri, durationSec, waveformCsv, reply, silent ->
                                                    viewModel.sendMessage(
                                                        conversation = activeConversation,
                                                        plaintext = "Voice message (${durationSec}s)",
                                                        messageType = "voice",
                                                        replyTo = reply,
                                                        attachmentLabel = "Voice Note",
                                                        attachmentUri = audioDataUri,
                                                        voiceDurationSec = durationSec,
                                                        voiceWaveform = waveformCsv,
                                                        silent = silent
                                                    )
                                                }
                                            )
                                        } else {
                                            DesktopConversationPlaceholder(
                                                onStartNewChat = { showNewChatSheet = true }
                                            )
                                        }
                                    }
                                }
                            } else {
                                chatsListPane(Modifier.fillMaxSize())
                            }
                        }
                        1 -> Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            Box(
                                modifier = Modifier
                                    .widthIn(max = if (useExpandedSplitPane) 760.dp else 1200.dp)
                                    .fillMaxSize()
                            ) {
                                CallsTabScreen(
                                    currentUserId = currentUserId,
                                    callsState = callsState,
                                    directoryState = directoryState,
                                    lowDataMode = preferences.lowDataCalls,
                                    onStartCall = viewModel::startCall
                                )
                            }
                        }
                        2 -> {
                            val updatesPane: @Composable (Modifier) -> Unit = { paneModifier ->
                                Box(modifier = paneModifier) {
                                    UpdatesTabScreen(
                                        currentUserId = currentUserId,
                                        statusesState = statusesState,
                                        channelsState = channelsState,
                                        onPostStatus = viewModel::postStatus,
                                        onViewOrReactStatus = viewModel::viewOrReactStatus,
                                        onCreateChannel = { name, desc -> viewModel.createChannel(name, desc, "channel") },
                                        onToggleSubscribe = viewModel::toggleChannelSubscription,
                                        onOpenChannel = { ch -> viewModel.selectChannel(ch.id) }
                                    )
                                }
                            }
                            if (useExpandedSplitPane && activeChannel != null) {
                                Row(modifier = Modifier.fillMaxSize()) {
                                    updatesPane(Modifier.width(380.dp).fillMaxHeight())
                                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                        ChannelDetailScreen(
                                            channel = activeChannel,
                                            currentUserId = currentUserId,
                                            postsState = activeChannelPostsState,
                                            onBack = { viewModel.selectChannel(null) },
                                            onPublishPost = { content -> viewModel.publishChannelPost(activeChannel, content) },
                                            onReactPost = { post, emoji -> viewModel.reactChannelPost(activeChannel.id, post, emoji) },
                                            snackbarHostState = snackbarHostState,
                                            embeddedPane = true
                                        )
                                    }
                                }
                            } else {
                                updatesPane(Modifier.fillMaxSize())
                            }
                        }
                        3 -> {
                            val communitiesPane: @Composable (Modifier) -> Unit = { paneModifier ->
                                Box(modifier = paneModifier) {
                                    CommunitiesTabScreen(
                                        currentUserId = currentUserId,
                                        channelsState = channelsState,
                                        conversationsState = conversationsState,
                                        onCreateCommunity = { name, desc -> viewModel.createChannel(name, desc, "community") },
                                        onToggleJoinCommunity = viewModel::toggleChannelSubscription,
                                        onOpenCommunityAnnouncements = { ch -> viewModel.selectChannel(ch.id) },
                                        onCreateLinkedGroup = { communityId, grpName ->
                                            viewModel.createGroupChat(
                                                title = grpName,
                                                memberUids = emptyList(),
                                                folder = "groups",
                                                disappearingSeconds = 0L,
                                                slowModeSeconds = 0L,
                                                communityId = communityId
                                            )
                                        },
                                        onOpenGroup = { grp ->
                                            viewModel.selectConversation(grp.id)
                                            if (useExpandedSplitPane) selectedTab = 0
                                        }
                                    )
                                }
                            }
                            if (useExpandedSplitPane && activeChannel != null) {
                                Row(modifier = Modifier.fillMaxSize()) {
                                    communitiesPane(Modifier.width(380.dp).fillMaxHeight())
                                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                        ChannelDetailScreen(
                                            channel = activeChannel,
                                            currentUserId = currentUserId,
                                            postsState = activeChannelPostsState,
                                            onBack = { viewModel.selectChannel(null) },
                                            onPublishPost = { content -> viewModel.publishChannelPost(activeChannel, content) },
                                            onReactPost = { post, emoji -> viewModel.reactChannelPost(activeChannel.id, post, emoji) },
                                            snackbarHostState = snackbarHostState,
                                            embeddedPane = true
                                        )
                                    }
                                }
                            } else {
                                communitiesPane(Modifier.fillMaxSize())
                            }
                        }
                        4 -> {
                            val settingsPane: @Composable (Modifier) -> Unit = { paneModifier ->
                                Box(modifier = paneModifier) {
                                    SettingsTabScreen(
                                        userProfileState = userProfileState,
                                        blockedUsersState = blockedUsersState,
                                        preferences = preferences,
                                        onUpdateProfile = viewModel::updateProfile,
                                        onThemeModeChange = viewModel::setThemeMode,
                                        onWallpaperChange = viewModel::setWallpaperStyle,
                                        onFontScaleChange = viewModel::setFontScale,
                                        onAiConsentChange = viewModel::setAiConsent,
                                        onAiLanguageChange = viewModel::setPreferredAiLanguage,
                                        onSetAppLockPin = viewModel::setAppLockPin,
                                        onScreenshotProtectionChange = viewModel::setScreenshotProtection,
                                        onLowDataCallsChange = viewModel::setLowDataCalls,
                                        onWifiOnlyDownloadsChange = viewModel::setWifiOnlyDownloads,
                                        onNotificationsMutedChange = viewModel::setNotificationsMuted,
                                        onVibrationChange = viewModel::setVibrationEnabled,
                                        onUnblockUser = viewModel::unblockUser,
                                        onClearCache = viewModel::clearLocalCache,
                                        onSubmitReport = viewModel::submitReport,
                                        onSignOut = {
                                            signOutUser(credentialManager, scope)
                                        },
                                        onDeleteAccount = {
                                            viewModel.deleteAccount {
                                                signOutUser(credentialManager, scope)
                                            }
                                        },
                                        onOpenUserProfile = { showUserProfile = true },
                                        onUpdateUserStatus = viewModel::updateAvailabilityStatus
                                    )
                                }
                            }
                            if (useExpandedSplitPane && showUserProfile) {
                                Row(modifier = Modifier.fillMaxSize()) {
                                    settingsPane(Modifier.width(420.dp).fillMaxHeight())
                                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                        UserProfileScreen(
                                            userProfileState = userProfileState,
                                            onBack = { showUserProfile = false },
                                            onUpdateProfile = viewModel::updateProfile,
                                            onUpdateStatus = viewModel::updateAvailabilityStatus,
                                            embeddedPane = true
                                        )
                                    }
                                }
                            } else {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.TopCenter
                                ) {
                                    settingsPane(
                                        Modifier
                                            .widthIn(max = if (useExpandedSplitPane) 760.dp else 1200.dp)
                                            .fillMaxSize()
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DesktopConversationPlaceholder(
    onStartNewChat: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(32.dp)
            .testTag("desktop_empty_detail_pane"),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.widthIn(max = 440.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(32.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.White)
                        .padding(6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_launcher_adda),
                        contentDescription = stringResource(R.string.app_name),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Text(
                    text = "${stringResource(R.string.app_name)} Desktop Window",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Select a conversation on the left to chat in real time. Press Enter to send messages, Shift+Enter for a new line, and Esc to cancel replies.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "End-to-End Encrypted • Real-time Firestore Sync",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = onStartNewChat,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.testTag("desktop_start_chat_button")
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Start New Conversation")
                }
            }
        }
    }
}

