package com.nebulatech.installmentpulse.ui.screens.insights

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Timelapse
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nebulatech.installmentpulse.domain.model.EarlySettlementPlanOption
import com.nebulatech.installmentpulse.domain.util.Formatters
import com.nebulatech.installmentpulse.ui.components.AnimatedPulseProgressBar
import com.nebulatech.installmentpulse.ui.components.BadgeTone
import com.nebulatech.installmentpulse.ui.components.CommitmentProjectionChart
import com.nebulatech.installmentpulse.ui.components.PulseEmptyStateCard
import com.nebulatech.installmentpulse.ui.components.StatusPillBadge
import com.nebulatech.installmentpulse.ui.components.categoryIconFor
import com.nebulatech.installmentpulse.ui.theme.PulseTheme
import com.nebulatech.installmentpulse.ui.theme.tabular

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InsightsScreen(
    state: InsightsUiState,
    onSelectCategoryRange: (CategoryRangeMode) -> Unit,
    onOpenCards: () -> Unit,
    onAddPlan: () -> Unit,
    onExecuteForeclosure: (List<EarlySettlementPlanOption>) -> Unit,
    modifier: Modifier = Modifier
) {
    val pulseColors = PulseTheme.colors
    var selectedChartMonth by remember { mutableIntStateOf(0) }
    var showSimulatorSheet by remember { mutableStateOf(false) }

    val chartColors = listOf(
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.primaryContainer,
        pulseColors.primaryFixedDim,
        MaterialTheme.colorScheme.tertiary
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "CREDIT ANALYSIS",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Insights",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    val startYear = java.time.YearMonth.now().year
                    Text(
                        text = "$startYear – ${startYear + 1}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
            }
        }

        if (state.activePlanCount == 0) {
            item {
                PulseEmptyStateCard(
                    icon = Icons.Rounded.AutoGraph,
                    title = "Your debt freedom insights will appear here",
                    subtitle = "Add an active installment plan to unlock your 12-month payoff projection, category breakdown, and early settlement simulator.",
                    primaryActionLabel = "Add Plan",
                    onPrimaryAction = onAddPlan,
                    secondaryActionLabel = "View Cards",
                    onSecondaryAction = onOpenCards
                )
            }
            return@LazyColumn
        }

        // Freedom Horizon Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                MaterialTheme.colorScheme.surfaceContainer,
                                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                            )
                        )
                    )
                    .padding(16.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(pulseColors.primaryFixed),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoGraph,
                            contentDescription = null,
                            tint = pulseColors.onPrimaryFixed,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Freedom Horizon",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            StatusPillBadge(text = "ON TRACK", tone = BadgeTone.PRIMARY_SOFT)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        val horizonText = if (state.monthsUntilFreedom > 0) {
                            "You're scheduled to clear all current installment debt in ${state.monthsUntilFreedom} months. Early settlement can shorten this timeline."
                        } else {
                            "All tracked installment plans are settled. You have zero active installment liabilities."
                        }
                        Text(
                            text = horizonText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 2x2 Stat Tiles Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val deltaText = if (state.nextMonthDeltaCents < 0) {
                        "-${Formatters.formatMoney(-state.nextMonthDeltaCents, state.currencyCode, showCents = false)} next cycle"
                    } else if (state.nextMonthDeltaCents > 0) {
                        "+${Formatters.formatMoney(state.nextMonthDeltaCents, state.currencyCode, showCents = false)} next cycle"
                    } else {
                        "Steady next cycle"
                    }
                    InsightsStatTile(
                        label = "Monthly Due",
                        value = Formatters.formatMoney(state.monthlyDueCents, state.currencyCode, showCents = false),
                        caption = deltaText,
                        icon = Icons.Rounded.CreditCard,
                        iconBg = pulseColors.primaryFixed,
                        iconTint = pulseColors.onPrimaryFixed,
                        captionIcon = if (state.nextMonthDeltaCents < 0) Icons.Rounded.ArrowDownward else null,
                        modifier = Modifier.weight(1f)
                    )
                    InsightsStatTile(
                        label = "Interest & Fees",
                        value = Formatters.formatMoney(state.totalInterestAndFeesCents, state.currencyCode, showCents = false),
                        caption = "Foreclosure savings",
                        icon = Icons.Rounded.Savings,
                        iconBg = pulseColors.tertiaryFixed,
                        iconTint = pulseColors.onTertiaryFixed,
                        valueColor = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    InsightsStatTile(
                        label = "Active Cards",
                        value = state.activeCardCount.toString(),
                        caption = "${state.activePlanCount} split plans total",
                        icon = Icons.Rounded.Style,
                        iconBg = pulseColors.secondaryFixed,
                        iconTint = pulseColors.onSecondaryFixed,
                        onClick = onOpenCards,
                        modifier = Modifier.weight(1f)
                    )
                    InsightsStatTile(
                        label = "Freedom Date",
                        value = state.freedomMonth?.let { Formatters.formatShortMonthYear(it) } ?: "Debt Free",
                        caption = "Balance reaches $0",
                        icon = Icons.Rounded.EventAvailable,
                        iconBg = pulseColors.primaryFixedDim,
                        iconTint = pulseColors.onPrimaryFixedVariant,
                        valueColor = MaterialTheme.colorScheme.primary,
                        captionIcon = Icons.Rounded.CheckCircle,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Chart 1: Commitment Projection Next 12 Months
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                shadowElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column {
                            Text(
                                text = "Commitment Projection",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "12-Month freedom timeline to $0 liability",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Timelapse,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    val cardColorOrder = state.cardBreakdowns.mapIndexed { idx, item ->
                        item.card.id to chartColors[idx % chartColors.size]
                    }

                    CommitmentProjectionChart(
                        points = state.projectionPoints,
                        cardColorOrder = cardColorOrder,
                        selectedIndex = selectedChartMonth,
                        onSelectMonth = { selectedChartMonth = it },
                        currencyCode = state.currencyCode
                    )

                    // Per-Card Breakdown Legend
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.cardBreakdowns.forEachIndexed { idx, item ->
                            val dotColor = chartColors[idx % chartColors.size]
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                shadowElevation = 1.dp
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(12.dp)
                                                .clip(CircleShape)
                                                .background(dotColor)
                                        )
                                        Column {
                                            Text(
                                                text = item.card.nickname,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Medium
                                            )
                                            Text(
                                                text = "•••• ${item.card.last4} · ${item.activePlanCount} active plans",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Text(
                                        text = "${Formatters.formatMoney(item.monthlyAmountCents, item.card.currency, showCents = false)}/mo",
                                        style = MaterialTheme.typography.titleSmall.tabular(),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Chart 2: Spending by Category
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shadowElevation = 1.dp
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Spending by Category",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Converted into recurring installments",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainer)
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            RangeChipButton(
                                label = "YTD",
                                selected = state.categoryRangeMode == CategoryRangeMode.YTD,
                                onClick = { onSelectCategoryRange(CategoryRangeMode.YTD) }
                            )
                            RangeChipButton(
                                label = "All Time",
                                selected = state.categoryRangeMode == CategoryRangeMode.ALL_TIME,
                                onClick = { onSelectCategoryRange(CategoryRangeMode.ALL_TIME) }
                            )
                        }
                    }

                    val catColors = listOf(
                        MaterialTheme.colorScheme.primary,
                        MaterialTheme.colorScheme.secondary,
                        MaterialTheme.colorScheme.tertiaryContainer
                    )
                    state.categorySpending.forEachIndexed { idx, cat ->
                        val barColor = catColors[idx % catColors.size]
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(RoundedCornerShape(7.dp))
                                            .background(pulseColors.primaryFixed),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = categoryIconFor(cat.category),
                                            contentDescription = null,
                                            tint = pulseColors.onPrimaryFixed,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                    Text(
                                        text = cat.category.displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = "· ${cat.sampleItems}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = Formatters.formatMoney(cat.totalCents, state.currencyCode, showCents = false),
                                        style = MaterialTheme.typography.titleSmall.tabular(),
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "(${cat.sharePercent}%)",
                                        style = MaterialTheme.typography.labelSmall.tabular(),
                                        fontWeight = FontWeight.SemiBold,
                                        color = barColor
                                    )
                                }
                            }

                            AnimatedPulseProgressBar(
                                progress = (cat.sharePercent / 100f).coerceIn(0f, 1f),
                                height = 10.dp,
                                color = barColor
                            )
                        }
                    }
                }
            }
        }

        // Early Settlement Quick Calculator Banner
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = pulseColors.primaryFixed,
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Calculate,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Early Settlement Calculator",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = pulseColors.onPrimaryFixed
                            )
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Text(
                            text = "Simulate closing active plans early across your ${state.activeCardCount} cards to see remaining principal and fee savings.",
                            style = MaterialTheme.typography.bodySmall,
                            color = pulseColors.onPrimaryFixedVariant
                        )

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.85f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Verified,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Estimated waiver potential:",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                Text(
                                    text = "+${Formatters.formatMoney(state.estimatedWaiverPotentialCents, state.currencyCode)}",
                                    style = MaterialTheme.typography.titleSmall.tabular(),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        Button(
                            onClick = { showSimulatorSheet = true },
                            enabled = state.settlementOptions.isNotEmpty(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = "Calculate Savings",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSimulatorSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val checkedMap = remember(state.settlementOptions) {
            mutableStateMapOf<Long, Boolean>().apply {
                state.settlementOptions.take(2).forEach {
                    this[it.planWithDetails.plan.id] = true
                }
            }
        }

        val selectedOptions = state.settlementOptions.filter {
            checkedMap[it.planWithDetails.plan.id] == true
        }
        val netCost = selectedOptions.sumOf { it.netSettlementCents }
        val totalSaved = selectedOptions.sumOf { it.estimatedSavingsCents }

        ModalBottomSheet(
            onDismissRequest = { showSimulatorSheet = false },
            sheetState = sheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Savings,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Foreclosure Simulator",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = "Select installment plans to settle ahead of their amortization cycle:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                state.settlementOptions.forEach { option ->
                    val plan = option.planWithDetails.plan
                    val currency = option.planWithDetails.card?.currency ?: state.currencyCode
                    val checked = checkedMap[plan.id] == true
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { checkedMap[plan.id] = !checked }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { checkedMap[plan.id] = it }
                                )
                                Column {
                                    Text(
                                        text = "${option.planWithDetails.card?.nickname ?: "Card"} (${plan.title})",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Balance: ${Formatters.formatMoney(option.remainingScheduledCents, currency)} · ${option.remainingInstallments} mos left",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Text(
                                text = "Save ${Formatters.formatMoney(option.estimatedSavingsCents, currency)}",
                                style = MaterialTheme.typography.labelMedium.tabular(),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Net Settlement Cost",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Medium,
                                color = pulseColors.onSecondaryFixed
                            )
                            Text(
                                text = "Est. savings: ${Formatters.formatMoney(totalSaved, state.currencyCode)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = Formatters.formatMoney(netCost, state.currencyCode),
                            style = MaterialTheme.typography.titleLarge.tabular(),
                            fontWeight = FontWeight.Bold,
                            color = pulseColors.onSecondaryFixed
                        )
                    }
                }

                Button(
                    onClick = {
                        showSimulatorSheet = false
                        onExecuteForeclosure(selectedOptions)
                    },
                    enabled = selectedOptions.isNotEmpty(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text("Settle Selected Plans Early")
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun InsightsStatTile(
    label: String,
    value: String,
    caption: String,
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    captionIcon: ImageVector? = null,
    onClick: (() -> Unit)? = null
) {
    Surface(
        modifier = modifier.then(
            if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
        ),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Medium
                )
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(iconBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(16.dp))
                }
            }

            Column {
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineSmall.tabular(),
                    fontWeight = FontWeight.Bold,
                    color = valueColor,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (captionIcon != null) {
                        Icon(
                            imageVector = captionIcon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Text(
                        text = caption,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (captionIcon != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun RangeChipButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(
                if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = if (selected) PulseTheme.colors.onSecondaryFixed else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
