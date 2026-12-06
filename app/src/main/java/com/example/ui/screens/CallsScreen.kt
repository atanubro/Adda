package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallMissed
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import com.example.data.model.CallRecord
import com.example.data.model.DirectoryEntry
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.SkeletonListPlaceholder
import com.example.ui.components.SphereAvatar
import com.example.ui.components.UserStatusBadge
import com.example.ui.components.formatDuration
import com.example.ui.components.formatTimestampShort
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.OnlineEmerald
import com.example.viewmodel.ActiveCallSession
import com.example.viewmodel.UiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CallsTabScreen(
    currentUserId: String,
    callsState: UiState<List<CallRecord>>,
    directoryState: UiState<List<DirectoryEntry>>,
    lowDataMode: Boolean,
    onStartCall: (peerUserId: String, peerName: String, callType: String) -> Unit
) {
    var showNewCallSheet by remember { mutableStateOf(false) }
    val directoryStatusMap = remember(directoryState) {
        ((directoryState as? UiState.Success)?.data ?: emptyList()).associate { it.userId to it.onlineStatus }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Quick Call Launcher Card
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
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
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Call,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Encrypted Voice & Video",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = if (lowDataMode) "Low-data calling mode enabled" else "HD audio & adaptive video signaling",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    )
                }
                Button(
                    onClick = { showNewCallSheet = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("start_new_call_button")
                ) {
                    Text("Call")
                }
            }
        }

        when (callsState) {
            is UiState.Loading -> SkeletonListPlaceholder(itemCount = 5)
            is UiState.Error -> ErrorStateCard(message = callsState.message)
            is UiState.Success -> {
                if (callsState.data.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Filled.Call,
                        title = "No call history yet",
                        subtitle = "Start a voice, video, or group call session with any Adda contact.",
                        actionLabel = "Start a Call",
                        onAction = { showNewCallSheet = true }
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 96.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(callsState.data, key = { it.id }) { call ->
                            CallHistoryRow(
                                call = call,
                                peerAvailabilityStatus = directoryStatusMap[call.peerUserId],
                                onRedialVoice = { onStartCall(call.peerUserId, call.peerName, "voice") },
                                onRedialVideo = { onStartCall(call.peerUserId, call.peerName, "video") }
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 76.dp, end = 16.dp),
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showNewCallSheet) {
        val contacts = ((directoryState as? UiState.Success)?.data ?: emptyList())
            .filter { it.userId != currentUserId }
        ModalBottomSheet(onDismissRequest = { showNewCallSheet = false }) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)) {
                Text("Start Call Session", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(10.dp))
                // Group Conference shortcut
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            showNewCallSheet = false
                            onStartCall(currentUserId, "Adda Group Room", "group_video")
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Groups, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Create Group Video Room", style = MaterialTheme.typography.titleSmall)
                            Text("Launch a conference room session", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.Filled.Videocam, contentDescription = "Start group video", tint = MaterialTheme.colorScheme.primary)
                    }
                }

                Spacer(Modifier.height(14.dp))
                Text("Directory Contacts", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(8.dp))

                if (contacts.isEmpty()) {
                    Text(
                        text = "No other users in directory yet. You can test a personal echo/room call using the Group Room button above.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    LazyColumn(modifier = Modifier.height(240.dp)) {
                        items(contacts, key = { it.userId }) { peer ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SphereAvatar(
                                    name = peer.displayName,
                                    avatarUrl = peer.avatarUrl,
                                    size = 44.dp,
                                    availabilityStatus = peer.onlineStatus
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(peer.displayName, style = MaterialTheme.typography.titleSmall)
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "@${peer.username}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        UserStatusBadge(status = peer.onlineStatus)
                                    }
                                }
                                IconButton(onClick = {
                                    showNewCallSheet = false
                                    onStartCall(peer.userId, peer.displayName, "voice")
                                }) {
                                    Icon(Icons.Filled.Call, contentDescription = "Voice call", tint = MaterialTheme.colorScheme.primary)
                                }
                                IconButton(onClick = {
                                    showNewCallSheet = false
                                    onStartCall(peer.userId, peer.displayName, "video")
                                }) {
                                    Icon(Icons.Filled.Videocam, contentDescription = "Video call", tint = MaterialTheme.colorScheme.secondary)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun CallHistoryRow(
    call: CallRecord,
    peerAvailabilityStatus: String?,
    onRedialVoice: () -> Unit,
    onRedialVideo: () -> Unit
) {
    val isVideo = call.callType.contains("video")
    val directionIcon = when (call.direction) {
        "missed" -> Icons.AutoMirrored.Filled.CallMissed
        "incoming" -> Icons.AutoMirrored.Filled.CallReceived
        else -> Icons.AutoMirrored.Filled.CallMade
    }
    val directionTint = if (call.direction == "missed") DangerCrimson else OnlineEmerald

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SphereAvatar(
            name = call.peerName,
            size = 48.dp,
            availabilityStatus = peerAvailabilityStatus,
            accentSeed = call.peerUserId
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = call.peerName,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(3.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(directionIcon, contentDescription = call.direction, tint = directionTint, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text(
                    text = "${if (isVideo) "Video" else "Voice"} • ${formatDuration(call.durationSeconds)} • ${formatTimestampShort(call.createdAt)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        IconButton(onClick = onRedialVoice) {
            Icon(Icons.Filled.Call, contentDescription = "Voice call", tint = MaterialTheme.colorScheme.primary)
        }
        IconButton(onClick = onRedialVideo) {
            Icon(Icons.Filled.Videocam, contentDescription = "Video call", tint = MaterialTheme.colorScheme.secondary)
        }
    }
}

@Composable
fun ActiveCallOverlay(
    session: ActiveCallSession,
    onToggleMute: () -> Unit,
    onToggleSpeaker: () -> Unit,
    onToggleVideo: () -> Unit,
    onToggleNoiseSuppression: () -> Unit,
    onEndCall: () -> Unit
) {
    BackHandler { onEndCall() }

    Surface(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF061B23), Color(0xFF0A2A36), Color(0xFF061217))
                    )
                )
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(24.dp)
        ) {
            // Header Security & Quality Bar
            Column(
                modifier = Modifier.align(Alignment.TopCenter),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    color = Color.White.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Lock, contentDescription = null, tint = Color(0xFF5EEAD4), modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "End-to-End Encrypted Signaling",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.SignalCellularAlt, null, tint = OnlineEmerald, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (session.lowDataMode) "Low-Data Adaptive Audio" else "HD Signal Active",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFBDEAE6)
                    )
                }
            }

            // Center Peer Avatar & Timer
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                SphereAvatar(name = session.peerName, size = 108.dp, online = true, accentSeed = session.peerUserId)
                Spacer(Modifier.height(20.dp))
                Text(
                    text = session.peerName,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "${if (session.videoEnabled) "Video Call" else "Voice Call"} • ${formatDuration(session.elapsedSeconds)}",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color(0xFF5EEAD4)
                )
                Spacer(Modifier.height(18.dp))
                Surface(
                    color = Color.White.copy(alpha = 0.08f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Call state and history are logged in real time to Firestore. Live peer-to-peer WebRTC media transport requires connecting your external STUN/TURN/SFU relay server.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFD0E5E4),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // Bottom Call Controls
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    CallControlButton(
                        icon = if (session.muted) Icons.Filled.MicOff else Icons.Filled.Mic,
                        label = if (session.muted) "Unmute" else "Mute",
                        active = session.muted,
                        onClick = onToggleMute
                    )
                    CallControlButton(
                        icon = Icons.AutoMirrored.Filled.VolumeUp,
                        label = "Speaker",
                        active = session.speakerOn,
                        onClick = onToggleSpeaker
                    )
                    CallControlButton(
                        icon = if (session.videoEnabled) Icons.Filled.Videocam else Icons.Filled.VideocamOff,
                        label = "Video",
                        active = session.videoEnabled,
                        onClick = onToggleVideo
                    )
                    CallControlButton(
                        icon = Icons.Filled.GraphicEq,
                        label = "Noise Filter",
                        active = session.noiseSuppression,
                        onClick = onToggleNoiseSuppression
                    )
                }

                Spacer(Modifier.height(26.dp))

                IconButton(
                    onClick = onEndCall,
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .background(DangerCrimson)
                        .testTag("end_call_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.CallEnd,
                        contentDescription = "End Call",
                        tint = Color.White,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CallControlButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        FilledTonalIconButton(
            onClick = onClick,
            modifier = Modifier.size(54.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) Color(0xFF0D7A72) else Color.DarkGray
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(text = label, style = MaterialTheme.typography.labelMedium, color = Color.White)
    }
}
