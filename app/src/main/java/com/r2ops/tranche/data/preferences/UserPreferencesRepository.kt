package com.r2ops.tranche.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.r2ops.tranche.domain.model.AppThemeMode
import com.r2ops.tranche.domain.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "tranche_user_prefs")

class UserPreferencesRepository(
    private val context: Context,
    private val onPrefsChanged: () -> Unit = {}
) {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val USER_NAME = stringPreferencesKey("user_name")
        val REMINDER_DAYS_BEFORE = intPreferencesKey("reminder_days_before")
        val QUIET_HOURS_ENABLED = booleanPreferencesKey("quiet_hours_enabled")
        val QUIET_START_HOUR = intPreferencesKey("quiet_start_hour")
        val QUIET_END_HOUR = intPreferencesKey("quiet_end_hour")
        val BIOMETRIC_LOCK_ENABLED = booleanPreferencesKey("biometric_lock_enabled")
        val FLAG_SECURE_ENABLED = booleanPreferencesKey("flag_secure_enabled")
        val AUTO_DETECTION_ENABLED = booleanPreferencesKey("auto_detection_enabled")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR_ENABLED = booleanPreferencesKey("dynamic_color_enabled")
        val DEFAULT_CURRENCY = stringPreferencesKey("default_currency")
        val APP_ACCENT_ARGB = intPreferencesKey("app_accent_argb")
        val MONTHLY_BUDGET_CAP_CENTS = longPreferencesKey("monthly_budget_cap_cents")
        val AUTO_BACKUP_ENABLED = booleanPreferencesKey("auto_backup_enabled")
        val AUTO_BACKUP_TREE_URI = stringPreferencesKey("auto_backup_tree_uri")
        val AUTO_BACKUP_FOLDER_LABEL = stringPreferencesKey("auto_backup_folder_label")
        val AUTO_BACKUP_LAST_RUN_MS = longPreferencesKey("auto_backup_last_run_ms")
        val AUTO_BACKUP_LAST_STATUS = stringPreferencesKey("auto_backup_last_status")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            userName = prefs[Keys.USER_NAME] ?: "",
            reminderDaysBefore = prefs[Keys.REMINDER_DAYS_BEFORE] ?: 2,
            quietHoursEnabled = prefs[Keys.QUIET_HOURS_ENABLED] ?: false,
            quietStartHour = prefs[Keys.QUIET_START_HOUR] ?: 22,
            quietEndHour = prefs[Keys.QUIET_END_HOUR] ?: 7,
            biometricLockEnabled = prefs[Keys.BIOMETRIC_LOCK_ENABLED] ?: false,
            flagSecureEnabled = prefs[Keys.FLAG_SECURE_ENABLED] ?: false,
            autoDetectionEnabled = prefs[Keys.AUTO_DETECTION_ENABLED] ?: false,
            themeMode = prefs[Keys.THEME_MODE]?.let {
                runCatching { AppThemeMode.valueOf(it) }.getOrNull()
            } ?: AppThemeMode.SYSTEM,
            dynamicColorEnabled = prefs[Keys.DYNAMIC_COLOR_ENABLED] ?: false,
            defaultCurrency = prefs[Keys.DEFAULT_CURRENCY] ?: "USD",
            appAccentArgb = prefs[Keys.APP_ACCENT_ARGB],
            monthlyBudgetCapCents = prefs[Keys.MONTHLY_BUDGET_CAP_CENTS],
            autoBackupEnabled = prefs[Keys.AUTO_BACKUP_ENABLED] ?: false,
            autoBackupTreeUri = prefs[Keys.AUTO_BACKUP_TREE_URI],
            autoBackupFolderLabel = prefs[Keys.AUTO_BACKUP_FOLDER_LABEL],
            autoBackupLastRunEpochMs = prefs[Keys.AUTO_BACKUP_LAST_RUN_MS],
            autoBackupLastStatus = prefs[Keys.AUTO_BACKUP_LAST_STATUS]
        )
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setUserName(name: String) {
        context.dataStore.edit { it[Keys.USER_NAME] = name.trim() }
    }

    suspend fun setReminderDaysBefore(days: Int) {
        context.dataStore.edit { it[Keys.REMINDER_DAYS_BEFORE] = days.coerceIn(0, 14) }
    }

    suspend fun setQuietHoursEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.QUIET_HOURS_ENABLED] = enabled }
    }

    suspend fun setQuietHoursRange(startHour: Int, endHour: Int) {
        context.dataStore.edit {
            it[Keys.QUIET_START_HOUR] = startHour.coerceIn(0, 23)
            it[Keys.QUIET_END_HOUR] = endHour.coerceIn(0, 23)
        }
    }

    suspend fun setBiometricLockEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BIOMETRIC_LOCK_ENABLED] = enabled }
    }

    suspend fun setFlagSecureEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.FLAG_SECURE_ENABLED] = enabled }
    }

    suspend fun setAutoDetectionEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_DETECTION_ENABLED] = enabled }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
        onPrefsChanged()
    }

    suspend fun setDynamicColorEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DYNAMIC_COLOR_ENABLED] = enabled }
    }

    suspend fun setDefaultCurrency(currency: String) {
        context.dataStore.edit { it[Keys.DEFAULT_CURRENCY] = currency }
        onPrefsChanged()
    }

    suspend fun setAppAccentArgb(argb: Int?) {
        context.dataStore.edit { prefs ->
            if (argb == null) {
                prefs.remove(Keys.APP_ACCENT_ARGB)
            } else {
                prefs[Keys.APP_ACCENT_ARGB] = argb
            }
        }
        onPrefsChanged()
    }

    suspend fun setMonthlyBudgetCapCents(capCents: Long?) {
        context.dataStore.edit { prefs ->
            if (capCents == null || capCents <= 0L) {
                prefs.remove(Keys.MONTHLY_BUDGET_CAP_CENTS)
            } else {
                prefs[Keys.MONTHLY_BUDGET_CAP_CENTS] = capCents
            }
        }
    }

    suspend fun setAutoBackupConfig(
        enabled: Boolean,
        treeUri: String?,
        folderLabel: String?
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.AUTO_BACKUP_ENABLED] = enabled
            if (treeUri.isNullOrBlank()) {
                prefs.remove(Keys.AUTO_BACKUP_TREE_URI)
            } else {
                prefs[Keys.AUTO_BACKUP_TREE_URI] = treeUri
            }
            if (folderLabel.isNullOrBlank()) {
                prefs.remove(Keys.AUTO_BACKUP_FOLDER_LABEL)
            } else {
                prefs[Keys.AUTO_BACKUP_FOLDER_LABEL] = folderLabel
            }
        }
    }

    suspend fun setAutoBackupEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.AUTO_BACKUP_ENABLED] = enabled
        }
    }

    suspend fun recordAutoBackupResult(epochMs: Long, status: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.AUTO_BACKUP_LAST_RUN_MS] = epochMs
            prefs[Keys.AUTO_BACKUP_LAST_STATUS] = status
        }
    }

    suspend fun clearAutoBackupConfig() {
        context.dataStore.edit { prefs ->
            prefs[Keys.AUTO_BACKUP_ENABLED] = false
            prefs.remove(Keys.AUTO_BACKUP_TREE_URI)
            prefs.remove(Keys.AUTO_BACKUP_FOLDER_LABEL)
            prefs.remove(Keys.AUTO_BACKUP_LAST_RUN_MS)
            prefs.remove(Keys.AUTO_BACKUP_LAST_STATUS)
        }
    }
}
