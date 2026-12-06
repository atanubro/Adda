package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Poll
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.R
import com.example.core.CryptoManager
import com.example.core.MediaImageHelper
import com.example.core.UserPreferences
import com.example.core.VoiceRecorderPlayer
import com.example.core.WallpaperStyle
import com.example.data.model.Conversation
import com.example.data.model.Message
import com.example.data.model.TypingIndicator
import com.example.ui.components.RealtimeMessageList
import com.example.ui.components.SphereAvatar
import com.example.ui.components.UserAvailabilityStatus
import com.example.ui.components.availabilityStatusColor
import com.example.ui.components.formatDuration
import com.example.ui.components.formatTimestampShort
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.OnlineEmerald
import com.example.ui.theme.WarningAmber
import com.example.viewmodel.AiTaskState
import com.example.viewmodel.UiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ConversationScreen(
    conversation: Conversation,
    currentUserId: String,
    messagesState: UiState<List<Message>>,
    preferences: UserPreferences,
    aiTaskState: AiTaskState,
    smartReplies: List<String>,
    safetyNumber: String,
    decryptMessage: (Message) -> String,
    onBack: () -> Unit,
    onSendMessage: (
        text: String,
        type: String,
        replyTo: Message?,
        attachmentLabel: String?,
        attachmentUri: String?,
        voiceSec: Long?,
        pollQ: String?,
        pollOpts: List<String>?,
        silent: Boolean,
        viewOnce: Boolean
    ) -> Unit,
    onEditMessage: (Message, String) -> Unit,
    onDeleteForEveryone: (String) -> Unit,
    onToggleReaction: (Message, String) -> Unit,
    onToggleStar: (Message) -> Unit,
    onVotePoll: (Message, Int) -> Unit,
    onOpenViewOnce: (String) -> Unit,
    onPinMessage: (String) -> Unit,
    onSaveDraft: (String) -> Unit,
    onStartVoiceCall: () -> Unit,
    onStartVideoCall: () -> Unit,
    onUpdateDisappearing: (Long) -> Unit,
    onRequestSmartReplies: (List<Message>) -> Unit,
    onRewriteDraft: (String, String) -> Unit,
    onTranslateText: (String, String) -> Unit,
    onSummarizeChat: (List<Message>) -> Unit,
    onAnalyzeSafety: (String) -> Unit,
    onDismissAiTask: () -> Unit,
    onEnableAiConsent: () -> Unit,
    onSubmitReport: (String, String, String, String) -> Unit,
    onMarkMessagesRead: (List<Message>) -> Unit = {},
    onShowNotice: (String) -> Unit = {},
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    embeddedPane: Boolean = false,
    peerAvailabilityStatus: String? = null,
    typingUsers: List<TypingIndicator> = emptyList(),
    onTypingChanged: (Boolean) -> Unit = {},
    onSendVoiceMessage: ((
        audioDataUri: String,
        durationSec: Long,
        waveformCsv: String,
        replyTo: Message?,
        silent: Boolean
    ) -> Unit)? = null
) {
    BackHandler(enabled = !embeddedPane) { onBack() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val voiceTool = remember { VoiceRecorderPlayer(context) }

    DisposableEffect(Unit) {
        onDispose { voiceTool.release() }
    }

    var inputText by remember(conversation.id) {
        mutableStateOf(preferences.drafts[conversation.id].orEmpty())
    }
    var hasUserEditedInput by remember(conversation.id) { mutableStateOf(false) }
    var isBroadcastingTyping by remember(conversation.id) { mutableStateOf(false) }
    var replyTarget by remember { mutableStateOf<Message?>(null) }
    var editingTarget by remember { mutableStateOf<Message?>(null) }
    var silentMode by remember { mutableStateOf(false) }
    var viewOnceMode by remember { mutableStateOf(false) }
    var showSearchBar by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showTopMenu by remember { mutableStateOf(false) }
    var showAttachmentSheet by remember { mutableStateOf(false) }
    var showPollDialog by remember { mutableStateOf(false) }
    var showSecurityDialog by remember { mutableStateOf(false) }
    var showAiComposeSheet by remember { mutableStateOf(false) }
    var actionSheetMessage by remember { mutableStateOf<Message?>(null) }
    var reportTargetMessage by remember { mutableStateOf<Message?>(null) }
    var activeViewOncePayload by remember { mutableStateOf<Pair<Message, String>?>(null) }

    // Camera / Gallery image media preview & lightbox state
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var pendingImageUri by remember { mutableStateOf<Uri?>(null) }
    var pendingImageCaption by remember { mutableStateOf("") }
    var isSendingMedia by remember { mutableStateOf(false) }
    var lightboxImageModel by remember { mutableStateOf<Any?>(null) }

    // Voice recording & playback state
    var isRecording by remember { mutableStateOf(false) }
    var isEncodingVoice by remember { mutableStateOf(false) }
    var recordingSeconds by remember { mutableLongStateOf(0L) }
    val waveformSamples = remember { mutableStateListOf<Float>() }
    val recordedWaveformHistory = remember { mutableStateListOf<Float>() }
    var playingMessageId by remember { mutableStateOf<String?>(null) }
    var playbackProgress by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isRecording) {
        if (isRecording) {
            val startedAt = System.currentTimeMillis()
            recordingSeconds = 0L
            waveformSamples.clear()
            recordedWaveformHistory.clear()
            while (isRecording) {
                delay(120L)
                val amp = voiceTool.getMaxAmplitudeNormalized()
                waveformSamples.add(amp)
                recordedWaveformHistory.add(amp)
                if (waveformSamples.size > 32) waveformSamples.removeAt(0)
                recordingSeconds = ((System.currentTimeMillis() - startedAt) / 1000L).coerceAtLeast(0L)
            }
        }
    }

    LaunchedEffect(playingMessageId) {
        if (playingMessageId == null) {
            playbackProgress = 0f
        } else {
            while (playingMessageId != null) {
                playbackProgress = voiceTool.getPlaybackProgress()
                delay(100L)
            }
        }
    }

    // Zero-permission Android Photo Picker (Gallery)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            pendingImageUri = uri
            pendingImageCaption = ""
        }
    }

    // Camera capture via FileProvider (zero storage permission!)
    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success: Boolean ->
        val captured = pendingCameraUri
        if (success && captured != null) {
            pendingImageUri = captured
            pendingImageCaption = ""
        }
    }

    val launchCameraCapture = {
        try {
            val uri = MediaImageHelper.createTempCameraImageUri(context)
            pendingCameraUri = uri
            takePictureLauncher.launch(uri)
        } catch (_: Exception) {
            onShowNotice("Unable to open camera on this device.")
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCameraCapture()
        } else {
            onShowNotice("Camera permission is needed to take a photo. You can still pick from Gallery.")
        }
    }

    val requestCameraWithPermission = {
        val hasPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            launchCameraCapture()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    // Storage Access Framework document picker (zero storage permission!)
    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val fileName = uri.lastPathSegment?.substringAfterLast('/') ?: "Document"
            onSendMessage(
                "Shared file: $fileName",
                "document",
                replyTarget,
                fileName,
                uri.toString(),
                null,
                null,
                null,
                silentMode,
                false
            )
            replyTarget = null
        }
    }

    val recordAudioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val started = voiceTool.startRecording()
            isRecording = started
            if (!started) {
                onShowNotice("Unable to access microphone on this device.")
            }
        } else {
            onShowNotice("Microphone permission is needed to record voice messages.")
        }
    }

    val messagesList = (messagesState as? UiState.Success)?.data ?: emptyList()
    val trimmedSearchQuery = searchQuery.trim()
    val filteredMessages = remember(messagesList, trimmedSearchQuery) {
        if (trimmedSearchQuery.isBlank()) {
            messagesList
        } else {
            messagesList.filter { msg ->
                decryptMessage(msg).contains(trimmedSearchQuery, ignoreCase = true) ||
                    msg.senderName.contains(trimmedSearchQuery, ignoreCase = true) ||
                    msg.attachmentLabel.contains(trimmedSearchQuery, ignoreCase = true) ||
                    msg.pollQuestion.contains(trimmedSearchQuery, ignoreCase = true) ||
                    msg.pollOptions.any { it.contains(trimmedSearchQuery, ignoreCase = true) }
            }
        }
    }

    LaunchedEffect(conversation.id, messagesList) {
        if (messagesList.isNotEmpty()) {
            onMarkMessagesRead(messagesList)
        }
    }

    // Real-time Firestore typing status broadcast with inactivity timeout
    LaunchedEffect(conversation.id, inputText, hasUserEditedInput) {
        if (!hasUserEditedInput) return@LaunchedEffect
        if (inputText.isNotBlank()) {
            if (!isBroadcastingTyping) {
                isBroadcastingTyping = true
                onTypingChanged(true)
            }
            delay(3500L)
            if (isBroadcastingTyping) {
                isBroadcastingTyping = false
                onTypingChanged(false)
            }
        } else if (isBroadcastingTyping) {
            isBroadcastingTyping = false
            onTypingChanged(false)
        }
    }

    DisposableEffect(conversation.id) {
        onDispose {
            if (isBroadcastingTyping) {
                onTypingChanged(false)
            }
        }
    }

    val activeTypingLabel = remember(typingUsers, conversation.kind) {
        formatTypingLabel(typingUsers, isGroup = conversation.kind == "group")
    }

    Scaffold(
        snackbarHost = {
            if (!embeddedPane) {
                SnackbarHost(snackbarHostState)
            }
        },
        contentWindowInsets = if (embeddedPane) WindowInsets(0, 0, 0, 0) else ScaffoldDefaults.contentWindowInsets,
        topBar = {
            TopAppBar(
                windowInsets = if (embeddedPane) WindowInsets(0, 0, 0, 0) else TopAppBarDefaults.windowInsets,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                navigationIcon = {
                    if (!embeddedPane) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("chat_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                },
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showSecurityDialog = true }
                            .padding(vertical = 4.dp)
                    ) {
                        val resolvedPeerStatus = if (conversation.kind == "direct") {
                            peerAvailabilityStatus ?: "online"
                        } else null
                        SphereAvatar(
                            name = conversation.title,
                            size = 38.dp,
                            availabilityStatus = resolvedPeerStatus,
                            accentSeed = conversation.id
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = conversation.title,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (activeTypingLabel != null) {
                                    Text(
                                        text = activeTypingLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.testTag("chat_typing_header_text")
                                    )
                                } else {
                                    if (conversation.encrypted) {
                                        Icon(
                                            imageVector = Icons.Filled.Lock,
                                            contentDescription = "Encrypted",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(Modifier.width(3.dp))
                                    }
                                    val statusLabel = UserAvailabilityStatus.fromValue(resolvedPeerStatus).label
                                    Text(
                                        text = when {
                                            conversation.kind == "saved_notes" -> "E2E Personal Vault"
                                            conversation.kind == "group" -> "${conversation.memberUids.size} members • E2E"
                                            else -> "$statusLabel • E2E Verified"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (resolvedPeerStatus != null) {
                                            availabilityStatusColor(resolvedPeerStatus)
                                        } else {
                                            MaterialTheme.colorScheme.primary
                                        },
                                        modifier = Modifier.testTag("chat_peer_status_text")
                                    )
                                }
                            }
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            showSearchBar = !showSearchBar
                            if (!showSearchBar) searchQuery = ""
                        },
                        modifier = Modifier.testTag("chat_search_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = "Search messages",
                            tint = if (showSearchBar) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = onStartVoiceCall,
                        modifier = Modifier.testTag("chat_voice_call_button")
                    ) {
                        Icon(Icons.Filled.Call, contentDescription = "Voice Call")
                    }
                    IconButton(
                        onClick = onStartVideoCall,
                        modifier = Modifier.testTag("chat_video_call_button")
                    ) {
                        Icon(Icons.Filled.Videocam, contentDescription = "Video Call")
                    }
                    Box {
                        IconButton(onClick = { showTopMenu = true }) {
                            Icon(Icons.Filled.MoreVert, contentDescription = "More options")
                        }
                        DropdownMenu(expanded = showTopMenu, onDismissRequest = { showTopMenu = false }) {
                            DropdownMenuItem(
                                text = { Text("Search in chat") },
                                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                                onClick = { showTopMenu = false; showSearchBar = !showSearchBar }
                            )
                            DropdownMenuItem(
                                text = { Text("Verify E2E Safety Number") },
                                leadingIcon = { Icon(Icons.Filled.Security, contentDescription = null) },
                                onClick = { showTopMenu = false; showSecurityDialog = true }
                            )
                            DropdownMenuItem(
                                text = { Text("Summarize Chat (AI)") },
                                leadingIcon = { Icon(Icons.Filled.AutoAwesome, contentDescription = null) },
                                onClick = { showTopMenu = false; onSummarizeChat(messagesList) }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (conversation.disappearingSeconds > 0) "Turn Off Disappearing"
                                        else "Disappearing Messages (24h)"
                                    )
                                },
                                onClick = {
                                    showTopMenu = false
                                    onUpdateDisappearing(if (conversation.disappearingSeconds > 0) 0L else 86400L)
                                }
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding()
        ) {
            // Custom Chat Wallpaper Background
            ChatWallpaperLayer(style = preferences.wallpaperStyle)

            Column(modifier = Modifier.fillMaxSize()) {
                // Inline real-time keyword search bar
                AnimatedVisibility(visible = showSearchBar) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("Filter messages by keyword...") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.Search,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                trailingIcon = {
                                    IconButton(
                                        onClick = {
                                            if (searchQuery.isNotEmpty()) {
                                                searchQuery = ""
                                            } else {
                                                showSearchBar = false
                                            }
                                        },
                                        modifier = Modifier.testTag("chat_search_clear_button")
                                    ) {
                                        Icon(
                                            Icons.Filled.Close,
                                            contentDescription = if (searchQuery.isNotEmpty()) "Clear search" else "Close search"
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("chat_search_input")
                            )
                            if (trimmedSearchQuery.isNotBlank()) {
                                val matchText = when (filteredMessages.size) {
                                    0 -> "No matching messages"
                                    1 -> "1 of ${messagesList.size} messages matched"
                                    else -> "${filteredMessages.size} of ${messagesList.size} messages matched"
                                }
                                Text(
                                    text = matchText,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (filteredMessages.isEmpty()) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .padding(top = 4.dp, start = 6.dp)
                                        .testTag("chat_search_match_count")
                                )
                            }
                        }
                    }
                }

                // Pinned message banner
                if (conversation.pinnedMessagePreview.isNotBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PushPin,
                                contentDescription = "Pinned",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = conversation.pinnedMessagePreview,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Real-time Firestore Messages List
                RealtimeMessageList(
                    messagesState = messagesState,
                    filteredMessages = filteredMessages,
                    listState = listState,
                    emptyTitle = if (trimmedSearchQuery.isNotBlank()) "No matching messages" else "End-to-End Encrypted",
                    emptySubtitle = if (trimmedSearchQuery.isNotBlank()) {
                        "No messages matched \"$trimmedSearchQuery\" in this conversation."
                    } else {
                        "Messages in this conversation are secured with AES-256-GCM before leaving your device."
                    },
                    modifier = Modifier.weight(1f)
                ) { _, msg ->
                    val decrypted = decryptMessage(msg)
                    val resolvedReplyPreview = remember(msg.replyToMessageId, msg.replyToPreview, messagesList) {
                        if (msg.replyToMessageId.isNotBlank()) {
                            messagesList.firstOrNull { it.id == msg.replyToMessageId }
                                ?.let { referenced -> "${referenced.senderName}: ${decryptMessage(referenced)}" }
                                ?: msg.replyToPreview
                        } else {
                            msg.replyToPreview
                        }
                    }
                    MessageBubbleItem(
                        message = msg,
                        decryptedText = decrypted,
                        resolvedReplyPreview = resolvedReplyPreview,
                        highlightQuery = trimmedSearchQuery,
                        isMine = msg.senderId == currentUserId,
                        isGroupChat = conversation.kind == "group",
                        currentUserId = currentUserId,
                        isPlayingAudio = playingMessageId == msg.id,
                        audioPlaybackProgress = if (playingMessageId == msg.id) playbackProgress else 0f,
                        onLongPress = { actionSheetMessage = msg },
                        onToggleReaction = { emoji -> onToggleReaction(msg, emoji) },
                        onVotePoll = { optIdx -> onVotePoll(msg, optIdx) },
                        onOpenViewOnce = {
                            activeViewOncePayload = msg to decrypted
                            onOpenViewOnce(msg.id)
                        },
                        onPlayVoice = { uri ->
                            if (playingMessageId == msg.id) {
                                voiceTool.stopPlayback()
                                playingMessageId = null
                                playbackProgress = 0f
                            } else {
                                val ok = voiceTool.playAudio(uri) {
                                    playingMessageId = null
                                    playbackProgress = 0f
                                }
                                if (ok) playingMessageId = msg.id
                                else onShowNotice("Unable to play this voice message.")
                            }
                        },
                        onScanSuspiciousLink = { onAnalyzeSafety(decrypted) },
                        onOpenImageLightbox = { model -> lightboxImageModel = model }
                    )
                }

                // Real-time animated typing indicator bubble
                AnimatedVisibility(
                    visible = activeTypingLabel != null,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    TypingIndicatorBubble(
                        label = activeTypingLabel ?: "typing...",
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }

                // Smart Replies Row (Optional AI feature)
                if (smartReplies.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.92f))
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        smartReplies.forEach { reply ->
                            AssistChip(
                                onClick = {
                                    onSendMessage(reply, "text", null, null, null, null, null, null, silentMode, false)
                                },
                                label = { Text(reply) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Filled.AutoAwesome,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            )
                        }
                    }
                }

                // Reply or Edit Context Strip
                if (replyTarget != null || editingTarget != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (editingTarget != null) Icons.Filled.Edit else Icons.AutoMirrored.Filled.Reply,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (editingTarget != null) "Editing message" else "Replying to ${replyTarget?.senderName}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = decryptMessage(editingTarget ?: replyTarget!!),
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = { replyTarget = null; editingTarget = null }) {
                                Icon(Icons.Filled.Close, contentDescription = "Cancel")
                            }
                        }
                    }
                }

                // Composer Bar
                Surface(
                    tonalElevation = 4.dp,
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isRecording || isEncodingVoice) {
                        // Active Voice Recording Waveform Bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag("voice_recording_bar"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                enabled = !isEncodingVoice,
                                onClick = {
                                    voiceTool.stopRecording(cancel = true)
                                    isRecording = false
                                    waveformSamples.clear()
                                    recordedWaveformHistory.clear()
                                },
                                modifier = Modifier.testTag("voice_cancel_button")
                            ) {
                                Icon(Icons.Filled.Delete, contentDescription = "Cancel recording", tint = DangerCrimson)
                            }
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(DangerCrimson)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isEncodingVoice) "Sending..." else formatDuration(recordingSeconds),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = DangerCrimson,
                                modifier = Modifier.testTag("voice_recording_timer")
                            )
                            Spacer(Modifier.width(10.dp))
                            VoiceWaveformCanvas(
                                amplitudes = waveformSamples.ifEmpty { listOf(0.18f, 0.35f, 0.22f, 0.45f) },
                                progress = 1f,
                                activeColor = MaterialTheme.colorScheme.primary,
                                inactiveColor = MaterialTheme.colorScheme.outlineVariant,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(34.dp)
                                    .testTag("voice_recording_waveform")
                            )
                            Spacer(Modifier.width(10.dp))
                            IconButton(
                                enabled = !isEncodingVoice,
                                onClick = {
                                    val capturedHistory = recordedWaveformHistory.toList()
                                    val result = voiceTool.stopRecording(cancel = false)
                                    isRecording = false
                                    if (result == null) {
                                        onShowNotice("Recording was too short. Hold or speak for at least 1 second.")
                                    } else {
                                        isEncodingVoice = true
                                        val waveformCsv = VoiceRecorderPlayer.encodeWaveform(capturedHistory)
                                        scope.launch {
                                            val dataUri = VoiceRecorderPlayer.encodeAudioFileToDataUri(result.filePath)
                                            if (dataUri == null) {
                                                onShowNotice("Voice note exceeded Firestore sync size limit (max ~90s). Please record a shorter clip.")
                                            } else {
                                                if (onSendVoiceMessage != null) {
                                                    onSendVoiceMessage(
                                                        dataUri,
                                                        result.durationSec,
                                                        waveformCsv,
                                                        replyTarget,
                                                        silentMode
                                                    )
                                                } else {
                                                    onSendMessage(
                                                        "Voice message (${result.durationSec}s)",
                                                        "voice",
                                                        replyTarget,
                                                        "Voice Note",
                                                        dataUri,
                                                        result.durationSec,
                                                        null,
                                                        null,
                                                        silentMode,
                                                        false
                                                    )
                                                }
                                                replyTarget = null
                                            }
                                            isEncodingVoice = false
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary)
                                    .testTag("voice_send_button")
                            ) {
                                if (isEncodingVoice) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                } else {
                                    Icon(
                                        Icons.AutoMirrored.Filled.Send,
                                        contentDescription = "Send voice message",
                                        tint = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }
                        }
                    } else {
                        Column {
                            if (silentMode || viewOnceMode) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (silentMode) {
                                        AssistChip(
                                            onClick = { silentMode = false },
                                            label = { Text("Silent send ON") },
                                            leadingIcon = { Icon(Icons.Filled.NotificationsOff, null, Modifier.size(14.dp)) }
                                        )
                                    }
                                    if (viewOnceMode) {
                                        AssistChip(
                                            onClick = { viewOnceMode = false },
                                            label = { Text("View-Once ON") },
                                            leadingIcon = { Icon(Icons.Filled.VisibilityOff, null, Modifier.size(14.dp)) }
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.Bottom
                            ) {
                                IconButton(
                                    onClick = { showAttachmentSheet = true },
                                    modifier = Modifier.testTag("chat_attach_button")
                                ) {
                                    Icon(Icons.Filled.AddCircleOutline, contentDescription = "Attachments")
                                }
                                IconButton(
                                    onClick = requestCameraWithPermission,
                                    modifier = Modifier.testTag("chat_camera_button")
                                ) {
                                    Icon(Icons.Filled.CameraAlt, contentDescription = "Take photo with camera")
                                }
                                IconButton(
                                    onClick = { showAiComposeSheet = true },
                                    modifier = Modifier.testTag("chat_ai_tools_button")
                                ) {
                                    Icon(
                                        Icons.Filled.AutoAwesome,
                                        contentDescription = "AI Smart Tools",
                                        tint = MaterialTheme.colorScheme.tertiary
                                    )
                                }
                                val submitCurrentInput = {
                                    val editing = editingTarget
                                    if (inputText.isNotBlank()) {
                                        if (isBroadcastingTyping) {
                                            isBroadcastingTyping = false
                                            onTypingChanged(false)
                                        }
                                        if (editing != null) {
                                            onEditMessage(editing, inputText)
                                            editingTarget = null
                                        } else {
                                            onSendMessage(
                                                inputText,
                                                "text",
                                                replyTarget,
                                                null,
                                                null,
                                                null,
                                                null,
                                                null,
                                                silentMode,
                                                viewOnceMode
                                            )
                                            replyTarget = null
                                            viewOnceMode = false
                                        }
                                        inputText = ""
                                        hasUserEditedInput = false
                                        onSaveDraft("")
                                    }
                                }
                                OutlinedTextField(
                                    value = inputText,
                                    onValueChange = {
                                        hasUserEditedInput = true
                                        inputText = it
                                        onSaveDraft(it)
                                    },
                                    placeholder = { Text("Encrypted message...") },
                                    maxLines = 4,
                                    shape = RoundedCornerShape(22.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .onPreviewKeyEvent { event ->
                                            if (event.type == KeyEventType.KeyDown) {
                                                when {
                                                    event.key == Key.F && event.isCtrlPressed -> {
                                                        showSearchBar = !showSearchBar
                                                        if (!showSearchBar) searchQuery = ""
                                                        true
                                                    }
                                                    event.key == Key.Enter && !event.isShiftPressed && inputText.isNotBlank() -> {
                                                        submitCurrentInput()
                                                        true
                                                    }
                                                    event.key == Key.Escape -> {
                                                        replyTarget = null
                                                        editingTarget = null
                                                        showSearchBar = false
                                                        searchQuery = ""
                                                        true
                                                    }
                                                    else -> false
                                                }
                                            } else false
                                        }
                                        .testTag("chat_message_input")
                                )
                                Spacer(Modifier.width(6.dp))
                                if (inputText.isNotBlank()) {
                                    IconButton(
                                        onClick = submitCurrentInput,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary)
                                            .testTag("chat_send_button")
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.Send,
                                            contentDescription = "Send",
                                            tint = MaterialTheme.colorScheme.onPrimary
                                        )
                                    }
                                } else {
                                    IconButton(
                                        onClick = {
                                            val hasPerm = ContextCompat.checkSelfPermission(
                                                context,
                                                Manifest.permission.RECORD_AUDIO
                                            ) == PackageManager.PERMISSION_GRANTED
                                            if (hasPerm) {
                                                val started = voiceTool.startRecording()
                                                isRecording = started
                                                if (!started) {
                                                    onShowNotice("Unable to access microphone on this device.")
                                                }
                                            } else {
                                                recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                            }
                                        },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primaryContainer)
                                            .testTag("chat_voice_record_button")
                                    ) {
                                        Icon(
                                            Icons.Filled.Mic,
                                            contentDescription = "Record voice note",
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer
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

    // --- Attachment Bottom Sheet ---
    if (showAttachmentSheet) {
        ModalBottomSheet(onDismissRequest = { showAttachmentSheet = false }) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                Text("Share Media & Interactive Tools", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    AttachmentActionChip(
                        icon = Icons.Filled.CameraAlt,
                        label = "Camera",
                        testTag = "attach_camera_button"
                    ) {
                        showAttachmentSheet = false
                        requestCameraWithPermission()
                    }
                    AttachmentActionChip(
                        icon = Icons.Filled.Image,
                        label = "Gallery",
                        testTag = "attach_gallery_button"
                    ) {
                        showAttachmentSheet = false
                        photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                    AttachmentActionChip(
                        icon = Icons.Filled.AttachFile,
                        label = "Document",
                        testTag = "attach_document_button"
                    ) {
                        showAttachmentSheet = false
                        documentPickerLauncher.launch(arrayOf("*/*"))
                    }
                    AttachmentActionChip(
                        icon = Icons.Filled.Poll,
                        label = "Poll",
                        testTag = "attach_poll_button"
                    ) {
                        showAttachmentSheet = false
                        showPollDialog = true
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Start
                ) {
                    AttachmentActionChip(
                        icon = Icons.Filled.LocationOn,
                        label = "Check-In",
                        testTag = "attach_location_button"
                    ) {
                        showAttachmentSheet = false
                        onSendMessage(
                            "Shared current check-in pin (approximate)",
                            "location",
                            replyTarget,
                            "Location Pin",
                            null,
                            null,
                            null,
                            null,
                            silentMode,
                            false
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = silentMode,
                        onClick = { silentMode = !silentMode },
                        label = { Text("Silent Message") },
                        leadingIcon = { Icon(Icons.Filled.NotificationsOff, null, Modifier.size(16.dp)) }
                    )
                    FilterChip(
                        selected = viewOnceMode,
                        onClick = { viewOnceMode = !viewOnceMode },
                        label = { Text("View-Once Mode") },
                        leadingIcon = { Icon(Icons.Filled.VisibilityOff, null, Modifier.size(16.dp)) }
                    )
                }
                Spacer(Modifier.height(28.dp))
            }
        }
    }

    // --- Media Image Preview & Send Dialog (Coil + Firestore Compression) ---
    val previewUri = pendingImageUri
    if (previewUri != null) {
        AlertDialog(
            onDismissRequest = {
                if (!isSendingMedia) {
                    pendingImageUri = null
                    pendingImageCaption = ""
                }
            },
            title = { Text("Send Photo Message") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.testTag("media_preview_dialog")
                ) {
                    AsyncImage(
                        model = previewUri,
                        contentDescription = "Selected photo preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                            .clip(RoundedCornerShape(16.dp))
                    )
                    OutlinedTextField(
                        value = pendingImageCaption,
                        onValueChange = { pendingImageCaption = it.take(300) },
                        label = { Text("Add a caption (optional)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("media_caption_input")
                    )
                    FilterChip(
                        selected = viewOnceMode,
                        onClick = { viewOnceMode = !viewOnceMode },
                        label = { Text("View-Once Photo") },
                        leadingIcon = { Icon(Icons.Filled.VisibilityOff, null, Modifier.size(16.dp)) }
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = !isSendingMedia,
                    onClick = {
                        isSendingMedia = true
                        scope.launch {
                            val encoded = MediaImageHelper.encodeUriToDataUri(context, previewUri)
                            val payloadUri = encoded ?: previewUri.toString()
                            val captionText = pendingImageCaption.trim().ifBlank { "Shared a photo" }
                            onSendMessage(
                                captionText,
                                "image",
                                replyTarget,
                                if (pendingImageCaption.isNotBlank()) captionText.take(80) else "Photo attachment",
                                payloadUri,
                                null,
                                null,
                                null,
                                silentMode,
                                viewOnceMode
                            )
                            replyTarget = null
                            viewOnceMode = false
                            pendingImageUri = null
                            pendingImageCaption = ""
                            isSendingMedia = false
                        }
                    },
                    modifier = Modifier.testTag("media_send_button")
                ) {
                    if (isSendingMedia) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Sending...")
                    } else {
                        Text("Send Photo")
                    }
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isSendingMedia,
                    onClick = {
                        pendingImageUri = null
                        pendingImageCaption = ""
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    // --- Full-Screen Image Lightbox Dialog ---
    val activeLightbox = lightboxImageModel
    if (activeLightbox != null) {
        AlertDialog(
            onDismissRequest = { lightboxImageModel = null },
            title = { Text("Photo") },
            text = {
                AsyncImage(
                    model = activeLightbox,
                    contentDescription = "Full-size photo",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .testTag("image_lightbox_dialog")
                )
            },
            confirmButton = {
                Button(onClick = { lightboxImageModel = null }) {
                    Text("Close")
                }
            }
        )
    }

    // --- AI Smart Compose Bottom Sheet ---
    if (showAiComposeSheet) {
        ModalBottomSheet(onDismissRequest = { showAiComposeSheet = false }) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                    Spacer(Modifier.width(8.dp))
                    Text("Adda Smart AI", style = MaterialTheme.typography.titleLarge)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Private encrypted messages are NEVER sent to Gemini AI without your explicit opt-in consent.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(14.dp))
                if (!preferences.aiConsentEnabled) {
                    Button(
                        onClick = { onEnableAiConsent() },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Enable Consent-Gated AI Tools")
                    }
                } else {
                    Text("Quick Actions", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AssistChip(
                            onClick = { showAiComposeSheet = false; onRequestSmartReplies(messagesList) },
                            label = { Text("Smart Replies") }
                        )
                        AssistChip(
                            onClick = { showAiComposeSheet = false; onSummarizeChat(messagesList) },
                            label = { Text("Summarize Chat") }
                        )
                        AssistChip(
                            onClick = { showAiComposeSheet = false; onRewriteDraft(inputText, "professional") },
                            label = { Text("Polish (Pro)") }
                        )
                        AssistChip(
                            onClick = { showAiComposeSheet = false; onRewriteDraft(inputText, "friendly") },
                            label = { Text("Rewrite Friendly") }
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("Translate Draft Into", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("English", "Hindi", "Bengali", "Spanish", "French").forEach { lang ->
                            AssistChip(
                                onClick = {
                                    if (inputText.isNotBlank()) {
                                        showAiComposeSheet = false
                                        onTranslateText(inputText, lang)
                                    }
                                },
                                label = { Text(lang) }
                            )
                        }
                    }
                }
                Spacer(Modifier.height(28.dp))
            }
        }
    }

    // --- Message Long-Press Action Sheet ---
    val selectedMsg = actionSheetMessage
    if (selectedMsg != null) {
        val decryptedSelected = decryptMessage(selectedMsg)
        ModalBottomSheet(onDismissRequest = { actionSheetMessage = null }) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                // Quick emoji reaction picker
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reaction_picker_bar"),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    listOf("👍", "❤️", "😂", "😮", "😢", "🔥", "🎉").forEach { emoji ->
                        val isSelectedByMe = "$currentUserId:$emoji" in selectedMsg.reactions
                        Surface(
                            shape = CircleShape,
                            color = if (isSelectedByMe) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            border = if (isSelectedByMe) {
                                BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                            } else null,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .clickable {
                                    onToggleReaction(selectedMsg, emoji)
                                    actionSheetMessage = null
                                }
                                .semantics { contentDescription = "React with $emoji" }
                                .testTag("reaction_option_$emoji")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(emoji, style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                if (selectedMsg.senderId == currentUserId) {
                    val seenOthersCount = selectedMsg.readByUids.count { it != currentUserId }
                    val receiptSummary = when {
                        seenOthersCount <= 0 -> "Read receipt: Sent (not yet seen)"
                        conversation.kind == "group" -> "Read receipt: Seen by $seenOthersCount"
                        else -> "Read receipt: Seen"
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = if (seenOthersCount > 0) Icons.Filled.DoneAll else Icons.Filled.Done,
                                contentDescription = null,
                                tint = if (seenOthersCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = receiptSummary,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                SheetActionRow(Icons.AutoMirrored.Filled.Reply, "Reply") {
                    replyTarget = selectedMsg
                    actionSheetMessage = null
                }
                SheetActionRow(Icons.Filled.ContentCopy, "Copy message") {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("Message", decryptedSelected))
                    onShowNotice("Message copied to clipboard")
                    actionSheetMessage = null
                }
                SheetActionRow(Icons.Filled.Star, if (currentUserId in selectedMsg.starredByUids) "Unstar message" else "Star message") {
                    onToggleStar(selectedMsg)
                    actionSheetMessage = null
                }
                SheetActionRow(Icons.Filled.PushPin, "Pin to top banner") {
                    onPinMessage(decryptedSelected)
                    actionSheetMessage = null
                }
                SheetActionRow(Icons.Filled.Translate, "Translate (${preferences.preferredAiLanguage})") {
                    onTranslateText(decryptedSelected, preferences.preferredAiLanguage)
                    actionSheetMessage = null
                }
                SheetActionRow(Icons.Filled.Security, "Scan message for phishing (AI)") {
                    onAnalyzeSafety(decryptedSelected)
                    actionSheetMessage = null
                }
                if (selectedMsg.senderId == currentUserId && !selectedMsg.deletedForEveryone) {
                    SheetActionRow(Icons.Filled.Edit, "Edit message") {
                        editingTarget = selectedMsg
                        inputText = decryptedSelected
                        actionSheetMessage = null
                    }
                    SheetActionRow(Icons.Filled.Delete, "Delete for everyone") {
                        onDeleteForEveryone(selectedMsg.id)
                        actionSheetMessage = null
                    }
                } else {
                    SheetActionRow(Icons.Filled.Flag, "Report message") {
                        reportTargetMessage = selectedMsg
                        actionSheetMessage = null
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    // --- Create Poll Dialog ---
    if (showPollDialog) {
        var question by remember { mutableStateOf("") }
        var opt1 by remember { mutableStateOf("") }
        var opt2 by remember { mutableStateOf("") }
        var opt3 by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPollDialog = false },
            title = { Text("Create Live Poll") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = question, onValueChange = { question = it }, label = { Text("Question") }, singleLine = true)
                    OutlinedTextField(value = opt1, onValueChange = { opt1 = it }, label = { Text("Option 1") }, singleLine = true)
                    OutlinedTextField(value = opt2, onValueChange = { opt2 = it }, label = { Text("Option 2") }, singleLine = true)
                    OutlinedTextField(value = opt3, onValueChange = { opt3 = it }, label = { Text("Option 3 (optional)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val opts = listOf(opt1, opt2, opt3).map { it.trim() }.filter { it.isNotEmpty() }
                        if (question.isNotBlank() && opts.size >= 2) {
                            onSendMessage(question, "poll", null, null, null, null, question, opts, silentMode, false)
                            showPollDialog = false
                        }
                    },
                    enabled = question.isNotBlank() && opt1.isNotBlank() && opt2.isNotBlank()
                ) { Text("Send Poll") }
            },
            dismissButton = {
                TextButton(onClick = { showPollDialog = false }) { Text("Cancel") }
            }
        )
    }

    // --- Safety Number & E2E Security Dialog ---
    if (showSecurityDialog) {
        AlertDialog(
            onDismissRequest = { showSecurityDialog = false },
            icon = { Icon(Icons.Filled.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text("End-to-End Encryption") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Private messages in \"${conversation.title}\" are encrypted client-side with AES-256-GCM before upload. Compare this 60-digit Safety Number with your contact to verify identity.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(
                            text = safetyNumber,
                            fontFamily = MonoFontFamily,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                    Text(
                        text = "Note: Public Channels and Communities are server-indexed broadcasts and are not end-to-end encrypted.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(onClick = { showSecurityDialog = false }) { Text("Verified") }
            }
        )
    }

    // --- Report Message Dialog ---
    if (reportTargetMessage != null) {
        var reason by remember { mutableStateOf("Spam or phishing") }
        var details by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { reportTargetMessage = null },
            title = { Text("Report Content") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("Reason") }, singleLine = true)
                    OutlinedTextField(value = details, onValueChange = { details = it }, label = { Text("Additional details (optional)") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSubmitReport("message", reportTargetMessage!!.id, reason, details)
                    reportTargetMessage = null
                }) { Text("Submit Report") }
            },
            dismissButton = {
                TextButton(onClick = { reportTargetMessage = null }) { Text("Cancel") }
            }
        )
    }

    // --- View-Once Ephemeral Viewer Dialog ---
    val viewOncePair = activeViewOncePayload
    if (viewOncePair != null) {
        val (voMsg, voText) = viewOncePair
        AlertDialog(
            onDismissRequest = { activeViewOncePayload = null },
            icon = { Icon(Icons.Filled.VisibilityOff, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text("View-Once Message") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (voMsg.messageType == "image" && voMsg.attachmentUri.isNotBlank()) {
                        val voModel = remember(voMsg.attachmentUri) {
                            MediaImageHelper.resolveCoilImageModel(voMsg.attachmentUri)
                        }
                        AsyncImage(
                            model = voModel,
                            contentDescription = voMsg.attachmentLabel,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                    }
                    Text(
                        text = voText,
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        text = "This message has been marked as opened and will no longer be viewable once closed.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { activeViewOncePayload = null },
                    modifier = Modifier.testTag("view_once_close_button")
                ) {
                    Text("Close & Burn")
                }
            }
        )
    }

    // --- AI Task Result / Loading / Error Dialog ---
    when (aiTaskState) {
        is AiTaskState.Idle -> Unit
        is AiTaskState.Loading -> {
            AlertDialog(
                onDismissRequest = onDismissAiTask,
                title = { Text("Adda AI") },
                text = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
                        Spacer(Modifier.width(14.dp))
                        Text(aiTaskState.label)
                    }
                },
                confirmButton = {}
            )
        }
        is AiTaskState.TextResult -> {
            AlertDialog(
                onDismissRequest = onDismissAiTask,
                icon = { Icon(Icons.Filled.AutoAwesome, contentDescription = null) },
                title = { Text(aiTaskState.title) },
                text = { Text(aiTaskState.text, style = MaterialTheme.typography.bodyMedium) },
                confirmButton = {
                    if (aiTaskState.applyToDraft) {
                        Button(onClick = {
                            inputText = aiTaskState.text
                            onSaveDraft(aiTaskState.text)
                            onDismissAiTask()
                        }) { Text("Use Draft") }
                    } else {
                        Button(onClick = onDismissAiTask) { Text("Done") }
                    }
                },
                dismissButton = {
                    if (aiTaskState.applyToDraft) {
                        TextButton(onClick = onDismissAiTask) { Text("Dismiss") }
                    }
                }
            )
        }
        is AiTaskState.SafetyResult -> {
            val badgeColor = when (aiTaskState.result.riskLevel) {
                "SAFE" -> OnlineEmerald
                "HIGH_RISK" -> DangerCrimson
                else -> WarningAmber
            }
            AlertDialog(
                onDismissRequest = onDismissAiTask,
                icon = { Icon(Icons.Filled.Security, contentDescription = null, tint = badgeColor) },
                title = { Text("Safety Analysis: ${aiTaskState.result.riskLevel}") },
                text = { Text(aiTaskState.result.explanation) },
                confirmButton = {
                    Button(onClick = onDismissAiTask) { Text("Got it") }
                }
            )
        }
        is AiTaskState.Error -> {
            AlertDialog(
                onDismissRequest = onDismissAiTask,
                icon = { Icon(Icons.Filled.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                title = { Text("AI Notice") },
                text = { Text(aiTaskState.message) },
                confirmButton = {
                    Button(onClick = onDismissAiTask) { Text("Close") }
                }
            )
        }
    }
}

@Composable
private fun ChatWallpaperLayer(style: WallpaperStyle) {
    when (style) {
        WallpaperStyle.AURORA -> {
            Image(
                painter = painterResource(id = R.drawable.img_chat_wallpaper_aurora_1796457126775),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = 0.42f,
                modifier = Modifier.fillMaxSize()
            )
        }
        WallpaperStyle.DUSK -> {
            Image(
                painter = painterResource(id = R.drawable.img_chat_wallpaper_dusk_1796457125975),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = 0.52f,
                modifier = Modifier.fillMaxSize()
            )
        }
        WallpaperStyle.MINIMAL_GRID -> {
            val dotColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val step = 36.dp.toPx()
                var y = step
                while (y < size.height) {
                    var x = step
                    while (x < size.width) {
                        drawCircle(dotColor, radius = 2.dp.toPx(), center = Offset(x, y))
                        x += step
                    }
                    y += step
                }
            }
        }
        WallpaperStyle.DEFAULT -> Unit
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MessageBubbleItem(
    message: Message,
    decryptedText: String,
    resolvedReplyPreview: String,
    highlightQuery: String,
    isMine: Boolean,
    isGroupChat: Boolean,
    currentUserId: String,
    isPlayingAudio: Boolean,
    audioPlaybackProgress: Float,
    onLongPress: () -> Unit,
    onToggleReaction: (String) -> Unit,
    onVotePoll: (Int) -> Unit,
    onOpenViewOnce: () -> Unit,
    onPlayVoice: (String) -> Unit,
    onScanSuspiciousLink: () -> Unit,
    onOpenImageLightbox: (Any) -> Unit
) {
    if (message.messageType == "system") {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.widthIn(max = 320.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Filled.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = decryptedText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }
        return
    }

    val bubbleColor = if (isMine) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
    val textColor = if (isMine) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    val subColor = textColor.copy(alpha = 0.72f)
    val suspiciousHint = remember(decryptedText) { CryptoManager.detectSuspiciousLink(decryptedText) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
    ) {
        Surface(
            color = bubbleColor,
            tonalElevation = if (isMine) 0.dp else 2.dp,
            shape = RoundedCornerShape(
                topStart = 20.dp,
                topEnd = 20.dp,
                bottomStart = if (isMine) 20.dp else 6.dp,
                bottomEnd = if (isMine) 6.dp else 20.dp
            ),
            modifier = Modifier
                .widthIn(max = 310.dp)
                .combinedClickable(onClick = {}, onLongClick = onLongPress)
                .testTag("message_bubble_${message.id}")
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                if (!isMine) {
                    Text(
                        text = message.senderName,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(2.dp))
                }

                // Quoted reply preview
                if (resolvedReplyPreview.isNotBlank()) {
                    Surface(
                        color = textColor.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp)
                    ) {
                        Text(
                            text = resolvedReplyPreview,
                            style = MaterialTheme.typography.bodySmall,
                            color = subColor,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }

                // View-Once wrapper
                if (message.viewOnce && message.viewOnceOpened) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.VisibilityOff, null, tint = subColor, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("View-once message opened", style = MaterialTheme.typography.bodySmall, color = subColor)
                    }
                } else if (message.viewOnce && !isMine && !message.viewOnceOpened) {
                    OutlinedButton(onClick = onOpenViewOnce) {
                        Icon(Icons.Filled.VisibilityOff, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Tap to View Once")
                    }
                } else {
                    when (message.messageType) {
                        "image" -> {
                            val imageModel = remember(message.attachmentUri) {
                                MediaImageHelper.resolveCoilImageModel(message.attachmentUri)
                            }
                            if (imageModel != null) {
                                AsyncImage(
                                    model = imageModel,
                                    contentDescription = message.attachmentLabel.ifBlank { "Photo message" },
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(190.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onOpenImageLightbox(imageModel) }
                                        .testTag("message_image_${message.id}")
                                )
                                Spacer(Modifier.height(6.dp))
                            }
                            Text(text = decryptedText, style = MaterialTheme.typography.bodyMedium, color = textColor)
                        }
                        "voice" -> {
                            val waveformBars = remember(message.voiceWaveform) {
                                VoiceRecorderPlayer.decodeWaveform(message.voiceWaveform)
                            }
                            val isCloudSynced = message.attachmentUri.startsWith(VoiceRecorderPlayer.AUDIO_DATA_URI_PREFIX)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                IconButton(
                                    onClick = { onPlayVoice(message.attachmentUri) },
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(textColor.copy(alpha = 0.16f))
                                        .testTag("voice_play_button_${message.id}")
                                ) {
                                    Icon(
                                        imageVector = if (isPlayingAudio) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                        contentDescription = if (isPlayingAudio) "Stop voice note" else "Play voice note",
                                        tint = textColor
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    VoiceWaveformCanvas(
                                        amplitudes = waveformBars,
                                        progress = if (isPlayingAudio) audioPlaybackProgress else 0f,
                                        activeColor = textColor,
                                        inactiveColor = textColor.copy(alpha = 0.38f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(28.dp)
                                            .testTag("voice_waveform_${message.id}")
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = formatDuration(message.voiceDurationSec.coerceAtLeast(1L)),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = subColor
                                        )
                                        Text(
                                            text = if (isCloudSynced) "Voice note • Synced" else "Voice note",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = subColor
                                        )
                                    }
                                }
                            }
                        }
                        "poll" -> {
                            Text(
                                text = "📊 ${message.pollQuestion}",
                                style = MaterialTheme.typography.titleSmall,
                                color = textColor
                            )
                            Spacer(Modifier.height(8.dp))
                            val totalVotes = message.pollVotes.size.coerceAtLeast(1)
                            message.pollOptions.forEachIndexed { idx, opt ->
                                val count = message.pollVotes.count { it.endsWith(":$idx") }
                                val votedByMe = "$currentUserId:$idx" in message.pollVotes
                                val fraction = count.toFloat() / totalVotes.toFloat()
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onVotePoll(idx) }
                                        .background(textColor.copy(alpha = if (votedByMe) 0.2f else 0.08f))
                                        .padding(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(opt, style = MaterialTheme.typography.bodySmall, color = textColor)
                                        Text("$count", style = MaterialTheme.typography.labelSmall, color = subColor)
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    LinearProgressIndicator(
                                        progress = { fraction },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(4.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                            }
                        }
                        else -> {
                            val highlightBg = if (isMine) {
                                MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.25f)
                            } else {
                                MaterialTheme.colorScheme.tertiaryContainer
                            }
                            val highlightFg = if (isMine) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            }
                            val annotated = remember(decryptedText, highlightQuery, highlightBg, highlightFg) {
                                buildHighlightedMessageText(
                                    text = decryptedText,
                                    query = highlightQuery,
                                    highlightBackground = highlightBg,
                                    highlightColor = highlightFg
                                )
                            }
                            Text(
                                text = annotated,
                                style = MaterialTheme.typography.bodyLarge,
                                color = textColor
                            )
                        }
                    }
                }

                // Inline suspicious link warning
                if (suspiciousHint != null && !message.deletedForEveryone) {
                    Spacer(Modifier.height(6.dp))
                    Surface(
                        color = WarningAmber.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onScanSuspiciousLink() }
                    ) {
                        Row(
                            modifier = Modifier.padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Warning, null, tint = WarningAmber, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "$suspiciousHint • Tap for AI scan",
                                style = MaterialTheme.typography.labelSmall,
                                color = textColor
                            )
                        }
                    }
                }

                // Footer metadata row
                Spacer(Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier.align(Alignment.End)
                ) {
                    if (currentUserId in message.starredByUids) {
                        Icon(Icons.Filled.Star, contentDescription = "Starred", tint = WarningAmber, modifier = Modifier.size(12.dp))
                        Spacer(Modifier.width(4.dp))
                    }
                    if (message.edited) {
                        Text("edited • ", style = MaterialTheme.typography.labelSmall, color = subColor)
                    }
                    if (message.silent) {
                        Icon(Icons.Filled.NotificationsOff, contentDescription = "Silent", tint = subColor, modifier = Modifier.size(12.dp))
                        Spacer(Modifier.width(4.dp))
                    }
                    Text(
                        text = formatTimestampShort(message.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = subColor
                    )
                    if (isMine) {
                        Spacer(Modifier.width(5.dp))
                        val seenOthersCount = message.readByUids.count { it != currentUserId }
                        val isSeen = seenOthersCount > 0
                        val receiptLabel = when {
                            !isSeen -> "Sent"
                            isGroupChat -> "Seen by $seenOthersCount"
                            else -> "Seen"
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.testTag("message_receipt_${message.id}")
                        ) {
                            Icon(
                                imageVector = if (isSeen) Icons.Filled.DoneAll else Icons.Filled.Done,
                                contentDescription = receiptLabel,
                                tint = if (isSeen) Color(0xFF80FFF0) else subColor,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = receiptLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isSeen) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (isSeen) Color(0xFF80FFF0) else subColor
                            )
                        }
                    }
                }
            }
        }

        // Reaction badges under the message bubble (tap to toggle own reaction)
        if (message.reactions.isNotEmpty()) {
            val grouped = message.reactions.mapNotNull { it.substringAfter(":", "").takeIf(String::isNotBlank) }
                .groupingBy { it }.eachCount()
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .padding(top = 4.dp, start = 4.dp, end = 4.dp)
                    .testTag("message_reactions_${message.id}")
            ) {
                grouped.forEach { (emoji, count) ->
                    val reactedByMe = "$currentUserId:$emoji" in message.reactions
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (reactedByMe) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        border = if (reactedByMe) {
                            BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                        } else null,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onToggleReaction(emoji) }
                            .testTag("message_reaction_${message.id}_$emoji")
                    ) {
                        Text(
                            text = if (count > 1) "$emoji $count" else emoji,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (reactedByMe) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VoiceWaveformCanvas(
    amplitudes: List<Float>,
    progress: Float,
    activeColor: Color,
    inactiveColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val bars = amplitudes.ifEmpty { listOf(0.25f) }
        val count = bars.size
        val gapPx = 3.dp.toPx()
        val totalGap = gapPx * (count - 1).coerceAtLeast(0)
        val barWidth = ((size.width - totalGap) / count).coerceAtLeast(2.dp.toPx())
        val corner = CornerRadius(barWidth / 2f, barWidth / 2f)
        val activeThreshold = (progress.coerceIn(0f, 1f) * count)
        bars.forEachIndexed { idx, amp ->
            val clamped = amp.coerceIn(0.12f, 1f)
            val barHeight = (size.height * clamped).coerceAtLeast(4.dp.toPx())
            val top = (size.height - barHeight) / 2f
            val left = idx * (barWidth + gapPx)
            val barColor = if (progress > 0f && idx < activeThreshold) activeColor else inactiveColor
            drawRoundRect(
                color = barColor,
                topLeft = Offset(left, top),
                size = Size(barWidth, barHeight),
                cornerRadius = corner
            )
        }
    }
}

private fun buildHighlightedMessageText(
    text: String,
    query: String,
    highlightBackground: Color,
    highlightColor: Color
): AnnotatedString {
    if (query.isBlank()) return AnnotatedString(text)
    val lowerText = text.lowercase()
    val lowerQuery = query.lowercase()
    return buildAnnotatedString {
        var cursor = 0
        while (cursor < text.length) {
            val matchIndex = lowerText.indexOf(lowerQuery, startIndex = cursor)
            if (matchIndex < 0) {
                append(text.substring(cursor))
                break
            }
            if (matchIndex > cursor) {
                append(text.substring(cursor, matchIndex))
            }
            withStyle(
                SpanStyle(
                    background = highlightBackground,
                    color = highlightColor,
                    fontWeight = FontWeight.Bold
                )
            ) {
                append(text.substring(matchIndex, matchIndex + query.length))
            }
            cursor = matchIndex + query.length
        }
    }
}

@Composable
private fun AttachmentActionChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    testTag: String = "",
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(10.dp)
            .then(if (testTag.isNotBlank()) Modifier.testTag(testTag) else Modifier)
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.onPrimaryContainer)
        }
        Spacer(Modifier.height(6.dp))
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun SheetActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(14.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge)
    }
}

private fun formatTypingLabel(typingUsers: List<TypingIndicator>, isGroup: Boolean): String? {
    val active = typingUsers.filter { it.typing }
    if (active.isEmpty()) return null
    val names = active.map { it.displayName.ifBlank { "Someone" } }
    return when {
        names.size == 1 && !isGroup -> "typing..."
        names.size == 1 -> "${names[0]} is typing..."
        names.size == 2 -> "${names[0]} and ${names[1]} are typing..."
        else -> "${names[0]} and ${names.size - 1} others are typing..."
    }
}

@Composable
private fun TypingIndicatorBubble(
    label: String,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "typing_dots_transition")
    val dot1Alpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 550, delayMillis = 0, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "typing_dot_1"
    )
    val dot2Alpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 550, delayMillis = 160, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "typing_dot_2"
    )
    val dot3Alpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 550, delayMillis = 320, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "typing_dot_3"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag("typing_indicator_bubble"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(dot1Alpha, dot2Alpha, dot3Alpha).forEach { alpha ->
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .graphicsLayer {
                                    this.alpha = alpha
                                    translationY = -(alpha - 0.3f) * 6f
                                }
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                    }
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

