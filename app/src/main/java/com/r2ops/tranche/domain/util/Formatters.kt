package com.r2ops.tranche.domain.util

import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Currency
import java.util.Locale
import kotlin.math.abs

object Formatters {

    private val shortDateFormatter = DateTimeFormatter.ofPattern("MMM dd", Locale.getDefault())
    private val fullDateFormatter = DateTimeFormatter.ofPattern("MMM dd, yyyy", Locale.getDefault())
    private val monthYearFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())
    private val shortMonthYearFormatter = DateTimeFormatter.ofPattern("MMM yyyy", Locale.getDefault())
    private val dateTimeFormatter = DateTimeFormatter.ofPattern("MMM dd, hh:mm a", Locale.getDefault())
    private val hourFormatter = DateTimeFormatter.ofPattern("h a", Locale.US)

    fun formatMoney(
        cents: Long,
        currencyCode: String = "USD",
        showCents: Boolean = true
    ): String {
        val formatter = NumberFormat.getCurrencyInstance(Locale.US).apply {
            runCatching { currency = Currency.getInstance(currencyCode) }
            minimumFractionDigits = if (showCents) 2 else 0
            maximumFractionDigits = if (showCents) 2 else 0
        }
        val sign = if (cents < 0) "-" else ""
        val value = abs(cents) / 100.0
        return sign + formatter.format(value)
    }

    fun formatCompactMoney(cents: Long, currencyCode: String = "USD"): String {
        val absVal = abs(cents) / 100.0
        val symbol = runCatching { Currency.getInstance(currencyCode).symbol }.getOrDefault("$")
        return if (absVal >= 1000.0) {
            val k = absVal / 1000.0
            if (k % 1.0 == 0.0) "$symbol${k.toInt()}k" else "$symbol${String.format(Locale.US, "%.1fk", k)}"
        } else {
            formatMoney(cents, currencyCode, showCents = false)
        }
    }

    fun formatOrdinal(day: Int): String {
        val mod100 = day % 100
        val suffix = if (mod100 in 11..13) {
            "th"
        } else {
            when (day % 10) {
                1 -> "st"
                2 -> "nd"
                3 -> "rd"
                else -> "th"
            }
        }
        return "$day$suffix"
    }

    fun formatShortDate(date: LocalDate): String = date.format(shortDateFormatter)

    fun formatFullDate(date: LocalDate): String = date.format(fullDateFormatter)

    fun formatMonthYear(yearMonth: YearMonth): String = yearMonth.format(monthYearFormatter)

    fun formatShortMonthYear(yearMonth: YearMonth): String = yearMonth.format(shortMonthYearFormatter)

    fun formatTimestamp(instant: Instant): String =
        instant.atZone(ZoneId.systemDefault()).format(dateTimeFormatter)

    fun formatHourOfDay(hour: Int): String =
        LocalTime.of(hour.coerceIn(0, 23), 0).format(hourFormatter)

    fun sanitizeLast4Input(input: String): String =
        input.filter { it.isDigit() }.take(4)
}
