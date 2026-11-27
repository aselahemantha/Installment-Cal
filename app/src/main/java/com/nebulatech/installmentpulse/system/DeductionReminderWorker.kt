package com.nebulatech.installmentpulse.system

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.nebulatech.installmentpulse.InstallmentPulseApplication
import com.nebulatech.installmentpulse.domain.model.InstallmentStatus
import com.nebulatech.installmentpulse.domain.model.PlanStatus
import com.nebulatech.installmentpulse.domain.util.Formatters
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit
import java.util.concurrent.TimeUnit

class DeductionReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? InstallmentPulseApplication ?: return Result.success()
        val container = app.container
        val prefs = container.preferencesRepository.preferencesFlow.first()

        if (prefs.quietHoursEnabled && isInQuietHours(prefs.quietStartHour, prefs.quietEndHour)) {
            return Result.success()
        }

        val (cards, plansWithDetails) = container.repository.getAllAllPlansAndCardsForWorker()
        val today = LocalDate.now()

        // 1. Check upcoming deductions within reminderDaysBefore
        plansWithDetails
            .filter { it.plan.status == PlanStatus.ACTIVE }
            .forEach { pwd ->
                val next = pwd.nextUpcomingInstallment ?: return@forEach
                val daysUntil = ChronoUnit.DAYS.between(today, next.dueDate).toInt()
                if (daysUntil in 0..prefs.reminderDaysBefore) {
                    val dayText = when (daysUntil) {
                        0 -> "today"
                        1 -> "tomorrow"
                        else -> "in $daysUntil days"
                    }
                    val amountText = Formatters.formatMoney(next.amount, pwd.card?.currency ?: prefs.defaultCurrency)
                    NotificationHelper.postNotification(
                        context = applicationContext,
                        channelId = NotificationHelper.CHANNEL_REMINDERS,
                        notificationId = 1000 + pwd.plan.id.toInt(),
                        title = "Deduction due $dayText: ${pwd.plan.title}",
                        body = "$amountText on ${pwd.card?.nickname ?: "Card"} (•••• ${pwd.card?.last4 ?: "----"})"
                    )
                }

                // Final installment notice
                if (pwd.remainingCount == 1 && next.status == InstallmentStatus.UPCOMING && daysUntil in 0..3) {
                    NotificationHelper.postNotification(
                        context = applicationContext,
                        channelId = NotificationHelper.CHANNEL_REMINDERS,
                        notificationId = 2000 + pwd.plan.id.toInt(),
                        title = "Final installment approaching!",
                        body = "${pwd.plan.title} has only 1 payment left (${Formatters.formatShortDate(next.dueDate)})."
                    )
                }
            }

        // 2. Card payment due-date reminders
        cards.filter { !it.archived }.forEach { card ->
            val currentMonthDue = runCatching {
                today.withDayOfMonth(card.dueDay.coerceAtMost(today.lengthOfMonth()))
            }.getOrNull() ?: return@forEach
            val targetDate = if (currentMonthDue.isBefore(today)) {
                val nextMonth = today.plusMonths(1)
                nextMonth.withDayOfMonth(card.dueDay.coerceAtMost(nextMonth.lengthOfMonth()))
            } else {
                currentMonthDue
            }
            val daysUntilDue = ChronoUnit.DAYS.between(today, targetDate).toInt()
            if (daysUntilDue in 0..prefs.reminderDaysBefore) {
                NotificationHelper.postNotification(
                    context = applicationContext,
                    channelId = NotificationHelper.CHANNEL_REMINDERS,
                    notificationId = 3000 + card.id.toInt(),
                    title = "Card payment due on ${Formatters.formatOrdinal(card.dueDay)}",
                    body = "${card.nickname} (•••• ${card.last4}) statement payment due ${Formatters.formatShortDate(targetDate)}."
                )
            }
        }

        return Result.success()
    }

    private fun isInQuietHours(startHour: Int, endHour: Int): Boolean {
        val currentHour = LocalTime.now().hour
        return if (startHour <= endHour) {
            currentHour in startHour until endHour
        } else {
            currentHour >= startHour || currentHour < endHour
        }
    }

    companion object {
        private const val WORK_NAME = "installment_pulse_deduction_reminders"

        fun schedulePeriodic(context: Context) {
            val request = PeriodicWorkRequestBuilder<DeductionReminderWorker>(12, TimeUnit.HOURS)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
