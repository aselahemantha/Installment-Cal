package com.r2ops.tranche.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r2ops.tranche.R
import com.r2ops.tranche.ui.theme.PulseTheme

enum class IntroIllustration {
    HERO,
    PAYOFF_TIMELINE,
    PRIVACY,
    SMS_DETECTION
}

@Composable
fun IntroIllustrationView(
    type: IntroIllustration,
    modifier: Modifier = Modifier
) {
    when (type) {
        IntroIllustration.HERO -> IntroHeroIllustration(modifier = modifier)
        IntroIllustration.PAYOFF_TIMELINE -> IntroPayoffTimelineIllustration(modifier = modifier)
        IntroIllustration.PRIVACY -> IntroPrivacyIllustration(modifier = modifier)
        IntroIllustration.SMS_DETECTION -> IntroSmsDetectionIllustration(modifier = modifier)
    }
}

@Composable
private fun scaledSp(base: Float, s: Float): TextUnit =
    (base * s / LocalDensity.current.fontScale).sp

@Composable
private fun IllustrationOuterFrame(
    s: Float,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val pulseColors = PulseTheme.colors
    val corner = RoundedCornerShape((26f * s).dp)
    val shadowOffset = (4f * s).dp
    val borderWidth = (2.6f * s).dp

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(
                start = (2f * s).dp,
                end = (2f * s).dp,
                top = (2f * s).dp,
                bottom = (6f * s).dp
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .offset(y = shadowOffset)
                .clip(corner)
                .background(pulseColors.shadowInk)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(corner)
                .background(pulseColors.creamCard)
                .border(borderWidth, pulseColors.outlineInk, corner),
            content = content
        )
    }
}

@Composable
private fun TactileVectorPanel(
    s: Float,
    containerColor: Color,
    cornerRadius: Dp,
    shadowOffset: Dp,
    borderWidth: Dp,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val pulseColors = PulseTheme.colors
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier.padding(bottom = shadowOffset)
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(y = shadowOffset)
                .clip(shape)
                .background(pulseColors.shadowInk)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(shape)
                .background(containerColor)
                .border(borderWidth, pulseColors.outlineInk, shape),
            content = content
        )
    }
}

@Composable
fun IntroHeroIllustration(modifier: Modifier = Modifier) {
    val pulseColors = PulseTheme.colors
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant

    BoxWithConstraints(modifier = modifier.aspectRatio(1f)) {
        val s = (minOf(maxWidth, maxHeight) / 228.dp).coerceIn(0.65f, 1.35f)

        IllustrationOuterFrame(s = s) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding((12f * s).dp),
                verticalArrangement = Arrangement.spacedBy((10f * s).dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top Credit Card
                TactileVectorPanel(
                    s = s,
                    containerColor = pulseColors.cardSurface,
                    cornerRadius = (16f * s).dp,
                    shadowOffset = (3.5f * s).dp,
                    borderWidth = (2f * s).dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height((112f * s).dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = (12f * s).dp, vertical = (10f * s).dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Chip + Contactless + Brand Circles
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            EmvChipVector(
                                fill = pulseColors.yellow,
                                stroke = pulseColors.outlineInk,
                                modifier = Modifier.size(width = (28f * s).dp, height = (20f * s).dp)
                            )
                            Spacer(modifier = Modifier.width((8f * s).dp))
                            ContactlessVector(
                                ink = pulseColors.outlineInk,
                                modifier = Modifier.size(width = (18f * s).dp, height = (16f * s).dp)
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            OverlappingCirclesVector(
                                leftColor = pulseColors.coral,
                                rightColor = pulseColors.yellow,
                                stroke = pulseColors.outlineInk,
                                modifier = Modifier.size(width = (36f * s).dp, height = (22f * s).dp)
                            )
                        }

                        // Masked Card Number
                        Text(
                            text = stringResource(R.string.intro_card_number_sample),
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = scaledSp(10.5f, s),
                            color = onSurface,
                            maxLines = 1,
                            softWrap = false
                        )

                        // Brand + ACTIVE badge
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.app_name),
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold,
                                fontStyle = FontStyle.Italic,
                                fontSize = scaledSp(15f, s),
                                color = onSurface,
                                maxLines = 1,
                                softWrap = false
                            )

                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(pulseColors.sage)
                                    .border((1.5f * s).dp, pulseColors.outlineInk, RoundedCornerShape(999.dp))
                                    .padding(horizontal = (7f * s).dp, vertical = (2.5f * s).dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy((4f * s).dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size((4.5f * s).dp)
                                        .clip(CircleShape)
                                        .background(pulseColors.inkOnAccent)
                                )
                                Text(
                                    text = stringResource(R.string.intro_status_active),
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = scaledSp(7.5f, s),
                                    color = pulseColors.inkOnAccent,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                // Bottom Pulse Tiles Dock
                TactileVectorPanel(
                    s = s,
                    containerColor = pulseColors.cardSurface,
                    cornerRadius = (14f * s).dp,
                    shadowOffset = (3f * s).dp,
                    borderWidth = (2f * s).dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height((54f * s).dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = (8f * s).dp, vertical = (7f * s).dp),
                        horizontalArrangement = Arrangement.spacedBy((5f * s).dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HeroPulseDigitTile(
                            label = "1",
                            color = pulseColors.yellow,
                            inkColor = pulseColors.inkOnAccent,
                            outlineInk = pulseColors.outlineInk,
                            s = s,
                            modifier = Modifier
                                .weight(1f)
                                .height((29f * s).dp)
                        )
                        HeroPulseDigitTile(
                            label = "2",
                            color = pulseColors.coral,
                            inkColor = pulseColors.inkOnAccent,
                            outlineInk = pulseColors.outlineInk,
                            s = s,
                            modifier = Modifier
                                .weight(1f)
                                .height((29f * s).dp)
                        )
                        // Elevated Active Bolt Tile
                        Box(
                            modifier = Modifier
                                .weight(1.1f)
                                .height((35f * s).dp)
                                .clip(RoundedCornerShape((8f * s).dp))
                                .background(pulseColors.blue)
                                .border((1.8f * s).dp, pulseColors.outlineInk, RoundedCornerShape((8f * s).dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            LightningBoltVector(
                                color = Color.White,
                                modifier = Modifier.size((15f * s).dp)
                            )
                        }
                        HeroPulseDigitTile(
                            label = "4",
                            color = pulseColors.lavender,
                            inkColor = pulseColors.inkOnAccent,
                            outlineInk = pulseColors.outlineInk,
                            s = s,
                            modifier = Modifier
                                .weight(1f)
                                .height((29f * s).dp)
                        )
                        HeroPulseDigitTile(
                            label = "5",
                            color = pulseColors.sage,
                            inkColor = pulseColors.inkOnAccent,
                            outlineInk = pulseColors.outlineInk,
                            s = s,
                            modifier = Modifier
                                .weight(1f)
                                .height((29f * s).dp)
                        )
                        // Dashed Upcoming Dot Tile
                        DashedTileBox(
                            outlineInk = onSurfaceVariant,
                            cornerRadius = (7f * s).dp,
                            strokeWidth = (1.6f * s).dp,
                            modifier = Modifier
                                .weight(1f)
                                .height((29f * s).dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size((4f * s).dp)
                                    .clip(CircleShape)
                                    .background(onSurface)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroPulseDigitTile(
    label: String,
    color: Color,
    inkColor: Color,
    outlineInk: Color,
    s: Float,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape((7f * s).dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(color)
            .border((1.6f * s).dp, outlineInk, shape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = scaledSp(9.5f, s),
            color = inkColor,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
fun IntroPayoffTimelineIllustration(modifier: Modifier = Modifier) {
    val pulseColors = PulseTheme.colors
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant

    BoxWithConstraints(modifier = modifier.aspectRatio(1f)) {
        val s = (minOf(maxWidth, maxHeight) / 228.dp).coerceIn(0.65f, 1.35f)

        IllustrationOuterFrame(s = s) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding((12f * s).dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy((10f * s).dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TactileVectorPanel(
                        s = s,
                        containerColor = pulseColors.coral,
                        cornerRadius = (9f * s).dp,
                        shadowOffset = (2.5f * s).dp,
                        borderWidth = (1.8f * s).dp,
                        modifier = Modifier.size((32f * s).dp)
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CheckmarkVector(
                                color = Color.White,
                                modifier = Modifier.size((15f * s).dp)
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy((1f * s).dp)) {
                        Text(
                            text = stringResource(R.string.intro_plan_sample_title),
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            fontSize = scaledSp(13.5f, s),
                            color = onSurface,
                            maxLines = 1,
                            softWrap = false
                        )
                        Text(
                            text = stringResource(R.string.intro_plan_sample_progress),
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = scaledSp(7.8f, s),
                            color = onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                // Striped Progress Bar
                StripedProgressBarVector(
                    fraction = 0.36f,
                    fillColor = pulseColors.coral,
                    trackColor = pulseColors.cardSurface,
                    outlineInk = pulseColors.outlineInk,
                    s = s,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height((19f * s).dp)
                )

                // 4 Cycle Tiles
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height((68f * s).dp),
                    horizontalArrangement = Arrangement.spacedBy((6f * s).dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PayoffCycleTile(
                        label = stringResource(R.string.intro_month_oct),
                        containerColor = pulseColors.coral,
                        contentColor = Color.White,
                        outlineInk = pulseColors.outlineInk,
                        shadowInk = pulseColors.shadowInk,
                        s = s,
                        modifier = Modifier
                            .weight(1f)
                            .height((56f * s).dp)
                    ) {
                        CheckmarkVector(
                            color = Color.White,
                            modifier = Modifier.size((16f * s).dp)
                        )
                    }
                    PayoffCycleTile(
                        label = stringResource(R.string.intro_month_nov),
                        containerColor = pulseColors.coral,
                        contentColor = Color.White,
                        outlineInk = pulseColors.outlineInk,
                        shadowInk = pulseColors.shadowInk,
                        s = s,
                        modifier = Modifier
                            .weight(1f)
                            .height((56f * s).dp)
                    ) {
                        CheckmarkVector(
                            color = Color.White,
                            modifier = Modifier.size((16f * s).dp)
                        )
                    }
                    PayoffCycleTile(
                        label = stringResource(R.string.intro_month_dec),
                        containerColor = pulseColors.yellow,
                        contentColor = pulseColors.inkOnAccent,
                        outlineInk = pulseColors.outlineInk,
                        shadowInk = pulseColors.shadowInk,
                        s = s,
                        modifier = Modifier
                            .weight(1f)
                            .height((64f * s).dp)
                    ) {
                        LightningBoltVector(
                            color = pulseColors.inkOnAccent,
                            modifier = Modifier.size((17f * s).dp)
                        )
                    }
                    DashedTileBox(
                        outlineInk = onSurfaceVariant,
                        cornerRadius = (11f * s).dp,
                        strokeWidth = (1.8f * s).dp,
                        modifier = Modifier
                            .weight(1f)
                            .height((56f * s).dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy((5f * s).dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy((2.5f * s).dp)) {
                                repeat(3) {
                                    Box(
                                        modifier = Modifier
                                            .size((4f * s).dp)
                                            .clip(CircleShape)
                                            .background(onSurface)
                                    )
                                }
                            }
                            Text(
                                text = stringResource(R.string.intro_month_jan),
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = scaledSp(6.8f, s),
                                color = onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                // Bottom Summary Pill
                TactileVectorPanel(
                    s = s,
                    containerColor = pulseColors.cardSurface,
                    cornerRadius = (12f * s).dp,
                    shadowOffset = (2.5f * s).dp,
                    borderWidth = (1.8f * s).dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height((34f * s).dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = (10f * s).dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size((7.5f * s).dp)
                                .clip(CircleShape)
                                .background(pulseColors.coral)
                                .border((1.2f * s).dp, pulseColors.outlineInk, CircleShape)
                        )
                        Spacer(modifier = Modifier.width((6f * s).dp))
                        Text(
                            text = stringResource(R.string.intro_ending_cycles),
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = scaledSp(7.5f, s),
                            color = onSurface,
                            maxLines = 1,
                            softWrap = false
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        Text(
                            text = stringResource(R.string.intro_amount_left_sample),
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = scaledSp(8f, s),
                            color = pulseColors.coral,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PayoffCycleTile(
    label: String,
    containerColor: Color,
    contentColor: Color,
    outlineInk: Color,
    shadowInk: Color,
    s: Float,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit
) {
    val corner = RoundedCornerShape((11f * s).dp)
    val shadowOffset = (2.8f * s).dp
    Box(modifier = modifier.padding(bottom = shadowOffset)) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(y = shadowOffset)
                .clip(corner)
                .background(shadowInk)
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .clip(corner)
                .background(containerColor)
                .border((1.6f * s).dp, outlineInk, corner)
                .padding(vertical = (5f * s).dp, horizontal = (2f * s).dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            icon()
            Text(
                text = label,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = scaledSp(6.8f, s),
                color = contentColor,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
fun IntroPrivacyIllustration(modifier: Modifier = Modifier) {
    val pulseColors = PulseTheme.colors
    val onSurface = MaterialTheme.colorScheme.onSurface

    BoxWithConstraints(modifier = modifier.aspectRatio(1f)) {
        val s = (minOf(maxWidth, maxHeight) / 228.dp).coerceIn(0.65f, 1.35f)

        IllustrationOuterFrame(s = s) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding((12f * s).dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Spacer(modifier = Modifier.height((2f * s).dp))

                    // Central Shield + Padlock
                    ShieldPadlockVector(
                        shieldRimColor = pulseColors.blue,
                        shieldInteriorColor = pulseColors.creamCard,
                        lockBodyColor = pulseColors.yellow,
                        outlineInk = pulseColors.outlineInk,
                        inkOnAccent = pulseColors.inkOnAccent,
                        modifier = Modifier.size((110f * s).dp)
                    )

                    // Stacked Security Pills
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy((6f * s).dp)
                    ) {
                        TactileVectorPanel(
                            s = s,
                            containerColor = pulseColors.cardSurface,
                            cornerRadius = (10f * s).dp,
                            shadowOffset = (2.2f * s).dp,
                            borderWidth = (1.6f * s).dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height((28f * s).dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = (10f * s).dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy((7f * s).dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size((7.5f * s).dp)
                                        .clip(CircleShape)
                                        .background(pulseColors.sage)
                                        .border((1.2f * s).dp, pulseColors.outlineInk, CircleShape)
                                )
                                Text(
                                    text = stringResource(R.string.intro_privacy_chip_db),
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = scaledSp(7.2f, s),
                                    color = onSurface,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        TactileVectorPanel(
                            s = s,
                            containerColor = pulseColors.sageSoft,
                            cornerRadius = (10f * s).dp,
                            shadowOffset = (2f * s).dp,
                            borderWidth = (1.6f * s).dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height((28f * s).dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = (10f * s).dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy((7f * s).dp)
                            ) {
                                CheckmarkVector(
                                    color = onSurface,
                                    modifier = Modifier.size((11f * s).dp)
                                )
                                Text(
                                    text = stringResource(R.string.intro_privacy_chip_encrypted),
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = scaledSp(7.2f, s),
                                    color = onSurface,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                // Floating Top-End 100% PRIVATE Badge
                TactileVectorPanel(
                    s = s,
                    containerColor = pulseColors.cardSurface,
                    cornerRadius = (999f * s).dp,
                    shadowOffset = (2.5f * s).dp,
                    borderWidth = (1.8f * s).dp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .height((28f * s).dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(horizontal = (10f * s).dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.intro_privacy_badge),
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = scaledSp(7.6f, s),
                            color = pulseColors.blue,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun IntroSmsDetectionIllustration(modifier: Modifier = Modifier) {
    val pulseColors = PulseTheme.colors
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant

    BoxWithConstraints(modifier = modifier.aspectRatio(1f)) {
        val s = (minOf(maxWidth, maxHeight) / 228.dp).coerceIn(0.65f, 1.35f)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding((8f * s).dp)
        ) {
            // Yellow Speech Bubble Backdrop with Tail
            val bubbleFill = pulseColors.yellow
            val bubbleOutline = pulseColors.outlineInk
            val bubbleShadow = pulseColors.shadowInk

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = (14f * s).dp, bottom = (18f * s).dp, end = (6f * s).dp)
            ) {
                val r = 20f * s * density
                val tailH = 20f * s * density
                val bodyH = size.height - tailH
                val w = size.width
                val sw = 2.6f * s * density
                val shOff = 4.5f * s * density

                fun buildBubblePath(dy: Float): Path = Path().apply {
                    moveTo(r, dy)
                    lineTo(w - r, dy)
                    quadraticTo(w, dy, w, dy + r)
                    lineTo(w, dy + bodyH - r)
                    quadraticTo(w, dy + bodyH, w - r, dy + bodyH)
                    lineTo(w * 0.27f, dy + bodyH)
                    lineTo(w * 0.11f, dy + size.height)
                    lineTo(w * 0.15f, dy + bodyH)
                    lineTo(r, dy + bodyH)
                    quadraticTo(0f, dy + bodyH, 0f, dy + bodyH - r)
                    lineTo(0f, dy + r)
                    quadraticTo(0f, dy, r, dy)
                    close()
                }

                val shadowPath = buildBubblePath(shOff)
                drawPath(path = shadowPath, color = bubbleShadow, style = Fill)

                val bodyPath = buildBubblePath(0f)
                drawPath(path = bodyPath, color = bubbleFill, style = Fill)
                drawPath(
                    path = bodyPath,
                    color = bubbleOutline,
                    style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            // Inner SMS Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = (12f * s).dp,
                        end = (18f * s).dp,
                        top = (26f * s).dp
                    )
                    .clip(RoundedCornerShape((15f * s).dp))
                    .background(pulseColors.cardSurface)
                    .border((2f * s).dp, pulseColors.outlineInk, RoundedCornerShape((15f * s).dp))
                    .padding((10f * s).dp),
                verticalArrangement = Arrangement.spacedBy((8f * s).dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy((8f * s).dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size((24f * s).dp)
                            .clip(RoundedCornerShape((6f * s).dp))
                            .background(pulseColors.sageSoft)
                            .border((1.5f * s).dp, pulseColors.outlineInk, RoundedCornerShape((6f * s).dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        BankBuildingVector(
                            color = pulseColors.inkOnAccent,
                            modifier = Modifier.size((13f * s).dp)
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.intro_sms_sender),
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            fontSize = scaledSp(11f, s),
                            color = onSurface,
                            maxLines = 1,
                            softWrap = false
                        )
                        Text(
                            text = stringResource(R.string.intro_sms_timestamp),
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Medium,
                            fontSize = scaledSp(6.5f, s),
                            color = onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape((9f * s).dp))
                        .background(pulseColors.creamCard)
                        .border((1.5f * s).dp, pulseColors.outlineInk, RoundedCornerShape((9f * s).dp))
                        .padding(horizontal = (9f * s).dp, vertical = (7f * s).dp),
                    verticalArrangement = Arrangement.spacedBy((2f * s).dp)
                ) {
                    Text(
                        text = stringResource(R.string.intro_sms_confirmed),
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = scaledSp(8.5f, s),
                        color = onSurface,
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        text = stringResource(R.string.intro_sms_terms),
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Normal,
                        fontSize = scaledSp(6.8f, s),
                        color = onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(pulseColors.sage)
                        .border((1.4f * s).dp, pulseColors.outlineInk, RoundedCornerShape(999.dp))
                        .padding(horizontal = (8f * s).dp, vertical = (3.5f * s).dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy((5f * s).dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size((4.5f * s).dp)
                            .clip(CircleShape)
                            .background(pulseColors.inkOnAccent)
                    )
                    Text(
                        text = stringResource(R.string.intro_sms_badge),
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = scaledSp(7f, s),
                        color = pulseColors.inkOnAccent,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            // Floating Top-End Lightning Badge
            TactileVectorPanel(
                s = s,
                containerColor = pulseColors.cardSurface,
                cornerRadius = (11f * s).dp,
                shadowOffset = (2.8f * s).dp,
                borderWidth = (2f * s).dp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size((40f * s).dp)
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    LightningBoltVector(
                        color = onSurface,
                        modifier = Modifier.size((19f * s).dp)
                    )
                }
            }

            // Bottom Floating Pill
            TactileVectorPanel(
                s = s,
                containerColor = pulseColors.cardSurface,
                cornerRadius = (999f * s).dp,
                shadowOffset = (2.5f * s).dp,
                borderWidth = (1.6f * s).dp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .height((27f * s).dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(horizontal = (10f * s).dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy((5f * s).dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size((6f * s).dp)
                            .clip(CircleShape)
                            .background(pulseColors.sage)
                    )
                    Text(
                        text = stringResource(R.string.intro_no_bank_logins),
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = scaledSp(7.2f, s),
                        color = onSurface,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
fun IntroFeatureThumbnail(
    type: IntroIllustration,
    modifier: Modifier = Modifier
) {
    val pulseColors = PulseTheme.colors
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = (w * 0.055f).coerceAtLeast(1.5f)
        val outline = pulseColors.outlineInk

        when (type) {
            IntroIllustration.SMS_DETECTION -> {
                val r = w * 0.16f
                val bodyH = h * 0.78f
                val bubblePath = Path().apply {
                    moveTo(r, h * 0.06f)
                    lineTo(w - r, h * 0.06f)
                    quadraticTo(w, h * 0.06f, w, h * 0.06f + r)
                    lineTo(w, bodyH - r)
                    quadraticTo(w, bodyH, w - r, bodyH)
                    lineTo(w * 0.38f, bodyH)
                    lineTo(w * 0.16f, h * 0.96f)
                    lineTo(w * 0.22f, bodyH)
                    lineTo(r, bodyH)
                    quadraticTo(0f, bodyH, 0f, bodyH - r)
                    lineTo(0f, h * 0.06f + r)
                    quadraticTo(0f, h * 0.06f, r, h * 0.06f)
                    close()
                }
                drawPath(bubblePath, pulseColors.yellow)
                drawPath(
                    bubblePath,
                    outline,
                    style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                // Inner card strip
                drawRoundRect(
                    color = pulseColors.cardSurface,
                    topLeft = Offset(w * 0.14f, h * 0.19f),
                    size = Size(w * 0.72f, h * 0.46f),
                    cornerRadius = CornerRadius(w * 0.09f)
                )
                drawRoundRect(
                    color = outline,
                    topLeft = Offset(w * 0.14f, h * 0.19f),
                    size = Size(w * 0.72f, h * 0.46f),
                    cornerRadius = CornerRadius(w * 0.09f),
                    style = Stroke(width = sw * 0.8f)
                )

                // Lightning bolt + green dot inside
                val bolt = Path().apply {
                    moveTo(w * 0.56f, h * 0.27f)
                    lineTo(w * 0.42f, h * 0.44f)
                    lineTo(w * 0.54f, h * 0.44f)
                    lineTo(w * 0.45f, h * 0.58f)
                }
                drawPath(
                    bolt,
                    outline,
                    style = Stroke(width = sw * 0.95f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawCircle(
                    color = pulseColors.sage,
                    radius = w * 0.065f,
                    center = Offset(w * 0.72f, h * 0.50f)
                )
            }

            IntroIllustration.PAYOFF_TIMELINE -> {
                // Top progress pill
                drawRoundRect(
                    color = pulseColors.creamCard,
                    topLeft = Offset(w * 0.04f, h * 0.10f),
                    size = Size(w * 0.92f, h * 0.24f),
                    cornerRadius = CornerRadius(h * 0.12f)
                )
                drawRoundRect(
                    color = pulseColors.coral,
                    topLeft = Offset(w * 0.04f, h * 0.10f),
                    size = Size(w * 0.50f, h * 0.24f),
                    cornerRadius = CornerRadius(h * 0.12f)
                )
                drawRoundRect(
                    color = outline,
                    topLeft = Offset(w * 0.04f, h * 0.10f),
                    size = Size(w * 0.92f, h * 0.24f),
                    cornerRadius = CornerRadius(h * 0.12f),
                    style = Stroke(width = sw * 0.85f)
                )

                // Three mini cycle tiles below
                val tileW = w * 0.26f
                val tileH = h * 0.44f
                val topY = h * 0.46f
                val xs = listOf(w * 0.05f, w * 0.37f, w * 0.69f)
                val colors = listOf(pulseColors.coral, pulseColors.yellow, pulseColors.creamCard)

                xs.forEachIndexed { i, x ->
                    if (i < 2) {
                        drawRoundRect(
                            color = colors[i],
                            topLeft = Offset(x, topY),
                            size = Size(tileW, tileH),
                            cornerRadius = CornerRadius(w * 0.08f)
                        )
                        drawRoundRect(
                            color = outline,
                            topLeft = Offset(x, topY),
                            size = Size(tileW, tileH),
                            cornerRadius = CornerRadius(w * 0.08f),
                            style = Stroke(width = sw * 0.85f)
                        )
                    } else {
                        drawRoundRect(
                            color = outline,
                            topLeft = Offset(x, topY),
                            size = Size(tileW, tileH),
                            cornerRadius = CornerRadius(w * 0.08f),
                            style = Stroke(
                                width = sw * 0.85f,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(sw * 1.8f, sw * 1.5f), 0f)
                            )
                        )
                    }
                }

                // Check in tile 0
                val check = Path().apply {
                    moveTo(xs[0] + tileW * 0.26f, topY + tileH * 0.52f)
                    lineTo(xs[0] + tileW * 0.46f, topY + tileH * 0.70f)
                    lineTo(xs[0] + tileW * 0.76f, topY + tileH * 0.34f)
                }
                drawPath(
                    check,
                    Color.White,
                    style = Stroke(width = sw * 0.9f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                // Bolt in tile 1
                val bolt = Path().apply {
                    moveTo(xs[1] + tileW * 0.56f, topY + tileH * 0.24f)
                    lineTo(xs[1] + tileW * 0.36f, topY + tileH * 0.52f)
                    lineTo(xs[1] + tileW * 0.62f, topY + tileH * 0.52f)
                    lineTo(xs[1] + tileW * 0.44f, topY + tileH * 0.78f)
                }
                drawPath(
                    bolt,
                    pulseColors.inkOnAccent,
                    style = Stroke(width = sw * 0.85f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                // Dot in tile 2
                drawCircle(
                    color = outline,
                    radius = w * 0.04f,
                    center = Offset(xs[2] + tileW * 0.5f, topY + tileH * 0.5f)
                )
            }

            IntroIllustration.PRIVACY -> {
                val outerShield = buildShieldPath(w, h, inset = 0.06f)
                val innerShield = buildShieldPath(w, h, inset = 0.16f)

                drawPath(outerShield, pulseColors.blue)
                drawPath(outerShield, outline, style = Stroke(width = sw, join = StrokeJoin.Round))
                drawPath(innerShield, pulseColors.creamCard)
                drawPath(innerShield, outline, style = Stroke(width = sw * 0.85f, join = StrokeJoin.Round))

                // Padlock shackle
                val shackle = Path().apply {
                    moveTo(w * 0.38f, h * 0.47f)
                    lineTo(w * 0.38f, h * 0.35f)
                    cubicTo(w * 0.38f, h * 0.22f, w * 0.62f, h * 0.22f, w * 0.62f, h * 0.35f)
                    lineTo(w * 0.62f, h * 0.47f)
                }
                drawPath(shackle, outline, style = Stroke(width = sw * 1.15f, cap = StrokeCap.Round))

                // Padlock yellow body
                drawRoundRect(
                    color = pulseColors.yellow,
                    topLeft = Offset(w * 0.31f, h * 0.45f),
                    size = Size(w * 0.38f, h * 0.29f),
                    cornerRadius = CornerRadius(w * 0.08f)
                )
                drawRoundRect(
                    color = outline,
                    topLeft = Offset(w * 0.31f, h * 0.45f),
                    size = Size(w * 0.38f, h * 0.29f),
                    cornerRadius = CornerRadius(w * 0.08f),
                    style = Stroke(width = sw * 0.9f)
                )
                drawCircle(
                    color = pulseColors.inkOnAccent,
                    radius = w * 0.045f,
                    center = Offset(w * 0.5f, h * 0.59f)
                )
            }

            IntroIllustration.HERO -> {
                // Mini card + 3 dots
                drawRoundRect(
                    color = pulseColors.creamCard,
                    topLeft = Offset(w * 0.06f, h * 0.10f),
                    size = Size(w * 0.88f, h * 0.54f),
                    cornerRadius = CornerRadius(w * 0.12f)
                )
                drawRoundRect(
                    color = outline,
                    topLeft = Offset(w * 0.06f, h * 0.10f),
                    size = Size(w * 0.88f, h * 0.54f),
                    cornerRadius = CornerRadius(w * 0.12f),
                    style = Stroke(width = sw * 0.9f)
                )
                drawRoundRect(
                    color = pulseColors.yellow,
                    topLeft = Offset(w * 0.16f, h * 0.22f),
                    size = Size(w * 0.22f, h * 0.16f),
                    cornerRadius = CornerRadius(w * 0.04f)
                )
                drawCircle(
                    color = pulseColors.coral,
                    radius = w * 0.08f,
                    center = Offset(w * 0.68f, h * 0.30f)
                )
                drawCircle(
                    color = pulseColors.blue,
                    radius = w * 0.08f,
                    center = Offset(w * 0.78f, h * 0.30f)
                )
                val pipW = w * 0.24f
                val pipH = h * 0.18f
                val pipColors = listOf(pulseColors.coral, pulseColors.yellow, pulseColors.blue)
                listOf(w * 0.08f, w * 0.38f, w * 0.68f).forEachIndexed { idx, x ->
                    drawRoundRect(
                        color = pipColors[idx],
                        topLeft = Offset(x, h * 0.74f),
                        size = Size(pipW, pipH),
                        cornerRadius = CornerRadius(w * 0.05f)
                    )
                    drawRoundRect(
                        color = outline,
                        topLeft = Offset(x, h * 0.74f),
                        size = Size(pipW, pipH),
                        cornerRadius = CornerRadius(w * 0.05f),
                        style = Stroke(width = sw * 0.75f)
                    )
                }
            }
        }
    }
}

private fun buildShieldPath(w: Float, h: Float, inset: Float): Path {
    val l = w * inset
    val r = w * (1f - inset)
    val t = h * inset
    val b = h * (1f - inset)
    val shoulderY = t + (b - t) * 0.14f
    val curveStartY = t + (b - t) * 0.56f
    return Path().apply {
        moveTo(w * 0.5f, t)
        lineTo(r, shoulderY)
        lineTo(r, curveStartY)
        cubicTo(r, t + (b - t) * 0.80f, w * 0.66f, t + (b - t) * 0.92f, w * 0.5f, b)
        cubicTo(w * 0.34f, t + (b - t) * 0.92f, l, t + (b - t) * 0.80f, l, curveStartY)
        lineTo(l, shoulderY)
        close()
    }
}

@Composable
private fun ShieldPadlockVector(
    shieldRimColor: Color,
    shieldInteriorColor: Color,
    lockBodyColor: Color,
    outlineInk: Color,
    inkOnAccent: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = (w * 0.032f).coerceAtLeast(2f)

        val outerShield = buildShieldPath(w, h, inset = 0.05f)
        val innerShield = buildShieldPath(w, h, inset = 0.15f)

        drawPath(outerShield, shieldRimColor)
        drawPath(outerShield, outlineInk, style = Stroke(width = sw, join = StrokeJoin.Round))
        drawPath(innerShield, shieldInteriorColor)
        drawPath(innerShield, outlineInk, style = Stroke(width = sw * 0.9f, join = StrokeJoin.Round))

        // Padlock shackle
        val shackle = Path().apply {
            moveTo(w * 0.36f, h * 0.45f)
            lineTo(w * 0.36f, h * 0.33f)
            cubicTo(w * 0.36f, h * 0.18f, w * 0.64f, h * 0.18f, w * 0.64f, h * 0.33f)
            lineTo(w * 0.64f, h * 0.45f)
        }
        drawPath(shackle, outlineInk, style = Stroke(width = sw * 1.35f, cap = StrokeCap.Round))

        // Padlock yellow body
        val bodyLeft = w * 0.28f
        val bodyTop = h * 0.43f
        val bodyW = w * 0.44f
        val bodyH = h * 0.31f
        drawRoundRect(
            color = lockBodyColor,
            topLeft = Offset(bodyLeft, bodyTop),
            size = Size(bodyW, bodyH),
            cornerRadius = CornerRadius(w * 0.09f)
        )
        drawRoundRect(
            color = outlineInk,
            topLeft = Offset(bodyLeft, bodyTop),
            size = Size(bodyW, bodyH),
            cornerRadius = CornerRadius(w * 0.09f),
            style = Stroke(width = sw * 1.05f)
        )

        // Keyhole circle + slot
        drawCircle(
            color = inkOnAccent,
            radius = w * 0.042f,
            center = Offset(w * 0.50f, bodyTop + bodyH * 0.40f)
        )
        val keyholeSlot = Path().apply {
            moveTo(w * 0.48f, bodyTop + bodyH * 0.42f)
            lineTo(w * 0.52f, bodyTop + bodyH * 0.42f)
            lineTo(w * 0.535f, bodyTop + bodyH * 0.72f)
            lineTo(w * 0.465f, bodyTop + bodyH * 0.72f)
            close()
        }
        drawPath(keyholeSlot, inkOnAccent)
    }
}

@Composable
private fun EmvChipVector(
    fill: Color,
    stroke: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = (h * 0.10f).coerceAtLeast(1.5f)
        val radius = CornerRadius(h * 0.22f)
        drawRoundRect(color = fill, cornerRadius = radius)
        drawRoundRect(color = stroke, cornerRadius = radius, style = Stroke(width = sw))
        // Vertical dividers
        drawLine(stroke, Offset(w * 0.34f, 0f), Offset(w * 0.34f, h), strokeWidth = sw * 0.78f)
        drawLine(stroke, Offset(w * 0.66f, 0f), Offset(w * 0.66f, h), strokeWidth = sw * 0.78f)
        // Horizontal divider
        drawLine(stroke, Offset(0f, h * 0.5f), Offset(w, h * 0.5f), strokeWidth = sw * 0.78f)
    }
}

@Composable
private fun ContactlessVector(
    ink: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = (h * 0.12f).coerceAtLeast(1.5f)
        drawCircle(color = ink, radius = sw * 0.85f, center = Offset(w * 0.16f, h * 0.5f))

        val arc1 = Path().apply {
            moveTo(w * 0.42f, h * 0.26f)
            quadraticTo(w * 0.64f, h * 0.5f, w * 0.42f, h * 0.74f)
        }
        val arc2 = Path().apply {
            moveTo(w * 0.68f, h * 0.12f)
            quadraticTo(w * 0.98f, h * 0.5f, w * 0.68f, h * 0.88f)
        }
        drawPath(arc1, ink, style = Stroke(width = sw, cap = StrokeCap.Round))
        drawPath(arc2, ink, style = Stroke(width = sw, cap = StrokeCap.Round))
    }
}

@Composable
private fun OverlappingCirclesVector(
    leftColor: Color,
    rightColor: Color,
    stroke: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val r = size.height * 0.44f
        val sw = (size.height * 0.10f).coerceAtLeast(1.5f)
        val cy = size.height * 0.5f
        val cx1 = size.width - r * 2.15f
        val cx2 = size.width - r * 1.10f

        drawCircle(color = leftColor, radius = r, center = Offset(cx1, cy))
        drawCircle(color = stroke, radius = r, center = Offset(cx1, cy), style = Stroke(width = sw))
        drawCircle(color = rightColor.copy(alpha = 0.90f), radius = r, center = Offset(cx2, cy))
        drawCircle(color = stroke, radius = r, center = Offset(cx2, cy), style = Stroke(width = sw))
    }
}

@Composable
private fun StripedProgressBarVector(
    fraction: Float,
    fillColor: Color,
    trackColor: Color,
    outlineInk: Color,
    s: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = 2.0f * s * density
        val pillRadius = CornerRadius(h / 2f)

        drawRoundRect(
            color = trackColor,
            size = size,
            cornerRadius = pillRadius
        )

        val fillW = (w * fraction).coerceAtLeast(h)
        val fillClip = Path().apply {
            addRoundRect(
                androidx.compose.ui.geometry.RoundRect(
                    left = 0f,
                    top = 0f,
                    right = fillW,
                    bottom = h,
                    cornerRadius = pillRadius
                )
            )
        }
        clipPath(fillClip) {
            drawRoundRect(
                color = fillColor,
                size = Size(fillW, h),
                cornerRadius = pillRadius
            )
            // Three diagonal white stripes
            val stripePositions = listOf(0.24f, 0.50f, 0.76f)
            stripePositions.forEach { p ->
                val cx = fillW * p
                drawLine(
                    color = Color.White,
                    start = Offset(cx - h * 0.22f, h * 0.82f),
                    end = Offset(cx + h * 0.22f, h * 0.18f),
                    strokeWidth = sw * 1.15f,
                    cap = StrokeCap.Round
                )
            }
        }

        // Fill end outline
        drawRoundRect(
            color = outlineInk,
            size = Size(fillW, h),
            cornerRadius = pillRadius,
            style = Stroke(width = sw)
        )
        // Outer track outline
        drawRoundRect(
            color = outlineInk,
            size = size,
            cornerRadius = pillRadius,
            style = Stroke(width = sw)
        )
    }
}

@Composable
private fun CheckmarkVector(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = (w * 0.18f).coerceAtLeast(2f)
        val path = Path().apply {
            moveTo(w * 0.16f, h * 0.52f)
            lineTo(w * 0.42f, h * 0.76f)
            lineTo(w * 0.84f, h * 0.26f)
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
private fun LightningBoltVector(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sw = (w * 0.14f).coerceAtLeast(2f)
        val path = Path().apply {
            moveTo(w * 0.58f, h * 0.10f)
            lineTo(w * 0.24f, h * 0.54f)
            lineTo(w * 0.72f, h * 0.54f)
            lineTo(w * 0.42f, h * 0.90f)
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
private fun BankBuildingVector(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val roof = Path().apply {
            moveTo(w * 0.5f, h * 0.10f)
            lineTo(w * 0.90f, h * 0.42f)
            lineTo(w * 0.10f, h * 0.42f)
            close()
        }
        drawPath(roof, color)
        val pillarW = w * 0.14f
        val pillarTop = h * 0.48f
        val pillarH = h * 0.30f
        listOf(w * 0.20f, w * 0.43f, w * 0.66f).forEach { x ->
            drawRect(color = color, topLeft = Offset(x, pillarTop), size = Size(pillarW, pillarH))
        }
        drawRect(
            color = color,
            topLeft = Offset(w * 0.12f, h * 0.82f),
            size = Size(w * 0.76f, h * 0.10f)
        )
    }
}

@Composable
private fun DashedTileBox(
    outlineInk: Color,
    cornerRadius: Dp,
    strokeWidth: Dp,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val rPx = cornerRadius.toPx()
            val swPx = strokeWidth.toPx()
            val dash = swPx * 1.9f
            val gap = swPx * 1.5f
            drawRoundRect(
                color = outlineInk,
                topLeft = Offset(swPx / 2f, swPx / 2f),
                size = Size(size.width - swPx, size.height - swPx),
                cornerRadius = CornerRadius(rPx, rPx),
                style = Stroke(
                    width = swPx,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, gap), 0f)
                )
            )
        }
        content()
    }
}
