package com.r2ops.tranche.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.r2ops.tranche.domain.model.MonthlyProjectionPoint
import com.r2ops.tranche.domain.util.Formatters
import com.r2ops.tranche.ui.theme.PulseTheme
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun SegmentedCardBreakdownBar(
    segments: List<Pair<Color, Float>>,
    modifier: Modifier = Modifier
) {
    val pulseColors = PulseTheme.colors
    val activeSegments = segments.filter { it.second > 0f }
    val totalWeight = activeSegments.sumOf { it.second.toDouble() }.toFloat().coerceAtLeast(0.01f)
    val outerShape = RoundedCornerShape(12.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(18.dp)
            .clip(outerShape)
            .background(pulseColors.canvas)
            .border(1.5.dp, pulseColors.outlineInk, outerShape)
            .padding(2.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        activeSegments.forEachIndexed { index, (color, weight) ->
            val animatedWeight by animateFloatAsState(
                targetValue = (weight / totalWeight).coerceAtLeast(0.03f),
                animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
                label = "seg_weight_$index"
            )
            val segShape = RoundedCornerShape(7.dp)
            Box(
                modifier = Modifier
                    .weight(animatedWeight)
                    .fillMaxHeight()
                    .clip(segShape)
                    .background(color)
                    .border(1.dp, pulseColors.outlineInk, segShape)
            )
        }
    }
}

@Composable
fun CommitmentProjectionChart(
    points: List<MonthlyProjectionPoint>,
    cardColorOrder: List<Pair<Long, Color>>,
    selectedIndex: Int?,
    onSelectMonth: (Int) -> Unit,
    currencyCode: String,
    modifier: Modifier = Modifier
) {
    if (points.isEmpty()) return

    val pulseColors = PulseTheme.colors
    val platformLocale = LocalConfiguration.current.locales.get(0) ?: Locale.US
    val maxTotal = points.maxOfOrNull { it.totalCents }?.coerceAtLeast(100L) ?: 100L
    val outlineInk = pulseColors.outlineInk
    val growth = remember(points.size) { Animatable(0f) }

    LaunchedEffect(points) {
        growth.snapTo(0f)
        growth.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 750, easing = FastOutSlowInEasing)
        )
    }

    Column(modifier = modifier.fillMaxWidth()) {
        val highlighted = selectedIndex?.let { points.getOrNull(it) }
        if (highlighted != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = Formatters.formatMonthYear(highlighted.month),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = Formatters.formatMoney(highlighted.totalCents, currencyCode),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
                .pointerInput(points.size) {
                    detectTapGestures { tapOffset ->
                        val colWidth = size.width.toFloat() / points.size.toFloat()
                        val idx = (tapOffset.x / colWidth).toInt().coerceIn(0, points.lastIndex)
                        onSelectMonth(idx)
                    }
                }
        ) {
            val w = size.width
            val h = size.height
            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)

            listOf(0.15f, 0.50f, 0.85f).forEach { yRatio ->
                val y = h * yRatio
                drawLine(
                    color = outlineInk.copy(alpha = 0.35f),
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1.5f,
                    pathEffect = dashEffect
                )
            }

            val slotWidth = w / points.size.toFloat()
            val barWidth = (slotWidth * 0.58f).coerceAtMost(38f)
            val usableHeight = h * 0.88f * growth.value

            points.forEachIndexed { idx, point ->
                val left = idx * slotWidth + (slotWidth - barWidth) / 2f
                val alpha = if (selectedIndex == null || selectedIndex == idx) 1f else 0.45f
                var currentBottom = h

                cardColorOrder.forEach { (cardId, color) ->
                    val amount = point.byCardCents[cardId] ?: 0L
                    if (amount > 0L) {
                        val segHeight = ((amount.toFloat() / maxTotal.toFloat()) * usableHeight)
                            .coerceAtLeast(4f)
                        val top = (currentBottom - segHeight).coerceAtLeast(0f)
                        val rectHeight = (currentBottom - top - 3f).coerceAtLeast(3f)
                        drawRoundRect(
                            color = color.copy(alpha = alpha),
                            topLeft = Offset(left, top),
                            size = Size(barWidth, rectHeight),
                            cornerRadius = CornerRadius(6f, 6f)
                        )
                        drawRoundRect(
                            color = outlineInk.copy(alpha = alpha),
                            topLeft = Offset(left, top),
                            size = Size(barWidth, rectHeight),
                            cornerRadius = CornerRadius(6f, 6f),
                            style = Stroke(width = 1.8f)
                        )
                        currentBottom = top
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val labelIndices = listOf(0, 2, 4, 6, 8, 10, points.lastIndex).distinct()
            labelIndices.forEach { idx ->
                val point = points.getOrNull(idx)
                if (point != null) {
                    val label = if (idx == points.lastIndex) {
                        "${point.month.month.getDisplayName(TextStyle.SHORT, platformLocale)} '${point.month.year % 100}"
                    } else {
                        point.month.month.getDisplayName(TextStyle.SHORT, platformLocale)
                    }
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selectedIndex == idx) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        fontWeight = if (selectedIndex == idx) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }
    }
}
