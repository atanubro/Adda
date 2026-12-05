package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Channel
import com.example.data.model.Conversation
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.SkeletonListPlaceholder
import com.example.ui.components.SphereAvatar
import com.example.viewmodel.UiState

@Composable
fun CommunitiesTabScreen(
    currentUserId: String,
    channelsState: UiState<List<Channel>>,
    conversationsState: UiState<List<Conversation>>,
    onCreateCommunity: (name: String, description: String) -> Unit,
    onToggleJoinCommunity: (Channel) -> Unit,
    onOpenCommunityAnnouncements: (Channel) -> Unit,
    onCreateLinkedGroup: (communityId: String, groupName: String) -> Unit,
    onOpenGroup: (Conversation) -> Unit
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var linkedGroupCommunity by remember { mutableStateOf<Channel?>(null) }

    val allConversations = (conversationsState as? UiState.Success)?.data ?: emptyList()

    Column(modifier = Modifier.fillMaxSize()) {
        // Create Community Hero Card
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.Hub,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(36.dp)
                )
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Communities Hub",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = "Organize announcements & linked topic groups in one place",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                    )
                }
                Button(
                    onClick = { showCreateDialog = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("create_community_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("New")
                }
            }
        }

        when (channelsState) {
            is UiState.Loading -> SkeletonListPlaceholder(itemCount = 4)
            is UiState.Error -> ErrorStateCard(message = channelsState.message)
            is UiState.Success -> {
                val communities = channelsState.data.filter { it.category == "community" }
                if (communities.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Filled.Groups,
                        title = "Bring your groups together",
                        subtitle = "Create an Adda Community to manage shared announcements and linked encrypted discussion groups.",
                        actionLabel = "Create Community",
                        onAction = { showCreateDialog = true }
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(communities, key = { it.id }) { community ->
                            val joined = currentUserId in community.subscriberUids
                            val linkedGroups = allConversations.filter { it.communityId == community.id }

                            Card(
                                shape = RoundedCornerShape(22.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        SphereAvatar(name = community.name, size = 48.dp, accentSeed = community.id)
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(community.name, style = MaterialTheme.typography.titleMedium)
                                            Text(
                                                text = community.description.ifBlank { "Community workspace" },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${community.subscriberCount} members • ${linkedGroups.size} linked groups",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = { onToggleJoinCommunity(community) },
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Text(if (joined) "Joined" else "Join")
                                        }
                                    }

                                    Spacer(Modifier.height(12.dp))
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                                    Spacer(Modifier.height(10.dp))

                                    // Announcements shortcut
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onOpenCommunityAnnouncements(community) }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Filled.Forum, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                            Spacer(Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("Community Announcements", style = MaterialTheme.typography.labelLarge)
                                                Text(
                                                    community.lastAnnouncement,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }

                                    // Linked sub-groups
                                    if (linkedGroups.isNotEmpty()) {
                                        Spacer(Modifier.height(8.dp))
                                        linkedGroups.forEach { grp ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { onOpenGroup(grp) }
                                                    .padding(vertical = 8.dp, horizontal = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                SphereAvatar(name = grp.title, size = 34.dp, accentSeed = grp.id)
                                                Spacer(Modifier.width(10.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(grp.title, style = MaterialTheme.typography.titleSmall)
                                                    Text(
                                                        grp.lastMessagePreview,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Spacer(Modifier.height(6.dp))
                                    TextButton(
                                        onClick = { linkedGroupCommunity = community }
                                    ) {
                                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Add Linked Discussion Group")
                                    }
                                }
                            }
                        }
                        item { Spacer(Modifier.height(80.dp)) }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Create Community") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it.take(80) }, label = { Text("Community Name") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it.take(300) }, label = { Text("Description & Rules") }, maxLines = 3)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateCommunity(name, desc)
                        showCreateDialog = false
                    },
                    enabled = name.isNotBlank()
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (linkedGroupCommunity != null) {
        var grpName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { linkedGroupCommunity = null },
            title = { Text("Add Linked Group to ${linkedGroupCommunity?.name}") },
            text = {
                OutlinedTextField(
                    value = grpName,
                    onValueChange = { grpName = it.take(80) },
                    label = { Text("Topic Group Name (e.g., Design, General)") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateLinkedGroup(linkedGroupCommunity!!.id, grpName)
                        linkedGroupCommunity = null
                    },
                    enabled = grpName.isNotBlank()
                ) { Text("Create Group") }
            },
            dismissButton = {
                TextButton(onClick = { linkedGroupCommunity = null }) { Text("Cancel") }
            }
        )
    }
}
