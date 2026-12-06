package com.example

import android.content.Context
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import com.example.auth.AuthScreen
import com.example.core.CryptoManager
import com.example.core.ThemeMode
import com.example.core.UserPreferences
import com.example.core.VoiceRecorderPlayer
import com.example.data.model.Conversation
import com.example.data.model.DirectoryEntry
import com.example.data.model.Message
import com.example.data.model.TypingIndicator
import com.example.data.model.UserProfile
import java.io.File
import kotlinx.coroutines.runBlocking
import com.example.ui.components.PinLockGateScreen
import com.example.ui.components.RealtimeMessageList
import com.example.ui.screens.ChatsTabScreen
import com.example.ui.screens.ConversationScreen
import com.example.ui.screens.SettingsTabScreen
import com.example.ui.screens.UserProfileScreen
import com.example.ui.theme.ConnectSphereTheme
import com.example.viewmodel.AiTaskState
import com.example.viewmodel.UiState
import com.google.firebase.Timestamp
import java.util.Calendar
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class ConnectSphereUiRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `pin lock gate rejects wrong PIN and unlocks with matching PIN`() {
        var unlocked = false
        val expectedHash = CryptoManager.hashPin("2468")

        composeTestRule.setContent {
            ConnectSphereTheme {
                PinLockGateScreen(
                    expectedPinHash = expectedHash,
                    onUnlocked = { unlocked = true }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("pin_lock_input").performTextInput("1111")
        composeTestRule.onNodeWithTag("pin_unlock_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Incorrect PIN. Please try again.").assertIsDisplayed()
        assertTrue(!unlocked)

        composeTestRule.onNodeWithTag("pin_lock_input").performTextInput("2468")
        composeTestRule.onNodeWithTag("pin_unlock_button").performClick()
        composeTestRule.waitForIdle()

        assertTrue(unlocked)
    }

    @Test
    fun `chats tab filters by folder and search query`() {
        val conversations = listOf(
            Conversation(id = "c1", title = "Saved Messages", kind = "saved_notes", folder = "personal", lastMessagePreview = "Vault"),
            Conversation(id = "c2", title = "Design Sprint Team", kind = "group", folder = "work", lastMessagePreview = "Review mockups"),
            Conversation(id = "c3", title = "Old Archive", kind = "direct", folder = "personal", archived = true, lastMessagePreview = "Done")
        )

        composeTestRule.setContent {
            ConnectSphereTheme {
                ChatsTabScreen(
                    currentUserId = "u1",
                    conversationsState = UiState.Success(conversations),
                    directoryState = UiState.Success(emptyList()),
                    blockedUsers = emptyList(),
                    preferences = UserPreferences(),
                    showNewChatSheet = false,
                    onDismissNewChatSheet = {},
                    onOpenNewChatSheet = {},
                    onSelectConversation = {},
                    onStartDirectChat = {},
                    onCreateGroupChat = { _, _, _, _, _ -> },
                    onUpdateConvPrefs = { _, _, _, _, _, _, _ -> }
                )
            }
        }
        composeTestRule.waitForIdle()

        // Default "All" hides archived
        composeTestRule.onNodeWithText("Saved Messages").assertIsDisplayed()
        composeTestRule.onNodeWithText("Design Sprint Team").assertIsDisplayed()

        // Filter to Work folder
        composeTestRule.onNodeWithTag("folder_chip_work").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Design Sprint Team").assertIsDisplayed()

        // Filter to Archived folder
        composeTestRule.onNodeWithTag("folder_chip_archived").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Old Archive").assertIsDisplayed()

        // Switch back to All and search
        composeTestRule.onNodeWithTag("folder_chip_all").performClick()
        composeTestRule.onNodeWithTag("chats_search_input").performTextInput("Sprint")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Design Sprint Team").assertIsDisplayed()
    }

    @Test
    fun `conversation screen decrypts messages, shows view-once dialog before burn, and sends messages`() {
        val conv = Conversation(
            id = "dm_u1_u2",
            title = "Maya Lin",
            kind = "direct",
            memberUids = listOf("u1", "u2"),
            encrypted = true
        )
        val key = CryptoManager.deriveFallbackConversationKey(conv.id, conv.memberUids)
        val enc1 = CryptoManager.encryptMessage("Meet at the north gate at 5pm", key)!!
        val enc2 = CryptoManager.encryptMessage("One-time passcode: 994210", key)!!

        val messages = listOf(
            Message(
                id = "m1",
                conversationId = conv.id,
                memberUids = conv.memberUids,
                senderId = "u2",
                senderName = "Maya Lin",
                body = "[Encrypted message]",
                ciphertextB64 = enc1.ciphertextB64,
                ivB64 = enc1.ivB64,
                encrypted = true
            ),
            Message(
                id = "m2",
                conversationId = conv.id,
                memberUids = conv.memberUids,
                senderId = "u1",
                senderName = "Me",
                body = "On my way!",
                replyToMessageId = "m1",
                replyToPreview = "Maya Lin: [Encrypted message]",
                encrypted = false
            ),
            Message(
                id = "m3",
                conversationId = conv.id,
                memberUids = conv.memberUids,
                senderId = "u2",
                senderName = "Maya Lin",
                body = "[Encrypted message]",
                ciphertextB64 = enc2.ciphertextB64,
                ivB64 = enc2.ivB64,
                encrypted = true,
                viewOnce = true,
                viewOnceOpened = false
            )
        )

        var sentMessageText: String? = null
        var openedViewOnceId: String? = null

        composeTestRule.setContent {
            ConnectSphereTheme {
                ConversationScreen(
                    conversation = conv,
                    currentUserId = "u1",
                    messagesState = UiState.Success(messages),
                    preferences = UserPreferences(),
                    aiTaskState = AiTaskState.Idle,
                    smartReplies = emptyList(),
                    safetyNumber = "12345 67890",
                    decryptMessage = { msg ->
                        if (msg.encrypted) CryptoManager.decryptMessage(msg.ciphertextB64, msg.ivB64, key) ?: msg.body
                        else msg.body
                    },
                    onBack = {},
                    onSendMessage = { text, _, _, _, _, _, _, _, _, _ -> sentMessageText = text },
                    onEditMessage = { _, _ -> },
                    onDeleteForEveryone = {},
                    onToggleReaction = { _, _ -> },
                    onToggleStar = {},
                    onVotePoll = { _, _ -> },
                    onOpenViewOnce = { id -> openedViewOnceId = id },
                    onPinMessage = {},
                    onSaveDraft = {},
                    onStartVoiceCall = {},
                    onStartVideoCall = {},
                    onUpdateDisappearing = {},
                    onRequestSmartReplies = {},
                    onRewriteDraft = { _, _ -> },
                    onTranslateText = { _, _ -> },
                    onSummarizeChat = {},
                    onAnalyzeSafety = {},
                    onDismissAiTask = {},
                    onEnableAiConsent = {},
                    onSubmitReport = { _, _, _, _ -> }
                )
            }
        }
        composeTestRule.waitForIdle()

        // Decrypted message and decrypted reply quote are both rendered
        composeTestRule.onNodeWithText("Meet at the north gate at 5pm").assertIsDisplayed()
        composeTestRule.onNodeWithText("Maya Lin: Meet at the north gate at 5pm").assertIsDisplayed()

        // View-Once opens viewer dialog showing decrypted content before dismissal
        composeTestRule.onNodeWithText("Tap to View Once").performClick()
        composeTestRule.waitForIdle()
        assertEquals("m3", openedViewOnceId)
        composeTestRule.onNodeWithText("One-time passcode: 994210").assertIsDisplayed()
        composeTestRule.onNodeWithTag("view_once_close_button").performClick()
        composeTestRule.waitForIdle()

        // Send a new message through the composer
        composeTestRule.onNodeWithTag("chat_message_input").performTextInput("See you shortly!")
        composeTestRule.onNodeWithTag("chat_send_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals("See you shortly!", sentMessageText)
    }

    @Test
    fun `settings screen renders profile and updates theme selection`() {
        var selectedTheme: ThemeMode? = null
        val profile = UserProfile(
            id = "u1",
            userId = "u1",
            username = "atanu_dev",
            displayName = "Atanu",
            bio = "Building ConnectSphere"
        )

        composeTestRule.setContent {
            ConnectSphereTheme {
                SettingsTabScreen(
                    userProfileState = UiState.Success(profile),
                    blockedUsersState = UiState.Success(emptyList()),
                    preferences = UserPreferences(),
                    onUpdateProfile = { _, _, _, _, _, _ -> },
                    onThemeModeChange = { selectedTheme = it },
                    onWallpaperChange = {},
                    onFontScaleChange = {},
                    onAiConsentChange = {},
                    onAiLanguageChange = {},
                    onSetAppLockPin = { _, _ -> },
                    onScreenshotProtectionChange = {},
                    onLowDataCallsChange = {},
                    onWifiOnlyDownloadsChange = {},
                    onNotificationsMutedChange = {},
                    onVibrationChange = {},
                    onUnblockUser = {},
                    onClearCache = {},
                    onSubmitReport = { _, _, _, _ -> },
                    onSignOut = {},
                    onDeleteAccount = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Atanu").assertIsDisplayed()
        composeTestRule.onNodeWithText("@atanu_dev").assertIsDisplayed()
        composeTestRule.onNodeWithTag("theme_chip_AMOLED").performClick()
        composeTestRule.waitForIdle()

        assertEquals(ThemeMode.AMOLED, selectedTheme)
    }

    @Test
    fun `realtime message list renders loading, error, empty, and live Firestore messages`() {
        val stateHolder = mutableStateOf<UiState<List<Message>>>(UiState.Loading)
        val filteredHolder = mutableStateOf<List<Message>>(emptyList())

        composeTestRule.setContent {
            ConnectSphereTheme {
                RealtimeMessageList(
                    messagesState = stateHolder.value,
                    filteredMessages = filteredHolder.value
                ) { _, msg ->
                    Text(text = "${msg.senderName}: ${msg.body}")
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("realtime_messages_loading").assertIsDisplayed()

        stateHolder.value = UiState.Error("Firestore offline")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Firestore offline").assertIsDisplayed()

        stateHolder.value = UiState.Success(emptyList())
        filteredHolder.value = emptyList()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("End-to-End Encrypted").assertIsDisplayed()

        val liveMessages = listOf(
            Message(id = "rt1", senderName = "Aarav", body = "Hello from Firestore!"),
            Message(id = "rt2", senderName = "Riya", body = "Synced in real time")
        )
        stateHolder.value = UiState.Success(liveMessages)
        filteredHolder.value = liveMessages
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("realtime_messages_lazy_column").assertIsDisplayed()
        composeTestRule.onNodeWithText("Aarav: Hello from Firestore!").assertIsDisplayed()
        composeTestRule.onNodeWithText("Riya: Synced in real time").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w1024dp-h768dp")
    fun `auth screen adapts to desktop wide window and renders Google Sign-In button`() {
        composeTestRule.setContent {
            ConnectSphereTheme {
                AuthScreen(
                    onAuthSuccess = {},
                    autoSignInEnabled = false
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("auth_wide_window_layout").assertIsDisplayed()
        composeTestRule.onNodeWithTag("google_sign_in_button")
            .assertIsDisplayed()
            .assertIsEnabled()
        composeTestRule.onNodeWithText("Sign in to Adda").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w1024dp-h768dp")
    fun `desktop conversation placeholder displays branding and triggers new chat action`() {
        var startedNewChat = false
        composeTestRule.setContent {
            ConnectSphereTheme {
                DesktopConversationPlaceholder(onStartNewChat = { startedNewChat = true })
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("desktop_empty_detail_pane").assertIsDisplayed()
        composeTestRule.onNodeWithText("Adda Desktop Window").assertIsDisplayed()
        composeTestRule.onNodeWithTag("desktop_start_chat_button").performClick()
        assertTrue(startedNewChat)
    }

    @Test
    fun `user profile screen displays Firestore display name, avatar, and join date`() {
        val cal = Calendar.getInstance(TimeZone.getDefault()).apply {
            set(2025, Calendar.MARCH, 15, 10, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val joinedTimestamp = Timestamp(cal.time)
        val profileState = mutableStateOf<UiState<UserProfile?>>(UiState.Loading)

        composeTestRule.setContent {
            ConnectSphereTheme {
                UserProfileScreen(
                    userProfileState = profileState.value,
                    onBack = {},
                    onUpdateProfile = { _, _, _, _, _, _ -> }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("profile_loading").assertIsDisplayed()

        profileState.value = UiState.Success(
            UserProfile(
                id = "u_priya",
                userId = "u_priya",
                username = "priya_sen",
                displayName = "Priya Sen",
                bio = "Product designer & tea enthusiast",
                email = "priya@example.com",
                onlineStatus = "online",
                safetyFingerprint = "12345 67890 11223 44556",
                createdAt = joinedTimestamp
            )
        )
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("profile_avatar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("profile_display_name").assertIsDisplayed()
        composeTestRule.onNodeWithText("Priya Sen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("profile_username").assertIsDisplayed()
        composeTestRule.onNodeWithTag("profile_join_date").assertIsDisplayed()
        composeTestRule.onNodeWithText("Joined Mar 15, 2025").assertIsDisplayed()
    }

    @Test
    fun `conversation screen filters real-time messages by keyword and clears search`() {
        val conv = Conversation(
            id = "dm_search",
            title = "Team Adda",
            kind = "group",
            memberUids = listOf("u1", "u2"),
            encrypted = false
        )
        val messages = listOf(
            Message(id = "s1", conversationId = conv.id, senderId = "u2", senderName = "Riya", body = "Deploy the Kotlin release today", encrypted = false),
            Message(id = "s2", conversationId = conv.id, senderId = "u1", senderName = "Me", body = "Let's grab chai at 4pm", encrypted = false),
            Message(id = "s3", conversationId = conv.id, senderId = "u2", senderName = "Riya", body = "Firestore indexes are live now", encrypted = false)
        )

        composeTestRule.setContent {
            ConnectSphereTheme {
                ConversationScreen(
                    conversation = conv,
                    currentUserId = "u1",
                    messagesState = UiState.Success(messages),
                    preferences = UserPreferences(),
                    aiTaskState = AiTaskState.Idle,
                    smartReplies = emptyList(),
                    safetyNumber = "11111 22222",
                    decryptMessage = { it.body },
                    onBack = {},
                    onSendMessage = { _, _, _, _, _, _, _, _, _, _ -> },
                    onEditMessage = { _, _ -> },
                    onDeleteForEveryone = {},
                    onToggleReaction = { _, _ -> },
                    onToggleStar = {},
                    onVotePoll = { _, _ -> },
                    onOpenViewOnce = {},
                    onPinMessage = {},
                    onSaveDraft = {},
                    onStartVoiceCall = {},
                    onStartVideoCall = {},
                    onUpdateDisappearing = {},
                    onRequestSmartReplies = {},
                    onRewriteDraft = { _, _ -> },
                    onTranslateText = { _, _ -> },
                    onSummarizeChat = {},
                    onAnalyzeSafety = {},
                    onDismissAiTask = {},
                    onEnableAiConsent = {},
                    onSubmitReport = { _, _, _, _ -> }
                )
            }
        }
        composeTestRule.waitForIdle()

        // Open search bar from TopAppBar
        composeTestRule.onNodeWithTag("chat_search_button").performClick()
        composeTestRule.waitForIdle()

        // Filter by keyword "chai"
        composeTestRule.onNodeWithTag("chat_search_input").performTextInput("chai")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("chat_search_match_count").assertIsDisplayed()
        composeTestRule.onNodeWithText("1 of 3 messages matched").assertIsDisplayed()
        composeTestRule.onNodeWithText("Let's grab chai at 4pm").assertIsDisplayed()
        composeTestRule.onNodeWithText("Deploy the Kotlin release today").assertDoesNotExist()

        // Non-matching keyword shows empty state
        composeTestRule.onNodeWithTag("chat_search_input").performTextClearance()
        composeTestRule.onNodeWithTag("chat_search_input").performTextInput("nonexistent_xyz")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("No messages matched \"nonexistent_xyz\" in this conversation.").assertIsDisplayed()

        // Clear search restores all messages
        composeTestRule.onNodeWithTag("chat_search_clear_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Deploy the Kotlin release today").assertIsDisplayed()
        composeTestRule.onNodeWithText("Firestore indexes are live now").assertIsDisplayed()
    }

    @Test
    fun `chats tab updates user availability status and displays contact statuses from Firestore`() {
        val currentStatus = mutableStateOf("online")
        val directory = listOf(
            DirectoryEntry(
                id = "u2",
                userId = "u2",
                username = "ananya_k",
                displayName = "Ananya Kar",
                onlineStatus = "busy"
            ),
            DirectoryEntry(
                id = "u3",
                userId = "u3",
                username = "rohan_d",
                displayName = "Rohan Das",
                onlineStatus = "away"
            )
        )
        val conversations = listOf(
            Conversation(
                id = "dm_u1_u2",
                title = "Ananya Kar",
                kind = "direct",
                peerUserId = "u2",
                memberUids = listOf("u1", "u2"),
                lastMessagePreview = "Catch up soon"
            )
        )

        composeTestRule.setContent {
            ConnectSphereTheme {
                ChatsTabScreen(
                    currentUserId = "u1",
                    conversationsState = UiState.Success(conversations),
                    directoryState = UiState.Success(directory),
                    blockedUsers = emptyList(),
                    preferences = UserPreferences(),
                    showNewChatSheet = true,
                    onDismissNewChatSheet = {},
                    onOpenNewChatSheet = {},
                    onSelectConversation = {},
                    onStartDirectChat = {},
                    onCreateGroupChat = { _, _, _, _, _ -> },
                    onUpdateConvPrefs = { _, _, _, _, _, _, _ -> },
                    currentUserStatus = currentStatus.value,
                    onUpdateUserStatus = { currentStatus.value = it }
                )
            }
        }
        composeTestRule.waitForIdle()

        // Contact list sheet displays Firestore availability status badges for other users
        composeTestRule.onNodeWithTag("contact_status_u2", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("contact_status_u3", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("@ananya_k", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("@rohan_d", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `chats tab status selector updates user availability to busy and away`() {
        val updatedStatuses = mutableListOf<String>()
        val statusState = mutableStateOf("online")

        composeTestRule.setContent {
            ConnectSphereTheme {
                ChatsTabScreen(
                    currentUserId = "u1",
                    conversationsState = UiState.Success(
                        listOf(
                            Conversation(
                                id = "dm_u1_u2",
                                title = "Ananya Kar",
                                kind = "direct",
                                peerUserId = "u2",
                                memberUids = listOf("u1", "u2"),
                                lastMessagePreview = "In a meeting"
                            )
                        )
                    ),
                    directoryState = UiState.Success(
                        listOf(
                            DirectoryEntry(
                                id = "u2",
                                userId = "u2",
                                username = "ananya_k",
                                displayName = "Ananya Kar",
                                onlineStatus = "busy"
                            )
                        )
                    ),
                    blockedUsers = emptyList(),
                    preferences = UserPreferences(),
                    showNewChatSheet = false,
                    onDismissNewChatSheet = {},
                    onOpenNewChatSheet = {},
                    onSelectConversation = {},
                    onStartDirectChat = {},
                    onCreateGroupChat = { _, _, _, _, _ -> },
                    onUpdateConvPrefs = { _, _, _, _, _, _, _ -> },
                    currentUserStatus = statusState.value,
                    onUpdateUserStatus = { next ->
                        statusState.value = next
                        updatedStatuses.add(next)
                    }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("chat_row_status_dm_u1_u2", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("status_chip_busy").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("status_chip_away").performClick()
        composeTestRule.waitForIdle()

        assertEquals(listOf("busy", "away"), updatedStatuses)
        assertEquals("away", statusState.value)
    }

    @Test
    fun `conversation screen renders Coil media image message, lightbox, camera shortcut, and live peer status`() {
        val conv = Conversation(
            id = "dm_media",
            title = "Ananya Kar",
            kind = "direct",
            peerUserId = "u2",
            memberUids = listOf("u1", "u2"),
            encrypted = true
        )
        // Valid 1x1 PNG Base64 data URI synced via Firestore
        val sampleDataUri = "data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNk+M9QDwADhgGAWjR9awAAAABJRU5ErkJggg=="
        val messages = listOf(
            Message(
                id = "img1",
                conversationId = conv.id,
                memberUids = conv.memberUids,
                senderId = "u2",
                senderName = "Ananya Kar",
                body = "Sunset view from rooftop",
                messageType = "image",
                attachmentUri = sampleDataUri,
                attachmentLabel = "Photo",
                encrypted = false
            )
        )

        composeTestRule.setContent {
            ConnectSphereTheme {
                ConversationScreen(
                    conversation = conv,
                    currentUserId = "u1",
                    messagesState = UiState.Success(messages),
                    preferences = UserPreferences(),
                    aiTaskState = AiTaskState.Idle,
                    smartReplies = emptyList(),
                    safetyNumber = "12345 67890",
                    decryptMessage = { it.body },
                    onBack = {},
                    onSendMessage = { _, _, _, _, _, _, _, _, _, _ -> },
                    onEditMessage = { _, _ -> },
                    onDeleteForEveryone = {},
                    onToggleReaction = { _, _ -> },
                    onToggleStar = {},
                    onVotePoll = { _, _ -> },
                    onOpenViewOnce = {},
                    onPinMessage = {},
                    onSaveDraft = {},
                    onStartVoiceCall = {},
                    onStartVideoCall = {},
                    onUpdateDisappearing = {},
                    onRequestSmartReplies = {},
                    onRewriteDraft = { _, _ -> },
                    onTranslateText = { _, _ -> },
                    onSummarizeChat = {},
                    onAnalyzeSafety = {},
                    onDismissAiTask = {},
                    onEnableAiConsent = {},
                    onSubmitReport = { _, _, _, _ -> },
                    peerAvailabilityStatus = "busy"
                )
            }
        }
        composeTestRule.waitForIdle()

        // Peer availability status shown in chat header
        composeTestRule.onNodeWithTag("chat_peer_status_text", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Busy • E2E Verified", useUnmergedTree = true).assertIsDisplayed()

        // Composer camera button is visible
        composeTestRule.onNodeWithTag("chat_camera_button").assertIsDisplayed()

        // Coil image message + caption rendered and opens lightbox on click
        composeTestRule.onNodeWithTag("message_image_img1", useUnmergedTree = true).assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("image_lightbox_dialog").assertIsDisplayed()
    }

    @Test
    fun `conversation screen triggers Firestore read receipts on open and displays Seen vs Sent status`() {
        val conv = Conversation(
            id = "dm_receipts",
            title = "Maya Lin",
            kind = "direct",
            peerUserId = "u2",
            memberUids = listOf("u1", "u2"),
            encrypted = false
        )
        val messages = listOf(
            Message(
                id = "m_incoming",
                conversationId = conv.id,
                memberUids = conv.memberUids,
                senderId = "u2",
                senderName = "Maya Lin",
                body = "Did you check the latest build?",
                readByUids = listOf("u2"),
                encrypted = false
            ),
            Message(
                id = "m_seen",
                conversationId = conv.id,
                memberUids = conv.memberUids,
                senderId = "u1",
                senderName = "Me",
                body = "Yes, everything looks clean!",
                readByUids = listOf("u1", "u2"),
                encrypted = false
            ),
            Message(
                id = "m_sent",
                conversationId = conv.id,
                memberUids = conv.memberUids,
                senderId = "u1",
                senderName = "Me",
                body = "Pushing the release notes next.",
                readByUids = listOf("u1"),
                encrypted = false
            )
        )

        var markedReadCount = 0

        composeTestRule.setContent {
            ConnectSphereTheme {
                ConversationScreen(
                    conversation = conv,
                    currentUserId = "u1",
                    messagesState = UiState.Success(messages),
                    preferences = UserPreferences(),
                    aiTaskState = AiTaskState.Idle,
                    smartReplies = emptyList(),
                    safetyNumber = "12345 67890",
                    decryptMessage = { it.body },
                    onBack = {},
                    onSendMessage = { _, _, _, _, _, _, _, _, _, _ -> },
                    onEditMessage = { _, _ -> },
                    onDeleteForEveryone = {},
                    onToggleReaction = { _, _ -> },
                    onToggleStar = {},
                    onVotePoll = { _, _ -> },
                    onOpenViewOnce = {},
                    onPinMessage = {},
                    onSaveDraft = {},
                    onStartVoiceCall = {},
                    onStartVideoCall = {},
                    onUpdateDisappearing = {},
                    onRequestSmartReplies = {},
                    onRewriteDraft = { _, _ -> },
                    onTranslateText = { _, _ -> },
                    onSummarizeChat = {},
                    onAnalyzeSafety = {},
                    onDismissAiTask = {},
                    onEnableAiConsent = {},
                    onSubmitReport = { _, _, _, _ -> },
                    onMarkMessagesRead = { list -> markedReadCount = list.size }
                )
            }
        }
        composeTestRule.waitForIdle()

        // Opening the chat immediately triggers Firestore read receipt sync
        assertEquals(3, markedReadCount)

        // Seen outgoing message shows "Seen"; unread outgoing message shows "Sent"
        composeTestRule.onNodeWithTag("message_receipt_m_seen", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Seen", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("message_receipt_m_sent", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Sent", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `conversation screen displays real-time typing indicator and broadcasts local typing state`() {
        val conv = Conversation(
            id = "dm_typing",
            title = "Ananya Kar",
            kind = "direct",
            peerUserId = "u2",
            memberUids = listOf("u1", "u2"),
            encrypted = false
        )
        val remoteTyping = listOf(
            TypingIndicator(
                id = "u2",
                conversationId = conv.id,
                userId = "u2",
                displayName = "Ananya Kar",
                memberUids = conv.memberUids,
                typing = true
            )
        )
        val typingEvents = mutableListOf<Boolean>()

        composeTestRule.setContent {
            ConnectSphereTheme {
                ConversationScreen(
                    conversation = conv,
                    currentUserId = "u1",
                    messagesState = UiState.Success(emptyList()),
                    preferences = UserPreferences(),
                    aiTaskState = AiTaskState.Idle,
                    smartReplies = emptyList(),
                    safetyNumber = "12345 67890",
                    decryptMessage = { it.body },
                    onBack = {},
                    onSendMessage = { _, _, _, _, _, _, _, _, _, _ -> },
                    onEditMessage = { _, _ -> },
                    onDeleteForEveryone = {},
                    onToggleReaction = { _, _ -> },
                    onToggleStar = {},
                    onVotePoll = { _, _ -> },
                    onOpenViewOnce = {},
                    onPinMessage = {},
                    onSaveDraft = {},
                    onStartVoiceCall = {},
                    onStartVideoCall = {},
                    onUpdateDisappearing = {},
                    onRequestSmartReplies = {},
                    onRewriteDraft = { _, _ -> },
                    onTranslateText = { _, _ -> },
                    onSummarizeChat = {},
                    onAnalyzeSafety = {},
                    onDismissAiTask = {},
                    onEnableAiConsent = {},
                    onSubmitReport = { _, _, _, _ -> },
                    typingUsers = remoteTyping,
                    onTypingChanged = { typingEvents.add(it) }
                )
            }
        }
        composeTestRule.waitForIdle()

        // Remote typing status renders in both chat header and animated in-chat typing bubble
        composeTestRule.onNodeWithTag("chat_typing_header_text", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("typing_indicator_bubble", useUnmergedTree = true).assertIsDisplayed()

        // Typing into composer broadcasts typing=true; sending clears it to typing=false
        composeTestRule.onNodeWithTag("chat_message_input").performTextInput("On my way!")
        composeTestRule.waitForIdle()
        assertTrue(typingEvents.contains(true))

        composeTestRule.onNodeWithTag("chat_send_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(false, typingEvents.lastOrNull())
    }

    @Test
    fun `voice message encodes audio for Firestore, decodes back to cache, and renders waveform bubble`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val sampleAudioBytes = byteArrayOf(0x00, 0x00, 0x00, 0x18, 0x66, 0x74, 0x79, 0x70, 0x4D, 0x34, 0x41, 0x20)
        val tempFile = File(context.cacheDir, "test_voice_clip.m4a").apply {
            writeBytes(sampleAudioBytes)
        }

        val dataUri = runBlocking { VoiceRecorderPlayer.encodeAudioFileToDataUri(tempFile.absolutePath) }
        assertTrue(dataUri != null && dataUri.startsWith(VoiceRecorderPlayer.AUDIO_DATA_URI_PREFIX))

        val decodedFile = VoiceRecorderPlayer.decodeDataUriToCacheFile(context, dataUri!!)
        assertTrue(decodedFile != null && decodedFile.exists())
        assertTrue(decodedFile!!.readBytes().contentEquals(sampleAudioBytes))

        val encodedWave = VoiceRecorderPlayer.encodeWaveform(listOf(0.15f, 0.55f, 0.92f, 0.40f, 0.78f))
        val decodedWave = VoiceRecorderPlayer.decodeWaveform(encodedWave)
        assertEquals(VoiceRecorderPlayer.DEFAULT_WAVEFORM_BINS, decodedWave.size)
        assertTrue(decodedWave.max() >= 0.85f)

        val conv = Conversation(
            id = "dm_voice",
            title = "Maya Lin",
            kind = "direct",
            peerUserId = "u2",
            memberUids = listOf("u1", "u2"),
            encrypted = false
        )
        val voiceMsg = Message(
            id = "v1",
            conversationId = conv.id,
            memberUids = conv.memberUids,
            senderId = "u2",
            senderName = "Maya Lin",
            body = "Voice message (6s)",
            messageType = "voice",
            attachmentLabel = "Voice Note",
            attachmentUri = dataUri,
            voiceDurationSec = 6L,
            voiceWaveform = encodedWave,
            encrypted = false
        )

        composeTestRule.setContent {
            ConnectSphereTheme {
                ConversationScreen(
                    conversation = conv,
                    currentUserId = "u1",
                    messagesState = UiState.Success(listOf(voiceMsg)),
                    preferences = UserPreferences(),
                    aiTaskState = AiTaskState.Idle,
                    smartReplies = emptyList(),
                    safetyNumber = "12345 67890",
                    decryptMessage = { it.body },
                    onBack = {},
                    onSendMessage = { _, _, _, _, _, _, _, _, _, _ -> },
                    onEditMessage = { _, _ -> },
                    onDeleteForEveryone = {},
                    onToggleReaction = { _, _ -> },
                    onToggleStar = {},
                    onVotePoll = { _, _ -> },
                    onOpenViewOnce = {},
                    onPinMessage = {},
                    onSaveDraft = {},
                    onStartVoiceCall = {},
                    onStartVideoCall = {},
                    onUpdateDisappearing = {},
                    onRequestSmartReplies = {},
                    onRewriteDraft = { _, _ -> },
                    onTranslateText = { _, _ -> },
                    onSummarizeChat = {},
                    onAnalyzeSafety = {},
                    onDismissAiTask = {},
                    onEnableAiConsent = {},
                    onSubmitReport = { _, _, _, _ -> }
                )
            }
        }
        composeTestRule.waitForIdle()

        // Voice record button in composer + waveform & play button in rendered voice bubble
        composeTestRule.onNodeWithTag("chat_voice_record_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("voice_play_button_v1", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("voice_waveform_v1", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("00:06", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Voice note • Synced", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `long pressing message opens emoji reaction picker, stores reaction, and displays pill under bubble`() {
        val conv = Conversation(
            id = "dm_reactions",
            title = "Maya Lin",
            kind = "direct",
            peerUserId = "u2",
            memberUids = listOf("u1", "u2"),
            encrypted = false
        )
        val messagesState = mutableStateOf(
            listOf(
                Message(
                    id = "m_react",
                    conversationId = conv.id,
                    memberUids = conv.memberUids,
                    senderId = "u2",
                    senderName = "Maya Lin",
                    body = "Chai break in 10 minutes?",
                    reactions = emptyList(),
                    encrypted = false
                )
            )
        )
        val recordedCallbacks = mutableListOf<Pair<String, String>>()

        composeTestRule.setContent {
            ConnectSphereTheme {
                ConversationScreen(
                    conversation = conv,
                    currentUserId = "u1",
                    messagesState = UiState.Success(messagesState.value),
                    preferences = UserPreferences(),
                    aiTaskState = AiTaskState.Idle,
                    smartReplies = emptyList(),
                    safetyNumber = "12345 67890",
                    decryptMessage = { it.body },
                    onBack = {},
                    onSendMessage = { _, _, _, _, _, _, _, _, _, _ -> },
                    onEditMessage = { _, _ -> },
                    onDeleteForEveryone = {},
                    onToggleReaction = { msg, emoji ->
                        recordedCallbacks.add(msg.id to emoji)
                        val token = "u1:$emoji"
                        val nextReactions = if (token in msg.reactions) {
                            msg.reactions - token
                        } else {
                            msg.reactions.filterNot { it.startsWith("u1:") } + token
                        }
                        messagesState.value = messagesState.value.map {
                            if (it.id == msg.id) it.copy(reactions = nextReactions) else it
                        }
                    },
                    onToggleStar = {},
                    onVotePoll = { _, _ -> },
                    onOpenViewOnce = {},
                    onPinMessage = {},
                    onSaveDraft = {},
                    onStartVoiceCall = {},
                    onStartVideoCall = {},
                    onUpdateDisappearing = {},
                    onRequestSmartReplies = {},
                    onRewriteDraft = { _, _ -> },
                    onTranslateText = { _, _ -> },
                    onSummarizeChat = {},
                    onAnalyzeSafety = {},
                    onDismissAiTask = {},
                    onEnableAiConsent = {},
                    onSubmitReport = { _, _, _, _ -> }
                )
            }
        }
        composeTestRule.waitForIdle()

        // Long-press the message bubble to open the emoji reaction sheet
        composeTestRule.onNodeWithTag("message_bubble_m_react").performTouchInput { longClick() }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("reaction_picker_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("reaction_option_❤️").performClick()
        composeTestRule.waitForIdle()

        // Reaction callback fired and emoji pill is displayed directly under the message bubble
        assertEquals(listOf("m_react" to "❤️"), recordedCallbacks)
        composeTestRule.onNodeWithTag("message_reactions_m_react").assertIsDisplayed()
        composeTestRule.onNodeWithTag("message_reaction_m_react_❤️").assertIsDisplayed()

        // Tapping the reaction pill under the bubble toggles it off
        composeTestRule.onNodeWithTag("message_reaction_m_react_❤️").performClick()
        composeTestRule.waitForIdle()
        assertEquals(2, recordedCallbacks.size)
        composeTestRule.onNodeWithTag("message_reactions_m_react").assertDoesNotExist()
    }
}





