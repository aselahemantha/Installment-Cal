package com.r2ops.tranche.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity as actionStartIntent
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontFamily
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.r2ops.tranche.MainActivity
import com.r2ops.tranche.R
import com.r2ops.tranche.TrancheApplication
import com.r2ops.tranche.domain.model.AppThemeMode
import com.r2ops.tranche.domain.util.Formatters
import com.r2ops.tranche.ui.theme.DarkPulseColors
import com.r2ops.tranche.ui.theme.LightPulseColors
import com.r2ops.tranche.ui.theme.withAppAccent
import com.r2ops.tranche.ui.navigation.AppDeepLink
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Home screen Glance widget displaying upcoming installment deductions and this month's summary
 * using Tranche's tactile indie aesthetic across compact, wide, and expanded heights.
 */
class TrancheSummaryWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(COMPACT_SIZE, WIDE_SIZE, LARGE_SIZE)
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val data = loadWidgetData(context)
        provideContent {
            GlanceTheme {
                TrancheWidgetContent(context = context, data = data)
            }
        }
    }

    private suspend fun loadWidgetData(context: Context): TrancheWidgetData {
        val app = context.applicationContext as? TrancheApplication
            ?: return TrancheWidgetCalculator.compute(
                plans = emptyList(),
                defaultCurrency = "USD",
                appAccentArgb = null
            )

        return runCatching {
            val prefs = app.container.preferencesRepository.preferencesFlow.first()
            val (_, plans) = app.container.repository.getAllAllPlansAndCardsForWorker()
            TrancheWidgetCalculator.compute(
                plans = plans,
                defaultCurrency = prefs.defaultCurrency,
                appAccentArgb = prefs.appAccentArgb,
                themeMode = prefs.themeMode
            )
        }.getOrElse {
            TrancheWidgetCalculator.compute(
                plans = emptyList(),
                defaultCurrency = "USD",
                appAccentArgb = null
            )
        }
    }

    companion object {
        private val COMPACT_SIZE = DpSize(170.dp, 110.dp)
        private val WIDE_SIZE = DpSize(270.dp, 110.dp)
        private val LARGE_SIZE = DpSize(270.dp, 200.dp)
    }
}

class TrancheSummaryWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TrancheSummaryWidget()
}

class RefreshWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        TrancheSummaryWidget().update(context, glanceId)
    }
}

object TrancheWidgetUpdater {
    private val updateScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    suspend fun updateAll(context: Context) {
        TrancheSummaryWidget().updateAll(context.applicationContext)
    }

    fun requestUpdate(context: Context) {
        val appContext = context.applicationContext
        updateScope.launch {
            runCatching {
                TrancheSummaryWidget().updateAll(appContext)
            }
        }
    }
}

private data class WidgetPalette(
    val canvas: ColorProvider,
    val cardSurface: ColorProvider,
    val accentCard: ColorProvider,
    val well: ColorProvider,
    val primaryInk: ColorProvider,
    val secondaryInk: ColorProvider,
    val accentBg: ColorProvider,
    val accentInk: ColorProvider,
    val urgentBg: ColorProvider,
    val urgentInk: ColorProvider,
    val successBg: ColorProvider,
    val successInk: ColorProvider,
    val progressTrack: ColorProvider,
    val progressFill: ColorProvider
)

private fun themedColor(mode: AppThemeMode, day: Color, night: Color): ColorProvider =
    when (mode) {
        AppThemeMode.LIGHT -> ColorProvider(day = day, night = day)
        AppThemeMode.DARK -> ColorProvider(day = night, night = night)
        AppThemeMode.SYSTEM -> ColorProvider(day = day, night = night)
    }

private fun buildWidgetPalette(
    data: TrancheWidgetData
): WidgetPalette {
    val light = LightPulseColors.withAppAccent(data.appAccentArgb, darkTheme = false)
    val dark = DarkPulseColors.withAppAccent(data.appAccentArgb, darkTheme = true)
    val mode = data.themeMode
    val isAllPaidThisMonth = data.thisMonthTotalCents > 0L && data.thisMonthRemainingCents == 0L

    return WidgetPalette(
        canvas = themedColor(mode, light.canvas, dark.canvas),
        cardSurface = themedColor(mode, light.cardSurface, dark.cardSurface),
        accentCard = themedColor(mode, light.yellowSoft, dark.yellowSoft),
        well = themedColor(mode, light.puttyWell, dark.puttyWell),
        primaryInk = themedColor(mode, light.onPrimaryFixed, dark.onPrimaryFixed),
        secondaryInk = themedColor(mode, light.onPrimaryFixedVariant, dark.onPrimaryFixedVariant),
        accentBg = themedColor(mode, light.yellow, dark.yellow),
        accentInk = themedColor(mode, light.onFabContainer, dark.onFabContainer),
        urgentBg = themedColor(mode, light.coralSoft, dark.coralSoft),
        urgentInk = themedColor(mode, Color(0xFF73191F), Color(0xFFFFDAD6)),
        successBg = themedColor(mode, light.sageSoft, dark.sageSoft),
        successInk = themedColor(mode, Color(0xFF174A2C), dark.sage),
        progressTrack = themedColor(mode, light.puttyWell, dark.puttyWell),
        progressFill = if (isAllPaidThisMonth) {
            themedColor(mode, light.sage, dark.sage)
        } else {
            themedColor(mode, light.yellow, dark.yellow)
        }
    )
}

@Composable
private fun TrancheWidgetContent(
    context: Context,
    data: TrancheWidgetData
) {
    val size = LocalSize.current
    val palette = buildWidgetPalette(data)

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .background(palette.canvas)
            .cornerRadius(24.dp)
            .clickable(actionStartActivity<MainActivity>())
            .padding(10.dp)
    ) {
        when {
            size.height >= 190.dp -> LargeWidgetBody(context = context, data = data, palette = palette)
            size.width >= 250.dp -> WideWidgetBody(context = context, data = data, palette = palette)
            else -> CompactWidgetBody(context = context, data = data, palette = palette)
        }
    }
}

@Composable
private fun CompactWidgetBody(
    context: Context,
    data: TrancheWidgetData,
    palette: WidgetPalette
) {
    val next = data.nextDeduction

    Column(modifier = GlanceModifier.fillMaxSize()) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BrandBadge(context = context, palette = palette, sizeDp = 18)
            Spacer(modifier = GlanceModifier.width(5.dp))
            Text(
                text = context.getString(R.string.widget_next_up),
                style = TextStyle(
                    color = palette.secondaryInk,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1,
                modifier = GlanceModifier.defaultWeight()
            )
            if (next != null) {
                DueStatusPill(
                    context = context,
                    daysUntilDue = next.daysUntilDue,
                    palette = palette,
                    compact = true
                )
            }
        }

        Spacer(modifier = GlanceModifier.height(6.dp))

        Column(
            modifier = GlanceModifier
                .fillMaxWidth()
                .defaultWeight()
                .background(palette.cardSurface)
                .cornerRadius(14.dp)
                .let { mod ->
                    if (next != null) {
                        mod.clickable(openDeepLinkAction(context, AppDeepLink.PlanDetail(next.planId)))
                    } else {
                        mod
                    }
                }
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (next != null) {
                Text(
                    text = next.planTitle,
                    style = TextStyle(
                        color = palette.primaryInk,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
                Spacer(modifier = GlanceModifier.height(2.dp))
                Text(
                    text = Formatters.formatMoney(next.amountCents, next.currencyCode),
                    style = TextStyle(
                        color = palette.primaryInk,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    ),
                    maxLines = 1
                )
                val subtitle = formatCardSubtitle(context, next)
                if (subtitle.isNotBlank()) {
                    Spacer(modifier = GlanceModifier.height(2.dp))
                    Row(
                        modifier = GlanceModifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CardColorDot(
                            cardColorArgb = next.cardColorArgb,
                            fallback = palette.accentBg
                        )
                        Spacer(modifier = GlanceModifier.width(5.dp))
                        Text(
                            text = subtitle,
                            style = TextStyle(
                                color = palette.secondaryInk,
                                fontSize = 10.sp
                            ),
                            maxLines = 1
                        )
                    }
                }
            } else {
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SettledCheckBadge(context = context, palette = palette, sizeDp = 18)
                    Spacer(modifier = GlanceModifier.width(6.dp))
                    Text(
                        text = context.getString(R.string.widget_empty_title),
                        style = TextStyle(
                            color = palette.primaryInk,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(modifier = GlanceModifier.height(6.dp))

        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .background(palette.accentCard)
                .cornerRadius(12.dp)
                .padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = data.monthShortLabel,
                style = TextStyle(
                    color = palette.secondaryInk,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
            Spacer(modifier = GlanceModifier.width(6.dp))
            Text(
                text = Formatters.formatMoney(data.thisMonthTotalCents, data.currencyCode),
                style = TextStyle(
                    color = palette.primaryInk,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                ),
                maxLines = 1,
                modifier = GlanceModifier.defaultWeight()
            )
            QuickActionIconButton(
                context = context,
                iconRes = R.drawable.ic_widget_add,
                contentDesc = context.getString(R.string.cd_widget_add_plan),
                buttonBg = palette.accentBg,
                iconTint = palette.accentInk,
                deepLink = AppDeepLink.AddPlan
            )
            Spacer(modifier = GlanceModifier.width(4.dp))
            RefreshIconButton(
                context = context,
                palette = palette,
                buttonBg = palette.cardSurface
            )
        }
    }
}

@Composable
private fun WideWidgetBody(
    context: Context,
    data: TrancheWidgetData,
    palette: WidgetPalette
) {
    val next = data.nextDeduction

    Row(modifier = GlanceModifier.fillMaxSize()) {
        // Left Card: Next Deduction
        Column(
            modifier = GlanceModifier
                .defaultWeight()
                .fillMaxHeight()
                .background(palette.cardSurface)
                .cornerRadius(16.dp)
                .let { mod ->
                    if (next != null) {
                        mod.clickable(openDeepLinkAction(context, AppDeepLink.PlanDetail(next.planId)))
                    } else {
                        mod
                    }
                }
                .padding(11.dp)
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CardColorBar(
                    cardColorArgb = next?.cardColorArgb,
                    fallback = palette.accentBg,
                    heightDp = 13
                )
                Spacer(modifier = GlanceModifier.width(6.dp))
                Text(
                    text = context.getString(R.string.widget_next_deduction),
                    style = TextStyle(
                        color = palette.secondaryInk,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1,
                    modifier = GlanceModifier.defaultWeight()
                )
                if (next != null) {
                    DueStatusPill(
                        context = context,
                        daysUntilDue = next.daysUntilDue,
                        palette = palette
                    )
                }
            }

            Spacer(modifier = GlanceModifier.height(6.dp))

            if (next != null) {
                Text(
                    text = next.planTitle,
                    style = TextStyle(
                        color = palette.primaryInk,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
                Spacer(modifier = GlanceModifier.height(2.dp))
                Text(
                    text = Formatters.formatMoney(next.amountCents, next.currencyCode),
                    style = TextStyle(
                        color = palette.primaryInk,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    ),
                    maxLines = 1
                )

                Spacer(modifier = GlanceModifier.defaultWeight())

                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = formatCardSubtitle(context, next),
                        style = TextStyle(
                            color = palette.secondaryInk,
                            fontSize = 10.sp
                        ),
                        maxLines = 1,
                        modifier = GlanceModifier.defaultWeight()
                    )
                    Spacer(modifier = GlanceModifier.width(4.dp))
                    Text(
                        text = formatInstDateMeta(context, next),
                        style = TextStyle(
                            color = palette.secondaryInk,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        ),
                        maxLines = 1
                    )
                }
            } else {
                Spacer(modifier = GlanceModifier.defaultWeight())
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SettledCheckBadge(context = context, palette = palette, sizeDp = 22)
                    Spacer(modifier = GlanceModifier.width(8.dp))
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        Text(
                            text = context.getString(R.string.widget_empty_title),
                            style = TextStyle(
                                color = palette.primaryInk,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1
                        )
                        Text(
                            text = context.getString(R.string.widget_empty_subtitle),
                            style = TextStyle(
                                color = palette.secondaryInk,
                                fontSize = 10.sp
                            ),
                            maxLines = 1
                        )
                    }
                }
                Spacer(modifier = GlanceModifier.defaultWeight())
            }
        }

        Spacer(modifier = GlanceModifier.width(8.dp))

        // Right Card: Month Total
        Column(
            modifier = GlanceModifier
                .defaultWeight()
                .fillMaxHeight()
                .background(palette.accentCard)
                .cornerRadius(16.dp)
                .padding(11.dp)
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BrandBadge(context = context, palette = palette, sizeDp = 18)
                Spacer(modifier = GlanceModifier.width(6.dp))
                Text(
                    text = context.getString(R.string.widget_month_total_short, data.monthShortLabel),
                    style = TextStyle(
                        color = palette.secondaryInk,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1,
                    modifier = GlanceModifier.defaultWeight()
                )
                QuickActionIconButton(
                    context = context,
                    iconRes = R.drawable.ic_widget_add,
                    contentDesc = context.getString(R.string.cd_widget_add_plan),
                    buttonBg = palette.accentBg,
                    iconTint = palette.accentInk,
                    deepLink = AppDeepLink.AddPlan
                )
                Spacer(modifier = GlanceModifier.width(4.dp))
                RefreshIconButton(
                    context = context,
                    palette = palette,
                    buttonBg = palette.cardSurface
                )
            }

            Spacer(modifier = GlanceModifier.height(6.dp))

            Text(
                text = Formatters.formatMoney(data.thisMonthTotalCents, data.currencyCode),
                style = TextStyle(
                    color = palette.primaryInk,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                ),
                maxLines = 1
            )

            Spacer(modifier = GlanceModifier.height(6.dp))

            LinearProgressIndicator(
                progress = data.thisMonthPaidFraction,
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .cornerRadius(999.dp),
                color = palette.progressFill,
                backgroundColor = palette.progressTrack
            )

            Spacer(modifier = GlanceModifier.defaultWeight())

            MonthFooterStats(context = context, data = data, palette = palette)
        }
    }
}

@Composable
private fun LargeWidgetBody(
    context: Context,
    data: TrancheWidgetData,
    palette: WidgetPalette
) {
    val isAllSettledThisMonth = data.thisMonthTotalCents > 0L && data.thisMonthRemainingCents == 0L

    Column(modifier = GlanceModifier.fillMaxSize()) {
        // Header row
        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BrandBadge(context = context, palette = palette, sizeDp = 22)
            Spacer(modifier = GlanceModifier.width(7.dp))
            Text(
                text = context.getString(R.string.app_name),
                style = TextStyle(
                    color = palette.primaryInk,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1,
                modifier = GlanceModifier.defaultWeight()
            )
            Text(
                text = data.monthFullLabel,
                style = TextStyle(
                    color = palette.secondaryInk,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                ),
                maxLines = 1
            )
            Spacer(modifier = GlanceModifier.width(6.dp))
            QuickActionIconButton(
                context = context,
                iconRes = R.drawable.ic_widget_simulator,
                contentDesc = context.getString(R.string.cd_widget_simulator),
                buttonBg = palette.cardSurface,
                iconTint = palette.secondaryInk,
                deepLink = AppDeepLink.Simulator
            )
            Spacer(modifier = GlanceModifier.width(4.dp))
            QuickActionIconButton(
                context = context,
                iconRes = R.drawable.ic_widget_add,
                contentDesc = context.getString(R.string.cd_widget_add_plan),
                buttonBg = palette.accentBg,
                iconTint = palette.accentInk,
                deepLink = AppDeepLink.AddPlan
            )
            Spacer(modifier = GlanceModifier.width(4.dp))
            RefreshIconButton(
                context = context,
                palette = palette,
                buttonBg = palette.cardSurface
            )
        }

        Spacer(modifier = GlanceModifier.height(8.dp))

        // Hero Month Summary Card
        Column(
            modifier = GlanceModifier
                .fillMaxWidth()
                .background(palette.accentCard)
                .cornerRadius(16.dp)
                .padding(12.dp)
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = context.getString(R.string.widget_this_month),
                    style = TextStyle(
                        color = palette.secondaryInk,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1,
                    modifier = GlanceModifier.defaultWeight()
                )
                val pillText = if (isAllSettledThisMonth) {
                    context.getString(R.string.widget_all_settled)
                } else {
                    formatPlansDueLabel(context, data.thisMonthPlanCount)
                }
                Box(
                    modifier = GlanceModifier
                        .background(if (isAllSettledThisMonth) palette.successBg else palette.cardSurface)
                        .cornerRadius(999.dp)
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = pillText,
                        style = TextStyle(
                            color = if (isAllSettledThisMonth) palette.successInk else palette.primaryInk,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = GlanceModifier.height(4.dp))

            Text(
                text = Formatters.formatMoney(data.thisMonthTotalCents, data.currencyCode),
                style = TextStyle(
                    color = palette.primaryInk,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                ),
                maxLines = 1
            )

            Spacer(modifier = GlanceModifier.height(7.dp))

            LinearProgressIndicator(
                progress = data.thisMonthPaidFraction,
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .cornerRadius(999.dp),
                color = palette.progressFill,
                backgroundColor = palette.progressTrack
            )

            Spacer(modifier = GlanceModifier.height(6.dp))

            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = context.getString(R.string.widget_active_plans_count, data.activePlanCount),
                    style = TextStyle(
                        color = palette.secondaryInk,
                        fontSize = 11.sp
                    ),
                    maxLines = 1,
                    modifier = GlanceModifier.defaultWeight()
                )
                Text(
                    text = if (isAllSettledThisMonth) {
                        context.getString(R.string.widget_all_settled)
                    } else {
                        context.getString(
                            R.string.widget_remaining_short,
                            Formatters.formatMoney(data.thisMonthRemainingCents, data.currencyCode)
                        )
                    },
                    style = TextStyle(
                        color = palette.primaryInk,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    ),
                    maxLines = 1
                )
            }
        }

        Spacer(modifier = GlanceModifier.height(8.dp))

        // Upcoming Deductions List Card
        Column(
            modifier = GlanceModifier
                .fillMaxWidth()
                .defaultWeight()
                .background(palette.cardSurface)
                .cornerRadius(16.dp)
                .padding(12.dp)
        ) {
            Text(
                text = context.getString(R.string.widget_upcoming_deductions),
                style = TextStyle(
                    color = palette.secondaryInk,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )

            Spacer(modifier = GlanceModifier.height(8.dp))

            if (data.upcomingDeductions.isNotEmpty()) {
                data.upcomingDeductions.forEachIndexed { index, item ->
                    if (index > 0) {
                        Spacer(modifier = GlanceModifier.height(7.dp))
                    }
                    UpcomingDeductionRow(
                        context = context,
                        item = item,
                        palette = palette
                    )
                }
            } else {
                Spacer(modifier = GlanceModifier.defaultWeight())
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SettledCheckBadge(context = context, palette = palette, sizeDp = 24)
                    Spacer(modifier = GlanceModifier.width(10.dp))
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        Text(
                            text = context.getString(R.string.widget_empty_title),
                            style = TextStyle(
                                color = palette.primaryInk,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1
                        )
                        Text(
                            text = context.getString(R.string.widget_empty_subtitle),
                            style = TextStyle(
                                color = palette.secondaryInk,
                                fontSize = 11.sp
                            ),
                            maxLines = 1
                        )
                    }
                }
                Spacer(modifier = GlanceModifier.defaultWeight())
            }
        }
    }
}

@Composable
private fun UpcomingDeductionRow(
    context: Context,
    item: NextDeductionSnapshot,
    palette: WidgetPalette
) {
    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .cornerRadius(8.dp)
            .clickable(openDeepLinkAction(context, AppDeepLink.PlanDetail(item.planId))),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CardColorBar(
            cardColorArgb = item.cardColorArgb,
            fallback = palette.accentBg,
            heightDp = 26
        )
        Spacer(modifier = GlanceModifier.width(8.dp))
        Column(modifier = GlanceModifier.defaultWeight()) {
            Text(
                text = item.planTitle,
                style = TextStyle(
                    color = palette.primaryInk,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
            val cardPart = formatCardSubtitle(context, item)
            val metaPart = formatInstDateMeta(context, item)
            val detailLine = if (cardPart.isNotBlank()) "$cardPart · $metaPart" else metaPart
            Text(
                text = detailLine,
                style = TextStyle(
                    color = palette.secondaryInk,
                    fontSize = 10.sp
                ),
                maxLines = 1
            )
        }
        Spacer(modifier = GlanceModifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = Formatters.formatMoney(item.amountCents, item.currencyCode),
                style = TextStyle(
                    color = palette.primaryInk,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    textAlign = TextAlign.End
                ),
                maxLines = 1
            )
            Spacer(modifier = GlanceModifier.height(2.dp))
            DueStatusPill(
                context = context,
                daysUntilDue = item.daysUntilDue,
                palette = palette,
                compact = true
            )
        }
    }
}

@Composable
private fun MonthFooterStats(
    context: Context,
    data: TrancheWidgetData,
    palette: WidgetPalette
) {
    val isAllSettled = data.thisMonthTotalCents > 0L && data.thisMonthRemainingCents == 0L
    Text(
        text = formatPlansDueLabel(context, data.thisMonthPlanCount),
        style = TextStyle(
            color = palette.secondaryInk,
            fontSize = 10.sp
        ),
        maxLines = 1
    )
    Text(
        text = if (isAllSettled) {
            context.getString(R.string.widget_all_settled)
        } else {
            context.getString(
                R.string.widget_remaining_short,
                Formatters.formatMoney(data.thisMonthRemainingCents, data.currencyCode)
            )
        },
        style = TextStyle(
            color = if (isAllSettled) palette.successInk else palette.primaryInk,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        ),
        maxLines = 1
    )
}

@Composable
private fun DueStatusPill(
    context: Context,
    daysUntilDue: Long,
    palette: WidgetPalette,
    compact: Boolean = false
) {
    val isUrgent = daysUntilDue <= 0L
    val label = if (compact) {
        when {
            daysUntilDue < 0L -> context.getString(R.string.widget_due_overdue_compact, -daysUntilDue)
            daysUntilDue == 0L -> context.getString(R.string.widget_due_today_compact)
            else -> context.getString(R.string.widget_due_in_days_compact, daysUntilDue)
        }
    } else {
        when {
            daysUntilDue < 0L -> context.getString(R.string.widget_due_overdue_short, -daysUntilDue)
            daysUntilDue == 0L -> context.getString(R.string.widget_due_today_short)
            daysUntilDue == 1L -> context.getString(R.string.widget_due_tomorrow_short)
            else -> context.getString(R.string.widget_due_in_days_short, daysUntilDue)
        }
    }

    Box(
        modifier = GlanceModifier
            .background(if (isUrgent) palette.urgentBg else palette.accentBg)
            .cornerRadius(999.dp)
            .padding(horizontal = 7.dp, vertical = 2.dp)
    ) {
        Text(
            text = label,
            style = TextStyle(
                color = if (isUrgent) palette.urgentInk else palette.accentInk,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold
            ),
            maxLines = 1
        )
    }
}

@Composable
private fun BrandBadge(
    context: Context,
    palette: WidgetPalette,
    sizeDp: Int
) {
    Box(
        modifier = GlanceModifier
            .size(sizeDp.dp)
            .background(palette.accentBg)
            .cornerRadius(6.dp),
        contentAlignment = Alignment.Center
    ) {
        Image(
            provider = ImageProvider(R.drawable.ic_stat_tranche),
            contentDescription = context.getString(R.string.app_name),
            colorFilter = ColorFilter.tint(palette.accentInk),
            modifier = GlanceModifier.size((sizeDp - 6).coerceAtLeast(10).dp)
        )
    }
}

@Composable
private fun SettledCheckBadge(
    context: Context,
    palette: WidgetPalette,
    sizeDp: Int
) {
    Box(
        modifier = GlanceModifier
            .size(sizeDp.dp)
            .background(palette.successBg)
            .cornerRadius(999.dp),
        contentAlignment = Alignment.Center
    ) {
        Image(
            provider = ImageProvider(R.drawable.ic_widget_check),
            contentDescription = context.getString(R.string.widget_empty_title),
            colorFilter = ColorFilter.tint(palette.successInk),
            modifier = GlanceModifier.size((sizeDp - 6).coerceAtLeast(12).dp)
        )
    }
}

private fun openDeepLinkAction(context: Context, deepLink: AppDeepLink) =
    actionStartIntent(AppDeepLink.toLaunchIntent(context, deepLink))

@Composable
private fun QuickActionIconButton(
    context: Context,
    iconRes: Int,
    contentDesc: String,
    buttonBg: ColorProvider,
    iconTint: ColorProvider,
    deepLink: AppDeepLink
) {
    Box(
        modifier = GlanceModifier
            .size(22.dp)
            .background(buttonBg)
            .cornerRadius(999.dp)
            .clickable(openDeepLinkAction(context, deepLink))
            .semantics { contentDescription = contentDesc },
        contentAlignment = Alignment.Center
    ) {
        Image(
            provider = ImageProvider(iconRes),
            contentDescription = contentDesc,
            colorFilter = ColorFilter.tint(iconTint),
            modifier = GlanceModifier.size(13.dp)
        )
    }
}

@Composable
private fun RefreshIconButton(
    context: Context,
    palette: WidgetPalette,
    buttonBg: ColorProvider
) {
    val refreshCd = context.getString(R.string.cd_widget_refresh)
    Box(
        modifier = GlanceModifier
            .size(22.dp)
            .background(buttonBg)
            .cornerRadius(999.dp)
            .clickable(actionRunCallback<RefreshWidgetAction>())
            .semantics { contentDescription = refreshCd },
        contentAlignment = Alignment.Center
    ) {
        Image(
            provider = ImageProvider(R.drawable.ic_widget_refresh),
            contentDescription = refreshCd,
            colorFilter = ColorFilter.tint(palette.secondaryInk),
            modifier = GlanceModifier.size(13.dp)
        )
    }
}

@Composable
private fun CardColorDot(
    cardColorArgb: Int?,
    fallback: ColorProvider
) {
    val dotBg = cardColorArgb?.let { argb ->
        val c = Color(argb)
        ColorProvider(day = c, night = c)
    } ?: fallback
    Box(
        modifier = GlanceModifier
            .size(7.dp)
            .background(dotBg)
            .cornerRadius(999.dp)
    ) {}
}

@Composable
private fun CardColorBar(
    cardColorArgb: Int?,
    fallback: ColorProvider,
    heightDp: Int
) {
    val barBg = cardColorArgb?.let { argb ->
        val c = Color(argb)
        ColorProvider(day = c, night = c)
    } ?: fallback
    Box(
        modifier = GlanceModifier
            .width(4.dp)
            .height(heightDp.dp)
            .background(barBg)
            .cornerRadius(999.dp)
    ) {}
}

private fun formatCardSubtitle(context: Context, item: NextDeductionSnapshot): String =
    when {
        item.cardNickname.isNotBlank() && item.cardLast4.isNotBlank() ->
            context.getString(R.string.widget_card_short, item.cardNickname, item.cardLast4)
        item.cardLast4.isNotBlank() -> "••${item.cardLast4}"
        else -> item.cardNickname
    }

private fun formatInstDateMeta(context: Context, item: NextDeductionSnapshot): String =
    "${
        context.getString(
            R.string.widget_inst_progress,
            item.installmentNumber,
            item.totalInstallments
        )
    } · ${Formatters.formatShortDate(item.dueDate)}"

private fun formatPlansDueLabel(context: Context, count: Int): String =
    if (count == 1) {
        context.getString(R.string.widget_plans_due_one)
    } else {
        context.getString(R.string.widget_plans_due_many, count)
    }
