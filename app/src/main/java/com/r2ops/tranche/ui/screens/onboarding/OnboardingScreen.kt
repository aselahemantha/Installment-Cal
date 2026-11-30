package com.r2ops.tranche.ui.screens.onboarding

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r2ops.tranche.R
import com.r2ops.tranche.ui.components.AnimatedEntrance
import com.r2ops.tranche.ui.components.TactileButton
import com.r2ops.tranche.ui.components.TactileCard
import com.r2ops.tranche.ui.theme.PulseTheme
import com.r2ops.tranche.ui.theme.monoTabular

private data class IntroFeatureSpec(
    @param:DrawableRes val imageRes: Int,
    val title: String,
    val description: String
)

@Composable
fun OnboardingScreen(
    onGetStarted: () -> Unit,
    onRestoreBackupClick: () -> Unit
) {
    val pulseColors = PulseTheme.colors
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        onGetStarted()
    }

    val features = remember {
        listOf(
            IntroFeatureSpec(
                imageRes = R.drawable.intro_sms_detection,
                title = "Automatic SMS Detection",
                description = "Extract plans instantly without bank credentials"
            ),
            IntroFeatureSpec(
                imageRes = R.drawable.intro_payoff_timeline,
                title = "Visual Payoff Timelines",
                description = "Modular pulse progress for each billing cycle"
            ),
            IntroFeatureSpec(
                imageRes = R.drawable.intro_privacy,
                title = "100% On-Device Privacy",
                description = "Offline storage, zero remote analytics tracking"
            )
        )
    }

    // null shows the hero overview (with indicator 0 active); 0..2 spotlights a feature card
    var selectedFeatureIndex by remember { mutableStateOf<Int?>(null) }
    val activeDotIndex = selectedFeatureIndex ?: 0
    val heroDrawable = selectedFeatureIndex?.let { features[it].imageRes } ?: R.drawable.intro_hero

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = pulseColors.canvas
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Bar: 3-step indicator + SKIP button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(3) { index ->
                        val isActive = index == activeDotIndex
                        val dotWidth by animateDpAsState(
                            targetValue = if (isActive) 30.dp else 10.dp,
                            animationSpec = tween(durationMillis = 240),
                            label = "intro_dot_width"
                        )
                        val dotShape = RoundedCornerShape(999.dp)
                        Box(
                            modifier = Modifier
                                .height(11.dp)
                                .width(dotWidth)
                        ) {
                            if (isActive) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .offset(y = 1.5.dp)
                                        .clip(dotShape)
                                        .background(pulseColors.borderInk)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(dotShape)
                                    .background(if (isActive) pulseColors.yellow else pulseColors.cardSurface)
                                    .border(1.5.dp, pulseColors.borderInk, dotShape)
                                    .clickable {
                                        selectedFeatureIndex = when (index) {
                                            0 -> if (selectedFeatureIndex == 0) null else 0
                                            else -> if (selectedFeatureIndex == index) null else index
                                        }
                                    }
                            )
                        }
                    }
                }

                TactileButton(
                    onClick = onGetStarted,
                    containerColor = pulseColors.cardSurface,
                    contentColor = pulseColors.borderInk,
                    cornerRadius = 10.dp,
                    shadowOffset = 2.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "SKIP",
                        style = MaterialTheme.typography.labelSmall.monoTabular().copy(letterSpacing = 1.sp),
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Hero Illustration
            AnimatedEntrance(
                index = 0,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = heroDrawable,
                        contentAlignment = Alignment.Center,
                        transitionSpec = {
                            fadeIn(tween(220)) togetherWith fadeOut(tween(180))
                        },
                        label = "intro_hero_anim"
                    ) { drawableId ->
                        Image(
                            painter = painterResource(id = drawableId),
                            contentDescription = "Tranche walkthrough illustration",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size(228.dp)
                                .clickable(enabled = selectedFeatureIndex != null) {
                                    selectedFeatureIndex = null
                                }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Headline & Subtitle
            AnimatedEntrance(index = 1) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Master Every Split.",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Feel Every Pulse.",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontStyle = FontStyle.Italic
                        ),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Track all your credit card installment plans in one private, tactile dashboard. Zero surprises, effortless monthly statements.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // 3 Tactile Feature Cards
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                features.forEachIndexed { idx, spec ->
                    AnimatedEntrance(index = idx + 2) {
                        IntroFeatureCard(
                            imageRes = spec.imageRes,
                            title = spec.title,
                            description = spec.description,
                            isSelected = selectedFeatureIndex == idx,
                            onClick = {
                                selectedFeatureIndex = if (selectedFeatureIndex == idx) null else idx
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f, fill = true))
            Spacer(modifier = Modifier.height(20.dp))

            // Bottom Primary CTA & Restore Backup Link
            AnimatedEntrance(index = 5) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    TactileButton(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onGetStarted()
                            }
                        },
                        containerColor = pulseColors.yellow,
                        contentColor = pulseColors.borderInk,
                        cornerRadius = 14.dp,
                        borderWidth = 1.8.dp,
                        shadowOffset = 4.dp,
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 15.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Get Started",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "Already tracking? Restore backup",
                        style = MaterialTheme.typography.labelMedium.monoTabular().copy(
                            textDecoration = TextDecoration.Underline
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onRestoreBackupClick)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    )

                    Spacer(modifier = Modifier.height(6.dp))
                }
            }
        }
    }
}

@Composable
private fun IntroFeatureCard(
    @DrawableRes imageRes: Int,
    title: String,
    description: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val pulseColors = PulseTheme.colors
    TactileCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = if (isSelected) pulseColors.yellowHighlight else pulseColors.cardSurface,
        cornerRadius = 18.dp,
        borderWidth = 1.5.dp,
        shadowOffset = 3.dp,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(pulseColors.cardSurface)
                    .border(1.5.dp, pulseColors.borderInk, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = imageRes),
                    contentDescription = title,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(3.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
