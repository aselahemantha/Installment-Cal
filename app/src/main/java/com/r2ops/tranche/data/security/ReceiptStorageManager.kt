package com.r2ops.tranche.data.security

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

data class SavedReceiptMeta(
    val fileName: String,
    val mimeType: String,
    val displayName: String
)

class ReceiptStorageManager(
    private val context: Context,
    private val passphraseProvider: KeystorePassphraseProvider
) {
    private val storageDir: File
        get() = File(context.filesDir, "encrypted_receipts").apply { if (!exists()) mkdirs() }

    private val previewCacheDir: File
        get() = File(context.cacheDir, "receipt_preview").apply { if (!exists()) mkdirs() }

    suspend fun saveEncryptedReceipt(sourceUri: Uri, planId: Long): SavedReceiptMeta =
        withContext(Dispatchers.IO) {
            val mimeType = context.contentResolver.getType(sourceUri) ?: "application/octet-stream"
            val displayName = queryDisplayName(sourceUri) ?: "receipt_${planId}"
            val rawBytes = context.contentResolver.openInputStream(sourceUri)?.use { input ->
                val bytes = input.readBytes()
                require(bytes.isNotEmpty()) { "Selected file is empty" }
                require(bytes.size <= MAX_RECEIPT_BYTES) { "Receipt exceeds 15 MB limit" }
                bytes
            } ?: error("Unable to read selected file")

            val encrypted = passphraseProvider.encryptLocalBytes(rawBytes)
            val fileName = "receipt_${planId}_${UUID.randomUUID()}.enc"
            File(storageDir, fileName).writeBytes(encrypted)

            SavedReceiptMeta(
                fileName = fileName,
                mimeType = mimeType,
                displayName = displayName
            )
        }

    suspend fun decryptReceiptToShareableUri(fileName: String, displayName: String?): Uri =
        withContext(Dispatchers.IO) {
            val safeSourceName = File(fileName).name
            val encryptedFile = File(storageDir, safeSourceName)
            require(encryptedFile.exists()) { "Receipt file not found" }

            val decrypted = passphraseProvider.decryptLocalBytes(encryptedFile.readBytes())
            val sanitizedDisplay = (displayName ?: "receipt")
                .replace(Regex("[^A-Za-z0-9._-]"), "_")
                .ifBlank { "receipt" }
            val targetFile = File(previewCacheDir, sanitizedDisplay)
            targetFile.writeBytes(decrypted)

            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                targetFile
            )
        }

    fun deleteReceiptFile(fileName: String?) {
        if (fileName.isNullOrBlank()) return
        val safeName = File(fileName).name
        runCatching {
            File(storageDir, safeName).delete()
        }
    }

    fun deleteAllReceipts() {
        runCatching {
            storageDir.listFiles()?.forEach { it.delete() }
            previewCacheDir.listFiles()?.forEach { it.delete() }
        }
    }

    private fun queryDisplayName(uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) cursor.getString(idx) else null
            } else {
                null
            }
        }
    }.getOrNull()

    companion object {
        private const val MAX_RECEIPT_BYTES = 15 * 1024 * 1024
    }
}
