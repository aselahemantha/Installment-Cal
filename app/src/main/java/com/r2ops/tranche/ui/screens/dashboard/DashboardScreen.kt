package com.r2ops.tranche.ui.screens.dashboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AddCard
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.PriorityHigh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r2ops.tranche.R
import com.r2ops.tranche.domain.calculator.BudgetCapSeverity
import com.r2ops.tranche.domain.model.InstallmentStatus
import com.r2ops.tranche.domain.util.Formatters
import com.r2ops.tranche.ui.components.AnimatedPulseProgressBar
import com.r2ops.tranche.ui.components.BadgeTone
import com.r2ops.tranche.ui.components.DashboardLoadingSkeleton
import com.r2ops.tranche.ui.components.IntroHeroIllustration
import com.r2ops.tranche.ui.components.PulseEmptyStateCard
import com.r2ops.tranche.ui.components.SegmentedCardBreakdownBar
import com.r2ops.tranche.ui.components.StatusPillBadge
import com.r2ops.tranche.ui.components.SwipeToMarkPaidContainer
import com.r2ops.tranche.ui.components.TactileButton
import com.r2ops.tranche.ui.components.TactileCard
import com.r2ops.tranche.ui.components.TactileIconSquare
import com.r2ops.tranche.ui.components.planIconFor
import com.r2ops.tranche.ui.theme.PulseTheme
import com.r2ops.tranche.ui.util.labelRes
import com.r2ops.tranche.ui.theme.monoTabular

@Composable
fun DashboardScreen(
    state: DashboardUiState,
    onOpenReviewQueue: () -> Unit,
    onDismissAlerts: () -> Unit,
    onSelectCurrency: (String?) -> Unit = {},
    onMarkInstallmentPaid: (Long, String) -> Unit = { _, _ -> },
    onOpenPlanDetail: (Long) -> Unit,
    onOpenCardDetail: (Long) -> Unit,
    onOpenCards: () -> Unit,
    onAddCard: () -> Unit,
    onAddPlan: () -> Unit,
    onOpenAffordabilitySimulator: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPlansTab: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pulseColors = PulseTheme.colors
    val cardPalette = listOf(
        pulseColors.yellow,
        pulseColors.blue,
        pulseColors.lavender,
        pulseColors.coral
    )
    val itemBadgeColors = listOf(
        pulseColors.yellow,
        pulseColors.blue,
        pulseColors.coral,
        pulseColors.sage
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (state.isLoading) {
            item(key = "dashboard_loading") {
                DashboardLoadingSkeleton()
            }
            return@LazyColumn
        }

        // Animated Review Queue Alert Banner (Butter Yellow Tactile Card)
        item(key = "review_banner") {
            AnimatedVisibility(
                visible = state.pendingMessages.isNotEmpty(),
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                val firstPending = state.pendingMessages.firstOrNull()
                if (firstPending != null) {
                    TactileCard(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = pulseColors.yellow,
                        borderWidth = 2.dp,
                        shadowOffset = 3.dp,
                        cornerRadius = 18.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            TactileIconSquare(
                                containerColor = pulseColors.cardSurface,
                                size = 36.dp,
                                cornerRadius = 11.dp
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PriorityHigh,
                                    contentDescription = null,
                                    tint = pulseColors.borderInk,
                                    modifier = Modifier.size(19.dp)
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = stringResource(R.string.dashboard_review_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = pulseColors.onFabContainer
                                    )
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(pulseColors.cardSurface)
                                            .border(1.dp, pulseColors.onFabContainer, RoundedCornerShape(999.dp))
                                            .padding(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.dashboard_review_badge),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = pulseColors.borderInk
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                val count = state.pendingMessages.size
                                val cardSuffix = firstPending.extractedLast4?.let {
                                    stringResource(R.string.dashboard_review_on_card, it)
                                } ?: ""
                                Text(
                                    text = if (count == 1) {
                                        stringResource(R.string.dashboard_review_summary_one, count, firstPending.sender, cardSuffix)
                                    } else {
                                        stringResource(R.string.dashboard_review_summary_many, count, firstPending.sender, cardSuffix)
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = pulseColors.onFabContainer.copy(alpha = 0.85f),
                                    fontWeight = FontWeight.Medium
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TactileButton(
                                        onClick = onOpenReviewQueue,
                                        containerColor = pulseColors.onFabContainer,
                                        contentColor = pulseColors.yellow,
                                        borderColor = pulseColors.onFabContainer,
                                        cornerRadius = 10.dp,
                                        shadowOffset = 2.dp,
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 7.dp)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.dashboard_review_cta),
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                    TactileButton(
                                        onClick = onDismissAlerts,
                                        containerColor = pulseColors.cardSurface.copy(alpha = 0.92f),
                                        contentColor = pulseColors.borderInk,
                                        borderColor = pulseColors.onFabContainer,
                                        cornerRadius = 10.dp,
                                        shadowOffset = 1.dp,
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.action_dismiss),
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Multi-Currency Filter Chips (shown only when cards span 2+ currencies)
        if (state.hasMultipleCurrencies) {
            item(key = "currency_filter_chips") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val allSelected = state.selectedCurrency == null
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (allSelected) pulseColors.yellow else pulseColors.cardSurface,
                        border = BorderStroke(1.5.dp, pulseColors.outlineInk),
                        modifier = Modifier
                            .height(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelectCurrency(null) }
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.currency_filter_all),
                                style = MaterialTheme.typography.labelMedium.monoTabular(),
                                fontWeight = FontWeight.Bold,
                                color = if (allSelected) pulseColors.onFabContainer else pulseColors.borderInk
                            )
                        }
                    }
                    state.availableCurrencies.forEach { code ->
                        val selected = state.selectedCurrency == code
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) pulseColors.yellow else pulseColors.cardSurface,
                            border = BorderStroke(1.5.dp, pulseColors.outlineInk),
                            modifier = Modifier
                                .height(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelectCurrency(code) }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            ) {
                                Text(
                                    text = code,
                                    style = MaterialTheme.typography.labelMedium.monoTabular(),
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) pulseColors.onFabContainer else pulseColors.borderInk
                                )
                            }
                        }
                    }
                }
            }
        }

        // Empty States when user starts fresh
        if (!state.isLoading && state.activeCardCount == 0) {
            item(key = "empty_no_cards") {
                PulseEmptyStateCard(
                    icon = Icons.Rounded.AddCard,
                    title = stringResource(R.string.dashboard_empty_no_cards_title),
                    subtitle = stringResource(R.string.dashboard_empty_no_cards_subtitle),
                    primaryActionLabel = stringResource(R.string.dashboard_empty_no_cards_primary),
                    onPrimaryAction = onAddCard,
                    secondaryActionLabel = stringResource(R.string.dashboard_empty_no_cards_secondary),
                    onSecondaryAction = onOpenReviewQueue,
                    illustration = { IntroHeroIllustration(modifier = Modifier.size(172.dp)) }
                )
            }
        } else if (!state.isLoading && state.heroPlan == null) {
            item(key = "empty_no_plans") {
                PulseEmptyStateCard(
                    icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                    title = stringResource(R.string.dashboard_empty_no_plans_title),
                    subtitle = if (state.activeCardCount == 1) {
                        stringResource(R.string.dashboard_empty_no_plans_subtitle_one, state.activeCardCount)
                    } else {
                        stringResource(R.string.dashboard_empty_no_plans_subtitle_many, state.activeCardCount)
                    },
                    primaryActionLabel = stringResource(R.string.chrome_add_plan),
                    onPrimaryAction = onAddPlan,
                    secondaryActionLabel = stringResource(R.string.dashboard_empty_no_plans_secondary),
                    onSecondaryAction = onOpenCards,
                    illustration = { IntroHeroIllustration(modifier = Modifier.size(172.dp)) }
                )
            }
        }

        // Hero Elevated Status Card
        val heroPlan = state.heroPlan
        val heroInstallment = state.heroNextInstallment
        if (heroPlan != null && heroInstallment != null) {
            item(key = "hero_card") {
                val duePhrase = when {
                    state.heroDaysUntilDue < 0 -> stringResource(R.string.dashboard_due_overdue, -state.heroDaysUntilDue)
                    state.heroDaysUntilDue == 0L -> stringResource(R.string.dashboard_due_today)
                    state.heroDaysUntilDue == 1L -> stringResource(R.string.dashboard_due_tomorrow)
                    else -> stringResource(R.string.dashboard_due_in_days, state.heroDaysUntilDue)
                }
                val dateLabel = Formatters.formatShortDate(heroInstallment.dueDate)
                val currency = heroPlan.card?.currency ?: state.currencyCode

                TactileCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem(),
                    containerColor = pulseColors.cardSurface,
                    borderWidth = 2.dp,
                    shadowOffset = 3.dp,
                    cornerRadius = 24.dp,
                    onClick = { onOpenPlanDetail(heroPlan.plan.id) }
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        val isHeroOverdue = heroInstallment.status == InstallmentStatus.MISSED || state.heroDaysUntilDue < 0
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (isHeroOverdue) pulseColors.coralSoft else pulseColors.blueSoft)
                                    .border(1.dp, pulseColors.outlineInk, RoundedCornerShape(999.dp))
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = pulseColors.borderInk,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = stringResource(R.string.dashboard_due_with_date, duePhrase, dateLabel),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = pulseColors.borderInk
                                )
                            }

                            StatusPillBadge(
                                text = stringResource(
                                    if (isHeroOverdue) R.string.installment_status_missed else R.string.installment_status_upcoming
                                ),
                                tone = if (isHeroOverdue) BadgeTone.ERROR else BadgeTone.UPCOMING
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = heroPlan.plan.title,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(5.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(pulseColors.canvas)
                                            .border(1.dp, pulseColors.outlineInk, RoundedCornerShape(6.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CreditCard,
                                            contentDescription = null,
                                            tint = pulseColors.borderInk,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                    Text(
                                        text = stringResource(
                                            R.string.dashboard_card_masked,
                                            heroPlan.card?.nickname ?: stringResource(R.string.label_card_fallback),
                                            heroPlan.card?.last4 ?: "----"
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = Formatters.formatMoney(heroInstallment.amount, currency),
                                    style = MaterialTheme.typography.headlineSmall.monoTabular(),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(R.string.dashboard_cycle_charge),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        HorizontalDivider(
                            thickness = 1.5.dp,
                            color = pulseColors.outlineInk.copy(alpha = 0.35f)
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.dashboard_installments_paid, heroPlan.paidCount, heroPlan.totalCount),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(pulseColors.yellowSoft)
                                    .border(1.dp, pulseColors.outlineInk, RoundedCornerShape(6.dp))
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.dashboard_percent_value, heroPlan.progressPercent),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = pulseColors.borderInk
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        AnimatedPulseProgressBar(
                            progress = heroPlan.progressFraction,
                            color = pulseColors.coral,
                            trackColor = pulseColors.canvas,
                            height = 14.dp
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(pulseColors.coral)
                                        .border(1.dp, pulseColors.outlineInk, RoundedCornerShape(3.dp))
                                )
                                Text(
                                    text = stringResource(
                                        R.string.dashboard_amount_remaining,
                                        Formatters.formatMoney(heroPlan.remainingAmountCents, currency)
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.clickable { onOpenPlanDetail(heroPlan.plan.id) }
                            ) {
                                Text(
                                    text = stringResource(R.string.dashboard_plan_breakdown),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = pulseColors.borderInk
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = pulseColors.borderInk,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3-Column Tactile Stat Tiles
        item(key = "stat_tiles") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DashboardStatTile(
                    label = stringResource(R.string.dashboard_stat_monthly),
                    value = Formatters.formatMoney(state.monthlyCommitmentCents, state.currencyCode, showCents = false),
                    caption = state.monthlySecondarySummary?.let {
                        stringResource(R.string.currency_secondary_summary, it)
                    } ?: state.overallBudgetStatus?.let { capStatus ->
                        stringResource(R.string.budget_tile_percent_cap, capStatus.utilizationPercent)
                    } ?: stringResource(R.string.dashboard_stat_commitment),
                    icon = Icons.Rounded.CalendarToday,
                    badgeColor = when (state.overallBudgetStatus?.severity) {
                        BudgetCapSeverity.EXCEEDED -> pulseColors.coral
                        BudgetCapSeverity.APPROACHING -> pulseColors.peach
                        else -> pulseColors.yellow
                    },
                    modifier = Modifier.weight(1f)
                )
                DashboardStatTile(
                    label = stringResource(R.string.dashboard_stat_seven_days),
                    value = Formatters.formatMoney(state.next7DaysCents, state.currencyCode, showCents = false),
                    caption = state.next7DaysSecondarySummary?.let {
                        stringResource(R.string.currency_secondary_summary, it)
                    } ?: stringResource(R.string.dashboard_stat_due_soon),
                    icon = Icons.Rounded.Bolt,
                    badgeColor = pulseColors.blue,
                    modifier = Modifier.weight(1f)
                )
                DashboardStatTile(
                    label = stringResource(R.string.dashboard_stat_ending),
                    value = stringResource(R.string.dashboard_stat_plans_count, state.endingSoonPlanCount),
                    caption = stringResource(R.string.dashboard_stat_two_to_go),
                    icon = Icons.Rounded.Flag,
                    badgeColor = pulseColors.sage,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        val overallCap = state.overallBudgetStatus
        val hasBudgetWarning = (overallCap != null && overallCap.severity != BudgetCapSeverity.NONE) ||
            state.overCapCards.isNotEmpty()
        if (!state.isLoading && hasBudgetWarning) {
            item(key = "budget_cap_alert") {
                val anyExceeded = overallCap?.severity == BudgetCapSeverity.EXCEEDED ||
                    state.overCapCards.any { it.second.severity == BudgetCapSeverity.EXCEEDED }
                TactileCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem(),
                    containerColor = if (anyExceeded) pulseColors.coralSoft else pulseColors.peachSoft,
                    cornerRadius = 18.dp,
                    shadowOffset = 3.dp
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                TactileIconSquare(
                                    containerColor = if (anyExceeded) pulseColors.coral else pulseColors.peach,
                                    size = 34.dp,
                                    cornerRadius = 9.dp,
                                    shadowOffset = 2.dp
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Warning,
                                        contentDescription = null,
                                        tint = pulseColors.inkOnAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Text(
                                    text = stringResource(
                                        if (anyExceeded) R.string.budget_alert_over_title else R.string.budget_alert_near_title
                                    ),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = pulseColors.borderInk
                                )
                            }
                            TactileButton(
                                onClick = onOpenSettings,
                                containerColor = pulseColors.cardSurface,
                                contentColor = pulseColors.borderInk,
                                borderWidth = 1.dp,
                                shadowOffset = 1.dp,
                                cornerRadius = 10.dp,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.budget_alert_adjust_cap),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        if (overallCap != null && overallCap.severity != BudgetCapSeverity.NONE) {
                            Text(
                                text = if (overallCap.severity == BudgetCapSeverity.EXCEEDED) {
                                    stringResource(
                                        R.string.budget_alert_overall_over,
                                        Formatters.formatMoney(overallCap.projectedCents, state.currencyCode, showCents = false),
                                        Formatters.formatMoney(overallCap.capCents, state.currencyCode, showCents = false),
                                        Formatters.formatMoney(overallCap.overByCents, state.currencyCode, showCents = false)
                                    )
                                } else {
                                    stringResource(
                                        R.string.budget_alert_overall_near,
                                        Formatters.formatMoney(overallCap.projectedCents, state.currencyCode, showCents = false),
                                        Formatters.formatMoney(overallCap.capCents, state.currencyCode, showCents = false),
                                        overallCap.utilizationPercent
                                    )
                                },
                                style = MaterialTheme.typography.bodySmall.monoTabular(),
                                fontWeight = FontWeight.SemiBold,
                                color = pulseColors.borderInk
                            )
                            AnimatedPulseProgressBar(
                                progress = overallCap.utilizationFraction,
                                color = if (overallCap.severity == BudgetCapSeverity.EXCEEDED) pulseColors.coral else pulseColors.peach,
                                trackColor = pulseColors.cardSurface,
                                height = 10.dp
                            )
                        }

                        state.overCapCards.forEach { (card, status) ->
                            Text(
                                text = stringResource(
                                    R.string.budget_alert_card_over,
                                    card.nickname,
                                    card.last4,
                                    Formatters.formatMoney(status.projectedCents, card.currency, showCents = false),
                                    Formatters.formatMoney(status.capCents, card.currency, showCents = false)
                                ),
                                style = MaterialTheme.typography.labelMedium.monoTabular(),
                                color = pulseColors.borderInk
                            )
                        }
                    }
                }
            }
        }

        // Quick Launch: Can I Afford This? Simulator
        if (!state.isLoading) {
            item(key = "affordability_simulator_banner") {
                TactileCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem(),
                    containerColor = pulseColors.sageSoft,
                    cornerRadius = 18.dp,
                    shadowOffset = 3.dp,
                    onClick = onOpenAffordabilitySimulator
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TactileIconSquare(
                            containerColor = pulseColors.sage,
                            size = 40.dp,
                            cornerRadius = 11.dp,
                            shadowOffset = 2.dp
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Calculate,
                                contentDescription = null,
                                tint = pulseColors.inkOnAccent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.simulator_promo_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.simulator_promo_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = pulseColors.borderInk,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Per-Card Commitment Breakdown
        if (state.cardBreakdowns.isNotEmpty()) {
            item(key = "card_breakdown") {
                TactileCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem(),
                    containerColor = pulseColors.cardSurface,
                    borderWidth = 2.dp,
                    shadowOffset = 3.dp,
                    cornerRadius = 24.dp
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = stringResource(R.string.dashboard_per_card_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(R.string.dashboard_per_card_subtitle),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TactileButton(
                                onClick = onOpenCards,
                                containerColor = pulseColors.peach,
                                contentColor = pulseColors.inkOnAccent,
                                borderWidth = 1.2.dp,
                                shadowOffset = 2.dp,
                                cornerRadius = 999.dp,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.dashboard_cards_count, state.cardBreakdowns.size),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }

                        SegmentedCardBreakdownBar(
                            segments = state.cardBreakdowns.mapIndexed { idx, item ->
                                cardPalette[idx % cardPalette.size] to item.monthlyAmountCents.toFloat()
                            }
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            state.cardBreakdowns.forEachIndexed { idx, item ->
                                val swatchColor = cardPalette[idx % cardPalette.size]
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(pulseColors.canvas.copy(alpha = 0.7f))
                                        .border(
                                            1.dp,
                                            pulseColors.outlineInk.copy(alpha = 0.55f),
                                            RoundedCornerShape(12.dp)
                                        )
                                        .clickable { onOpenCardDetail(item.card.id) }
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(14.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(swatchColor)
                                                .border(1.dp, pulseColors.outlineInk, RoundedCornerShape(4.dp))
                                        )
                                        Text(
                                            text = stringResource(
                                                R.string.dashboard_card_name_last4,
                                                item.card.nickname,
                                                item.card.last4
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        val cardCapSeverity = state.cardBudgetStatuses[item.card.id]?.severity
                                        if (cardCapSeverity == BudgetCapSeverity.EXCEEDED) {
                                            StatusPillBadge(
                                                text = stringResource(R.string.card_detail_over_cap_badge),
                                                tone = BadgeTone.ERROR
                                            )
                                        } else if (cardCapSeverity == BudgetCapSeverity.APPROACHING) {
                                            StatusPillBadge(
                                                text = stringResource(R.string.card_detail_near_cap_badge),
                                                tone = BadgeTone.PENDING
                                            )
                                        }
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = Formatters.formatMoney(
                                                item.monthlyAmountCents,
                                                item.card.currency,
                                                showCents = false
                                            ),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(swatchColor.copy(alpha = 0.45f))
                                                .border(
                                                    1.dp,
                                                    pulseColors.outlineInk,
                                                    RoundedCornerShape(6.dp)
                                                )
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = stringResource(R.string.dashboard_percent_value, item.sharePercent),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = pulseColors.borderInk
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Upcoming Deductions Header & Items
        if (state.upcomingDeductions.isNotEmpty()) {
            item(key = "upcoming_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.dashboard_upcoming_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        StatusPillBadge(
                            text = stringResource(R.string.dashboard_upcoming_due_count, state.upcomingDeductions.size),
                            tone = BadgeTone.SUCCESS
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onOpenPlansTab)
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.dashboard_see_all),
                            style = MaterialTheme.typography.labelMedium,
                            color = pulseColors.borderInk
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = pulseColors.borderInk,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            itemsIndexed(
                items = state.upcomingDeductions.take(6),
                key = { _, item -> item.planWithDetails.plan.id }
            ) { idx, item ->
                val pwd = item.planWithDetails
                val inst = item.installment
                val currency = pwd.card?.currency ?: state.currencyCode
                val iconTileColor = itemBadgeColors[idx % itemBadgeColors.size]

                SwipeToMarkPaidContainer(
                    enabled = inst.status != InstallmentStatus.PAID,
                    onMarkPaid = { onMarkInstallmentPaid(inst.id, pwd.plan.title) },
                    modifier = Modifier.animateItem()
                ) {
                    TactileCard(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = pulseColors.cardSurface,
                        borderWidth = 1.5.dp,
                        shadowOffset = 2.dp,
                        cornerRadius = 16.dp,
                        onClick = { onOpenPlanDetail(pwd.plan.id) }
                    ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        TactileIconSquare(
                            containerColor = iconTileColor,
                            size = 44.dp,
                            cornerRadius = 12.dp,
                            shadowOffset = 2.dp
                        ) {
                            Icon(
                                imageVector = planIconFor(pwd.plan.title, pwd.plan.category),
                                contentDescription = null,
                                tint = if (iconTileColor == pulseColors.yellow) pulseColors.onFabContainer else pulseColors.inkOnAccent,
                                modifier = Modifier.size(21.dp)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = pwd.plan.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                val (badgeText, badgeTone) = when {
                                    inst.status == InstallmentStatus.MISMATCH ->
                                        stringResource(InstallmentStatus.MISMATCH.labelRes()) to BadgeTone.ERROR
                                    inst.status == InstallmentStatus.MISSED || item.daysUntilDue < 0L ->
                                        stringResource(InstallmentStatus.MISSED.labelRes()) to BadgeTone.ERROR
                                    item.daysUntilDue <= 2L ->
                                        stringResource(R.string.dashboard_status_pending) to BadgeTone.PENDING
                                    else ->
                                        stringResource(InstallmentStatus.UPCOMING.labelRes()) to BadgeTone.UPCOMING
                                }
                                StatusPillBadge(text = badgeText, tone = badgeTone)
                            }

                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stringResource(
                                    R.string.dashboard_deduction_meta,
                                    pwd.plan.merchant ?: stringResource(R.string.label_merchant_fallback),
                                    pwd.card?.nickname ?: stringResource(R.string.label_card_fallback),
                                    pwd.card?.last4 ?: "----"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(pulseColors.canvas)
                                        .border(
                                            1.dp,
                                            pulseColors.borderInk.copy(alpha = 0.3f),
                                            RoundedCornerShape(6.dp)
                                        )
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Event,
                                        contentDescription = null,
                                        tint = pulseColors.borderInk,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.dashboard_due_date, Formatters.formatShortDate(inst.dueDate)),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = pulseColors.borderInk
                                    )
                                }
                                Text(
                                    text = "•",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                val endingSuffix = if (item.isEndingSoon) {
                                    stringResource(R.string.dashboard_inst_ending_suffix)
                                } else ""
                                Text(
                                    text = stringResource(
                                        R.string.dashboard_inst_fraction,
                                        inst.number,
                                        pwd.totalCount
                                    ) + endingSuffix,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (item.isEndingSoon) {
                                        pulseColors.coral
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = Formatters.formatMoney(inst.amount, currency),
                                style = MaterialTheme.typography.titleMedium.monoTabular(),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(
                                    R.string.dashboard_amount_left,
                                    Formatters.formatMoney(pwd.remainingAmountCents, currency, showCents = false)
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                }
            }
        }
    }
}

@Composable
private fun DashboardStatTile(
    label: String,
    value: String,
    caption: String,
    icon: ImageVector,
    badgeColor: Color,
    modifier: Modifier = Modifier
) {
    val pulseColors = PulseTheme.colors
    TactileCard(
        modifier = modifier.height(104.dp),
        containerColor = pulseColors.cardSurface,
        borderWidth = 2.dp,
        shadowOffset = 2.dp,
        cornerRadius = 16.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(11.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(badgeColor)
                        .border(1.dp, pulseColors.outlineInk, RoundedCornerShape(7.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (badgeColor == pulseColors.yellow) pulseColors.onFabContainer else pulseColors.inkOnAccent,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
            Column {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium.monoTabular(),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                Text(
                    text = caption,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
