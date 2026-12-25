package com.r2ops.tranche.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.r2ops.tranche.TrancheApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate

class NotificationActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, -1)
        if (notificationId >= 0) {
            NotificationHelper.cancelNotification(context, notificationId)
        }

        when (intent.action) {
            ACTION_MARK_PAID -> {
                val installmentId = intent.getLongExtra(EXTRA_INSTALLMENT_ID, -1L)
                val app = context.applicationContext as? TrancheApplication ?: return
                if (installmentId <= 0L) return

                val pendingResult = goAsync()
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    try {
                        app.container.repository.setInstallmentPaid(installmentId, paid = true)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
            ACTION_SNOOZE_ONE_DAY -> {
                val snoozeKey = intent.getStringExtra(EXTRA_SNOOZE_KEY)
                if (!snoozeKey.isNullOrBlank()) {
                    DeductionReminderWorker.recordSnooze(
                        context = context,
                        dedupKey = snoozeKey,
                        untilDate = LocalDate.now().plusDays(1)
                    )
                    DeductionReminderWorker.scheduleOneShotSnoozeCheck(context)
                }
            }
        }
    }

    companion object {
        const val ACTION_MARK_PAID = "com.r2ops.tranche.action.MARK_INSTALLMENT_PAID"
        const val ACTION_SNOOZE_ONE_DAY = "com.r2ops.tranche.action.SNOOZE_REMINDER_ONE_DAY"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
        const val EXTRA_PLAN_ID = "extra_plan_id"
        const val EXTRA_INSTALLMENT_ID = "extra_installment_id"
        const val EXTRA_SNOOZE_KEY = "extra_snooze_key"
    }
}
