package com.r2ops.tranche.ui.screens.insights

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.r2ops.tranche.R
import com.r2ops.tranche.domain.calculator.PayoffStrategy
import com.r2ops.tranche.domain.model.EarlySettlementPlanOption
import com.r2ops.tranche.domain.util.Formatters
import com.r2ops.tranche.ui.components.AnimatedPulseProgressBar
import com.r2ops.tranche.ui.components.BadgeTone
import com.r2ops.tranche.ui.components.CommitmentProjectionChart
import com.r2ops.tranche.ui.components.InsightsLoadingSkeleton
import com.r2ops.tranche.ui.components.PulseEmptyStateCard
import com.r2ops.tranche.ui.components.StatusPillBadge
import com.r2ops.tranche.ui.components.TactileButton
import com.r2ops.tranche.ui.util.labelRes
import com.r2ops.tranche.ui.components.TactileCard
import com.r2ops.tranche.ui.components.TactileIconSquare
import com.r2ops.tranche.ui.components.categoryIconFor
import com.r2ops.tranche.ui.theme.PulseTheme
import com.r2ops.tranche.ui.theme.monoTabular

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InsightsScreen(
    state: InsightsUiState,
    onSelectCategoryRange: (CategoryRangeMode) -> Unit,
    onSelectCurrency: (String) -> Unit = {},
    onExtraCashChange: (String) -> Unit = {},
    onForeclosureFeePctChange: (String) -> Unit = {},
    onSelectPayoffStrategy: (PayoffStrategy) -> Unit = {},
    onOpenCards: () -> Unit,
    onAddPlan: () -> Unit,
    onOpenAffordabilitySimulator: () -> Unit,
    onExecuteForeclosure: (List<EarlySettlementPlanOption>) -> Unit,
    modifier: Modifier = Modifier
) {
    val pulseColors = PulseTheme.colors
    var selectedChartMonth by remember { mutableIntStateOf(0) }
    var showSimulatorSheet by remember { mutableStateOf(false) }

    val chartColors = listOf(
        pulseColors.yellow,
        pulseColors.blue,
        pulseColors.lavender,
        pulseColors.coral,
        pulseColors.sage
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(pulseColors.canvas),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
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
                        text = stringResource(R.string.insights_kicker),
                        style = MaterialTheme.typography.labelSmall.monoTabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.insights_title),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = pulseColors.lavenderSoft,
                    border = BorderStroke(1.2.dp, pulseColors.outlineInk)
                ) {
                    val startYear = java.time.YearMonth.now().year
                    Text(
                        text = stringResource(R.string.insights_year_range, startYear, startYear + 1),
                        style = MaterialTheme.typography.labelMedium.monoTabular(),
                        fontWeight = FontWeight.Bold,
                        color = pulseColors.borderInk,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        if (state.isLoading) {
            item(key = "insights_loading") {
                InsightsLoadingSkeleton()
            }
            return@LazyColumn
        }

        if (state.availableCurrencies.size > 1) {
            item(key = "insights_currency_selector") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    state.availableCurrencies.forEach { code ->
                        val selected = state.currencyCode == code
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

        if (state.activePlanCount == 0) {
            item {
                PulseEmptyStateCard(
                    icon = Icons.Rounded.AutoGraph,
                    title = stringResource(R.string.insights_empty_title),
                    subtitle = stringResource(R.string.insights_empty_subtitle),
                    primaryActionLabel = stringResource(R.string.chrome_add_plan),
                    onPrimaryAction = onAddPlan,
                    secondaryActionLabel = stringResource(R.string.insights_empty_secondary),
                    onSecondaryAction = onOpenCards
                )
            }
            item {
                AffordabilitySimulatorPromoCard(onClick = onOpenAffordabilitySimulator)
            }
            return@LazyColumn
        }

        // Freedom Horizon Banner
        item {
            TactileCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = pulseColors.creamCard,
                cornerRadius = 18.dp,
                shadowOffset = 3.dp
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    TactileIconSquare(
                        containerColor = pulseColors.sageSoft,
                        size = 42.dp,
                        cornerRadius = 11.dp,
                        shadowOffset = 2.dp
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoGraph,
                            contentDescription = null,
                            tint = pulseColors.borderInk,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.insights_freedom_horizon),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            StatusPillBadge(text = stringResource(R.string.insights_on_track), tone = BadgeTone.SUCCESS, showDot = true)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        val horizonText = if (state.monthsUntilFreedom > 0) {
                            stringResource(R.string.insights_freedom_active_desc, state.monthsUntilFreedom)
                        } else {
                            stringResource(R.string.insights_freedom_clear_desc)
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
                        stringResource(
                            R.string.insights_delta_down,
                            Formatters.formatMoney(-state.nextMonthDeltaCents, state.currencyCode, showCents = false)
                        )
                    } else if (state.nextMonthDeltaCents > 0) {
                        stringResource(
                            R.string.insights_delta_up,
                            Formatters.formatMoney(state.nextMonthDeltaCents, state.currencyCode, showCents = false)
                        )
                    } else {
                        stringResource(R.string.insights_delta_steady)
                    }
                    InsightsStatTile(
                        label = stringResource(R.string.card_detail_monthly_due),
                        value = Formatters.formatMoney(state.monthlyDueCents, state.currencyCode, showCents = false),
                        caption = deltaText,
                        icon = Icons.Rounded.CreditCard,
                        iconBg = pulseColors.yellowSoft,
                        captionIcon = if (state.nextMonthDeltaCents < 0) Icons.Rounded.ArrowDownward else null,
                        modifier = Modifier.weight(1f)
                    )
                    InsightsStatTile(
                        label = stringResource(R.string.insights_stat_interest_fees),
                        value = Formatters.formatMoney(state.totalInterestAndFeesCents, state.currencyCode, showCents = false),
                        caption = stringResource(R.string.insights_stat_foreclosure_savings),
                        icon = Icons.Rounded.Savings,
                        iconBg = pulseColors.coralSoft,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    InsightsStatTile(
                        label = stringResource(R.string.insights_stat_active_cards),
                        value = state.activeCardCount.toString(),
                        caption = stringResource(R.string.insights_stat_split_plans, state.activePlanCount),
                        icon = Icons.Rounded.Style,
                        iconBg = pulseColors.lavenderSoft,
                        onClick = onOpenCards,
                        modifier = Modifier.weight(1f)
                    )
                    InsightsStatTile(
                        label = stringResource(R.string.insights_stat_freedom_date),
                        value = state.freedomMonth?.let { Formatters.formatShortMonthYear(it) }
                            ?: stringResource(R.string.insights_debt_free),
                        caption = stringResource(R.string.insights_balance_zero),
                        icon = Icons.Rounded.EventAvailable,
                        iconBg = pulseColors.sageSoft,
                        captionIcon = Icons.Rounded.CheckCircle,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Chart 1: Commitment Projection Next 12 Months
        item {
            TactileCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = pulseColors.cardSurface,
                cornerRadius = 20.dp,
                shadowOffset = 3.dp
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.insights_projection_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = stringResource(R.string.insights_projection_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TactileIconSquare(
                            containerColor = pulseColors.puttyWell,
                            size = 36.dp,
                            cornerRadius = 10.dp,
                            shadowOffset = 1.dp
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Timelapse,
                                contentDescription = null,
                                tint = pulseColors.borderInk,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    val cardColorOrder = state.cardBreakdowns.mapIndexed { idx, item ->
                        item.card.id to chartColors[idx % chartColors.size]
                    }
                    val safeSelectedIndex = selectedChartMonth.coerceIn(
                        0,
                        state.projectionPoints.lastIndex.coerceAtLeast(0)
                    )
                    val selectedPoint = state.projectionPoints.getOrNull(safeSelectedIndex)

                    CommitmentProjectionChart(
                        points = state.projectionPoints,
                        cardColorOrder = cardColorOrder,
                        selectedIndex = safeSelectedIndex,
                        onSelectMonth = { selectedChartMonth = it },
                        currencyCode = state.currencyCode
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.cardBreakdowns.forEachIndexed { idx, item ->
                            val dotColor = chartColors[idx % chartColors.size]
                            val monthAmountCents = selectedPoint?.let {
                                it.byCardCents[item.card.id] ?: 0L
                            } ?: item.monthlyAmountCents
                            val monthPlanCount = selectedPoint?.let {
                                it.byCardPlanCounts[item.card.id] ?: 0
                            } ?: item.activePlanCount
                            val hasCharge = monthAmountCents > 0L

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = pulseColors.puttyWell,
                                border = BorderStroke(1.dp, pulseColors.outlineInk)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .alpha(if (hasCharge) 1f else 0.55f)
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
                                                .border(1.dp, pulseColors.outlineInk, CircleShape)
                                        )
                                        Column {
                                            Text(
                                                text = item.card.nickname,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = when (monthPlanCount) {
                                                    0 -> stringResource(
                                                        R.string.insights_card_plans_none_due,
                                                        item.card.last4
                                                    )
                                                    1 -> stringResource(
                                                        R.string.insights_card_plans_due_one,
                                                        item.card.last4,
                                                        monthPlanCount
                                                    )
                                                    else -> stringResource(
                                                        R.string.insights_card_plans_due_many,
                                                        item.card.last4,
                                                        monthPlanCount
                                                    )
                                                },
                                                style = MaterialTheme.typography.labelSmall.monoTabular(),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Text(
                                        text = Formatters.formatMoney(monthAmountCents, item.card.currency),
                                        style = MaterialTheme.typography.titleSmall.monoTabular(),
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
            TactileCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = pulseColors.cardSurface,
                cornerRadius = 20.dp,
                shadowOffset = 3.dp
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
                                text = stringResource(R.string.insights_category_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = stringResource(R.string.insights_category_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(pulseColors.puttyWell)
                                .border(1.dp, pulseColors.outlineInk, RoundedCornerShape(12.dp))
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            RangeChipButton(
                                label = stringResource(R.string.insights_range_ytd),
                                selected = state.categoryRangeMode == CategoryRangeMode.YTD,
                                onClick = { onSelectCategoryRange(CategoryRangeMode.YTD) }
                            )
                            RangeChipButton(
                                label = stringResource(R.string.insights_range_all_time),
                                selected = state.categoryRangeMode == CategoryRangeMode.ALL_TIME,
                                onClick = { onSelectCategoryRange(CategoryRangeMode.ALL_TIME) }
                            )
                        }
                    }

                    val catColors = listOf(
                        pulseColors.yellow,
                        pulseColors.coral,
                        pulseColors.blue,
                        pulseColors.lavender,
                        pulseColors.sage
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
                                            .size(28.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(barColor)
                                            .border(1.dp, pulseColors.outlineInk, RoundedCornerShape(8.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = categoryIconFor(cat.category),
                                            contentDescription = null,
                                            tint = pulseColors.inkOnAccent,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                    Text(
                                        text = stringResource(cat.category.labelRes()),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = stringResource(R.string.insights_category_items, cat.sampleItems),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = Formatters.formatMoney(cat.totalCents, state.currencyCode, showCents = false),
                                        style = MaterialTheme.typography.titleSmall.monoTabular(),
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = stringResource(R.string.insights_category_share, cat.sharePercent),
                                        style = MaterialTheme.typography.labelSmall.monoTabular(),
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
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

        // Pre-Purchase EMI Simulator Banner
        item {
            AffordabilitySimulatorPromoCard(onClick = onOpenAffordabilitySimulator)
        }

        // Extra-Cash Payoff Optimizer (Snowball vs Avalanche)
        item(key = "extra_cash_optimizer") {
            ExtraCashPayoffOptimizerCard(
                state = state,
                onExtraCashChange = onExtraCashChange,
                onForeclosureFeePctChange = onForeclosureFeePctChange,
                onSelectStrategy = onSelectPayoffStrategy,
                onConfirmSettle = onExecuteForeclosure
            )
        }

        // Early Settlement Quick Calculator Banner
        item {
            TactileCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = pulseColors.yellowSoft,
                cornerRadius = 20.dp,
                shadowOffset = 4.dp
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    TactileIconSquare(
                        containerColor = pulseColors.yellow,
                        size = 44.dp,
                        cornerRadius = 12.dp,
                        shadowOffset = 2.dp
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Calculate,
                            contentDescription = null,
                            tint = pulseColors.onFabContainer,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.insights_early_settlement_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = null,
                                tint = pulseColors.borderInk,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Text(
                            text = stringResource(R.string.insights_early_settlement_desc, state.activeCardCount),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = pulseColors.cardSurface,
                            border = BorderStroke(1.dp, pulseColors.outlineInk),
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
                                        tint = pulseColors.borderInk,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.insights_waiver_potential),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Text(
                                    text = stringResource(
                                        R.string.insights_waiver_amount,
                                        Formatters.formatMoney(state.estimatedWaiverPotentialCents, state.currencyCode)
                                    ),
                                    style = MaterialTheme.typography.titleSmall.monoTabular(),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        TactileButton(
                            onClick = { showSimulatorSheet = true },
                            enabled = state.settlementOptions.isNotEmpty(),
                            containerColor = pulseColors.yellow,
                            contentColor = pulseColors.onFabContainer,
                            cornerRadius = 12.dp,
                            shadowOffset = 2.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = stringResource(R.string.insights_calculate_savings),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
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
            sheetState = sheetState,
            containerColor = pulseColors.canvas
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TactileIconSquare(
                        containerColor = pulseColors.sageSoft,
                        size = 38.dp,
                        cornerRadius = 10.dp,
                        shadowOffset = 2.dp
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Savings,
                            contentDescription = null,
                            tint = pulseColors.borderInk
                        )
                    }
                    Text(
                        text = stringResource(R.string.insights_simulator_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = stringResource(R.string.insights_simulator_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                state.settlementOptions.forEach { option ->
                    val plan = option.planWithDetails.plan
                    val currency = option.planWithDetails.card?.currency ?: state.currencyCode
                    val checked = checkedMap[plan.id] == true
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (checked) pulseColors.yellowHighlight else pulseColors.cardSurface,
                        border = BorderStroke(1.5.dp, pulseColors.borderInk),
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
                                        text = stringResource(
                                            R.string.insights_simulator_plan_row,
                                            option.planWithDetails.card?.nickname ?: stringResource(R.string.label_card_fallback),
                                            plan.title
                                        ),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = stringResource(
                                            R.string.insights_simulator_balance,
                                            Formatters.formatMoney(option.remainingScheduledCents, currency),
                                            option.remainingInstallments
                                        ),
                                        style = MaterialTheme.typography.labelSmall.monoTabular(),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Text(
                                text = stringResource(
                                    R.string.insights_simulator_save,
                                    Formatters.formatMoney(option.estimatedSavingsCents, currency)
                                ),
                                style = MaterialTheme.typography.labelMedium.monoTabular(),
                                fontWeight = FontWeight.Bold,
                                color = pulseColors.borderInk
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = pulseColors.sageSoft,
                    border = BorderStroke(1.5.dp, pulseColors.borderInk),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = stringResource(R.string.insights_net_settlement_cost),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = pulseColors.borderInk
                            )
                            Text(
                                text = stringResource(
                                    R.string.insights_est_savings,
                                    Formatters.formatMoney(totalSaved, state.currencyCode)
                                ),
                                style = MaterialTheme.typography.labelSmall.monoTabular(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = Formatters.formatMoney(netCost, state.currencyCode),
                            style = MaterialTheme.typography.titleLarge.monoTabular(),
                            fontWeight = FontWeight.Bold,
                            color = pulseColors.borderInk
                        )
                    }
                }

                TactileButton(
                    onClick = {
                        showSimulatorSheet = false
                        onExecuteForeclosure(selectedOptions)
                    },
                    enabled = selectedOptions.isNotEmpty(),
                    containerColor = pulseColors.yellow,
                    contentColor = pulseColors.onFabContainer,
                    cornerRadius = 14.dp,
                    shadowOffset = 3.dp,
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.insights_settle_selected_cta),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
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
    modifier: Modifier = Modifier,
    captionIcon: ImageVector? = null,
    onClick: (() -> Unit)? = null
) {
    val pulseColors = PulseTheme.colors
    TactileCard(
        modifier = modifier,
        containerColor = pulseColors.cardSurface,
        cornerRadius = 16.dp,
        shadowOffset = 3.dp,
        onClick = onClick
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
                    style = MaterialTheme.typography.labelSmall.monoTabular(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold
                )
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(iconBg)
                        .border(1.dp, pulseColors.outlineInk, RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = pulseColors.borderInk,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }

            Column {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleLarge.monoTabular(),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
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
                            tint = pulseColors.borderInk,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    Text(
                        text = caption,
                        style = MaterialTheme.typography.labelSmall.monoTabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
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
    val pulseColors = PulseTheme.colors
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(9.dp))
            .background(if (selected) pulseColors.yellow else Color.Transparent)
            .then(
                if (selected) Modifier.border(1.dp, pulseColors.outlineInk, RoundedCornerShape(9.dp))
                else Modifier
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.monoTabular(),
            fontWeight = FontWeight.Bold,
            color = if (selected) pulseColors.onFabContainer else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun AffordabilitySimulatorPromoCard(
    onClick: () -> Unit
) {
    val pulseColors = PulseTheme.colors
    TactileCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = pulseColors.sageSoft,
        cornerRadius = 20.dp,
        shadowOffset = 3.dp,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TactileIconSquare(
                containerColor = pulseColors.sage,
                size = 42.dp,
                cornerRadius = 11.dp,
                shadowOffset = 2.dp
            ) {
                Icon(
                    imageVector = Icons.Rounded.Calculate,
                    contentDescription = null,
                    tint = pulseColors.inkOnAccent,
                    modifier = Modifier.size(21.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = stringResource(R.string.simulator_promo_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.simulator_promo_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            StatusPillBadge(
                text = stringResource(R.string.simulator_promo_cta),
                tone = BadgeTone.PRIMARY_SOFT
            )
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                tint = pulseColors.borderInk,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun ExtraCashPayoffOptimizerCard(
    state: InsightsUiState,
    onExtraCashChange: (String) -> Unit,
    onForeclosureFeePctChange: (String) -> Unit,
    onSelectStrategy: (PayoffStrategy) -> Unit,
    onConfirmSettle: (List<EarlySettlementPlanOption>) -> Unit
) {
    val pulseColors = PulseTheme.colors
    var showConfirmDialog by remember { mutableStateOf(false) }

    val comparison = state.payoffOptimization
    val selectedResult = when (state.selectedPayoffStrategy) {
        PayoffStrategy.SNOWBALL_CASHFLOW -> comparison?.snowball
        PayoffStrategy.AVALANCHE_INTEREST -> comparison?.avalanche
    }

    TactileCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = pulseColors.cardSurface,
        cornerRadius = 20.dp,
        shadowOffset = 3.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TactileIconSquare(
                    containerColor = pulseColors.lavenderSoft,
                    size = 40.dp,
                    cornerRadius = 11.dp,
                    shadowOffset = 2.dp
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = pulseColors.borderInk,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.payoff_opt_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.payoff_opt_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = state.extraCashText,
                    onValueChange = onExtraCashChange,
                    label = { Text(stringResource(R.string.payoff_opt_cash_label, state.currencyCode)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1.7f)
                )
                OutlinedTextField(
                    value = state.foreclosureFeePctText,
                    onValueChange = onForeclosureFeePctChange,
                    label = { Text(stringResource(R.string.payoff_opt_fee_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
            }

            // Quick lump-sum preset chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(250, 500, 1000, 2500).forEach { preset ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (state.extraCashText == preset.toString()) pulseColors.yellow else pulseColors.puttyWell,
                        border = BorderStroke(1.2.dp, pulseColors.outlineInk),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onExtraCashChange(preset.toString()) }
                    ) {
                        Text(
                            text = Formatters.formatMoney(preset * 100L, state.currencyCode, showCents = false),
                            style = MaterialTheme.typography.labelMedium.monoTabular(),
                            fontWeight = FontWeight.Bold,
                            color = if (state.extraCashText == preset.toString()) pulseColors.onFabContainer else pulseColors.borderInk,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            if (comparison == null) {
                Text(
                    text = stringResource(R.string.payoff_opt_empty_prompt),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                // Side-by-side Strategy Cards
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val snowballSelected = state.selectedPayoffStrategy == PayoffStrategy.SNOWBALL_CASHFLOW
                    val avalancheSelected = state.selectedPayoffStrategy == PayoffStrategy.AVALANCHE_INTEREST

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (snowballSelected) pulseColors.yellowHighlight else pulseColors.puttyWell,
                        border = BorderStroke(if (snowballSelected) 2.dp else 1.2.dp, if (snowballSelected) pulseColors.borderInk else pulseColors.outlineInk),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectStrategy(PayoffStrategy.SNOWBALL_CASHFLOW) }
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.payoff_opt_strategy_snowball),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = stringResource(R.string.payoff_opt_strategy_snowball_sub),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stringResource(
                                    R.string.payoff_opt_freed_mo,
                                    Formatters.formatMoney(comparison.snowball.freedMonthlyCashflowCents, state.currencyCode, showCents = false)
                                ),
                                style = MaterialTheme.typography.titleSmall.monoTabular(),
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = stringResource(
                                    R.string.payoff_opt_saved,
                                    Formatters.formatMoney(comparison.snowball.totalInterestSavedCents, state.currencyCode, showCents = false)
                                ),
                                style = MaterialTheme.typography.labelSmall.monoTabular(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (avalancheSelected) pulseColors.sageSoft else pulseColors.puttyWell,
                        border = BorderStroke(if (avalancheSelected) 2.dp else 1.2.dp, if (avalancheSelected) pulseColors.borderInk else pulseColors.outlineInk),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectStrategy(PayoffStrategy.AVALANCHE_INTEREST) }
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.payoff_opt_strategy_avalanche),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = stringResource(R.string.payoff_opt_strategy_avalanche_sub),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stringResource(
                                    R.string.payoff_opt_saved,
                                    Formatters.formatMoney(comparison.avalanche.totalInterestSavedCents, state.currencyCode, showCents = false)
                                ),
                                style = MaterialTheme.typography.titleSmall.monoTabular(),
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = stringResource(
                                    R.string.payoff_opt_freed_mo,
                                    Formatters.formatMoney(comparison.avalanche.freedMonthlyCashflowCents, state.currencyCode, showCents = false)
                                ),
                                style = MaterialTheme.typography.labelSmall.monoTabular(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (selectedResult != null && selectedResult.recommendedPlans.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        selectedResult.recommendedPlans.forEach { opt ->
                            val plan = opt.planWithDetails.plan
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = pulseColors.puttyWell,
                                border = BorderStroke(1.dp, pulseColors.outlineInk),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text(
                                            text = plan.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = stringResource(
                                                R.string.payoff_opt_freed_mo,
                                                Formatters.formatMoney(plan.monthlyEquivalentCents, state.currencyCode, showCents = false)
                                            ),
                                            style = MaterialTheme.typography.labelSmall.monoTabular(),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = stringResource(
                                                R.string.payoff_opt_settlement_cost,
                                                Formatters.formatMoney(opt.netSettlementCents, state.currencyCode, showCents = false)
                                            ),
                                            style = MaterialTheme.typography.labelMedium.monoTabular(),
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (opt.estimatedSavingsCents > 0L) {
                                            Text(
                                                text = stringResource(
                                                    R.string.payoff_opt_saved,
                                                    Formatters.formatMoney(opt.estimatedSavingsCents, state.currencyCode, showCents = false)
                                                ),
                                                style = MaterialTheme.typography.labelSmall.monoTabular(),
                                                color = pulseColors.borderInk
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Text(
                            text = stringResource(
                                R.string.payoff_opt_remaining_cash,
                                Formatters.formatMoney(selectedResult.remainingCashCents, state.currencyCode)
                            ),
                            style = MaterialTheme.typography.labelSmall.monoTabular(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        TactileButton(
                            onClick = { showConfirmDialog = true },
                            containerColor = pulseColors.yellow,
                            contentColor = pulseColors.onFabContainer,
                            cornerRadius = 12.dp,
                            shadowOffset = 2.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = stringResource(R.string.payoff_opt_cta_settle),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                } else if (selectedResult?.closestUnreachablePlan != null) {
                    val closest = selectedResult.closestUnreachablePlan
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = pulseColors.peachSoft,
                        border = BorderStroke(1.dp, pulseColors.outlineInk),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.payoff_opt_shortfall_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = stringResource(
                                    R.string.payoff_opt_shortfall_desc,
                                    closest.planWithDetails.plan.title,
                                    Formatters.formatMoney(closest.netSettlementCents, state.currencyCode),
                                    Formatters.formatMoney(selectedResult.shortfallForClosestCents, state.currencyCode)
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    if (showConfirmDialog && selectedResult != null && selectedResult.recommendedPlans.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { showConfirmDialog = false },
            containerColor = pulseColors.cardSurface,
            title = {
                Text(stringResource(R.string.payoff_opt_confirm_title), fontWeight = FontWeight.Bold)
            },
            text = {
                Text(
                    text = stringResource(
                        R.string.payoff_opt_confirm_body,
                        selectedResult.recommendedPlans.size,
                        Formatters.formatMoney(selectedResult.totalSettlementCostCents, state.currencyCode),
                        Formatters.formatMoney(selectedResult.freedMonthlyCashflowCents, state.currencyCode, showCents = false),
                        Formatters.formatMoney(selectedResult.totalInterestSavedCents, state.currencyCode, showCents = false)
                    ),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                )
            },
            confirmButton = {
                Button(onClick = {
                    showConfirmDialog = false
                    onConfirmSettle(selectedResult.recommendedPlans)
                }) {
                    Text(stringResource(R.string.plan_detail_confirm_settlement))
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}
