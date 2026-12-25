package com.r2ops.tranche.ui.screens.detection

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.r2ops.tranche.R
import com.r2ops.tranche.domain.model.CreditCard
import com.r2ops.tranche.domain.model.MessageType
import com.r2ops.tranche.domain.model.ParserTemplate
import com.r2ops.tranche.domain.model.PlanWithDetails
import com.r2ops.tranche.domain.parser.AutoMatchOutcome
import com.r2ops.tranche.domain.parser.MessageParserEngine
import com.r2ops.tranche.domain.util.Formatters
import com.r2ops.tranche.ui.components.BadgeTone
import com.r2ops.tranche.ui.components.PulseStackTopBar
import com.r2ops.tranche.ui.components.StatusPillBadge
import com.r2ops.tranche.ui.components.TactileButton
import com.r2ops.tranche.ui.components.TactileCard
import com.r2ops.tranche.ui.theme.PulseTheme
import com.r2ops.tranche.ui.theme.monoTabular
import com.r2ops.tranche.ui.util.labelRes
import java.time.LocalDate

@Composable
fun ParserTemplateManagerScreen(
    templates: List<ParserTemplate>,
    cards: List<CreditCard>,
    plansWithDetails: List<PlanWithDetails>,
    defaultCurrency: String,
    onBack: () -> Unit,
    onSaveTemplate: (ParserTemplate) -> Unit,
    onDeleteTemplate: (Long) -> Unit
) {
    val pulseColors = PulseTheme.colors
    val customTemplates = remember(templates) { templates.filter { !it.isBuiltIn } }
    val builtInTemplates = remember(templates) { templates.filter { it.isBuiltIn } }

    var sandboxSender by remember { mutableStateOf("Chase") }
    var sandboxBody by remember { mutableStateOf("") }
    var showBuiltIn by remember { mutableStateOf(false) }
    var editingTemplate by remember { mutableStateOf<ParserTemplate?>(null) }
    var showEditorDialog by remember { mutableStateOf(false) }
    var deletingTemplate by remember { mutableStateOf<ParserTemplate?>(null) }

    val diagnostic = remember(sandboxSender, sandboxBody, templates, cards, plansWithDetails) {
        if (sandboxBody.isBlank()) {
            null
        } else {
            MessageParserEngine.diagnoseMessage(
                sender = sandboxSender,
                body = sandboxBody,
                receivedDate = LocalDate.now(),
                templates = templates,
                cards = cards,
                plans = plansWithDetails.map { it.plan },
                installments = plansWithDetails.flatMap { it.installments }
            )
        }
    }

    Scaffold(
        containerColor = pulseColors.canvas,
        topBar = {
            PulseStackTopBar(
                title = stringResource(R.string.parser_manager_title),
                onBackClick = onBack,
                actions = {
                    IconButton(onClick = {
                        editingTemplate = null
                        showEditorDialog = true
                    }) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.parser_manager_add_rule),
                            tint = pulseColors.borderInk
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Test Sandbox Card
            item(key = "sandbox") {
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
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.parser_sandbox_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = stringResource(R.string.parser_sandbox_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(onClick = {
                                val sampleCard = cards.firstOrNull { !it.archived }
                                val samplePlan = plansWithDetails.firstOrNull()
                                val last4 = sampleCard?.last4 ?: "4892"
                                val amount = samplePlan?.plan?.monthlyAmount?.let {
                                    String.format(java.util.Locale.US, "%.2f", it / 100.0)
                                } ?: "99.00"
                                sandboxSender = sampleCard?.bank?.ifBlank { "Chase" } ?: "Chase"
                                sandboxBody = "Your installment deduction of \$$amount on card ending in $last4 for ${samplePlan?.plan?.merchant ?: "Apple"} has been posted."
                            }) {
                                Text(stringResource(R.string.parser_sandbox_load_sample))
                            }
                        }

                        OutlinedTextField(
                            value = sandboxSender,
                            onValueChange = { sandboxSender = it },
                            label = { Text(stringResource(R.string.parser_sandbox_sender_label)) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = sandboxBody,
                            onValueChange = { sandboxBody = it },
                            label = { Text(stringResource(R.string.parser_sandbox_body_label)) },
                            minLines = 2,
                            maxLines = 4,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (diagnostic != null) {
                            val wouldAuto = diagnostic.outcome == AutoMatchOutcome.WOULD_AUTO_MATCH
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (wouldAuto) pulseColors.sageSoft else pulseColors.peachSoft,
                                border = BorderStroke(1.2.dp, pulseColors.outlineInk),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    StatusPillBadge(
                                        text = stringResource(
                                            if (wouldAuto) R.string.parser_sandbox_auto_match
                                            else R.string.parser_sandbox_pending_review
                                        ),
                                        tone = if (wouldAuto) BadgeTone.SUCCESS else BadgeTone.PENDING,
                                        showDot = true
                                    )
                                    val amtText = diagnostic.parsed.amountCents?.let {
                                        Formatters.formatMoney(it, defaultCurrency)
                                    } ?: "—"
                                    val last4Text = diagnostic.parsed.last4 ?: "—"
                                    Text(
                                        text = stringResource(
                                            R.string.parser_sandbox_extracted,
                                            diagnostic.parsed.type.displayName,
                                            amtText,
                                            last4Text,
                                            (diagnostic.parsed.confidence * 100).toInt()
                                        ),
                                        style = MaterialTheme.typography.labelSmall.monoTabular(),
                                        fontWeight = FontWeight.Bold,
                                        color = pulseColors.borderInk
                                    )
                                    diagnostic.reasons.forEach { reason ->
                                        Text(
                                            text = "• $reason",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = pulseColors.borderInk
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Custom Templates Header
            item(key = "custom_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.parser_manager_custom_header, customTemplates.size),
                        style = MaterialTheme.typography.labelSmall.monoTabular(),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TactileButton(
                        onClick = {
                            editingTemplate = null
                            showEditorDialog = true
                        },
                        containerColor = pulseColors.yellow,
                        contentColor = pulseColors.onFabContainer,
                        cornerRadius = 10.dp,
                        shadowOffset = 2.dp,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.size(4.dp))
                        Text(
                            text = stringResource(R.string.parser_manager_add_rule),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (customTemplates.isEmpty()) {
                item(key = "custom_empty") {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = pulseColors.puttyWell,
                        border = BorderStroke(1.dp, pulseColors.outlineInk),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(R.string.parser_manager_empty_custom),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            } else {
                items(customTemplates, key = { "custom_${it.id}" }) { template ->
                    TemplateRuleCard(
                        template = template,
                        editable = true,
                        onEdit = {
                            editingTemplate = template
                            showEditorDialog = true
                        },
                        onDelete = { deletingTemplate = template }
                    )
                }
            }

            // Built-in Templates Collapsible Section
            item(key = "builtin_header") {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = pulseColors.puttyWell,
                    border = BorderStroke(1.dp, pulseColors.outlineInk),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { showBuiltIn = !showBuiltIn }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.parser_manager_builtin_header, builtInTemplates.size),
                            style = MaterialTheme.typography.labelSmall.monoTabular(),
                            fontWeight = FontWeight.Bold,
                            color = pulseColors.borderInk
                        )
                        Icon(
                            imageVector = if (showBuiltIn) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = pulseColors.borderInk
                        )
                    }
                }
            }

            if (showBuiltIn) {
                items(builtInTemplates, key = { "builtin_${it.id}" }) { template ->
                    TemplateRuleCard(
                        template = template,
                        editable = false,
                        onEdit = {},
                        onDelete = {}
                    )
                }
            }

            item(key = "bottom_space") {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showEditorDialog) {
        ParserRuleEditorDialog(
            initial = editingTemplate,
            onDismiss = { showEditorDialog = false },
            onSave = { saved ->
                showEditorDialog = false
                onSaveTemplate(saved)
            }
        )
    }

    val pendingDelete = deletingTemplate
    if (pendingDelete != null) {
        AlertDialog(
            onDismissRequest = { deletingTemplate = null },
            containerColor = pulseColors.cardSurface,
            title = { Text(stringResource(R.string.parser_dialog_delete_title), fontWeight = FontWeight.Bold) },
            text = { Text(stringResource(R.string.parser_dialog_delete_body, pendingDelete.bank)) },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    onClick = {
                        deletingTemplate = null
                        onDeleteTemplate(pendingDelete.id)
                    }
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingTemplate = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun TemplateRuleCard(
    template: ParserTemplate,
    editable: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val pulseColors = PulseTheme.colors
    TactileCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = pulseColors.cardSurface,
        cornerRadius = 14.dp,
        shadowOffset = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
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
                    Text(
                        text = template.bank,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    StatusPillBadge(
                        text = stringResource(template.type.labelRes()),
                        tone = if (editable) BadgeTone.PRIMARY_SOFT else BadgeTone.NEUTRAL
                    )
                }
                if (editable) {
                    Row {
                        IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
                            Icon(
                                Icons.Rounded.Edit,
                                contentDescription = stringResource(R.string.action_edit),
                                tint = pulseColors.borderInk,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = stringResource(R.string.action_delete),
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
            Text(
                text = "Sender: ${template.senderPattern}",
                style = MaterialTheme.typography.labelSmall.monoTabular(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = template.regex,
                style = MaterialTheme.typography.labelSmall.monoTabular(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ParserRuleEditorDialog(
    initial: ParserTemplate?,
    onDismiss: () -> Unit,
    onSave: (ParserTemplate) -> Unit
) {
    val pulseColors = PulseTheme.colors
    var bank by remember(initial) { mutableStateOf(initial?.bank.orEmpty()) }
    var senderPattern by remember(initial) { mutableStateOf(initial?.senderPattern.orEmpty()) }
    var regex by remember(initial) { mutableStateOf(initial?.regex.orEmpty()) }
    var type by remember(initial) { mutableStateOf(initial?.type ?: MessageType.DEDUCTION) }

    val senderError = remember(senderPattern) {
        if (senderPattern.isBlank()) null else MessageParserEngine.validateRegex(senderPattern)
    }
    val regexError = remember(regex) {
        if (regex.isBlank()) null else MessageParserEngine.validateRegex(regex)
    }
    val canSave = bank.isNotBlank() && senderPattern.isNotBlank() && regex.isNotBlank() &&
        senderError == null && regexError == null

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = pulseColors.cardSurface,
        title = {
            Text(
                text = stringResource(
                    if (initial == null) R.string.parser_dialog_add_title else R.string.parser_dialog_edit_title
                ),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = bank,
                    onValueChange = { bank = it },
                    label = { Text(stringResource(R.string.parser_dialog_bank_label)) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        MessageType.DEDUCTION,
                        MessageType.CONVERSION,
                        MessageType.STATEMENT,
                        MessageType.PAYMENT
                    ).forEach { opt ->
                        val selected = type == opt
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) pulseColors.yellow else pulseColors.puttyWell,
                            border = BorderStroke(1.2.dp, pulseColors.outlineInk),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { type = opt }
                        ) {
                            Text(
                                text = stringResource(opt.labelRes()),
                                style = MaterialTheme.typography.labelSmall.monoTabular(),
                                fontWeight = FontWeight.Bold,
                                color = if (selected) pulseColors.onFabContainer else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = senderPattern,
                    onValueChange = { senderPattern = it },
                    label = { Text(stringResource(R.string.parser_dialog_sender_regex_label)) },
                    isError = senderError != null,
                    supportingText = senderError?.let { { Text(it) } },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = regex,
                    onValueChange = { regex = it },
                    label = { Text(stringResource(R.string.parser_dialog_body_regex_label)) },
                    isError = regexError != null,
                    supportingText = {
                        Text(regexError ?: stringResource(R.string.parser_dialog_capture_hint))
                    },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                enabled = canSave,
                onClick = {
                    onSave(
                        ParserTemplate(
                            id = initial?.id ?: 0L,
                            bank = bank.trim(),
                            senderPattern = senderPattern.trim(),
                            type = type,
                            regex = regex.trim(),
                            isBuiltIn = false
                        )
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
}
