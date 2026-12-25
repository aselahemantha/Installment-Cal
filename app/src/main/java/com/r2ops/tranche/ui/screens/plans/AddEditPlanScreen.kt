package com.r2ops.tranche.ui.screens.plans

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.r2ops.tranche.domain.calculator.BudgetCapEvaluator
import com.r2ops.tranche.domain.calculator.BudgetCapSeverity
import com.r2ops.tranche.domain.calculator.StatementCycleCalculator
import com.r2ops.tranche.domain.model.CreditCard
import com.r2ops.tranche.domain.model.InstallmentPlan
import com.r2ops.tranche.domain.model.InterestType
import com.r2ops.tranche.domain.model.PaymentFrequency
import com.r2ops.tranche.domain.model.PlanCategory
import com.r2ops.tranche.domain.model.PlanStatus
import com.r2ops.tranche.domain.model.PlanWithDetails
import com.r2ops.tranche.domain.util.Formatters
import com.r2ops.tranche.ui.components.BadgeTone
import com.r2ops.tranche.ui.components.PulseStackTopBar
import com.r2ops.tranche.ui.components.StatusPillBadge
import com.r2ops.tranche.ui.components.TactileButton
import com.r2ops.tranche.ui.components.TactileCard
import com.r2ops.tranche.ui.theme.PulseTheme
import com.r2ops.tranche.ui.theme.monoTabular
import com.r2ops.tranche.ui.util.labelRes
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Locale
import kotlin.math.roundToLong

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditPlanScreen(
    existingPlan: InstallmentPlan?,
    cards: List<CreditCard>,
    initialCardId: Long?,
    prefillTitle: String?,
    prefillMerchant: String?,
    prefillAmountCents: Long?,
    prefillTenureMonths: Int = 0,
    prefillInterestRateText: String? = null,
    prefillProcessingFeeCents: Long = 0L,
    prefillIncludeFeeInInstallments: Boolean = false,
    prefillInterestType: String? = null,
    prefillFrequency: String? = null,
    prefillCategory: String? = null,
    prefillNotes: String? = null,
    existingPlans: List<PlanWithDetails> = emptyList(),
    overallMonthlyCapCents: Long? = null,
    onBack: () -> Unit,
    onAddCardFirst: () -> Unit,
    onSavePlan: (InstallmentPlan) -> Unit
) {
    val pulseColors = PulseTheme.colors
    val activeCards = remember(cards) { cards.filter { !it.archived } }
    var selectedCardId by remember(existingPlan, initialCardId, activeCards) {
        mutableLongStateOf(
            existingPlan?.cardId
                ?: initialCardId
                ?: activeCards.firstOrNull()?.id
                ?: 0L
        )
    }
    var title by remember(existingPlan, prefillTitle) {
        mutableStateOf(existingPlan?.title ?: prefillTitle.orEmpty())
    }
    var merchant by remember(existingPlan, prefillMerchant) {
        mutableStateOf(existingPlan?.merchant ?: prefillMerchant.orEmpty())
    }
    var selectedCategory by remember(existingPlan, prefillCategory) {
        mutableStateOf(PlanCategory.fromString(existingPlan?.category ?: prefillCategory))
    }
    var principalText by remember(existingPlan, prefillAmountCents) {
        val initialCents = existingPlan?.principal ?: prefillAmountCents
        mutableStateOf(
            if (initialCents != null && initialCents > 0L) {
                String.format(Locale.US, "%.2f", initialCents / 100.0)
            } else {
                ""
            }
        )
    }
    var tenureMonths by remember(existingPlan, prefillTenureMonths) {
        mutableIntStateOf(
            existingPlan?.tenureMonths
                ?: prefillTenureMonths.takeIf { it > 0 }
                ?: 12
        )
    }
    var interestRateText by remember(existingPlan, prefillInterestRateText) {
        mutableStateOf(
            existingPlan?.interestRate?.toString()
                ?: prefillInterestRateText?.takeIf { it.isNotBlank() }
                ?: "0.0"
        )
    }
    var processingFeeText by remember(existingPlan, prefillProcessingFeeCents) {
        val initialFeeCents = existingPlan?.processingFee ?: prefillProcessingFeeCents
        mutableStateOf(
            if (initialFeeCents > 0L) {
                String.format(Locale.US, "%.2f", initialFeeCents / 100.0)
            } else {
                "0.00"
            }
        )
    }
    var includeFeeInInstallments by remember(existingPlan, prefillIncludeFeeInInstallments) {
        mutableStateOf(existingPlan?.includeFeeInInstallments ?: prefillIncludeFeeInInstallments)
    }
    var interestType by remember(existingPlan, prefillInterestType) {
        mutableStateOf(
            existingPlan?.interestType
                ?: prefillInterestType?.let { raw ->
                    runCatching { InterestType.valueOf(raw) }.getOrNull()
                }
                ?: InterestType.REDUCING_BALANCE
        )
    }
    var frequency by remember(existingPlan, prefillFrequency) {
        mutableStateOf(
            existingPlan?.frequency
                ?: prefillFrequency?.let { raw ->
                    runCatching { PaymentFrequency.valueOf(raw) }.getOrNull()
                }
                ?: PaymentFrequency.MONTHLY
        )
    }
    var customMonthlyText by remember(existingPlan) {
        mutableStateOf(
            if (existingPlan != null) {
                String.format(Locale.US, "%.2f", existingPlan.monthlyAmount / 100.0)
            } else {
                ""
            }
        )
    }
    var startDate by remember(existingPlan) {
        mutableStateOf(existingPlan?.startDate ?: LocalDate.now())
    }
    var notes by remember(existingPlan, prefillNotes) {
        mutableStateOf(existingPlan?.notes ?: prefillNotes.orEmpty())
    }
    var warrantyExpiryDate by remember(existingPlan) {
        mutableStateOf(existingPlan?.warrantyExpiryDate)
    }
    var returnWindowDate by remember(existingPlan) {
        mutableStateOf(existingPlan?.returnWindowDate)
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var showReturnDatePicker by remember { mutableStateOf(false) }
    var showWarrantyDatePicker by remember { mutableStateOf(false) }
    var validationErrorRes by remember { mutableStateOf<Int?>(null) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = pulseColors.cardSurface,
        unfocusedContainerColor = pulseColors.cardSurface,
        focusedBorderColor = pulseColors.borderInk,
        unfocusedBorderColor = pulseColors.outlineInk,
        focusedLabelColor = pulseColors.borderInk,
        cursorColor = pulseColors.borderInk
    )

    val principalCents = ((principalText.toDoubleOrNull() ?: 0.0) * 100.0).roundToLong()
    val interestRate = interestRateText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val feeCents = ((processingFeeText.toDoubleOrNull() ?: 0.0) * 100.0).roundToLong()
    val safeFeeCents = feeCents.coerceAtLeast(0L)
    val financedAmountCents = if (includeFeeInInstallments) {
        principalCents + safeFeeCents
    } else {
        principalCents
    }
    val calculatedMonthlyCents = remember(financedAmountCents, tenureMonths, interestRate, interestType, frequency) {
        AmortizationCalculator.calculateMonthlyAmount(
            principalCents = financedAmountCents,
            tenureMonths = tenureMonths,
            annualInterestRatePct = interestRate,
            interestType = interestType,
            frequency = frequency
        )
    }

    LaunchedEffect(financedAmountCents, tenureMonths, interestRate, interestType, frequency) {
        if (existingPlan == null && principalCents > 0L) {
            customMonthlyText = String.format(Locale.US, "%.2f", calculatedMonthlyCents / 100.0)
        }
    }

    val effectiveMonthlyCents = ((customMonthlyText.toDoubleOrNull() ?: (calculatedMonthlyCents / 100.0)) * 100.0)
        .roundToLong()

    Scaffold(
        containerColor = pulseColors.canvas,
        topBar = {
            PulseStackTopBar(
                title = stringResource(
                    if (existingPlan == null) R.string.plan_form_add_title else R.string.plan_form_edit_title
                ),
                onBackClick = onBack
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
            if (activeCards.isEmpty()) {
                TactileCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = pulseColors.coralSoft,
                    cornerRadius = 16.dp,
                    shadowOffset = 3.dp
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.plan_form_need_card),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        TactileButton(
                            onClick = onAddCardFirst,
                            containerColor = pulseColors.yellow,
                            contentColor = pulseColors.onFabContainer
                        ) {
                            Text(stringResource(R.string.dashboard_empty_no_cards_primary), fontWeight = FontWeight.Bold)
                        }
                    }
                }
                return@Column
            }

            // Card Selector Chips
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.plan_form_select_card),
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
                    activeCards.forEach { card ->
                        val selected = selectedCardId == card.id
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) pulseColors.yellow else pulseColors.cardSurface,
                            border = BorderStroke(1.5.dp, pulseColors.outlineInk),
                            modifier = Modifier
                                .height(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { selectedCardId = card.id }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.plans_card_chip, card.nickname, card.last4),
                                    style = MaterialTheme.typography.labelMedium.monoTabular(),
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    color = if (selected) pulseColors.onFabContainer else pulseColors.borderInk
                                )
                            }
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = pulseColors.puttyWell,
                        border = BorderStroke(1.5.dp, pulseColors.outlineInk),
                        modifier = Modifier
                            .height(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onAddCardFirst)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = pulseColors.borderInk,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = stringResource(R.string.plan_form_new_card),
                                style = MaterialTheme.typography.labelMedium.monoTabular(),
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                color = pulseColors.borderInk
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it; validationErrorRes = null },
                label = { Text(stringResource(R.string.plan_form_title_label)) },
                placeholder = { Text(stringResource(R.string.plan_form_title_placeholder)) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = merchant,
                onValueChange = { merchant = it },
                label = { Text(stringResource(R.string.plan_form_merchant_label)) },
                placeholder = { Text(stringResource(R.string.plan_form_merchant_placeholder)) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            // Category Chips
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.plan_form_category),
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
                    PlanCategory.entries.forEach { cat ->
                        val selected = selectedCategory == cat
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) pulseColors.yellow else pulseColors.cardSurface,
                            border = BorderStroke(1.5.dp, pulseColors.outlineInk),
                            modifier = Modifier
                                .height(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { selectedCategory = cat }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            ) {
                                Text(
                                    text = stringResource(cat.labelRes()),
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = principalText,
                    onValueChange = { principalText = it; validationErrorRes = null },
                    label = { Text(stringResource(R.string.plan_form_principal_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = customMonthlyText,
                    onValueChange = { customMonthlyText = it },
                    label = {
                        Text(
                            stringResource(
                                if (frequency == PaymentFrequency.MONTHLY) {
                                    R.string.plan_form_monthly_label
                                } else {
                                    R.string.plan_form_per_installment_label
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
            }

            // Payment Frequency Chips (Monthly / Bi-weekly / Weekly)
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
                        val selected = frequency == freq
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) pulseColors.yellow else pulseColors.cardSurface,
                            border = BorderStroke(1.5.dp, pulseColors.outlineInk),
                            modifier = Modifier
                                .height(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    val prev = frequency
                                    frequency = freq
                                    if (existingPlan == null) {
                                        if (prev == PaymentFrequency.MONTHLY && freq != PaymentFrequency.MONTHLY && tenureMonths == 12) {
                                            tenureMonths = 4
                                        } else if (prev != PaymentFrequency.MONTHLY && freq == PaymentFrequency.MONTHLY && tenureMonths == 4) {
                                            tenureMonths = 12
                                        }
                                    }
                                }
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

            // Tenure / Installment Count Chips
            val tenureOptions = if (frequency == PaymentFrequency.MONTHLY) {
                listOf(3, 6, 10, 12, 18, 24, 36)
            } else {
                listOf(4, 6, 8, 12)
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = if (frequency == PaymentFrequency.MONTHLY) {
                        stringResource(R.string.plan_form_tenure_header, tenureMonths)
                    } else {
                        stringResource(R.string.plan_form_installment_count_header, tenureMonths)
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
                    tenureOptions.forEach { months ->
                        val selected = tenureMonths == months
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) pulseColors.yellow else pulseColors.cardSurface,
                            border = BorderStroke(1.5.dp, pulseColors.outlineInk),
                            modifier = Modifier
                                .height(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { tenureMonths = months }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            ) {
                                Text(
                                    text = if (frequency == PaymentFrequency.MONTHLY) {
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

            // Interest Method Chips (Reducing APR / Flat Monthly)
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
                        val selected = interestType == method
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) pulseColors.yellow else pulseColors.cardSurface,
                            border = BorderStroke(1.5.dp, pulseColors.outlineInk),
                            modifier = Modifier
                                .height(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { interestType = method }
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = interestRateText,
                    onValueChange = { interestRateText = it },
                    label = {
                        Text(
                            stringResource(
                                if (interestType == InterestType.FLAT_RATE) {
                                    R.string.plan_form_flat_rate_label
                                } else {
                                    R.string.plan_form_interest_label
                                }
                            )
                        )
                    },
                    trailingIcon = {
                        TextButton(onClick = { interestRateText = "0.0" }) {
                            Text(
                                stringResource(R.string.plan_form_zero_percent),
                                style = MaterialTheme.typography.labelSmall.monoTabular(),
                                fontWeight = FontWeight.Bold,
                                color = pulseColors.borderInk
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = processingFeeText,
                    onValueChange = { processingFeeText = it },
                    label = { Text(stringResource(R.string.plan_form_processing_fee_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors,
                    modifier = Modifier.weight(1f)
                )
            }

            val onToggleIncludeFee: (Boolean) -> Unit = { checked ->
                includeFeeInInstallments = checked
                if (principalCents > 0L) {
                    val base = if (checked) principalCents + safeFeeCents else principalCents
                    val recomputed = AmortizationCalculator.calculateMonthlyAmount(
                        principalCents = base,
                        tenureMonths = tenureMonths,
                        annualInterestRatePct = interestRate,
                        interestType = interestType,
                        frequency = frequency
                    )
                    customMonthlyText = String.format(Locale.US, "%.2f", recomputed / 100.0)
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (includeFeeInInstallments) pulseColors.yellowHighlight else pulseColors.cardSurface,
                border = BorderStroke(1.5.dp, pulseColors.outlineInk),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onToggleIncludeFee(!includeFeeInInstallments) }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Checkbox(
                        checked = includeFeeInInstallments,
                        onCheckedChange = onToggleIncludeFee,
                        colors = CheckboxDefaults.colors(
                            checkedColor = pulseColors.yellow,
                            checkmarkColor = pulseColors.onFabContainer,
                            uncheckedColor = pulseColors.outlineInk
                        )
                    )
                    Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                        Text(
                            text = stringResource(R.string.plan_form_include_fee_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.plan_form_include_fee_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Start Date Picker Row
            TactileCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = pulseColors.cardSurface,
                cornerRadius = 14.dp,
                shadowOffset = 2.dp,
                onClick = { showDatePicker = true }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.plan_form_first_deduction_date),
                            style = MaterialTheme.typography.labelSmall.monoTabular(),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = Formatters.formatFullDate(startDate),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = stringResource(R.string.cd_select_date),
                        tint = pulseColors.borderInk
                    )
                }
            }

            // Deferred First Payment Quick Chips
            val selectedCardForDates = activeCards.firstOrNull { it.id == selectedCardId }
            val todayDate = remember { LocalDate.now() }
            val nextStmtDate = remember(selectedCardForDates, todayDate) {
                selectedCardForDates?.let {
                    StatementCycleCalculator.computeCycleWindow(
                        statementDay = it.statementDay,
                        dueDay = it.dueDay,
                        today = todayDate,
                        cycleOffset = 0
                    ).paymentDueDate
                }
            }
            val deferChips = buildList {
                add(stringResource(R.string.plan_form_defer_today) to todayDate)
                add(stringResource(R.string.plan_form_defer_14d) to todayDate.plusDays(14))
                add(stringResource(R.string.plan_form_defer_30d) to todayDate.plusDays(30))
                if (nextStmtDate != null && nextStmtDate.isAfter(todayDate)) {
                    add(stringResource(R.string.plan_form_defer_next_statement) to nextStmtDate)
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                deferChips.forEach { (chipLabel, targetDate) ->
                    val selected = startDate == targetDate
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) pulseColors.yellowSoft else pulseColors.puttyWell,
                        border = BorderStroke(1.2.dp, pulseColors.outlineInk),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { startDate = targetDate }
                    ) {
                        Text(
                            text = chipLabel,
                            style = MaterialTheme.typography.labelSmall.monoTabular(),
                            fontWeight = FontWeight.Bold,
                            color = pulseColors.borderInk,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text(stringResource(R.string.plan_form_notes_label)) },
                maxLines = 3,
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            // Warranty & Return Window (Optional)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.plan_form_protection_header),
                    style = MaterialTheme.typography.labelSmall.monoTabular(),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TactileCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = pulseColors.cardSurface,
                    cornerRadius = 14.dp,
                    shadowOffset = 2.dp,
                    onClick = { showReturnDatePicker = true }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.plan_form_return_window_label),
                                style = MaterialTheme.typography.labelSmall.monoTabular(),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = returnWindowDate?.let { Formatters.formatFullDate(it) }
                                    ?: stringResource(R.string.plan_form_protection_none),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (returnWindowDate != null) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.action_reset),
                                tint = pulseColors.borderInk,
                                modifier = Modifier
                                    .size(20.dp)
                                    .clickable { returnWindowDate = null }
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = null,
                                tint = pulseColors.borderInk
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        stringResource(R.string.plan_form_defer_14d) to startDate.plusDays(14),
                        stringResource(R.string.plan_form_defer_30d) to startDate.plusDays(30)
                    ).forEach { (label, target) ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (returnWindowDate == target) pulseColors.yellowSoft else pulseColors.puttyWell,
                            border = BorderStroke(1.2.dp, pulseColors.outlineInk),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { returnWindowDate = target }
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.monoTabular(),
                                fontWeight = FontWeight.Bold,
                                color = pulseColors.borderInk,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                TactileCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = pulseColors.cardSurface,
                    cornerRadius = 14.dp,
                    shadowOffset = 2.dp,
                    onClick = { showWarrantyDatePicker = true }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.plan_form_warranty_expiry_label),
                                style = MaterialTheme.typography.labelSmall.monoTabular(),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = warrantyExpiryDate?.let { Formatters.formatFullDate(it) }
                                    ?: stringResource(R.string.plan_form_protection_none),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (warrantyExpiryDate != null) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.action_reset),
                                tint = pulseColors.borderInk,
                                modifier = Modifier
                                    .size(20.dp)
                                    .clickable { warrantyExpiryDate = null }
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = null,
                                tint = pulseColors.borderInk
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        stringResource(R.string.plan_form_protection_1yr) to startDate.plusYears(1),
                        stringResource(R.string.plan_form_protection_2yr) to startDate.plusYears(2)
                    ).forEach { (label, target) ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (warrantyExpiryDate == target) pulseColors.yellowSoft else pulseColors.puttyWell,
                            border = BorderStroke(1.2.dp, pulseColors.outlineInk),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { warrantyExpiryDate = target }
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.monoTabular(),
                                fontWeight = FontWeight.Bold,
                                color = pulseColors.borderInk,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            // Live Schedule Summary Preview
            val selectedCard = activeCards.firstOrNull { it.id == selectedCardId }
            val currency = selectedCard?.currency ?: "USD"
            TactileCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = pulseColors.yellowHighlight,
                cornerRadius = 16.dp,
                shadowOffset = 3.dp
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = stringResource(R.string.plan_form_schedule_preview),
                        style = MaterialTheme.typography.labelSmall.monoTabular(),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = stringResource(
                            R.string.plan_form_preview_summary_freq,
                            tenureMonths,
                            stringResource(frequency.labelRes()),
                            Formatters.formatMoney(effectiveMonthlyCents, currency)
                        ),
                        style = MaterialTheme.typography.titleSmall.monoTabular(),
                        fontWeight = FontWeight.Bold
                    )
                    if (principalCents > 0L && (interestRate > 0.0 || safeFeeCents > 0L)) {
                        val previewApr = AmortizationCalculator.calculateEffectiveAnnualRate(
                            principalCents = principalCents,
                            monthlyAmountCents = effectiveMonthlyCents,
                            tenureMonths = tenureMonths,
                            processingFeeCents = safeFeeCents,
                            includeFeeInInstallments = includeFeeInInstallments,
                            frequency = frequency
                        )
                        if (previewApr > 0.0) {
                            Text(
                                text = stringResource(R.string.plan_form_preview_effective_apr, previewApr),
                                style = MaterialTheme.typography.labelSmall.monoTabular(),
                                fontWeight = FontWeight.SemiBold,
                                color = pulseColors.borderInk
                            )
                        }
                    }
                    if (includeFeeInInstallments && safeFeeCents > 0L) {
                        Text(
                            text = stringResource(
                                R.string.plan_form_preview_includes_fee,
                                Formatters.formatMoney(safeFeeCents, currency),
                                tenureMonths
                            ),
                            style = MaterialTheme.typography.labelSmall.monoTabular(),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = stringResource(
                            R.string.plans_metric_ends_date,
                            Formatters.formatFullDate(frequency.expectedEndDate(startDate, tenureMonths))
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            val budgetCheck = remember(existingPlans, existingPlan?.id, selectedCard, effectiveMonthlyCents, overallMonthlyCapCents) {
                BudgetCapEvaluator.evaluatePlanImpact(
                    existingPlans = existingPlans,
                    editingPlanId = existingPlan?.id,
                    targetCard = selectedCard,
                    newMonthlyCents = effectiveMonthlyCents,
                    overallCapCents = overallMonthlyCapCents
                )
            }
            if (effectiveMonthlyCents > 0L && budgetCheck.hasWarning) {
                TactileCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = if (budgetCheck.isExceeded) pulseColors.coralSoft else pulseColors.peachSoft,
                    cornerRadius = 16.dp,
                    shadowOffset = 3.dp
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Warning,
                                contentDescription = null,
                                tint = pulseColors.borderInk,
                                modifier = Modifier.size(18.dp)
                            )
                            StatusPillBadge(
                                text = stringResource(
                                    if (budgetCheck.isExceeded) {
                                        R.string.plan_form_cap_warning_over_title
                                    } else {
                                        R.string.plan_form_cap_warning_near_title
                                    }
                                ),
                                tone = if (budgetCheck.isExceeded) BadgeTone.ERROR else BadgeTone.PENDING
                            )
                        }

                        budgetCheck.overallStatus?.takeIf { it.severity != BudgetCapSeverity.NONE }?.let { overall ->
                            Text(
                                text = if (overall.severity == BudgetCapSeverity.EXCEEDED) {
                                    stringResource(
                                        R.string.plan_form_cap_warning_overall_over,
                                        Formatters.formatMoney(overall.projectedCents, currency),
                                        Formatters.formatMoney(overall.overByCents, currency),
                                        Formatters.formatMoney(overall.capCents, currency)
                                    )
                                } else {
                                    stringResource(
                                        R.string.plan_form_cap_warning_overall_near,
                                        Formatters.formatMoney(overall.projectedCents, currency),
                                        overall.utilizationPercent,
                                        Formatters.formatMoney(overall.capCents, currency)
                                    )
                                },
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = pulseColors.borderInk
                            )
                        }

                        budgetCheck.cardStatus?.takeIf { it.severity != BudgetCapSeverity.NONE }?.let { cardCap ->
                            Text(
                                text = if (cardCap.severity == BudgetCapSeverity.EXCEEDED) {
                                    stringResource(
                                        R.string.plan_form_cap_warning_card_over,
                                        cardCap.label,
                                        Formatters.formatMoney(cardCap.projectedCents, currency),
                                        Formatters.formatMoney(cardCap.overByCents, currency),
                                        Formatters.formatMoney(cardCap.capCents, currency)
                                    )
                                } else {
                                    stringResource(
                                        R.string.plan_form_cap_warning_card_near,
                                        cardCap.label,
                                        Formatters.formatMoney(cardCap.projectedCents, currency),
                                        cardCap.utilizationPercent,
                                        Formatters.formatMoney(cardCap.capCents, currency)
                                    )
                                },
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = pulseColors.borderInk
                            )
                        }
                    }
                }
            }

            if (validationErrorRes != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = pulseColors.coralSoft,
                    border = BorderStroke(1.5.dp, pulseColors.borderInk),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(validationErrorRes!!),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = pulseColors.borderInk,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            TactileButton(
                onClick = {
                    when {
                        title.isBlank() -> validationErrorRes = R.string.plan_form_error_title
                        principalCents <= 0L -> validationErrorRes = R.string.plan_form_error_principal
                        effectiveMonthlyCents <= 0L -> validationErrorRes = R.string.plan_form_error_monthly
                        selectedCardId == 0L -> validationErrorRes = R.string.plan_form_error_card
                        else -> {
                            onSavePlan(
                                InstallmentPlan(
                                    id = existingPlan?.id ?: 0L,
                                    cardId = selectedCardId,
                                    title = title.trim(),
                                    merchant = merchant.trim().ifBlank { null },
                                    category = selectedCategory.displayName,
                                    principal = principalCents,
                                    monthlyAmount = effectiveMonthlyCents,
                                    tenureMonths = tenureMonths,
                                    interestRate = interestRate,
                                    processingFee = safeFeeCents,
                                    includeFeeInInstallments = includeFeeInInstallments,
                                    interestType = interestType,
                                    frequency = frequency,
                                    startDate = startDate,
                                    status = existingPlan?.status ?: PlanStatus.ACTIVE,
                                    notes = notes.trim().ifBlank { null },
                                    warrantyExpiryDate = warrantyExpiryDate,
                                    returnWindowDate = returnWindowDate,
                                    receiptFileName = existingPlan?.receiptFileName,
                                    receiptMimeType = existingPlan?.receiptMimeType,
                                    receiptDisplayName = existingPlan?.receiptDisplayName
                                )
                            )
                        }
                    }
                },
                containerColor = pulseColors.yellow,
                contentColor = pulseColors.onFabContainer,
                cornerRadius = 14.dp,
                shadowOffset = 3.dp,
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(
                        if (existingPlan == null) R.string.plan_form_save_cta else R.string.plan_form_update_cta
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }

        if (showDatePicker) {
            val pickerState = rememberDatePickerState(
                initialSelectedDateMillis = startDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
            )
            DatePickerDialog(
                onDismissRequest = { showDatePicker = false },
                confirmButton = {
                    TextButton(
                        onClick = {
                            pickerState.selectedDateMillis?.let { millis ->
                                startDate = Instant.ofEpochMilli(millis)
                                    .atZone(ZoneOffset.UTC)
                                    .toLocalDate()
                            }
                            showDatePicker = false
                        }
                    ) {
                        Text(stringResource(R.string.action_ok))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDatePicker = false }) {
                        Text(stringResource(R.string.action_cancel))
                    }
                }
            ) {
                DatePicker(state = pickerState)
            }
        }

        if (showReturnDatePicker) {
            val baseDate = returnWindowDate ?: startDate.plusDays(14)
            val pickerState = rememberDatePickerState(
                initialSelectedDateMillis = baseDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
            )
            DatePickerDialog(
                onDismissRequest = { showReturnDatePicker = false },
                confirmButton = {
                    TextButton(
                        onClick = {
                            pickerState.selectedDateMillis?.let { millis ->
                                returnWindowDate = Instant.ofEpochMilli(millis)
                                    .atZone(ZoneOffset.UTC)
                                    .toLocalDate()
                            }
                            showReturnDatePicker = false
                        }
                    ) {
                        Text(stringResource(R.string.action_ok))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showReturnDatePicker = false }) {
                        Text(stringResource(R.string.action_cancel))
                    }
                }
            ) {
                DatePicker(state = pickerState)
            }
        }

        if (showWarrantyDatePicker) {
            val baseDate = warrantyExpiryDate ?: startDate.plusYears(1)
            val pickerState = rememberDatePickerState(
                initialSelectedDateMillis = baseDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
            )
            DatePickerDialog(
                onDismissRequest = { showWarrantyDatePicker = false },
                confirmButton = {
                    TextButton(
                        onClick = {
                            pickerState.selectedDateMillis?.let { millis ->
                                warrantyExpiryDate = Instant.ofEpochMilli(millis)
                                    .atZone(ZoneOffset.UTC)
                                    .toLocalDate()
                            }
                            showWarrantyDatePicker = false
                        }
                    ) {
                        Text(stringResource(R.string.action_ok))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showWarrantyDatePicker = false }) {
                        Text(stringResource(R.string.action_cancel))
                    }
                }
            ) {
                DatePicker(state = pickerState)
            }
        }
    }
}
