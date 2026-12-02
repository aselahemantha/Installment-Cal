package com.r2ops.tranche

import com.r2ops.tranche.data.security.KeystorePassphraseProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.SecureRandom
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

class BackupEncryptionTest {

    @Test
    fun encryptAndDecryptRoundTripPreservesJsonAndUnicode() {
        val sampleJson = """{"version":1,"cards":[{"nickname":"Amex • Colombo 🌟","last4":"4892"}],"notes":"LKR 24,500 — café"}"""
        val password = "Str0ng!Backup#Password"

        val encrypted = KeystorePassphraseProvider.encryptBackupPayload(sampleJson, password)
        assertTrue(encrypted.size > 4 + 4 + 16 + 12 + 16)
        assertEquals("TRB2", String(encrypted.copyOfRange(0, 4), Charsets.US_ASCII))

        val decrypted = KeystorePassphraseProvider.decryptBackupPayload(encrypted, password)
        assertEquals(sampleJson, decrypted)
    }

    @Test
    fun identicalPlaintextAndPasswordProduceDistinctSaltIvAndCiphertext() {
        val sampleJson = """{"version":1,"test":"determinism-check"}"""
        val password = "SamePassword123"

        val first = KeystorePassphraseProvider.encryptBackupPayload(sampleJson, password)
        val second = KeystorePassphraseProvider.encryptBackupPayload(sampleJson, password)

        assertFalse("Encrypted payloads must use unique random salt + IV", first.contentEquals(second))
        assertEquals(sampleJson, KeystorePassphraseProvider.decryptBackupPayload(first, password))
        assertEquals(sampleJson, KeystorePassphraseProvider.decryptBackupPayload(second, password))
    }

    @Test
    fun wrongPasswordThrowsAeadBadTagException() {
        val encrypted = KeystorePassphraseProvider.encryptBackupPayload("""{"secret":42}""", "correct-password")

        assertThrows(AEADBadTagException::class.java) {
            KeystorePassphraseProvider.decryptBackupPayload(encrypted, "wrong-password")
        }
    }

    @Test
    fun tamperedCiphertextIvSaltAndHeaderAllFailAuthentication() {
        val password = "AuditPassword!99"
        val encrypted = KeystorePassphraseProvider.encryptBackupPayload("""{"cards":[{"id":1}]}""", password)

        // Flip a ciphertext byte (offset 40 is inside ciphertext/tag region)
        val badCipher = encrypted.copyOf().apply { this[size - 5] = (this[size - 5].toInt() xor 0xFF).toByte() }
        assertThrows(AEADBadTagException::class.java) {
            KeystorePassphraseProvider.decryptBackupPayload(badCipher, password)
        }

        // Flip an IV byte (offset 24..35)
        val badIv = encrypted.copyOf().apply { this[26] = (this[26].toInt() xor 0x0F).toByte() }
        assertThrows(AEADBadTagException::class.java) {
            KeystorePassphraseProvider.decryptBackupPayload(badIv, password)
        }

        // Flip a salt byte (offset 8..23)
        val badSalt = encrypted.copyOf().apply { this[10] = (this[10].toInt() xor 0x01).toByte() }
        assertThrows(AEADBadTagException::class.java) {
            KeystorePassphraseProvider.decryptBackupPayload(badSalt, password)
        }

        // Corrupt iteration header to out-of-range
        val badHeader = encrypted.copyOf().apply {
            this[4] = 0x7F
            this[5] = 0x7F
        }
        assertThrows(IllegalArgumentException::class.java) {
            KeystorePassphraseProvider.decryptBackupPayload(badHeader, password)
        }
    }

    @Test
    fun invalidOrTruncatedPayloadAndEmptyPasswordThrowIllegalArgument() {
        assertThrows(IllegalArgumentException::class.java) {
            KeystorePassphraseProvider.encryptBackupPayload("{}", "")
        }
        assertThrows(IllegalArgumentException::class.java) {
            KeystorePassphraseProvider.decryptBackupPayload(ByteArray(0), "password")
        }
        assertThrows(IllegalArgumentException::class.java) {
            KeystorePassphraseProvider.decryptBackupPayload(ByteArray(28), "password")
        }
        assertThrows(IllegalArgumentException::class.java) {
            KeystorePassphraseProvider.decryptBackupPayload("TRB2short".toByteArray(), "password")
        }
    }

    @Test
    fun decryptsLegacyV1BackupFormatWith65536Iterations() {
        val plain = """{"version":1,"legacy":true}"""
        val password = "LegacyPassword!"
        val random = SecureRandom()
        val salt = ByteArray(16).also { random.nextBytes(it) }
        val iv = ByteArray(12).also { random.nextBytes(it) }

        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val spec = PBEKeySpec(password.toCharArray(), salt, 65_536, 256)
        val key = SecretKeySpec(factory.generateSecret(spec).encoded, "AES")
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
        val ciphertext = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))

        val legacyPayload = salt + iv + ciphertext
        assertEquals(plain, KeystorePassphraseProvider.decryptBackupPayload(legacyPayload, password))
    }
}
