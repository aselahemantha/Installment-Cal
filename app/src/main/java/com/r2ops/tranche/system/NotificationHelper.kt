package com.r2ops.tranche.system

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.r2ops.tranche.MainActivity
import com.r2ops.tranche.R
import com.r2ops.tranche.ui.navigation.AppDeepLink

data class PlanNotificationActionSpec(
    val planId: Long,
    val installmentId: Long,
    val snoozeKey: String
)

object NotificationHelper {
    const val CHANNEL_REMINDERS = "reminders"
    const val CHANNEL_DETECTED = "detected_transactions"
    const val CHANNEL_ALERTS = "alerts"

    fun planDeductionNotificationId(planId: Long): Int = 1000 + planId.toInt()
    fun planFinalNotificationId(planId: Long): Int = 2000 + planId.toInt()
    fun cardDueNotificationId(cardId: Long): Int = 3000 + cardId.toInt()
    fun planOverdueNotificationId(planId: Long): Int = 4000 + planId.toInt()
    fun planProtectionNotificationId(planId: Long, isWarranty: Boolean): Int =
        (if (isWarranty) 6000 else 5500) + planId.toInt()

    fun cancelNotification(context: Context, notificationId: Int) {
        NotificationManagerCompat.from(context).cancel(notificationId)
    }

    fun cancelPlanReminders(context: Context, planId: Long) {
        val manager = NotificationManagerCompat.from(context)
        manager.cancel(planDeductionNotificationId(planId))
        manager.cancel(planFinalNotificationId(planId))
        manager.cancel(planOverdueNotificationId(planId))
    }

    fun cancelCardReminder(context: Context, cardId: Long) {
        NotificationManagerCompat.from(context).cancel(cardDueNotificationId(cardId))
    }

    fun createChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val channels = listOf(
            NotificationChannel(
                CHANNEL_REMINDERS,
                "Deduction Reminders",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Upcoming installment deduction and card due-date reminders"
            },
            NotificationChannel(
                CHANNEL_DETECTED,
                "Detected Transactions",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Auto-matched deductions and conversion alerts"
            },
            NotificationChannel(
                CHANNEL_ALERTS,
                "Review Queue & Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Unrecognized bank messages, amount mismatches, and missed deductions"
            }
        )
        channels.forEach { manager.createNotificationChannel(it) }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun postNotification(
        context: Context,
        channelId: String,
        notificationId: Int,
        title: String,
        body: String,
        deepLink: AppDeepLink? = null,
        planActionSpec: PlanNotificationActionSpec? = null
    ) {
        if (!hasNotificationPermission(context)) return

        val intent = if (deepLink != null) {
            AppDeepLink.toLaunchIntent(context, deepLink)
        } else {
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_tranche)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        if (planActionSpec != null) {
            val markPaidIntent = Intent(context, NotificationActionReceiver::class.java).apply {
                action = NotificationActionReceiver.ACTION_MARK_PAID
                putExtra(NotificationActionReceiver.EXTRA_NOTIFICATION_ID, notificationId)
                putExtra(NotificationActionReceiver.EXTRA_PLAN_ID, planActionSpec.planId)
                putExtra(NotificationActionReceiver.EXTRA_INSTALLMENT_ID, planActionSpec.installmentId)
            }
            val markPaidPendingIntent = PendingIntent.getBroadcast(
                context,
                notificationId * 10 + 1,
                markPaidIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(
                0,
                context.getString(R.string.notification_action_mark_paid),
                markPaidPendingIntent
            )

            val snoozeIntent = Intent(context, NotificationActionReceiver::class.java).apply {
                action = NotificationActionReceiver.ACTION_SNOOZE_ONE_DAY
                putExtra(NotificationActionReceiver.EXTRA_NOTIFICATION_ID, notificationId)
                putExtra(NotificationActionReceiver.EXTRA_PLAN_ID, planActionSpec.planId)
                putExtra(NotificationActionReceiver.EXTRA_INSTALLMENT_ID, planActionSpec.installmentId)
                putExtra(NotificationActionReceiver.EXTRA_SNOOZE_KEY, planActionSpec.snoozeKey)
            }
            val snoozePendingIntent = PendingIntent.getBroadcast(
                context,
                notificationId * 10 + 2,
                snoozeIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(
                0,
                context.getString(R.string.notification_action_snooze_1d),
                snoozePendingIntent
            )
        }

        val notification = builder.build()

        try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        } catch (_: SecurityException) {
            // Permission may be revoked concurrently on Android 13+
        }
    }
}
