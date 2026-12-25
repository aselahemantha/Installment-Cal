package com.r2ops.tranche.system

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.r2ops.tranche.TrancheApplication
import com.r2ops.tranche.domain.model.MessageSource
import com.r2ops.tranche.domain.model.ReviewStatus
import com.r2ops.tranche.ui.navigation.AppDeepLink
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.Instant

class BankNotificationListenerService : NotificationListenerService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val notification = sbn?.notification ?: return
        val pkg = sbn.packageName ?: return
        if (pkg == packageName) return

        val extras = notification.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = (extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
            ?: extras.getCharSequence(Notification.EXTRA_TEXT))?.toString().orEmpty()

        val combined = "$title $text".trim()
        if (combined.length < 12) return

        // Filter on-device for plausible financial/installment notifications
        val financialHints = listOf(
            "installment", "emi", "epp", "plan it", "my chase plan",
            "card", "ending", "deduct", "statement", "payment",
            "converted", "split", "lkr", "rs.",
            "chase", "citi", "amex", "visa", "mastercard"
        )
        val lower = combined.lowercase()
        if (financialHints.none { it in lower }) return

        val app = applicationContext as? TrancheApplication ?: return
        scope.launch {
            runCatching {
                val prefs = app.container.preferencesRepository.preferencesFlow.first()
                if (!prefs.autoDetectionEnabled) return@launch

                val sender = title.ifBlank { pkg.substringAfterLast('.') }
                val result = app.container.repository.ingestMessage(
                    source = MessageSource.NOTIFICATION,
                    sender = sender,
                    body = text.ifBlank { combined },
                    receivedAt = Instant.ofEpochMilli(sbn.postTime)
                )

                if (result.reviewStatus == ReviewStatus.PENDING) {
                    NotificationHelper.postNotification(
                        context = applicationContext,
                        channelId = NotificationHelper.CHANNEL_ALERTS,
                        notificationId = 4000 + result.id.toInt(),
                        title = "Review detected bank message",
                        body = "Tap to confirm ${result.sender} message for card ${result.extractedLast4 ?: "----"}.",
                        deepLink = AppDeepLink.ReviewQueue
                    )
                } else if (result.reviewStatus == ReviewStatus.AUTO_MATCHED) {
                    NotificationHelper.postNotification(
                        context = applicationContext,
                        channelId = NotificationHelper.CHANNEL_DETECTED,
                        notificationId = 5000 + result.id.toInt(),
                        title = "Installment deduction matched",
                        body = "Matched ${result.sender} alert automatically."
                    )
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()
    }

    companion object {
        fun isEnabled(context: Context): Boolean {
            val enabledListeners = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners"
            ) ?: return false
            val component = ComponentName(context, BankNotificationListenerService::class.java)
            return enabledListeners.contains(component.flattenToString()) ||
                enabledListeners.contains(component.flattenToShortString())
        }
    }
}
