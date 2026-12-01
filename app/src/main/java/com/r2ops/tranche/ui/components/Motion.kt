package com.r2ops.tranche.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.r2ops.tranche.ui.theme.PulseTheme
import kotlinx.coroutines.delay

/**
 * Adds a subtle spring scale-down effect when pressed while preserving clickability.
 */
fun Modifier.pressScale(
    pressedScale: Float = 0.97f,
    onClick: (() -> Unit)? = null
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "press_scale"
    )
    val base = this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
    if (onClick != null) {
        base.clickable(
            interactionSource = interactionSource,
            indication = androidx.compose.material3.ripple(),
            onClick = onClick
        )
    } else {
        base
    }
}

/**
 * Signature Warm Tactile Indie container: crisp espresso outline + hard bottom drop shadow,
 * physically pressing down on tap when [onClick] is provided.
 */
@Composable
fun TactileCard(
    modifier: Modifier = Modifier,
    containerColor: Color = PulseTheme.colors.cardSurface,
    borderColor: Color = PulseTheme.colors.outlineInk,
    borderWidth: Dp = 1.5.dp,
    shadowOffset: Dp = 3.dp,
    cornerRadius: Dp = 18.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val pulseColors = PulseTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressOffset by animateDpAsState(
        targetValue = if (onClick != null && isPressed) (shadowOffset - 1.dp).coerceAtLeast(1.dp) else 0.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "tactile_press_offset"
    )
    val shape = RoundedCornerShape(cornerRadius)

    Box(modifier = modifier, propagateMinConstraints = true) {
        // Hard tactile bottom shadow layer
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(y = shadowOffset)
                .clip(shape)
                .background(pulseColors.shadowInk)
        )
        Surface(
            modifier = Modifier
                .offset(y = pressOffset)
                .then(
                    if (onClick != null) {
                        Modifier.clickable(
                            interactionSource = interactionSource,
                            indication = androidx.compose.material3.ripple(),
                            onClick = onClick
                        )
                    } else Modifier
                ),
            shape = shape,
            color = containerColor,
            border = BorderStroke(borderWidth, borderColor)
        ) {
            Column(content = content)
        }
    }
}

@Composable
fun TactileButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = PulseTheme.colors.yellow,
    contentColor: Color = Color.Unspecified,
    borderColor: Color = PulseTheme.colors.outlineInk,
    borderWidth: Dp = 1.5.dp,
    shadowOffset: Dp = 2.dp,
    cornerRadius: Dp = 12.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
    content: @Composable RowScope.() -> Unit
) {
    val pulseColors = PulseTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressOffset by animateDpAsState(
        targetValue = if (enabled && isPressed) shadowOffset else 0.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "tactile_btn_offset"
    )
    val shape = RoundedCornerShape(cornerRadius)
    val effectiveContainer = if (enabled) containerColor else pulseColors.puttyWell
    val resolvedDefaultContent = if (effectiveContainer.luminance() > 0.36f) {
        pulseColors.inkOnAccent
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val effectiveContent = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant
        contentColor == Color.Unspecified || contentColor == pulseColors.borderInk -> resolvedDefaultContent
        else -> contentColor
    }

    Box(modifier = modifier, propagateMinConstraints = true) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(y = shadowOffset)
                .clip(shape)
                .background(if (enabled) pulseColors.shadowInk else borderColor.copy(alpha = 0.45f))
        )
        Surface(
            modifier = Modifier
                .offset(y = pressOffset)
                .clip(shape)
                .clickable(
                    enabled = enabled,
                    interactionSource = interactionSource,
                    indication = androidx.compose.material3.ripple(),
                    onClick = onClick
                ),
            shape = shape,
            color = effectiveContainer,
            contentColor = effectiveContent,
            border = BorderStroke(borderWidth, if (enabled) borderColor else borderColor.copy(alpha = 0.45f))
        ) {
            Row(
                modifier = Modifier.padding(contentPadding),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                content = content
            )
        }
    }
}

@Composable
fun TactileIconSquare(
    containerColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    cornerRadius: Dp = 12.dp,
    shadowOffset: Dp = 2.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val pulseColors = PulseTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressOffset by animateDpAsState(
        targetValue = if (onClick != null && isPressed) shadowOffset else 0.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "tactile_icon_offset"
    )
    val shape = RoundedCornerShape(cornerRadius)

    Box(modifier = modifier.size(size)) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(y = shadowOffset)
                .clip(shape)
                .background(pulseColors.shadowInk)
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(y = pressOffset)
                .clip(shape)
                .background(containerColor)
                .border(1.5.dp, pulseColors.outlineInk, shape)
                .then(
                    if (onClick != null) {
                        Modifier.clickable(
                            interactionSource = interactionSource,
                            indication = androidx.compose.material3.ripple(),
                            onClick = onClick
                        )
                    } else Modifier
                ),
            contentAlignment = Alignment.Center,
            content = content
        )
    }
}

@Composable
fun AnimatedPulseProgressBar(
    progress: Float,
    color: Color = PulseTheme.colors.coral,
    trackColor: Color = PulseTheme.colors.puttyWell,
    remainingTrackColor: Color? = null,
    height: Dp = 14.dp,
    modifier: Modifier = Modifier
) {
    val pulseColors = PulseTheme.colors
    var target by remember { mutableStateOf(0f) }
    LaunchedEffect(progress) {
        target = progress.coerceIn(0f, 1f)
    }
    val animatedProgress by animateFloatAsState(
        targetValue = target,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "pulse_progress"
    )

    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(shape)
            .background(trackColor)
            .border(1.2.dp, pulseColors.outlineInk, shape)
            .padding(2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .clip(shape)
        ) {
            if (animatedProgress > 0.005f) {
                val fillFraction = animatedProgress.coerceIn(0.02f, 1f)
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fillFraction)
                        .fillMaxHeight()
                        .clip(
                            if (fillFraction >= 0.99f) shape
                            else RoundedCornerShape(topStart = 999.dp, bottomStart = 999.dp)
                        )
                        .background(color)
                        .then(
                            if (fillFraction < 0.99f) {
                                Modifier.border(
                                    width = 1.dp,
                                    color = pulseColors.outlineInk,
                                    shape = RoundedCornerShape(topStart = 999.dp, bottomStart = 999.dp)
                                )
                            } else Modifier
                        )
                )
            }
            if (remainingTrackColor != null && animatedProgress < 0.99f) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(remainingTrackColor)
                )
            }
        }
    }
}

@Composable
fun AnimatedEntrance(
    index: Int = 0,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (index > 0) delay(index * 45L)
        visible = true
    }
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "entrance_alpha"
    )
    val offsetY by animateFloatAsState(
        targetValue = if (visible) 0f else 24f,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "entrance_offset"
    )
    Box(
        modifier = modifier.graphicsLayer {
            this.alpha = alpha
            translationY = offsetY
        }
    ) {
        content()
    }
}

@Composable
fun PulseEmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    primaryActionLabel: String,
    onPrimaryAction: () -> Unit,
    modifier: Modifier = Modifier,
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null,
    @DrawableRes illustrationRes: Int? = null
) {
    val pulseColors = PulseTheme.colors
    TactileCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = pulseColors.cardSurface,
        borderWidth = 2.dp,
        shadowOffset = 3.dp,
        cornerRadius = 20.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (illustrationRes != null) {
                Image(
                    painter = painterResource(id = illustrationRes),
                    contentDescription = title,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(164.dp)
                )
            } else {
                TactileIconSquare(
                    containerColor = pulseColors.yellow,
                    size = 54.dp,
                    cornerRadius = 16.dp,
                    shadowOffset = 2.dp
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = pulseColors.inkOnAccent,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )

            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)
            ) {
                TactileButton(
                    onClick = onPrimaryAction,
                    containerColor = pulseColors.yellow,
                    contentColor = pulseColors.borderInk,
                    borderWidth = 1.8.dp,
                    shadowOffset = 3.dp,
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = primaryActionLabel,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (secondaryActionLabel != null && onSecondaryAction != null) {
                    TactileButton(
                        onClick = onSecondaryAction,
                        containerColor = pulseColors.cardSurface,
                        contentColor = pulseColors.borderInk,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = secondaryActionLabel,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}
