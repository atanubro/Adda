package com.example

import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.example.auth.AuthScreen
import com.example.core.CryptoManager
import com.example.core.ThemeMode
import com.example.core.UserPreferences
import com.example.data.model.Conversation
import com.example.data.model.Message
import com.example.data.model.UserProfile
import com.example.ui.components.PinLockGateScreen
import com.example.ui.components.RealtimeMessageList
import com.example.ui.screens.ChatsTabScreen
import com.example.ui.screens.ConversationScreen
import com.example.ui.screens.SettingsTabScreen
import com.example.ui.theme.ConnectSphereTheme
import com.example.viewmodel.AiTaskState
import com.example.viewmodel.UiState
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
}

