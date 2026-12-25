package com.r2ops.tranche.domain.export

import com.r2ops.tranche.domain.model.InstallmentStatus
import com.r2ops.tranche.domain.model.PlanStatus
import com.r2ops.tranche.domain.model.PlanWithDetails
import com.r2ops.tranche.domain.util.Formatters
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/**
 * Pure Kotlin RFC 5545 iCalendar (.ics) exporter for unpaid installment due dates,
 * warranty expirations, and return-window deadlines.
 */
object IcsCalendarExporter {

    private val basicDateFormatter = DateTimeFormatter.ofPattern("yyyyMMdd")
    private val utcTimestampFormatter = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'")
        .withZone(ZoneOffset.UTC)

    fun generateIcs(
        plansWithDetails: List<PlanWithDetails>,
        defaultCurrency: String,
        generatedAt: Instant = Instant.now()
    ): String {
        val dtStamp = utcTimestampFormatter.format(generatedAt)
        val lines = mutableListOf<String>()
        lines.add("BEGIN:VCALENDAR")
        lines.add("VERSION:2.0")
        lines.add("PRODID:-//InstallmentPulse//Tranche//EN")
        lines.add("CALSCALE:GREGORIAN")
        lines.add("METHOD:PUBLISH")
        lines.add("X-WR-CALNAME:Tranche Installments")

        plansWithDetails.forEach { pwd ->
            val plan = pwd.plan
            val currency = pwd.card?.currency?.ifBlank { null } ?: defaultCurrency
            val cardLabel = pwd.card?.let { "${it.nickname} (•••• ${it.last4})" } ?: "Card"

            if (plan.status == PlanStatus.ACTIVE) {
                pwd.installments
                    .filter { it.status != InstallmentStatus.PAID }
                    .forEach { inst ->
                        val amountText = Formatters.formatMoney(inst.amount, currency)
                        val summary = escapeText("EMI Due: ${plan.title} ($amountText)")
                        val description = escapeText(
                            "Installment ${inst.number}/${pwd.totalCount} on $cardLabel" +
                                (plan.merchant?.let { "\nMerchant: $it" } ?: "")
                        )
                        addAllDayEvent(
                            lines = lines,
                            uid = "tranche-inst-${plan.id}-${inst.id}@r2ops.tranche",
                            dtStamp = dtStamp,
                            date = inst.dueDate,
                            summary = summary,
                            description = description,
                            alarmTrigger = "-P1D"
                        )
                    }
            }

            if (plan.status != PlanStatus.FORECLOSED) {
                plan.returnWindowDate?.let { retDate ->
                    addAllDayEvent(
                        lines = lines,
                        uid = "tranche-return-${plan.id}@r2ops.tranche",
                        dtStamp = dtStamp,
                        date = retDate,
                        summary = escapeText("Return Window Ends: ${plan.title}"),
                        description = escapeText("Last day to return ${plan.title} ($cardLabel)."),
                        alarmTrigger = "-P2D"
                    )
                }

                plan.warrantyExpiryDate?.let { warDate ->
                    addAllDayEvent(
                        lines = lines,
                        uid = "tranche-warranty-${plan.id}@r2ops.tranche",
                        dtStamp = dtStamp,
                        date = warDate,
                        summary = escapeText("Warranty Expires: ${plan.title}"),
                        description = escapeText("Warranty coverage ends for ${plan.title} ($cardLabel)."),
                        alarmTrigger = "-P7D"
                    )
                }
            }
        }

        lines.add("END:VCALENDAR")
        return lines.joinToString(separator = "\r\n", postfix = "\r\n")
    }

    private fun addAllDayEvent(
        lines: MutableList<String>,
        uid: String,
        dtStamp: String,
        date: LocalDate,
        summary: String,
        description: String,
        alarmTrigger: String
    ) {
        val dtStart = date.format(basicDateFormatter)
        val dtEnd = date.plusDays(1).format(basicDateFormatter)
        lines.add("BEGIN:VEVENT")
        lines.add("UID:$uid")
        lines.add("DTSTAMP:$dtStamp")
        lines.add("DTSTART;VALUE=DATE:$dtStart")
        lines.add("DTEND;VALUE=DATE:$dtEnd")
        lines.add("SUMMARY:$summary")
        lines.add("DESCRIPTION:$description")
        lines.add("BEGIN:VALARM")
        lines.add("ACTION:DISPLAY")
        lines.add("DESCRIPTION:$summary")
        lines.add("TRIGGER:$alarmTrigger")
        lines.add("END:VALARM")
        lines.add("END:VEVENT")
    }

    internal fun escapeText(value: String): String =
        value
            .replace("\\", "\\\\")
            .replace("\r\n", "\\n")
            .replace("\n", "\\n")
            .replace(",", "\\,")
            .replace(";", "\\;")
}
