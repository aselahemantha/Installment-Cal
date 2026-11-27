package com.nebulatech.installmentpulse.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun PulseLogo(
    modifier: Modifier = Modifier,
    size: Dp = 32.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val corner = w * 0.24f

        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF4F378A), Color(0xFF7D5260))
            ),
            topLeft = Offset(0f, h * 0.08f),
            size = Size(w, h * 0.84f),
            cornerRadius = CornerRadius(corner, corner)
        )

        // Subtle card chip accent
        drawRoundRect(
            color = Color(0xFFE9DDFF).copy(alpha = 0.25f),
            topLeft = Offset(w * 0.14f, h * 0.24f),
            size = Size(w * 0.22f, h * 0.14f),
            cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
        )

        // Pulse waveform
        val path = Path().apply {
            moveTo(w * 0.12f, h * 0.58f)
            lineTo(w * 0.30f, h * 0.58f)
            lineTo(w * 0.42f, h * 0.34f)
            lineTo(w * 0.55f, h * 0.72f)
            lineTo(w * 0.68f, h * 0.45f)
            lineTo(w * 0.76f, h * 0.58f)
            lineTo(w * 0.88f, h * 0.58f)
        }
        drawPath(
            path = path,
            color = Color(0xFFFFFFFF),
            style = Stroke(
                width = w * 0.09f,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}
