package com.r2ops.tranche.ui.screens.plans

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.r2ops.tranche.domain.calculator.AmortizationCalculator
import com.r2ops.tranche.domain.model.Installment
import com.r2ops.tranche.domain.model.InstallmentStatus
import com.r2ops.tranche.domain.model.PlanStatus
import com.r2ops.tranche.domain.model.PlanWithDetails
import com.r2ops.tranche.domain.util.Formatters
import com.r2ops.tranche.ui.components.AnimatedPulseProgressBar
import com.r2ops.tranche.ui.components.BadgeTone
import com.r2ops.tranche.ui.components.PlanDetailLoadingSkeleton
import com.r2ops.tranche.ui.components.PulseStackTopBar
import com.r2ops.tranche.ui.components.StatusPillBadge
import com.r2ops.tranche.ui.components.TactileButton
import com.r2ops.tranche.ui.components.TactileCard
import com.r2ops.tranche.ui.components.TactileIconSquare
import com.r2ops.tranche.ui.components.planIconFor
import com.r2ops.tranche.ui.theme.PulseTheme
import com.r2ops.tranche.ui.theme.monoTabular
import java.util.Locale
import kotlin.math.roundToLong

@Composable
fun PlanDetailScreen(
    planWithDetails: PlanWithDetails?,
    defaultCurrency: String,
    onBack: () -> Unit,
    onEditPlan: (Long) -> Unit,
    onToggleInstallmentPaid: (Long, Boolean) -> Unit,
    onForeclosePlan: (Long, Long) -> Unit,
    onDeletePlan: (Long) -> Unit,
    isLoading: Boolean = false
) {
    val pulseColors = PulseTheme.colors
    var showForecloseDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = pulseColors.canvas,
        topBar = {
            PulseStackTopBar(
                title = "Plan Details",
                onBackClick = onBack,
                actions = {
                    if (planWithDetails != null) {
                        IconButton(onClick = { onEditPlan(planWithDetails.plan.id) }) {
                            Icon(
                                Icons.Rounded.Edit,
                                contentDescription = "Edit Plan",
                                tint = pulseColors.borderInk
                            )
                        }
                        IconButton(onClick = { showDeleteDialog = true }) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete Plan",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        if (planWithDetails == null && isLoading) {
            PlanDetailLoadingSkeleton(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            )
            return@Scaffold
        }

        if (planWithDetails == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text("Plan not found", style = MaterialTheme.typography.bodyLarge)
            }
            return@Scaffold
        }

        val plan = planWithDetails.plan
        val currency = planWithDetails.card?.currency ?: defaultCurrency
        val effectiveApr = remember(plan) {
            AmortizationCalculator.calculateEffectiveAnnualRate(
                principalCents = plan.principal,
                monthlyAmountCents = plan.monthlyAmount,
                tenureMonths = plan.tenureMonths,
                processingFeeCents = plan.processingFee
            )
        }
        val settlementPreview = remember(planWithDetails) {
            AmortizationCalculator.calculateEarlySettlement(plan, planWithDetails.installments)
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hero Summary Card
            item {
                TactileCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = pulseColors.cardSurface,
                    cornerRadius = 20.dp,
                    shadowOffset = 4.dp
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
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                TactileIconSquare(
                                    containerColor = pulseColors.yellowSoft,
                                    size = 46.dp,
                                    cornerRadius = 12.dp,
                                    shadowOffset = 2.dp
                                ) {
                                    Icon(
                                        imageVector = planIconFor(plan.title, plan.category),
                                        contentDescription = null,
                                        tint = pulseColors.borderInk,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = plan.title,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${plan.merchant ?: "Merchant"} · ${planWithDetails.card?.nickname ?: "Card"} •••• ${planWithDetails.card?.last4 ?: "----"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            when (plan.status) {
                                PlanStatus.ACTIVE -> StatusPillBadge("Active", BadgeTone.SUCCESS, showDot = true)
                                PlanStatus.COMPLETED -> StatusPillBadge("Completed", BadgeTone.NEUTRAL)
                                PlanStatus.FORECLOSED -> StatusPillBadge("Settled Early", BadgeTone.PRIMARY_SOFT)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = pulseColors.puttyWell,
                                border = BorderStroke(1.dp, pulseColors.outlineInk),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = "MONTHLY CHARGE",
                                        style = MaterialTheme.typography.labelSmall.monoTabular(),
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = Formatters.formatMoney(plan.monthlyAmount, currency),
                                        style = MaterialTheme.typography.titleLarge.monoTabular(),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = pulseColors.yellowHighlight,
                                border = BorderStroke(1.dp, pulseColors.outlineInk),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = "REMAINING",
                                        style = MaterialTheme.typography.labelSmall.monoTabular(),
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = Formatters.formatMoney(planWithDetails.remainingAmountCents, currency),
                                        style = MaterialTheme.typography.titleLarge.monoTabular(),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${planWithDetails.paidCount} of ${planWithDetails.totalCount} paid",
                                    style = MaterialTheme.typography.labelSmall.monoTabular(),
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Ends ${Formatters.formatFullDate(planWithDetails.expectedEndDate)}",
                                    style = MaterialTheme.typography.labelSmall.monoTabular(),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            AnimatedPulseProgressBar(
                                progress = planWithDetails.progressFraction,
                                color = pulseColors.yellow,
                                height = 12.dp
                            )
                        }
                    }
                }
            }

            // True Cost & Effective APR Card
            item {
                TactileCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = pulseColors.creamCard,
                    cornerRadius = 18.dp,
                    shadowOffset = 3.dp
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "True Cost Breakdown",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            TrueCostStat("PRINCIPAL", Formatters.formatMoney(plan.principal, currency))
                            TrueCostStat("FEES + INTEREST", Formatters.formatMoney((planWithDetails.totalCostCents - plan.principal).coerceAtLeast(0L), currency))
                            TrueCostStat("EFFECTIVE APR", "${String.format(Locale.US, "%.1f", effectiveApr)}%")
                        }
                        if (!plan.notes.isNullOrBlank()) {
                            Text(
                                text = "Notes: ${plan.notes}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (plan.status == PlanStatus.ACTIVE) {
                            TactileButton(
                                onClick = { showForecloseDialog = true },
                                containerColor = pulseColors.coralSoft,
                                contentColor = pulseColors.borderInk,
                                cornerRadius = 12.dp,
                                shadowOffset = 2.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Gavel,
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.size(6.dp))
                                Text(
                                    text = "Close Plan Early (Foreclose)",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Installment Schedule Header
            item {
                Text(
                    text = "Installment Schedule",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            items(planWithDetails.installments, key = { it.id }) { inst ->
                InstallmentRow(
                    installment = inst,
                    totalCount = planWithDetails.totalCount,
                    currencyCode = currency,
                    isPlanEditable = plan.status != PlanStatus.FORECLOSED,
                    onTogglePaid = {
                        onToggleInstallmentPaid(inst.id, inst.status != InstallmentStatus.PAID)
                    }
                )
            }
        }

        if (showForecloseDialog) {
            var settlementInput by remember(settlementPreview.netSettlementCents) {
                mutableStateOf(String.format(Locale.US, "%.2f", settlementPreview.netSettlementCents / 100.0))
            }
            AlertDialog(
                onDismissRequest = { showForecloseDialog = false },
                containerColor = pulseColors.cardSurface,
                title = { Text("Close Plan Early", fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Remaining scheduled: ${Formatters.formatMoney(settlementPreview.remainingScheduledCents, currency)} across ${settlementPreview.remainingInstallments} installments.",
                            style = MaterialTheme.typography.bodySmall
                        )
                        OutlinedTextField(
                            value = settlementInput,
                            onValueChange = { settlementInput = it },
                            label = { Text("Settlement Amount") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val cents = ((settlementInput.toDoubleOrNull() ?: 0.0) * 100.0).roundToLong()
                            onForeclosePlan(plan.id, cents)
                            showForecloseDialog = false
                        }
                    ) {
                        Text("Confirm Settlement")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showForecloseDialog = false }) {
                        Text("Cancel")
                    }
                }
            )
        }

        if (showDeleteDialog) {
            AlertDialog(
                onDismissRequest = { showDeleteDialog = false },
                containerColor = pulseColors.cardSurface,
                title = { Text("Delete Plan?", fontWeight = FontWeight.Bold) },
                text = { Text("This will permanently remove \"${plan.title}\" and all its scheduled installments.") },
                confirmButton = {
                    Button(
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        ),
                        onClick = {
                            showDeleteDialog = false
                            onDeletePlan(plan.id)
                        }
                    ) {
                        Text("Delete")
                    }
                },
                dismissButton = {
                    OutlinedButton(onClick = { showDeleteDialog = false }) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}

@Composable
private fun TrueCostStat(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.monoTabular(),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.monoTabular(),
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun InstallmentRow(
    installment: Installment,
    totalCount: Int,
    currencyCode: String,
    isPlanEditable: Boolean,
    onTogglePaid: () -> Unit
) {
    val pulseColors = PulseTheme.colors
    val isPaid = installment.status == InstallmentStatus.PAID
    val rowBg by animateColorAsState(
        targetValue = if (isPaid) pulseColors.sageSoft.copy(alpha = 0.45f) else pulseColors.cardSurface,
        animationSpec = tween(250),
        label = "inst_row_bg"
    )
    val squareBg by animateColorAsState(
        targetValue = if (isPaid) pulseColors.sage else pulseColors.puttyWell,
        animationSpec = tween(250),
        label = "inst_circle_bg"
    )

    TactileCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = rowBg,
        cornerRadius = 14.dp,
        shadowOffset = 2.dp,
        onClick = if (isPlanEditable) onTogglePaid else null
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                TactileIconSquare(
                    containerColor = squareBg,
                    size = 36.dp,
                    cornerRadius = 10.dp,
                    shadowOffset = 1.dp
                ) {
                    AnimatedContent(targetState = isPaid, label = "inst_lead_icon") { paid ->
                        Icon(
                            imageVector = if (paid) Icons.Rounded.CheckCircle else Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = if (paid) pulseColors.inkOnAccent else pulseColors.borderInk,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Column {
                    Text(
                        text = "Installment ${installment.number} of $totalCount",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isPaid && installment.paidDate != null) {
                            "Paid ${Formatters.formatFullDate(installment.paidDate)}"
                        } else {
                            "Due ${Formatters.formatFullDate(installment.dueDate)}"
                        },
                        style = MaterialTheme.typography.labelSmall.monoTabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = Formatters.formatMoney(installment.amount, currencyCode),
                        style = MaterialTheme.typography.titleSmall.monoTabular(),
                        fontWeight = FontWeight.Bold
                    )
                    val (badgeText, tone) = when (installment.status) {
                        InstallmentStatus.PAID -> "Paid" to BadgeTone.SUCCESS
                        InstallmentStatus.UPCOMING -> "Upcoming" to BadgeTone.UPCOMING
                        InstallmentStatus.MISSED -> "Missed" to BadgeTone.ERROR
                        InstallmentStatus.MISMATCH -> "Mismatch" to BadgeTone.PENDING
                    }
                    StatusPillBadge(text = badgeText, tone = tone)
                }

                if (isPlanEditable) {
                    AnimatedContent(targetState = isPaid, label = "inst_toggle_icon") { paid ->
                        Icon(
                            imageVector = if (paid) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = if (paid) "Mark unpaid" else "Mark paid",
                            tint = pulseColors.borderInk
                        )
                    }
                }
            }
        }
    }
}
