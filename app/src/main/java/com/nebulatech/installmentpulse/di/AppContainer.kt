package com.nebulatech.installmentpulse.di

import android.content.Context
import com.nebulatech.installmentpulse.data.local.DatabaseSeeder
import com.nebulatech.installmentpulse.data.local.InstallmentPulseDatabase
import com.nebulatech.installmentpulse.data.preferences.UserPreferencesRepository
import com.nebulatech.installmentpulse.data.repository.InstallmentRepository
import com.nebulatech.installmentpulse.data.security.KeystorePassphraseProvider

class AppContainer(context: Context) {
    val passphraseProvider = KeystorePassphraseProvider(context)
    val database: InstallmentPulseDatabase = InstallmentPulseDatabase.create(context, passphraseProvider)
    val repository: InstallmentRepository = InstallmentRepository(database)
    val preferencesRepository: UserPreferencesRepository = UserPreferencesRepository(context)

    suspend fun ensureSeeded() {
        DatabaseSeeder.seedIfEmpty(database)
    }
}
