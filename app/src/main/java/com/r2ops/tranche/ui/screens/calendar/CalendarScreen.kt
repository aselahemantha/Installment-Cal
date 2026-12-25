package com.r2ops.tranche.ui.screens.calendar

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.r2ops.tranche.R
import com.r2ops.tranche.domain.model.InstallmentStatus
import com.r2ops.tranche.domain.util.Formatters
import com.r2ops.tranche.ui.components.AnimatedPulseProgressBar
import com.r2ops.tranche.ui.components.BadgeTone
import com.r2ops.tranche.ui.components.CalendarLoadingSkeleton
import com.r2ops.tranche.ui.components.PulseEmptyStateCard
import com.r2ops.tranche.ui.components.StatusPillBadge
import com.r2ops.tranche.ui.components.SwipeToMarkPaidContainer
import com.r2ops.tranche.ui.components.TactileButton
import com.r2ops.tranche.ui.components.TactileCard
import com.r2ops.tranche.ui.components.TactileIconSquare
import com.r2ops.tranche.ui.util.labelRes
import com.r2ops.tranche.ui.components.planIconFor
import com.r2ops.tranche.ui.components.pressScale
import com.r2ops.tranche.ui.theme.PulseTheme
import com.r2ops.tranche.ui.theme.monoTabular
import com.r2ops.tranche.ui.theme.tabular
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

@Composable
fun CalendarScreen(
    state: CalendarUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onJumpToToday: () -> Unit,
    onSelectCard: (Long?) -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    onExportCsv: () -> Unit,
    onAddPlan: () -> Unit,
    onOpenPlanDetail: (Long) -> Unit,
    onMarkInstallmentPaid: (Long, String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val pulseColors = PulseTheme.colors
    val platformLocale = LocalConfiguration.current.locales.get(0) ?: Locale.US
    val isCurrentMonth = state.currentMonth == YearMonth.now()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(pulseColors.canvas),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Month Selector & Header Unit
        item(key = "calendar_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.calendar_kicker),
                        style = MaterialTheme.typography.labelSmall.monoTabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.calendar_title),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        AnimatedVisibility(visible = !isCurrentMonth) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = pulseColors.yellow,
                                border = BorderStroke(1.dp, pulseColors.outlineInk),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable(onClick = onJumpToToday)
                            ) {
                                Text(
                                    text = stringResource(R.string.calendar_today),
                                    style = MaterialTheme.typography.labelSmall.monoTabular(),
                                    fontWeight = FontWeight.Bold,
                                    color = pulseColors.onFabContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }

                TactileCard(
                    containerColor = pulseColors.cardSurface,
                    cornerRadius = 14.dp,
                    shadowOffset = 2.dp
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 3.dp)
                    ) {
                        IconButton(onClick = onPreviousMonth, modifier = Modifier.size(32.dp)) {
                            Icon(
                                Icons.Rounded.ChevronLeft,
                                contentDescription = stringResource(R.string.cd_previous_month),
                                tint = pulseColors.borderInk
                            )
                        }
                        AnimatedContent(
                            targetState = state.currentMonth,
                            transitionSpec = {
                                if (targetState > initialState) {
                                    (slideInHorizontally { it / 3 } + fadeIn()) togetherWith
                                        (slideOutHorizontally { -it / 3 } + fadeOut())
                                } else {
                                    (slideInHorizontally { -it / 3 } + fadeIn()) togetherWith
                                        (slideOutHorizontally { it / 3 } + fadeOut())
                                }
                            },
                            label = "month_label_anim"
                        ) { month ->
                            Text(
                                text = Formatters.formatShortMonthYear(month),
                                style = MaterialTheme.typography.labelLarge.monoTabular(),
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                        }
                        IconButton(onClick = onNextMonth, modifier = Modifier.size(32.dp)) {
                            Icon(
                                Icons.Rounded.ChevronRight,
                                contentDescription = stringResource(R.string.cd_next_month),
                                tint = pulseColors.borderInk
                            )
                        }
                    }
                }
            }
        }

        // Card Filter Chips
        if (state.isLoading) {
            item(key = "calendar_loading") {
                CalendarLoadingSkeleton()
            }
            return@LazyColumn
        }

        if (state.cards.isNotEmpty()) {
            item(key = "card_filter_chips") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val allSelected = state.selectedCardId == null
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (allSelected) pulseColors.yellow else pulseColors.cardSurface,
                        border = BorderStroke(1.5.dp, pulseColors.outlineInk),
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectCard(null) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (allSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = pulseColors.onFabContainer,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Text(
                                text = stringResource(R.string.calendar_all_cards),
                                style = MaterialTheme.typography.labelMedium.monoTabular(),
                                fontWeight = FontWeight.Bold,
                                color = if (allSelected) pulseColors.onFabContainer else pulseColors.borderInk
                            )
                        }
                    }

                    state.cards.forEach { card ->
                        val selected = state.selectedCardId == card.id
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) pulseColors.yellow else pulseColors.cardSurface,
                            border = BorderStroke(1.5.dp, pulseColors.outlineInk),
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectCard(card.id) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(Color(card.colorArgb))
                                        .border(1.dp, pulseColors.outlineInk, CircleShape)
                                )
                                Text(
                                    text = card.nickname,
                                    style = MaterialTheme.typography.labelMedium.monoTabular(),
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) pulseColors.onFabContainer else pulseColors.borderInk
                                )
                            }
                        }
                    }
                }
            }
        }

        // Total Monthly Commitment Tactile Banner
        item(key = "monthly_banner") {
            TactileCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = pulseColors.creamCard,
                cornerRadius = 20.dp,
                shadowOffset = 4.dp
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.calendar_monthly_commitment),
                                style = MaterialTheme.typography.labelSmall.monoTabular(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = Formatters.formatMoney(state.monthlyCommitmentCents, state.currencyCode),
                                    style = MaterialTheme.typography.headlineMedium.monoTabular(),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(R.string.calendar_plans_fraction, state.activePlanCountInMonth),
                                    style = MaterialTheme.typography.labelMedium.monoTabular(),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(bottom = 4.dp)
                                )
                            }
                            if (state.monthlyTotalsByCurrency.size > 1) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    state.monthlyTotalsByCurrency.forEach { entry ->
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = pulseColors.cardSurface,
                                            border = BorderStroke(1.dp, pulseColors.outlineInk)
                                        ) {
                                            Text(
                                                text = Formatters.formatMoney(entry.amountCents, entry.currencyCode),
                                                style = MaterialTheme.typography.labelSmall.monoTabular(),
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        TactileIconSquare(
                            containerColor = pulseColors.yellow,
                            size = 44.dp,
                            cornerRadius = 12.dp,
                            shadowOffset = 2.dp
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarToday,
                                contentDescription = null,
                                tint = pulseColors.onFabContainer,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    val cycleTotal = (state.settledInMonthCents + state.remainingInMonthCents).coerceAtLeast(1L)
                    val settledProgress = (state.settledInMonthCents.toFloat() / cycleTotal.toFloat()).coerceIn(0f, 1f)
                    AnimatedPulseProgressBar(
                        progress = settledProgress,
                        color = pulseColors.sage,
                        remainingTrackColor = pulseColors.coralSoft,
                        height = 12.dp
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.TrendingDown,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = stringResource(
                                    R.string.calendar_settled_value,
                                    Formatters.formatMoney(state.settledInMonthCents, state.currencyCode)
                                ),
                                style = MaterialTheme.typography.labelSmall.monoTabular(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = stringResource(
                                R.string.calendar_remaining_value,
                                Formatters.formatMoney(state.remainingInMonthCents, state.currencyCode)
                            ),
                            style = MaterialTheme.typography.labelSmall.monoTabular(),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Weekly Deduction Window
        item(key = "weekly_window") {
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
                    val weekNum = state.selectedDate.get(WeekFields.ISO.weekOfWeekBasedYear())
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.calendar_weekly_window),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = pulseColors.lavenderSoft,
                            border = BorderStroke(1.dp, pulseColors.outlineInk)
                        ) {
                            Text(
                                text = stringResource(R.string.calendar_week_label, weekNum),
                                style = MaterialTheme.typography.labelSmall.monoTabular(),
                                fontWeight = FontWeight.Bold,
                                color = pulseColors.borderInk,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        state.weekDays.forEach { day ->
                            val bg = when {
                                day.isSelected -> pulseColors.yellow
                                day.hasDeduction -> pulseColors.coralSoft
                                else -> pulseColors.puttyWell
                            }
                            val borderColor = if (day.isSelected || day.hasDeduction) {
                                pulseColors.outlineInk
                            } else {
                                pulseColors.outlineInk.copy(alpha = 0.45f)
                            }
                            val dayFg = if (day.isSelected) pulseColors.onFabContainer else pulseColors.borderInk
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(bg)
                                    .border(1.2.dp, borderColor, RoundedCornerShape(10.dp))
                                    .pressScale(pressedScale = 0.94f) { onSelectDate(day.date) }
                                    .padding(vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = day.date.dayOfWeek.getDisplayName(TextStyle.NARROW, platformLocale),
                                    style = MaterialTheme.typography.labelSmall.monoTabular(),
                                    fontWeight = FontWeight.Bold,
                                    color = if (day.isSelected) pulseColors.onFabContainer.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = day.date.dayOfMonth.toString(),
                                    style = MaterialTheme.typography.titleMedium.monoTabular(),
                                    fontWeight = FontWeight.Bold,
                                    color = dayFg
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                day.hasDeduction && day.isSelected -> pulseColors.coral
                                                day.hasDeduction -> pulseColors.borderInk
                                                else -> Color.Transparent
                                            }
                                        )
                                )
                            }
                        }
                    }

                    // Active Day Callout
                    AnimatedContent(
                        targetState = state.selectedDate to state.selectedDayDeductions,
                        label = "day_callout_anim"
                    ) { (date, dayDeductions) ->
                        val firstSelected = dayDeductions.firstOrNull()
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (firstSelected != null) pulseColors.yellowHighlight else pulseColors.puttyWell,
                            border = BorderStroke(1.dp, pulseColors.outlineInk),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    TactileIconSquare(
                                        containerColor = if (firstSelected != null) pulseColors.yellow else pulseColors.cardSurface,
                                        size = 34.dp,
                                        cornerRadius = 10.dp,
                                        shadowOffset = 1.dp
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.EventAvailable,
                                            contentDescription = null,
                                            tint = if (firstSelected != null) pulseColors.onFabContainer else pulseColors.borderInk,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = if (firstSelected != null) {
                                                stringResource(R.string.calendar_scheduled_on, Formatters.formatShortDate(date))
                                            } else {
                                                stringResource(R.string.calendar_no_charges_on, Formatters.formatShortDate(date))
                                            },
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = if (firstSelected != null) {
                                                stringResource(
                                                    R.string.calendar_day_plan_due,
                                                    firstSelected.planWithDetails.plan.title,
                                                    dayDeductions.size
                                                )
                                            } else {
                                                stringResource(R.string.calendar_tap_day_hint)
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                if (firstSelected != null) {
                                    val dayTotal = dayDeductions.sumOf { it.installment.amount }
                                    Text(
                                        text = Formatters.formatMoney(dayTotal, state.currencyCode),
                                        style = MaterialTheme.typography.titleSmall.monoTabular(),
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

        // Immediate Highlights (Next 7 Days)
        if (state.immediateHighlights.isNotEmpty()) {
            item(key = "highlights_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.calendar_immediate_highlights),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.calendar_next_7_days),
                        style = MaterialTheme.typography.labelSmall.monoTabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            items(state.immediateHighlights, key = { "hl_${it.installment.id}" }) { item ->
                val pwd = item.planWithDetails
                val inst = item.installment
                val currency = pwd.card?.currency ?: state.currencyCode
                SwipeToMarkPaidContainer(
                    enabled = inst.status != InstallmentStatus.PAID,
                    onMarkPaid = { onMarkInstallmentPaid(inst.id, pwd.plan.title) },
                    modifier = Modifier.animateItem()
                ) {
                    TactileCard(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = pulseColors.cardSurface,
                        cornerRadius = 16.dp,
                        shadowOffset = 3.dp,
                        onClick = { onOpenPlanDetail(pwd.plan.id) }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(pulseColors.puttyWell)
                                        .border(1.dp, pulseColors.outlineInk, RoundedCornerShape(12.dp)),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = inst.dueDate.month.getDisplayName(TextStyle.SHORT, platformLocale).uppercase(),
                                        style = MaterialTheme.typography.labelSmall.monoTabular(),
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = inst.dueDate.dayOfMonth.toString(),
                                        style = MaterialTheme.typography.titleMedium.monoTabular(),
                                        fontWeight = FontWeight.Bold,
                                        color = pulseColors.borderInk
                                    )
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = pwd.plan.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        StatusPillBadge(text = stringResource(InstallmentStatus.UPCOMING.labelRes()), tone = BadgeTone.UPCOMING)
                                    }
                                    Text(
                                        text = pwd.card?.nickname ?: stringResource(R.string.label_card_fallback),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = Formatters.formatMoney(inst.amount, currency),
                                    style = MaterialTheme.typography.titleSmall.monoTabular(),
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = stringResource(R.string.dashboard_inst_fraction, inst.number, pwd.totalCount),
                                    style = MaterialTheme.typography.labelSmall.monoTabular(),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Detailed Month Deductions Header
        item(key = "month_deductions_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.calendar_deductions_month, Formatters.formatMonthYear(state.currentMonth)),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                if (state.monthDeductions.isNotEmpty()) {
                    TactileButton(
                        onClick = onExportCsv,
                        containerColor = pulseColors.coral,
                        contentColor = pulseColors.borderInk,
                        cornerRadius = 10.dp,
                        shadowOffset = 2.dp,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FileDownload,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.calendar_export_csv),
                            style = MaterialTheme.typography.labelSmall.monoTabular(),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        if (state.monthDeductions.isEmpty()) {
            item(key = "empty_month") {
                PulseEmptyStateCard(
                    icon = Icons.Rounded.CalendarMonth,
                    title = stringResource(R.string.calendar_empty_month_title, Formatters.formatMonthYear(state.currentMonth)),
                    subtitle = stringResource(R.string.calendar_empty_month_subtitle),
                    primaryActionLabel = stringResource(R.string.chrome_add_plan),
                    onPrimaryAction = onAddPlan
                )
            }
        } else {
            items(state.monthDeductions, key = { "m_${it.installment.id}" }) { item ->
                val pwd = item.planWithDetails
                val inst = item.installment
                val currency = pwd.card?.currency ?: state.currencyCode
                val isPaid = inst.status == InstallmentStatus.PAID
                val iconBg = if (isPaid) pulseColors.sageSoft else pulseColors.blueSoft

                SwipeToMarkPaidContainer(
                    enabled = !isPaid,
                    onMarkPaid = { onMarkInstallmentPaid(inst.id, pwd.plan.title) },
                    modifier = Modifier.animateItem()
                ) {
                    TactileCard(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = pulseColors.cardSurface,
                        cornerRadius = 16.dp,
                        shadowOffset = 3.dp,
                        onClick = { onOpenPlanDetail(pwd.plan.id) }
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
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    TactileIconSquare(
                                        containerColor = iconBg,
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
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = pwd.plan.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            StatusPillBadge(
                                                text = stringResource(
                                                    if (isPaid) InstallmentStatus.PAID.labelRes() else InstallmentStatus.UPCOMING.labelRes()
                                                ),
                                                tone = if (isPaid) BadgeTone.SUCCESS else BadgeTone.UPCOMING
                                            )
                                        }
                                        Text(
                                            text = stringResource(
                                                R.string.calendar_date_and_card,
                                                Formatters.formatFullDate(inst.dueDate),
                                                pwd.card?.nickname ?: stringResource(R.string.label_card_fallback)
                                            ),
                                            style = MaterialTheme.typography.labelSmall.monoTabular(),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Text(
                                    text = Formatters.formatMoney(inst.amount, currency),
                                    style = MaterialTheme.typography.titleMedium.monoTabular(),
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            AnimatedPulseProgressBar(
                                progress = pwd.progressFraction,
                                height = 10.dp,
                                color = if (isPaid) pulseColors.sage else pulseColors.blue
                            )
                        }
                    }
                }
            }
        }

        // Smart Proactive Tip
        if (state.optimizationTip != null) {
            item(key = "tip_card") {
                TactileCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = pulseColors.yellowSoft,
                    cornerRadius = 16.dp,
                    shadowOffset = 2.dp
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        TactileIconSquare(
                            containerColor = pulseColors.yellow,
                            size = 36.dp,
                            cornerRadius = 10.dp,
                            shadowOffset = 1.dp
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lightbulb,
                                contentDescription = null,
                                tint = pulseColors.onFabContainer,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column {
                            Text(
                                text = stringResource(R.string.calendar_cycle_optimization),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = state.optimizationTip,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
