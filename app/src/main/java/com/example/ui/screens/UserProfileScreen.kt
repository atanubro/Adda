package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.UserProfile
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.QrIdentityMatrix
import com.example.ui.components.SphereAvatar
import com.example.ui.components.UserStatusSelectorRow
import com.example.ui.components.availabilityStatusColor
import com.example.ui.components.formatJoinDate
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.SphereCobalt
import com.example.ui.theme.SphereTealPrimary
import com.example.viewmodel.UiState

/**
 * Dedicated Firestore-backed User Profile screen displaying display name, avatar,
 * join date, bio, account metadata, E2E identity fingerprint, and profile editing.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserProfileScreen(
    userProfileState: UiState<UserProfile?>,
    onBack: () -> Unit,
    onUpdateProfile: ((String, String, String, Boolean, Boolean, String) -> Unit)? = null,
    onUpdateStatus: ((String) -> Unit)? = null,
    embeddedPane: Boolean = false
) {
    if (!embeddedPane) {
        BackHandler { onBack() }
    }

    var showEditDialog by remember { mutableStateOf(false) }
    var showQrDialog by remember { mutableStateOf(false) }

    val profile = (userProfileState as? UiState.Success)?.data

    Scaffold(
        contentWindowInsets = if (embeddedPane) WindowInsets(0, 0, 0, 0) else ScaffoldDefaults.contentWindowInsets,
        topBar = {
            TopAppBar(
                windowInsets = if (embeddedPane) WindowInsets(0, 0, 0, 0) else TopAppBarDefaults.windowInsets,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                navigationIcon = {
                    if (!embeddedPane) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("profile_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                },
                title = {
                    Text(
                        text = "User Profile",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                actions = {
                    if (profile != null) {
                        IconButton(
                            onClick = { showQrDialog = true },
                            modifier = Modifier.testTag("profile_qr_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.QrCode2,
                                contentDescription = "Show profile QR code",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (onUpdateProfile != null) {
                            IconButton(
                                onClick = { showEditDialog = true },
                                modifier = Modifier.testTag("profile_edit_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Edit,
                                    contentDescription = "Edit profile"
                                )
                            }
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
                .testTag("user_profile_screen"),
            contentAlignment = Alignment.TopCenter
        ) {
            when (userProfileState) {
                is UiState.Loading -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("profile_loading"),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator()
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "Loading profile from Firestore...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                is UiState.Error -> {
                    Box(modifier = Modifier.widthIn(max = 640.dp)) {
                        ErrorStateCard(message = userProfileState.message)
                    }
                }

                is UiState.Success -> {
                    if (profile == null) {
                        EmptyStateCard(
                            icon = Icons.Filled.Person,
                            title = "Profile unavailable",
                            subtitle = "We couldn't find this user's profile in Firestore."
                        )
                    } else {
                        val joinDateLabel = formatJoinDate(profile.joinDate)
                        val statusColor = availabilityStatusColor(profile.onlineStatus)

                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 720.dp)
                        ) {
                            // 1. Hero Header Card with Overlapping Avatar & Join Date Pill
                            item {
                                Card(
                                    shape = RoundedCornerShape(28.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(112.dp)
                                                .background(
                                                    Brush.linearGradient(
                                                        colors = listOf(
                                                            SphereTealPrimary,
                                                            SphereCobalt,
                                                            Color(0xFF0F2940)
                                                        )
                                                    )
                                                )
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = Color.Black.copy(alpha = 0.28f),
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(14.dp)
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(8.dp)
                                                            .clip(CircleShape)
                                                            .background(statusColor)
                                                    )
                                                    Spacer(Modifier.width(6.dp))
                                                    Text(
                                                        text = profile.onlineStatus.replaceFirstChar { it.uppercase() },
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = Color.White,
                                                        modifier = Modifier.testTag("profile_status_pill")
                                                    )
                                                }
                                            }
                                        }

                                        Box(
                                            modifier = Modifier
                                                .offset(y = (-46).dp)
                                                .size(100.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.surface)
                                                .border(4.dp, MaterialTheme.colorScheme.surface, CircleShape)
                                                .padding(4.dp)
                                                .testTag("profile_avatar"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            SphereAvatar(
                                                name = profile.displayName.ifBlank { "Adda User" },
                                                avatarUrl = profile.avatarUrl.takeIf { it.isNotBlank() },
                                                size = 92.dp,
                                                availabilityStatus = profile.onlineStatus,
                                                accentSeed = profile.userId.ifBlank { profile.displayName }
                                            )
                                        }

                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier
                                                .offset(y = (-34).dp)
                                                .padding(horizontal = 20.dp)
                                        ) {
                                            Text(
                                                text = profile.displayName.ifBlank { "Adda User" },
                                                style = MaterialTheme.typography.headlineSmall,
                                                fontWeight = FontWeight.Bold,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier.testTag("profile_display_name")
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = "@${profile.username.ifBlank { "member" }}",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.testTag("profile_username")
                                            )
                                            Spacer(Modifier.height(10.dp))
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.CalendarMonth,
                                                        contentDescription = "Join date",
                                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Spacer(Modifier.width(6.dp))
                                                    Text(
                                                        text = joinDateLabel,
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                        modifier = Modifier.testTag("profile_join_date")
                                                    )
                                                }
                                            }
                                            if (profile.bio.isNotBlank()) {
                                                Spacer(Modifier.height(14.dp))
                                                Text(
                                                    text = profile.bio,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    textAlign = TextAlign.Center,
                                                    modifier = Modifier.testTag("profile_bio")
                                                )
                                            }
                                            if (onUpdateStatus != null) {
                                                Spacer(Modifier.height(14.dp))
                                                Text(
                                                    text = "Availability Status",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Spacer(Modifier.height(6.dp))
                                                UserStatusSelectorRow(
                                                    currentStatus = profile.onlineStatus,
                                                    onStatusSelected = onUpdateStatus,
                                                    modifier = Modifier.testTag("profile_status_selector")
                                                )
                                            }
                                        }

                                        if (onUpdateProfile != null) {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(start = 20.dp, end = 20.dp, bottom = 20.dp)
                                            ) {
                                                Button(
                                                    onClick = { showEditDialog = true },
                                                    shape = RoundedCornerShape(14.dp),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                                    Spacer(Modifier.width(6.dp))
                                                    Text("Edit Profile")
                                                }
                                                OutlinedButton(
                                                    onClick = { showQrDialog = true },
                                                    shape = RoundedCornerShape(14.dp),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Icon(Icons.Filled.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                                                    Spacer(Modifier.width(6.dp))
                                                    Text("Share QR")
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // 2. Account Details Card
                            item {
                                Card(
                                    shape = RoundedCornerShape(22.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(18.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Text(
                                            text = "Account Details",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        ProfileInfoRow(
                                            icon = Icons.Filled.AlternateEmail,
                                            label = "Username",
                                            value = "@${profile.username.ifBlank { "member" }}"
                                        )
                                        if (profile.email.isNotBlank()) {
                                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                            ProfileInfoRow(
                                                icon = Icons.Filled.Email,
                                                label = "Email",
                                                value = profile.email
                                            )
                                        }
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                        ProfileInfoRow(
                                            icon = Icons.Filled.CalendarMonth,
                                            label = "Member Since",
                                            value = joinDateLabel.removePrefix("Joined ")
                                        )
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                        ProfileInfoRow(
                                            icon = Icons.Filled.Visibility,
                                            label = "Privacy Controls",
                                            value = buildString {
                                                append(if (profile.showLastSeen) "Last seen visible" else "Last seen hidden")
                                                append(" • ")
                                                append(if (profile.readReceiptsEnabled) "Read receipts ON" else "Read receipts OFF")
                                            }
                                        )
                                    }
                                }
                            }

                            // 3. E2E Identity Verification Card
                            if (profile.safetyFingerprint.isNotBlank()) {
                                item {
                                    Card(
                                        shape = RoundedCornerShape(22.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(18.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = Icons.Filled.Shield,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Text(
                                                    text = "Encryption Identity",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                            Text(
                                                text = "Your public identity safety fingerprint synced with Firestore for end-to-end encrypted conversations.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = MaterialTheme.colorScheme.surfaceVariant,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier.padding(12.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Fingerprint,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                    Spacer(Modifier.width(10.dp))
                                                    Text(
                                                        text = profile.safetyFingerprint,
                                                        fontFamily = MonoFontFamily,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            item { Spacer(Modifier.height(32.dp)) }
                        }
                    }
                }
            }
        }
    }

    // Edit Profile Dialog
    if (showEditDialog && profile != null && onUpdateProfile != null) {
        var name by remember(profile) { mutableStateOf(profile.displayName) }
        var username by remember(profile) { mutableStateOf(profile.username) }
        var bio by remember(profile) { mutableStateOf(profile.bio) }
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("Edit Profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it.take(60) },
                        label = { Text("Display Name") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it.take(30) },
                        label = { Text("Username (min 3 chars)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = bio,
                        onValueChange = { bio = it.take(200) },
                        label = { Text("Biography") },
                        maxLines = 3
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateProfile(
                            name,
                            username,
                            bio,
                            profile.showLastSeen,
                            profile.readReceiptsEnabled,
                            profile.profilePhotoPrivacy
                        )
                        showEditDialog = false
                    },
                    enabled = name.isNotBlank() && username.trim().length >= 3
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Share QR Dialog
    if (showQrDialog && profile != null) {
        val qrPayload = "adda://user/${profile.username}?fp=${profile.safetyFingerprint.take(20)}"
        AlertDialog(
            onDismissRequest = { showQrDialog = false },
            title = { Text("Share Adda Profile") },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    QrIdentityMatrix(payload = qrPayload, modifier = Modifier.size(190.dp))
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = profile.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "@${profile.username}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            confirmButton = {
                Button(onClick = { showQrDialog = false }) { Text("Done") }
            }
        )
    }
}

@Composable
private fun ProfileInfoRow(
    icon: ImageVector,
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
