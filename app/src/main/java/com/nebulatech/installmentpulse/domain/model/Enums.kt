package com.nebulatech.installmentpulse.domain.model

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

enum class PlanCategory(val displayName: String) {
    ELECTRONICS("Electronics"),
    TRAVEL("Travel"),
    HOME_APPLIANCES("Home Appliances"),
    HEALTH("Health & Wellness"),
    EDUCATION("Education"),
    SHOPPING("Shopping"),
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
