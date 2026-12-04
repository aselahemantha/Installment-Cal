package com.r2ops.tranche.ui.screens.detection

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.r2ops.tranche.R
import com.r2ops.tranche.domain.model.DetectedMessage
import com.r2ops.tranche.domain.model.Installment
import com.r2ops.tranche.domain.model.MessageType
import com.r2ops.tranche.domain.model.PlanWithDetails
import com.r2ops.tranche.domain.model.ReviewStatus
import com.r2ops.tranche.domain.util.Formatters
import com.r2ops.tranche.ui.components.BadgeTone
import com.r2ops.tranche.ui.components.PulseStackTopBar
import com.r2ops.tranche.ui.components.ReviewQueueLoadingSkeleton
import com.r2ops.tranche.ui.components.StatusPillBadge
import com.r2ops.tranche.ui.components.TactileButton
import com.r2ops.tranche.ui.components.TactileCard
import com.r2ops.tranche.ui.components.TactileIconSquare
import com.r2ops.tranche.ui.theme.PulseTheme
import com.r2ops.tranche.ui.theme.monoTabular
import com.r2ops.tranche.ui.util.labelRes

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
    onPasteSms: (sender: String, body: String) -> Unit,
    isLoading: Boolean = false
) {
    val pulseColors = PulseTheme.colors
    var selectedTab by remember { mutableIntStateOf(0) }
    var showPasteDialog by remember { mutableStateOf(false) }

    val pending = messages.filter { it.reviewStatus == ReviewStatus.PENDING }
    val history = messages.filter { it.reviewStatus != ReviewStatus.PENDING }
    val displayed = if (selectedTab == 0) pending else history

    Scaffold(
        containerColor = pulseColors.canvas,
        topBar = {
            PulseStackTopBar(
                title = stringResource(R.string.review_queue_title),
                onBackClick = onBack,
                actions = {
                    IconButton(onClick = { showPasteDialog = true }) {
                        Icon(
                            imageVector = Icons.Rounded.ContentPaste,
                            contentDescription = stringResource(R.string.dashboard_empty_no_cards_secondary),
                            tint = pulseColors.borderInk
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
            PrimaryTabRow(
                selectedTabIndex = selectedTab,
                containerColor = pulseColors.canvas,
                contentColor = pulseColors.borderInk,
                indicator = {
                    TabRowDefaults.PrimaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(selectedTab),
                        color = pulseColors.borderInk
                    )
                }
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = {
                        Text(
                            stringResource(R.string.review_queue_pending_tab, pending.size),
                            style = MaterialTheme.typography.labelLarge.monoTabular(),
                            fontWeight = FontWeight.Bold
                        )
                    }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = {
                        Text(
                            stringResource(R.string.review_queue_history_tab, history.size),
                            style = MaterialTheme.typography.labelLarge.monoTabular(),
                            fontWeight = FontWeight.Bold
                        )
                    }
                )
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(pulseColors.canvas),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (isLoading) {
                    item(key = "review_loading") {
                        ReviewQueueLoadingSkeleton()
                    }
                } else if (displayed.isEmpty()) {
                    item {
                        TactileCard(
                            modifier = Modifier.fillMaxWidth(),
                            containerColor = pulseColors.cardSurface,
                            cornerRadius = 18.dp,
                            shadowOffset = 3.dp
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = stringResource(
                                        if (selectedTab == 0) {
                                            R.string.review_queue_empty_pending
                                        } else {
                                            R.string.review_queue_empty_history
                                        }
                                    ),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = stringResource(R.string.review_queue_empty_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                TactileButton(
                                    onClick = { showPasteDialog = true },
                                    containerColor = pulseColors.yellow,
                                    contentColor = pulseColors.onFabContainer
                                ) {
                                    Text(
                                        text = stringResource(R.string.review_queue_paste_cta),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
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
        val defaultSender = stringResource(R.string.review_dialog_sample_sender)
        val defaultBody = stringResource(R.string.review_dialog_sample_body)
        val bankFallback = stringResource(R.string.label_bank_fallback)
        var sender by remember { mutableStateOf(defaultSender) }
        var body by remember { mutableStateOf(defaultBody) }
        AlertDialog(
            onDismissRequest = { showPasteDialog = false },
            containerColor = pulseColors.cardSurface,
            title = { Text(stringResource(R.string.review_dialog_title), fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = sender,
                        onValueChange = { sender = it },
                        label = { Text(stringResource(R.string.review_dialog_sender_label)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = body,
                        onValueChange = { body = it },
                        label = { Text(stringResource(R.string.review_dialog_body_label)) },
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
                            onPasteSms(sender.ifBlank { bankFallback }, body)
                            showPasteDialog = false
                        }
                    }
                ) {
                    Text(stringResource(R.string.review_dialog_parse_now))
                }
            },
            dismissButton = {
                TextButton(onClick = { showPasteDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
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
    val pulseColors = PulseTheme.colors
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
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TactileIconSquare(
                        containerColor = pulseColors.blueSoft,
                        size = 32.dp,
                        cornerRadius = 9.dp,
                        shadowOffset = 1.dp
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Sms,
                            contentDescription = null,
                            tint = pulseColors.borderInk,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = stringResource(
                            R.string.review_msg_meta,
                            msg.sender,
                            stringResource(msg.source.labelRes())
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                StatusPillBadge(
                    text = stringResource(msg.type.labelRes()),
                    tone = when (msg.type) {
                        MessageType.DEDUCTION -> BadgeTone.PRIMARY_SOFT
                        MessageType.CONVERSION -> BadgeTone.UPCOMING
                        MessageType.UNKNOWN -> BadgeTone.PENDING
                        else -> BadgeTone.NEUTRAL
                    }
                )
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = pulseColors.puttyWell,
                border = BorderStroke(1.dp, pulseColors.borderInk.copy(alpha = 0.35f)),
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
                    StatusPillBadge(text = stringResource(R.string.review_msg_card, last4), tone = BadgeTone.NEUTRAL)
                }
                StatusPillBadge(
                    text = stringResource(R.string.review_msg_conf, (msg.confidence * 100).toInt()),
                    tone = if (msg.confidence >= 0.8f) BadgeTone.PRIMARY_SOFT else BadgeTone.PENDING
                )
            }

            if (suggestedPlan != null && suggestedInstallment != null && isPending) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = pulseColors.yellowHighlight,
                    border = BorderStroke(1.dp, pulseColors.borderInk),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(
                            R.string.review_msg_suggested_match,
                            suggestedPlan.plan.title,
                            suggestedInstallment.number,
                            Formatters.formatShortDate(suggestedInstallment.dueDate)
                        ),
                        style = MaterialTheme.typography.labelMedium.monoTabular(),
                        fontWeight = FontWeight.Bold,
                        color = pulseColors.borderInk,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            if (isPending) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TactileButton(
                        onClick = onConfirm,
                        containerColor = pulseColors.yellow,
                        contentColor = pulseColors.onFabContainer,
                        cornerRadius = 11.dp,
                        shadowOffset = 2.dp,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(4.dp))
                        Text(
                            text = stringResource(
                                if (suggestedInstallment != null) {
                                    R.string.review_action_confirm_match
                                } else {
                                    R.string.review_action_confirm
                                }
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (msg.type == MessageType.CONVERSION || suggestedPlan == null) {
                        TactileButton(
                            onClick = onCreatePlan,
                            containerColor = pulseColors.sageSoft,
                            contentColor = pulseColors.borderInk,
                            cornerRadius = 11.dp,
                            shadowOffset = 2.dp,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Rounded.AddCircleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(4.dp))
                            Text(
                                text = stringResource(R.string.review_action_new_plan),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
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
                        Text(
                            text = stringResource(R.string.review_action_teach_parser),
                            style = MaterialTheme.typography.labelMedium.monoTabular(),
                            fontWeight = FontWeight.Bold,
                            color = pulseColors.borderInk
                        )
                    }
                    TactileButton(
                        onClick = onIgnore,
                        containerColor = pulseColors.cardSurface,
                        contentColor = pulseColors.borderInk,
                        cornerRadius = 10.dp,
                        shadowOffset = 1.dp,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.size(4.dp))
                        Text(
                            text = stringResource(R.string.review_action_ignore),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            } else {
                Text(
                    text = stringResource(
                        R.string.review_history_meta,
                        stringResource(msg.reviewStatus.labelRes()),
                        Formatters.formatTimestamp(msg.receivedAt)
                    ),
                    style = MaterialTheme.typography.labelSmall.monoTabular(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
