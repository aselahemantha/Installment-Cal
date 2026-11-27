package com.nebulatech.installmentpulse.ui.screens.cards

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddCard
import androidx.compose.material.icons.rounded.DynamicFeed
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nebulatech.installmentpulse.domain.model.CardWithSummary
import com.nebulatech.installmentpulse.domain.util.Formatters
import com.nebulatech.installmentpulse.ui.components.AnimatedPulseProgressBar
import com.nebulatech.installmentpulse.ui.components.CreditCardVisual
import com.nebulatech.installmentpulse.ui.components.PulseEmptyStateCard
import com.nebulatech.installmentpulse.ui.components.PulseStackTopBar
import com.nebulatech.installmentpulse.ui.components.pressScale
import com.nebulatech.installmentpulse.ui.theme.PulseTheme
import com.nebulatech.installmentpulse.ui.theme.tabular

@Composable
fun CardsListScreen(
    state: CardsUiState,
    onBack: () -> Unit,
    onOpenCardDetail: (Long) -> Unit,
    onAddCard: () -> Unit
) {
    val pulseColors = PulseTheme.colors

    Scaffold(
        topBar = {
            PulseStackTopBar(
                title = "Cards",
                onBackClick = onBack,
                actions = {
                    IconButton(onClick = onAddCard) {
                        Icon(
                            imageVector = Icons.Rounded.AddCard,
                            contentDescription = "Add Card",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (state.activeCards.isEmpty() && state.archivedCards.isEmpty()) {
                item(key = "empty_cards") {
                    PulseEmptyStateCard(
                        icon = Icons.Rounded.AddCard,
                        title = "Add your credit cards",
                        subtitle = "Track credit limits, statement dates, payment due days, and installment locks. Only the last 4 digits are ever stored.",
                        primaryActionLabel = "Add Your First Card",
                        onPrimaryAction = onAddCard
                    )
                }
                return@LazyColumn
            }

            // Top Overview Row
            item(key = "overview_row") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Portfolio Overview",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(MaterialTheme.colorScheme.secondaryContainer)
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "${state.activeCards.size} Connected",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }

            // Aggregate Summary Card
            item(key = "aggregate_summary") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = pulseColors.primaryFixed,
                    shadowElevation = 2.dp
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "TOTAL CREDIT ALLOCATION",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = pulseColors.onPrimaryFixedVariant
                            )
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.75f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PieChart,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "${String.format("%.1f", state.lockedPercent * 100f)}% locked",
                                    style = MaterialTheme.typography.labelSmall.tabular(),
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        Column {
                            Text(
                                text = Formatters.formatMoney(state.totalCreditLimitCents, state.currencyCode),
                                style = MaterialTheme.typography.displaySmall.tabular(),
                                fontWeight = FontWeight.Bold,
                                color = pulseColors.onPrimaryFixed
                            )
                            Text(
                                text = "Aggregated line of credit across ${state.activeCards.size} active cards",
                                style = MaterialTheme.typography.bodySmall,
                                color = pulseColors.onPrimaryFixedVariant
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            AnimatedPulseProgressBar(
                                progress = state.lockedPercent,
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = pulseColors.onPrimaryFixed.copy(alpha = 0.15f)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Locked in plans: ${Formatters.formatMoney(state.totalLockedCents, state.currencyCode)}",
                                    style = MaterialTheme.typography.labelSmall.tabular(),
                                    color = pulseColors.onPrimaryFixedVariant
                                )
                                Text(
                                    text = "Available: ${Formatters.formatMoney(state.totalAvailableCents, state.currencyCode)}",
                                    style = MaterialTheme.typography.labelSmall.tabular(),
                                    fontWeight = FontWeight.SemiBold,
                                    color = pulseColors.onPrimaryFixed
                                )
                            }
                        }
                    }
                }
            }

            // Active Cards Feed
            items(state.activeCards, key = { it.card.id }) { summary ->
                CardPortfolioItem(
                    summary = summary,
                    modifier = Modifier.animateItem(),
                    onClick = { onOpenCardDetail(summary.card.id) }
                )
            }

            // Archived Cards if any
            if (state.archivedCards.isNotEmpty()) {
                item(key = "archived_header") {
                    Text(
                        text = "Archived Cards (${state.archivedCards.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
                items(state.archivedCards, key = { "arch_${it.card.id}" }) { summary ->
                    CardPortfolioItem(
                        summary = summary,
                        modifier = Modifier.animateItem(),
                        onClick = { onOpenCardDetail(summary.card.id) }
                    )
                }
            }

            // Add New Credit Card Tactile Button
            item(key = "add_card_cta") {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pressScale(pressedScale = 0.985f, onClick = onAddCard),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    shadowElevation = 1.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(pulseColors.primaryFixed),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = pulseColors.onPrimaryFixed,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.size(10.dp))
                        Text(
                            text = "Add New Credit Card",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CardPortfolioItem(
    summary: CardWithSummary,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val card = summary.card
    val pulseColors = PulseTheme.colors
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .pressScale(pressedScale = 0.985f, onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CreditCardVisual(card = card)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .padding(10.dp)
                ) {
                    Text(
                        text = "Credit Limit",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = card.creditLimit?.let {
                            Formatters.formatMoney(it, card.currency, showCents = false)
                        } ?: "Not set",
                        style = MaterialTheme.typography.titleMedium.tabular(),
                        fontWeight = FontWeight.SemiBold
                    )
                    val remainingPct = (100 - summary.utilizationPercent).coerceIn(0, 100)
                    Text(
                        text = "$remainingPct% remaining",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .padding(10.dp)
                ) {
                    Text(
                        text = "Payment Cycle",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Event,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Due ${Formatters.formatOrdinal(card.dueDay)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        text = "Statement closes ${Formatters.formatOrdinal(card.statementDay)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DynamicFeed,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Active Installments: ${summary.activePlans.size} plans",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(pulseColors.primaryFixed)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "${Formatters.formatMoney(summary.monthlyCommitmentCents, card.currency, showCents = false)} / mo",
                            style = MaterialTheme.typography.labelSmall.tabular(),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                AnimatedPulseProgressBar(progress = summary.utilizationFraction)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Locked amount: ${Formatters.formatMoney(summary.lockedAmountCents, card.currency)}",
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (summary.activePlans.isEmpty()) "No active locks" else "Amortizing",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
