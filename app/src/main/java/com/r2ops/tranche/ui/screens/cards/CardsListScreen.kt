package com.r2ops.tranche.ui.screens.cards

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddCard
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.r2ops.tranche.R
import com.r2ops.tranche.domain.model.CardWithSummary
import com.r2ops.tranche.domain.util.Formatters
import com.r2ops.tranche.ui.components.AnimatedPulseProgressBar
import com.r2ops.tranche.ui.components.CardsListLoadingSkeleton
import com.r2ops.tranche.ui.components.CreditCardVisual
import com.r2ops.tranche.ui.components.PulseEmptyStateCard
import com.r2ops.tranche.ui.components.PulseStackTopBar
import com.r2ops.tranche.ui.components.TactileCard
import com.r2ops.tranche.ui.components.TactileIconSquare
import com.r2ops.tranche.ui.theme.PulseTheme
import com.r2ops.tranche.ui.theme.monoTabular
import java.util.Locale

@Composable
fun CardsListScreen(
    state: CardsUiState,
    onBack: () -> Unit,
    onOpenCardDetail: (Long) -> Unit,
    onAddCard: () -> Unit
) {
    val pulseColors = PulseTheme.colors

    Scaffold(
        containerColor = pulseColors.canvas,
        topBar = {
            PulseStackTopBar(
                title = stringResource(R.string.chrome_cards),
                onBackClick = onBack,
                actions = {
                    Box(modifier = Modifier.padding(end = 12.dp)) {
                        TactileIconSquare(
                            containerColor = pulseColors.yellow,
                            size = 36.dp,
                            cornerRadius = 11.dp,
                            onClick = onAddCard
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddCard,
                                contentDescription = stringResource(R.string.cd_add_card),
                                tint = pulseColors.onFabContainer,
                                modifier = Modifier.size(18.dp)
                            )
                        }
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
            if (state.isLoading) {
                item(key = "cards_loading") {
                    CardsListLoadingSkeleton()
                }
                return@LazyColumn
            }

            if (state.activeCards.isEmpty() && state.archivedCards.isEmpty()) {
                item(key = "empty_cards") {
                    PulseEmptyStateCard(
                        icon = Icons.Rounded.AddCard,
                        title = stringResource(R.string.cards_empty_title),
                        subtitle = stringResource(R.string.cards_empty_subtitle),
                        primaryActionLabel = stringResource(R.string.cards_empty_primary),
                        onPrimaryAction = onAddCard
                    )
                }
                return@LazyColumn
            }

            // Portfolio Overview Title & Connected Pill
            item(key = "overview_row") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.cards_portfolio_overview),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(pulseColors.yellow)
                                .border(1.dp, pulseColors.outlineInk, RoundedCornerShape(999.dp))
                                .padding(horizontal = 10.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.cards_connected_count, state.activeCards.size),
                                style = MaterialTheme.typography.labelSmall,
                                color = pulseColors.onFabContainer
                            )
                        }
                    }
                }
            }

            // Aggregate Summary Card (Warm Tactile Cream Block)
            item(key = "aggregate_summary") {
                TactileCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = pulseColors.creamCard,
                    borderWidth = 2.dp,
                    shadowOffset = 3.dp,
                    cornerRadius = 18.dp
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
                                text = stringResource(R.string.cards_total_allocation),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(pulseColors.lavenderSoft)
                                    .border(1.dp, pulseColors.outlineInk, RoundedCornerShape(8.dp))
                                    .padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(pulseColors.borderInk)
                                )
                                Text(
                                    text = stringResource(
                                        R.string.cards_percent_locked,
                                        String.format(Locale.US, "%.1f", state.lockedPercent * 100f)
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = pulseColors.borderInk
                                )
                            }
                        }

                        Column {
                            Text(
                                text = Formatters.formatMoney(state.totalCreditLimitCents, state.currencyCode),
                                style = MaterialTheme.typography.displaySmall.monoTabular(),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.cards_aggregated_caption, state.activeCards.size),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        HorizontalDivider(
                            thickness = 1.dp,
                            color = pulseColors.outlineInk.copy(alpha = 0.35f)
                        )

                        AnimatedPulseProgressBar(
                            progress = state.lockedPercent,
                            color = pulseColors.coral,
                            trackColor = pulseColors.puttyWell,
                            remainingTrackColor = pulseColors.sage.copy(alpha = 0.65f),
                            height = 16.dp
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.cards_locked_value,
                                    Formatters.formatMoney(state.totalLockedCents, state.currencyCode)
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(
                                    R.string.cards_available_value,
                                    Formatters.formatMoney(state.totalAvailableCents, state.currencyCode)
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Section Subheading
            item(key = "cards_subheading") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.cards_list_heading),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.cards_active_portfolios),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Active Cards Feed
            itemsIndexed(state.activeCards, key = { _, s -> s.card.id }) { idx, summary ->
                CardPortfolioItem(
                    index = idx,
                    summary = summary,
                    modifier = Modifier.animateItem(),
                    onClick = { onOpenCardDetail(summary.card.id) }
                )
            }

            // Archived Cards if any
            if (state.archivedCards.isNotEmpty()) {
                item(key = "archived_header") {
                    Text(
                        text = stringResource(R.string.cards_archived_header, state.archivedCards.size),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
                itemsIndexed(state.archivedCards, key = { _, s -> "arch_${s.card.id}" }) { idx, summary ->
                    CardPortfolioItem(
                        index = idx,
                        summary = summary,
                        modifier = Modifier.animateItem(),
                        onClick = { onOpenCardDetail(summary.card.id) }
                    )
                }
            }

            // Dashed Tactile "+ Add New Credit Card" Button
            item(key = "add_card_cta") {
                val shape = RoundedCornerShape(18.dp)
                Box(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .offset(y = 3.dp)
                            .clip(shape)
                            .background(pulseColors.shadowInk)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .background(pulseColors.cardSurface)
                            .clickable(onClick = onAddCard)
                            .padding(vertical = 15.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.matchParentSize()) {
                            drawRoundRect(
                                color = pulseColors.outlineInk,
                                cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
                                style = Stroke(
                                    width = 2.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                                )
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TactileIconSquare(
                                containerColor = pulseColors.yellow,
                                size = 28.dp,
                                cornerRadius = 8.dp,
                                shadowOffset = 1.dp
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = pulseColors.inkOnAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(
                                text = stringResource(R.string.cards_add_new_cta),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CardPortfolioItem(
    index: Int,
    summary: CardWithSummary,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val card = summary.card
    val pulseColors = PulseTheme.colors
    val metricColorPairs = listOf(
        pulseColors.yellowSoft to pulseColors.blueSoft,
        pulseColors.sageSoft to pulseColors.lavenderSoft,
        pulseColors.coralSoft to pulseColors.yellowSoft
    )
    val summaryAccents = listOf(
        pulseColors.coral,
        pulseColors.lavender,
        pulseColors.sage
    )
    val (limitBg, cycleBg) = metricColorPairs[index % metricColorPairs.size]
    val accentColor = summaryAccents[index % summaryAccents.size]

    TactileCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = pulseColors.cardSurface,
        borderWidth = 2.dp,
        shadowOffset = 3.dp,
        cornerRadius = 18.dp,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CreditCardVisual(card = card)

            // Pastel Metric Blocks
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TactileCard(
                    modifier = Modifier.weight(1f),
                    containerColor = limitBg,
                    borderWidth = 1.dp,
                    shadowOffset = 2.dp,
                    cornerRadius = 12.dp
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = stringResource(R.string.cards_credit_limit),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = card.creditLimit?.let {
                                Formatters.formatMoney(it, card.currency, showCents = false)
                            } ?: stringResource(R.string.label_not_set),
                            style = MaterialTheme.typography.titleMedium.monoTabular(),
                            fontWeight = FontWeight.Bold
                        )
                        val remainingPct = (100 - summary.utilizationPercent).coerceIn(0, 100)
                        Text(
                            text = stringResource(R.string.cards_percent_remaining, remainingPct),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                TactileCard(
                    modifier = Modifier.weight(1f),
                    containerColor = cycleBg,
                    borderWidth = 1.dp,
                    shadowOffset = 2.dp,
                    cornerRadius = 12.dp
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = stringResource(R.string.cards_payment_cycle),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = stringResource(R.string.cards_due_ordinal, Formatters.formatOrdinal(card.dueDay)),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.cards_statement_closes, Formatters.formatOrdinal(card.statementDay)),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Putty Installment Summary Tile
            TactileCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = pulseColors.puttyWell,
                borderWidth = 1.dp,
                shadowOffset = 2.dp,
                cornerRadius = 12.dp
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(accentColor)
                                    .border(1.dp, pulseColors.outlineInk, RoundedCornerShape(7.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ViewCarousel,
                                    contentDescription = null,
                                    tint = pulseColors.inkOnAccent,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Text(
                                text = stringResource(R.string.cards_active_installments, summary.activePlans.size),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(accentColor.copy(alpha = 0.85f))
                                .border(1.dp, pulseColors.outlineInk, RoundedCornerShape(7.dp))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.cards_monthly_rate,
                                    Formatters.formatMoney(summary.monthlyCommitmentCents, card.currency, showCents = false)
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = pulseColors.inkOnAccent
                            )
                        }
                    }

                    AnimatedPulseProgressBar(
                        progress = summary.utilizationFraction,
                        color = Color(card.colorArgb),
                        trackColor = pulseColors.canvas,
                        height = 10.dp
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(
                                R.string.cards_locked_amount,
                                Formatters.formatMoney(summary.lockedAmountCents, card.currency)
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(
                                if (summary.activePlans.isEmpty()) R.string.cards_no_active_locks else R.string.cards_amortizing_nicely
                            ),
                            style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
