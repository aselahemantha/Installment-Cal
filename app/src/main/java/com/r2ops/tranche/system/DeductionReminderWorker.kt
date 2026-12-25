package com.r2ops.tranche.system

import android.content.Context
import android.content.SharedPreferences
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.r2ops.tranche.R
import com.r2ops.tranche.TrancheApplication
import com.r2ops.tranche.domain.calculator.ReminderPolicy
import com.r2ops.tranche.domain.util.Formatters
import com.r2ops.tranche.widget.TrancheWidgetUpdater
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.LocalTime
import java.util.concurrent.TimeUnit

class DeductionReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? TrancheApplication ?: return Result.success()
        val container = app.container
        val prefs = container.preferencesRepository.preferencesFlow.first()
        val today = LocalDate.now()

        // Always transition past-due UPCOMING installments to MISSED, even during quiet hours.
        container.repository.markOverdueInstallments(today)

        if (prefs.quietHoursEnabled && isInQuietHours(LocalTime.now().hour, prefs.quietStartHour, prefs.quietEndHour)) {
            runCatching { TrancheWidgetUpdater.updateAll(applicationContext) }
            return Result.success()
        }

        val (cards, plansWithDetails) = container.repository.getAllAllPlansAndCardsForWorker()
        val dedupPrefs = applicationContext.getSharedPreferences(PREFS_DEDUP, Context.MODE_PRIVATE)
        pruneOldDedupEntries(dedupPrefs, today)

        // 1. Check upcoming and overdue plan deductions (at most once per day)
        plansWithDetails.forEach { pwd ->
            val decision = ReminderPolicy.evaluatePlanReminder(
                planWithDetails = pwd,
                reminderDaysBefore = prefs.reminderDaysBefore,
                today = today
            )
            if (decision == null) {
                NotificationHelper.cancelNotification(
                    applicationContext,
                    NotificationHelper.planDeductionNotificationId(pwd.plan.id)
                )
                NotificationHelper.cancelNotification(
                    applicationContext,
                    NotificationHelper.planFinalNotificationId(pwd.plan.id)
                )
            } else {
                val next = pwd.nextUpcomingInstallment
                if (next != null) {
                    val planDedupKey = "plan_${decision.planId}_${decision.installmentId}"
                    if (shouldPostOnceToday(dedupPrefs, planDedupKey, today)) {
                        val dayText = when (decision.daysUntil) {
                            0 -> "today"
                            1 -> "tomorrow"
                            else -> "in ${decision.daysUntil} days"
                        }
                        val amountText = Formatters.formatMoney(next.amount, pwd.card?.currency ?: prefs.defaultCurrency)
                        NotificationHelper.postNotification(
                            context = applicationContext,
                            channelId = NotificationHelper.CHANNEL_REMINDERS,
                            notificationId = NotificationHelper.planDeductionNotificationId(pwd.plan.id),
                            title = "Deduction due $dayText: ${pwd.plan.title}",
                            body = "$amountText on ${pwd.card?.nickname ?: "Card"} (•••• ${pwd.card?.last4 ?: "----"})"
                        )
                        markPostedToday(dedupPrefs, planDedupKey, today)
                    }

                    if (decision.isFinalInstallment) {
                        val finalDedupKey = "final_${decision.planId}_${decision.installmentId}"
                        if (shouldPostOnceToday(dedupPrefs, finalDedupKey, today)) {
                            NotificationHelper.postNotification(
                                context = applicationContext,
                                channelId = NotificationHelper.CHANNEL_REMINDERS,
                                notificationId = NotificationHelper.planFinalNotificationId(pwd.plan.id),
                                title = "Final installment approaching!",
                                body = "${pwd.plan.title} has only 1 payment left (${Formatters.formatShortDate(next.dueDate)})."
                            )
                            markPostedToday(dedupPrefs, finalDedupKey, today)
                        }
                    }
                }
            }

            val overdueDecision = ReminderPolicy.evaluateOverduePlanAlert(
                planWithDetails = pwd,
                today = today
            )
            if (overdueDecision == null) {
                NotificationHelper.cancelNotification(
                    applicationContext,
                    NotificationHelper.planOverdueNotificationId(pwd.plan.id)
                )
            } else {
                val overdueDedupKey = "overdue_${overdueDecision.planId}_${overdueDecision.installmentId}"
                if (shouldPostOnceToday(dedupPrefs, overdueDedupKey, today)) {
                    val daysAgoText = if (overdueDecision.daysOverdue == 1) {
                        applicationContext.getString(R.string.notification_overdue_yesterday)
                    } else {
                        applicationContext.getString(
                            R.string.notification_overdue_days_ago,
                            overdueDecision.daysOverdue
                        )
                    }
                    val amountText = Formatters.formatMoney(
                        overdueDecision.overdueTotalCents,
                        pwd.card?.currency ?: prefs.defaultCurrency
                    )
                    val cardName = pwd.card?.nickname ?: applicationContext.getString(R.string.label_card_fallback)
                    val last4 = pwd.card?.last4 ?: "----"
                    val body = if (overdueDecision.overdueCount == 1) {
                        applicationContext.getString(
                            R.string.notification_overdue_body_single,
                            amountText,
                            daysAgoText,
                            cardName,
                            last4
                        )
                    } else {
                        applicationContext.getString(
                            R.string.notification_overdue_body_multi,
                            overdueDecision.overdueCount,
                            amountText,
                            daysAgoText,
                            cardName,
                            last4
                        )
                    }
                    NotificationHelper.postNotification(
                        context = applicationContext,
                        channelId = NotificationHelper.CHANNEL_ALERTS,
                        notificationId = NotificationHelper.planOverdueNotificationId(pwd.plan.id),
                        title = applicationContext.getString(R.string.notification_overdue_title, pwd.plan.title),
                        body = body
                    )
                    markPostedToday(dedupPrefs, overdueDedupKey, today)
                }
            }
        }

        // 2. Card payment due-date reminders (only if matching statement cycle has unpaid EMIs)
        val plansByCard = plansWithDetails.groupBy { it.plan.cardId }
        cards.forEach { card ->
            val cardPlans = plansByCard[card.id].orEmpty()
            val decision = ReminderPolicy.evaluateCardDueReminder(
                card = card,
                plansForCard = cardPlans,
                reminderDaysBefore = prefs.reminderDaysBefore,
                today = today
            )
            if (decision == null) {
                NotificationHelper.cancelCardReminder(applicationContext, card.id)
                return@forEach
            }

            val cardDedupKey = "card_${decision.cardId}_${decision.dueDate}"
            if (shouldPostOnceToday(dedupPrefs, cardDedupKey, today)) {
                val emiLabel = if (decision.unpaidCount == 1) "1 unpaid EMI" else "${decision.unpaidCount} unpaid EMIs"
                val amountText = Formatters.formatMoney(decision.unpaidTotalCents, card.currency)
                NotificationHelper.postNotification(
                    context = applicationContext,
                    channelId = NotificationHelper.CHANNEL_REMINDERS,
                    notificationId = NotificationHelper.cardDueNotificationId(card.id),
                    title = "Card payment due on ${Formatters.formatOrdinal(card.dueDay)}",
                    body = "${card.nickname} (•••• ${card.last4}): $emiLabel ($amountText) due ${Formatters.formatShortDate(decision.dueDate)}."
                )
                markPostedToday(dedupPrefs, cardDedupKey, today)
            }
        }

        runCatching { TrancheWidgetUpdater.updateAll(applicationContext) }
        return Result.success()
    }

    private fun shouldPostOnceToday(prefs: SharedPreferences, key: String, today: LocalDate): Boolean =
        prefs.getString(key, null) != today.toString()

    private fun markPostedToday(prefs: SharedPreferences, key: String, today: LocalDate) {
        prefs.edit().putString(key, today.toString()).apply()
    }

    private fun pruneOldDedupEntries(prefs: SharedPreferences, today: LocalDate) {
        val cutoff = today.minusDays(14)
        val staleKeys = prefs.all.entries.mapNotNull { (key, value) ->
            val parsed = (value as? String)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            if (parsed == null || parsed.isBefore(cutoff)) key else null
        }
        if (staleKeys.isNotEmpty()) {
            prefs.edit().apply {
                staleKeys.forEach { remove(it) }
                apply()
            }
        }
    }

    companion object {
        private const val WORK_NAME = "tranche_deduction_reminders"
        private const val PREFS_DEDUP = "tranche_reminder_dedup"

        internal fun isInQuietHours(currentHour: Int, startHour: Int, endHour: Int): Boolean {
            return if (startHour <= endHour) {
                currentHour in startHour until endHour
            } else {
                currentHour >= startHour || currentHour < endHour
            }
        }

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
