package com.nebulatech.installmentpulse.ui.screens.cards

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Archive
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
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nebulatech.installmentpulse.domain.model.CardWithSummary
import com.nebulatech.installmentpulse.domain.model.DetectedMessage
import com.nebulatech.installmentpulse.domain.model.InstallmentStatus
import com.nebulatech.installmentpulse.domain.model.MessageType
import com.nebulatech.installmentpulse.domain.model.PlanWithDetails
import com.nebulatech.installmentpulse.domain.model.ReviewStatus
import com.nebulatech.installmentpulse.domain.util.Formatters
import com.nebulatech.installmentpulse.ui.components.AnimatedPulseProgressBar
import com.nebulatech.installmentpulse.ui.components.BadgeTone
import com.nebulatech.installmentpulse.ui.components.PulseEmptyStateCard
import com.nebulatech.installmentpulse.ui.components.PulseStackTopBar
import com.nebulatech.installmentpulse.ui.components.StatusPillBadge
import com.nebulatech.installmentpulse.ui.components.planIconFor
import com.nebulatech.installmentpulse.ui.theme.CardColorPresets
import com.nebulatech.installmentpulse.ui.theme.PulseTheme
import com.nebulatech.installmentpulse.ui.theme.tabular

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
    onOpenSettings: () -> Unit
) {
    val pulseColors = PulseTheme.colors

    Scaffold(
        topBar = {
            PulseStackTopBar(
                title = summary?.card?.nickname ?: "Card Details",
                onBackClick = onBack,
                actions = {
                    if (summary != null) {
                        IconButton(onClick = { onToggleArchive(summary.card.id, !summary.card.archived) }) {
                            Icon(
                                imageVector = Icons.Rounded.Archive,
                                contentDescription = if (summary.card.archived) "Unarchive" else "Archive"
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        if (summary == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text("Card not found", style = MaterialTheme.typography.bodyLarge)
            }
            return@Scaffold
        }

        val card = summary.card
        val totalInstallmentsAll = (summary.activePlans + summary.completedPlans)
            .flatMap { it.installments }
        val paidCountAll = totalInstallmentsAll.count { it.status == InstallmentStatus.PAID }
        val missedCount = totalInstallmentsAll.count { it.status == InstallmentStatus.MISSED }
        val onTimeRecord = if (paidCountAll + missedCount > 0) {
            "${((paidCountAll.toFloat() / (paidCountAll + missedCount)) * 100).toInt()}% Record"
        } else "100% Record"

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Card Detail Hero Card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shadowElevation = 2.dp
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
                                modifier = Modifier.weight(1f).padding(end = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Mini Card Badge
                                Column(
                                    modifier = Modifier
                                        .size(width = 56.dp, height = 40.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(card.colorArgb))
                                        .padding(5.dp),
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
                                            tint = Color.White,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = card.network.name.take(4),
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                            color = Color.White.copy(alpha = 0.85f)
                                        )
                                    }
                                    Text(
                                        text = "••${card.last4}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.sp,
                                            fontFamily = FontFamily.Monospace
                                        ),
                                        color = Color.White
                                    )
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = card.nickname,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${card.network.displayName} · Ending in ${card.last4}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Button(
                                onClick = { onEditCard(card.id) },
                                shape = RoundedCornerShape(999.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                modifier = Modifier.height(38.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.size(4.dp))
                                Text("Edit", style = MaterialTheme.typography.labelLarge)
                            }
                        }

                        // Status Pills
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StatusPillBadge(
                                text = if (card.archived) "Archived" else "Active Card",
                                tone = if (card.archived) BadgeTone.NEUTRAL else BadgeTone.SECONDARY_SOFT,
                                showDot = !card.archived
                            )
                            StatusPillBadge(
                                text = if (autoDetectionEnabled) "Auto-Detect On" else "Manual / Share",
                                tone = BadgeTone.NEUTRAL
                            )
                            StatusPillBadge(
                                text = "Due ${Formatters.formatOrdinal(card.dueDay)}",
                                tone = BadgeTone.NEUTRAL
                            )
                        }

                        // Installment Allocation Bar
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Installment Allocation",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${summary.utilizationPercent}% Locked",
                                    style = MaterialTheme.typography.labelSmall.tabular(),
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            AnimatedPulseProgressBar(progress = summary.utilizationFraction)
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
                        iconBg = pulseColors.primaryFixed,
                        iconTint = pulseColors.onPrimaryFixed,
                        label = "Monthly Due",
                        value = Formatters.formatMoney(summary.monthlyCommitmentCents, card.currency),
                        caption = "${summary.activePlans.size} active",
                        modifier = Modifier.weight(1f)
                    )
                    CardStatTile(
                        icon = Icons.Rounded.PieChart,
                        iconBg = pulseColors.secondaryFixed,
                        iconTint = pulseColors.onSecondaryFixed,
                        label = "Limit Locked",
                        value = "${summary.utilizationPercent}%",
                        caption = "${Formatters.formatCompactMoney(summary.lockedAmountCents, card.currency)} / ${Formatters.formatCompactMoney(card.creditLimit ?: 0L, card.currency)}",
                        modifier = Modifier.weight(1f)
                    )
                    CardStatTile(
                        icon = Icons.Rounded.Verified,
                        iconBg = pulseColors.tertiaryFixed,
                        iconTint = pulseColors.onTertiaryFixed,
                        label = "On-Time Pay",
                        value = "$paidCountAll/${(paidCountAll + missedCount).coerceAtLeast(paidCountAll)}",
                        caption = onTimeRecord,
                        modifier = Modifier.weight(1f)
                    )
                }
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
                            text = "Plans on this Card",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "${summary.activePlans.size + summary.completedPlans.size}",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                    Text(
                        text = "${summary.activePlans.size} Ongoing · ${summary.completedPlans.size} Done",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (summary.activePlans.isEmpty() && summary.completedPlans.isEmpty()) {
                item {
                    PulseEmptyStateCard(
                        icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                        title = "No plans on this card yet",
                        subtitle = "Create an installment plan linked to ${card.nickname} to track its schedule and credit limit lock.",
                        primaryActionLabel = "Add Plan on This Card",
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
                            text = "Recent Messages & SMS Alerts",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Auto-parsed",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        shadowElevation = 1.dp
                    ) {
                        Column {
                            recentMessages.take(5).forEachIndexed { idx, msg ->
                                MessagePreviewRow(msg = msg, currencyCode = card.currency)
                                if (idx < recentMessages.take(5).lastIndex) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainerHigh)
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
                        text = "Card Specifications & Schedule",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shadowElevation = 1.dp
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            SpecRow(Icons.Rounded.AccountBalance, "Issuing Bank", card.bank)
                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.surfaceContainerHighest)
                            SpecRow(
                                Icons.Rounded.CreditScore,
                                "Credit Limit",
                                card.creditLimit?.let { Formatters.formatMoney(it, card.currency) } ?: "Not set"
                            )
                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.surfaceContainerHighest)
                            SpecRow(Icons.AutoMirrored.Rounded.ReceiptLong, "Statement Date", "${Formatters.formatOrdinal(card.statementDay)} of every month")
                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.surfaceContainerHighest)
                            SpecRow(
                                Icons.Rounded.Event,
                                "Payment Due Date",
                                "${Formatters.formatOrdinal(card.dueDay)} of every month",
                                valueColor = MaterialTheme.colorScheme.primary
                            )
                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.surfaceContainerHighest)
                            SpecRow(Icons.Rounded.Palette, "Card Theme", CardColorPresets.fromArgb(card.colorArgb).name)
                        }
                    }
                }
            }

            // Payment Reminders Banner
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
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
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                            Column {
                                Text(
                                    text = "Payment Reminders",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = "Alerts sent $reminderDaysBefore days before the ${Formatters.formatOrdinal(card.dueDay)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                                )
                            }
                        }

                        Button(
                            onClick = onOpenSettings,
                            shape = RoundedCornerShape(999.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Text("Configure", style = MaterialTheme.typography.labelMedium)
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
    iconTint: Color,
    label: String,
    value: String,
    caption: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(16.dp))
            }
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium.tabular(),
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Text(
                    text = caption,
                    style = MaterialTheme.typography.labelSmall,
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
    val currency = pwd.card?.currency ?: "USD"
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (isCompleted) MaterialTheme.colorScheme.surfaceContainerLowest else MaterialTheme.colorScheme.surfaceContainerLow,
        shadowElevation = 1.dp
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
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = planIconFor(pwd.plan.title, pwd.plan.category),
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = pwd.plan.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${pwd.plan.merchant ?: "Merchant"} · ${pwd.plan.tenureMonths} mos @ ${pwd.plan.interestRate}%",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                StatusPillBadge(
                    text = if (isCompleted) "Completed" else "Active",
                    tone = if (isCompleted) BadgeTone.NEUTRAL else BadgeTone.SECONDARY_SOFT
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
                            "Plan ${pwd.paidCount + 1} of ${pwd.totalCount} · Due ${Formatters.formatShortDate(next.dueDate)}"
                        } else {
                            "${pwd.paidCount} of ${pwd.totalCount} paid"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${Formatters.formatMoney(pwd.plan.monthlyAmount, currency, showCents = false)} / mo",
                        style = MaterialTheme.typography.labelMedium.tabular(),
                        fontWeight = FontWeight.SemiBold
                    )
                }
                AnimatedPulseProgressBar(
                    progress = pwd.progressFraction,
                    height = 6.dp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${Formatters.formatMoney(pwd.paidAmountCents, currency, showCents = false)} paid",
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${Formatters.formatMoney(pwd.remainingAmountCents, currency, showCents = false)} remaining",
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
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
                            tint = PulseTheme.colors.onSuccessContainer,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Paid off ${Formatters.formatShortDate(pwd.expectedEndDate)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = PulseTheme.colors.onSuccessContainer
                        )
                    }
                    Text(
                        text = "$0 / ${Formatters.formatMoney(pwd.totalCostCents, currency, showCents = false)}",
                        style = MaterialTheme.typography.labelSmall.tabular(),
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
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "${msg.sender}: ${msg.type.displayName}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            StatusPillBadge(
                text = msg.reviewStatus.displayName,
                tone = when (msg.reviewStatus) {
                    ReviewStatus.AUTO_MATCHED -> BadgeTone.PRIMARY_SOFT
                    ReviewStatus.CONFIRMED -> BadgeTone.SECONDARY_SOFT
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
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            msg.extractedAmount?.let { amt ->
                Text(
                    text = Formatters.formatMoney(amt, currencyCode),
                    style = MaterialTheme.typography.labelMedium.tabular(),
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
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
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
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = valueColor
        )
    }
}
