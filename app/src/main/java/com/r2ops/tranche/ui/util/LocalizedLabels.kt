package com.r2ops.tranche.ui.util

import androidx.annotation.StringRes
import com.r2ops.tranche.R
import com.r2ops.tranche.domain.model.AppThemeMode
import com.r2ops.tranche.domain.model.CardNetwork
import com.r2ops.tranche.domain.model.InstallmentStatus
import com.r2ops.tranche.domain.model.InterestType
import com.r2ops.tranche.domain.model.MessageSource
import com.r2ops.tranche.domain.model.MessageType
import com.r2ops.tranche.domain.model.PaymentFrequency
import com.r2ops.tranche.domain.model.PlanCategory
import com.r2ops.tranche.domain.model.PlanStatus
import com.r2ops.tranche.domain.model.ReviewStatus
import com.r2ops.tranche.ui.components.MainTab
import com.r2ops.tranche.ui.screens.plans.PlansSortMode

@StringRes
fun PlanCategory.labelRes(): Int = when (this) {
    PlanCategory.ELECTRONICS -> R.string.category_electronics
    PlanCategory.INSURANCE -> R.string.category_insurance
    PlanCategory.AUTOMOTIVE -> R.string.category_automotive
    PlanCategory.TRAVEL -> R.string.category_travel
    PlanCategory.HOME_APPLIANCES -> R.string.category_home_appliances
    PlanCategory.FURNITURE -> R.string.category_furniture
    PlanCategory.HEALTH -> R.string.category_health
    PlanCategory.EDUCATION -> R.string.category_education
    PlanCategory.UTILITIES -> R.string.category_utilities
    PlanCategory.SHOPPING -> R.string.category_shopping
    PlanCategory.JEWELRY -> R.string.category_jewelry
    PlanCategory.FITNESS -> R.string.category_fitness
    PlanCategory.DINING -> R.string.category_dining
    PlanCategory.SUBSCRIPTIONS -> R.string.category_subscriptions
    PlanCategory.OTHER -> R.string.category_other
}

@StringRes
fun AppThemeMode.labelRes(): Int = when (this) {
    AppThemeMode.SYSTEM -> R.string.theme_system
    AppThemeMode.LIGHT -> R.string.theme_light
    AppThemeMode.DARK -> R.string.theme_dark
}

@StringRes
fun CardNetwork.labelRes(): Int = when (this) {
    CardNetwork.VISA -> R.string.network_visa
    CardNetwork.MASTERCARD -> R.string.network_mastercard
    CardNetwork.AMEX -> R.string.network_amex
    CardNetwork.OTHER -> R.string.network_other
}

@StringRes
fun PlanStatus.labelRes(): Int = when (this) {
    PlanStatus.ACTIVE -> R.string.plan_status_active
    PlanStatus.COMPLETED -> R.string.plan_status_completed
    PlanStatus.FORECLOSED -> R.string.plan_status_foreclosed
}

@StringRes
fun InstallmentStatus.labelRes(): Int = when (this) {
    InstallmentStatus.UPCOMING -> R.string.installment_status_upcoming
    InstallmentStatus.PAID -> R.string.installment_status_paid
    InstallmentStatus.MISSED -> R.string.installment_status_missed
    InstallmentStatus.MISMATCH -> R.string.installment_status_mismatch
}

@StringRes
fun InterestType.labelRes(): Int = when (this) {
    InterestType.REDUCING_BALANCE -> R.string.interest_type_reducing
    InterestType.FLAT_RATE -> R.string.interest_type_flat
}

@StringRes
fun PaymentFrequency.labelRes(): Int = when (this) {
    PaymentFrequency.MONTHLY -> R.string.frequency_monthly
    PaymentFrequency.BI_WEEKLY -> R.string.frequency_biweekly
    PaymentFrequency.WEEKLY -> R.string.frequency_weekly
}

@StringRes
fun MessageSource.labelRes(): Int = when (this) {
    MessageSource.NOTIFICATION -> R.string.message_source_notification
    MessageSource.SHARE -> R.string.message_source_share
    MessageSource.MANUAL -> R.string.message_source_manual
}

@StringRes
fun MessageType.labelRes(): Int = when (this) {
    MessageType.DEDUCTION -> R.string.message_type_deduction
    MessageType.CONVERSION -> R.string.message_type_conversion
    MessageType.STATEMENT -> R.string.message_type_statement
    MessageType.PAYMENT -> R.string.message_type_payment
    MessageType.UNKNOWN -> R.string.message_type_unknown
}

@StringRes
fun ReviewStatus.labelRes(): Int = when (this) {
    ReviewStatus.AUTO_MATCHED -> R.string.review_status_auto_matched
    ReviewStatus.PENDING -> R.string.review_status_pending
    ReviewStatus.CONFIRMED -> R.string.review_status_confirmed
    ReviewStatus.IGNORED -> R.string.review_status_ignored
}

@StringRes
fun PlansSortMode.labelRes(): Int = when (this) {
    PlansSortMode.DUE_DATE -> R.string.sort_due_date
    PlansSortMode.AMOUNT -> R.string.sort_amount
    PlansSortMode.REMAINING -> R.string.sort_remaining
}

@StringRes
fun MainTab.labelRes(): Int = when (this) {
    MainTab.DASHBOARD -> R.string.tab_home
    MainTab.PLANS -> R.string.tab_plans
    MainTab.CALENDAR -> R.string.tab_calendar
    MainTab.INSIGHTS -> R.string.tab_insights
}

@StringRes
fun cardPresetLabelRes(presetName: String): Int = when (presetName) {
    "Deep Sapphire" -> R.string.card_preset_deep_sapphire
    "Charcoal Platinum" -> R.string.card_preset_charcoal_platinum
    "Teal Slate" -> R.string.card_preset_teal_slate
    "Espresso Ink" -> R.string.card_preset_espresso_ink
    "Forest Slate" -> R.string.card_preset_forest_slate
    "Burgundy Plum" -> R.string.card_preset_burgundy_plum
    else -> R.string.card_preset_custom
}

@StringRes
fun appAccentLabelRes(presetName: String): Int = when (presetName) {
    "Butter" -> R.string.accent_butter
    "Coral" -> R.string.accent_coral
    "Cobalt" -> R.string.accent_cobalt
    "Lavender" -> R.string.accent_lavender
    "Emerald" -> R.string.accent_emerald
    "Tangerine" -> R.string.accent_tangerine
    "Rose" -> R.string.accent_rose
    "Teal" -> R.string.accent_teal
    else -> R.string.accent_custom
}
