package com.r2ops.tranche.domain.export

import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.r2ops.tranche.domain.calculator.AmortizationCalculator
import com.r2ops.tranche.domain.calculator.MultiCurrencyAggregator
import com.r2ops.tranche.domain.model.CreditCard
import com.r2ops.tranche.domain.model.PlanStatus
import com.r2ops.tranche.domain.model.PlanWithDetails
import com.r2ops.tranche.domain.util.Formatters
import java.io.OutputStream
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale

/**
 * Generates a clean multi-currency A4 PDF monthly summary & 6-month projection report
 * using Android's native [PdfDocument] API (zero external dependencies).
 */
object PdfSummaryExporter {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 36f
    private const val CONTENT_WIDTH = PAGE_WIDTH - MARGIN * 2

    fun writeMonthlySummaryPdf(
        outputStream: OutputStream,
        cards: List<CreditCard>,
        plansWithDetails: List<PlanWithDetails>,
        defaultCurrency: String,
        generatedDate: LocalDate = LocalDate.now()
    ) {
        val document = PdfDocument()
        val activeCards = cards.filter { !it.archived }
        val activePlans = plansWithDetails.filter { it.plan.status == PlanStatus.ACTIVE }

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1A1614")
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#5C534B")
            textSize = 10f
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1A1614")
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1A1614")
            textSize = 9.5f
        }
        val bodyBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1A1614")
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#6E655E")
            textSize = 8.5f
        }
        val cardBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFF8E7")
            style = Paint.Style.FILL
        }
        val headerBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F2C84B")
            style = Paint.Style.FILL
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2D2926")
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#3B82F6")
            style = Paint.Style.FILL
        }
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#EDE7DC")
            style = Paint.Style.FILL
        }

        var pageNumber = 1
        var page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        var canvas = page.canvas
        var y = MARGIN

        // Top Brand Header Banner
        val bannerRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 60f)
        canvas.drawRoundRect(bannerRect, 10f, 10f, headerBgPaint)
        canvas.drawRoundRect(bannerRect, 10f, 10f, borderPaint)
        canvas.drawText("Tranche — Installment Summary Report", MARGIN + 16f, y + 28f, titlePaint)
        canvas.drawText(
            "Generated ${Formatters.formatFullDate(generatedDate)} · ${activeCards.size} active card(s) · ${activePlans.size} active plan(s)",
            MARGIN + 16f,
            y + 46f,
            subtitlePaint
        )
        y += 80f

        // Per-Currency Totals Summary
        val monthlyByCurrency = MultiCurrencyAggregator.groupByCurrency(
            entries = activePlans.map { it.card?.currency to it.plan.monthlyEquivalentCents },
            defaultCurrency = defaultCurrency
        )
        val remainingByCurrency = MultiCurrencyAggregator.groupByCurrency(
            entries = activePlans.map { it.card?.currency to it.remainingAmountCents },
            defaultCurrency = defaultCurrency
        ).associate { it.currencyCode to it.amountCents }

        canvas.drawText("COMMITMENT SUMMARY BY CURRENCY", MARGIN, y, sectionPaint)
        y += 10f
        if (monthlyByCurrency.isEmpty()) {
            canvas.drawText("No active installment commitments.", MARGIN, y + 14f, bodyPaint)
            y += 28f
        } else {
            monthlyByCurrency.forEach { entry ->
                val rem = remainingByCurrency[entry.currencyCode] ?: 0L
                val box = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 34f)
                canvas.drawRoundRect(box, 8f, 8f, cardBgPaint)
                canvas.drawRoundRect(box, 8f, 8f, borderPaint)
                canvas.drawText(
                    "${entry.currencyCode} Monthly Commitment: ${Formatters.formatMoney(entry.amountCents, entry.currencyCode)}",
                    MARGIN + 12f,
                    y + 21f,
                    bodyBoldPaint
                )
                val remText = "Remaining: ${Formatters.formatMoney(rem, entry.currencyCode)}"
                val remWidth = bodyPaint.measureText(remText)
                canvas.drawText(remText, PAGE_WIDTH - MARGIN - 12f - remWidth, y + 21f, bodyPaint)
                y += 42f
            }
        }
        y += 10f

        // 6-Month Projection Bars for Primary Currency
        val primaryCurrency = MultiCurrencyAggregator.primaryAmount(monthlyByCurrency, defaultCurrency).currencyCode
        val primaryCards = activeCards.filter {
            MultiCurrencyAggregator.normalizeCurrency(it.currency, defaultCurrency) == primaryCurrency
        }
        val projection = AmortizationCalculator.buildMonthlyProjection(
            plans = activePlans.map { it.plan },
            installments = activePlans.flatMap { it.installments },
            cards = primaryCards,
            startMonth = YearMonth.from(generatedDate),
            months = 6
        )
        val maxProj = projection.maxOfOrNull { it.totalCents }?.coerceAtLeast(1L) ?: 1L

        canvas.drawText("6-MONTH PROJECTION ($primaryCurrency)", MARGIN, y, sectionPaint)
        y += 14f
        val barAreaLeft = MARGIN + 78f
        val barAreaMaxWidth = CONTENT_WIDTH - 165f
        projection.forEach { point ->
            canvas.drawText(Formatters.formatShortMonthYear(point.month), MARGIN, y + 10f, bodyPaint)
            val track = RectF(barAreaLeft, y + 1f, barAreaLeft + barAreaMaxWidth, y + 12f)
            canvas.drawRoundRect(track, 4f, 4f, trackPaint)
            val frac = (point.totalCents.toFloat() / maxProj.toFloat()).coerceIn(0f, 1f)
            if (frac > 0.005f) {
                val fill = RectF(barAreaLeft, y + 1f, barAreaLeft + barAreaMaxWidth * frac, y + 12f)
                canvas.drawRoundRect(fill, 4f, 4f, barPaint)
            }
            val amtLabel = Formatters.formatMoney(point.totalCents, primaryCurrency, showCents = false)
            canvas.drawText(amtLabel, barAreaLeft + barAreaMaxWidth + 10f, y + 10f, bodyBoldPaint)
            y += 20f
        }
        y += 16f

        // Active Plans Table Header Helper
        fun drawTableHeader() {
            val headerBox = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 22f)
            canvas.drawRect(headerBox, trackPaint)
            canvas.drawRect(headerBox, borderPaint)
            canvas.drawText("Plan", MARGIN + 6f, y + 14f, bodyBoldPaint)
            canvas.drawText("Card", MARGIN + 152f, y + 14f, bodyBoldPaint)
            canvas.drawText("Paid", MARGIN + 242f, y + 14f, bodyBoldPaint)
            canvas.drawText("Next Due", MARGIN + 286f, y + 14f, bodyBoldPaint)
            canvas.drawText("Installment", MARGIN + 356f, y + 14f, bodyBoldPaint)
            canvas.drawText("Remaining", MARGIN + 428f, y + 14f, bodyBoldPaint)
            canvas.drawText("APR", MARGIN + 492f, y + 14f, bodyBoldPaint)
            y += 24f
        }

        canvas.drawText("ACTIVE PLANS SCHEDULE", MARGIN, y, sectionPaint)
        y += 10f
        drawTableHeader()

        activePlans.forEach { pwd ->
            if (y > PAGE_HEIGHT - MARGIN - 40f) {
                document.finishPage(page)
                pageNumber++
                page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                canvas = page.canvas
                y = MARGIN
                canvas.drawText("ACTIVE PLANS SCHEDULE (cont.)", MARGIN, y, sectionPaint)
                y += 10f
                drawTableHeader()
            }

            val plan = pwd.plan
            val cur = pwd.card?.currency?.ifBlank { null } ?: defaultCurrency
            val nextDateText = pwd.nextUpcomingInstallment?.let { Formatters.formatShortDate(it.dueDate) } ?: "—"
            val effApr = AmortizationCalculator.calculateEffectiveAnnualRate(
                principalCents = plan.principal,
                monthlyAmountCents = plan.monthlyAmount,
                tenureMonths = plan.tenureMonths,
                processingFeeCents = plan.processingFee,
                includeFeeInInstallments = plan.includeFeeInInstallments,
                frequency = plan.frequency
            )
            val cardShort = pwd.card?.let { "${it.nickname.take(10)} ••${it.last4}" } ?: "—"

            canvas.drawText(plan.title.take(24), MARGIN + 6f, y + 13f, bodyPaint)
            canvas.drawText(cardShort, MARGIN + 152f, y + 13f, mutedPaint)
            canvas.drawText("${pwd.paidCount}/${pwd.totalCount}", MARGIN + 242f, y + 13f, bodyPaint)
            canvas.drawText(nextDateText, MARGIN + 286f, y + 13f, bodyPaint)
            canvas.drawText(Formatters.formatMoney(plan.monthlyAmount, cur, showCents = false), MARGIN + 356f, y + 13f, bodyPaint)
            canvas.drawText(Formatters.formatMoney(pwd.remainingAmountCents, cur, showCents = false), MARGIN + 428f, y + 13f, bodyPaint)
            canvas.drawText(String.format(Locale.US, "%.1f%%", effApr), MARGIN + 492f, y + 13f, mutedPaint)
            y += 19f
            canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, trackPaint)
        }

        // Footer
        val footerY = PAGE_HEIGHT - 18f
        canvas.drawText("Generated locally on-device by Tranche · Page $pageNumber", MARGIN, footerY, mutedPaint)

        document.finishPage(page)
        try {
            document.writeTo(outputStream)
        } finally {
            document.close()
        }
    }
}
