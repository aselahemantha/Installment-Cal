package com.r2ops.tranche.ui.screens.plans

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.r2ops.tranche.R
import com.r2ops.tranche.domain.calculator.AmortizationCalculator
import com.r2ops.tranche.domain.model.Installment
import com.r2ops.tranche.domain.model.InstallmentPlan
import com.r2ops.tranche.domain.model.InstallmentStatus
import com.r2ops.tranche.domain.model.InterestType
import com.r2ops.tranche.domain.model.PaymentFrequency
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
import com.r2ops.tranche.ui.util.labelRes
import com.r2ops.tranche.ui.components.TactileIconSquare
import com.r2ops.tranche.ui.components.planIconFor
import com.r2ops.tranche.ui.theme.PulseTheme
import com.r2ops.tranche.ui.theme.monoTabular
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.roundToLong

private const val PLAN_DETAIL_HEADER_ITEMS = 4

/**
 * Finds the index in [installments] of the earliest-due unpaid installment (the active item to complete next),
 * or -1 if the schedule is empty or all installments are already paid.
 */
internal fun findCurrentInstallmentIndex(installments: List<Installment>): Int {
    val targetId = installments
        .filter { it.status != InstallmentStatus.PAID }
        .minByOrNull { it.dueDate }
        ?.id
        ?: return -1
    return installments.indexOfFirst { it.id == targetId }
}

/**
 * Returns the LazyColumn item index to scroll to when opening a plan with already-completed rows,
 * positioning the preceding completed installment at the top for context, or null when no auto-scroll is needed.
 */
internal fun computeScheduleScrollTargetIndex(
    headerItemCount: Int,
    currentInstallmentIndex: Int
): Int? {
    if (currentInstallmentIndex <= 0) return null
    return (headerItemCount + currentInstallmentIndex - 1).coerceAtLeast(0)
}

@Composable
fun PlanDetailScreen(
    planWithDetails: PlanWithDetails?,
    defaultCurrency: String,
    onBack: () -> Unit,
    onEditPlan: (Long) -> Unit,
    onDuplicatePlan: (InstallmentPlan) -> Unit = {},
    onToggleInstallmentPaid: (Long, Boolean) -> Unit,
    onUpdateInstallment: (Long, Long, LocalDate, InstallmentStatus, LocalDate?) -> Unit = { _, _, _, _, _ -> },
    onForeclosePlan: (Long, Long) -> Unit,
    onDeletePlan: (Long) -> Unit,
    onAttachReceipt: () -> Unit = {},
    onViewReceipt: () -> Unit = {},
    onRemoveReceipt: () -> Unit = {},
    isLoading: Boolean = false
) {
    val pulseColors = PulseTheme.colors
    var showForecloseDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var editingInstallment by remember { mutableStateOf<Installment?>(null) }

    Scaffold(
        containerColor = pulseColors.canvas,
        topBar = {
            PulseStackTopBar(
                title = stringResource(R.string.plan_detail_title),
                onBackClick = onBack,
                actions = {
                    if (planWithDetails != null) {
                        IconButton(onClick = { onDuplicatePlan(planWithDetails.plan) }) {
                            Icon(
                                Icons.Rounded.ContentCopy,
                                contentDescription = stringResource(R.string.cd_duplicate_plan),
                                tint = pulseColors.borderInk
                            )
                        }
                        IconButton(onClick = { onEditPlan(planWithDetails.plan.id) }) {
                            Icon(
                                Icons.Rounded.Edit,
                                contentDescription = stringResource(R.string.cd_edit_plan),
                                tint = pulseColors.borderInk
                            )
                        }
                        IconButton(onClick = { showDeleteDialog = true }) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = stringResource(R.string.cd_delete_plan),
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
                Text(stringResource(R.string.plan_detail_not_found), style = MaterialTheme.typography.bodyLarge)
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
                processingFeeCents = plan.processingFee,
                includeFeeInInstallments = plan.includeFeeInInstallments,
                frequency = plan.frequency
            )
        }
        val settlementPreview = remember(planWithDetails) {
            AmortizationCalculator.calculateEarlySettlement(plan, planWithDetails.installments)
        }
        val listState = rememberLazyListState()
        val coroutineScope = rememberCoroutineScope()
        val currentInstIndex = remember(planWithDetails.installments) {
            findCurrentInstallmentIndex(planWithDetails.installments)
        }
        val currentInstallment = planWithDetails.installments.getOrNull(currentInstIndex)

        var hasAutoScrolled by rememberSaveable(plan.id) { mutableStateOf(false) }
        LaunchedEffect(plan.id, planWithDetails.installments.isNotEmpty()) {
            if (!hasAutoScrolled && planWithDetails.installments.isNotEmpty()) {
                hasAutoScrolled = true
                computeScheduleScrollTargetIndex(PLAN_DETAIL_HEADER_ITEMS, currentInstIndex)?.let { target ->
                    listState.animateScrollToItem(index = target)
                }
            }
        }

        var pendingAdvanceScroll by remember(plan.id) { mutableStateOf(false) }
        LaunchedEffect(currentInstIndex, pendingAdvanceScroll) {
            if (pendingAdvanceScroll) {
                pendingAdvanceScroll = false
                if (currentInstIndex >= 0) {
                    val itemIndex = PLAN_DETAIL_HEADER_ITEMS + currentInstIndex
                    val visibleIndices = listState.layoutInfo.visibleItemsInfo.map { it.index }
                    val needsScroll = itemIndex !in visibleIndices || visibleIndices.lastOrNull() == itemIndex
                    if (needsScroll) {
                        val scrollTarget = (itemIndex - 1).coerceAtLeast(PLAN_DETAIL_HEADER_ITEMS - 1)
                        listState.animateScrollToItem(index = scrollTarget)
                    }
                }
            }
        }

        LazyColumn(
            state = listState,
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
                                        text = stringResource(
                                            R.string.dashboard_deduction_meta,
                                            plan.merchant ?: stringResource(R.string.label_merchant_fallback),
                                            planWithDetails.card?.nickname ?: stringResource(R.string.label_card_fallback),
                                            planWithDetails.card?.last4 ?: "----"
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            when (plan.status) {
                                PlanStatus.ACTIVE -> StatusPillBadge(stringResource(PlanStatus.ACTIVE.labelRes()), BadgeTone.SUCCESS, showDot = true)
                                PlanStatus.COMPLETED -> StatusPillBadge(stringResource(PlanStatus.COMPLETED.labelRes()), BadgeTone.NEUTRAL)
                                PlanStatus.FORECLOSED -> StatusPillBadge(stringResource(R.string.plan_detail_settled_early), BadgeTone.PRIMARY_SOFT)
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
                                        text = stringResource(
                                            if (plan.frequency == PaymentFrequency.MONTHLY) {
                                                R.string.plan_detail_monthly_charge
                                            } else {
                                                R.string.plan_detail_per_installment_charge
                                            }
                                        ),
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
                                        text = stringResource(R.string.plans_metric_remaining),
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
                                    text = stringResource(R.string.plans_paid_of_total, planWithDetails.paidCount, planWithDetails.totalCount),
                                    style = MaterialTheme.typography.labelSmall.monoTabular(),
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = stringResource(R.string.plans_metric_ends_date, Formatters.formatFullDate(planWithDetails.expectedEndDate)),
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
                            text = stringResource(R.string.plan_detail_true_cost),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (plan.frequency != PaymentFrequency.MONTHLY || plan.interestType != InterestType.REDUCING_BALANCE) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (plan.frequency != PaymentFrequency.MONTHLY) {
                                    StatusPillBadge(
                                        text = stringResource(plan.frequency.labelRes()),
                                        tone = BadgeTone.SECONDARY_SOFT
                                    )
                                }
                                if (plan.interestType != InterestType.REDUCING_BALANCE) {
                                    StatusPillBadge(
                                        text = stringResource(plan.interestType.labelRes()),
                                        tone = BadgeTone.PRIMARY_SOFT
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            TrueCostStat(
                                stringResource(R.string.plan_detail_stat_principal),
                                Formatters.formatMoney(plan.principal, currency)
                            )
                            TrueCostStat(
                                stringResource(R.string.plan_detail_stat_fees_interest),
                                Formatters.formatMoney((planWithDetails.totalCostCents - plan.principal).coerceAtLeast(0L), currency)
                            )
                            TrueCostStat(
                                stringResource(R.string.plan_detail_stat_effective_apr),
                                stringResource(R.string.plan_detail_percent_dec, String.format(Locale.US, "%.1f", effectiveApr))
                            )
                        }
                        if (!plan.notes.isNullOrBlank()) {
                            Text(
                                text = stringResource(R.string.plan_detail_notes, plan.notes),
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
                                    text = stringResource(R.string.plan_detail_foreclose_cta),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Receipt & Warranty Tracking Card
            item {
                val today = remember { LocalDate.now() }
                TactileCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = pulseColors.cardSurface,
                    cornerRadius = 18.dp,
                    shadowOffset = 3.dp
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = null,
                                tint = pulseColors.borderInk,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(R.string.plan_detail_protection_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (plan.returnWindowDate != null) {
                            ProtectionDateStatusRow(
                                label = stringResource(R.string.plan_detail_return_label),
                                date = plan.returnWindowDate,
                                today = today,
                                warnDays = 7
                            )
                        }
                        if (plan.warrantyExpiryDate != null) {
                            ProtectionDateStatusRow(
                                label = stringResource(R.string.plan_detail_warranty_label),
                                date = plan.warrantyExpiryDate,
                                today = today,
                                warnDays = 14
                            )
                        }

                        if (plan.receiptFileName.isNullOrBlank()) {
                            TactileButton(
                                onClick = onAttachReceipt,
                                containerColor = pulseColors.puttyWell,
                                contentColor = pulseColors.borderInk,
                                cornerRadius = 12.dp,
                                shadowOffset = 2.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AttachFile,
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.size(6.dp))
                                Text(
                                    text = stringResource(R.string.plan_detail_receipt_attach),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = pulseColors.sageSoft.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, pulseColors.outlineInk),
                                modifier = Modifier.fillMaxWidth()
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
                                            text = plan.receiptDisplayName ?: plan.receiptFileName,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                                            maxLines = 1
                                        )
                                        StatusPillBadge(
                                            text = stringResource(R.string.plan_detail_receipt_encrypted),
                                            tone = BadgeTone.SUCCESS
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TextButton(
                                            onClick = onViewReceipt,
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Text(stringResource(R.string.plan_detail_receipt_view), fontWeight = FontWeight.Bold)
                                        }
                                        TextButton(
                                            onClick = onAttachReceipt,
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Text(stringResource(R.string.plan_detail_receipt_replace))
                                        }
                                        TextButton(
                                            onClick = onRemoveReceipt,
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                stringResource(R.string.plan_detail_receipt_remove),
                                                color = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Installment Schedule Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.plan_detail_schedule_header),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (currentInstallment != null && currentInstIndex > 0) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = pulseColors.yellowSoft,
                            border = BorderStroke(1.dp, pulseColors.outlineInk),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable {
                                    val target = computeScheduleScrollTargetIndex(
                                        PLAN_DETAIL_HEADER_ITEMS,
                                        currentInstIndex
                                    ) ?: (PLAN_DETAIL_HEADER_ITEMS - 1)
                                    coroutineScope.launch {
                                        listState.animateScrollToItem(index = target)
                                    }
                                }
                        ) {
                            Text(
                                text = stringResource(R.string.plan_detail_jump_to_current, currentInstallment.number),
                                style = MaterialTheme.typography.labelSmall.monoTabular(),
                                fontWeight = FontWeight.Bold,
                                color = pulseColors.borderInk,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            itemsIndexed(planWithDetails.installments, key = { _, inst -> inst.id }) { idx, inst ->
                InstallmentRow(
                    installment = inst,
                    totalCount = planWithDetails.totalCount,
                    currencyCode = currency,
                    isPlanEditable = plan.status != PlanStatus.FORECLOSED,
                    isCurrentDue = idx == currentInstIndex,
                    onTogglePaid = {
                        val markingPaid = inst.status != InstallmentStatus.PAID
                        if (markingPaid) {
                            pendingAdvanceScroll = true
                        }
                        onToggleInstallmentPaid(inst.id, markingPaid)
                    },
                    onEdit = { editingInstallment = inst }
                )
            }
        }

        val targetInst = editingInstallment
        if (targetInst != null) {
            EditInstallmentDialog(
                installment = targetInst,
                totalCount = planWithDetails.totalCount,
                currencyCode = currency,
                onDismiss = { editingInstallment = null },
                onSave = { amountCents, dueDate, status, paidDate ->
                    editingInstallment = null
                    onUpdateInstallment(targetInst.id, amountCents, dueDate, status, paidDate)
                }
            )
        }

        if (showForecloseDialog) {
            var settlementInput by remember(settlementPreview.netSettlementCents) {
                mutableStateOf(String.format(Locale.US, "%.2f", settlementPreview.netSettlementCents / 100.0))
            }
            AlertDialog(
                onDismissRequest = { showForecloseDialog = false },
                containerColor = pulseColors.cardSurface,
                title = { Text(stringResource(R.string.plan_detail_foreclose_title), fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = stringResource(
                                R.string.plan_detail_foreclose_summary,
                                Formatters.formatMoney(settlementPreview.remainingScheduledCents, currency),
                                settlementPreview.remainingInstallments
                            ),
                            style = MaterialTheme.typography.bodySmall
                        )
                        OutlinedTextField(
                            value = settlementInput,
                            onValueChange = { settlementInput = it },
                            label = { Text(stringResource(R.string.plan_detail_settlement_amount)) },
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
                        Text(stringResource(R.string.plan_detail_confirm_settlement))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showForecloseDialog = false }) {
                        Text(stringResource(R.string.action_cancel))
                    }
                }
            )
        }

        if (showDeleteDialog) {
            AlertDialog(
                onDismissRequest = { showDeleteDialog = false },
                containerColor = pulseColors.cardSurface,
                title = { Text(stringResource(R.string.plan_detail_delete_title), fontWeight = FontWeight.Bold) },
                text = { Text(stringResource(R.string.plan_detail_delete_body, plan.title)) },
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
                        Text(stringResource(R.string.action_delete))
                    }
                },
                dismissButton = {
                    OutlinedButton(onClick = { showDeleteDialog = false }) {
                        Text(stringResource(R.string.action_cancel))
                    }
                }
            )
        }
    }
}

@Composable
private fun ProtectionDateStatusRow(
    label: String,
    date: LocalDate,
    today: LocalDate,
    warnDays: Int
) {
    val daysLeft = ChronoUnit.DAYS.between(today, date).toInt()
    val (badgeText, tone) = when {
        daysLeft < 0 -> stringResource(R.string.plan_detail_expired) to BadgeTone.NEUTRAL
        daysLeft == 0 -> stringResource(R.string.plan_detail_expires_today) to BadgeTone.ERROR
        daysLeft <= warnDays -> stringResource(R.string.plan_detail_days_left, daysLeft) to BadgeTone.PENDING
        else -> stringResource(R.string.plan_detail_days_left, daysLeft) to BadgeTone.SUCCESS
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.monoTabular(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = Formatters.formatFullDate(date),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }
        StatusPillBadge(text = badgeText, tone = tone)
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
    isCurrentDue: Boolean = false,
    onTogglePaid: () -> Unit,
    onEdit: () -> Unit
) {
    val pulseColors = PulseTheme.colors
    val isPaid = installment.status == InstallmentStatus.PAID
    val rowBg by animateColorAsState(
        targetValue = when {
            isPaid -> pulseColors.sageSoft.copy(alpha = 0.45f)
            isCurrentDue -> pulseColors.yellowHighlight
            else -> pulseColors.cardSurface
        },
        animationSpec = tween(250),
        label = "inst_row_bg"
    )
    val squareBg by animateColorAsState(
        targetValue = when {
            isPaid -> pulseColors.sage
            isCurrentDue -> pulseColors.yellow
            else -> pulseColors.puttyWell
        },
        animationSpec = tween(250),
        label = "inst_circle_bg"
    )

    TactileCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = rowBg,
        borderColor = if (isCurrentDue && !isPaid) pulseColors.borderInk else pulseColors.outlineInk,
        borderWidth = if (isCurrentDue && !isPaid) 2.dp else 1.5.dp,
        cornerRadius = 14.dp,
        shadowOffset = if (isCurrentDue && !isPaid) 3.dp else 2.dp,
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
                        text = stringResource(R.string.plan_detail_inst_row_title, installment.number, totalCount),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isPaid && installment.paidDate != null) {
                            stringResource(R.string.plan_detail_paid_date, Formatters.formatFullDate(installment.paidDate))
                        } else {
                            stringResource(R.string.dashboard_due_date, Formatters.formatFullDate(installment.dueDate))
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
                    val tone = when (installment.status) {
                        InstallmentStatus.PAID -> BadgeTone.SUCCESS
                        InstallmentStatus.UPCOMING -> if (isCurrentDue) BadgeTone.PRIMARY_SOFT else BadgeTone.UPCOMING
                        InstallmentStatus.MISSED -> BadgeTone.ERROR
                        InstallmentStatus.MISMATCH -> BadgeTone.PENDING
                    }
                    StatusPillBadge(
                        text = if (isCurrentDue && installment.status == InstallmentStatus.UPCOMING) {
                            stringResource(R.string.plan_detail_current_due_badge)
                        } else {
                            stringResource(installment.status.labelRes())
                        },
                        tone = tone
                    )
                }

                if (isPlanEditable) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = stringResource(R.string.cd_edit_installment),
                            tint = pulseColors.borderInk.copy(alpha = 0.78f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    AnimatedContent(targetState = isPaid, label = "inst_toggle_icon") { paid ->
                        Icon(
                            imageVector = if (paid) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = stringResource(
                                if (paid) R.string.cd_mark_unpaid else R.string.cd_mark_paid
                            ),
                            tint = pulseColors.borderInk
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditInstallmentDialog(
    installment: Installment,
    totalCount: Int,
    currencyCode: String,
    onDismiss: () -> Unit,
    onSave: (Long, LocalDate, InstallmentStatus, LocalDate?) -> Unit
) {
    val pulseColors = PulseTheme.colors
    var amountText by remember(installment.id) {
        mutableStateOf(String.format(Locale.US, "%.2f", installment.amount / 100.0))
    }
    var dueDate by remember(installment.id) { mutableStateOf(installment.dueDate) }
    var status by remember(installment.id) { mutableStateOf(installment.status) }
    var paidDate by remember(installment.id) { mutableStateOf(installment.paidDate ?: LocalDate.now()) }
    var showDueDatePicker by remember { mutableStateOf(false) }
    var showPaidDatePicker by remember { mutableStateOf(false) }

    val parsedAmountCents = ((amountText.toDoubleOrNull() ?: 0.0) * 100.0).roundToLong()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = pulseColors.cardSurface,
        title = {
            Text(
                text = stringResource(R.string.inst_edit_dialog_title, installment.number, totalCount),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text(stringResource(R.string.inst_edit_amount_label, currencyCode)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = pulseColors.puttyWell,
                    border = BorderStroke(1.dp, pulseColors.outlineInk),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { showDueDatePicker = true }
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = stringResource(R.string.inst_edit_due_date_label),
                            style = MaterialTheme.typography.labelSmall.monoTabular(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = Formatters.formatFullDate(dueDate),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.inst_edit_status_label),
                        style = MaterialTheme.typography.labelSmall.monoTabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        InstallmentStatus.entries.forEach { opt ->
                            val selected = status == opt
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) pulseColors.yellow else pulseColors.puttyWell,
                                border = BorderStroke(1.2.dp, pulseColors.outlineInk),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { status = opt }
                            ) {
                                Text(
                                    text = stringResource(opt.labelRes()),
                                    style = MaterialTheme.typography.labelSmall.monoTabular(),
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) pulseColors.onFabContainer else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }

                if (status == InstallmentStatus.PAID) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = pulseColors.sageSoft.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, pulseColors.outlineInk),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showPaidDatePicker = true }
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = stringResource(R.string.inst_edit_paid_date_label),
                                style = MaterialTheme.typography.labelSmall.monoTabular(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = Formatters.formatFullDate(paidDate),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = parsedAmountCents > 0L,
                onClick = {
                    onSave(
                        parsedAmountCents,
                        dueDate,
                        status,
                        if (status == InstallmentStatus.PAID) paidDate else null
                    )
                }
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )

    if (showDueDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = dueDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showDueDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        dueDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                    }
                    showDueDatePicker = false
                }) {
                    Text(stringResource(R.string.action_ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDueDatePicker = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showPaidDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = paidDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showPaidDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        paidDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                    }
                    showPaidDatePicker = false
                }) {
                    Text(stringResource(R.string.action_ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { showPaidDatePicker = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}
