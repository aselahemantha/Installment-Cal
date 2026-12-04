package com.r2ops.tranche.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import com.r2ops.tranche.R
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.r2ops.tranche.ui.theme.PulseTheme
import com.r2ops.tranche.ui.theme.monoTabular
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

private fun argbToHsvComponents(argb: Int): Triple<Float, Float, Float> {
    val r = ((argb ushr 16) and 0xFF) / 255f
    val g = ((argb ushr 8) and 0xFF) / 255f
    val b = (argb and 0xFF) / 255f
    val cMax = max(r, max(g, b))
    val cMin = min(r, min(g, b))
    val delta = cMax - cMin

    val hue = when {
        delta == 0f -> 0f
        cMax == r -> 60f * (((g - b) / delta) % 6f)
        cMax == g -> 60f * (((b - r) / delta) + 2f)
        else -> 60f * (((r - g) / delta) + 4f)
    }.let { if (it < 0f) it + 360f else it }

    val sat = if (cMax == 0f) 0f else delta / cMax
    return Triple(hue, sat, cMax)
}

@Composable
fun TactileColorPickerDialog(
    title: String,
    initialColorArgb: Int,
    quickPresets: List<Int>,
    onDismiss: () -> Unit,
    onSelectColor: (Int) -> Unit,
    onResetDefault: (() -> Unit)? = null
) {
    val pulseColors = PulseTheme.colors
    val initialHsv = remember(initialColorArgb) { argbToHsvComponents(initialColorArgb) }
    var hue by remember(initialColorArgb) { mutableFloatStateOf(initialHsv.first) }
    var saturation by remember(initialColorArgb) { mutableFloatStateOf(initialHsv.second) }
    var brightness by remember(initialColorArgb) { mutableFloatStateOf(initialHsv.third) }
    var hexInput by remember(initialColorArgb) {
        mutableStateOf(String.format(Locale.US, "%06X", initialColorArgb and 0xFFFFFF))
    }

    val currentColor = Color.hsv(
        hue = hue.coerceIn(0f, 360f),
        saturation = saturation.coerceIn(0f, 1f),
        value = brightness.coerceIn(0f, 1f)
    )
    val currentArgb = currentColor.toArgb()
    val previewInk = if (currentColor.luminance() > 0.36f) {
        Color(0xFF1A1614)
    } else {
        Color(0xFFFFFEFA)
    }

    fun applyHsv(newH: Float, newS: Float, newV: Float) {
        hue = newH.coerceIn(0f, 360f)
        saturation = newS.coerceIn(0f, 1f)
        brightness = newV.coerceIn(0f, 1f)
        val argb = Color.hsv(hue, saturation, brightness).toArgb()
        hexInput = String.format(Locale.US, "%06X", argb and 0xFFFFFF)
    }

    Dialog(onDismissRequest = onDismiss) {
        TactileCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = pulseColors.cardSurface,
            borderWidth = 2.dp,
            shadowOffset = 4.dp,
            cornerRadius = 22.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (onResetDefault != null) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = pulseColors.puttyWell,
                            border = BorderStroke(1.2.dp, pulseColors.outlineInk),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable {
                                    onResetDefault()
                                    onDismiss()
                                }
                        ) {
                            Text(
                                text = stringResource(R.string.action_reset),
                                style = MaterialTheme.typography.labelSmall.monoTabular(),
                                fontWeight = FontWeight.Bold,
                                color = pulseColors.borderInk,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                // Live Preview Banner
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = currentColor,
                    border = BorderStroke(1.5.dp, pulseColors.outlineInk),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.color_picker_preview),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = previewInk
                        )
                        Text(
                            text = "#${String.format(Locale.US, "%06X", currentArgb and 0xFFFFFF)}",
                            style = MaterialTheme.typography.labelLarge.monoTabular(),
                            fontWeight = FontWeight.Bold,
                            color = previewInk
                        )
                    }
                }

                // Saturation x Brightness 2D Gradient Pad
                val svShape = RoundedCornerShape(14.dp)
                val pureHueColor = Color.hsv(hue.coerceIn(0f, 360f), 1f, 1f)
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(166.dp)
                        .clip(svShape)
                        .border(1.5.dp, pulseColors.outlineInk, svShape)
                        .pointerInput(Unit) {
                            detectTapGestures { offset ->
                                applyHsv(
                                    hue,
                                    (offset.x / size.width.toFloat()),
                                    1f - (offset.y / size.height.toFloat())
                                )
                            }
                        }
                        .pointerInput(Unit) {
                            detectDragGestures { change, _ ->
                                change.consume()
                                applyHsv(
                                    hue,
                                    (change.position.x / size.width.toFloat()),
                                    1f - (change.position.y / size.height.toFloat())
                                )
                            }
                        }
                ) {
                    drawRect(brush = Brush.horizontalGradient(listOf(Color.White, pureHueColor)))
                    drawRect(brush = Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))

                    val selectorCenter = Offset(
                        x = saturation * size.width,
                        y = (1f - brightness) * size.height
                    )
                    drawCircle(
                        color = Color.Black.copy(alpha = 0.65f),
                        radius = 10.dp.toPx(),
                        center = selectorCenter,
                        style = Stroke(width = 3.dp.toPx())
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 8.dp.toPx(),
                        center = selectorCenter,
                        style = Stroke(width = 2.5.dp.toPx())
                    )
                }

                // Rainbow Hue Bar
                val hueShape = RoundedCornerShape(999.dp)
                val hueSpectrum = remember {
                    listOf(
                        Color.hsv(0f, 1f, 1f),
                        Color.hsv(60f, 1f, 1f),
                        Color.hsv(120f, 1f, 1f),
                        Color.hsv(180f, 1f, 1f),
                        Color.hsv(240f, 1f, 1f),
                        Color.hsv(300f, 1f, 1f),
                        Color.hsv(360f, 1f, 1f)
                    )
                }
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(28.dp)
                        .clip(hueShape)
                        .border(1.5.dp, pulseColors.outlineInk, hueShape)
                        .pointerInput(Unit) {
                            detectTapGestures { offset ->
                                applyHsv(
                                    (offset.x / size.width.toFloat()) * 360f,
                                    saturation,
                                    brightness
                                )
                            }
                        }
                        .pointerInput(Unit) {
                            detectDragGestures { change, _ ->
                                change.consume()
                                applyHsv(
                                    (change.position.x / size.width.toFloat()) * 360f,
                                    saturation,
                                    brightness
                                )
                            }
                        }
                ) {
                    drawRect(brush = Brush.horizontalGradient(hueSpectrum))
                    val thumbX = (hue / 360f).coerceIn(0f, 1f) * size.width
                    val thumbCenter = Offset(thumbX, size.height / 2f)
                    drawCircle(
                        color = pureHueColor,
                        radius = 11.dp.toPx(),
                        center = thumbCenter
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 11.dp.toPx(),
                        center = thumbCenter,
                        style = Stroke(width = 2.5.dp.toPx())
                    )
                    drawCircle(
                        color = pulseColors.outlineInk,
                        radius = 12.5.dp.toPx(),
                        center = thumbCenter,
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                }

                // Editable Hex Field
                OutlinedTextField(
                    value = hexInput,
                    onValueChange = { raw ->
                        val cleaned = raw.uppercase(Locale.US)
                            .filter { it in '0'..'9' || it in 'A'..'F' }
                            .take(6)
                        hexInput = cleaned
                        if (cleaned.length == 6) {
                            val parsed = cleaned.toLongOrNull(16)
                            if (parsed != null) {
                                val (h, s, v) = argbToHsvComponents((0xFF000000L or parsed).toInt())
                                hue = h
                                saturation = s
                                brightness = v
                            }
                        }
                    },
                    prefix = {
                        Text(
                            text = "#",
                            style = MaterialTheme.typography.titleSmall.monoTabular(),
                            fontWeight = FontWeight.Bold
                        )
                    },
                    label = { Text(stringResource(R.string.color_picker_hex_label)) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    textStyle = MaterialTheme.typography.titleSmall.monoTabular(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = pulseColors.creamCard,
                        unfocusedContainerColor = pulseColors.creamCard,
                        focusedBorderColor = pulseColors.borderInk,
                        unfocusedBorderColor = pulseColors.outlineInk,
                        focusedLabelColor = pulseColors.borderInk,
                        cursorColor = pulseColors.borderInk
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                // Quick Preset Swatches
                if (quickPresets.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        quickPresets.forEach { presetArgb ->
                            val isMatch = (presetArgb and 0xFFFFFF) == (currentArgb and 0xFFFFFF)
                            val presetColor = Color(presetArgb)
                            val checkTint = if (presetColor.luminance() > 0.36f) {
                                Color(0xFF1A1614)
                            } else {
                                Color.White
                            }
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(presetColor)
                                    .border(
                                        width = if (isMatch) 2.5.dp else 1.2.dp,
                                        color = if (isMatch) pulseColors.borderInk else pulseColors.outlineInk,
                                        shape = CircleShape
                                    )
                                    .clickable {
                                        val (h, s, v) = argbToHsvComponents(presetArgb)
                                        applyHsv(h, s, v)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (isMatch) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = checkTint,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Bottom Action Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TactileButton(
                        onClick = onDismiss,
                        containerColor = pulseColors.cardSurface,
                        contentColor = pulseColors.borderInk,
                        cornerRadius = 10.dp,
                        shadowOffset = 2.dp,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.action_cancel),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    TactileButton(
                        onClick = { onSelectColor(currentArgb) },
                        containerColor = currentColor,
                        contentColor = previewInk,
                        cornerRadius = 10.dp,
                        shadowOffset = 2.dp,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 9.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.action_apply),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
