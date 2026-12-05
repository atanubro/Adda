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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.KeyboardArrowDown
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
import androidx.compose.material3.SmallFloatingActionButton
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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.R
import com.example.core.CryptoManager
import com.example.core.UserPreferences
import com.example.core.VoiceRecorderPlayer
import com.example.core.WallpaperStyle
import com.example.data.model.Conversation
import com.example.data.model.Message
import com.example.ui.components.RealtimeMessageList
import com.example.ui.components.SphereAvatar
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
    embeddedPane: Boolean = false
) {
    BackHandler(enabled = !embeddedPane) { onBack() }

    val context = LocalContext.current
    val listState = rememberLazyListState()
    val voiceTool = remember { VoiceRecorderPlayer(context) }

    DisposableEffect(Unit) {
        onDispose { voiceTool.release() }
    }

    var inputText by remember(conversation.id) {
        mutableStateOf(preferences.drafts[conversation.id].orEmpty())
    }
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

    // Voice recording state
    var isRecording by remember { mutableStateOf(false) }
    var recordingSeconds by remember { mutableLongStateOf(0L) }
    val waveformSamples = remember { mutableStateListOf<Float>() }
    var playingMessageId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(isRecording) {
        if (isRecording) {
            recordingSeconds = 0L
            waveformSamples.clear()
            while (isRecording) {
                delay(250L)
                waveformSamples.add(voiceTool.getMaxAmplitudeNormalized())
                if (waveformSamples.size > 28) waveformSamples.removeAt(0)
                if (waveformSamples.size % 4 == 0) recordingSeconds++
            }
        }
    }

    // Zero-permission Android Photo Picker (Play Policy compliant!)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            onSendMessage(
                "Shared a photo",
                "image",
                replyTarget,
                "Photo attachment",
                uri.toString(),
                null,
                null,
                null,
                silentMode,
                viewOnceMode
            )
            replyTarget = null
            viewOnceMode = false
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
            isRecording = voiceTool.startRecording()
        }
    }

    val messagesList = (messagesState as? UiState.Success)?.data ?: emptyList()
    val filteredMessages = remember(messagesList, searchQuery) {
        if (searchQuery.isBlank()) messagesList
        else messagesList.filter { decryptMessage(it).contains(searchQuery, ignoreCase = true) }
    }

    LaunchedEffect(messagesList) {
        if (messagesList.isNotEmpty()) {
            onMarkMessagesRead(messagesList)
        }
    }

    Scaffold(
        snackbarHost = {
            if (!embeddedPane) {
                SnackbarHost(snackbarHostState)
            }
        },
        contentWindowInsets = if (embeddedPane) WindowInsets(0, 0, 0, 0) else androidx.compose.material3.ScaffoldDefaults.contentWindowInsets,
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
                        SphereAvatar(
                            name = conversation.title,
                            size = 38.dp,
                            online = conversation.kind == "direct",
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
                                if (conversation.encrypted) {
                                    Icon(
                                        imageVector = Icons.Filled.Lock,
                                        contentDescription = "Encrypted",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(Modifier.width(3.dp))
                                }
                                Text(
                                    text = when {
                                        conversation.kind == "saved_notes" -> "E2E Personal Vault"
                                        conversation.kind == "group" -> "${conversation.memberUids.size} members • E2E"
                                        else -> "Online • E2E Verified"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                },
                actions = {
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
                // Inline chat search bar
                if (showSearchBar) {
                    Surface(color = MaterialTheme.colorScheme.surface) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search messages in this chat...") },
                            singleLine = true,
                            trailingIcon = {
                                IconButton(onClick = { searchQuery = ""; showSearchBar = false }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Close search")
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        )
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
                        isMine = msg.senderId == currentUserId,
                        currentUserId = currentUserId,
                        isPlayingAudio = playingMessageId == msg.id,
                        onLongPress = { actionSheetMessage = msg },
                        onVotePoll = { optIdx -> onVotePoll(msg, optIdx) },
                        onOpenViewOnce = {
                            activeViewOncePayload = msg to decrypted
                            onOpenViewOnce(msg.id)
                        },
                        onPlayVoice = { uri ->
                            if (playingMessageId == msg.id) {
                                voiceTool.stopPlayback()
                                playingMessageId = null
                            } else {
                                val ok = voiceTool.playAudio(uri) { playingMessageId = null }
                                if (ok) playingMessageId = msg.id
                                else onShowNotice("Voice note file is stored locally on the sender's device.")
                            }
                        },
                        onScanSuspiciousLink = { onAnalyzeSafety(decrypted) }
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
                    if (isRecording) {
                        // Active Voice Recording Waveform Bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = {
                                voiceTool.stopRecording(cancel = true)
                                isRecording = false
                            }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Cancel recording", tint = DangerCrimson)
                            }
                            Text(
                                text = "REC ${formatDuration(recordingSeconds)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = DangerCrimson
                            )
                            Spacer(Modifier.width(10.dp))
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(28.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                waveformSamples.takeLast(20).forEach { amp ->
                                    Box(
                                        modifier = Modifier
                                            .width(4.dp)
                                            .height((amp * 26).coerceAtLeast(4f).dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(MaterialTheme.colorScheme.primary)
                                    )
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            IconButton(
                                onClick = {
                                    val result = voiceTool.stopRecording(cancel = false)
                                    isRecording = false
                                    if (result != null) {
                                        onSendMessage(
                                            "Voice message (${result.durationSec}s)",
                                            "voice",
                                            replyTarget,
                                            "Voice Note",
                                            result.filePath,
                                            result.durationSec,
                                            null,
                                            null,
                                            silentMode,
                                            false
                                        )
                                        replyTarget = null
                                    }
                                },
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary)
                            ) {
                                Icon(
                                    Icons.Filled.Stop,
                                    contentDescription = "Send voice message",
                                    tint = MaterialTheme.colorScheme.onPrimary
                                )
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
                                        onSaveDraft("")
                                    }
                                }
                                OutlinedTextField(
                                    value = inputText,
                                    onValueChange = {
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
                                                    event.key == Key.Enter && !event.isShiftPressed && inputText.isNotBlank() -> {
                                                        submitCurrentInput()
                                                        true
                                                    }
                                                    event.key == Key.Escape -> {
                                                        replyTarget = null
                                                        editingTarget = null
                                                        showSearchBar = false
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
                                                isRecording = voiceTool.startRecording()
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
                    AttachmentActionChip(Icons.Filled.Image, "Photo") {
                        showAttachmentSheet = false
                        photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                    AttachmentActionChip(Icons.Filled.AttachFile, "Document") {
                        showAttachmentSheet = false
                        documentPickerLauncher.launch(arrayOf("*/*"))
                    }
                    AttachmentActionChip(Icons.Filled.Poll, "Poll") {
                        showAttachmentSheet = false
                        showPollDialog = true
                    }
                    AttachmentActionChip(Icons.Filled.LocationOn, "Check-In") {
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
                // Quick emoji reactions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    listOf("👍", "❤️", "😂", "🔥", "🎉", "👀").forEach { emoji ->
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .clickable {
                                    onToggleReaction(selectedMsg, emoji)
                                    actionSheetMessage = null
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(emoji, style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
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
                        AsyncImage(
                            model = voMsg.attachmentUri,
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
    isMine: Boolean,
    currentUserId: String,
    isPlayingAudio: Boolean,
    onLongPress: () -> Unit,
    onVotePoll: (Int) -> Unit,
    onOpenViewOnce: () -> Unit,
    onPlayVoice: (String) -> Unit,
    onScanSuspiciousLink: () -> Unit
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
                            if (message.attachmentUri.isNotBlank()) {
                                AsyncImage(
                                    model = message.attachmentUri,
                                    contentDescription = message.attachmentLabel,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(170.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                                Spacer(Modifier.height(6.dp))
                            }
                            Text(text = decryptedText, style = MaterialTheme.typography.bodyMedium, color = textColor)
                        }
                        "voice" -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                IconButton(
                                    onClick = { onPlayVoice(message.attachmentUri) },
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(textColor.copy(alpha = 0.16f))
                                ) {
                                    Icon(
                                        imageVector = if (isPlayingAudio) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                        contentDescription = "Play voice note",
                                        tint = textColor
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text("Voice Message", style = MaterialTheme.typography.labelLarge, color = textColor)
                                    Text(formatDuration(message.voiceDurationSec), style = MaterialTheme.typography.labelSmall, color = subColor)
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
                            Text(
                                text = decryptedText,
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
                        Spacer(Modifier.width(4.dp))
                        val isRead = message.readByUids.size > 1
                        Icon(
                            imageVector = if (isRead) Icons.Filled.DoneAll else Icons.Filled.Done,
                            contentDescription = if (isRead) "Read" else "Sent",
                            tint = if (isRead) Color(0xFF80FFF0) else subColor,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }

        // Reaction badges
        if (message.reactions.isNotEmpty()) {
            val grouped = message.reactions.mapNotNull { it.substringAfter(":", "").takeIf(String::isNotBlank) }
                .groupingBy { it }.eachCount()
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(top = 3.dp, start = 4.dp, end = 4.dp)
            ) {
                grouped.forEach { (emoji, count) ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = if (count > 1) "$emoji $count" else emoji,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AttachmentActionChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(10.dp)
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
