package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.RemoveRedEye
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Channel
import com.example.data.model.ChannelPost
import com.example.data.model.StatusUpdate
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.SkeletonListPlaceholder
import com.example.ui.components.SphereAvatar
import com.example.ui.components.formatTimestampShort
import com.example.viewmodel.UiState

fun statusGradient(style: String): List<Color> = when (style) {
    "coral" -> listOf(Color(0xFFEA580C), Color(0xFF9A3412))
    "cobalt" -> listOf(Color(0xFF2563EB), Color(0xFF1E3A8A))
    "emerald" -> listOf(Color(0xFF059669), Color(0xFF064E3B))
    "obsidian" -> listOf(Color(0xFF1E293B), Color(0xFF020617))
    else -> listOf(Color(0xFF0D7A72), Color(0xFF0B2A3C))
}

@Composable
fun UpdatesTabScreen(
    currentUserId: String,
    statusesState: UiState<List<StatusUpdate>>,
    channelsState: UiState<List<Channel>>,
    onPostStatus: (text: String, style: String) -> Unit,
    onViewOrReactStatus: (StatusUpdate, String?) -> Unit,
    onCreateChannel: (name: String, desc: String) -> Unit,
    onToggleSubscribe: (Channel) -> Unit,
    onOpenChannel: (Channel) -> Unit
) {
    var showNewStatusDialog by remember { mutableStateOf(false) }
    var showNewChannelDialog by remember { mutableStateOf(false) }
    var activeStoryId by remember { mutableStateOf<String?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(bottom = 96.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Section 1: 24-hour Status Stories
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Status & Stories", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Disappear automatically after 24 hours",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = { showNewStatusDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("add_status_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Post")
                    }
                }
            }

            item {
                when (statusesState) {
                    is UiState.Loading -> SkeletonListPlaceholder(itemCount = 2)
                    is UiState.Error -> ErrorStateCard(message = statusesState.message)
                    is UiState.Success -> {
                        if (statusesState.data.isEmpty()) {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                            ) {
                                Text(
                                    text = "No active stories right now. Tap Post to share a 24-hour update!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                statusesState.data.forEach { st ->
                                    val viewed = currentUserId in st.viewerUids
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .width(86.dp)
                                            .clickable {
                                                onViewOrReactStatus(st, null)
                                                activeStoryId = st.id
                                            }
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(72.dp)
                                                .clip(CircleShape)
                                                .border(
                                                    width = 3.dp,
                                                    brush = Brush.linearGradient(
                                                        if (viewed) listOf(Color.Gray, Color.LightGray)
                                                        else listOf(Color(0xFF14B8A6), Color(0xFFF97316))
                                                    ),
                                                    shape = CircleShape
                                                )
                                                .padding(4.dp)
                                                .clip(CircleShape)
                                                .background(Brush.linearGradient(statusGradient(st.backgroundStyle))),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = st.text.take(18),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White,
                                                textAlign = TextAlign.Center,
                                                maxLines = 2,
                                                modifier = Modifier.padding(4.dp)
                                            )
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = st.authorName,
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Section 2: Broadcast Channels (Clearly distinguished from E2E chats)
            item {
                Spacer(Modifier.height(20.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Broadcast Channels", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Public one-way announcements (server-accessible, not E2E encrypted)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = { showNewChannelDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("create_channel_button")
                    ) {
                        Text("Create")
                    }
                }
            }

            when (channelsState) {
                is UiState.Loading -> item { SkeletonListPlaceholder(itemCount = 3) }
                is UiState.Error -> item { ErrorStateCard(message = channelsState.message) }
                is UiState.Success -> {
                    val broadcastChannels = channelsState.data.filter { it.category == "channel" }
                    if (broadcastChannels.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Filled.Campaign,
                                title = "No channels yet",
                                subtitle = "Launch a public broadcast channel for news, product updates, or announcements.",
                                actionLabel = "Create Channel",
                                onAction = { showNewChannelDialog = true }
                            )
                        }
                    } else {
                        items(broadcastChannels, key = { it.id }) { ch ->
                            val subscribed = currentUserId in ch.subscriberUids
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp)
                                    .clickable { onOpenChannel(ch) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    SphereAvatar(name = ch.name, size = 48.dp, accentSeed = ch.id)
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(ch.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Spacer(Modifier.width(6.dp))
                                            Icon(Icons.Filled.Public, contentDescription = "Public channel", modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.secondary)
                                        }
                                        Text(
                                            text = ch.lastAnnouncement,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${ch.subscriberCount} subscriber${if (ch.subscriberCount == 1L) "" else "s"}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { onToggleSubscribe(ch) },
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text(if (subscribed) "Following" else "Follow")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Story Viewer Fullscreen Overlay
        val story = remember(statusesState, activeStoryId) {
            val list = (statusesState as? UiState.Success)?.data ?: emptyList()
            list.firstOrNull { it.id == activeStoryId }
        }
        if (story != null) {
            BackHandler { activeStoryId = null }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(statusGradient(story.backgroundStyle)))
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(24.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SphereAvatar(name = story.authorName, size = 40.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(story.authorName, style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Text(
                            "${formatTimestampShort(story.createdAt)} • ${story.viewerUids.size} views",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }
                    IconButton(onClick = { activeStoryId = null }) {
                        Icon(Icons.Filled.Close, contentDescription = "Close story", tint = Color.White)
                    }
                }

                Text(
                    text = story.text,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 16.dp)
                )

                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    listOf("🔥", "❤️", "👏", "😮", "😂").forEach { emoji ->
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.18f),
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable {
                                    onViewOrReactStatus(story, emoji)
                                    activeStoryId = null
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(emoji, style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                }
            }
        }
    }

    // Create Status Dialog
    if (showNewStatusDialog) {
        var text by remember { mutableStateOf("") }
        var style by remember { mutableStateOf("aurora") }
        AlertDialog(
            onDismissRequest = { showNewStatusDialog = false },
            title = { Text("Post 24-Hour Status") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Brush.linearGradient(statusGradient(style))),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = text.ifBlank { "Your status preview..." },
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it.take(500) },
                        label = { Text("What's on your mind?") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("aurora", "coral", "cobalt", "emerald", "obsidian").forEach { bg ->
                            FilterChip(
                                selected = style == bg,
                                onClick = { style = bg },
                                label = { Text(bg.replaceFirstChar { it.uppercase() }) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onPostStatus(text, style)
                        showNewStatusDialog = false
                    },
                    enabled = text.isNotBlank()
                ) { Text("Publish") }
            },
            dismissButton = {
                TextButton(onClick = { showNewStatusDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Create Channel Dialog
    if (showNewChannelDialog) {
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewChannelDialog = false },
            title = { Text("Create Broadcast Channel") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it.take(80) }, label = { Text("Channel Name") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it.take(300) }, label = { Text("Description") }, maxLines = 3)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateChannel(name, desc)
                        showNewChannelDialog = false
                    },
                    enabled = name.isNotBlank()
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showNewChannelDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChannelDetailScreen(
    channel: Channel,
    currentUserId: String,
    postsState: UiState<List<ChannelPost>>,
    onBack: () -> Unit,
    onPublishPost: (String) -> Unit,
    onReactPost: (ChannelPost, String) -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    embeddedPane: Boolean = false
) {
    if (!embeddedPane) {
        BackHandler { onBack() }
    }
    var draft by remember { mutableStateOf("") }
    val isOwner = channel.ownerId == currentUserId

    Scaffold(
        contentWindowInsets = if (embeddedPane) WindowInsets(0, 0, 0, 0) else ScaffoldDefaults.contentWindowInsets,
        snackbarHost = {
            if (!embeddedPane) {
                SnackbarHost(snackbarHostState)
            }
        },
        topBar = {
            TopAppBar(
                windowInsets = if (embeddedPane) WindowInsets(0, 0, 0, 0) else TopAppBarDefaults.windowInsets,
                navigationIcon = {
                    if (!embeddedPane) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                },
                title = {
                    Column {
                        Text(channel.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Public Broadcast • ${channel.subscriberCount} subscribers",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding()
        ) {
            Box(modifier = Modifier.weight(1f)) {
                when (postsState) {
                    is UiState.Loading -> SkeletonListPlaceholder(itemCount = 4)
                    is UiState.Error -> ErrorStateCard(message = postsState.message)
                    is UiState.Success -> {
                        if (postsState.data.isEmpty()) {
                            EmptyStateCard(
                                icon = Icons.Filled.Campaign,
                                title = "No broadcasts yet",
                                subtitle = if (isOwner) "Publish your first announcement below." else "Channel admins haven't posted yet."
                            )
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(postsState.data, key = { it.id }) { post ->
                                    Card(
                                        shape = RoundedCornerShape(18.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                    ) {
                                        Column(modifier = Modifier.padding(16.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(post.authorName, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                                Text(formatTimestampShort(post.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            Spacer(Modifier.height(8.dp))
                                            Text(post.content, style = MaterialTheme.typography.bodyLarge)
                                            Spacer(Modifier.height(10.dp))
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    listOf("👍", "❤️", "🔥").forEach { emoji ->
                                                        val count = post.reactions.count { it.endsWith(":$emoji") }
                                                        Surface(
                                                            shape = RoundedCornerShape(12.dp),
                                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                                            modifier = Modifier.clickable { onReactPost(post, emoji) }
                                                        ) {
                                                            Text(
                                                                text = if (count > 0) "$emoji $count" else emoji,
                                                                style = MaterialTheme.typography.labelMedium,
                                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(Icons.Filled.RemoveRedEye, null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("${post.viewsCount}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (isOwner) {
                Surface(tonalElevation = 4.dp, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = draft,
                            onValueChange = { draft = it.take(2000) },
                            placeholder = { Text("Write channel announcement...") },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        IconButton(
                            onClick = {
                                if (draft.isNotBlank()) {
                                    onPublishPost(draft)
                                    draft = ""
                                }
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Publish", tint = MaterialTheme.colorScheme.onPrimary)
                        }
                    }
                }
            }
        }
    }
}
