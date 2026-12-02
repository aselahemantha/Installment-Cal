package com.r2ops.tranche.ui.screens.plans

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.r2ops.tranche.domain.calculator.AmortizationCalculator
import com.r2ops.tranche.domain.model.CreditCard
import com.r2ops.tranche.domain.model.InstallmentPlan
import com.r2ops.tranche.domain.model.PlanCategory
import com.r2ops.tranche.domain.model.PlanStatus
import com.r2ops.tranche.domain.util.Formatters
import com.r2ops.tranche.ui.components.PulseStackTopBar
import com.r2ops.tranche.ui.components.TactileButton
import com.r2ops.tranche.ui.components.TactileCard
import com.r2ops.tranche.ui.theme.PulseTheme
import com.r2ops.tranche.ui.theme.monoTabular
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
    var selectedCategory by remember(existingPlan) {
        mutableStateOf(PlanCategory.fromString(existingPlan?.category))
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
    var tenureMonths by remember(existingPlan) {
        mutableIntStateOf(existingPlan?.tenureMonths ?: 12)
    }
    var interestRateText by remember(existingPlan) {
        mutableStateOf(existingPlan?.interestRate?.toString() ?: "0.0")
    }
    var processingFeeText by remember(existingPlan) {
        mutableStateOf(
            if (existingPlan != null && existingPlan.processingFee > 0L) {
                String.format(Locale.US, "%.2f", existingPlan.processingFee / 100.0)
            } else {
                "0.00"
            }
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
    var notes by remember(existingPlan) {
        mutableStateOf(existingPlan?.notes.orEmpty())
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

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
    val calculatedMonthlyCents = remember(principalCents, tenureMonths, interestRate) {
        AmortizationCalculator.calculateMonthlyAmount(principalCents, tenureMonths, interestRate)
    }

    LaunchedEffect(principalCents, tenureMonths, interestRate) {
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
                title = if (existingPlan == null) "Add Installment Plan" else "Edit Plan",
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
                            text = "Add a credit card first",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        TactileButton(
                            onClick = onAddCardFirst,
                            containerColor = pulseColors.yellow,
                            contentColor = pulseColors.borderInk
                        ) {
                            Text("Add Credit Card", fontWeight = FontWeight.Bold)
                        }
                    }
                }
                return@Column
            }

            // Card Selector Chips
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "SELECT CARD",
                    style = MaterialTheme.typography.labelSmall.monoTabular(),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    activeCards.forEach { card ->
                        val selected = selectedCardId == card.id
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) pulseColors.yellow else pulseColors.cardSurface,
                            border = BorderStroke(1.5.dp, pulseColors.outlineInk),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { selectedCardId = card.id }
                        ) {
                            Text(
                                text = "${card.nickname} ••${card.last4}",
                                style = MaterialTheme.typography.labelMedium.monoTabular(),
                                fontWeight = FontWeight.Bold,
                                color = if (selected) pulseColors.inkOnAccent else pulseColors.borderInk,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = pulseColors.puttyWell,
                        border = BorderStroke(1.2.dp, pulseColors.borderInk),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onAddCardFirst)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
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
                                text = "New Card",
                                style = MaterialTheme.typography.labelMedium.monoTabular(),
                                fontWeight = FontWeight.Bold,
                                color = pulseColors.borderInk
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it; validationError = null },
                label = { Text("Plan Title *") },
                placeholder = { Text("e.g. MacBook Pro M3 Max") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = merchant,
                onValueChange = { merchant = it },
                label = { Text("Merchant") },
                placeholder = { Text("e.g. Apple Store") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            // Category Chips
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "CATEGORY",
                    style = MaterialTheme.typography.labelSmall.monoTabular(),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PlanCategory.entries.forEach { cat ->
                        val selected = selectedCategory == cat
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) pulseColors.yellow else pulseColors.cardSurface,
                            border = BorderStroke(1.5.dp, pulseColors.outlineInk),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { selectedCategory = cat }
                        ) {
                            Text(
                                text = cat.displayName,
                                style = MaterialTheme.typography.labelMedium.monoTabular(),
                                fontWeight = FontWeight.Bold,
                                color = if (selected) pulseColors.inkOnAccent else pulseColors.borderInk,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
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
                    onValueChange = { principalText = it; validationError = null },
                    label = { Text("Principal Amount *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = customMonthlyText,
                    onValueChange = { customMonthlyText = it },
                    label = { Text("Monthly Amount") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors,
                    modifier = Modifier.weight(1f)
                )
            }

            // Tenure Chips
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "TENURE: $tenureMonths MONTHS",
                    style = MaterialTheme.typography.labelSmall.monoTabular(),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(3, 6, 10, 12, 18, 24, 36).forEach { months ->
                        val selected = tenureMonths == months
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) pulseColors.yellow else pulseColors.cardSurface,
                            border = BorderStroke(1.5.dp, pulseColors.outlineInk),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { tenureMonths = months }
                        ) {
                            Text(
                                text = "${months}m",
                                style = MaterialTheme.typography.labelMedium.monoTabular(),
                                fontWeight = FontWeight.Bold,
                                color = if (selected) pulseColors.inkOnAccent else pulseColors.borderInk,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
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
                    label = { Text("Interest Rate (% p.a.)") },
                    trailingIcon = {
                        TextButton(onClick = { interestRateText = "0.0" }) {
                            Text(
                                "0%",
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
                    label = { Text("Processing Fee") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors,
                    modifier = Modifier.weight(1f)
                )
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
                            text = "FIRST DEDUCTION DATE",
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
                        contentDescription = "Select date",
                        tint = pulseColors.borderInk
                    )
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes (optional)") },
                maxLines = 3,
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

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
                        text = "SCHEDULE PREVIEW",
                        style = MaterialTheme.typography.labelSmall.monoTabular(),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "$tenureMonths monthly deductions of ${Formatters.formatMoney(effectiveMonthlyCents, currency)}",
                        style = MaterialTheme.typography.titleSmall.monoTabular(),
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Ends ${Formatters.formatFullDate(startDate.plusMonths((tenureMonths - 1).coerceAtLeast(0).toLong()))}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (validationError != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = pulseColors.coralSoft,
                    border = BorderStroke(1.5.dp, pulseColors.borderInk),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = validationError!!,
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
                        title.isBlank() -> validationError = "Please enter a plan title."
                        principalCents <= 0L -> validationError = "Please enter a valid principal amount."
                        effectiveMonthlyCents <= 0L -> validationError = "Monthly amount must be greater than zero."
                        selectedCardId == 0L -> validationError = "Please select a card."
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
                                    processingFee = feeCents.coerceAtLeast(0L),
                                    startDate = startDate,
                                    status = existingPlan?.status ?: PlanStatus.ACTIVE,
                                    notes = notes.trim().ifBlank { null }
                                )
                            )
                        }
                    }
                },
                containerColor = pulseColors.yellow,
                contentColor = pulseColors.borderInk,
                cornerRadius = 14.dp,
                shadowOffset = 3.dp,
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (existingPlan == null) "Save Plan & Generate Schedule" else "Update Plan",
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
                        Text("OK")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDatePicker = false }) {
                        Text("Cancel")
                    }
                }
            ) {
                DatePicker(state = pickerState)
            }
        }
    }
}
