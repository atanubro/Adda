package com.example

import com.example.core.CryptoManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CryptoManagerTest {

    @Test
    fun `encrypt and decrypt round-trip preserves unicode and emoji`() {
        val key = CryptoManager.deriveFallbackConversationKey("dm_a_b", listOf("user_b", "user_a"))
        val plaintext = "Hello ConnectSphere! 🔐 Secure chat with বাংলা & 日本語"

        val encrypted = CryptoManager.encryptMessage(plaintext, key)
        assertNotNull(encrypted)
        assertNotEquals(plaintext, encrypted!!.ciphertextB64)

        val decrypted = CryptoManager.decryptMessage(encrypted.ciphertextB64, encrypted.ivB64, key)
        assertEquals(plaintext, decrypted)
    }

    @Test
    fun `encrypt generates unique IV per message for identical plaintext`() {
        val key = CryptoManager.deriveFallbackConversationKey("conv_1", listOf("u1", "u2"))
        val e1 = CryptoManager.encryptMessage("Same text", key)!!
        val e2 = CryptoManager.encryptMessage("Same text", key)!!

        assertNotEquals(e1.ivB64, e2.ivB64)
        assertNotEquals(e1.ciphertextB64, e2.ciphertextB64)
    }

    @Test
    fun `tampered ciphertext or wrong conversation key fails GCM verification`() {
        val keyA = CryptoManager.deriveFallbackConversationKey("conv_1", listOf("u1", "u2"))
        val keyB = CryptoManager.deriveFallbackConversationKey("conv_2", listOf("u1", "u3"))
        val encrypted = CryptoManager.encryptMessage("Top secret payload", keyA)!!

        assertNull(CryptoManager.decryptMessage(encrypted.ciphertextB64, encrypted.ivB64, keyB))

        val tampered = encrypted.ciphertextB64.dropLast(2) + "AA"
        if (tampered != encrypted.ciphertextB64) {
            assertNull(CryptoManager.decryptMessage(tampered, encrypted.ivB64, keyA))
        }
    }

    @Test
    fun `safety number is symmetric and 60 digits grouped in blocks of 5`() {
        val a = "alice_public_key_bytes".toByteArray()
        val b = "bob_public_key_bytes".toByteArray()

        val fpAB = CryptoManager.computeSafetyNumber(a, b)
        val fpBA = CryptoManager.computeSafetyNumber(b, a)

        assertEquals(fpAB, fpBA)
        val groups = fpAB.split(" ")
        assertEquals(12, groups.size)
        assertTrue(groups.all { it.length == 5 && it.all(Char::isDigit) })
    }

    @Test
    fun `salted PIN hashing is deterministic and separates distinct PINs`() {
        val h1 = CryptoManager.hashPin("2580")
        val h2 = CryptoManager.hashPin("2580")
        val h3 = CryptoManager.hashPin("1234")

        assertEquals(h1, h2)
        assertNotEquals(h1, h3)
    }

    @Test
    fun `suspicious link detector flags risky links and ignores safe https text`() {
        assertNotNull(CryptoManager.detectSuspiciousLink("Click http://example.com now"))
        assertNotNull(CryptoManager.detectSuspiciousLink("Short link bit.ly/abc123"))
        assertNotNull(CryptoManager.detectSuspiciousLink("Please verify-account immediately"))
        assertNull(CryptoManager.detectSuspiciousLink("See you at 7pm! https://connectsphere.app/docs"))
    }
}
