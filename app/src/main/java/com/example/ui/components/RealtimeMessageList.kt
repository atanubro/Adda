package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.Message
import com.example.viewmodel.UiState
import kotlinx.coroutines.launch

/**
 * Reusable real-time Firestore message list composable.
 * Handles Loading, Error, Empty, and live-updating Success streams with grouped date headers,
 * automatic scroll-to-latest on incoming messages, and a jump-to-latest button.
 */
@Composable
fun RealtimeMessageList(
    messagesState: UiState<List<Message>>,
    filteredMessages: List<Message>,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    emptyTitle: String = "End-to-End Encrypted",
    emptySubtitle: String = "Messages in this conversation are secured with AES-256-GCM before leaving your device.",
    onRetry: (() -> Unit)? = null,
    messageContent: @Composable (index: Int, message: Message) -> Unit
) {
    val scope = rememberCoroutineScope()

    LaunchedEffect(filteredMessages.size) {
        if (filteredMessages.isNotEmpty()) {
            listState.animateScrollToItem(filteredMessages.lastIndex)
        }
    }

    val showScrollToBottom by remember(filteredMessages.size) {
        derivedStateOf {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            filteredMessages.size > 4 && lastVisible < filteredMessages.lastIndex - 1
        }
    }

    Box(modifier = modifier.testTag("realtime_message_list")) {
        when (messagesState) {
            is UiState.Loading -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("realtime_messages_loading"),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator()
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Syncing real-time messages...",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            is UiState.Error -> {
                ErrorStateCard(
                    message = messagesState.message,
                    onRetry = onRetry
                )
            }
            is UiState.Success -> {
                if (filteredMessages.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Filled.Shield,
                        title = emptyTitle,
                        subtitle = emptySubtitle
                    )
                } else {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("realtime_messages_lazy_column")
                    ) {
                        itemsIndexed(filteredMessages, key = { _, m -> m.id }) { index, msg ->
                            val dateLabel = formatDateSeparator(msg.createdAt)
                            val prevLabel = if (index > 0) formatDateSeparator(filteredMessages[index - 1].createdAt) else ""
                            if (dateLabel != prevLabel) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.88f)
                                    ) {
                                        Text(
                                            text = dateLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                            messageContent(index, msg)
                        }
                    }
                }
            }
        }

        if (showScrollToBottom) {
            SmallFloatingActionButton(
                onClick = {
                    scope.launch {
                        if (filteredMessages.isNotEmpty()) {
                            listState.animateScrollToItem(filteredMessages.lastIndex)
                        }
                    }
                },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(14.dp)
                    .testTag("jump_to_latest_button")
            ) {
                Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Jump to latest")
            }
        }
    }
}
