package com.r2ops.tranche.ui.screens.simulator

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.r2ops.tranche.R
import com.r2ops.tranche.domain.calculator.AffordabilitySimulationResult
import com.r2ops.tranche.domain.calculator.AffordabilityVerdict
import com.r2ops.tranche.domain.calculator.BudgetCapSeverity
import com.r2ops.tranche.domain.calculator.BudgetCapStatus
import com.r2ops.tranche.domain.calculator.CardRankReason
import com.r2ops.tranche.domain.calculator.CardRecommendation
import com.r2ops.tranche.domain.calculator.TenureComparisonOption
import com.r2ops.tranche.domain.model.InterestType
import com.r2ops.tranche.domain.model.PaymentFrequency
import com.r2ops.tranche.domain.util.Formatters
import com.r2ops.tranche.ui.util.labelRes
import com.r2ops.tranche.ui.components.BadgeTone
import com.r2ops.tranche.ui.components.PulseStackTopBar
import com.r2ops.tranche.ui.components.StatusPillBadge
import com.r2ops.tranche.ui.components.TactileButton
import com.r2ops.tranche.ui.components.TactileCard
import com.r2ops.tranche.ui.components.TactileIconSquare
import com.r2ops.tranche.ui.theme.PulseTheme
import com.r2ops.tranche.ui.theme.monoTabular

@Composable
fun AffordabilitySimulatorScreen(
    state: AffordabilitySimulatorUiState,
    onBack: () -> Unit,
    onPriceChange: (String) -> Unit,
    onSelectCard: (Long) -> Unit,
    onSelectTenure: (Int) -> Unit,
    onAprChange: (String) -> Unit,
    onFeeChange: (String) -> Unit,
    onIncludeFeeInInstallmentsChange: (Boolean) -> Unit,
    onSelectInterestType: (InterestType) -> Unit = {},
    onSelectFrequency: (PaymentFrequency) -> Unit = {},
    onReset: () -> Unit,
    onAddCardFirst: () -> Unit,
    onCreatePlanFromSimulation: (
        cardId: Long?,
        priceCents: Long,
        tenureMonths: Int,
        aprText: String,
        feeCents: Long,
        includeFeeInInstallments: Boolean,
        interestType: InterestType,
        frequency: PaymentFrequency
    ) -> Unit
) {
    val pulseColors = PulseTheme.colors
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = pulseColors.cardSurface,
        unfocusedContainerColor = pulseColors.cardSurface,
        focusedBorderColor = pulseColors.borderInk,
        unfocusedBorderColor = pulseColors.outlineInk,
        focusedLabelColor = pulseColors.borderInk,
        cursorColor = pulseColors.borderInk
    )

    Scaffold(
        containerColor = pulseColors.canvas,
        topBar = {
            PulseStackTopBar(
                title = stringResource(R.string.simulator_title),
                onBackClick = onBack,
                actions = {
                    if (state.hasModifiedInputs) {
                        Box(modifier = Modifier.padding(end = 12.dp)) {
                            TactileIconSquare(
                                containerColor = pulseColors.cardSurface,
                                size = 36.dp,
                                cornerRadius = 11.dp,
                                onClick = onReset
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = stringResource(R.string.simulator_reset),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Inputs Card
            TactileCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = pulseColors.cardSurface,
                cornerRadius = 18.dp,
                shadowOffset = 3.dp
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.simulator_kicker),
                        style = MaterialTheme.typography.labelSmall.monoTabular(),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = state.priceText,
                        onValueChange = onPriceChange,
                        label = {
                            Text(stringResource(R.string.simulator_price_label, state.defaultCurrency))
                        },
                        placeholder = { Text(stringResource(R.string.simulator_price_placeholder)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Card Selector Chips
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(R.string.simulator_select_card),
                            style = MaterialTheme.typography.labelSmall.monoTabular(),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            state.activeCards.forEach { summary ->
                                val card = summary.card
                                val selected = state.selectedCardId == card.id
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) pulseColors.yellow else pulseColors.cardSurface,
                                    border = BorderStroke(1.5.dp, pulseColors.outlineInk),
                                    modifier = Modifier
                                        .height(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onSelectCard(card.id) }
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.padding(horizontal = 11.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(Color(card.colorArgb))
                                        )
                                        Text(
                                            text = "${card.nickname} ••${card.last4}",
                                            style = MaterialTheme.typography.labelMedium.monoTabular(),
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            color = if (selected) pulseColors.onFabContainer else pulseColors.borderInk
                                        )
                                    }
                                }
                            }

                            if (state.activeCards.isEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = pulseColors.cardSurface,
                                    border = BorderStroke(1.5.dp, pulseColors.outlineInk),
                                    modifier = Modifier
                                        .height(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable(onClick = onAddCardFirst)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(horizontal = 12.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = null,
                                            tint = pulseColors.borderInk,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = stringResource(R.string.plan_form_new_card),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            color = pulseColors.borderInk
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Frequency Chips
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(R.string.plan_form_frequency_header),
                            style = MaterialTheme.typography.labelSmall.monoTabular(),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PaymentFrequency.entries.forEach { freq ->
                                val selected = state.frequency == freq
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) pulseColors.yellow else pulseColors.cardSurface,
                                    border = BorderStroke(1.5.dp, pulseColors.outlineInk),
                                    modifier = Modifier
                                        .height(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onSelectFrequency(freq) }
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 12.dp)
                                    ) {
                                        Text(
                                            text = stringResource(freq.labelRes()),
                                            style = MaterialTheme.typography.labelMedium.monoTabular(),
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            color = if (selected) pulseColors.onFabContainer else pulseColors.borderInk
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Tenure Chips
                    val tenureChoices = if (state.frequency == PaymentFrequency.MONTHLY) {
                        listOf(3, 6, 10, 12, 18, 24, 36)
                    } else {
                        listOf(4, 6, 8, 12)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (state.frequency == PaymentFrequency.MONTHLY) {
                                stringResource(R.string.simulator_tenure_header, state.tenureMonths)
                            } else {
                                stringResource(R.string.plan_form_installment_count_header, state.tenureMonths)
                            },
                            style = MaterialTheme.typography.labelSmall.monoTabular(),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            tenureChoices.forEach { months ->
                                val selected = state.tenureMonths == months
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) pulseColors.yellow else pulseColors.cardSurface,
                                    border = BorderStroke(1.5.dp, pulseColors.outlineInk),
                                    modifier = Modifier
                                        .height(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onSelectTenure(months) }
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 12.dp)
                                    ) {
                                        Text(
                                            text = if (state.frequency == PaymentFrequency.MONTHLY) {
                                                stringResource(R.string.plan_form_tenure_chip, months)
                                            } else {
                                                stringResource(R.string.plan_form_installment_chip, months)
                                            },
                                            style = MaterialTheme.typography.labelMedium.monoTabular(),
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            color = if (selected) pulseColors.onFabContainer else pulseColors.borderInk
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Interest Method Chips
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(R.string.plan_form_interest_type_header),
                            style = MaterialTheme.typography.labelSmall.monoTabular(),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            InterestType.entries.forEach { method ->
                                val selected = state.interestType == method
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) pulseColors.yellow else pulseColors.cardSurface,
                                    border = BorderStroke(1.5.dp, pulseColors.outlineInk),
                                    modifier = Modifier
                                        .height(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onSelectInterestType(method) }
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 12.dp)
                                    ) {
                                        Text(
                                            text = stringResource(method.labelRes()),
                                            style = MaterialTheme.typography.labelMedium.monoTabular(),
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            color = if (selected) pulseColors.onFabContainer else pulseColors.borderInk
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // APR & Processing Fee
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = state.aprText,
                            onValueChange = onAprChange,
                            label = {
                                Text(
                                    stringResource(
                                        if (state.interestType == InterestType.FLAT_RATE) {
                                            R.string.plan_form_flat_rate_label
                                        } else {
                                            R.string.simulator_apr_label
                                        }
                                    )
                                )
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = fieldColors,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = state.feeText,
                            onValueChange = onFeeChange,
                            label = { Text(stringResource(R.string.simulator_fee_label)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = fieldColors,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onIncludeFeeInInstallmentsChange(!state.includeFeeInInstallments) }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Checkbox(
                            checked = state.includeFeeInInstallments,
                            onCheckedChange = onIncludeFeeInInstallmentsChange,
                            colors = CheckboxDefaults.colors(
                                checkedColor = pulseColors.borderInk,
                                uncheckedColor = pulseColors.outlineInk,
                                checkmarkColor = pulseColors.cardSurface
                            )
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.simulator_include_fee_label),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.simulator_include_fee_helper),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            val result = state.result
            if (result == null) {
                EmptySimulatorPromptCard()
            } else {
                VerdictHeroCard(
                    result = result,
                    includeFeeInInstallments = state.includeFeeInInstallments,
                    processingFeeCents = state.processingFeeCents
                )

                MonthlyJumpCard(result = result)

                if (result.budgetCapCheck.overallStatus != null || result.budgetCapCheck.cardStatus != null) {
                    SafeSpendCapImpactCard(result = result)
                }

                if (result.selectedCard != null) {
                    CreditLimitImpactCard(result = result)
                }

                FreedomDateImpactCard(result = result)

                if (state.tenureComparisons.size >= 2) {
                    TenureComparisonCard(
                        options = state.tenureComparisons,
                        frequency = state.frequency,
                        currencyCode = result.currencyCode,
                        onSelectTenure = onSelectTenure
                    )
                }

                if (state.cardRecommendations.size >= 2) {
                    BestCardRankerCard(
                        recommendations = state.cardRecommendations,
                        onSelectCard = onSelectCard
                    )
                }

                TactileButton(
                    onClick = {
                        if (state.activeCards.isNotEmpty()) {
                            onCreatePlanFromSimulation(
                                state.selectedCardId,
                                state.purchasePriceCents,
                                state.tenureMonths,
                                state.aprText.ifBlank { "0.0" },
                                state.processingFeeCents,
                                state.includeFeeInInstallments,
                                state.interestType,
                                state.frequency
                            )
                        } else {
                            onAddCardFirst()
                        }
                    },
                    containerColor = pulseColors.yellow,
                    contentColor = pulseColors.onFabContainer,
                    cornerRadius = 14.dp,
                    shadowOffset = 3.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(
                            if (state.activeCards.isNotEmpty()) {
                                R.string.simulator_cta_create_plan
                            } else {
                                R.string.simulator_cta_add_card
                            }
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun EmptySimulatorPromptCard() {
    val pulseColors = PulseTheme.colors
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
                containerColor = pulseColors.yellowSoft,
                size = 42.dp,
                cornerRadius = 11.dp,
                shadowOffset = 2.dp
            ) {
                Icon(
                    imageVector = Icons.Rounded.Calculate,
                    contentDescription = null,
                    tint = pulseColors.borderInk,
                    modifier = Modifier.size(21.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = stringResource(R.string.simulator_empty_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.simulator_empty_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun VerdictHeroCard(
    result: AffordabilitySimulationResult,
    includeFeeInInstallments: Boolean,
    processingFeeCents: Long
) {
    val pulseColors = PulseTheme.colors
    val (containerColor, verdictTone, verdictRes) = when (result.verdict) {
        AffordabilityVerdict.COMFORTABLE ->
            Triple(pulseColors.sageSoft, BadgeTone.SUCCESS, R.string.simulator_verdict_comfortable)
        AffordabilityVerdict.TIGHT ->
            Triple(pulseColors.peachSoft, BadgeTone.PENDING, R.string.simulator_verdict_tight)
        AffordabilityVerdict.OVER_BUDGET ->
            Triple(pulseColors.coralSoft, BadgeTone.ERROR, R.string.simulator_verdict_over_budget)
        AffordabilityVerdict.OVER_LIMIT ->
            Triple(pulseColors.coralSoft, BadgeTone.ERROR, R.string.simulator_verdict_over_limit)
    }

    TactileCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = containerColor,
        cornerRadius = 20.dp,
        shadowOffset = 4.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPillBadge(
                    text = stringResource(verdictRes),
                    tone = verdictTone,
                    showDot = true
                )
                if (result.effectiveAprPct > 0.0) {
                    StatusPillBadge(
                        text = stringResource(R.string.simulator_effective_apr, result.effectiveAprPct),
                        tone = BadgeTone.NEUTRAL
                    )
                }
            }

            Text(
                text = stringResource(
                    R.string.simulator_per_month,
                    Formatters.formatMoney(result.newMonthlyEmiCents, result.currencyCode)
                ),
                style = MaterialTheme.typography.headlineMedium.monoTabular(),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = stringResource(
                    R.string.simulator_total_cost_summary,
                    Formatters.formatMoney(result.totalCostCents, result.currencyCode),
                    Formatters.formatMoney(result.totalInterestAndFeeCents, result.currencyCode)
                ),
                style = MaterialTheme.typography.bodySmall.monoTabular(),
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (!includeFeeInInstallments && processingFeeCents > 0L) {
                Text(
                    text = stringResource(
                        R.string.simulator_first_month_outflow,
                        Formatters.formatMoney(result.firstMonthOutflowCents, result.currencyCode)
                    ),
                    style = MaterialTheme.typography.labelMedium.monoTabular(),
                    fontWeight = FontWeight.SemiBold,
                    color = pulseColors.borderInk
                )
            }
        }
    }
}

@Composable
private fun MonthlyJumpCard(result: AffordabilitySimulationResult) {
    val pulseColors = PulseTheme.colors
    val deltaText = if (result.monthlyJumpPercent != null) {
        stringResource(
            R.string.simulator_monthly_delta_pct,
            Formatters.formatMoney(result.monthlyJumpCents, result.currencyCode),
            result.monthlyJumpPercent
        )
    } else {
        stringResource(
            R.string.simulator_monthly_delta,
            Formatters.formatMoney(result.monthlyJumpCents, result.currencyCode)
        )
    }

    val deltaTone = when (result.verdict) {
        AffordabilityVerdict.OVER_LIMIT, AffordabilityVerdict.OVER_BUDGET -> BadgeTone.ERROR
        AffordabilityVerdict.TIGHT -> BadgeTone.PENDING
        AffordabilityVerdict.COMFORTABLE -> BadgeTone.PRIMARY_SOFT
    }
    val incrementColor = when (result.verdict) {
        AffordabilityVerdict.OVER_LIMIT, AffordabilityVerdict.OVER_BUDGET -> pulseColors.coral
        AffordabilityVerdict.TIGHT -> pulseColors.peach
        AffordabilityVerdict.COMFORTABLE -> pulseColors.yellow
    }

    TactileCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = pulseColors.cardSurface,
        cornerRadius = 18.dp,
        shadowOffset = 3.dp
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TactileIconSquare(
                        containerColor = pulseColors.blueSoft,
                        size = 32.dp,
                        cornerRadius = 9.dp,
                        shadowOffset = 1.dp
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.TrendingUp,
                            contentDescription = null,
                            tint = pulseColors.borderInk,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = stringResource(R.string.simulator_monthly_jump_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                StatusPillBadge(text = deltaText, tone = deltaTone)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.simulator_before_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = Formatters.formatMoney(result.currentMonthlyCommitmentCents, result.currencyCode),
                        style = MaterialTheme.typography.titleMedium.monoTabular(),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp).size(18.dp)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = stringResource(R.string.simulator_after_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = Formatters.formatMoney(result.projectedMonthlyCommitmentCents, result.currencyCode),
                        style = MaterialTheme.typography.titleMedium.monoTabular(),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            val totalProjected = result.projectedMonthlyCommitmentCents.coerceAtLeast(1L).toFloat()
            val baseWeight = (result.currentMonthlyCommitmentCents.toFloat() / totalProjected).coerceIn(0f, 1f)
            val newWeight = (1f - baseWeight).coerceIn(0f, 1f)
            val barShape = RoundedCornerShape(999.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(barShape)
                    .background(pulseColors.puttyWell)
                    .border(1.dp, pulseColors.outlineInk, barShape)
            ) {
                if (baseWeight > 0.01f) {
                    Box(
                        modifier = Modifier
                            .weight(baseWeight)
                            .fillMaxHeight()
                            .background(pulseColors.blue)
                    )
                }
                if (newWeight > 0.01f) {
                    Box(
                        modifier = Modifier
                            .weight(newWeight)
                            .fillMaxHeight()
                            .background(incrementColor)
                    )
                }
            }
        }
    }
}

@Composable
private fun SafeSpendCapImpactCard(result: AffordabilitySimulationResult) {
    val pulseColors = PulseTheme.colors
    val capCheck = result.budgetCapCheck
    val overall = capCheck.overallStatus
    val cardCap = capCheck.cardStatus
    if (overall == null && cardCap == null) return

    val (badgeText, badgeTone) = when {
        capCheck.isExceeded -> stringResource(R.string.simulator_cap_over) to BadgeTone.ERROR
        capCheck.hasWarning -> stringResource(R.string.simulator_cap_near) to BadgeTone.PENDING
        else -> stringResource(R.string.simulator_cap_fits) to BadgeTone.SUCCESS
    }

    TactileCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = pulseColors.cardSurface,
        cornerRadius = 18.dp,
        shadowOffset = 3.dp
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    TactileIconSquare(
                        containerColor = pulseColors.sageSoft,
                        size = 32.dp,
                        cornerRadius = 9.dp,
                        shadowOffset = 1.dp
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Calculate,
                            contentDescription = null,
                            tint = pulseColors.borderInk,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = stringResource(R.string.simulator_cap_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                StatusPillBadge(text = badgeText, tone = badgeTone)
            }

            if (overall != null) {
                BudgetCapBreakdownRow(
                    title = stringResource(R.string.simulator_cap_overall_label),
                    status = overall,
                    currencyCode = result.currencyCode
                )
            }

            if (overall != null && cardCap != null) {
                HorizontalDivider(color = pulseColors.outlineInk.copy(alpha = 0.25f))
            }

            if (cardCap != null) {
                BudgetCapBreakdownRow(
                    title = stringResource(R.string.simulator_cap_card_label, cardCap.label),
                    status = cardCap,
                    currencyCode = result.currencyCode
                )
            }
        }
    }
}

@Composable
private fun BudgetCapBreakdownRow(
    title: String,
    status: BudgetCapStatus,
    currencyCode: String
) {
    val pulseColors = PulseTheme.colors
    val capFloat = status.capCents.coerceAtLeast(1L).toFloat()
    val existingFrac = (status.currentCents.toFloat() / capFloat).coerceIn(0f, 1f)
    val addedCents = (status.projectedCents - status.currentCents).coerceAtLeast(0L)
    val addedFrac = (addedCents.toFloat() / capFloat).coerceIn(0f, 1f - existingFrac)
    val emptyFrac = (1f - existingFrac - addedFrac).coerceAtLeast(0f)
    val addedColor = when (status.severity) {
        BudgetCapSeverity.EXCEEDED -> pulseColors.coral
        BudgetCapSeverity.APPROACHING -> pulseColors.peach
        BudgetCapSeverity.NONE -> pulseColors.sage
    }
    val barShape = RoundedCornerShape(999.dp)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(end = 8.dp)
            )
            Text(
                text = stringResource(R.string.budget_tile_percent_cap, status.utilizationPercent),
                style = MaterialTheme.typography.labelMedium.monoTabular(),
                fontWeight = FontWeight.Bold,
                color = if (status.severity == BudgetCapSeverity.EXCEEDED) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(barShape)
                .background(pulseColors.puttyWell)
                .border(1.dp, pulseColors.outlineInk, barShape)
        ) {
            if (existingFrac > 0.005f) {
                Box(
                    modifier = Modifier
                        .weight(existingFrac)
                        .fillMaxHeight()
                        .background(pulseColors.blue)
                )
            }
            if (addedFrac > 0.005f) {
                Box(
                    modifier = Modifier
                        .weight(addedFrac)
                        .fillMaxHeight()
                        .background(addedColor)
                )
            }
            if (emptyFrac > 0.005f) {
                Spacer(modifier = Modifier.weight(emptyFrac))
            }
        }

        if (status.severity == BudgetCapSeverity.EXCEEDED) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Warning,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = stringResource(
                        R.string.simulator_cap_over_detail,
                        Formatters.formatMoney(status.projectedCents, currencyCode),
                        Formatters.formatMoney(status.overByCents, currencyCode),
                        Formatters.formatMoney(status.capCents, currencyCode)
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.error
                )
            }
        } else {
            Text(
                text = stringResource(
                    R.string.simulator_cap_headroom_detail,
                    Formatters.formatMoney(status.projectedCents, currencyCode),
                    Formatters.formatMoney(status.capCents, currencyCode),
                    Formatters.formatMoney(status.remainingCents, currencyCode)
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CreditLimitImpactCard(result: AffordabilitySimulationResult) {
    val card = result.selectedCard ?: return
    val pulseColors = PulseTheme.colors
    val limitCents = result.cardCreditLimitCents

    val (badgeText, badgeTone) = when {
        limitCents == null -> stringResource(R.string.simulator_limit_none) to BadgeTone.NEUTRAL
        result.exceedsCreditLimit -> stringResource(R.string.simulator_limit_over) to BadgeTone.ERROR
        (result.projectedUtilizationPercent ?: 0) >= 80 -> stringResource(R.string.simulator_limit_near) to BadgeTone.PENDING
        else -> stringResource(R.string.simulator_limit_fits) to BadgeTone.SUCCESS
    }

    TactileCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = pulseColors.cardSurface,
        cornerRadius = 18.dp,
        shadowOffset = 3.dp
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    TactileIconSquare(
                        containerColor = Color(card.colorArgb).copy(alpha = 0.2f),
                        size = 32.dp,
                        cornerRadius = 9.dp,
                        shadowOffset = 1.dp
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CreditCard,
                            contentDescription = null,
                            tint = pulseColors.borderInk,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.simulator_limit_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${card.nickname} ••${card.last4}",
                            style = MaterialTheme.typography.labelSmall.monoTabular(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                StatusPillBadge(text = badgeText, tone = badgeTone)
            }

            if (limitCents != null) {
                val beforePct = result.currentUtilizationPercent ?: 0
                val afterPct = result.projectedUtilizationPercent ?: 0
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.simulator_limit_utilization_change, beforePct, afterPct),
                        style = MaterialTheme.typography.labelLarge.monoTabular(),
                        fontWeight = FontWeight.Bold,
                        color = if (result.exceedsCreditLimit) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(
                            R.string.simulator_limit_locked_ratio,
                            Formatters.formatCompactMoney(result.projectedCardLockedCents, result.currencyCode),
                            Formatters.formatCompactMoney(limitCents, result.currencyCode)
                        ),
                        style = MaterialTheme.typography.labelSmall.monoTabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Dual-layer Utilization Progress Bar (existing locked vs projected total)
                val barShape = RoundedCornerShape(999.dp)
                val existingFrac = result.currentUtilizationFraction.coerceIn(0f, 1f)
                val addedFrac = (result.projectedUtilizationFraction - existingFrac).coerceIn(0f, 1f - existingFrac)
                val emptyFrac = (1f - existingFrac - addedFrac).coerceAtLeast(0f)
                val projectedColor = when {
                    result.exceedsCreditLimit -> pulseColors.coral
                    afterPct >= 80 -> pulseColors.peach
                    else -> pulseColors.sage
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                        .clip(barShape)
                        .background(pulseColors.puttyWell)
                        .border(1.dp, pulseColors.outlineInk, barShape)
                ) {
                    if (existingFrac > 0.005f) {
                        Box(
                            modifier = Modifier
                                .weight(existingFrac)
                                .fillMaxHeight()
                                .background(pulseColors.blue)
                        )
                    }
                    if (addedFrac > 0.005f) {
                        Box(
                            modifier = Modifier
                                .weight(addedFrac)
                                .fillMaxHeight()
                                .background(projectedColor)
                        )
                    }
                    if (emptyFrac > 0.005f) {
                        Spacer(modifier = Modifier.weight(emptyFrac))
                    }
                }

                if (result.exceedsCreditLimit) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(
                                R.string.simulator_limit_over_by,
                                Formatters.formatMoney(result.overLimitByCents, result.currencyCode)
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                } else {
                    Text(
                        text = stringResource(
                            R.string.simulator_limit_headroom,
                            Formatters.formatMoney(result.remainingHeadroomCents ?: 0L, result.currencyCode)
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Text(
                    text = stringResource(R.string.simulator_limit_missing_desc, card.nickname, card.last4),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun FreedomDateImpactCard(result: AffordabilitySimulationResult) {
    val pulseColors = PulseTheme.colors
    val currentLabel = result.currentFreedomMonth?.let { Formatters.formatShortMonthYear(it) }
        ?: stringResource(R.string.simulator_freedom_debt_free_now)
    val projectedLabel = Formatters.formatShortMonthYear(result.projectedFreedomMonth)

    val (shiftBadgeText, shiftTone, noteText) = when {
        !result.hadExistingFreedomDate -> Triple(
            stringResource(R.string.simulator_freedom_new_horizon, result.freedomShiftMonths),
            BadgeTone.SECONDARY_SOFT,
            stringResource(R.string.simulator_freedom_new_note, result.freedomShiftMonths, projectedLabel)
        )
        result.freedomShiftMonths == 0 -> Triple(
            stringResource(R.string.simulator_freedom_no_change),
            BadgeTone.SUCCESS,
            stringResource(R.string.simulator_freedom_same_note)
        )
        else -> Triple(
            stringResource(R.string.simulator_freedom_plus_months, result.freedomShiftMonths),
            if (result.freedomShiftMonths >= 12) BadgeTone.PENDING else BadgeTone.PRIMARY_SOFT,
            stringResource(R.string.simulator_freedom_shifted_note, result.freedomShiftMonths)
        )
    }

    TactileCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = pulseColors.cardSurface,
        cornerRadius = 18.dp,
        shadowOffset = 3.dp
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TactileIconSquare(
                        containerColor = pulseColors.lavenderSoft,
                        size = 32.dp,
                        cornerRadius = 9.dp,
                        shadowOffset = 1.dp
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EventAvailable,
                            contentDescription = null,
                            tint = pulseColors.borderInk,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = stringResource(R.string.simulator_freedom_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                StatusPillBadge(text = shiftBadgeText, tone = shiftTone)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.simulator_before_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = currentLabel,
                        style = MaterialTheme.typography.titleMedium.monoTabular(),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp).size(18.dp)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = stringResource(R.string.simulator_after_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = projectedLabel,
                        style = MaterialTheme.typography.titleMedium.monoTabular(),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Text(
                text = noteText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun TenureComparisonCard(
    options: List<TenureComparisonOption>,
    frequency: PaymentFrequency,
    currencyCode: String,
    onSelectTenure: (Int) -> Unit
) {
    val pulseColors = PulseTheme.colors
    TactileCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = pulseColors.cardSurface,
        cornerRadius = 18.dp,
        shadowOffset = 3.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column {
                Text(
                    text = stringResource(R.string.simulator_compare_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(R.string.simulator_compare_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                options.forEach { opt ->
                    val bg = if (opt.isSelected) pulseColors.yellowHighlight else pulseColors.puttyWell
                    val borderColor = if (opt.isSelected) pulseColors.borderInk else pulseColors.outlineInk
                    val tone = when (opt.verdict) {
                        AffordabilityVerdict.COMFORTABLE -> BadgeTone.SUCCESS
                        AffordabilityVerdict.TIGHT -> BadgeTone.PENDING
                        AffordabilityVerdict.OVER_BUDGET, AffordabilityVerdict.OVER_LIMIT -> BadgeTone.ERROR
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = bg,
                        border = BorderStroke(if (opt.isSelected) 2.dp else 1.2.dp, borderColor),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectTenure(opt.tenureMonths) }
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (frequency == PaymentFrequency.MONTHLY) {
                                        stringResource(R.string.plan_form_tenure_chip, opt.tenureMonths)
                                    } else {
                                        stringResource(R.string.plan_form_installment_chip, opt.tenureMonths)
                                    },
                                    style = MaterialTheme.typography.labelLarge.monoTabular(),
                                    fontWeight = FontWeight.Bold
                                )
                                if (opt.isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(pulseColors.yellow)
                                            .border(1.dp, pulseColors.borderInk, CircleShape)
                                    )
                                }
                            }

                            Text(
                                text = Formatters.formatMoney(opt.installmentAmountCents, currencyCode, showCents = false),
                                style = MaterialTheme.typography.titleMedium.monoTabular(),
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Text(
                                text = if (opt.totalInterestAndFeeCents > 0L) {
                                    stringResource(
                                        R.string.simulator_compare_extra,
                                        Formatters.formatCompactMoney(opt.totalInterestAndFeeCents, currencyCode)
                                    )
                                } else {
                                    stringResource(R.string.simulator_compare_no_extra)
                                },
                                style = MaterialTheme.typography.labelSmall.monoTabular(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            if (opt.effectiveAprPct > 0.0) {
                                Text(
                                    text = stringResource(R.string.simulator_compare_apr, opt.effectiveAprPct),
                                    style = MaterialTheme.typography.labelSmall.monoTabular(),
                                    color = pulseColors.borderInk,
                                    maxLines = 1
                                )
                            }

                            StatusPillBadge(
                                text = Formatters.formatShortMonthYear(opt.projectedFreedomMonth),
                                tone = tone
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BestCardRankerCard(
    recommendations: List<CardRecommendation>,
    onSelectCard: (Long) -> Unit
) {
    val pulseColors = PulseTheme.colors
    TactileCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = pulseColors.cardSurface,
        cornerRadius = 18.dp,
        shadowOffset = 3.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column {
                Text(
                    text = stringResource(R.string.simulator_best_card_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(R.string.simulator_best_card_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            recommendations.forEach { rec ->
                val bg = when {
                    rec.isRecommended -> pulseColors.sageSoft.copy(alpha = 0.65f)
                    rec.isSelected -> pulseColors.yellowHighlight
                    else -> pulseColors.puttyWell
                }
                val reasonRes = when (rec.rankReason) {
                    CardRankReason.BEST_OVERALL -> R.string.simulator_rank_reason_best
                    CardRankReason.LOWEST_UTILIZATION -> R.string.simulator_rank_reason_low_util
                    CardRankReason.LONGEST_FLOAT -> R.string.simulator_rank_reason_float
                    CardRankReason.NO_LIMIT_SET -> R.string.simulator_rank_reason_no_limit
                    CardRankReason.OVER_BUDGET_CAP -> R.string.simulator_rank_reason_over_budget
                    CardRankReason.OVER_CREDIT_LIMIT -> R.string.simulator_rank_reason_over_limit
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = bg,
                    border = BorderStroke(if (rec.isSelected) 2.dp else 1.2.dp, pulseColors.outlineInk),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelectCard(rec.card.id) }
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(Color(rec.card.colorArgb))
                                )
                                Text(
                                    text = "${rec.card.nickname} ••${rec.card.last4}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (rec.isRecommended) {
                                    StatusPillBadge(
                                        text = stringResource(R.string.simulator_best_card_badge),
                                        tone = BadgeTone.SUCCESS
                                    )
                                }
                            }
                            Text(
                                text = stringResource(reasonRes),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = rec.projectedUtilizationPercent?.let {
                                    stringResource(R.string.simulator_best_card_util, it)
                                } ?: stringResource(R.string.simulator_best_card_no_limit),
                                style = MaterialTheme.typography.labelMedium.monoTabular(),
                                fontWeight = FontWeight.Bold,
                                color = when (rec.verdict) {
                                    AffordabilityVerdict.OVER_LIMIT, AffordabilityVerdict.OVER_BUDGET -> MaterialTheme.colorScheme.error
                                    else -> MaterialTheme.colorScheme.onSurface
                                }
                            )
                            Text(
                                text = stringResource(R.string.simulator_best_card_float, rec.daysUntilStatementClose),
                                style = MaterialTheme.typography.labelSmall.monoTabular(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
