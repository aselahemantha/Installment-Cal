package com.r2ops.tranche.di

import android.content.Context
import com.r2ops.tranche.data.local.DatabaseSeeder
import com.r2ops.tranche.data.local.TrancheDatabase
import com.r2ops.tranche.data.preferences.UserPreferencesRepository
import com.r2ops.tranche.data.repository.InstallmentRepository
import com.r2ops.tranche.data.security.KeystorePassphraseProvider
import com.r2ops.tranche.data.security.ReceiptStorageManager
import com.r2ops.tranche.system.NotificationHelper
import com.r2ops.tranche.widget.TrancheWidgetUpdater

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val passphraseProvider = KeystorePassphraseProvider(appContext)
    val receiptStorageManager = ReceiptStorageManager(appContext, passphraseProvider)
    val database: TrancheDatabase = TrancheDatabase.create(appContext, passphraseProvider)
    val repository: InstallmentRepository = InstallmentRepository(
        db = database,
        onDataChanged = { TrancheWidgetUpdater.requestUpdate(appContext) },
        onRemindersInvalidated = { planIds, cardIds ->
            planIds.forEach { NotificationHelper.cancelPlanReminders(appContext, it) }
            cardIds.forEach { NotificationHelper.cancelCardReminder(appContext, it) }
        },
        onReceiptCleanup = { receiptStorageManager.deleteReceiptFile(it) },
        onClearAllReceipts = { receiptStorageManager.deleteAllReceipts() }
    )
    val preferencesRepository: UserPreferencesRepository = UserPreferencesRepository(appContext) {
        TrancheWidgetUpdater.requestUpdate(appContext)
    }

    suspend fun ensureSeeded() {
        DatabaseSeeder.seedIfEmpty(database)
        repository.markOverdueInstallments()
        runCatching { TrancheWidgetUpdater.updateAll(appContext) }
    }
}
