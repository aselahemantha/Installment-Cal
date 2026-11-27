package com.nebulatech.installmentpulse.ui.screens.plans

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.nebulatech.installmentpulse.domain.calculator.AmortizationCalculator
import com.nebulatech.installmentpulse.domain.model.Installment
import com.nebulatech.installmentpulse.domain.model.InstallmentStatus
import com.nebulatech.installmentpulse.domain.model.PlanStatus
import com.nebulatech.installmentpulse.domain.model.PlanWithDetails
import com.nebulatech.installmentpulse.domain.util.Formatters
import com.nebulatech.installmentpulse.ui.components.AnimatedPulseProgressBar
import com.nebulatech.installmentpulse.ui.components.BadgeTone
import com.nebulatech.installmentpulse.ui.components.PulseStackTopBar
import com.nebulatech.installmentpulse.ui.components.StatusPillBadge
import com.nebulatech.installmentpulse.ui.components.planIconFor
import com.nebulatech.installmentpulse.ui.components.pressScale
import com.nebulatech.installmentpulse.ui.theme.tabular
import kotlin.math.roundToLong

@Composable
fun PlanDetailScreen(
    planWithDetails: PlanWithDetails?,
    defaultCurrency: String,
    onBack: () -> Unit,
    onEditPlan: (Long) -> Unit,
    onToggleInstallmentPaid: (Long, Boolean) -> Unit,
    onForeclosePlan: (Long, Long) -> Unit,
    onDeletePlan: (Long) -> Unit
) {
    var showForecloseDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            PulseStackTopBar(
                title = "Plan Details",
                onBackClick = onBack,
                actions = {
                    if (planWithDetails != null) {
                        IconButton(onClick = { onEditPlan(planWithDetails.plan.id) }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit Plan")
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
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shadowElevation = 2.dp
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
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
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = planIconFor(plan.title, plan.category),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(26.dp)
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
                                PlanStatus.COMPLETED -> StatusPillBadge("Completed", BadgeTone.SECONDARY_SOFT)
                                PlanStatus.FORECLOSED -> StatusPillBadge("Settled Early", BadgeTone.PRIMARY_SOFT)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "Monthly Charge",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = Formatters.formatMoney(plan.monthlyAmount, currency),
                                    style = MaterialTheme.typography.headlineSmall.tabular(),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "Remaining Balance",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = Formatters.formatMoney(planWithDetails.remainingAmountCents, currency),
                                    style = MaterialTheme.typography.headlineSmall.tabular(),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${planWithDetails.paidCount} of ${planWithDetails.totalCount} paid",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "Ends ${Formatters.formatFullDate(planWithDetails.expectedEndDate)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            AnimatedPulseProgressBar(progress = planWithDetails.progressFraction)
                        }
                    }
                }
            }

            // True Cost & Effective APR Card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "True Cost Breakdown",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            TrueCostStat("Principal", Formatters.formatMoney(plan.principal, currency))
                            TrueCostStat("Fees + Interest", Formatters.formatMoney((planWithDetails.totalCostCents - plan.principal).coerceAtLeast(0L), currency))
                            TrueCostStat("Effective APR", "${String.format("%.1f", effectiveApr)}%")
                        }
                        if (!plan.notes.isNullOrBlank()) {
                            Text(
                                text = "Notes: ${plan.notes}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (plan.status == PlanStatus.ACTIVE) {
                            FilledTonalButton(
                                onClick = { showForecloseDialog = true },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Gavel,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.size(6.dp))
                                Text("Close Plan Early (Foreclose)")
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
                mutableStateOf(String.format("%.2f", settlementPreview.netSettlementCents / 100.0))
            }
            AlertDialog(
                onDismissRequest = { showForecloseDialog = false },
                title = { Text("Close Plan Early") },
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
                title = { Text("Delete Plan?") },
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
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.tabular(),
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
    val isPaid = installment.status == InstallmentStatus.PAID
    val rowBg by animateColorAsState(
        targetValue = if (isPaid) {
            MaterialTheme.colorScheme.surfaceContainerLow
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
        },
        animationSpec = tween(250),
        label = "inst_row_bg"
    )
    val circleBg by animateColorAsState(
        targetValue = if (isPaid) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        animationSpec = tween(250),
        label = "inst_circle_bg"
    )
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isPlanEditable) {
                    Modifier.pressScale(pressedScale = 0.985f, onClick = onTogglePaid)
                } else Modifier
            ),
        shape = RoundedCornerShape(12.dp),
        color = rowBg,
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(circleBg),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(targetState = isPaid, label = "inst_lead_icon") { paid ->
                        Icon(
                            imageVector = if (paid) Icons.Rounded.CheckCircle else Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = if (paid) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Column {
                    Text(
                        text = "Installment ${installment.number} of $totalCount",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (isPaid && installment.paidDate != null) {
                            "Paid on ${Formatters.formatFullDate(installment.paidDate)}"
                        } else {
                            "Due ${Formatters.formatFullDate(installment.dueDate)}"
                        },
                        style = MaterialTheme.typography.bodySmall,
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
                        style = MaterialTheme.typography.titleSmall.tabular(),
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
                            tint = if (paid) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                        )
                    }
                }
            }
        }
    }
}
