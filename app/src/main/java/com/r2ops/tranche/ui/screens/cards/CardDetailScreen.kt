package com.r2ops.tranche.ui.screens.cards

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Contactless
import androidx.compose.material.icons.rounded.CreditScore
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r2ops.tranche.R
import com.r2ops.tranche.domain.calculator.BudgetCapEvaluator
import com.r2ops.tranche.domain.calculator.BudgetCapSeverity
import com.r2ops.tranche.domain.calculator.StatementCycleCalculator
import com.r2ops.tranche.domain.calculator.StatementReconciliationSummary
import com.r2ops.tranche.domain.model.CardWithSummary
import com.r2ops.tranche.domain.model.DetectedMessage
import com.r2ops.tranche.domain.model.InstallmentStatus
import com.r2ops.tranche.domain.model.MessageType
import com.r2ops.tranche.domain.model.PlanStatus
import com.r2ops.tranche.domain.model.PlanWithDetails
import com.r2ops.tranche.domain.model.ReviewStatus
import com.r2ops.tranche.domain.util.Formatters
import com.r2ops.tranche.ui.util.cardPresetLabelRes
import com.r2ops.tranche.ui.util.labelRes
import com.r2ops.tranche.ui.components.AnimatedPulseProgressBar
import com.r2ops.tranche.ui.components.BadgeTone
import com.r2ops.tranche.ui.components.CardDetailLoadingSkeleton
import com.r2ops.tranche.ui.components.PulseEmptyStateCard
import com.r2ops.tranche.ui.components.PulseStackTopBar
import com.r2ops.tranche.ui.components.StatusPillBadge
import com.r2ops.tranche.ui.components.TactileButton
import com.r2ops.tranche.ui.components.TactileCard
import com.r2ops.tranche.ui.components.TactileIconSquare
import com.r2ops.tranche.ui.components.planIconFor
import com.r2ops.tranche.ui.theme.CardColorPresets
import com.r2ops.tranche.ui.theme.PulseTheme
import com.r2ops.tranche.ui.theme.monoTabular

@Composable
fun CardDetailScreen(
    summary: CardWithSummary?,
    recentMessages: List<DetectedMessage>,
    autoDetectionEnabled: Boolean,
    reminderDaysBefore: Int,
    onBack: () -> Unit,
    onEditCard: (Long) -> Unit,
    onToggleArchive: (Long, Boolean) -> Unit,
    onAddPlanForCard: (Long) -> Unit,
    onOpenPlanDetail: (Long) -> Unit,
    onToggleInstallmentPaid: (Long, Boolean) -> Unit,
    onMarkStatementPaid: (List<Long>) -> Unit,
    onOpenSettings: () -> Unit,
    isLoading: Boolean = false
) {
    val pulseColors = PulseTheme.colors
    var cycleOffset by remember(summary?.card?.id) { mutableIntStateOf(0) }

    Scaffold(
        containerColor = pulseColors.canvas,
        topBar = {
            PulseStackTopBar(
                title = summary?.card?.nickname ?: stringResource(R.string.card_detail_title),
                onBackClick = onBack,
                actions = {
                    if (summary != null) {
                        IconButton(onClick = { onToggleArchive(summary.card.id, !summary.card.archived) }) {
                            Icon(
                                imageVector = Icons.Rounded.Archive,
                                contentDescription = stringResource(
                                    if (summary.card.archived) R.string.cd_unarchive_card else R.string.cd_archive_card
                                ),
                                tint = pulseColors.borderInk
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        if (summary == null && isLoading) {
            CardDetailLoadingSkeleton(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            )
            return@Scaffold
        }

        if (summary == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text(stringResource(R.string.card_detail_not_found), style = MaterialTheme.typography.bodyLarge)
            }
            return@Scaffold
        }

        val card = summary.card
        val totalInstallmentsAll = (summary.activePlans + summary.completedPlans)
            .flatMap { it.installments }
        val paidCountAll = totalInstallmentsAll.count { it.status == InstallmentStatus.PAID }
        val missedCount = totalInstallmentsAll.count { it.status == InstallmentStatus.MISSED }
        val onTimeRecord = if (paidCountAll + missedCount > 0) {
            stringResource(
                R.string.card_detail_record_percent,
                ((paidCountAll.toFloat() / (paidCountAll + missedCount)) * 100).toInt()
            )
        } else {
            stringResource(R.string.card_detail_record_perfect)
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Card Detail Hero Card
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
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val miniCardInk = if (Color(card.colorArgb).luminance() > 0.45f) {
                                    Color(0xFF1A1614)
                                } else {
                                    Color.White
                                }
                                Column(
                                    modifier = Modifier
                                        .size(width = 58.dp, height = 42.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(Color(card.colorArgb))
                                        .border(1.5.dp, pulseColors.borderInk, RoundedCornerShape(9.dp))
                                        .padding(6.dp),
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Contactless,
                                            contentDescription = null,
                                            tint = miniCardInk,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = card.network.name.take(4),
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                            color = miniCardInk.copy(alpha = 0.85f)
                                        )
                                    }
                                    Text(
                                        text = stringResource(R.string.card_detail_last4_short, card.last4),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.sp,
                                            fontFamily = FontFamily.Monospace
                                        ),
                                        color = miniCardInk
                                    )
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = card.nickname,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = stringResource(
                                            R.string.card_detail_network_ending,
                                            stringResource(card.network.labelRes()),
                                            card.last4
                                        ),
                                        style = MaterialTheme.typography.labelMedium.monoTabular(),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            TactileButton(
                                onClick = { onEditCard(card.id) },
                                containerColor = pulseColors.yellow,
                                contentColor = pulseColors.onFabContainer,
                                cornerRadius = 10.dp,
                                shadowOffset = 2.dp,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.size(4.dp))
                                Text(
                                    text = stringResource(R.string.action_edit),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        // Status Pills
                        val cardCapStatus = BudgetCapEvaluator.evaluateCap(
                            currentCents = summary.monthlyCommitmentCents,
                            additionalCents = 0L,
                            capCents = card.monthlyBudgetCap,
                            label = card.nickname
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StatusPillBadge(
                                text = stringResource(
                                    if (card.archived) R.string.card_detail_status_archived else R.string.card_detail_status_active
                                ),
                                tone = if (card.archived) BadgeTone.NEUTRAL else BadgeTone.SUCCESS,
                                showDot = !card.archived
                            )
                            StatusPillBadge(
                                text = stringResource(
                                    if (autoDetectionEnabled) R.string.card_detail_auto_detect_on else R.string.card_detail_manual_share
                                ),
                                tone = BadgeTone.NEUTRAL
                            )
                            StatusPillBadge(
                                text = stringResource(R.string.cards_due_ordinal, Formatters.formatOrdinal(card.dueDay)),
                                tone = BadgeTone.UPCOMING
                            )
                            if (cardCapStatus != null && cardCapStatus.severity != BudgetCapSeverity.NONE) {
                                StatusPillBadge(
                                    text = stringResource(
                                        if (cardCapStatus.severity == BudgetCapSeverity.EXCEEDED) {
                                            R.string.card_detail_over_cap_badge
                                        } else {
                                            R.string.card_detail_near_cap_badge
                                        }
                                    ),
                                    tone = if (cardCapStatus.severity == BudgetCapSeverity.EXCEEDED) {
                                        BadgeTone.ERROR
                                    } else {
                                        BadgeTone.PENDING
                                    }
                                )
                            }
                        }

                        // Installment Allocation Bar
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = stringResource(R.string.card_detail_allocation),
                                    style = MaterialTheme.typography.labelSmall.monoTabular(),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = stringResource(R.string.card_detail_percent_locked, summary.utilizationPercent),
                                    style = MaterialTheme.typography.labelSmall.monoTabular(),
                                    fontWeight = FontWeight.Bold,
                                    color = pulseColors.borderInk
                                )
                            }
                            AnimatedPulseProgressBar(
                                progress = summary.utilizationFraction,
                                color = pulseColors.coral,
                                remainingTrackColor = pulseColors.sageSoft,
                                height = 12.dp
                            )
                        }
                    }
                }
            }

            // 3-Column Stat Tiles
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CardStatTile(
                        icon = Icons.Rounded.CalendarMonth,
                        iconBg = pulseColors.yellowSoft,
                        label = stringResource(R.string.card_detail_monthly_due),
                        value = Formatters.formatMoney(summary.monthlyCommitmentCents, card.currency),
                        caption = stringResource(R.string.card_detail_active_count, summary.activePlans.size),
                        modifier = Modifier.weight(1f)
                    )
                    CardStatTile(
                        icon = Icons.Rounded.PieChart,
                        iconBg = pulseColors.lavenderSoft,
                        label = stringResource(R.string.card_detail_locked_tile),
                        value = stringResource(R.string.dashboard_percent_value, summary.utilizationPercent),
                        caption = "${Formatters.formatCompactMoney(summary.lockedAmountCents, card.currency)} / ${Formatters.formatCompactMoney(card.creditLimit ?: 0L, card.currency)}",
                        modifier = Modifier.weight(1f)
                    )
                    CardStatTile(
                        icon = Icons.Rounded.Verified,
                        iconBg = pulseColors.sageSoft,
                        label = stringResource(R.string.card_detail_on_time),
                        value = "$paidCountAll/${(paidCountAll + missedCount).coerceAtLeast(paidCountAll)}",
                        caption = onTimeRecord,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Statement Reconciliation Checklist
            item {
                val allCardPlans = summary.activePlans + summary.completedPlans
                val reconciliation = remember(card, allCardPlans, cycleOffset) {
                    StatementCycleCalculator.buildChecklist(
                        card = card,
                        plans = allCardPlans,
                        cycleOffset = cycleOffset
                    )
                }
                StatementReconciliationCard(
                    currencyCode = card.currency,
                    reconciliation = reconciliation,
                    onPreviousCycle = { cycleOffset -= 1 },
                    onNextCycle = { cycleOffset += 1 },
                    onToggleInstallmentPaid = onToggleInstallmentPaid,
                    onOpenPlanDetail = onOpenPlanDetail,
                    onMarkStatementPaid = onMarkStatementPaid
                )
            }

            // Active & Completed Plans on This Card
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.card_detail_plans_header),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = pulseColors.yellowSoft,
                            border = BorderStroke(1.dp, pulseColors.borderInk)
                        ) {
                            Text(
                                text = "${summary.activePlans.size + summary.completedPlans.size}",
                                style = MaterialTheme.typography.labelSmall.monoTabular(),
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.card_detail_plans_summary, summary.activePlans.size, summary.completedPlans.size),
                        style = MaterialTheme.typography.labelSmall.monoTabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (summary.activePlans.isEmpty() && summary.completedPlans.isEmpty()) {
                item {
                    PulseEmptyStateCard(
                        icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                        title = stringResource(R.string.card_detail_empty_plans_title),
                        subtitle = stringResource(R.string.card_detail_empty_plans_subtitle, card.nickname),
                        primaryActionLabel = stringResource(R.string.card_detail_empty_plans_cta),
                        onPrimaryAction = { onAddPlanForCard(card.id) }
                    )
                }
            } else {
                items(summary.activePlans, key = { "active_${it.plan.id}" }) { pwd ->
                    CardPlanRow(pwd = pwd, isCompleted = false, onClick = { onOpenPlanDetail(pwd.plan.id) })
                }

                items(summary.completedPlans, key = { "done_${it.plan.id}" }) { pwd ->
                    CardPlanRow(pwd = pwd, isCompleted = true, onClick = { onOpenPlanDetail(pwd.plan.id) })
                }
            }

            // Recent Messages & SMS Alerts
            if (recentMessages.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.card_detail_recent_alerts),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.card_detail_auto_parsed),
                            style = MaterialTheme.typography.labelSmall.monoTabular(),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                item {
                    TactileCard(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = pulseColors.cardSurface,
                        cornerRadius = 16.dp,
                        shadowOffset = 3.dp
                    ) {
                        Column {
                            recentMessages.take(5).forEachIndexed { idx, msg ->
                                MessagePreviewRow(msg = msg, currencyCode = card.currency)
                                if (idx < recentMessages.take(5).lastIndex) {
                                    HorizontalDivider(color = pulseColors.outlineInk.copy(alpha = 0.35f))
                                }
                            }
                        }
                    }
                }
            }

            // Card Specifications & Schedule
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.card_detail_specs_header),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    TactileCard(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = pulseColors.cardSurface,
                        cornerRadius = 16.dp,
                        shadowOffset = 3.dp
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            SpecRow(Icons.Rounded.AccountBalance, stringResource(R.string.card_detail_spec_bank), card.bank)
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 8.dp),
                                color = pulseColors.outlineInk.copy(alpha = 0.35f)
                            )
                            SpecRow(
                                Icons.Rounded.CreditScore,
                                stringResource(R.string.card_detail_spec_limit),
                                card.creditLimit?.let { Formatters.formatMoney(it, card.currency) } ?: stringResource(R.string.label_not_set)
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 8.dp),
                                color = pulseColors.outlineInk.copy(alpha = 0.35f)
                            )
                            SpecRow(
                                Icons.Rounded.Calculate,
                                stringResource(R.string.card_detail_spec_monthly_cap),
                                card.monthlyBudgetCap?.let { Formatters.formatMoney(it, card.currency) } ?: stringResource(R.string.label_not_set)
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 8.dp),
                                color = pulseColors.outlineInk.copy(alpha = 0.35f)
                            )
                            SpecRow(
                                Icons.AutoMirrored.Rounded.ReceiptLong,
                                stringResource(R.string.card_detail_spec_statement),
                                stringResource(R.string.card_detail_ordinal_monthly, Formatters.formatOrdinal(card.statementDay))
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 8.dp),
                                color = pulseColors.outlineInk.copy(alpha = 0.35f)
                            )
                            SpecRow(
                                Icons.Rounded.Event,
                                stringResource(R.string.card_detail_spec_due),
                                stringResource(R.string.card_detail_ordinal_monthly, Formatters.formatOrdinal(card.dueDay))
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 8.dp),
                                color = pulseColors.outlineInk.copy(alpha = 0.35f)
                            )
                            SpecRow(
                                Icons.Rounded.Palette,
                                stringResource(R.string.card_detail_spec_theme),
                                stringResource(cardPresetLabelRes(CardColorPresets.fromArgb(card.colorArgb).name))
                            )
                        }
                    }
                }
            }

            // Payment Reminders Banner
            item {
                TactileCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = pulseColors.blueSoft,
                    cornerRadius = 16.dp,
                    shadowOffset = 3.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            TactileIconSquare(
                                containerColor = pulseColors.cardSurface,
                                size = 38.dp,
                                cornerRadius = 10.dp,
                                shadowOffset = 2.dp
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsActive,
                                    contentDescription = null,
                                    tint = pulseColors.borderInk,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = stringResource(R.string.card_detail_reminders_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = stringResource(
                                        R.string.card_detail_reminders_subtitle,
                                        reminderDaysBefore,
                                        Formatters.formatOrdinal(card.dueDay)
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        TactileButton(
                            onClick = onOpenSettings,
                            containerColor = pulseColors.cardSurface,
                            contentColor = pulseColors.borderInk,
                            cornerRadius = 10.dp,
                            shadowOffset = 2.dp,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.action_configure),
                                style = MaterialTheme.typography.labelSmall.monoTabular(),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CardStatTile(
    icon: ImageVector,
    iconBg: Color,
    label: String,
    value: String,
    caption: String,
    modifier: Modifier = Modifier
) {
    val pulseColors = PulseTheme.colors
    TactileCard(
        modifier = modifier,
        containerColor = pulseColors.cardSurface,
        cornerRadius = 14.dp,
        shadowOffset = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(iconBg)
                    .border(1.dp, pulseColors.borderInk, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = pulseColors.borderInk,
                    modifier = Modifier.size(15.dp)
                )
            }
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.monoTabular(),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium.monoTabular(),
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Text(
                    text = caption,
                    style = MaterialTheme.typography.labelSmall.monoTabular(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun CardPlanRow(
    pwd: PlanWithDetails,
    isCompleted: Boolean,
    onClick: () -> Unit
) {
    val pulseColors = PulseTheme.colors
    val currency = pwd.card?.currency ?: "USD"
    TactileCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = if (isCompleted) pulseColors.puttyWell else pulseColors.cardSurface,
        cornerRadius = 16.dp,
        shadowOffset = 3.dp,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    TactileIconSquare(
                        containerColor = if (isCompleted) pulseColors.sageSoft else pulseColors.yellowSoft,
                        size = 40.dp,
                        cornerRadius = 10.dp,
                        shadowOffset = 2.dp
                    ) {
                        Icon(
                            imageVector = planIconFor(pwd.plan.title, pwd.plan.category),
                            contentDescription = null,
                            tint = pulseColors.borderInk,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = pwd.plan.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(
                                R.string.card_detail_plan_meta,
                                pwd.plan.merchant ?: stringResource(R.string.label_merchant_fallback),
                                pwd.plan.tenureMonths,
                                pwd.plan.interestRate.toString()
                            ),
                            style = MaterialTheme.typography.labelSmall.monoTabular(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                StatusPillBadge(
                    text = stringResource(
                        if (isCompleted) PlanStatus.COMPLETED.labelRes() else PlanStatus.ACTIVE.labelRes()
                    ),
                    tone = if (isCompleted) BadgeTone.NEUTRAL else BadgeTone.SUCCESS,
                    showDot = !isCompleted
                )
            }

            if (!isCompleted) {
                val next = pwd.nextUpcomingInstallment
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (next != null) {
                            stringResource(
                                R.string.card_detail_plan_next,
                                pwd.paidCount + 1,
                                pwd.totalCount,
                                Formatters.formatShortDate(next.dueDate)
                            )
                        } else {
                            stringResource(R.string.card_detail_plan_paid_count, pwd.paidCount, pwd.totalCount)
                        },
                        style = MaterialTheme.typography.labelSmall.monoTabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = stringResource(
                            R.string.plans_metric_monthly_value,
                            Formatters.formatMoney(pwd.plan.monthlyAmount, currency, showCents = false)
                        ),
                        style = MaterialTheme.typography.labelMedium.monoTabular(),
                        fontWeight = FontWeight.Bold
                    )
                }
                AnimatedPulseProgressBar(
                    progress = pwd.progressFraction,
                    color = pulseColors.yellow,
                    height = 10.dp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(
                            R.string.card_detail_paid_amount,
                            Formatters.formatMoney(pwd.paidAmountCents, currency, showCents = false)
                        ),
                        style = MaterialTheme.typography.labelSmall.monoTabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = stringResource(
                            R.string.dashboard_amount_remaining,
                            Formatters.formatMoney(pwd.remainingAmountCents, currency, showCents = false)
                        ),
                        style = MaterialTheme.typography.labelSmall.monoTabular(),
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = pulseColors.borderInk,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = stringResource(R.string.card_detail_paid_off_date, Formatters.formatShortDate(pwd.expectedEndDate)),
                            style = MaterialTheme.typography.labelSmall.monoTabular(),
                            fontWeight = FontWeight.Bold,
                            color = pulseColors.borderInk
                        )
                    }
                    Text(
                        text = stringResource(
                            R.string.card_detail_total_cost,
                            Formatters.formatMoney(pwd.totalCostCents, currency, showCents = false)
                        ),
                        style = MaterialTheme.typography.labelSmall.monoTabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun MessagePreviewRow(
    msg: DetectedMessage,
    currencyCode: String
) {
    val pulseColors = PulseTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = if (msg.type == MessageType.STATEMENT) Icons.Rounded.MarkEmailRead else Icons.Rounded.Sms,
                    contentDescription = null,
                    tint = pulseColors.borderInk,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = stringResource(R.string.card_detail_sms_header, msg.sender, stringResource(msg.type.labelRes())),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            StatusPillBadge(
                text = stringResource(msg.reviewStatus.labelRes()),
                tone = when (msg.reviewStatus) {
                    ReviewStatus.AUTO_MATCHED -> BadgeTone.PRIMARY_SOFT
                    ReviewStatus.CONFIRMED -> BadgeTone.SUCCESS
                    ReviewStatus.PENDING -> BadgeTone.PENDING
                    ReviewStatus.IGNORED -> BadgeTone.NEUTRAL
                }
            )
        }
        Text(
            text = msg.body,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = Formatters.formatTimestamp(msg.receivedAt),
                style = MaterialTheme.typography.labelSmall.monoTabular(),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            msg.extractedAmount?.let { amt ->
                Text(
                    text = Formatters.formatMoney(amt, currencyCode),
                    style = MaterialTheme.typography.labelMedium.monoTabular(),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun SpecRow(
    icon: ImageVector,
    label: String,
    value: String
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
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(17.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.monoTabular(),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun StatementReconciliationCard(
    currencyCode: String,
    reconciliation: StatementReconciliationSummary,
    onPreviousCycle: () -> Unit,
    onNextCycle: () -> Unit,
    onToggleInstallmentPaid: (Long, Boolean) -> Unit,
    onOpenPlanDetail: (Long) -> Unit,
    onMarkStatementPaid: (List<Long>) -> Unit
) {
    val pulseColors = PulseTheme.colors
    val cycleRangeText = stringResource(
        R.string.card_detail_reconcile_cycle_range,
        Formatters.formatShortDate(reconciliation.cycle.startDate),
        Formatters.formatShortDate(reconciliation.cycle.endDate)
    )
    val dueText = stringResource(
        R.string.card_detail_reconcile_due,
        Formatters.formatShortDate(reconciliation.cycle.paymentDueDate)
    )

    TactileCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = pulseColors.cardSurface,
        cornerRadius = 18.dp,
        shadowOffset = 3.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    TactileIconSquare(
                        containerColor = pulseColors.yellowSoft,
                        size = 36.dp,
                        cornerRadius = 10.dp,
                        shadowOffset = 2.dp
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                            contentDescription = null,
                            tint = pulseColors.borderInk,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.card_detail_reconcile_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "$cycleRangeText · $dueText",
                            style = MaterialTheme.typography.labelSmall.monoTabular(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onPreviousCycle,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = stringResource(R.string.cd_prev_cycle),
                            tint = pulseColors.borderInk
                        )
                    }
                    IconButton(
                        onClick = onNextCycle,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = stringResource(R.string.cd_next_cycle),
                            tint = pulseColors.borderInk
                        )
                    }
                }
            }

            if (reconciliation.items.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = pulseColors.canvas,
                    border = BorderStroke(1.dp, pulseColors.outlineInk.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.card_detail_reconcile_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = Formatters.formatMoney(reconciliation.totalStatementCents, currencyCode),
                        style = MaterialTheme.typography.titleLarge.monoTabular(),
                        fontWeight = FontWeight.Bold
                    )
                    StatusPillBadge(
                        text = if (reconciliation.isFullyReconciled) {
                            stringResource(R.string.card_detail_reconcile_all_paid)
                        } else {
                            stringResource(
                                R.string.card_detail_reconcile_progress,
                                reconciliation.paidCount,
                                reconciliation.items.size
                            )
                        },
                        tone = if (reconciliation.isFullyReconciled) BadgeTone.SUCCESS else BadgeTone.PRIMARY_SOFT
                    )
                }

                AnimatedPulseProgressBar(
                    progress = reconciliation.progressFraction,
                    color = pulseColors.sage,
                    trackColor = pulseColors.puttyWell,
                    height = 10.dp
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    reconciliation.items.forEach { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (item.isPaid) pulseColors.sageSoft.copy(alpha = 0.45f) else pulseColors.canvas
                                )
                                .border(
                                    1.dp,
                                    pulseColors.outlineInk.copy(alpha = 0.55f),
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable { onToggleInstallmentPaid(item.installmentId, !item.isPaid) }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Checkbox(
                                checked = item.isPaid,
                                onCheckedChange = { checked ->
                                    onToggleInstallmentPaid(item.installmentId, checked)
                                },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = pulseColors.borderInk,
                                    uncheckedColor = pulseColors.outlineInk,
                                    checkmarkColor = pulseColors.cardSurface
                                ),
                                modifier = Modifier.size(22.dp)
                            )

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onOpenPlanDetail(item.planId) }
                            ) {
                                Text(
                                    text = item.planTitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textDecoration = if (item.isPaid) TextDecoration.LineThrough else TextDecoration.None,
                                    color = if (item.isPaid) {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                                Text(
                                    text = stringResource(
                                        R.string.card_detail_reconcile_inst_meta,
                                        item.installmentNumber,
                                        item.totalInstallments,
                                        Formatters.formatShortDate(item.dueDate)
                                    ),
                                    style = MaterialTheme.typography.labelSmall.monoTabular(),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Text(
                                text = Formatters.formatMoney(item.amountCents, currencyCode),
                                style = MaterialTheme.typography.labelLarge.monoTabular(),
                                fontWeight = FontWeight.Bold,
                                textDecoration = if (item.isPaid) TextDecoration.LineThrough else TextDecoration.None,
                                color = if (item.isPaid) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }
                    }
                }

                if (reconciliation.unpaidCount > 0) {
                    val unpaidIds = reconciliation.items.filter { !it.isPaid }.map { it.installmentId }
                    TactileButton(
                        onClick = { onMarkStatementPaid(unpaidIds) },
                        containerColor = pulseColors.yellow,
                        contentColor = pulseColors.onFabContainer,
                        cornerRadius = 12.dp,
                        shadowOffset = 2.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = if (reconciliation.unpaidCount == 1) {
                                stringResource(
                                    R.string.card_detail_reconcile_mark_one,
                                    Formatters.formatMoney(reconciliation.unpaidCents, currencyCode)
                                )
                            } else {
                                stringResource(
                                    R.string.card_detail_reconcile_mark_many,
                                    reconciliation.unpaidCount,
                                    Formatters.formatMoney(reconciliation.unpaidCents, currencyCode)
                                )
                            },
                            style = MaterialTheme.typography.labelLarge.monoTabular(),
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else if (reconciliation.isFullyReconciled) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = pulseColors.sageSoft,
                        border = BorderStroke(1.dp, pulseColors.outlineInk),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = pulseColors.borderInk,
                                modifier = Modifier.size(17.dp)
                            )
                            Text(
                                text = stringResource(R.string.card_detail_reconcile_settled_banner),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = pulseColors.borderInk
                            )
                        }
                    }
                }
            }
        }
    }
}
