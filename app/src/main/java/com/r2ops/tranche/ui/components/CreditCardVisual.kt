package com.r2ops.tranche.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Contactless
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r2ops.tranche.R
import com.r2ops.tranche.domain.model.CardNetwork
import com.r2ops.tranche.domain.model.CreditCard
import com.r2ops.tranche.ui.theme.CardColorPresets
import com.r2ops.tranche.ui.theme.PulseTheme

@Composable
fun CreditCardVisual(
    card: CreditCard,
    modifier: Modifier = Modifier
) {
    val pulseColors = PulseTheme.colors
    val preset = CardColorPresets.fromArgb(card.colorArgb)
    val stop0 by animateColorAsState(
        targetValue = preset.gradientColors.getOrElse(0) { Color(card.colorArgb) },
        animationSpec = tween(400),
        label = "card_grad_0"
    )
    val stop1 by animateColorAsState(
        targetValue = preset.gradientColors.getOrElse(1) { Color(card.colorArgb) },
        animationSpec = tween(400),
        label = "card_grad_1"
    )
    val stop2 by animateColorAsState(
        targetValue = preset.gradientColors.getOrElse(2) { Color(card.colorArgb) },
        animationSpec = tween(400),
        label = "card_grad_2"
    )

    val shape = RoundedCornerShape(14.dp)
    val isPlatinum = card.network == CardNetwork.AMEX
    val cardForeground = if (Color(card.colorArgb).luminance() > 0.45f) {
        Color(0xFF1A1614)
    } else {
        Color.White
    }

    Box(modifier = modifier.fillMaxWidth()) {
        // Tactile hard bottom shadow
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(156.dp)
                .offset(y = 2.dp)
                .clip(shape)
                .background(pulseColors.borderInk)
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(156.dp)
                .clip(shape)
                .background(Brush.linearGradient(listOf(stop0, stop1, stop2)))
                .border(2.dp, pulseColors.borderInk, shape)
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = card.nickname,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = cardForeground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = card.bank,
                            style = MaterialTheme.typography.labelSmall,
                            color = cardForeground.copy(alpha = 0.72f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    NetworkMark(network = card.network, foreground = cardForeground)
                }

                // Squircle metallic EMV chip
                val chipBrush = if (isPlatinum) {
                    Brush.linearGradient(listOf(Color(0xFFE2E8F0), Color(0xFF94A3B8)))
                } else {
                    Brush.linearGradient(listOf(Color(0xFFFDE68A), Color(0xFFF59E0B)))
                }
                Box(
                    modifier = Modifier
                        .size(width = 36.dp, height = 26.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(chipBrush)
                        .border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(6.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 20.dp, height = 14.dp)
                            .border(1.dp, Color.Black.copy(alpha = 0.25f), RoundedCornerShape(3.dp))
                    )
                }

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
                            imageVector = Icons.Rounded.Contactless,
                            contentDescription = null,
                            tint = cardForeground.copy(alpha = 0.65f),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "•••• ${card.last4}",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = FontFamily.Monospace,
                                letterSpacing = 1.8.sp
                            ),
                            color = cardForeground
                        )
                    }

                    val tierText = when (card.network) {
                        CardNetwork.MASTERCARD -> stringResource(R.string.card_tier_mastercard)
                        CardNetwork.AMEX -> stringResource(R.string.card_tier_amex)
                        CardNetwork.VISA -> stringResource(R.string.card_tier_visa)
                        CardNetwork.OTHER -> stringResource(R.string.card_tier_other)
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(cardForeground.copy(alpha = 0.14f))
                            .border(1.dp, cardForeground.copy(alpha = 0.25f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = tierText,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = cardForeground
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NetworkMark(network: CardNetwork, foreground: Color) {
    when (network) {
        CardNetwork.MASTERCARD -> {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Black.copy(alpha = 0.22f))
                    .border(1.dp, foreground.copy(alpha = 0.22f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy((-8).dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFEB001B))
                )
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFF79E1B).copy(alpha = 0.92f))
                )
            }
        }
        CardNetwork.AMEX -> {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(foreground.copy(alpha = 0.16f))
                    .border(1.dp, foreground.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = stringResource(R.string.card_badge_amex),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Black
                    ),
                    color = foreground
                )
            }
        }
        CardNetwork.VISA -> {
            Text(
                text = stringResource(R.string.card_badge_visa),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Black,
                    fontStyle = FontStyle.Italic,
                    letterSpacing = (-0.5).sp
                ),
                color = foreground
            )
        }
        CardNetwork.OTHER -> {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(foreground.copy(alpha = 0.16f))
                    .border(1.dp, foreground.copy(alpha = 0.3f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = stringResource(R.string.card_badge_other),
                    style = MaterialTheme.typography.labelSmall,
                    color = foreground
                )
            }
        }
    }
}
