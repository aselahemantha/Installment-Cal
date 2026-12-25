package com.r2ops.tranche.system

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.r2ops.tranche.TrancheApplication
import com.r2ops.tranche.di.AppContainer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit

class AutoBackupWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? TrancheApplication ?: return Result.success()
        val outcome = performBackup(applicationContext, app.container)
        return if (outcome.isSuccess) Result.success() else Result.retry()
    }

    companion object {
        private const val WORK_NAME = "tranche_weekly_auto_backup"
        private const val BACKUP_PREFIX = "tranche_auto_backup_"
        private const val BACKUP_EXT = ".trb"
        const val MAX_RETAINED_BACKUPS = 4

        private val fileStampFormatter = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")

        suspend fun performBackup(context: Context, container: AppContainer): kotlin.Result<String> =
            withContext(Dispatchers.IO) {
                val prefs = container.preferencesRepository.preferencesFlow.first()
                val treeUriStr = prefs.autoBackupTreeUri
                if (treeUriStr.isNullOrBlank()) {
                    return@withContext kotlin.Result.failure(IllegalStateException("No backup folder configured"))
                }
                val password = container.passphraseProvider.getAutoBackupPassword()
                if (password.isNullOrBlank()) {
                    container.preferencesRepository.recordAutoBackupResult(
                        epochMs = System.currentTimeMillis(),
                        status = "Missing backup password"
                    )
                    return@withContext kotlin.Result.failure(IllegalStateException("Missing auto-backup password"))
                }

                runCatching {
                    val treeUri = Uri.parse(treeUriStr)
                    val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
                    val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, rootDocId)

                    val json = container.repository.exportBackupJson()
                    val encrypted = container.passphraseProvider.encryptBackup(json, password)
                    val fileName = "$BACKUP_PREFIX${LocalDateTime.now().format(fileStampFormatter)}$BACKUP_EXT"

                    val createdUri = DocumentsContract.createDocument(
                        context.contentResolver,
                        parentDocUri,
                        "application/octet-stream",
                        fileName
                    ) ?: error("Could not create backup file in selected folder")

                    context.contentResolver.openOutputStream(createdUri)?.use { out ->
                        out.write(encrypted)
                    } ?: error("Could not write backup file")

                    pruneOldBackups(context, treeUri, rootDocId)
                    container.preferencesRepository.recordAutoBackupResult(
                        epochMs = System.currentTimeMillis(),
                        status = "OK"
                    )
                    fileName
                }.onFailure { err ->
                    container.preferencesRepository.recordAutoBackupResult(
                        epochMs = System.currentTimeMillis(),
                        status = "Failed: ${err.message?.take(60) ?: "error"}"
                    )
                }
            }

        private fun pruneOldBackups(context: Context, treeUri: Uri, rootDocId: String) {
            runCatching {
                val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, rootDocId)
                val projection = arrayOf(
                    DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                    DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                    DocumentsContract.Document.COLUMN_LAST_MODIFIED
                )
                val backups = mutableListOf<Triple<String, String, Long>>()
                context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                    val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                    val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                    val modIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)
                    while (cursor.moveToNext()) {
                        val docId = if (idIdx >= 0) cursor.getString(idIdx) else continue
                        val name = if (nameIdx >= 0) cursor.getString(nameIdx) else continue
                        val lastMod = if (modIdx >= 0) cursor.getLong(modIdx) else 0L
                        if (name.startsWith(BACKUP_PREFIX) && name.endsWith(BACKUP_EXT)) {
                            backups.add(Triple(docId, name, lastMod))
                        }
                    }
                }
                val toDelete = backups
                    .sortedWith(compareByDescending<Triple<String, String, Long>> { it.third }.thenByDescending { it.second })
                    .drop(MAX_RETAINED_BACKUPS)
                toDelete.forEach { (docId, _, _) ->
                    val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                    runCatching { DocumentsContract.deleteDocument(context.contentResolver, docUri) }
                }
            }
        }

        fun resolveFolderLabel(treeUri: Uri): String {
            val docId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull().orEmpty()
            return docId.substringAfter(':').substringAfterLast('/').ifBlank { "Selected folder" }
        }

        fun scheduleWeekly(context: Context) {
            val request = PeriodicWorkRequestBuilder<AutoBackupWorker>(7, TimeUnit.DAYS)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        }

        fun cancelScheduled(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }
    }
}
