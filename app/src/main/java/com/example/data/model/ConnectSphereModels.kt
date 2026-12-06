package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val displayName: String = "",
    val bio: String = "",
    val email: String = "",
    val avatarUrl: String = "",
    val publicKeyB64: String = "",
    val safetyFingerprint: String = "",
    val showLastSeen: Boolean = true,
    val readReceiptsEnabled: Boolean = true,
    val profilePhotoPrivacy: String = "everyone",
    val onlineStatus: String = "online",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude
    val joinDate: Timestamp?
        get() = createdAt
}

@Keep
@IgnoreExtraProperties
data class DirectoryEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val displayName: String = "",
    val bio: String = "",
    val avatarUrl: String = "",
    val publicKeyB64: String = "",
    val safetyFingerprint: String = "",
    val onlineStatus: String = "online",
    val searchable: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BlockedUser(
    @DocumentId val id: String = "",
    val blockedUserId: String = "",
    val blockedDisplayName: String = "",
    val blockedUsername: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val title: String = "",
    val kind: String = "direct", // "direct", "group", "saved_notes"
    val folder: String = "all", // "all", "personal", "work", "groups"
    val creatorId: String = "",
    val memberUids: List<String> = emptyList(),
    val adminUids: List<String> = emptyList(),
    val peerUserId: String = "",
    val encrypted: Boolean = true,
    val archived: Boolean = false,
    val pinned: Boolean = false,
    val muted: Boolean = false,
    val locked: Boolean = false,
    val disappearingSeconds: Long = 0L,
    val slowModeSeconds: Long = 0L,
    val pinnedMessagePreview: String = "",
    val lastMessagePreview: String = "",
    val lastMessageSenderId: String = "",
    val communityId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Message(
    @DocumentId val id: String = "",
    val conversationId: String = "",
    val memberUids: List<String> = emptyList(),
    val senderId: String = "",
    val senderName: String = "",
    val body: String = "",
    val ciphertextB64: String = "",
    val ivB64: String = "",
    val encrypted: Boolean = true,
    val messageType: String = "text", // text, voice, image, document, poll, location, system
    val replyToMessageId: String = "",
    val replyToPreview: String = "",
    val attachmentLabel: String = "",
    val attachmentUri: String = "",
    val voiceDurationSec: Long = 0L,
    val voiceWaveform: String = "",
    val pollQuestion: String = "",
    val pollOptions: List<String> = emptyList(),
    val pollVotes: List<String> = emptyList(),
    val reactions: List<String> = emptyList(),
    val starredByUids: List<String> = emptyList(),
    val readByUids: List<String> = emptyList(),
    val edited: Boolean = false,
    val deletedForEveryone: Boolean = false,
    val silent: Boolean = false,
    val viewOnce: Boolean = false,
    val viewOnceOpened: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TypingIndicator(
    @DocumentId val id: String = "",
    val conversationId: String = "",
    val userId: String = "",
    val displayName: String = "",
    val memberUids: List<String> = emptyList(),
    val typing: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Channel(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val category: String = "channel", // "channel" or "community"
    val visibility: String = "public", // "public" or "private"
    val ownerId: String = "",
    val subscriberUids: List<String> = emptyList(),
    val subscriberCount: Long = 1L,
    val lastAnnouncement: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChannelPost(
    @DocumentId val id: String = "",
    val channelId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val content: String = "",
    val visibility: String = "public",
    val viewsCount: Long = 1L,
    val reactions: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StatusUpdate(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val text: String = "",
    val backgroundStyle: String = "aurora", // aurora, coral, cobalt, emerald, obsidian
    val visibility: String = "public",
    val viewerUids: List<String> = emptyList(),
    val reactions: List<String> = emptyList(),
    val expiresAtEpochMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CallRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val peerUserId: String = "",
    val peerName: String = "",
    val callType: String = "voice", // voice, video, group_voice, group_video
    val direction: String = "outgoing", // outgoing, incoming, missed
    val status: String = "ringing", // ringing, connected, ended, missed
    val durationSeconds: Long = 0L,
    val encrypted: Boolean = true,
    val lowDataMode: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AbuseReport(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val targetType: String = "user",
    val targetId: String = "",
    val reason: String = "",
    val details: String = "",
    val status: String = "submitted",
    @ServerTimestamp val createdAt: Timestamp? = null
)
