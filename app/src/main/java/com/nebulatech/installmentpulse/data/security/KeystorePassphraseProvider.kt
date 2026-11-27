package com.nebulatech.installmentpulse.data.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

class KeystorePassphraseProvider(private val context: Context) {

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "installment_pulse_db_key"
        private const val PREFS_NAME = "pulse_keystore_prefs"
        private const val PREF_ENC_PASSPHRASE = "enc_db_passphrase"
        private const val PREF_PASSPHRASE_IV = "enc_db_passphrase_iv"
        private const val GCM_TAG_LENGTH_BITS = 128
        private const val PBKDF2_ITERATIONS = 65_536
    }

    fun getOrCreateDatabasePassphrase(): ByteArray {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val existingEnc = prefs.getString(PREF_ENC_PASSPHRASE, null)
        val existingIv = prefs.getString(PREF_PASSPHRASE_IV, null)

        if (existingEnc != null && existingIv != null) {
            return runCatching {
                val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                val iv = Base64.decode(existingIv, Base64.NO_WRAP)
                cipher.init(
                    Cipher.DECRYPT_MODE,
                    getOrCreateKeystoreKey(),
                    GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv)
                )
                cipher.doFinal(Base64.decode(existingEnc, Base64.NO_WRAP))
            }.getOrElse {
                generateAndStorePassphrase(prefs)
            }
        }

        return generateAndStorePassphrase(prefs)
    }

    private fun generateAndStorePassphrase(prefs: android.content.SharedPreferences): ByteArray {
        val rawPassphrase = ByteArray(32).also { SecureRandom().nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKeystoreKey())
        val encrypted = cipher.doFinal(rawPassphrase)
        val iv = cipher.iv

        prefs.edit()
            .putString(PREF_ENC_PASSPHRASE, Base64.encodeToString(encrypted, Base64.NO_WRAP))
            .putString(PREF_PASSPHRASE_IV, Base64.encodeToString(iv, Base64.NO_WRAP))
            .apply()

        return rawPassphrase
    }

    private fun getOrCreateKeystoreKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()

        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    /**
     * Encrypts backup JSON using a user-supplied password (PBKDF2 + AES-256-GCM).
     * Output layout: [16-byte salt][12-byte IV][ciphertext+tag]
     */
    fun encryptBackup(plainJson: String, password: String): ByteArray {
        val random = SecureRandom()
        val salt = ByteArray(16).also { random.nextBytes(it) }
        val iv = ByteArray(12).also { random.nextBytes(it) }
        val secretKey = deriveBackupKey(password, salt)

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
        val ciphertext = cipher.doFinal(plainJson.toByteArray(Charsets.UTF_8))

        return ByteArray(salt.size + iv.size + ciphertext.size).apply {
            System.arraycopy(salt, 0, this, 0, salt.size)
            System.arraycopy(iv, 0, this, salt.size, iv.size)
            System.arraycopy(ciphertext, 0, this, salt.size + iv.size, ciphertext.size)
        }
    }

    fun decryptBackup(payload: ByteArray, password: String): String {
        require(payload.size > 28) { "Invalid backup file" }
        val salt = payload.copyOfRange(0, 16)
        val iv = payload.copyOfRange(16, 28)
        val ciphertext = payload.copyOfRange(28, payload.size)
        val secretKey = deriveBackupKey(password, salt)

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
        val plainBytes = cipher.doFinal(ciphertext)
        return String(plainBytes, Charsets.UTF_8)
    }

    private fun deriveBackupKey(password: String, salt: ByteArray): SecretKeySpec {
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val spec = PBEKeySpec(password.toCharArray(), salt, PBKDF2_ITERATIONS, 256)
        val bytes = factory.generateSecret(spec).encoded
        return SecretKeySpec(bytes, "AES")
    }
}
