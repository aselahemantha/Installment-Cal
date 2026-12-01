package com.r2ops.tranche.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.r2ops.tranche.ui.theme.PulseTheme

private val LocalShimmerProgress = compositionLocalOf<State<Float>> { mutableFloatStateOf(0f) }

@Composable
fun ShimmerContainer(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val transition = rememberInfiniteTransition(label = "pulse_shimmer")
    val progress = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1150, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_shimmer_progress"
    )
    CompositionLocalProvider(LocalShimmerProgress provides progress) {
        Box(modifier = modifier) {
            content()
        }
    }
}

@Composable
fun ShimmerBone(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 8.dp
) {
    val isDark = PulseTheme.colors.canvas.luminance() < 0.25f
    val baseColor = if (isDark) Color(0xFF332D28) else Color(0xFFE7DEC9)
    val highlightColor = if (isDark) Color(0xFF4D443B) else Color(0xFFFFFCF5)
    val shimmerProgress = LocalShimmerProgress.current

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .drawBehind {
                val p = shimmerProgress.value
                val band = (size.width * 0.65f).coerceAtLeast(140f)
                val travel = size.width + band * 2f
                val startX = -band + travel * p
                val brush = Brush.linearGradient(
                    colors = listOf(baseColor, highlightColor, baseColor),
                    start = Offset(startX, 0f),
                    end = Offset(startX + band, size.height)
                )
                drawRect(brush = brush)
            }
    )
}

@Composable
fun DashboardLoadingSkeleton(modifier: Modifier = Modifier) {
    val pulseColors = PulseTheme.colors
    ShimmerContainer(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Elevated Status Card Skeleton
            TactileCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = pulseColors.cardSurface,
                borderWidth = 2.dp,
                shadowOffset = 3.dp,
                cornerRadius = 24.dp
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ShimmerBone(modifier = Modifier.size(44.dp), cornerRadius = 12.dp)
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ShimmerBone(
                                modifier = Modifier
                                    .fillMaxWidth(0.55f)
                                    .height(16.dp),
                                cornerRadius = 6.dp
                            )
                            ShimmerBone(
                                modifier = Modifier
                                    .fillMaxWidth(0.38f)
                                    .height(12.dp),
                                cornerRadius = 5.dp
                            )
                        }
                        ShimmerBone(
                            modifier = Modifier.size(width = 74.dp, height = 24.dp),
                            cornerRadius = 999.dp
                        )
                    }

                    ShimmerBone(
                        modifier = Modifier.size(width = 148.dp, height = 30.dp),
                        cornerRadius = 8.dp
                    )

                    ShimmerBone(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp),
                        cornerRadius = 999.dp
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        ShimmerBone(
                            modifier = Modifier.size(width = 120.dp, height = 12.dp),
                            cornerRadius = 6.dp
                        )
                        ShimmerBone(
                            modifier = Modifier.size(width = 92.dp, height = 12.dp),
                            cornerRadius = 6.dp
                        )
                    }
                }
            }

            // 3-Column Tactile Stat Tiles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                repeat(3) {
                    TactileCard(
                        modifier = Modifier.weight(1f),
                        containerColor = pulseColors.cardSurface,
                        borderWidth = 1.6.dp,
                        shadowOffset = 2.dp,
                        cornerRadius = 18.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ShimmerBone(modifier = Modifier.size(28.dp), cornerRadius = 9.dp)
                            ShimmerBone(
                                modifier = Modifier
                                    .fillMaxWidth(0.75f)
                                    .height(18.dp),
                                cornerRadius = 6.dp
                            )
                            ShimmerBone(
                                modifier = Modifier
                                    .fillMaxWidth(0.6f)
                                    .height(10.dp),
                                cornerRadius = 4.dp
                            )
                        }
                    }
                }
            }

            // Per-Card Commitment Card Skeleton
            TactileCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = pulseColors.cardSurface,
                borderWidth = 2.dp,
                shadowOffset = 3.dp,
                cornerRadius = 24.dp
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ShimmerBone(modifier = Modifier.size(width = 148.dp, height = 16.dp))
                            ShimmerBone(modifier = Modifier.size(width = 110.dp, height = 11.dp))
                        }
                        ShimmerBone(
                            modifier = Modifier.size(width = 64.dp, height = 26.dp),
                            cornerRadius = 999.dp
                        )
                    }

                    ShimmerBone(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(16.dp),
                        cornerRadius = 999.dp
                    )

                    repeat(2) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ShimmerBone(modifier = Modifier.size(12.dp), cornerRadius = 4.dp)
                                ShimmerBone(modifier = Modifier.size(width = 112.dp, height = 13.dp))
                            }
                            ShimmerBone(modifier = Modifier.size(width = 58.dp, height = 13.dp))
                        }
                    }
                }
            }

            // Upcoming Deductions Header & 2 Row Skeletons
            ShimmerBone(
                modifier = Modifier.size(width = 170.dp, height = 16.dp),
                cornerRadius = 6.dp
            )

            repeat(2) {
                TactileCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = pulseColors.cardSurface,
                    borderWidth = 1.6.dp,
                    shadowOffset = 2.dp,
                    cornerRadius = 18.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ShimmerBone(modifier = Modifier.size(40.dp), cornerRadius = 11.dp)
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ShimmerBone(
                                modifier = Modifier
                                    .fillMaxWidth(0.6f)
                                    .height(14.dp)
                            )
                            ShimmerBone(
                                modifier = Modifier
                                    .fillMaxWidth(0.42f)
                                    .height(11.dp)
                            )
                        }
                        ShimmerBone(modifier = Modifier.size(width = 64.dp, height = 18.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun PlansLoadingSkeleton(modifier: Modifier = Modifier) {
    val pulseColors = PulseTheme.colors
    ShimmerContainer(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Filter chip strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(78.dp, 96.dp, 74.dp, 86.dp).forEach { w ->
                    ShimmerBone(
                        modifier = Modifier.size(width = w, height = 34.dp),
                        cornerRadius = 12.dp
                    )
                }
            }

            // 3 Plan Card Skeletons matching PlanListCard
            repeat(3) {
                TactileCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = pulseColors.cardSurface,
                    borderWidth = 1.8.dp,
                    shadowOffset = 3.dp,
                    cornerRadius = 20.dp
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ShimmerBone(modifier = Modifier.size(42.dp), cornerRadius = 12.dp)
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ShimmerBone(
                                    modifier = Modifier
                                        .fillMaxWidth(0.65f)
                                        .height(16.dp)
                                )
                                ShimmerBone(
                                    modifier = Modifier
                                        .fillMaxWidth(0.45f)
                                        .height(12.dp)
                                )
                            }
                            ShimmerBone(
                                modifier = Modifier.size(width = 58.dp, height = 24.dp),
                                cornerRadius = 999.dp
                            )
                        }

                        ShimmerBone(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(12.dp),
                            cornerRadius = 999.dp
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            ShimmerBone(modifier = Modifier.size(width = 90.dp, height = 14.dp))
                            ShimmerBone(modifier = Modifier.size(width = 84.dp, height = 14.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CalendarLoadingSkeleton(modifier: Modifier = Modifier) {
    val pulseColors = PulseTheme.colors
    ShimmerContainer(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Monthly Commitment Card Skeleton
            TactileCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = pulseColors.cardSurface,
                borderWidth = 1.8.dp,
                shadowOffset = 3.dp,
                cornerRadius = 22.dp
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            ShimmerBone(modifier = Modifier.size(width = 132.dp, height = 11.dp))
                            ShimmerBone(modifier = Modifier.size(width = 144.dp, height = 28.dp))
                        }
                        ShimmerBone(modifier = Modifier.size(44.dp), cornerRadius = 13.dp)
                    }
                    ShimmerBone(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp),
                        cornerRadius = 999.dp
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        ShimmerBone(modifier = Modifier.size(width = 96.dp, height = 12.dp))
                        ShimmerBone(modifier = Modifier.size(width = 96.dp, height = 12.dp))
                    }
                }
            }

            // Weekly Deduction Window Card Skeleton
            TactileCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = pulseColors.cardSurface,
                borderWidth = 1.8.dp,
                shadowOffset = 3.dp,
                cornerRadius = 22.dp
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    ShimmerBone(modifier = Modifier.size(width = 180.dp, height = 18.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        repeat(7) {
                            ShimmerBone(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(58.dp),
                                cornerRadius = 12.dp
                            )
                        }
                    }
                }
            }

            // 2 Upcoming Schedule Row Card Skeletons
            repeat(2) {
                TactileCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = pulseColors.cardSurface,
                    borderWidth = 1.5.dp,
                    shadowOffset = 2.dp,
                    cornerRadius = 18.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ShimmerBone(modifier = Modifier.size(40.dp), cornerRadius = 11.dp)
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ShimmerBone(
                                modifier = Modifier
                                    .fillMaxWidth(0.58f)
                                    .height(15.dp)
                            )
                            ShimmerBone(
                                modifier = Modifier
                                    .fillMaxWidth(0.40f)
                                    .height(11.dp)
                            )
                        }
                        ShimmerBone(modifier = Modifier.size(width = 64.dp, height = 18.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun InsightsLoadingSkeleton(modifier: Modifier = Modifier) {
    val pulseColors = PulseTheme.colors
    ShimmerContainer(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Freedom Horizon Banner Skeleton
            TactileCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = pulseColors.creamCard,
                cornerRadius = 18.dp,
                shadowOffset = 3.dp
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ShimmerBone(modifier = Modifier.size(42.dp), cornerRadius = 12.dp)
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        ShimmerBone(
                            modifier = Modifier
                                .fillMaxWidth(0.68f)
                                .height(16.dp)
                        )
                        ShimmerBone(
                            modifier = Modifier
                                .fillMaxWidth(0.88f)
                                .height(12.dp)
                        )
                    }
                }
            }

            // 2-Column KPI Tiles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                repeat(2) {
                    TactileCard(
                        modifier = Modifier.weight(1f),
                        containerColor = pulseColors.cardSurface,
                        cornerRadius = 18.dp,
                        shadowOffset = 2.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ShimmerBone(
                                modifier = Modifier
                                    .fillMaxWidth(0.55f)
                                    .height(11.dp)
                            )
                            ShimmerBone(
                                modifier = Modifier
                                    .fillMaxWidth(0.75f)
                                    .height(24.dp)
                            )
                            ShimmerBone(
                                modifier = Modifier
                                    .fillMaxWidth(0.45f)
                                    .height(10.dp)
                            )
                        }
                    }
                }
            }

            // 12-Month Payoff Projection Chart Card Skeleton
            TactileCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = pulseColors.cardSurface,
                cornerRadius = 20.dp,
                shadowOffset = 3.dp
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ShimmerBone(modifier = Modifier.size(width = 160.dp, height = 18.dp))
                        ShimmerBone(
                            modifier = Modifier.size(width = 66.dp, height = 22.dp),
                            cornerRadius = 999.dp
                        )
                    }

                    val barHeights = listOf(84.dp, 68.dp, 92.dp, 58.dp, 74.dp, 46.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        barHeights.forEach { barH ->
                            ShimmerBone(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(barH),
                                cornerRadius = 8.dp
                            )
                        }
                    }
                }
            }

            // Category Breakdown Card Skeleton
            TactileCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = pulseColors.cardSurface,
                cornerRadius = 20.dp,
                shadowOffset = 3.dp
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ShimmerBone(modifier = Modifier.size(width = 148.dp, height = 16.dp))
                    repeat(3) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                ShimmerBone(modifier = Modifier.size(width = 104.dp, height = 12.dp))
                                ShimmerBone(modifier = Modifier.size(width = 48.dp, height = 12.dp))
                            }
                            ShimmerBone(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp),
                                cornerRadius = 999.dp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CardsListLoadingSkeleton(modifier: Modifier = Modifier) {
    val pulseColors = PulseTheme.colors
    ShimmerContainer(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Portfolio Overview Title + Pill
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ShimmerBone(modifier = Modifier.size(width = 176.dp, height = 24.dp))
                ShimmerBone(
                    modifier = Modifier.size(width = 88.dp, height = 22.dp),
                    cornerRadius = 999.dp
                )
            }

            // Aggregate Summary Card Skeleton
            TactileCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = pulseColors.creamCard,
                borderWidth = 2.dp,
                shadowOffset = 3.dp,
                cornerRadius = 18.dp
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        repeat(3) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ShimmerBone(
                                    modifier = Modifier
                                        .fillMaxWidth(0.65f)
                                        .height(10.dp)
                                )
                                ShimmerBone(
                                    modifier = Modifier
                                        .fillMaxWidth(0.85f)
                                        .height(18.dp)
                                )
                            }
                        }
                    }
                    ShimmerBone(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp),
                        cornerRadius = 999.dp
                    )
                }
            }

            // 2 Visual Credit Card Skeletons
            repeat(2) {
                TactileCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1.62f),
                    containerColor = pulseColors.cardSurface,
                    borderWidth = 2.dp,
                    shadowOffset = 3.dp,
                    cornerRadius = 22.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ShimmerBone(modifier = Modifier.size(width = 36.dp, height = 26.dp))
                            ShimmerBone(
                                modifier = Modifier.size(width = 72.dp, height = 22.dp),
                                cornerRadius = 999.dp
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            ShimmerBone(modifier = Modifier.size(width = 160.dp, height = 18.dp))
                            ShimmerBone(modifier = Modifier.size(width = 112.dp, height = 13.dp))
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            ShimmerBone(modifier = Modifier.size(width = 92.dp, height = 14.dp))
                            ShimmerBone(modifier = Modifier.size(width = 92.dp, height = 14.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CardDetailLoadingSkeleton(modifier: Modifier = Modifier) {
    val pulseColors = PulseTheme.colors
    ShimmerContainer(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Card Visual Skeleton
            TactileCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.62f),
                containerColor = pulseColors.cardSurface,
                borderWidth = 2.dp,
                shadowOffset = 3.dp,
                cornerRadius = 22.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        ShimmerBone(modifier = Modifier.size(width = 36.dp, height = 26.dp))
                        ShimmerBone(modifier = Modifier.size(width = 68.dp, height = 20.dp))
                    }
                    ShimmerBone(modifier = Modifier.size(width = 180.dp, height = 20.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        ShimmerBone(modifier = Modifier.size(width = 90.dp, height = 14.dp))
                        ShimmerBone(modifier = Modifier.size(width = 90.dp, height = 14.dp))
                    }
                }
            }

            // 2-Column Quick Stat Cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                repeat(2) {
                    TactileCard(
                        modifier = Modifier.weight(1f),
                        containerColor = pulseColors.cardSurface,
                        cornerRadius = 18.dp,
                        shadowOffset = 2.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ShimmerBone(modifier = Modifier.size(width = 84.dp, height = 11.dp))
                            ShimmerBone(modifier = Modifier.size(width = 104.dp, height = 20.dp))
                        }
                    }
                }
            }

            // Linked Plans Section Header & Rows
            ShimmerBone(modifier = Modifier.size(width = 136.dp, height = 18.dp))
            repeat(2) {
                TactileCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = pulseColors.cardSurface,
                    cornerRadius = 18.dp,
                    shadowOffset = 2.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ShimmerBone(modifier = Modifier.size(40.dp), cornerRadius = 11.dp)
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ShimmerBone(
                                modifier = Modifier
                                    .fillMaxWidth(0.60f)
                                    .height(14.dp)
                            )
                            ShimmerBone(
                                modifier = Modifier
                                    .fillMaxWidth(0.38f)
                                    .height(11.dp)
                            )
                        }
                        ShimmerBone(modifier = Modifier.size(width = 62.dp, height = 18.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun PlanDetailLoadingSkeleton(modifier: Modifier = Modifier) {
    val pulseColors = PulseTheme.colors
    ShimmerContainer(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hero Plan Summary Card Skeleton
            TactileCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = pulseColors.cardSurface,
                cornerRadius = 20.dp,
                shadowOffset = 4.dp
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ShimmerBone(modifier = Modifier.size(46.dp), cornerRadius = 12.dp)
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ShimmerBone(
                                modifier = Modifier
                                    .fillMaxWidth(0.65f)
                                    .height(18.dp)
                            )
                            ShimmerBone(
                                modifier = Modifier
                                    .fillMaxWidth(0.42f)
                                    .height(12.dp)
                            )
                        }
                    }

                    ShimmerBone(modifier = Modifier.size(width = 140.dp, height = 30.dp))

                    ShimmerBone(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp),
                        cornerRadius = 999.dp
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        repeat(3) {
                            ShimmerBone(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp),
                                cornerRadius = 12.dp
                            )
                        }
                    }
                }
            }

            // Schedule Header & 4 Installment Timeline Row Skeletons
            ShimmerBone(modifier = Modifier.size(width = 160.dp, height = 18.dp))
            repeat(4) {
                TactileCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = pulseColors.cardSurface,
                    cornerRadius = 16.dp,
                    shadowOffset = 2.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ShimmerBone(modifier = Modifier.size(30.dp), cornerRadius = 9.dp)
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            ShimmerBone(
                                modifier = Modifier
                                    .fillMaxWidth(0.45f)
                                    .height(14.dp)
                            )
                            ShimmerBone(
                                modifier = Modifier
                                    .fillMaxWidth(0.32f)
                                    .height(11.dp)
                            )
                        }
                        ShimmerBone(modifier = Modifier.size(width = 64.dp, height = 16.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun ReviewQueueLoadingSkeleton(modifier: Modifier = Modifier) {
    val pulseColors = PulseTheme.colors
    ShimmerContainer(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            repeat(3) {
                TactileCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = pulseColors.cardSurface,
                    cornerRadius = 18.dp,
                    shadowOffset = 3.dp
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ShimmerBone(
                                modifier = Modifier.size(width = 110.dp, height = 22.dp),
                                cornerRadius = 999.dp
                            )
                            ShimmerBone(modifier = Modifier.size(width = 74.dp, height = 12.dp))
                        }
                        ShimmerBone(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(13.dp)
                        )
                        ShimmerBone(
                            modifier = Modifier
                                .fillMaxWidth(0.75f)
                                .height(13.dp)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ShimmerBone(
                                modifier = Modifier.size(width = 96.dp, height = 34.dp),
                                cornerRadius = 10.dp
                            )
                            ShimmerBone(
                                modifier = Modifier.size(width = 78.dp, height = 34.dp),
                                cornerRadius = 10.dp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AppStartupShimmer(modifier: Modifier = Modifier) {
    val pulseColors = PulseTheme.colors
    Surface(
        modifier = modifier.fillMaxSize(),
        color = pulseColors.canvas
    ) {
        ShimmerContainer(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                PulseLogo(size = 64.dp)
                Spacer(modifier = Modifier.height(18.dp))
                ShimmerBone(
                    modifier = Modifier
                        .width(120.dp)
                        .height(10.dp),
                    cornerRadius = 999.dp
                )
            }
        }
    }
}
