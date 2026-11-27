package com.nebulatech.installmentpulse.ui.screens.plans

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.nebulatech.installmentpulse.domain.calculator.AmortizationCalculator
import com.nebulatech.installmentpulse.domain.model.CreditCard
import com.nebulatech.installmentpulse.domain.model.InstallmentPlan
import com.nebulatech.installmentpulse.domain.model.PlanCategory
import com.nebulatech.installmentpulse.domain.model.PlanStatus
import com.nebulatech.installmentpulse.domain.util.Formatters
import com.nebulatech.installmentpulse.ui.components.PulseStackTopBar
import com.nebulatech.installmentpulse.ui.theme.tabular
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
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
                String.format("%.2f", initialCents / 100.0)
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
                String.format("%.2f", existingPlan.processingFee / 100.0)
            } else {
                "0.00"
            }
        )
    }
    var customMonthlyText by remember(existingPlan) {
        mutableStateOf(
            if (existingPlan != null) {
                String.format("%.2f", existingPlan.monthlyAmount / 100.0)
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

    val principalCents = ((principalText.toDoubleOrNull() ?: 0.0) * 100.0).roundToLong()
    val interestRate = interestRateText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val feeCents = ((processingFeeText.toDoubleOrNull() ?: 0.0) * 100.0).roundToLong()
    val calculatedMonthlyCents = remember(principalCents, tenureMonths, interestRate) {
        AmortizationCalculator.calculateMonthlyAmount(principalCents, tenureMonths, interestRate)
    }

    LaunchedEffect(principalCents, tenureMonths, interestRate) {
        if (existingPlan == null && principalCents > 0L) {
            customMonthlyText = String.format("%.2f", calculatedMonthlyCents / 100.0)
        }
    }

    val effectiveMonthlyCents = ((customMonthlyText.toDoubleOrNull() ?: (calculatedMonthlyCents / 100.0)) * 100.0)
        .roundToLong()

    Scaffold(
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
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Add a credit card first",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Button(onClick = onAddCardFirst) {
                            Text("Add Credit Card")
                        }
                    }
                }
                return@Column
            }

            // Card Selector Chips
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Select Card",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    activeCards.forEach { card ->
                        FilterChip(
                            selected = selectedCardId == card.id,
                            onClick = { selectedCardId = card.id },
                            label = { Text("${card.nickname} ••${card.last4}") }
                        )
                    }
                    AssistChip(
                        onClick = onAddCardFirst,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text("New Card") }
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it; validationError = null },
                label = { Text("Plan Title *") },
                placeholder = { Text("e.g. MacBook Pro M3 Max") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = merchant,
                onValueChange = { merchant = it },
                label = { Text("Merchant") },
                placeholder = { Text("e.g. Apple Store") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // Category Chips
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Category",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PlanCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.displayName) }
                        )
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
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = customMonthlyText,
                    onValueChange = { customMonthlyText = it },
                    label = { Text("Monthly Amount") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            // Tenure Chips
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Tenure: $tenureMonths months",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(3, 6, 10, 12, 18, 24, 36).forEach { months ->
                        FilterChip(
                            selected = tenureMonths == months,
                            onClick = { tenureMonths = months },
                            label = { Text("${months}m") }
                        )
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
                            Text("0%", style = MaterialTheme.typography.labelSmall)
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = processingFeeText,
                    onValueChange = { processingFeeText = it },
                    label = { Text("Processing Fee") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            // Start Date Picker Row
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showDatePicker = true },
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "First Deduction Date",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = Formatters.formatFullDate(startDate),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = "Select date",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes (optional)") },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            // Live Schedule Summary Preview
            val selectedCard = activeCards.firstOrNull { it.id == selectedCardId }
            val currency = selectedCard?.currency ?: "USD"
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Schedule Preview",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "$tenureMonths monthly deductions of ${Formatters.formatMoney(effectiveMonthlyCents, currency)}",
                        style = MaterialTheme.typography.bodyMedium.tabular(),
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Ends ${Formatters.formatFullDate(startDate.plusMonths((tenureMonths - 1).coerceAtLeast(0).toLong()))}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (validationError != null) {
                Text(
                    text = validationError!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Button(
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
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(999.dp)
            ) {
                Text(
                    text = if (existingPlan == null) "Save Plan & Generate Schedule" else "Update Plan",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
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
