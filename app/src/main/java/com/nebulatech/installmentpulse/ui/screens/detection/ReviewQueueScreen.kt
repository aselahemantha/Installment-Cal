package com.nebulatech.installmentpulse.ui.screens.detection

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nebulatech.installmentpulse.domain.model.DetectedMessage
import com.nebulatech.installmentpulse.domain.model.Installment
import com.nebulatech.installmentpulse.domain.model.MessageType
import com.nebulatech.installmentpulse.domain.model.PlanWithDetails
import com.nebulatech.installmentpulse.domain.model.ReviewStatus
import com.nebulatech.installmentpulse.domain.util.Formatters
import com.nebulatech.installmentpulse.ui.components.BadgeTone
import com.nebulatech.installmentpulse.ui.components.PulseStackTopBar
import com.nebulatech.installmentpulse.ui.components.StatusPillBadge
import com.nebulatech.installmentpulse.ui.theme.tabular

@Composable
fun ReviewQueueScreen(
    messages: List<DetectedMessage>,
    activePlans: List<PlanWithDetails>,
    currencyCode: String,
    onBack: () -> Unit,
    onConfirmMessage: (messageId: Long, installmentId: Long?) -> Unit,
    onIgnoreMessage: (Long) -> Unit,
    onCreatePlanFromMessage: (DetectedMessage) -> Unit,
    onTeachParser: (Long) -> Unit,
    onPasteSms: (sender: String, body: String) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var showPasteDialog by remember { mutableStateOf(false) }

    val pending = messages.filter { it.reviewStatus == ReviewStatus.PENDING }
    val history = messages.filter { it.reviewStatus != ReviewStatus.PENDING }
    val displayed = if (selectedTab == 0) pending else history

    Scaffold(
        topBar = {
            PulseStackTopBar(
                title = "Review Queue",
                onBackClick = onBack,
                actions = {
                    IconButton(onClick = { showPasteDialog = true }) {
                        Icon(
                            imageVector = Icons.Rounded.ContentPaste,
                            contentDescription = "Paste Bank SMS",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            PrimaryTabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Pending (${pending.size})") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("History (${history.size})") }
                )
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (displayed.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = if (selectedTab == 0) "Review queue is clear" else "No processed messages yet",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Share a bank SMS to InstallmentPulse or tap the paste icon above to test on-device parsing.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FilledTonalButton(onClick = { showPasteDialog = true }) {
                                    Text("Paste / Test Bank SMS")
                                }
                            }
                        }
                    }
                } else {
                    items(displayed, key = { it.id }) { msg ->
                        val suggestedPlan = remember(msg, activePlans) {
                            activePlans.firstOrNull { pwd ->
                                val matchesLast4 = msg.extractedLast4 == null || pwd.card?.last4 == msg.extractedLast4
                                val matchesAmt = msg.extractedAmount == null ||
                                    kotlin.math.abs(pwd.plan.monthlyAmount - msg.extractedAmount) <= (pwd.plan.monthlyAmount * 0.05)
                                matchesLast4 && matchesAmt && pwd.nextUpcomingInstallment != null
                            }
                        }
                        val suggestedInstallment: Installment? = suggestedPlan?.nextUpcomingInstallment

                        MessageReviewCard(
                            msg = msg,
                            suggestedPlan = suggestedPlan,
                            suggestedInstallment = suggestedInstallment,
                            currencyCode = currencyCode,
                            isPending = selectedTab == 0,
                            onConfirm = { onConfirmMessage(msg.id, suggestedInstallment?.id) },
                            onIgnore = { onIgnoreMessage(msg.id) },
                            onCreatePlan = { onCreatePlanFromMessage(msg) },
                            onTeach = { onTeachParser(msg.id) }
                        )
                    }
                }
            }
        }
    }

    if (showPasteDialog) {
        var sender by remember { mutableStateOf("CHASE") }
        var body by remember {
            mutableStateOf("CHASE: Installment deduction of \$220.00 scheduled for Apple Store on card ending in 4892.")
        }
        AlertDialog(
            onDismissRequest = { showPasteDialog = false },
            title = { Text("Parse Bank Message On-Device") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = sender,
                        onValueChange = { sender = it },
                        label = { Text("Sender / Bank") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = body,
                        onValueChange = { body = it },
                        label = { Text("SMS or Notification Text") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (body.isNotBlank()) {
                            onPasteSms(sender.ifBlank { "Bank" }, body)
                            showPasteDialog = false
                        }
                    }
                ) {
                    Text("Parse Now")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPasteDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun MessageReviewCard(
    msg: DetectedMessage,
    suggestedPlan: PlanWithDetails?,
    suggestedInstallment: Installment?,
    currencyCode: String,
    isPending: Boolean,
    onConfirm: () -> Unit,
    onIgnore: () -> Unit,
    onCreatePlan: () -> Unit,
    onTeach: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Sms,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "${msg.sender} · ${msg.source.displayName}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                StatusPillBadge(
                    text = msg.type.displayName,
                    tone = when (msg.type) {
                        MessageType.DEDUCTION -> BadgeTone.PRIMARY_SOFT
                        MessageType.CONVERSION -> BadgeTone.UPCOMING
                        MessageType.UNKNOWN -> BadgeTone.PENDING
                        else -> BadgeTone.SECONDARY_SOFT
                    }
                )
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = msg.body,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(10.dp)
                )
            }

            // Extracted Fields Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                msg.extractedAmount?.let { amt ->
                    StatusPillBadge(
                        text = Formatters.formatMoney(amt, currencyCode),
                        tone = BadgeTone.SUCCESS
                    )
                }
                msg.extractedLast4?.let { last4 ->
                    StatusPillBadge(text = "Card •••• $last4", tone = BadgeTone.NEUTRAL)
                }
                StatusPillBadge(
                    text = "${(msg.confidence * 100).toInt()}% conf",
                    tone = if (msg.confidence >= 0.8f) BadgeTone.PRIMARY_SOFT else BadgeTone.PENDING
                )
            }

            if (suggestedPlan != null && suggestedInstallment != null && isPending) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Suggested match: ${suggestedPlan.plan.title} · Installment ${suggestedInstallment.number} (${Formatters.formatShortDate(suggestedInstallment.dueDate)})",
                        style = MaterialTheme.typography.labelMedium.tabular(),
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            if (isPending) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onConfirm,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(4.dp))
                        Text(
                            text = if (suggestedInstallment != null) "Confirm Match" else "Confirm",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }

                    if (msg.type == MessageType.CONVERSION || suggestedPlan == null) {
                        FilledTonalButton(
                            onClick = onCreatePlan,
                            shape = RoundedCornerShape(999.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Rounded.AddCircleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(4.dp))
                            Text("New Plan", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(onClick = onTeach) {
                        Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.size(4.dp))
                        Text("Teach Parser", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(onClick = onIgnore) {
                        Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.size(4.dp))
                        Text("Ignore", style = MaterialTheme.typography.labelMedium)
                    }
                }
            } else {
                Text(
                    text = "${msg.reviewStatus.displayName} · ${Formatters.formatTimestamp(msg.receivedAt)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
