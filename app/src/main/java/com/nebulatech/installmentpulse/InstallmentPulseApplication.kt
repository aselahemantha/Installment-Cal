package com.nebulatech.installmentpulse

import android.app.Application
import com.nebulatech.installmentpulse.di.AppContainer
import com.nebulatech.installmentpulse.system.DeductionReminderWorker
import com.nebulatech.installmentpulse.system.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class InstallmentPulseApplication : Application() {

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
        }
    }
}
