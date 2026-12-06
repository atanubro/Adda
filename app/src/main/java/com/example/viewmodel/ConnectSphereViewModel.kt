package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.CryptoManager
import com.example.core.FontScaleOption
import com.example.core.PreferencesRepository
import com.example.core.ThemeMode
import com.example.core.UserPreferences
import com.example.core.WallpaperStyle
import com.example.data.model.BlockedUser
import com.example.data.model.CallRecord
import com.example.data.model.Channel
import com.example.data.model.ChannelPost
import com.example.data.model.Conversation
import com.example.data.model.DirectoryEntry
import com.example.data.model.Message
import com.example.data.model.StatusUpdate
import com.example.data.model.TypingIndicator
import com.example.data.model.UserProfile
import com.example.data.repository.ConnectSphereRepository
import com.example.data.repository.SafetyCheckResult
import com.example.data.repository.SmartAiRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface AiTaskState {
    data object Idle : AiTaskState
    data class Loading(val label: String) : AiTaskState
    data class TextResult(val title: String, val text: String, val applyToDraft: Boolean = false) : AiTaskState
    data class SafetyResult(val result: SafetyCheckResult) : AiTaskState
    data class Error(val message: String) : AiTaskState
}

data class ActiveCallSession(
    val callId: String,
    val peerName: String,
    val peerUserId: String,
    val callType: String,
    val lowDataMode: Boolean,
    val elapsedSeconds: Long = 0L,
    val muted: Boolean = false,
    val speakerOn: Boolean = false,
    val videoEnabled: Boolean = false,
    val noiseSuppression: Boolean = true
)

@OptIn(ExperimentalCoroutinesApi::class)
class ConnectSphereViewModel(
    private val repository: ConnectSphereRepository,
    private val aiRepository: SmartAiRepository,
    private val prefsRepository: PreferencesRepository,
    val currentUserId: String
) : ViewModel() {

    private companion object {
        const val TAG = "ConnectSphereVM"
        const val STOP_TIMEOUT_MS = 5000L
    }

    val preferences: StateFlow<UserPreferences> = prefsRepository.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UserPreferences())

    val userProfile: StateFlow<UiState<UserProfile?>> = repository.observeMyProfile(currentUserId)
        .toUiState("Failed to load profile")

    val directory: StateFlow<UiState<List<DirectoryEntry>>> = repository.observeDirectory(currentUserId)
        .toUiState("Failed to load user directory")

    val conversations: StateFlow<UiState<List<Conversation>>> = repository.observeConversations(currentUserId)
        .toUiState("Failed to load conversations")

    val channels: StateFlow<UiState<List<Channel>>> = repository.observePublicChannels(currentUserId)
        .toUiState("Failed to load channels")

    val statusUpdates: StateFlow<UiState<List<StatusUpdate>>> = repository.observeStatusUpdates(currentUserId)
        .toUiState("Failed to load updates")

    val calls: StateFlow<UiState<List<CallRecord>>> = repository.observeCalls(currentUserId)
        .toUiState("Failed to load call history")

    val blockedUsers: StateFlow<UiState<List<BlockedUser>>> = repository.observeBlockedUsers(currentUserId)
        .toUiState("Failed to load blocked users")

    private val _selectedConversationId = MutableStateFlow<String?>(null)
    val selectedConversationId: StateFlow<String?> = _selectedConversationId.asStateFlow()

    val activeMessages: StateFlow<UiState<List<Message>>> = _selectedConversationId
        .flatMapLatest { convId ->
            if (convId.isNullOrBlank()) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observeMessages(convId, currentUserId).toUiStateFlow("Failed to load messages")
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val activeTypingUsers: StateFlow<List<TypingIndicator>> = _selectedConversationId
        .flatMapLatest { convId ->
            if (convId.isNullOrBlank()) {
                flowOf(emptyList())
            } else {
                repository.observeTypingUsers(convId, currentUserId)
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        Log.w(TAG, "Typing indicator observer error", firestoreError ?: error)
                        emit(emptyList())
                    }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    private val _selectedChannelId = MutableStateFlow<String?>(null)
    val selectedChannelId: StateFlow<String?> = _selectedChannelId.asStateFlow()

    val activeChannelPosts: StateFlow<UiState<List<ChannelPost>>> = _selectedChannelId
        .flatMapLatest { chanId ->
            if (chanId.isNullOrBlank()) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observeChannelPosts(chanId, currentUserId).toUiStateFlow("Failed to load channel posts")
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _aiTaskState = MutableStateFlow<AiTaskState>(AiTaskState.Idle)
    val aiTaskState: StateFlow<AiTaskState> = _aiTaskState.asStateFlow()

    private val _smartReplies = MutableStateFlow<List<String>>(emptyList())
    val smartReplies: StateFlow<List<String>> = _smartReplies.asStateFlow()

    private val _activeCall = MutableStateFlow<ActiveCallSession?>(null)
    val activeCall: StateFlow<ActiveCallSession?> = _activeCall.asStateFlow()

    private var callTimerJob: kotlinx.coroutines.Job? = null

    init {
        viewModelScope.launch {
            repository.ensureUserProfileExists().onFailure { e ->
                _snackbarMessage.value = e.localizedMessage ?: "Could not sync user profile"
            }
        }
    }

    private fun <T> Flow<T>.toUiStateFlow(fallbackMsg: String): Flow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, fallbackMsg, root)
                emit(UiState.Error(root.message ?: fallbackMsg))
            }

    private fun <T> Flow<T>.toUiState(fallbackMsg: String): StateFlow<UiState<T>> =
        this.toUiStateFlow(fallbackMsg)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun selectConversation(conversationId: String?) {
        _selectedConversationId.value = conversationId
        _smartReplies.value = emptyList()
        _aiTaskState.value = AiTaskState.Idle
    }

    fun selectChannel(channelId: String?) {
        _selectedChannelId.value = channelId
    }

    fun currentDisplayName(): String {
        val state = userProfile.value
        val name = (state as? UiState.Success)?.data?.displayName
        return if (!name.isNullOrBlank()) name else "Adda Member"
    }

    fun updateAvailabilityStatus(status: String) {
        viewModelScope.launch {
            repository.updateUserStatus(status)
                .onSuccess {
                    val label = status.replaceFirstChar { it.uppercase() }
                    _snackbarMessage.value = "Status updated to $label"
                }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to update status" }
        }
    }

    fun findPeerPublicKey(conversation: Conversation): String? {
        if (conversation.peerUserId.isBlank()) return null
        val dir = (directory.value as? UiState.Success)?.data ?: return null
        return dir.firstOrNull { it.userId == conversation.peerUserId }?.publicKeyB64
    }

    fun decryptMessageText(conversation: Conversation, message: Message): String {
        if (message.deletedForEveryone) return "This message was deleted"
        if (!message.encrypted || message.ciphertextB64.isBlank() || message.ivB64.isBlank()) {
            return message.body
        }
        val peerKey = findPeerPublicKey(conversation)
        val primaryKey = CryptoManager.deriveConversationKey(
            conversationId = conversation.id,
            memberUids = conversation.memberUids,
            localUserId = currentUserId,
            peerPublicKeyB64 = peerKey
        )
        CryptoManager.decryptMessage(message.ciphertextB64, message.ivB64, primaryKey)?.let { return it }
        if (!peerKey.isNullOrBlank()) {
            val fallbackKey = CryptoManager.deriveFallbackConversationKey(
                conversationId = conversation.id,
                memberUids = conversation.memberUids
            )
            CryptoManager.decryptMessage(message.ciphertextB64, message.ivB64, fallbackKey)?.let { return it }
        }
        return message.body
    }

    fun computeConversationSafetyNumber(conversation: Conversation): String {
        val myFp = (userProfile.value as? UiState.Success)?.data?.publicKeyB64 ?: currentUserId
        val peerKey = findPeerPublicKey(conversation) ?: conversation.id
        return CryptoManager.computeSafetyNumber(
            myFp.toByteArray(Charsets.UTF_8),
            peerKey.toByteArray(Charsets.UTF_8)
        )
    }

    // --- Conversations & Messaging ---

    fun startDirectChat(peer: DirectoryEntry, onCreated: (String) -> Unit) {
        viewModelScope.launch {
            repository.createDirectConversation(peer)
                .onSuccess { convId ->
                    _selectedConversationId.value = convId
                    onCreated(convId)
                }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to create chat" }
        }
    }

    fun createGroupChat(
        title: String,
        memberUids: List<String>,
        folder: String,
        disappearingSeconds: Long,
        slowModeSeconds: Long,
        communityId: String? = null,
        onCreated: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.createGroupConversation(title, memberUids, folder, disappearingSeconds, slowModeSeconds, communityId)
                .onSuccess { convId ->
                    _snackbarMessage.value = "Encrypted group \"$title\" created"
                    onCreated(convId)
                }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to create group" }
        }
    }

    fun sendMessage(
        conversation: Conversation,
        plaintext: String,
        messageType: String = "text",
        replyTo: Message? = null,
        attachmentLabel: String? = null,
        attachmentUri: String? = null,
        voiceDurationSec: Long? = null,
        voiceWaveform: String? = null,
        pollQuestion: String? = null,
        pollOptions: List<String>? = null,
        silent: Boolean = false,
        viewOnce: Boolean = false
    ) {
        viewModelScope.launch {
            val peerPub = findPeerPublicKey(conversation)
            repository.sendMessage(
                conversation = conversation,
                senderName = currentDisplayName(),
                plaintext = plaintext,
                messageType = messageType,
                replyTo = replyTo,
                attachmentLabel = attachmentLabel,
                attachmentUri = attachmentUri,
                voiceDurationSec = voiceDurationSec,
                voiceWaveform = voiceWaveform,
                pollQuestion = pollQuestion,
                pollOptions = pollOptions,
                silent = silent,
                viewOnce = viewOnce,
                peerPublicKeyB64 = peerPub
            ).onSuccess {
                prefsRepository.saveDraft(conversation.id, "")
                repository.setTypingStatus(conversation, currentDisplayName(), typing = false)
            }.onFailure {
                _snackbarMessage.value = it.localizedMessage ?: "Could not send message"
            }
        }
    }

    fun setTypingStatus(conversation: Conversation, typing: Boolean) {
        viewModelScope.launch {
            repository.setTypingStatus(conversation, currentDisplayName(), typing)
        }
    }

    fun editMessage(conversation: Conversation, message: Message, newText: String) {
        viewModelScope.launch {
            repository.editMessage(conversation, message, newText, findPeerPublicKey(conversation))
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to edit message" }
        }
    }

    fun deleteMessageForEveryone(conversationId: String, messageId: String) {
        viewModelScope.launch {
            repository.deleteMessageForEveryone(conversationId, messageId)
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to delete message" }
        }
    }

    fun toggleReaction(conversationId: String, message: Message, emoji: String) {
        viewModelScope.launch {
            repository.toggleReaction(conversationId, message, emoji)
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Could not update reaction" }
        }
    }

    fun toggleStar(conversationId: String, message: Message) {
        viewModelScope.launch {
            repository.toggleStarMessage(conversationId, message)
                .onSuccess { _snackbarMessage.value = "Updated starred messages" }
        }
    }

    fun votePoll(conversationId: String, message: Message, optionIndex: Int) {
        viewModelScope.launch {
            repository.votePoll(conversationId, message, optionIndex)
        }
    }

    fun openViewOnce(conversationId: String, messageId: String) {
        viewModelScope.launch {
            repository.openViewOnceMessage(conversationId, messageId)
        }
    }

    fun pinMessage(conversationId: String, preview: String) {
        viewModelScope.launch {
            repository.pinMessageToConversation(conversationId, preview)
                .onSuccess { _snackbarMessage.value = "Message pinned to conversation banner" }
        }
    }

    fun markConversationRead(conversationId: String, messages: List<Message>) {
        val receiptsEnabled = (userProfile.value as? UiState.Success)?.data?.readReceiptsEnabled ?: true
        if (!receiptsEnabled) return
        viewModelScope.launch {
            repository.markMessagesAsRead(conversationId, messages)
        }
    }

    fun updateConversationPrefs(
        conversationId: String,
        archived: Boolean? = null,
        pinned: Boolean? = null,
        muted: Boolean? = null,
        locked: Boolean? = null,
        folder: String? = null,
        disappearingSeconds: Long? = null
    ) {
        if (locked == true && preferences.value.appLockPinHash.isBlank()) {
            _snackbarMessage.value = "Set a 4-6 digit Security PIN in Settings → Privacy & Security before locking chats."
            return
        }
        viewModelScope.launch {
            repository.updateConversationPreferences(
                conversationId, archived, pinned, muted, locked, folder, disappearingSeconds
            ).onFailure { _snackbarMessage.value = it.localizedMessage ?: "Update failed" }
        }
    }

    fun saveDraft(conversationId: String, text: String) {
        viewModelScope.launch {
            prefsRepository.saveDraft(conversationId, text)
        }
    }

    // --- Channels & Communities ---

    fun createChannel(name: String, description: String, category: String) {
        viewModelScope.launch {
            repository.createChannel(name, description, category)
                .onSuccess { _snackbarMessage.value = "${if (category == "community") "Community" else "Channel"} created" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to create" }
        }
    }

    fun toggleChannelSubscription(channel: Channel) {
        viewModelScope.launch {
            repository.toggleChannelSubscription(channel)
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Subscription update failed" }
        }
    }

    fun publishChannelPost(channel: Channel, content: String) {
        viewModelScope.launch {
            repository.publishChannelPost(channel, currentDisplayName(), content)
                .onSuccess { _snackbarMessage.value = "Announcement published" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Could not publish post" }
        }
    }

    fun reactChannelPost(channelId: String, post: ChannelPost, emoji: String) {
        viewModelScope.launch {
            repository.reactChannelPost(channelId, post, emoji)
        }
    }

    // --- Status Updates ---

    fun postStatus(text: String, backgroundStyle: String) {
        viewModelScope.launch {
            repository.postStatusUpdate(currentDisplayName(), text, backgroundStyle)
                .onSuccess { _snackbarMessage.value = "24-hour status published" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to post status" }
        }
    }

    fun viewOrReactStatus(status: StatusUpdate, emoji: String? = null) {
        viewModelScope.launch {
            repository.recordStatusViewAndReaction(status, emoji)
        }
    }

    // --- Calls ---

    fun startCall(peerUserId: String, peerName: String, callType: String) {
        val lowData = preferences.value.lowDataCalls
        viewModelScope.launch {
            repository.startCallLog(peerUserId, peerName, callType, lowData)
                .onSuccess { callId ->
                    val isVideo = callType.contains("video")
                    _activeCall.value = ActiveCallSession(
                        callId = callId,
                        peerName = peerName,
                        peerUserId = peerUserId,
                        callType = callType,
                        lowDataMode = lowData,
                        videoEnabled = isVideo
                    )
                    callTimerJob?.cancel()
                    callTimerJob = viewModelScope.launch {
                        while (true) {
                            delay(1000L)
                            _activeCall.value = _activeCall.value?.let {
                                it.copy(elapsedSeconds = it.elapsedSeconds + 1L)
                            } ?: break
                        }
                    }
                }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Could not start call" }
        }
    }

    fun toggleCallMute() {
        _activeCall.value = _activeCall.value?.let { it.copy(muted = !it.muted) }
    }

    fun toggleCallSpeaker() {
        _activeCall.value = _activeCall.value?.let { it.copy(speakerOn = !it.speakerOn) }
    }

    fun toggleCallVideo() {
        _activeCall.value = _activeCall.value?.let { it.copy(videoEnabled = !it.videoEnabled) }
    }

    fun toggleCallNoiseSuppression() {
        _activeCall.value = _activeCall.value?.let { it.copy(noiseSuppression = !it.noiseSuppression) }
    }

    fun endActiveCall() {
        val session = _activeCall.value ?: return
        callTimerJob?.cancel()
        callTimerJob = null
        _activeCall.value = null
        viewModelScope.launch {
            repository.endCallLog(session.callId, session.elapsedSeconds)
                .onSuccess { _snackbarMessage.value = "Call ended (${session.elapsedSeconds}s) and saved to call log" }
        }
    }

    // --- Consent-Gated Firebase AI Logic Smart Tools ---

    fun dismissAiTask() {
        _aiTaskState.value = AiTaskState.Idle
    }

    fun requestSmartReplies(conversation: Conversation, messages: List<Message>) {
        if (!preferences.value.aiConsentEnabled) {
            _snackbarMessage.value = "Enable Smart AI in Settings or the AI banner first."
            return
        }
        val snippets = messages.takeLast(6).map { "${it.senderName}: ${decryptMessageText(conversation, it)}" }
        viewModelScope.launch {
            _aiTaskState.value = AiTaskState.Loading("Generating smart replies...")
            aiRepository.generateSmartReplies(snippets)
                .onSuccess { res ->
                    _smartReplies.value = res.replies
                    _aiTaskState.value = AiTaskState.Idle
                }
                .onFailure { e ->
                    _aiTaskState.value = AiTaskState.Error(e.localizedMessage ?: "Could not generate smart replies")
                }
        }
    }

    fun rewriteDraftWithAi(draft: String, tone: String) {
        if (!preferences.value.aiConsentEnabled) {
            _aiTaskState.value = AiTaskState.Error("Enable AI Smart Tools consent first so private drafts are only shared with your permission.")
            return
        }
        if (draft.isBlank()) {
            _snackbarMessage.value = "Type a message first to rewrite or polish it."
            return
        }
        viewModelScope.launch {
            _aiTaskState.value = AiTaskState.Loading("Polishing draft ($tone)...")
            aiRepository.rewriteOrCorrect(draft, tone)
                .onSuccess { rewritten ->
                    _aiTaskState.value = AiTaskState.TextResult(
                        title = "AI Polished ($tone)",
                        text = rewritten,
                        applyToDraft = true
                    )
                }
                .onFailure { e ->
                    _aiTaskState.value = AiTaskState.Error(e.localizedMessage ?: "Rewrite failed")
                }
        }
    }

    fun translateWithAi(text: String, targetLanguage: String = preferences.value.preferredAiLanguage) {
        if (!preferences.value.aiConsentEnabled) {
            _aiTaskState.value = AiTaskState.Error("Enable AI Smart Tools consent first.")
            return
        }
        viewModelScope.launch {
            _aiTaskState.value = AiTaskState.Loading("Translating to $targetLanguage...")
            aiRepository.translateMessage(text, targetLanguage)
                .onSuccess { translated ->
                    _aiTaskState.value = AiTaskState.TextResult(
                        title = "Translated ($targetLanguage)",
                        text = translated,
                        applyToDraft = false
                    )
                }
                .onFailure { e ->
                    _aiTaskState.value = AiTaskState.Error(e.localizedMessage ?: "Translation failed")
                }
        }
    }

    fun summarizeConversationWithAi(conversation: Conversation, messages: List<Message>) {
        if (!preferences.value.aiConsentEnabled) {
            _aiTaskState.value = AiTaskState.Error("Enable AI Smart Tools consent first.")
            return
        }
        if (messages.isEmpty()) {
            _snackbarMessage.value = "No messages to summarize yet."
            return
        }
        val transcript = messages.takeLast(25).map { "${it.senderName}: ${decryptMessageText(conversation, it)}" }
        viewModelScope.launch {
            _aiTaskState.value = AiTaskState.Loading("Summarizing conversation...")
            aiRepository.summarizeConversation(transcript)
                .onSuccess { summary ->
                    _aiTaskState.value = AiTaskState.TextResult(
                        title = "Conversation Summary",
                        text = summary,
                        applyToDraft = false
                    )
                }
                .onFailure { e ->
                    _aiTaskState.value = AiTaskState.Error(e.localizedMessage ?: "Summarization failed")
                }
        }
    }

    fun analyzeMessageSafetyWithAi(text: String) {
        if (!preferences.value.aiConsentEnabled) {
            _aiTaskState.value = AiTaskState.Error("Enable AI Smart Tools consent first.")
            return
        }
        viewModelScope.launch {
            _aiTaskState.value = AiTaskState.Loading("Scanning for phishing & scam patterns...")
            aiRepository.analyzeMessageSafety(text)
                .onSuccess { result ->
                    _aiTaskState.value = AiTaskState.SafetyResult(result)
                }
                .onFailure { e ->
                    _aiTaskState.value = AiTaskState.Error(e.localizedMessage ?: "Safety check failed")
                }
        }
    }

    // --- Profile, Privacy, Moderation & Settings ---

    fun updateProfile(
        displayName: String,
        username: String,
        bio: String,
        showLastSeen: Boolean,
        readReceiptsEnabled: Boolean,
        profilePhotoPrivacy: String
    ) {
        viewModelScope.launch {
            repository.updateProfile(displayName, username, bio, showLastSeen, readReceiptsEnabled, profilePhotoPrivacy)
                .onSuccess { _snackbarMessage.value = "Profile & privacy settings saved" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to update profile" }
        }
    }

    fun blockUser(entry: DirectoryEntry) {
        viewModelScope.launch {
            repository.blockUser(entry)
                .onSuccess { _snackbarMessage.value = "Blocked ${entry.displayName}" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to block user" }
        }
    }

    fun unblockUser(blockedUserId: String) {
        viewModelScope.launch {
            repository.unblockUser(blockedUserId)
                .onSuccess { _snackbarMessage.value = "User unblocked" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to unblock user" }
        }
    }

    fun submitReport(targetType: String, targetId: String, reason: String, details: String) {
        viewModelScope.launch {
            repository.submitAbuseReport(targetType, targetId, reason, details)
                .onSuccess { _snackbarMessage.value = "Report submitted for moderation review" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to submit report" }
        }
    }

    fun deleteAccount(onComplete: () -> Unit) {
        viewModelScope.launch {
            repository.deleteAccountData()
                .onSuccess {
                    _snackbarMessage.value = "Account data deleted"
                    onComplete()
                }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Could not delete account" }
        }
    }

    // --- Preferences ---

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { prefsRepository.setThemeMode(mode) }
    fun setWallpaperStyle(style: WallpaperStyle) = viewModelScope.launch { prefsRepository.setWallpaperStyle(style) }
    fun setFontScale(scale: FontScaleOption) = viewModelScope.launch { prefsRepository.setFontScale(scale) }
    fun setAiConsent(enabled: Boolean) = viewModelScope.launch { prefsRepository.setAiConsent(enabled) }
    fun setPreferredAiLanguage(lang: String) = viewModelScope.launch { prefsRepository.setPreferredAiLanguage(lang) }
    fun setScreenshotProtection(enabled: Boolean) = viewModelScope.launch { prefsRepository.setScreenshotProtection(enabled) }
    fun setLowDataCalls(enabled: Boolean) = viewModelScope.launch { prefsRepository.setLowDataCalls(enabled) }
    fun setWifiOnlyDownloads(enabled: Boolean) = viewModelScope.launch { prefsRepository.setWifiOnlyDownloads(enabled) }
    fun setNotificationsMuted(muted: Boolean) = viewModelScope.launch { prefsRepository.setNotificationsMuted(muted) }
    fun setVibrationEnabled(enabled: Boolean) = viewModelScope.launch { prefsRepository.setVibrationEnabled(enabled) }

    fun setAppLockPin(enabled: Boolean, rawPin: String? = null) = viewModelScope.launch {
        val hash = rawPin?.takeIf { it.length >= 4 }?.let { CryptoManager.hashPin(it) }
        prefsRepository.setAppLock(enabled, hash)
        _snackbarMessage.value = if (enabled) "App Lock PIN enabled" else "App Lock disabled"
    }

    fun clearLocalCache() = viewModelScope.launch {
        prefsRepository.clearAllLocalCache()
        _snackbarMessage.value = "Local cache cleared"
    }

    override fun onCleared() {
        super.onCleared()
        callTimerJob?.cancel()
    }
}
