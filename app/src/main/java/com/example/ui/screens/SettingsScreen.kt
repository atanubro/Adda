package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.core.FontScaleOption
import com.example.core.ThemeMode
import com.example.core.UserPreferences
import com.example.core.WallpaperStyle
import com.example.data.model.BlockedUser
import com.example.data.model.UserProfile
import com.example.ui.components.QrIdentityMatrix
import com.example.ui.components.SphereAvatar
import com.example.ui.components.UserStatusBadge
import com.example.ui.components.UserStatusSelectorRow
import com.example.ui.components.formatJoinDate
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.MonoFontFamily
import com.example.viewmodel.UiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun SettingsTabScreen(
    userProfileState: UiState<UserProfile?>,
    blockedUsersState: UiState<List<BlockedUser>>,
    preferences: UserPreferences,
    onUpdateProfile: (String, String, String, Boolean, Boolean, String) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onWallpaperChange: (WallpaperStyle) -> Unit,
    onFontScaleChange: (FontScaleOption) -> Unit,
    onAiConsentChange: (Boolean) -> Unit,
    onAiLanguageChange: (String) -> Unit,
    onSetAppLockPin: (Boolean, String?) -> Unit,
    onScreenshotProtectionChange: (Boolean) -> Unit,
    onLowDataCallsChange: (Boolean) -> Unit,
    onWifiOnlyDownloadsChange: (Boolean) -> Unit,
    onNotificationsMutedChange: (Boolean) -> Unit,
    onVibrationChange: (Boolean) -> Unit,
    onUnblockUser: (String) -> Unit,
    onClearCache: () -> Unit,
    onSubmitReport: (String, String, String, String) -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit,
    onOpenUserProfile: () -> Unit = {},
    onUpdateUserStatus: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val profile = (userProfileState as? UiState.Success)?.data
    val blockedList = (blockedUsersState as? UiState.Success)?.data ?: emptyList()

    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showQrDialog by remember { mutableStateOf(false) }
    var showPinSetupDialog by remember { mutableStateOf(false) }
    var showBlockedDialog by remember { mutableStateOf(false) }
    var showPolicyDialog by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }

    var cacheRefreshTick by remember { mutableIntStateOf(0) }
    var cacheSizeKb by remember { mutableLongStateOf(0L) }
    LaunchedEffect(cacheRefreshTick) {
        cacheSizeKb = withContext(Dispatchers.IO) {
            val bytes = context.cacheDir?.walkTopDown()?.filter { it.isFile }?.sumOf { it.length() } ?: 0L
            bytes / 1024L
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // 1. My Profile Card (tap to open full Firestore UserProfileScreen)
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenUserProfile() }
                    .testTag("open_user_profile_card")
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SphereAvatar(
                            name = profile?.displayName ?: "Adda User",
                            avatarUrl = profile?.avatarUrl,
                            size = 58.dp,
                            availabilityStatus = profile?.onlineStatus ?: "online"
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile?.displayName ?: "Loading profile...",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "@${profile?.username ?: "..."}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                UserStatusBadge(status = profile?.onlineStatus ?: "online")
                            }
                            Text(
                                text = formatJoinDate(profile?.joinDate),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            profile?.bio?.takeIf { it.isNotBlank() }?.let { bioText ->
                                Text(
                                    text = bioText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(
                            onClick = { showQrDialog = true },
                            modifier = Modifier.testTag("settings_qr_button")
                        ) {
                            Icon(Icons.Filled.QrCode2, contentDescription = "Show QR code", tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(
                            onClick = { showEditProfileDialog = true },
                            modifier = Modifier.testTag("settings_edit_profile_button")
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit profile")
                        }
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                    )
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                        Text(
                            text = "My Availability Status",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(6.dp))
                        UserStatusSelectorRow(
                            currentStatus = profile?.onlineStatus ?: "online",
                            onStatusSelected = onUpdateUserStatus,
                            modifier = Modifier.testTag("settings_status_selector")
                        )
                    }
                }
            }
        }

        // 2. Appearance & Accessibility
        item {
            SettingsSectionCard(title = "Appearance & Accessibility", icon = Icons.Filled.Palette) {
                Text("App Theme", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = preferences.themeMode == mode,
                            onClick = { onThemeModeChange(mode) },
                            label = { Text(mode.label) },
                            modifier = Modifier.testTag("theme_chip_${mode.name}")
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text("Chat Wallpaper", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WallpaperStyle.entries.forEach { wp ->
                        FilterChip(
                            selected = preferences.wallpaperStyle == wp,
                            onClick = { onWallpaperChange(wp) },
                            label = { Text(wp.label) }
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text("Font Size (Accessibility)", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FontScaleOption.entries.forEach { scale ->
                        FilterChip(
                            selected = preferences.fontScale == scale,
                            onClick = { onFontScaleChange(scale) },
                            label = { Text(scale.label) }
                        )
                    }
                }
            }
        }

        // 3. Privacy & Security
        item {
            SettingsSectionCard(title = "Privacy & Security", icon = Icons.Filled.Security) {
                SettingsSwitchRow(
                    title = "PIN App & Chat Lock",
                    subtitle = if (preferences.appLockEnabled) "PIN protection is active" else "Require PIN when opening Adda or locked chats",
                    checked = preferences.appLockEnabled,
                    onCheckedChange = { enabled ->
                        if (enabled) showPinSetupDialog = true
                        else onSetAppLockPin(false, null)
                    }
                )
                SettingsSwitchRow(
                    title = "Screenshot Protection",
                    subtitle = "Blocks screenshots & screen recording (FLAG_SECURE)",
                    checked = preferences.screenshotProtection,
                    onCheckedChange = onScreenshotProtectionChange
                )
                SettingsSwitchRow(
                    title = "Show Last Seen & Online",
                    subtitle = "Let contacts see your active presence",
                    checked = profile?.showLastSeen ?: true,
                    onCheckedChange = { checked ->
                        if (profile != null) {
                            onUpdateProfile(profile.displayName, profile.username, profile.bio, checked, profile.readReceiptsEnabled, profile.profilePhotoPrivacy)
                        }
                    }
                )
                SettingsSwitchRow(
                    title = "Read Receipts",
                    subtitle = "Show double-checkmarks when messages are read",
                    checked = profile?.readReceiptsEnabled ?: true,
                    onCheckedChange = { checked ->
                        if (profile != null) {
                            onUpdateProfile(profile.displayName, profile.username, profile.bio, profile.showLastSeen, checked, profile.profilePhotoPrivacy)
                        }
                    }
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                SettingsClickableRow(
                    icon = Icons.Filled.Block,
                    title = "Blocked Users (${blockedList.size})",
                    subtitle = "Manage blocked contacts",
                    onClick = { showBlockedDialog = true }
                )
            }
        }

        // 4. Smart AI Controls (Consent-Gated)
        item {
            SettingsSectionCard(title = "AI Smart Features (Optional)", icon = Icons.Filled.AutoAwesome) {
                SettingsSwitchRow(
                    title = "Enable Gemini AI Smart Tools",
                    subtitle = "Explicit consent required. Encrypted messages are only sent to Firebase AI Logic when you invoke an AI tool.",
                    checked = preferences.aiConsentEnabled,
                    onCheckedChange = onAiConsentChange
                )
                Spacer(Modifier.height(8.dp))
                Text("Default Translation Language", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("English", "Hindi", "Bengali", "Spanish", "French").forEach { lang ->
                        FilterChip(
                            selected = preferences.preferredAiLanguage == lang,
                            onClick = { onAiLanguageChange(lang) },
                            label = { Text(lang) }
                        )
                    }
                }
            }
        }

        // 5. Calls, Notifications & Storage
        item {
            SettingsSectionCard(title = "Calls, Notifications & Storage", icon = Icons.Filled.Storage) {
                SettingsSwitchRow(
                    title = "Low-Data Calling Mode",
                    subtitle = "Optimize voice & video signaling for slow networks",
                    checked = preferences.lowDataCalls,
                    onCheckedChange = onLowDataCallsChange
                )
                SettingsSwitchRow(
                    title = "Wi-Fi Only Auto-Downloads",
                    subtitle = "Save mobile data on media attachments",
                    checked = preferences.wifiOnlyDownloads,
                    onCheckedChange = onWifiOnlyDownloadsChange
                )
                SettingsSwitchRow(
                    title = "Mute All Notifications",
                    subtitle = "Do Not Disturb friendly quiet mode",
                    checked = preferences.notificationsMuted,
                    onCheckedChange = onNotificationsMutedChange
                )
                SettingsSwitchRow(
                    title = "Vibration Feedback",
                    subtitle = "Haptic alerts for incoming messages",
                    checked = preferences.vibrationEnabled,
                    onCheckedChange = onVibrationChange
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                SettingsClickableRow(
                    icon = Icons.Filled.CleaningServices,
                    title = "Clear Local Cache (~${cacheSizeKb} KB)",
                    subtitle = "Remove temporary voice notes & image cache",
                    onClick = {
                        onClearCache()
                        cacheRefreshTick++
                    }
                )
            }
        }

        // 6. Safety, Policies & Account Actions
        item {
            SettingsSectionCard(title = "Safety, Policies & Account", icon = Icons.Filled.Policy) {
                SettingsClickableRow(
                    icon = Icons.Filled.Flag,
                    title = "Report Abuse or Safety Issue",
                    subtitle = "Google Play UGC moderation & spam reporting",
                    onClick = { showReportDialog = true }
                )
                SettingsClickableRow(
                    icon = Icons.Filled.Info,
                    title = "Privacy Policy, Terms & About",
                    subtitle = "Adda v1.0 • E2E & data transparency",
                    onClick = { showPolicyDialog = true }
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onSignOut,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Sign Out")
                    }
                    Button(
                        onClick = { showDeleteAccountDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = DangerCrimson),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("delete_account_button")
                    ) {
                        Icon(Icons.Filled.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Delete Account")
                    }
                }
            }
        }

        item { Spacer(Modifier.height(80.dp)) }
    }

    // --- Dialogs ---

    if (showEditProfileDialog && profile != null) {
        var name by remember { mutableStateOf(profile.displayName) }
        var username by remember { mutableStateOf(profile.username) }
        var bio by remember { mutableStateOf(profile.bio) }
        AlertDialog(
            onDismissRequest = { showEditProfileDialog = false },
            title = { Text("Edit Profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it.take(60) }, label = { Text("Display Name") }, singleLine = true)
                    OutlinedTextField(value = username, onValueChange = { username = it.take(30) }, label = { Text("Username (min 3 chars)") }, singleLine = true)
                    OutlinedTextField(value = bio, onValueChange = { bio = it.take(200) }, label = { Text("Biography") }, maxLines = 3)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateProfile(name, username, bio, profile.showLastSeen, profile.readReceiptsEnabled, profile.profilePhotoPrivacy)
                        showEditProfileDialog = false
                    },
                    enabled = name.isNotBlank() && username.trim().length >= 3
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showEditProfileDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showQrDialog && profile != null) {
        val qrPayload = "adda://user/${profile.username}?fp=${profile.safetyFingerprint.take(20)}"
        AlertDialog(
            onDismissRequest = { showQrDialog = false },
            title = { Text("My Adda QR & Key") },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    QrIdentityMatrix(payload = qrPayload, modifier = Modifier.size(190.dp))
                    Spacer(Modifier.height(12.dp))
                    Text("@${profile.username}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(8.dp))
                    Text("Identity Safety Fingerprint:", style = MaterialTheme.typography.labelMedium)
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        Text(
                            text = profile.safetyFingerprint.ifBlank { "Generating..." },
                            fontFamily = MonoFontFamily,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showQrDialog = false }) { Text("Done") }
            }
        )
    }

    if (showPinSetupDialog) {
        var pin by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPinSetupDialog = false },
            icon = { Icon(Icons.Filled.Lock, contentDescription = null) },
            title = { Text("Set Security PIN") },
            text = {
                OutlinedTextField(
                    value = pin,
                    onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) pin = it },
                    label = { Text("4-6 Digit PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSetAppLockPin(true, pin)
                        showPinSetupDialog = false
                    },
                    enabled = pin.length >= 4
                ) { Text("Enable Lock") }
            },
            dismissButton = {
                TextButton(onClick = { showPinSetupDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showBlockedDialog) {
        AlertDialog(
            onDismissRequest = { showBlockedDialog = false },
            title = { Text("Blocked Users") },
            text = {
                if (blockedList.isEmpty()) {
                    Text("You have not blocked any users.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        blockedList.forEach { b ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(b.blockedDisplayName, style = MaterialTheme.typography.titleSmall)
                                    Text("@${b.blockedUsername}", style = MaterialTheme.typography.bodySmall)
                                }
                                TextButton(onClick = { onUnblockUser(b.blockedUserId) }) {
                                    Text("Unblock")
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showBlockedDialog = false }) { Text("Close") }
            }
        )
    }

    if (showReportDialog) {
        var reason by remember { mutableStateOf("Abusive or spam content") }
        var details by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            title = { Text("Submit Moderation Report") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("Reason") }, singleLine = true)
                    OutlinedTextField(value = details, onValueChange = { details = it }, label = { Text("Details") }, maxLines = 3)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSubmitReport("user", "general", reason, details)
                        showReportDialog = false
                    },
                    enabled = reason.trim().length >= 3
                ) { Text("Submit") }
            },
            dismissButton = {
                TextButton(onClick = { showReportDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showPolicyDialog) {
        AlertDialog(
            onDismissRequest = { showPolicyDialog = false },
            title = { Text("Privacy Policy & Transparency") },
            text = {
                Text(
                    "Adda v1.0\n\n" +
                        "• Private 1:1 chats, groups, and Saved Messages use client-side AES-256-GCM encryption with Android Keystore-backed identity keys.\n" +
                        "• Public Broadcast Channels and Communities are server-indexed so subscribers can discover and search announcements.\n" +
                        "• Optional Gemini AI smart features are strictly opt-in and never process private messages without your explicit consent.\n" +
                        "• You may delete your account and cloud profile data at any time directly from Settings.",
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                Button(onClick = { showPolicyDialog = false }) { Text("Understood") }
            }
        )
    }

    if (showDeleteAccountDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteAccountDialog = false },
            icon = { Icon(Icons.Filled.DeleteForever, contentDescription = null, tint = DangerCrimson) },
            title = { Text("Delete Account Permanently?") },
            text = {
                Text("This permanently removes your Adda profile, public directory listing, and signs you out. This action cannot be undone.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteAccountDialog = false
                        onDeleteAccount()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DangerCrimson)
                ) { Text("Delete Forever") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAccountDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(title, style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingsClickableRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
