package com.r2ops.tranche.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r2ops.tranche.ui.theme.PulseTheme

enum class BadgeTone {
    SUCCESS,
    UPCOMING,
    PENDING,
    ERROR,
    PRIMARY_SOFT,
    SECONDARY_SOFT,
    NEUTRAL
}

@Composable
fun StatusPillBadge(
    text: String,
    tone: BadgeTone,
    modifier: Modifier = Modifier,
    showDot: Boolean = false
) {
    val pulseColors = PulseTheme.colors
    val (bg, fg) = when (tone) {
        BadgeTone.SUCCESS -> pulseColors.sage to pulseColors.borderInk
        BadgeTone.UPCOMING -> pulseColors.lavenderSoft to pulseColors.borderInk
        BadgeTone.PENDING -> pulseColors.peachSoft to pulseColors.borderInk
        BadgeTone.ERROR -> pulseColors.coral to pulseColors.borderInk
        BadgeTone.PRIMARY_SOFT -> pulseColors.yellowSoft to pulseColors.borderInk
        BadgeTone.SECONDARY_SOFT -> pulseColors.blueSoft to pulseColors.borderInk
        BadgeTone.NEUTRAL -> pulseColors.puttyWell to MaterialTheme.colorScheme.onSurfaceVariant
    }

    val shape = RoundedCornerShape(8.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(bg)
            .border(1.dp, pulseColors.borderInk, shape)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (showDot) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(fg)
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            fontWeight = FontWeight.Bold,
            color = fg,
            maxLines = 1
        )
    }
}
