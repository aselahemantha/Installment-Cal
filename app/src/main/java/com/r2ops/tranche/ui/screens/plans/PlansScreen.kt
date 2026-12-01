package com.r2ops.tranche.ui.screens.plans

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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r2ops.tranche.domain.model.PlanCategory
import com.r2ops.tranche.domain.model.PlanStatus
import com.r2ops.tranche.domain.model.PlanWithDetails
import com.r2ops.tranche.domain.util.Formatters
import com.r2ops.tranche.ui.components.AnimatedPulseProgressBar
import com.r2ops.tranche.ui.components.BadgeTone
import com.r2ops.tranche.ui.components.PlansLoadingSkeleton
import com.r2ops.tranche.ui.components.PulseEmptyStateCard
import com.r2ops.tranche.ui.components.StatusPillBadge
import com.r2ops.tranche.ui.components.TactileButton
import com.r2ops.tranche.ui.components.TactileCard
import com.r2ops.tranche.ui.components.TactileIconSquare
import com.r2ops.tranche.ui.components.planIconFor
import com.r2ops.tranche.ui.theme.PulseTheme
import com.r2ops.tranche.ui.theme.monoTabular

@Composable
fun PlansScreen(
    state: PlansUiState,
    onSearchChange: (String) -> Unit,
    onSelectPrimaryFilter: (PlansPrimaryFilter) -> Unit,
    onSelectCard: (Long) -> Unit,
    onSelectCategory: (PlanCategory?) -> Unit,
    onToggleZeroApr: () -> Unit,
    onCycleSort: () -> Unit,
    onClearFilters: () -> Unit,
    onExportCsv: () -> Unit,
    onAddPlan: () -> Unit,
    onOpenPlanDetail: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val pulseColors = PulseTheme.colors
    val totalPlansCount = state.activeCount + state.completedCount + state.foreclosedCount

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(pulseColors.canvas),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Title Row
        item(key = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "INSTALLMENT TRACKER",
                        style = MaterialTheme.typography.labelSmall.monoTabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Plans",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = pulseColors.yellowSoft,
                    border = BorderStroke(1.2.dp, pulseColors.outlineInk)
                ) {
                    Text(
                        text = "${state.activeCount} Active",
                        style = MaterialTheme.typography.labelMedium.monoTabular(),
                        fontWeight = FontWeight.Bold,
                        color = pulseColors.borderInk,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Chunky Tactile Search Bar
        item(key = "search_bar") {
            TactileCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = pulseColors.cardSurface,
                borderWidth = 1.5.dp,
                shadowOffset = 3.dp,
                cornerRadius = 16.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = pulseColors.borderInk,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (state.filter.searchQuery.isEmpty()) {
                            Text(
                                text = "Search merchant, card, or item",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                        }
                        BasicTextField(
                            value = state.filter.searchQuery,
                            onValueChange = onSearchChange,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Medium
                            ),
                            cursorBrush = SolidColor(pulseColors.borderInk),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (state.filter.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }, modifier = Modifier.size(32.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear search",
                                tint = pulseColors.borderInk,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (state.filter.zeroAprOnly) pulseColors.yellow else pulseColors.puttyWell)
                                .border(1.5.dp, pulseColors.outlineInk, RoundedCornerShape(8.dp))
                                .clickable(onClick = onToggleZeroApr),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = "Toggle 0% APR filter",
                                tint = if (state.filter.zeroAprOnly) pulseColors.inkOnAccent else pulseColors.borderInk,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
            }
        }

        if (state.isLoading) {
            item(key = "plans_loading") {
                PlansLoadingSkeleton()
            }
            return@LazyColumn
        }

        // Primary Tactile Squircle Filter Chips Row
        item(key = "primary_chips") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TactileFilterChip(
                    label = "Active",
                    count = state.activeCount,
                    selected = state.filter.primaryFilter == PlansPrimaryFilter.ACTIVE,
                    onClick = { onSelectPrimaryFilter(PlansPrimaryFilter.ACTIVE) }
                )
                TactileFilterChip(
                    label = "Completed",
                    count = state.completedCount,
                    selected = state.filter.primaryFilter == PlansPrimaryFilter.COMPLETED,
                    onClick = { onSelectPrimaryFilter(PlansPrimaryFilter.COMPLETED) }
                )
                TactileFilterChip(
                    label = "By Card",
                    count = null,
                    selected = state.filter.primaryFilter == PlansPrimaryFilter.BY_CARD,
                    leadingIcon = Icons.Rounded.CreditCard,
                    onClick = { onSelectPrimaryFilter(PlansPrimaryFilter.BY_CARD) }
                )
                TactileFilterChip(
                    label = "Foreclosed",
                    count = state.foreclosedCount.takeIf { it > 0 },
                    selected = state.filter.primaryFilter == PlansPrimaryFilter.FORECLOSED,
                    onClick = { onSelectPrimaryFilter(PlansPrimaryFilter.FORECLOSED) }
                )
            }
        }

        // Card Selector Row when "By Card" is active
        if (state.filter.primaryFilter == PlansPrimaryFilter.BY_CARD && state.cards.isNotEmpty()) {
            item(key = "card_chips") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    state.cards.forEach { card ->
                        FilterChip(
                            selected = state.filter.selectedCardId == card.id,
                            onClick = { onSelectCard(card.id) },
                            label = {
                                Text("${card.nickname} ••${card.last4}")
                            }
                        )
                    }
                }
            }
        }

        // Putty List Toolbar with Sort, Coral Export CSV & Sub-filter tags
        item(key = "toolbar") {
            TactileCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = pulseColors.puttyWell,
                borderWidth = 1.5.dp,
                shadowOffset = 2.dp,
                cornerRadius = 16.dp
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "FILTER PLANS",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TactileButton(
                                onClick = onCycleSort,
                                containerColor = pulseColors.cardSurface,
                                contentColor = pulseColors.borderInk,
                                cornerRadius = 9.dp,
                                shadowOffset = 1.dp,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SwapVert,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = state.filter.sortMode.label,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }

                            TactileButton(
                                onClick = onExportCsv,
                                containerColor = pulseColors.coral,
                                contentColor = pulseColors.borderInk,
                                cornerRadius = 9.dp,
                                shadowOffset = 1.dp,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FileDownload,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Export List",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SubFilterTag(
                            text = "All Categories",
                            selected = state.filter.selectedCategory == null,
                            onClick = { onSelectCategory(null) }
                        )
                        SubFilterTag(
                            text = "Interest-Free (0% APR)",
                            selected = state.filter.zeroAprOnly,
                            onClick = onToggleZeroApr
                        )
                        listOf(
                            PlanCategory.ELECTRONICS,
                            PlanCategory.TRAVEL,
                            PlanCategory.HOME_APPLIANCES
                        ).forEach { category ->
                            SubFilterTag(
                                text = category.displayName,
                                selected = state.filter.selectedCategory == category,
                                onClick = {
                                    onSelectCategory(
                                        if (state.filter.selectedCategory == category) null else category
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }

        if (state.plans.isEmpty()) {
            item(key = "empty_plans") {
                if (totalPlansCount == 0) {
                    PulseEmptyStateCard(
                        icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                        title = "Start tracking your plans",
                        subtitle = "Create an EMI or installment plan to generate monthly schedules, monitor payoff progress, and receive timely alerts.",
                        primaryActionLabel = "Add Plan",
                        onPrimaryAction = onAddPlan
                    )
                } else {
                    PulseEmptyStateCard(
                        icon = Icons.Rounded.SearchOff,
                        title = "No matching plans",
                        subtitle = "No installment plans matched your active search or category filters.",
                        primaryActionLabel = "Clear Filters",
                        onPrimaryAction = onClearFilters
                    )
                }
            }
        } else {
            itemsIndexed(state.plans, key = { _, item -> item.plan.id }) { idx, pwd ->
                PlanListCard(
                    index = idx,
                    pwd = pwd,
                    defaultCurrency = state.currencyCode,
                    modifier = Modifier.animateItem(),
                    onClick = { onOpenPlanDetail(pwd.plan.id) }
                )
            }
        }
    }
}

@Composable
private fun PlanListCard(
    index: Int,
    pwd: PlanWithDetails,
    defaultCurrency: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val pulseColors = PulseTheme.colors
    val currency = pwd.card?.currency ?: defaultCurrency
    val iconContainers = listOf(
        pulseColors.lavender,
        pulseColors.blue,
        pulseColors.peach,
        pulseColors.sage
    )
    val cornerNumberBadges = listOf(
        pulseColors.yellow,
        pulseColors.coral,
        pulseColors.sage,
        pulseColors.lavender
    )
    val barColors = listOf(
        pulseColors.yellow,
        pulseColors.blue,
        pulseColors.coral,
        pulseColors.sage
    )

    TactileCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = pulseColors.cardSurface,
        borderWidth = 1.5.dp,
        shadowOffset = 3.dp,
        cornerRadius = 18.dp,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.size(52.dp)) {
                        TactileIconSquare(
                            containerColor = iconContainers[index % iconContainers.size],
                            size = 50.dp,
                            cornerRadius = 14.dp,
                            shadowOffset = 2.dp
                        ) {
                            Icon(
                                imageVector = planIconFor(pwd.plan.title, pwd.plan.category),
                                contentDescription = null,
                                tint = pulseColors.inkOnAccent,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .offset(x = 2.dp, y = 2.dp)
                                .size(16.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(cornerNumberBadges[index % cornerNumberBadges.size])
                                .border(1.dp, pulseColors.outlineInk, RoundedCornerShape(4.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = (index + 1).toString(),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                color = pulseColors.inkOnAccent
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = pwd.plan.title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${pwd.plan.merchant ?: "Merchant"} · ${pwd.card?.nickname ?: "Card"} (•••• ${pwd.card?.last4 ?: "----"})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                when (pwd.plan.status) {
                    PlanStatus.ACTIVE -> StatusPillBadge(text = "ACTIVE", tone = BadgeTone.SUCCESS, showDot = true)
                    PlanStatus.COMPLETED -> StatusPillBadge(text = "COMPLETED", tone = BadgeTone.SECONDARY_SOFT)
                    PlanStatus.FORECLOSED -> StatusPillBadge(text = "SETTLED", tone = BadgeTone.PRIMARY_SOFT)
                }
            }

            // Framed Warm Progress Section
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(pulseColors.canvas)
                    .border(1.5.dp, pulseColors.outlineInk, RoundedCornerShape(12.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${pwd.paidCount} of ${pwd.totalCount} paid",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(pulseColors.cardSurface)
                            .border(1.dp, pulseColors.outlineInk, RoundedCornerShape(5.dp))
                            .padding(horizontal = 6.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = "${pwd.progressPercent}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = pulseColors.borderInk
                        )
                    }
                }
                AnimatedPulseProgressBar(
                    progress = pwd.progressFraction,
                    color = barColors[index % barColors.size],
                    trackColor = pulseColors.puttyWell,
                    height = 12.dp
                )
            }

            // 2x2 Tactile Squircle Metrics Grid
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MetricBox(
                        label = "MONTHLY",
                        value = "${Formatters.formatMoney(pwd.plan.monthlyAmount, currency)}/mo",
                        containerColor = pulseColors.canvas.copy(alpha = 0.7f),
                        modifier = Modifier.weight(1f)
                    )
                    MetricBox(
                        label = "REMAINING",
                        value = "${Formatters.formatMoney(pwd.remainingAmountCents, currency)} left",
                        containerColor = pulseColors.yellowHighlight,
                        highlight = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MetricBox(
                        label = "TOTAL COST",
                        value = "${pwd.plan.tenureMonths} mo (${Formatters.formatMoney(pwd.totalCostCents, currency)})",
                        containerColor = pulseColors.canvas.copy(alpha = 0.7f),
                        modifier = Modifier.weight(1f)
                    )
                    MetricBox(
                        label = "EXPECTED PAYOFF",
                        value = "Ends ${Formatters.formatShortMonthYear(java.time.YearMonth.from(pwd.expectedEndDate))}",
                        containerColor = pulseColors.canvas.copy(alpha = 0.7f),
                        leadingIcon = Icons.Rounded.Event,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricBox(
    label: String,
    value: String,
    containerColor: Color,
    modifier: Modifier = Modifier,
    highlight: Boolean = false,
    leadingIcon: ImageVector? = null
) {
    val pulseColors = PulseTheme.colors
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(containerColor)
            .border(1.dp, pulseColors.borderInk, shape)
            .padding(9.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(2.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = pulseColors.borderInk,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall.monoTabular(),
                fontWeight = if (highlight) FontWeight.Bold else FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TactileFilterChip(
    label: String,
    count: Int?,
    selected: Boolean,
    onClick: () -> Unit,
    leadingIcon: ImageVector? = null
) {
    val pulseColors = PulseTheme.colors
    TactileButton(
        onClick = onClick,
        containerColor = if (selected) pulseColors.yellow else pulseColors.cardSurface,
        contentColor = if (selected) pulseColors.inkOnAccent else pulseColors.borderInk,
        cornerRadius = 12.dp,
        shadowOffset = 2.dp,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
    ) {
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
        } else if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
        )
        if (count != null) {
            Spacer(modifier = Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (selected) pulseColors.inkOnAccent else pulseColors.puttyWell)
                    .then(
                        if (!selected) {
                            Modifier.border(
                                1.dp,
                                pulseColors.outlineInk,
                                RoundedCornerShape(6.dp)
                            )
                        } else Modifier
                    )
                    .padding(horizontal = 6.dp, vertical = 1.dp)
            ) {
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = if (selected) Color(0xFFFFFEFA) else pulseColors.borderInk
                )
            }
        }
    }
}

@Composable
private fun SubFilterTag(
    text: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val pulseColors = PulseTheme.colors
    val shape = RoundedCornerShape(7.dp)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(if (selected) pulseColors.yellow else pulseColors.cardSurface)
            .border(1.dp, pulseColors.outlineInk, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = if (selected) pulseColors.inkOnAccent else pulseColors.borderInk,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
    }
}
