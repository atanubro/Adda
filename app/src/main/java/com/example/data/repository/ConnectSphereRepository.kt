package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.core.CryptoManager
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.model.BlockedUser
import com.example.data.model.CallRecord
import com.example.data.model.Channel
import com.example.data.model.ChannelPost
import com.example.data.model.Conversation
import com.example.data.model.DirectoryEntry
import com.example.data.model.Message
import com.example.data.model.StatusUpdate
import com.example.data.model.TypingIndicator
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class ConnectSphereRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun sanitizeId(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)

    // --- Profile & Directory Bootstrap ---

    suspend fun ensureUserProfileExists(): Result<UserProfile> {
        val currentUser = auth.currentUser
            ?: return Result.failure(IllegalStateException("Not authenticated"))
        val uid = currentUser.uid
        val profileRef = db.collection("users").document(uid)
        val dirRef = db.collection("directory").document(uid)

        return try {
            val snap = profileRef.get().await()
            val identityKey = CryptoManager.getOrCreateIdentityKey(uid)

            if (snap.exists()) {
                val existing = snap.toObject(
                    UserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: UserProfile(userId = uid)
                // Ensure public directory exists too
                val dirSnap = dirRef.get().await()
                if (!dirSnap.exists()) {
                    dirRef.set(
                        mapOf(
                            "userId" to uid,
                            "username" to existing.username.ifBlank { defaultUsername(currentUser.displayName, uid) },
                            "displayName" to existing.displayName.ifBlank { currentUser.displayName ?: "Sphere Member" },
                            "bio" to existing.bio,
                            "avatarUrl" to existing.avatarUrl,
                            "publicKeyB64" to identityKey.publicKeyB64,
                            "safetyFingerprint" to identityKey.safetyFingerprint,
                            "onlineStatus" to "online",
                            "searchable" to true,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        ).filterValues { it != null }
                    ).await()
                }
                ensureSavedNotesConversation(uid, existing.displayName.ifBlank { "Me" })
                Result.success(existing)
            } else {
                val displayName = (currentUser.displayName?.takeIf { it.isNotBlank() } ?: "Adda User").take(60)
                val username = defaultUsername(currentUser.displayName, uid)
                val email = currentUser.email.orEmpty().take(120)
                val avatarUrl = currentUser.photoUrl?.toString().orEmpty().take(500)

                val profilePayload = mapOf(
                    "userId" to uid,
                    "username" to username,
                    "displayName" to displayName,
                    "bio" to "Connected on Adda",
                    "email" to email,
                    "avatarUrl" to avatarUrl,
                    "publicKeyB64" to identityKey.publicKeyB64,
                    "safetyFingerprint" to identityKey.safetyFingerprint,
                    "showLastSeen" to true,
                    "readReceiptsEnabled" to true,
                    "profilePhotoPrivacy" to "everyone",
                    "onlineStatus" to "online",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                profileRef.set(profilePayload).await()

                val directoryPayload = mapOf(
                    "userId" to uid,
                    "username" to username,
                    "displayName" to displayName,
                    "bio" to "Connected on Adda",
                    "avatarUrl" to avatarUrl,
                    "publicKeyB64" to identityKey.publicKeyB64,
                    "safetyFingerprint" to identityKey.safetyFingerprint,
                    "onlineStatus" to "online",
                    "searchable" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                dirRef.set(directoryPayload).await()

                ensureSavedNotesConversation(uid, displayName)

                Result.success(
                    UserProfile(
                        id = uid,
                        userId = uid,
                        username = username,
                        displayName = displayName,
                        bio = "Connected on Adda",
                        email = email,
                        avatarUrl = avatarUrl,
                        publicKeyB64 = identityKey.publicKeyB64,
                        safetyFingerprint = identityKey.safetyFingerprint
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid")
            Result.failure(e)
        }
    }

    private fun defaultUsername(displayName: String?, uid: String): String {
        val base = (displayName ?: "sphere")
            .lowercase()
            .replace(Regex("[^a-z0-9]"), "")
            .take(14)
            .ifBlank { "sphere" }
        val suffix = uid.lowercase().replace(Regex("[^a-z0-9]"), "").take(5).ifBlank { "1001" }
        return "${base}_$suffix".take(30)
    }

    private suspend fun ensureSavedNotesConversation(uid: String, displayName: String) {
        val convId = sanitizeId("saved_$uid")
        val convRef = db.collection("conversations").document(convId)
        try {
            if (!convRef.get().await().exists()) {
                convRef.set(
                    mapOf(
                        "title" to "Saved Messages",
                        "kind" to "saved_notes",
                        "folder" to "personal",
                        "creatorId" to uid,
                        "memberUids" to listOf(uid),
                        "adminUids" to listOf(uid),
                        "encrypted" to true,
                        "archived" to false,
                        "pinned" to true,
                        "muted" to false,
                        "locked" to false,
                        "disappearingSeconds" to 0L,
                        "slowModeSeconds" to 0L,
                        "lastMessagePreview" to "End-to-end encrypted personal vault",
                        "lastMessageSenderId" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

                val msgId = "welcome_${UUID.randomUUID().toString().replace("-", "").take(12)}"
                val welcomeText = "Welcome to Adda, $displayName! Messages in Saved Messages and private chats are end-to-end encrypted with AES-256-GCM."
                val key = CryptoManager.deriveConversationKey(convId, listOf(uid), uid)
                val enc = CryptoManager.encryptMessage(welcomeText, key)
                convRef.collection("messages").document(msgId).set(
                    mapOf(
                        "conversationId" to convId,
                        "memberUids" to listOf(uid),
                        "senderId" to uid,
                        "senderName" to "Adda Vault",
                        "body" to if (enc != null) "[Encrypted message]" else welcomeText,
                        "ciphertextB64" to enc?.ciphertextB64,
                        "ivB64" to enc?.ivB64,
                        "encrypted" to (enc != null),
                        "messageType" to "system",
                        "reactions" to emptyList<String>(),
                        "starredByUids" to emptyList<String>(),
                        "readByUids" to listOf(uid),
                        "edited" to false,
                        "deletedForEveryone" to false,
                        "silent" to true,
                        "viewOnce" to false,
                        "viewOnceOpened" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ).filterValues { it != null }
                ).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "conversations/$convId")
        }
    }

    // --- Real-Time Observations ---

    fun observeMyProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    logIfSignedIn(error, userId, OperationType.GET, path)
                    throw error
                }
        )
    }

    fun observeDirectory(userId: String): Flow<List<DirectoryEntry>> = flow {
        val path = "directory"
        emitAll(
            db.collection("directory")
                .whereEqualTo("searchable", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        DirectoryEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.displayName.lowercase() }
                }
                .catch { error ->
                    logIfSignedIn(error, userId, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeConversations(userId: String): Flow<List<Conversation>> = flow {
        val path = "conversations"
        emitAll(
            db.collection("conversations")
                .whereArrayContains("memberUids", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        Conversation::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareByDescending<Conversation> { it.pinned }
                            .thenByDescending { it.updatedAt?.seconds ?: 0L }
                    )
                }
                .catch { error ->
                    logIfSignedIn(error, userId, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeMessages(conversationId: String, userId: String): Flow<List<Message>> = flow {
        val path = "conversations/$conversationId/messages"
        emitAll(
            db.collection("conversations").document(conversationId)
                .collection("messages")
                .whereArrayContains("memberUids", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        Message::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    logIfSignedIn(error, userId, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeTypingUsers(conversationId: String, userId: String): Flow<List<TypingIndicator>> = flow {
        val path = "conversations/$conversationId/typing"
        emitAll(
            db.collection("conversations").document(conversationId)
                .collection("typing")
                .whereArrayContains("memberUids", userId)
                .snapshots()
                .map { snap ->
                    val cutoffMs = System.currentTimeMillis() - 15_000L
                    snap.toObjects(
                        TypingIndicator::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).filter { indicator ->
                        indicator.typing &&
                            indicator.userId.isNotBlank() &&
                            indicator.userId != userId &&
                            (indicator.updatedAt == null || indicator.updatedAt.toDate().time >= cutoffMs)
                    }.sortedBy { it.displayName.lowercase() }
                }
                .catch { error ->
                    logIfSignedIn(error, userId, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observePublicChannels(userId: String): Flow<List<Channel>> = flow {
        val path = "channels"
        emitAll(
            db.collection("channels")
                .whereEqualTo("visibility", "public")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        Channel::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logIfSignedIn(error, userId, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeChannelPosts(channelId: String, userId: String): Flow<List<ChannelPost>> = flow {
        val path = "channels/$channelId/posts"
        emitAll(
            db.collection("channels").document(channelId)
                .collection("posts")
                .whereEqualTo("visibility", "public")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        ChannelPost::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logIfSignedIn(error, userId, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeStatusUpdates(userId: String): Flow<List<StatusUpdate>> = flow {
        val path = "status_updates"
        emitAll(
            db.collection("status_updates")
                .whereEqualTo("visibility", "public")
                .snapshots()
                .map { snap ->
                    val now = System.currentTimeMillis()
                    snap.toObjects(
                        StatusUpdate::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).filter { it.expiresAtEpochMs > now }
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logIfSignedIn(error, userId, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeCalls(userId: String): Flow<List<CallRecord>> = flow {
        val path = "users/$userId/calls"
        emitAll(
            db.collection("users").document(userId).collection("calls")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        CallRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logIfSignedIn(error, userId, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeBlockedUsers(userId: String): Flow<List<BlockedUser>> = flow {
        val path = "users/$userId/blocked"
        emitAll(
            db.collection("users").document(userId).collection("blocked")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        BlockedUser::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logIfSignedIn(error, userId, OperationType.LIST, path)
                    throw error
                }
        )
    }

    // --- Profile Mutations ---

    suspend fun updateProfile(
        displayName: String,
        username: String,
        bio: String,
        showLastSeen: Boolean,
        readReceiptsEnabled: Boolean,
        profilePhotoPrivacy: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanName = displayName.trim().take(60)
        val cleanUser = username.trim().lowercase().replace(Regex("[^a-z0-9_.]"), "").take(30)
        val cleanBio = bio.trim().take(200)
        if (cleanName.isEmpty() || cleanUser.length < 3) {
            return Result.failure(IllegalArgumentException("Display name is required and username must be at least 3 characters."))
        }
        return try {
            db.collection("users").document(uid).update(
                mapOf(
                    "displayName" to cleanName,
                    "username" to cleanUser,
                    "bio" to cleanBio,
                    "showLastSeen" to showLastSeen,
                    "readReceiptsEnabled" to readReceiptsEnabled,
                    "profilePhotoPrivacy" to profilePhotoPrivacy,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            db.collection("directory").document(uid).update(
                mapOf(
                    "displayName" to cleanName,
                    "username" to cleanUser,
                    "bio" to cleanBio,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun updateUserStatus(status: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val normalized = status.trim().lowercase()
        if (normalized !in setOf("online", "away", "busy", "offline")) {
            return Result.failure(IllegalArgumentException("Unsupported availability status: $status"))
        }
        return try {
            val payload = mapOf(
                "onlineStatus" to normalized,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val batch = db.batch()
            batch.update(db.collection("users").document(uid), payload)
            batch.update(db.collection("directory").document(uid), payload)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    // --- Conversation & Messaging Mutations ---

    suspend fun createDirectConversation(peer: DirectoryEntry): Result<String> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val sortedPair = listOf(uid, peer.userId).sorted()
        val convId = sanitizeId("dm_${sortedPair[0].take(16)}_${sortedPair[1].take(16)}")
        val docRef = db.collection("conversations").document(convId)
        return try {
            val existing = docRef.get().await()
            if (existing.exists()) {
                return Result.success(convId)
            }
            val members = if (peer.userId == uid) listOf(uid) else listOf(uid, peer.userId)
            docRef.set(
                mapOf(
                    "title" to peer.displayName.take(80).ifBlank { "Direct Chat" },
                    "kind" to "direct",
                    "folder" to "personal",
                    "creatorId" to uid,
                    "memberUids" to members,
                    "adminUids" to listOf(uid),
                    "peerUserId" to peer.userId,
                    "encrypted" to true,
                    "archived" to false,
                    "pinned" to false,
                    "muted" to false,
                    "locked" to false,
                    "disappearingSeconds" to 0L,
                    "slowModeSeconds" to 0L,
                    "lastMessagePreview" to "End-to-end encrypted conversation started",
                    "lastMessageSenderId" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(convId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "conversations/$convId")
            Result.failure(e)
        }
    }

    suspend fun createGroupConversation(
        title: String,
        memberUids: List<String>,
        folder: String = "groups",
        disappearingSeconds: Long = 0L,
        slowModeSeconds: Long = 0L,
        communityId: String? = null
    ): Result<String> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val cleanTitle = title.trim().take(80)
        if (cleanTitle.isEmpty()) {
            return Result.failure(IllegalArgumentException("Group name cannot be empty"))
        }
        val convId = "grp_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val allMembers = (memberUids + uid).distinct().take(50)
        return try {
            val payload = mapOf(
                "title" to cleanTitle,
                "kind" to "group",
                "folder" to folder,
                "creatorId" to uid,
                "memberUids" to allMembers,
                "adminUids" to listOf(uid),
                "encrypted" to true,
                "archived" to false,
                "pinned" to false,
                "muted" to false,
                "locked" to false,
                "disappearingSeconds" to disappearingSeconds.coerceIn(0L, 2592000L),
                "slowModeSeconds" to slowModeSeconds.coerceIn(0L, 300L),
                "lastMessagePreview" to "Encrypted group created",
                "lastMessageSenderId" to uid,
                "communityId" to communityId?.takeIf { it.isNotBlank() },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            db.collection("conversations").document(convId).set(payload).await()
            Result.success(convId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "conversations/$convId")
            Result.failure(e)
        }
    }

    suspend fun sendMessage(
        conversation: Conversation,
        senderName: String,
        plaintext: String,
        messageType: String = "text",
        replyTo: Message? = null,
        attachmentLabel: String? = null,
        attachmentUri: String? = null,
        voiceDurationSec: Long? = null,
        voiceWaveform: String? = null,
        pollQuestion: String? = null,
        pollOptions: List<String>? = null,
        silent: Boolean = false,
        viewOnce: Boolean = false,
        peerPublicKeyB64: String? = null
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val convId = conversation.id
        if (convId.isBlank()) return Result.failure(IllegalArgumentException("Invalid conversation"))
        val cleanText = plaintext.trim().take(3800)
        if (cleanText.isEmpty() && pollQuestion.isNullOrBlank() && attachmentLabel.isNullOrBlank()) {
            return Result.failure(IllegalArgumentException("Message cannot be empty"))
        }

        val msgId = "msg_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val key = CryptoManager.deriveConversationKey(
            conversationId = convId,
            memberUids = conversation.memberUids,
            localUserId = uid,
            peerPublicKeyB64 = peerPublicKeyB64
        )
        val shouldEncrypt = conversation.encrypted && messageType == "text"
        val encrypted = if (shouldEncrypt) CryptoManager.encryptMessage(cleanText, key) else null

        val storedBody = when {
            encrypted != null -> "[Encrypted message]"
            else -> cleanText
        }
        val preview = when (messageType) {
            "voice" -> "🎤 Voice message (${voiceDurationSec ?: 1}s)"
            "image" -> "🖼️ ${attachmentLabel ?: "Photo"}"
            "document" -> "📄 ${attachmentLabel ?: "Document"}"
            "poll" -> "📊 Poll: ${pollQuestion.orEmpty()}"
            "location" -> "📍 Location shared"
            else -> if (shouldEncrypt) "🔒 Encrypted message" else cleanText
        }.take(180)

        return try {
            val payload = mapOf(
                "conversationId" to convId,
                "memberUids" to conversation.memberUids,
                "senderId" to uid,
                "senderName" to senderName.take(60).ifBlank { "Member" },
                "body" to storedBody,
                "ciphertextB64" to encrypted?.ciphertextB64,
                "ivB64" to encrypted?.ivB64,
                "encrypted" to (encrypted != null),
                "messageType" to messageType,
                "replyToMessageId" to replyTo?.id?.takeIf { it.isNotBlank() },
                "replyToPreview" to replyTo?.let { "${it.senderName}: ${it.body.take(80)}" }?.take(160),
                "attachmentLabel" to attachmentLabel?.take(180),
                "attachmentUri" to attachmentUri?.take(450_000),
                "voiceDurationSec" to voiceDurationSec,
                "voiceWaveform" to voiceWaveform?.take(180),
                "pollQuestion" to pollQuestion?.take(200),
                "pollOptions" to pollOptions?.take(6),
                "pollVotes" to if (messageType == "poll") emptyList<String>() else null,
                "reactions" to emptyList<String>(),
                "starredByUids" to emptyList<String>(),
                "readByUids" to listOf(uid),
                "edited" to false,
                "deletedForEveryone" to false,
                "silent" to silent,
                "viewOnce" to viewOnce,
                "viewOnceOpened" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            db.collection("conversations").document(convId)
                .collection("messages").document(msgId)
                .set(payload)
                .await()

            db.collection("conversations").document(convId)
                .update(
                    mapOf(
                        "lastMessagePreview" to preview,
                        "lastMessageSenderId" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "conversations/$convId/messages/$msgId")
            Result.failure(e)
        }
    }

    suspend fun editMessage(
        conversation: Conversation,
        message: Message,
        newText: String,
        peerPublicKeyB64: String? = null
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val clean = newText.trim().take(3800)
        if (clean.isEmpty()) return Result.failure(IllegalArgumentException("Message cannot be empty"))
        return try {
            val key = CryptoManager.deriveConversationKey(conversation.id, conversation.memberUids, uid, peerPublicKeyB64)
            val enc = if (message.encrypted) CryptoManager.encryptMessage(clean, key) else null
            val updateMap = mutableMapOf<String, Any>(
                "body" to if (enc != null) "[Encrypted message]" else clean,
                "edited" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (enc != null) {
                updateMap["ciphertextB64"] = enc.ciphertextB64
                updateMap["ivB64"] = enc.ivB64
            }
            db.collection("conversations").document(conversation.id)
                .collection("messages").document(message.id)
                .update(updateMap)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "conversations/${conversation.id}/messages/${message.id}")
            Result.failure(e)
        }
    }

    suspend fun deleteMessageForEveryone(conversationId: String, messageId: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("conversations").document(conversationId)
                .collection("messages").document(messageId)
                .update(
                    mapOf(
                        "body" to "This message was deleted",
                        "ciphertextB64" to "",
                        "ivB64" to "",
                        "deletedForEveryone" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "conversations/$conversationId/messages/$messageId")
            Result.failure(e)
        }
    }

    suspend fun toggleReaction(conversationId: String, message: Message, emoji: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val token = "$uid:$emoji"
        val updated = if (token in message.reactions) {
            message.reactions - token
        } else {
            (message.reactions.filterNot { it.startsWith("$uid:") } + token).take(100)
        }
        return try {
            db.collection("conversations").document(conversationId)
                .collection("messages").document(message.id)
                .update(
                    mapOf(
                        "reactions" to updated,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "conversations/$conversationId/messages/${message.id}")
            Result.failure(e)
        }
    }

    suspend fun toggleStarMessage(conversationId: String, message: Message): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val updated = if (uid in message.starredByUids) {
            message.starredByUids - uid
        } else {
            (message.starredByUids + uid).distinct().take(50)
        }
        return try {
            db.collection("conversations").document(conversationId)
                .collection("messages").document(message.id)
                .update(
                    mapOf(
                        "starredByUids" to updated,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "conversations/$conversationId/messages/${message.id}")
            Result.failure(e)
        }
    }

    suspend fun votePoll(conversationId: String, message: Message, optionIndex: Int): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val updated = (message.pollVotes.filterNot { it.startsWith("$uid:") } + "$uid:$optionIndex").take(200)
        return try {
            db.collection("conversations").document(conversationId)
                .collection("messages").document(message.id)
                .update(
                    mapOf(
                        "pollVotes" to updated,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "conversations/$conversationId/messages/${message.id}")
            Result.failure(e)
        }
    }

    suspend fun openViewOnceMessage(conversationId: String, messageId: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("conversations").document(conversationId)
                .collection("messages").document(messageId)
                .update(
                    mapOf(
                        "viewOnceOpened" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "conversations/$conversationId/messages/$messageId")
            Result.failure(e)
        }
    }

    suspend fun setTypingStatus(
        conversation: Conversation,
        displayName: String,
        typing: Boolean
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val convId = conversation.id
        if (convId.isBlank() || conversation.kind == "saved_notes") return Result.success(Unit)
        val members = (conversation.memberUids + uid).distinct().take(50)
        return try {
            db.collection("conversations").document(convId)
                .collection("typing").document(uid)
                .set(
                    mapOf(
                        "conversationId" to convId,
                        "userId" to uid,
                        "displayName" to displayName.trim().take(60).ifBlank { "Member" },
                        "memberUids" to members,
                        "typing" to typing,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "conversations/$convId/typing/$uid")
            Result.failure(e)
        }
    }

    suspend fun markMessagesAsRead(conversationId: String, messages: List<Message>): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val unread = messages.filter { it.id.isNotBlank() && it.senderId != uid && uid !in it.readByUids }
        if (unread.isEmpty()) return Result.success(Unit)
        return try {
            unread.chunked(25).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { msg ->
                    val ref = db.collection("conversations").document(conversationId)
                        .collection("messages").document(msg.id)
                    val nextReaders = (msg.readByUids + uid).distinct().take(50)
                    batch.update(
                        ref,
                        mapOf(
                            "readByUids" to nextReaders,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "conversations/$conversationId/messages")
            Result.failure(e)
        }
    }

    suspend fun pinMessageToConversation(conversationId: String, preview: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("conversations").document(conversationId)
                .update(
                    mapOf(
                        "pinnedMessagePreview" to preview.take(200),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "conversations/$conversationId")
            Result.failure(e)
        }
    }

    suspend fun updateConversationPreferences(
        conversationId: String,
        archived: Boolean? = null,
        pinned: Boolean? = null,
        muted: Boolean? = null,
        locked: Boolean? = null,
        folder: String? = null,
        disappearingSeconds: Long? = null
    ): Result<Unit> {
        return try {
            requireUserId()
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            if (archived != null) updates["archived"] = archived
            if (pinned != null) updates["pinned"] = pinned
            if (muted != null) updates["muted"] = muted
            if (locked != null) updates["locked"] = locked
            if (folder != null) updates["folder"] = folder
            if (disappearingSeconds != null) updates["disappearingSeconds"] = disappearingSeconds
            db.collection("conversations").document(conversationId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "conversations/$conversationId")
            Result.failure(e)
        }
    }

    // --- Channels & Communities ---

    suspend fun createChannel(
        name: String,
        description: String,
        category: String // "channel" or "community"
    ): Result<String> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val cleanName = name.trim().take(80)
        if (cleanName.isEmpty()) return Result.failure(IllegalArgumentException("Name is required"))
        val chanId = "ch_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        return try {
            db.collection("channels").document(chanId).set(
                mapOf(
                    "name" to cleanName,
                    "description" to description.trim().take(300),
                    "category" to category,
                    "visibility" to "public",
                    "ownerId" to uid,
                    "subscriberUids" to listOf(uid),
                    "subscriberCount" to 1L,
                    "lastAnnouncement" to "Channel launched",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(chanId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "channels/$chanId")
            Result.failure(e)
        }
    }

    suspend fun toggleChannelSubscription(channel: Channel): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val subscribed = uid in channel.subscriberUids
        val updatedList = if (subscribed && channel.subscriberUids.size > 1) {
            channel.subscriberUids - uid
        } else if (!subscribed) {
            (channel.subscriberUids + uid).distinct().take(100)
        } else {
            channel.subscriberUids
        }
        return try {
            db.collection("channels").document(channel.id).update(
                mapOf(
                    "subscriberUids" to updatedList,
                    "subscriberCount" to updatedList.size.toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "channels/${channel.id}")
            Result.failure(e)
        }
    }

    suspend fun publishChannelPost(channel: Channel, authorName: String, content: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val clean = content.trim().take(2000)
        if (clean.isEmpty()) return Result.failure(IllegalArgumentException("Post content cannot be empty"))
        val postId = "post_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        return try {
            db.collection("channels").document(channel.id)
                .collection("posts").document(postId)
                .set(
                    mapOf(
                        "channelId" to channel.id,
                        "authorId" to uid,
                        "authorName" to authorName.take(60).ifBlank { "Admin" },
                        "content" to clean,
                        "visibility" to channel.visibility,
                        "viewsCount" to 1L,
                        "reactions" to emptyList<String>(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

            db.collection("channels").document(channel.id).update(
                mapOf(
                    "lastAnnouncement" to clean.take(280),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "channels/${channel.id}/posts/$postId")
            Result.failure(e)
        }
    }

    suspend fun reactChannelPost(channelId: String, post: ChannelPost, emoji: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val token = "$uid:$emoji"
        val updated = if (token in post.reactions) post.reactions - token else (post.reactions + token).take(100)
        return try {
            db.collection("channels").document(channelId)
                .collection("posts").document(post.id)
                .update(
                    mapOf(
                        "reactions" to updated,
                        "viewsCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "channels/$channelId/posts/${post.id}")
            Result.failure(e)
        }
    }

    // --- Status Updates (24h Stories) ---

    suspend fun postStatusUpdate(authorName: String, text: String, backgroundStyle: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val clean = text.trim().take(500)
        if (clean.isEmpty()) return Result.failure(IllegalArgumentException("Status text cannot be empty"))
        val statusId = "st_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val expiresAt = System.currentTimeMillis() + 24L * 60L * 60L * 1000L
        return try {
            db.collection("status_updates").document(statusId).set(
                mapOf(
                    "authorId" to uid,
                    "authorName" to authorName.take(60).ifBlank { "Member" },
                    "text" to clean,
                    "backgroundStyle" to backgroundStyle,
                    "visibility" to "public",
                    "viewerUids" to listOf(uid),
                    "reactions" to emptyList<String>(),
                    "expiresAtEpochMs" to expiresAt,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "status_updates/$statusId")
            Result.failure(e)
        }
    }

    suspend fun recordStatusViewAndReaction(status: StatusUpdate, emoji: String? = null): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val viewers = (status.viewerUids + uid).distinct().take(100)
        val reactions = if (emoji != null) {
            val token = "$uid:$emoji"
            if (token in status.reactions) status.reactions - token else (status.reactions + token).take(100)
        } else status.reactions
        return try {
            db.collection("status_updates").document(status.id).update(
                mapOf(
                    "viewerUids" to viewers,
                    "reactions" to reactions,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "status_updates/${status.id}")
            Result.failure(e)
        }
    }

    // --- Calls ---

    suspend fun startCallLog(
        peerUserId: String,
        peerName: String,
        callType: String,
        lowDataMode: Boolean
    ): Result<String> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val callId = "call_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        return try {
            db.collection("users").document(uid).collection("calls").document(callId).set(
                mapOf(
                    "userId" to uid,
                    "peerUserId" to peerUserId.take(128).ifBlank { uid },
                    "peerName" to peerName.take(60).ifBlank { "Contact" },
                    "callType" to callType,
                    "direction" to "outgoing",
                    "status" to "connected",
                    "durationSeconds" to 0L,
                    "encrypted" to true,
                    "lowDataMode" to lowDataMode,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(callId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/$uid/calls/$callId")
            Result.failure(e)
        }
    }

    suspend fun endCallLog(callId: String, durationSeconds: Long): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            db.collection("users").document(uid).collection("calls").document(callId).update(
                mapOf(
                    "status" to "ended",
                    "durationSeconds" to durationSeconds.coerceIn(0L, 86400L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid/calls/$callId")
            Result.failure(e)
        }
    }

    // --- Block, Report & Account Deletion (Google Play UGC Compliance) ---

    suspend fun blockUser(entry: DirectoryEntry): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val targetId = sanitizeId(entry.userId)
        return try {
            db.collection("users").document(uid).collection("blocked").document(targetId).set(
                mapOf(
                    "blockedUserId" to targetId,
                    "blockedDisplayName" to entry.displayName.take(60).ifBlank { "User" },
                    "blockedUsername" to entry.username.take(30).ifBlank { "user" },
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/$uid/blocked/$targetId")
            Result.failure(e)
        }
    }

    suspend fun unblockUser(blockedUserId: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            db.collection("users").document(uid).collection("blocked").document(blockedUserId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$uid/blocked/$blockedUserId")
            Result.failure(e)
        }
    }

    suspend fun submitAbuseReport(
        targetType: String,
        targetId: String,
        reason: String,
        details: String
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val cleanReason = reason.trim().take(120)
        if (cleanReason.length < 3) return Result.failure(IllegalArgumentException("Please provide a reason"))
        val reportId = "rep_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        return try {
            db.collection("reports").document(reportId).set(
                mapOf(
                    "reporterId" to uid,
                    "targetType" to targetType,
                    "targetId" to sanitizeId(targetId).ifBlank { "general" },
                    "reason" to cleanReason,
                    "details" to details.trim().take(500),
                    "status" to "submitted",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "reports/$reportId")
            Result.failure(e)
        }
    }

    suspend fun deleteAccountData(): Result<Unit> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
        val uid = user.uid
        return try {
            // Delete user-owned directory and profile docs first
            try { db.collection("directory").document(uid).delete().await() } catch (_: Exception) {}
            try { db.collection("users").document(uid).delete().await() } catch (_: Exception) {}
            // Attempt Firebase Auth deletion (may require recent login; sign out regardless)
            try { user.delete().await() } catch (_: Exception) { auth.signOut() }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$uid")
            Result.failure(e)
        }
    }

    private fun logIfSignedIn(
        error: Throwable,
        expectedUid: String,
        operation: OperationType,
        path: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, operation, path)
        }
    }
}
