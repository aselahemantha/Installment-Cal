package com.r2ops.tranche.data.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.nio.ByteBuffer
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
        private const val KEY_ALIAS = "tranche_db_key"
        private const val DB_NAME = "tranche_encrypted.db"
        private const val PREFS_NAME = "tranche_keystore_prefs"
        private const val PREF_ENC_PASSPHRASE = "enc_db_passphrase"
        private const val PREF_PASSPHRASE_IV = "enc_db_passphrase_iv"
        private const val PREF_AUTO_BACKUP_PWD_ENC = "enc_auto_backup_pwd"
        private const val PREF_AUTO_BACKUP_PWD_IV = "enc_auto_backup_pwd_iv"
        private const val GCM_TAG_LENGTH_BITS = 128
        private const val GCM_TAG_BYTES = 16
        private const val SALT_BYTES = 16
        private const val IV_BYTES = 12
        private const val BACKUP_MAGIC = "TRB2"
        private const val LEGACY_PBKDF2_ITERATIONS = 65_536
        private const val BACKUP_PBKDF2_ITERATIONS = 210_000
        private const val MIN_PBKDF2_ITERATIONS = 10_000
        private const val MAX_PBKDF2_ITERATIONS = 1_000_000

        /**
         * Encrypts backup JSON using PBKDF2WithHmacSHA256 + AES-256-GCM.
         * Output layout (TRB2):
         * [4B magic "TRB2"][4B big-endian iterations][16B salt][12B IV][ciphertext + 16B GCM tag]
         */
        fun encryptBackupPayload(plainJson: String, password: String): ByteArray {
            require(password.isNotEmpty()) { "Backup password must not be empty" }
            val random = SecureRandom()
            val salt = ByteArray(SALT_BYTES).also { random.nextBytes(it) }
            val iv = ByteArray(IV_BYTES).also { random.nextBytes(it) }
            val secretKey = deriveBackupKey(password, salt, BACKUP_PBKDF2_ITERATIONS)

            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
            val ciphertext = cipher.doFinal(plainJson.toByteArray(Charsets.UTF_8))

            return ByteBuffer.allocate(4 + 4 + SALT_BYTES + IV_BYTES + ciphertext.size)
                .put(BACKUP_MAGIC.toByteArray(Charsets.US_ASCII))
                .putInt(BACKUP_PBKDF2_ITERATIONS)
                .put(salt)
                .put(iv)
                .put(ciphertext)
                .array()
        }

        /**
         * Decrypts a TRB2 backup payload or transparently falls back to legacy v1 backups
         * ([16B salt][12B IV][ciphertext + 16B GCM tag] with 65,536 PBKDF2 iterations).
         */
        fun decryptBackupPayload(payload: ByteArray, password: String): String {
            require(password.isNotEmpty()) { "Backup password must not be empty" }

            val isTrb2 = payload.size >= 4 &&
                payload[0] == 'T'.code.toByte() &&
                payload[1] == 'R'.code.toByte() &&
                payload[2] == 'B'.code.toByte() &&
                payload[3] == '2'.code.toByte()

            val iterations: Int
            val salt: ByteArray
            val iv: ByteArray
            val ciphertext: ByteArray

            if (isTrb2) {
                require(payload.size >= 4 + 4 + SALT_BYTES + IV_BYTES + GCM_TAG_BYTES) {
                    "Invalid backup file"
                }
                iterations = ByteBuffer.wrap(payload, 4, 4).int
                require(iterations in MIN_PBKDF2_ITERATIONS..MAX_PBKDF2_ITERATIONS) {
                    "Unsupported backup parameters"
                }
                val saltOffset = 8
                val ivOffset = saltOffset + SALT_BYTES
                val cipherOffset = ivOffset + IV_BYTES
                salt = payload.copyOfRange(saltOffset, ivOffset)
                iv = payload.copyOfRange(ivOffset, cipherOffset)
                ciphertext = payload.copyOfRange(cipherOffset, payload.size)
            } else {
                require(payload.size >= SALT_BYTES + IV_BYTES + GCM_TAG_BYTES) {
                    "Invalid backup file"
                }
                iterations = LEGACY_PBKDF2_ITERATIONS
                salt = payload.copyOfRange(0, SALT_BYTES)
                iv = payload.copyOfRange(SALT_BYTES, SALT_BYTES + IV_BYTES)
                ciphertext = payload.copyOfRange(SALT_BYTES + IV_BYTES, payload.size)
            }

            val secretKey = deriveBackupKey(password, salt, iterations)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
            val plainBytes = cipher.doFinal(ciphertext)
            return String(plainBytes, Charsets.UTF_8)
        }

        private fun deriveBackupKey(password: String, salt: ByteArray, iterations: Int): SecretKeySpec {
            val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            val spec = PBEKeySpec(password.toCharArray(), salt, iterations, 256)
            return try {
                val bytes = factory.generateSecret(spec).encoded
                try {
                    SecretKeySpec(bytes, "AES")
                } finally {
                    bytes.fill(0)
                }
            } finally {
                spec.clearPassword()
            }
        }
    }

    @Synchronized
    fun getOrCreateDatabasePassphrase(): ByteArray {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val existingEnc = prefs.getString(PREF_ENC_PASSPHRASE, null)
        val existingIv = prefs.getString(PREF_PASSPHRASE_IV, null)

        if (existingEnc != null && existingIv != null) {
            return try {
                val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                val iv = Base64.decode(existingIv, Base64.NO_WRAP)
                cipher.init(
                    Cipher.DECRYPT_MODE,
                    getOrCreateKeystoreKey(),
                    GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv)
                )
                cipher.doFinal(Base64.decode(existingEnc, Base64.NO_WRAP))
            } catch (err: Throwable) {
                if (context.getDatabasePath(DB_NAME).exists()) {
                    throw IllegalStateException("Unable to decrypt database passphrase from Android Keystore", err)
                }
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
            .commit()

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

    fun encryptBackup(plainJson: String, password: String): ByteArray =
        encryptBackupPayload(plainJson, password)

    fun decryptBackup(payload: ByteArray, password: String): String =
        decryptBackupPayload(payload, password)

    /**
     * Encrypts arbitrary local bytes (e.g. receipt images/PDFs) using the hardware-backed
     * Android Keystore AES-256-GCM key. Layout: [12B IV][ciphertext + 16B GCM tag].
     */
    fun encryptLocalBytes(plainBytes: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKeystoreKey())
        val ciphertext = cipher.doFinal(plainBytes)
        return ByteBuffer.allocate(IV_BYTES + ciphertext.size)
            .put(cipher.iv)
            .put(ciphertext)
            .array()
    }

    fun decryptLocalBytes(payload: ByteArray): ByteArray {
        require(payload.size >= IV_BYTES + GCM_TAG_BYTES) { "Invalid encrypted payload" }
        val iv = payload.copyOfRange(0, IV_BYTES)
        val ciphertext = payload.copyOfRange(IV_BYTES, payload.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKeystoreKey(), GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
        return cipher.doFinal(ciphertext)
    }

    fun saveAutoBackupPassword(password: String) {
        require(password.length >= 6) { "Auto-backup password must be at least 6 characters" }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKeystoreKey())
        val encrypted = cipher.doFinal(password.toByteArray(Charsets.UTF_8))
        prefs.edit()
            .putString(PREF_AUTO_BACKUP_PWD_ENC, Base64.encodeToString(encrypted, Base64.NO_WRAP))
            .putString(PREF_AUTO_BACKUP_PWD_IV, Base64.encodeToString(cipher.iv, Base64.NO_WRAP))
            .apply()
    }

    fun getAutoBackupPassword(): String? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val enc = prefs.getString(PREF_AUTO_BACKUP_PWD_ENC, null) ?: return null
        val iv = prefs.getString(PREF_AUTO_BACKUP_PWD_IV, null) ?: return null
        return runCatching {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(
                Cipher.DECRYPT_MODE,
                getOrCreateKeystoreKey(),
                GCMParameterSpec(GCM_TAG_LENGTH_BITS, Base64.decode(iv, Base64.NO_WRAP))
            )
            String(cipher.doFinal(Base64.decode(enc, Base64.NO_WRAP)), Charsets.UTF_8)
        }.getOrNull()
    }

    fun hasAutoBackupPassword(): Boolean = !getAutoBackupPassword().isNullOrBlank()

    fun clearAutoBackupPassword() {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .remove(PREF_AUTO_BACKUP_PWD_ENC)
            .remove(PREF_AUTO_BACKUP_PWD_IV)
            .apply()
    }
}
