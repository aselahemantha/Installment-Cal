package com.r2ops.tranche.di

import android.content.Context
import com.r2ops.tranche.data.local.DatabaseSeeder
import com.r2ops.tranche.data.local.TrancheDatabase
import com.r2ops.tranche.data.preferences.UserPreferencesRepository
import com.r2ops.tranche.data.repository.InstallmentRepository
import com.r2ops.tranche.data.security.KeystorePassphraseProvider

class AppContainer(context: Context) {
    val passphraseProvider = KeystorePassphraseProvider(context)
    val database: TrancheDatabase = TrancheDatabase.create(context, passphraseProvider)
    val repository: InstallmentRepository = InstallmentRepository(database)
    val preferencesRepository: UserPreferencesRepository = UserPreferencesRepository(context)

    suspend fun ensureSeeded() {
        DatabaseSeeder.seedIfEmpty(database)
    }
}
