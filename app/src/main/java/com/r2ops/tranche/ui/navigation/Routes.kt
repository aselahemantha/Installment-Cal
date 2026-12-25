package com.r2ops.tranche.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
sealed interface AppRoute

@Serializable
data object OnboardingRoute : AppRoute

@Serializable
data object DashboardRoute : AppRoute

@Serializable
data object PlansRoute : AppRoute

@Serializable
data object CalendarRoute : AppRoute

@Serializable
data object InsightsRoute : AppRoute

@Serializable
data object CardsRoute : AppRoute

@Serializable
data class CardDetailRoute(val cardId: Long) : AppRoute

@Serializable
data class PlanDetailRoute(val planId: Long) : AppRoute

@Serializable
data class AddEditPlanRoute(
    val planId: Long? = null,
    val cardId: Long? = null,
    val prefillTitle: String? = null,
    val prefillMerchant: String? = null,
    val prefillAmountCents: Long? = null,
    val prefillTenureMonths: Int = 0,
    val prefillInterestRateText: String? = null,
    val prefillProcessingFeeCents: Long = 0L,
    val prefillIncludeFeeInInstallments: Boolean = false,
    val prefillInterestType: String? = null,
    val prefillFrequency: String? = null,
    val prefillCategory: String? = null,
    val prefillNotes: String? = null
) : AppRoute

@Serializable
data class AddEditCardRoute(val cardId: Long? = null) : AppRoute

@Serializable
data object ReviewQueueRoute : AppRoute

@Serializable
data class TeachParserRoute(val messageId: Long) : AppRoute

@Serializable
data object ParserTemplatesRoute : AppRoute

@Serializable
data object SettingsRoute : AppRoute

@Serializable
data object AffordabilitySimulatorRoute : AppRoute

@Serializable
data object MessageDisclosureRoute : AppRoute
