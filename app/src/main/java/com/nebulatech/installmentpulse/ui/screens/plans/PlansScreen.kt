package com.nebulatech.installmentpulse.ui.screens.plans

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nebulatech.installmentpulse.domain.model.PlanCategory
import com.nebulatech.installmentpulse.domain.model.PlanStatus
import com.nebulatech.installmentpulse.domain.model.PlanWithDetails
import com.nebulatech.installmentpulse.domain.util.Formatters
import com.nebulatech.installmentpulse.ui.components.AnimatedPulseProgressBar
import com.nebulatech.installmentpulse.ui.components.BadgeTone
import com.nebulatech.installmentpulse.ui.components.PulseEmptyStateCard
import com.nebulatech.installmentpulse.ui.components.StatusPillBadge
import com.nebulatech.installmentpulse.ui.components.planIconFor
import com.nebulatech.installmentpulse.ui.components.pressScale
import com.nebulatech.installmentpulse.ui.theme.tabular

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
    val totalPlansCount = state.activeCount + state.completedCount + state.foreclosedCount

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Title Row
        item(key = "header") {
            Column {
                Text(
                    text = "INSTALLMENTPULSE HUB",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Plans List",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        // M3 Pill Search Bar
        item(key = "search_bar") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shadowElevation = 1.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (state.filter.searchQuery.isEmpty()) {
                            Text(
                                text = "Search merchant, card, or item",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                            )
                        }
                        BasicTextField(
                            value = state.filter.searchQuery,
                            onValueChange = onSearchChange,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (state.filter.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }, modifier = Modifier.size(32.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear search",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    } else {
                        IconButton(onClick = onToggleZeroApr, modifier = Modifier.size(32.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = "Toggle 0% APR filter",
                                tint = if (state.filter.zeroAprOnly) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        // Primary Filter Chips Row
        item(key = "primary_chips") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PrimaryChip(
                    label = "Active",
                    count = state.activeCount,
                    selected = state.filter.primaryFilter == PlansPrimaryFilter.ACTIVE,
                    onClick = { onSelectPrimaryFilter(PlansPrimaryFilter.ACTIVE) }
                )
                PrimaryChip(
                    label = "Completed",
                    count = state.completedCount,
                    selected = state.filter.primaryFilter == PlansPrimaryFilter.COMPLETED,
                    onClick = { onSelectPrimaryFilter(PlansPrimaryFilter.COMPLETED) }
                )
                PrimaryChip(
                    label = "By Card",
                    count = null,
                    selected = state.filter.primaryFilter == PlansPrimaryFilter.BY_CARD,
                    leadingIcon = Icons.Rounded.CreditCard,
                    onClick = { onSelectPrimaryFilter(PlansPrimaryFilter.BY_CARD) }
                )
                PrimaryChip(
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

        // List Toolbar with Sort, Export CSV & Category Chips
        item(key = "toolbar") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shadowElevation = 1.dp
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Filter plans",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Medium
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                    .clickable(onClick = onCycleSort)
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SwapVert,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = state.filter.sortMode.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(MaterialTheme.colorScheme.primary)
                                    .clickable(onClick = onExportCsv)
                                    .padding(horizontal = 12.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FileDownload,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = MaterialTheme.colorScheme.onPrimary
                                )
                                Text(
                                    text = "Export List",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    fontWeight = FontWeight.Medium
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
                        subtitle = "Create an installment plan to generate monthly schedules, monitor payoff progress, and receive timely alerts.",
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
            items(state.plans, key = { it.plan.id }) { pwd ->
                PlanListCard(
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
    pwd: PlanWithDetails,
    defaultCurrency: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val currency = pwd.card?.currency ?: defaultCurrency
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .pressScale(pressedScale = 0.985f, onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shadowElevation = 1.dp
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
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = planIconFor(pwd.plan.title, pwd.plan.category),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = pwd.plan.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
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

            // Progress Section
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.65f))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${pwd.paidCount} of ${pwd.totalCount} paid",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${pwd.progressPercent}%",
                        style = MaterialTheme.typography.bodySmall.tabular(),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                AnimatedPulseProgressBar(progress = pwd.progressFraction)
            }

            // 2x2 Metrics Grid
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MetricBox(
                        label = "Monthly",
                        value = "${Formatters.formatMoney(pwd.plan.monthlyAmount, currency)}/mo",
                        modifier = Modifier.weight(1f)
                    )
                    MetricBox(
                        label = "Remaining",
                        value = "${Formatters.formatMoney(pwd.remainingAmountCents, currency)} left",
                        highlight = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MetricBox(
                        label = "Total Cost",
                        value = "${pwd.plan.tenureMonths} mo (${Formatters.formatMoney(pwd.totalCostCents, currency)})",
                        modifier = Modifier.weight(1f)
                    )
                    MetricBox(
                        label = "Expected Payoff",
                        value = "Ends ${Formatters.formatShortMonthYear(java.time.YearMonth.from(pwd.expectedEndDate))}",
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
    modifier: Modifier = Modifier,
    highlight: Boolean = false,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.5f))
            .padding(8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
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
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall.tabular(),
                fontWeight = if (highlight) FontWeight.Bold else FontWeight.SemiBold,
                color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PrimaryChip(
    label: String,
    count: Int?,
    selected: Boolean,
    onClick: () -> Unit,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        leadingIcon = {
            when {
                selected -> Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                leadingIcon != null -> Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            }
        },
        label = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(text = label, style = MaterialTheme.typography.labelMedium)
                if (count != null) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(
                                if (selected) {
                                    MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.14f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                }
                            )
                            .padding(horizontal = 6.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = count.toString(),
                            style = MaterialTheme.typography.labelSmall.tabular()
                        )
                    }
                }
            }
        }
    )
}

@Composable
private fun SubFilterTag(
    text: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(
                if (selected) MaterialTheme.colorScheme.secondaryContainer
                else MaterialTheme.colorScheme.surfaceContainer
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) {
                MaterialTheme.colorScheme.onSecondaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
        )
    }
}
