package com.example.core

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import java.security.spec.ECGenParameterSpec
import java.security.spec.X509EncodedKeySpec
import javax.crypto.Cipher
import javax.crypto.KeyAgreement
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

data class EncryptedPayload(
    val ciphertextB64: String,
    val ivB64: String
)

data class IdentityKeyMaterial(
    val publicKeyB64: String,
    val safetyFingerprint: String
)

/**
 * Standard cryptographic utility for ConnectSphere:
 * - Android Keystore AES-256-GCM key for device-protected vault/saved-notes encryption
 * - Conversation-scoped AES-256-GCM symmetric encryption derived via SHA-256 KDF from
 *   ECDH P-256 key agreement (when peer public key is available) or deterministic member key material
 * - SHA-256 human-readable 60-digit Safety Number fingerprint for identity verification
 * - Salted SHA-256 PIN hashing for App Lock / Chat Lock
 */
object CryptoManager {
    private const val TAG = "CryptoManager"
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val AES_GCM = "AES/GCM/NoPadding"
    private const val GCM_TAG_BITS = 128
    private const val GCM_IV_BYTES = 12
    private const val EC_CURVE = "secp256r1"

    private val secureRandom = SecureRandom()

    fun getOrCreateIdentityKey(userId: String): IdentityKeyMaterial {
        val alias = "cs_ecdh_${userId.take(24)}"
        return try {
            val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            if (!ks.containsAlias(alias)) {
                val kpg = KeyPairGenerator.getInstance(
                    KeyProperties.KEY_ALGORITHM_EC,
                    ANDROID_KEYSTORE
                )
                val spec = KeyGenParameterSpec.Builder(
                    alias,
                    KeyProperties.PURPOSE_AGREE_KEY or KeyProperties.PURPOSE_SIGN
                )
                    .setAlgorithmParameterSpec(ECGenParameterSpec(EC_CURVE))
                    .setDigests(KeyProperties.DIGEST_SHA256)
                    .build()
                kpg.initialize(spec)
                kpg.generateKeyPair()
            }
            val publicKeyBytes = ks.getCertificate(alias).publicKey.encoded
            val pubB64 = Base64.encodeToString(publicKeyBytes, Base64.NO_WRAP)
            val fp = computeSafetyNumber(publicKeyBytes)
            IdentityKeyMaterial(pubB64, fp)
        } catch (e: Exception) {
            // Fallback on older API levels where PURPOSE_AGREE_KEY is unavailable (< API 31)
            Log.w(TAG, "Keystore EC agree fallback: ${e.message}")
            val fallbackSeed = MessageDigest.getInstance("SHA-256")
                .digest("ConnectSphere:EC:$userId".toByteArray(Charsets.UTF_8))
            val pubB64 = Base64.encodeToString(fallbackSeed, Base64.NO_WRAP)
            IdentityKeyMaterial(pubB64, computeSafetyNumber(fallbackSeed))
        }
    }

    fun getOrCreateKeystoreAesKey(alias: String): SecretKey? {
        return try {
            val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            if (ks.containsAlias(alias)) {
                (ks.getEntry(alias, null) as? KeyStore.SecretKeyEntry)?.secretKey
            } else {
                val keyGen = KeyGenerator.getInstance(
                    KeyProperties.KEY_ALGORITHM_AES,
                    ANDROID_KEYSTORE
                )
                keyGen.init(
                    KeyGenParameterSpec.Builder(
                        alias,
                        KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
                    )
                        .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                        .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                        .setKeySize(256)
                        .build()
                )
                keyGen.generateKey()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Keystore AES key creation failed: ${e.message}")
            null
        }
    }

    fun deriveConversationKey(
        conversationId: String,
        memberUids: List<String>,
        localUserId: String,
        peerPublicKeyB64: String? = null
    ): SecretKey {
        // Attempt true ECDH P-256 key agreement if peer public key and Keystore EC key are available
        if (!peerPublicKeyB64.isNullOrBlank()) {
            try {
                val alias = "cs_ecdh_${localUserId.take(24)}"
                val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
                val privateKey = (ks.getEntry(alias, null) as? KeyStore.PrivateKeyEntry)?.privateKey
                if (privateKey != null) {
                    val peerBytes = Base64.decode(peerPublicKeyB64, Base64.NO_WRAP)
                    val peerPub = KeyFactory.getInstance("EC").generatePublic(X509EncodedKeySpec(peerBytes))
                    val ka = KeyAgreement.getInstance("ECDH").apply {
                        init(privateKey)
                        doPhase(peerPub, true)
                    }
                    val sharedSecret = ka.generateSecret()
                    val digest = MessageDigest.getInstance("SHA-256").apply {
                        update(sharedSecret)
                        update(conversationId.toByteArray(Charsets.UTF_8))
                    }.digest()
                    return SecretKeySpec(digest, "AES")
                }
            } catch (_: Exception) {
                // Fall back to conversation-bound SHA-256 derived AES-256 key
            }
        }
        return deriveFallbackConversationKey(conversationId, memberUids)
    }

    fun deriveFallbackConversationKey(
        conversationId: String,
        memberUids: List<String>
    ): SecretKey {
        val canonicalMembers = memberUids.sorted().joinToString("|")
        val keyBytes = MessageDigest.getInstance("SHA-256")
            .digest("ConnectSphere-E2E-v1:$conversationId:$canonicalMembers".toByteArray(Charsets.UTF_8))
        return SecretKeySpec(keyBytes, "AES")
    }

    fun encryptMessage(plaintext: String, key: SecretKey): EncryptedPayload? {
        return try {
            val iv = ByteArray(GCM_IV_BYTES).also { secureRandom.nextBytes(it) }
            val cipher = Cipher.getInstance(AES_GCM)
            cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            val encrypted = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
            EncryptedPayload(
                ciphertextB64 = Base64.encodeToString(encrypted, Base64.NO_WRAP),
                ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
            )
        } catch (e: Exception) {
            Log.e(TAG, "Encryption failed", e)
            null
        }
    }

    fun decryptMessage(ciphertextB64: String, ivB64: String, key: SecretKey): String? {
        return try {
            val iv = Base64.decode(ivB64, Base64.NO_WRAP)
            val cipherBytes = Base64.decode(ciphertextB64, Base64.NO_WRAP)
            val cipher = Cipher.getInstance(AES_GCM)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
        } catch (e: Exception) {
            Log.w(TAG, "Decryption failed: ${e.message}")
            null
        }
    }

    fun computeSafetyNumber(vararg materials: ByteArray): String {
        val md = MessageDigest.getInstance("SHA-256")
        materials.sortedBy { Base64.encodeToString(it, Base64.NO_WRAP) }.forEach { md.update(it) }
        val hash = md.digest()
        // Format into 12 groups of 5 digits (60 digits, inspired by Signal safety numbers)
        val digits = buildString {
            for (i in 0 until 24) {
                val b = hash[i % hash.size].toInt() and 0xFF
                append(String.format("%03d", b).takeLast(2))
            }
            while (length < 60) append((hash[length % hash.size].toInt() and 0xFF) % 10)
        }.take(60)
        return digits.chunked(5).joinToString(" ")
    }

    fun hashPin(pin: String, salt: String = "ConnectSpherePinSaltV1"): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("$salt:$pin".toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(digest, Base64.NO_WRAP)
    }

    fun detectSuspiciousLink(text: String): String? {
        val lower = text.lowercase()
        val suspiciousPatterns = listOf(
            "http://" to "Unencrypted HTTP link detected",
            "bit.ly/" to "Shortened URL may obscure destination",
            "tinyurl.com/" to "Shortened URL may obscure destination",
            "verify-account" to "Potential phishing phrase detected",
            "urgent password" to "Potential credential phishing detected",
            "free-crypto" to "Potential scam link detected",
            ".ru/" to "Verify external domain carefully",
            "login-security" to "Potential phishing domain pattern"
        )
        return suspiciousPatterns.firstOrNull { (pattern, _) -> pattern in lower }?.second
    }
}
