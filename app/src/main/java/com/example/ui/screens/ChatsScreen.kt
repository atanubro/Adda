package com.example.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.CryptoManager
import com.example.core.UserPreferences
import com.example.data.model.BlockedUser
import com.example.data.model.Conversation
import com.example.data.model.DirectoryEntry
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.SkeletonListPlaceholder
import com.example.ui.components.SphereAvatar
import com.example.ui.components.UserStatusBadge
import com.example.ui.components.UserStatusSelectorRow
import com.example.ui.components.formatTimestampShort
import com.example.viewmodel.UiState

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ChatsTabScreen(
    currentUserId: String,
    conversationsState: UiState<List<Conversation>>,
    directoryState: UiState<List<DirectoryEntry>>,
    blockedUsers: List<BlockedUser>,
    preferences: UserPreferences,
    showNewChatSheet: Boolean,
    onDismissNewChatSheet: () -> Unit,
    onOpenNewChatSheet: () -> Unit,
    onSelectConversation: (Conversation) -> Unit,
    onStartDirectChat: (DirectoryEntry) -> Unit,
    onCreateGroupChat: (String, List<String>, String, Long, Long) -> Unit,
    onUpdateConvPrefs: (String, Boolean?, Boolean?, Boolean?, Boolean?, String?, Long?) -> Unit,
    currentUserStatus: String = "online",
    onUpdateUserStatus: (String) -> Unit = {}
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedFolder by remember { mutableStateOf("all") }
    var lockedPromptConv by remember { mutableStateOf<Conversation?>(null) }
    var unlockPinInput by remember { mutableStateOf("") }
    var unlockError by remember { mutableStateOf<String?>(null) }

    val blockedIds = remember(blockedUsers) { blockedUsers.map { it.blockedUserId }.toSet() }
    val directoryStatusMap = remember(directoryState) {
        ((directoryState as? UiState.Success)?.data ?: emptyList()).associate { it.userId to it.onlineStatus }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Search bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search chats, groups, or encrypted notes...") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search") },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Filled.Close, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .testTag("chats_search_input")
        )

        // User availability status bar (synced in real time with Firestore)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Status:",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.width(8.dp))
            UserStatusSelectorRow(
                currentStatus = currentUserStatus,
                onStatusSelected = onUpdateUserStatus,
                modifier = Modifier
                    .weight(1f)
                    .testTag("chats_status_selector")
            )
        }

        // Chat folder filter chips
        val folders = listOf(
            "all" to "All",
            "personal" to "Personal",
            "work" to "Work",
            "groups" to "Groups",
            "archived" to "Archived"
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            folders.forEach { (key, label) ->
                FilterChip(
                    selected = selectedFolder == key,
                    onClick = { selectedFolder = key },
                    label = { Text(label) },
                    modifier = Modifier.testTag("folder_chip_$key")
                )
            }
        }

        when (conversationsState) {
            is UiState.Loading -> SkeletonListPlaceholder(itemCount = 6)
            is UiState.Error -> ErrorStateCard(message = conversationsState.message)
            is UiState.Success -> {
                val filtered = conversationsState.data.filter { conv ->
                    val notBlocked = conv.peerUserId.isBlank() || conv.peerUserId !in blockedIds
                    val matchesFolder = when (selectedFolder) {
                        "archived" -> conv.archived
                        "all" -> !conv.archived
                        "groups" -> !conv.archived && (conv.kind == "group" || conv.folder == "groups")
                        else -> !conv.archived && conv.folder == selectedFolder
                    }
                    val matchesQuery = searchQuery.isBlank() ||
                        conv.title.contains(searchQuery, ignoreCase = true) ||
                        conv.lastMessagePreview.contains(searchQuery, ignoreCase = true)
                    notBlocked && matchesFolder && matchesQuery
                }

                if (filtered.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Filled.ChatBubbleOutline,
                        title = if (selectedFolder == "archived") "No archived chats" else "Start an encrypted conversation",
                        subtitle = "Discover members by username or create a private group with end-to-end encryption.",
                        actionLabel = "New Conversation",
                        onAction = onOpenNewChatSheet
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 96.dp, top = 4.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filtered, key = { it.id }) { conv ->
                            val draft = preferences.drafts[conv.id]
                            val peerStatus = if (conv.kind == "direct") directoryStatusMap[conv.peerUserId] else null
                            ConversationRow(
                                conversation = conv,
                                draftText = draft,
                                peerAvailabilityStatus = peerStatus,
                                onClick = {
                                    if (conv.locked && preferences.appLockPinHash.isNotBlank()) {
                                        lockedPromptConv = conv
                                        unlockPinInput = ""
                                        unlockError = null
                                    } else {
                                        onSelectConversation(conv)
                                    }
                                },
                                onTogglePin = { onUpdateConvPrefs(conv.id, null, !conv.pinned, null, null, null, null) },
                                onToggleMute = { onUpdateConvPrefs(conv.id, null, null, !conv.muted, null, null, null) },
                                onToggleArchive = { onUpdateConvPrefs(conv.id, !conv.archived, null, null, null, null, null) },
                                onToggleLock = { onUpdateConvPrefs(conv.id, null, null, null, !conv.locked, null, null) },
                                onSetFolder = { folder -> onUpdateConvPrefs(conv.id, null, null, null, null, folder, null) }
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 78.dp, end = 16.dp),
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                            )
                        }
                    }
                }
            }
        }
    }

    // Chat Lock PIN dialog
    if (lockedPromptConv != null) {
        AlertDialog(
            onDismissRequest = { lockedPromptConv = null },
            icon = { Icon(Icons.Filled.Lock, contentDescription = null) },
            title = { Text("Locked Conversation") },
            text = {
                Column {
                    Text("Enter your security PIN to open ${lockedPromptConv?.title}.")
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = unlockPinInput,
                        onValueChange = {
                            if (it.length <= 6 && it.all(Char::isDigit)) {
                                unlockPinInput = it
                                unlockError = null
                            }
                        },
                        label = { Text("PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        isError = unlockError != null,
                        supportingText = unlockError?.let { msg -> { Text(msg) } }
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (CryptoManager.hashPin(unlockPinInput) == preferences.appLockPinHash) {
                        val target = lockedPromptConv!!
                        lockedPromptConv = null
                        onSelectConversation(target)
                    } else {
                        unlockError = "Incorrect PIN"
                    }
                }) { Text("Unlock") }
            },
            dismissButton = {
                TextButton(onClick = { lockedPromptConv = null }) { Text("Cancel") }
            }
        )
    }

    // New Direct Chat / Encrypted Group Sheet
    if (showNewChatSheet) {
        NewConversationSheet(
            currentUserId = currentUserId,
            directoryState = directoryState,
            blockedIds = blockedIds,
            onDismiss = onDismissNewChatSheet,
            onStartDirect = { peer ->
                onDismissNewChatSheet()
                onStartDirectChat(peer)
            },
            onCreateGroup = { title, memberUids, folder, disappearSec, slowSec ->
                onDismissNewChatSheet()
                onCreateGroupChat(title, memberUids, folder, disappearSec, slowSec)
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ConversationRow(
    conversation: Conversation,
    draftText: String?,
    peerAvailabilityStatus: String?,
    onClick: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleArchive: () -> Unit,
    onToggleLock: () -> Unit,
    onSetFolder: (String) -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = { showMenu = true }
                )
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .testTag("conversation_card_${conversation.id}"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (conversation.kind == "saved_notes") {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Bookmark,
                        contentDescription = "Saved Messages",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            } else {
                SphereAvatar(
                    name = conversation.title,
                    size = 50.dp,
                    availabilityStatus = peerAvailabilityStatus,
                    accentSeed = conversation.id
                )
            }

            Spacer(Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = conversation.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (!peerAvailabilityStatus.isNullOrBlank()) {
                        Spacer(Modifier.width(6.dp))
                        UserStatusBadge(
                            status = peerAvailabilityStatus,
                            modifier = Modifier.testTag("chat_row_status_${conversation.id}")
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    if (conversation.encrypted) {
                        Icon(
                            imageVector = Icons.Filled.Shield,
                            contentDescription = "End-to-end encrypted",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                    }
                    Text(
                        text = formatTimestampShort(conversation.updatedAt ?: conversation.createdAt),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!draftText.isNullOrBlank()) {
                        Text(
                            text = "Draft: ",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.tertiary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        text = when {
                            conversation.locked -> "Locked conversation — PIN required"
                            !draftText.isNullOrBlank() -> draftText
                            else -> conversation.lastMessagePreview
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (conversation.disappearingSeconds > 0) {
                            Icon(
                                imageVector = Icons.Filled.Timer,
                                contentDescription = "Disappearing messages active",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        if (conversation.locked) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = "Locked",
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        if (conversation.muted) {
                            Icon(
                                imageVector = Icons.Filled.NotificationsOff,
                                contentDescription = "Muted",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        if (conversation.pinned) {
                            Icon(
                                imageVector = Icons.Filled.PushPin,
                                contentDescription = "Pinned",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
        }

        DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
            DropdownMenuItem(
                text = { Text(if (conversation.pinned) "Unpin chat" else "Pin chat") },
                leadingIcon = { Icon(Icons.Filled.PushPin, contentDescription = null) },
                onClick = { showMenu = false; onTogglePin() }
            )
            DropdownMenuItem(
                text = { Text(if (conversation.muted) "Unmute notifications" else "Mute notifications") },
                leadingIcon = { Icon(Icons.Filled.NotificationsOff, contentDescription = null) },
                onClick = { showMenu = false; onToggleMute() }
            )
            DropdownMenuItem(
                text = { Text(if (conversation.locked) "Unlock chat" else "Lock chat") },
                leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                onClick = { showMenu = false; onToggleLock() }
            )
            DropdownMenuItem(
                text = { Text(if (conversation.archived) "Unarchive" else "Archive chat") },
                leadingIcon = { Icon(Icons.Filled.Archive, contentDescription = null) },
                onClick = { showMenu = false; onToggleArchive() }
            )
            DropdownMenuItem(
                text = { Text("Move to Work folder") },
                onClick = { showMenu = false; onSetFolder("work") }
            )
            DropdownMenuItem(
                text = { Text("Move to Personal folder") },
                onClick = { showMenu = false; onSetFolder("personal") }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun NewConversationSheet(
    currentUserId: String,
    directoryState: UiState<List<DirectoryEntry>>,
    blockedIds: Set<String>,
    onDismiss: () -> Unit,
    onStartDirect: (DirectoryEntry) -> Unit,
    onCreateGroup: (String, List<String>, String, Long, Long) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var search by remember { mutableStateOf("") }
    var groupName by remember { mutableStateOf("") }
    var folder by remember { mutableStateOf("groups") }
    var disappearSec by remember { mutableStateOf(0L) }
    var slowModeSec by remember { mutableStateOf(0L) }
    val selectedMembers = remember { mutableStateListOf<String>() }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Text(
                text = "Start Communicating",
                style = MaterialTheme.typography.titleLarge
            )
            Spacer(Modifier.height(10.dp))
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Direct Chat") },
                    icon = { Icon(Icons.Filled.PersonAdd, contentDescription = null) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("New Group") },
                    icon = { Icon(Icons.Filled.GroupAdd, contentDescription = null) }
                )
            }
            Spacer(Modifier.height(14.dp))

            val members = ((directoryState as? UiState.Success)?.data ?: emptyList())
                .filter { it.userId != currentUserId && it.userId !in blockedIds }
                .filter {
                    search.isBlank() ||
                        it.displayName.contains(search, ignoreCase = true) ||
                        it.username.contains(search, ignoreCase = true)
                }

            if (selectedTab == 0) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    label = { Text("Search by @username or display name") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                if (members.isEmpty()) {
                    Text(
                        text = "No other signed-in members found in directory yet. Invite a friend to sign in, or switch to New Group to start a workspace.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 20.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp)
                    ) {
                        items(members, key = { it.userId }) { entry ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .combinedClickable(onClick = { onStartDirect(entry) })
                                    .padding(vertical = 10.dp, horizontal = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SphereAvatar(
                                    name = entry.displayName,
                                    avatarUrl = entry.avatarUrl,
                                    size = 44.dp,
                                    availabilityStatus = entry.onlineStatus
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(entry.displayName, style = MaterialTheme.typography.titleSmall)
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "@${entry.username}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        UserStatusBadge(
                                            status = entry.onlineStatus,
                                            modifier = Modifier.testTag("contact_status_${entry.userId}")
                                        )
                                    }
                                }
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(
                                        text = "E2E Chat",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                OutlinedTextField(
                    value = groupName,
                    onValueChange = { groupName = it.take(80) },
                    label = { Text("Encrypted Group Name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_group_name_input")
                )
                Spacer(Modifier.height(10.dp))
                Text("Folder & Privacy", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    FilterChip(selected = folder == "groups", onClick = { folder = "groups" }, label = { Text("Groups") })
                    FilterChip(selected = folder == "work", onClick = { folder = "work" }, label = { Text("Work") })
                    FilterChip(selected = folder == "personal", onClick = { folder = "personal" }, label = { Text("Personal") })
                    FilterChip(
                        selected = disappearSec == 86400L,
                        onClick = { disappearSec = if (disappearSec == 86400L) 0L else 86400L },
                        label = { Text("24h Disappearing") }
                    )
                    FilterChip(
                        selected = slowModeSec == 15L,
                        onClick = { slowModeSec = if (slowModeSec == 15L) 0L else 15L },
                        label = { Text("Slow Mode 15s") }
                    )
                }
                if (members.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text("Add Members (${selectedMembers.size} selected)", style = MaterialTheme.typography.labelLarge)
                    LazyColumn(modifier = Modifier.height(140.dp)) {
                        items(members, key = { it.userId }) { entry ->
                            val checked = entry.userId in selectedMembers
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = {
                                        if (it) selectedMembers.add(entry.userId) else selectedMembers.remove(entry.userId)
                                    }
                                )
                                Text(
                                    text = "${entry.displayName} (@${entry.username})",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                UserStatusBadge(status = entry.onlineStatus)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = {
                        onCreateGroup(groupName, selectedMembers.toList(), folder, disappearSec, slowModeSec)
                    },
                    enabled = groupName.isNotBlank(),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("create_group_confirm_button")
                ) {
                    Text("Create Encrypted Group")
                }
            }
            Spacer(Modifier.height(28.dp))
        }
    }
}
