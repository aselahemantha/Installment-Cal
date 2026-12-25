package com.r2ops.tranche.domain.model

import java.time.LocalDate

enum class CardNetwork(val displayName: String) {
    VISA("Visa"),
    MASTERCARD("Mastercard"),
    AMEX("American Express"),
    OTHER("Other")
}

enum class PlanStatus(val displayName: String) {
    ACTIVE("Active"),
    COMPLETED("Completed"),
    FORECLOSED("Foreclosed")
}

enum class InstallmentStatus(val displayName: String) {
    UPCOMING("Upcoming"),
    PAID("Paid"),
    MISSED("Missed"),
    MISMATCH("Mismatch")
}

enum class MessageSource(val displayName: String) {
    NOTIFICATION("Notification"),
    SHARE("Shared"),
    MANUAL("Manual")
}

enum class MessageType(val displayName: String) {
    DEDUCTION("Deduction"),
    CONVERSION("New Conversion"),
    STATEMENT("Statement"),
    PAYMENT("Payment Received"),
    UNKNOWN("Unrecognized")
}

enum class ReviewStatus(val displayName: String) {
    AUTO_MATCHED("Matched"),
    PENDING("Pending Review"),
    CONFIRMED("Confirmed"),
    IGNORED("Ignored")
}

enum class AppThemeMode(val displayName: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class InterestType(val displayName: String) {
    REDUCING_BALANCE("Reducing APR"),
    FLAT_RATE("Flat Monthly")
}

enum class PaymentFrequency(val displayName: String, val periodsPerYear: Double) {
    MONTHLY("Monthly", 12.0),
    BI_WEEKLY("Bi-weekly", 26.0),
    WEEKLY("Weekly", 52.0);

    fun advanceDate(startDate: LocalDate, zeroBasedIndex: Int): LocalDate = when (this) {
        MONTHLY -> startDate.plusMonths(zeroBasedIndex.toLong())
        BI_WEEKLY -> startDate.plusWeeks(zeroBasedIndex.toLong() * 2L)
        WEEKLY -> startDate.plusWeeks(zeroBasedIndex.toLong())
    }

    fun expectedEndDate(startDate: LocalDate, installmentCount: Int): LocalDate =
        advanceDate(startDate, (installmentCount - 1).coerceAtLeast(0))
}

enum class PlanCategory(val displayName: String) {
    ELECTRONICS("Electronics"),
    INSURANCE("Insurance"),
    AUTOMOTIVE("Auto & Vehicle"),
    TRAVEL("Travel"),
    HOME_APPLIANCES("Home Appliances"),
    FURNITURE("Furniture"),
    HEALTH("Health & Wellness"),
    EDUCATION("Education"),
    UTILITIES("Utilities & Bills"),
    SHOPPING("Shopping"),
    JEWELRY("Jewelry & Watches"),
    FITNESS("Fitness"),
    DINING("Dining & Events"),
    SUBSCRIPTIONS("Subscriptions"),
    OTHER("Other");

    companion object {
        fun fromString(value: String?): PlanCategory {
            if (value.isNullOrBlank()) return OTHER
            return entries.firstOrNull {
                it.name.equals(value, ignoreCase = true) ||
                    it.displayName.equals(value, ignoreCase = true)
            } ?: OTHER
        }
    }
}
