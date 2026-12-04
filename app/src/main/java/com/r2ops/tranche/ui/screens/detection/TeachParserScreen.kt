package com.r2ops.tranche.ui.screens.detection

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.r2ops.tranche.R
import com.r2ops.tranche.domain.model.DetectedMessage
import com.r2ops.tranche.domain.model.MessageType
import com.r2ops.tranche.domain.model.ParserTemplate
import com.r2ops.tranche.domain.parser.MessageParserEngine
import com.r2ops.tranche.ui.components.PulseStackTopBar
import com.r2ops.tranche.ui.components.ReviewQueueLoadingSkeleton
import com.r2ops.tranche.ui.components.TactileButton
import com.r2ops.tranche.ui.components.TactileCard
import com.r2ops.tranche.ui.theme.PulseTheme
import com.r2ops.tranche.ui.theme.monoTabular
import com.r2ops.tranche.ui.util.labelRes

private enum class TeachField(@StringRes val labelRes: Int) {
    AMOUNT(R.string.teach_parser_field_amount),
    LAST4(R.string.teach_parser_field_last4),
    MERCHANT(R.string.teach_parser_field_merchant)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TeachParserScreen(
    message: DetectedMessage?,
    onBack: () -> Unit,
    onSaveTemplate: (ParserTemplate) -> Unit,
    isLoading: Boolean = false
) {
    val pulseColors = PulseTheme.colors
    Scaffold(
        containerColor = pulseColors.canvas,
        topBar = {
            PulseStackTopBar(title = stringResource(R.string.teach_parser_title), onBackClick = onBack)
        }
    ) { innerPadding ->
        if (message == null && isLoading) {
            ReviewQueueLoadingSkeleton(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            )
            return@Scaffold
        }

        if (message == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text(stringResource(R.string.teach_parser_not_found))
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
        var errorRes by remember { mutableStateOf<Int?>(null) }

        val fieldColors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = pulseColors.cardSurface,
            unfocusedContainerColor = pulseColors.cardSurface,
            focusedBorderColor = pulseColors.borderInk,
            unfocusedBorderColor = pulseColors.outlineInk,
            focusedLabelColor = pulseColors.borderInk,
            cursorColor = pulseColors.borderInk
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = stringResource(R.string.teach_parser_instructions),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = bankName,
                onValueChange = { bankName = it },
                label = { Text(stringResource(R.string.teach_parser_bank_label)) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            // Message Type Chips
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    MessageType.DEDUCTION,
                    MessageType.CONVERSION,
                    MessageType.STATEMENT,
                    MessageType.PAYMENT
                ).forEach { type ->
                    val selected = messageType == type
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) pulseColors.yellow else pulseColors.cardSurface,
                        border = BorderStroke(1.5.dp, pulseColors.outlineInk),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { messageType = type }
                    ) {
                        Text(
                            text = stringResource(type.labelRes()),
                            style = MaterialTheme.typography.labelMedium.monoTabular(),
                            fontWeight = FontWeight.Bold,
                            color = if (selected) pulseColors.onFabContainer else pulseColors.borderInk,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            // Active Field Selector
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TeachField.entries.forEach { field ->
                    val currentValue = when (field) {
                        TeachField.AMOUNT -> amountToken
                        TeachField.LAST4 -> last4Token
                        TeachField.MERCHANT -> merchantToken
                    }
                    val selected = activeField == field
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) pulseColors.lavenderSoft else pulseColors.cardSurface,
                        border = BorderStroke(1.5.dp, pulseColors.borderInk),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { activeField = field }
                    ) {
                        val fieldLabel = stringResource(field.labelRes)
                        Text(
                            text = if (currentValue.isNotBlank()) {
                                stringResource(R.string.teach_parser_field_value, fieldLabel, currentValue)
                            } else {
                                fieldLabel
                            },
                            style = MaterialTheme.typography.labelMedium.monoTabular(),
                            fontWeight = FontWeight.Bold,
                            color = pulseColors.borderInk,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            // Tokenized Message Chip Cloud
            TactileCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = pulseColors.puttyWell,
                cornerRadius = 16.dp,
                shadowOffset = 3.dp
            ) {
                FlowRow(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    tokens.forEach { rawToken ->
                        val cleaned = rawToken.trimEnd(',', '.', ';', ':')
                        val isSelected = cleaned == amountToken || cleaned == last4Token || cleaned == merchantToken
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelected) pulseColors.yellow else pulseColors.cardSurface,
                            border = BorderStroke(1.dp, pulseColors.outlineInk),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    when (activeField) {
                                        TeachField.AMOUNT -> amountToken = cleaned
                                        TeachField.LAST4 -> last4Token = cleaned
                                        TeachField.MERCHANT -> merchantToken = cleaned
                                    }
                                    errorRes = null
                                }
                        ) {
                            Text(
                                text = rawToken,
                                style = MaterialTheme.typography.labelMedium.monoTabular(),
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) pulseColors.onFabContainer else pulseColors.borderInk,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            if (errorRes != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = pulseColors.coralSoft,
                    border = BorderStroke(1.5.dp, pulseColors.borderInk),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(errorRes!!),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = pulseColors.borderInk,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            TactileButton(
                onClick = {
                    if (amountToken.isBlank() || last4Token.isBlank()) {
                        errorRes = R.string.teach_parser_error_missing_tokens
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
                containerColor = pulseColors.yellow,
                contentColor = pulseColors.onFabContainer,
                cornerRadius = 14.dp,
                shadowOffset = 3.dp,
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.teach_parser_save_cta),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
