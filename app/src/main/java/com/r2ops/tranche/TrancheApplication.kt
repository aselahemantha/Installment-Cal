package com.r2ops.tranche

import android.app.Application
import com.r2ops.tranche.di.AppContainer
import com.r2ops.tranche.system.AutoBackupWorker
import com.r2ops.tranche.system.DeductionReminderWorker
import com.r2ops.tranche.system.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class TrancheApplication : Application() {

    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        NotificationHelper.createChannels(this)
        DeductionReminderWorker.schedulePeriodic(this)
        appScope.launch {
            container.ensureSeeded()
            val prefs = container.preferencesRepository.preferencesFlow.first()
            if (prefs.autoBackupEnabled && !prefs.autoBackupTreeUri.isNullOrBlank()) {
                AutoBackupWorker.scheduleWeekly(this@TrancheApplication)
            }
        }
    }
}
