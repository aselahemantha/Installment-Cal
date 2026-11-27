package com.nebulatech.installmentpulse.ui.components

import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nebulatech.installmentpulse.ui.theme.PulseTheme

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
        BadgeTone.SUCCESS -> pulseColors.successContainer to pulseColors.onSuccessContainer
        BadgeTone.UPCOMING -> pulseColors.tertiaryFixed to pulseColors.onTertiaryFixed
        BadgeTone.PENDING -> pulseColors.pendingContainer to pulseColors.onPendingContainer
        BadgeTone.ERROR -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
        BadgeTone.PRIMARY_SOFT -> pulseColors.primaryFixed to pulseColors.onPrimaryFixedVariant
        BadgeTone.SECONDARY_SOFT -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        BadgeTone.NEUTRAL -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 3.dp),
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
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = fg,
            maxLines = 1
        )
    }
}
