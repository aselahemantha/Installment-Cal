package com.nebulatech.installmentpulse.ui.screens.detection

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nebulatech.installmentpulse.domain.model.DetectedMessage
import com.nebulatech.installmentpulse.domain.model.MessageType
import com.nebulatech.installmentpulse.domain.model.ParserTemplate
import com.nebulatech.installmentpulse.domain.parser.MessageParserEngine
import com.nebulatech.installmentpulse.ui.components.PulseStackTopBar

private enum class TeachField(val label: String) {
    AMOUNT("Amount"),
    LAST4("Card Last 4"),
    MERCHANT("Merchant")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TeachParserScreen(
    message: DetectedMessage?,
    onBack: () -> Unit,
    onSaveTemplate: (ParserTemplate) -> Unit
) {
    Scaffold(
        topBar = {
            PulseStackTopBar(title = "Teach Parser", onBackClick = onBack)
        }
    ) { innerPadding ->
        if (message == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text("Message not found")
            }
            return@Scaffold
        }

        val tokens = remember(message.body) {
            message.body.split(Regex("\\s+")).filter { it.isNotBlank() }
        }
        var activeField by remember { mutableStateOf(TeachField.AMOUNT) }
        var amountToken by remember { mutableStateOf("") }
        var last4Token by remember { mutableStateOf("") }
        var merchantToken by remember { mutableStateOf("") }
        var bankName by remember { mutableStateOf(message.sender) }
        var messageType by remember { mutableStateOf(MessageType.DEDUCTION) }
        var errorText by remember { mutableStateOf<String?>(null) }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Tap a field below, then tap the matching word in the bank message to build an on-device rule.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = bankName,
                onValueChange = { bankName = it },
                label = { Text("Bank / Sender Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // Message Type Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    MessageType.DEDUCTION,
                    MessageType.CONVERSION,
                    MessageType.STATEMENT,
                    MessageType.PAYMENT
                ).forEach { type ->
                    FilterChip(
                        selected = messageType == type,
                        onClick = { messageType = type },
                        label = { Text(type.displayName) }
                    )
                }
            }

            // Active Field Selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TeachField.entries.forEach { field ->
                    val currentValue = when (field) {
                        TeachField.AMOUNT -> amountToken
                        TeachField.LAST4 -> last4Token
                        TeachField.MERCHANT -> merchantToken
                    }
                    FilterChip(
                        selected = activeField == field,
                        onClick = { activeField = field },
                        label = {
                            Text(
                                if (currentValue.isNotBlank()) "${field.label}: $currentValue" else field.label
                            )
                        }
                    )
                }
            }

            // Tokenized Message Chip Cloud
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                FlowRow(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    tokens.forEach { rawToken ->
                        val cleaned = rawToken.trimEnd(',', '.', ';', ':')
                        val isSelected = cleaned == amountToken || cleaned == last4Token || cleaned == merchantToken
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                when (activeField) {
                                    TeachField.AMOUNT -> amountToken = cleaned
                                    TeachField.LAST4 -> last4Token = cleaned
                                    TeachField.MERCHANT -> merchantToken = cleaned
                                }
                                errorText = null
                            },
                            label = { Text(rawToken) }
                        )
                    }
                }
            }

            if (errorText != null) {
                Text(
                    text = errorText!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Button(
                onClick = {
                    if (amountToken.isBlank() || last4Token.isBlank()) {
                        errorText = "Please select both an Amount token and a Card Last 4 token."
                    } else {
                        val template = MessageParserEngine.createCustomTemplate(
                            bank = bankName,
                            senderPattern = Regex.escape(bankName.trim()),
                            type = messageType,
                            sampleText = message.body,
                            amountToken = amountToken,
                            last4Token = last4Token,
                            merchantToken = merchantToken.ifBlank { null }
                        )
                        onSaveTemplate(template)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(999.dp)
            ) {
                Text(
                    text = "Save Custom Template",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
