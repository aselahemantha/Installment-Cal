package com.nebulatech.installmentpulse.ui.screens.cards

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.nebulatech.installmentpulse.domain.model.CardNetwork
import com.nebulatech.installmentpulse.domain.model.CreditCard
import com.nebulatech.installmentpulse.ui.components.CreditCardVisual
import com.nebulatech.installmentpulse.ui.components.PulseStackTopBar
import com.nebulatech.installmentpulse.ui.theme.CardColorPresets
import kotlin.math.roundToLong

@Composable
fun AddEditCardScreen(
    existingCard: CreditCard?,
    defaultCurrency: String,
    onBack: () -> Unit,
    onSaveCard: (CreditCard) -> Unit,
    onDeleteCard: (Long) -> Unit
) {
    var nickname by remember(existingCard) { mutableStateOf(existingCard?.nickname.orEmpty()) }
    var bank by remember(existingCard) { mutableStateOf(existingCard?.bank.orEmpty()) }
    var network by remember(existingCard) { mutableStateOf(existingCard?.network ?: CardNetwork.VISA) }
    var last4 by remember(existingCard) { mutableStateOf(existingCard?.last4.orEmpty()) }
    var last4PrivacyWarning by remember { mutableStateOf(false) }
    var limitText by remember(existingCard) {
        mutableStateOf(
            existingCard?.creditLimit?.let { String.format("%.0f", it / 100.0) }.orEmpty()
        )
    }
    var statementDayText by remember(existingCard) {
        mutableStateOf(existingCard?.statementDay?.toString() ?: "5")
    }
    var dueDayText by remember(existingCard) {
        mutableStateOf(existingCard?.dueDay?.toString() ?: "12")
    }
    var currency by remember(existingCard, defaultCurrency) {
        mutableStateOf(existingCard?.currency ?: defaultCurrency)
    }
    var colorArgb by remember(existingCard) {
        mutableIntStateOf(existingCard?.colorArgb ?: CardColorPresets.DeepSapphire.argb)
    }
    var validationError by remember { mutableStateOf<String?>(null) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    val previewCard = CreditCard(
        id = existingCard?.id ?: 0L,
        nickname = nickname.ifBlank { "My Credit Card" },
        bank = bank.ifBlank { "Issuing Bank" },
        network = network,
        last4 = last4.padEnd(4, '•'),
        creditLimit = null,
        currency = currency,
        statementDay = statementDayText.toIntOrNull() ?: 5,
        dueDay = dueDayText.toIntOrNull() ?: 12,
        colorArgb = colorArgb
    )

    Scaffold(
        topBar = {
            PulseStackTopBar(
                title = if (existingCard == null) "Add Credit Card" else "Edit Card",
                onBackClick = onBack,
                actions = {
                    if (existingCard != null) {
                        IconButton(onClick = { showDeleteDialog = true }) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete Card",
                                tint = MaterialTheme.colorScheme.error
                            )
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
            CreditCardVisual(card = previewCard)

            // Color Swatch Picker
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Card Theme",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium
                )
                CardColorPresets.all.forEach { preset ->
                    val selected = preset.argb == colorArgb
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color(preset.argb))
                            .then(
                                if (selected) {
                                    Modifier.border(2.5.dp, MaterialTheme.colorScheme.primary, CircleShape)
                                } else Modifier
                            )
                            .clickable { colorArgb = preset.argb },
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = nickname,
                onValueChange = { nickname = it; validationError = null },
                label = { Text("Card Nickname *") },
                placeholder = { Text("e.g. Chase Sapphire Reserve") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = bank,
                onValueChange = { bank = it; validationError = null },
                label = { Text("Issuing Bank *") },
                placeholder = { Text("e.g. JPMorgan Chase Bank") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Card Network",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CardNetwork.entries.forEach { net ->
                        FilterChip(
                            selected = network == net,
                            onClick = { network = net },
                            label = { Text(net.displayName) }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = last4,
                onValueChange = { input ->
                    val digitsOnly = input.filter { it.isDigit() }
                    last4PrivacyWarning = digitsOnly.length > 4
                    last4 = digitsOnly.take(4)
                    validationError = null
                },
                label = { Text("Last 4 Digits Only *") },
                placeholder = { Text("4892") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                supportingText = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (last4PrivacyWarning) {
                                "Full card numbers are blocked for your security — only 4 digits stored."
                            } else {
                                "For privacy, InstallmentPulse only stores the last 4 digits."
                            }
                        )
                    }
                },
                isError = last4PrivacyWarning,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = limitText,
                    onValueChange = { limitText = it },
                    label = { Text("Credit Limit") },
                    placeholder = { Text("15000") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1.4f)
                )
                OutlinedTextField(
                    value = currency,
                    onValueChange = { currency = it.uppercase().take(3) },
                    label = { Text("Currency") },
                    placeholder = { Text("USD") },
                    singleLine = true,
                    modifier = Modifier.weight(0.8f)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("USD", "LKR", "EUR", "GBP", "INR", "AED", "AUD", "CAD").forEach { code ->
                    FilterChip(
                        selected = currency == code,
                        onClick = { currency = code },
                        label = { Text(code) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = statementDayText,
                    onValueChange = { statementDayText = it.filter { c -> c.isDigit() }.take(2) },
                    label = { Text("Statement Day (1-31)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = dueDayText,
                    onValueChange = { dueDayText = it.filter { c -> c.isDigit() }.take(2) },
                    label = { Text("Payment Due Day (1-31)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            AnimatedVisibility(visible = validationError != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = validationError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Button(
                onClick = {
                    val stmt = statementDayText.toIntOrNull()
                    val due = dueDayText.toIntOrNull()
                    when {
                        nickname.isBlank() -> validationError = "Please enter a card nickname."
                        bank.isBlank() -> validationError = "Please enter the issuing bank."
                        last4.length != 4 -> validationError = "Please enter exactly the last 4 digits."
                        stmt == null || stmt !in 1..31 -> validationError = "Statement day must be between 1 and 31."
                        due == null || due !in 1..31 -> validationError = "Payment due day must be between 1 and 31."
                        else -> {
                            val limitCents = limitText.toDoubleOrNull()?.let { (it * 100.0).roundToLong() }
                            onSaveCard(
                                CreditCard(
                                    id = existingCard?.id ?: 0L,
                                    nickname = nickname.trim(),
                                    bank = bank.trim(),
                                    network = network,
                                    last4 = last4,
                                    creditLimit = limitCents,
                                    currency = currency.ifBlank { defaultCurrency },
                                    statementDay = stmt,
                                    dueDay = due,
                                    colorArgb = colorArgb,
                                    archived = existingCard?.archived ?: false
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
                    text = if (existingCard == null) "Save Card" else "Update Card",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }

        if (showDeleteDialog && existingCard != null) {
            AlertDialog(
                onDismissRequest = { showDeleteDialog = false },
                title = { Text("Delete Card?") },
                text = { Text("Deleting ${existingCard.nickname} will also delete all installment plans linked to it.") },
                confirmButton = {
                    Button(
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        ),
                        onClick = {
                            showDeleteDialog = false
                            onDeleteCard(existingCard.id)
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
