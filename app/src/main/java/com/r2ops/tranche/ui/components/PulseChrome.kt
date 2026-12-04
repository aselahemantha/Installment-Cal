package com.r2ops.tranche.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r2ops.tranche.R
import com.r2ops.tranche.ui.theme.PulseTheme
import com.r2ops.tranche.ui.util.labelRes

enum class MainTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    DASHBOARD("Board", Icons.Rounded.GridView, Icons.Outlined.GridView),
    PLANS("Plans", Icons.AutoMirrored.Rounded.ViewList, Icons.AutoMirrored.Rounded.ViewList),
    CALENDAR("Cal", Icons.Rounded.CalendarToday, Icons.Outlined.CalendarToday),
    INSIGHTS("Insights", Icons.Rounded.PieChart, Icons.Outlined.PieChart)
}

@Composable
fun PulseTabTopBar(
    greetingLabel: String,
    userName: String,
    pendingReviewCount: Int,
    onProfileClick: () -> Unit,
    onSearchClick: () -> Unit,
    onCardsClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pulseColors = PulseTheme.colors
    val displayName = userName.ifBlank { stringResource(R.string.chrome_overview) }
    val avatarInitial = userName.firstOrNull()?.uppercase() ?: stringResource(R.string.chrome_avatar_fallback)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(pulseColors.canvas.copy(alpha = 0.96f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(64.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onProfileClick)
                    .padding(vertical = 2.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    TactileIconSquare(
                        containerColor = pulseColors.yellow,
                        size = 38.dp,
                        cornerRadius = 11.dp,
                        shadowOffset = 2.dp
                    ) {
                        Text(
                            text = avatarInitial,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = pulseColors.onFabContainer
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .align(Alignment.BottomEnd)
                            .clip(CircleShape)
                            .background(pulseColors.sage)
                            .border(1.5.dp, pulseColors.outlineInk, CircleShape)
                    )
                }

                Column {
                    Text(
                        text = greetingLabel.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            letterSpacing = 0.8.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TactileIconSquare(
                    containerColor = pulseColors.blueSoft,
                    size = 36.dp,
                    cornerRadius = 11.dp,
                    onClick = onSearchClick
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = stringResource(R.string.cd_quick_search),
                        tint = pulseColors.borderInk,
                        modifier = Modifier.size(18.dp)
                    )
                }

                TactileButton(
                    onClick = onCardsClick,
                    modifier = Modifier.height(36.dp),
                    containerColor = pulseColors.lavender,
                    contentColor = pulseColors.inkOnAccent,
                    shadowOffset = 2.dp,
                    cornerRadius = 11.dp,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CreditCard,
                        contentDescription = stringResource(R.string.chrome_cards),
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.chrome_cards),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                TactileIconSquare(
                    containerColor = pulseColors.cardSurface,
                    size = 36.dp,
                    cornerRadius = 11.dp,
                    onClick = onNotificationsClick
                ) {
                    BadgedBox(
                        badge = {
                            if (pendingReviewCount > 0) {
                                Badge(
                                    containerColor = pulseColors.coral,
                                    contentColor = pulseColors.inkOnAccent
                                ) {
                                    Text(
                                        text = pendingReviewCount.toString(),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Notifications,
                            contentDescription = stringResource(R.string.cd_review_queue_alerts),
                            tint = pulseColors.borderInk,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                TactileIconSquare(
                    containerColor = pulseColors.coral,
                    size = 36.dp,
                    cornerRadius = 11.dp,
                    onClick = onSettingsClick
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = stringResource(R.string.cd_settings),
                        tint = pulseColors.inkOnAccent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.5.dp)
                .background(pulseColors.outlineInk.copy(alpha = 0.45f))
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PulseStackTopBar(
    title: String,
    onBackClick: () -> Unit,
    actions: @Composable RowScope.() -> Unit = {}
) {
    val pulseColors = PulseTheme.colors
    Column {
        TopAppBar(
            title = {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            navigationIcon = {
                Box(modifier = Modifier.padding(start = 12.dp, end = 6.dp)) {
                    TactileIconSquare(
                        containerColor = pulseColors.cardSurface,
                        size = 36.dp,
                        cornerRadius = 11.dp,
                        onClick = onBackClick
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_navigate_back),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            },
            actions = actions,
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = pulseColors.canvas.copy(alpha = 0.96f),
                titleContentColor = MaterialTheme.colorScheme.onSurface
            )
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.5.dp)
                .background(pulseColors.outlineInk.copy(alpha = 0.45f))
        )
    }
}

/**
 * Floating Warm Tactile Indie Dock matching the reference mockups.
 */
@Composable
fun PulseBottomNavBar(
    currentTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val pulseColors = PulseTheme.colors
    val dockShape = RoundedCornerShape(24.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(modifier = Modifier.widthIn(max = 380.dp).fillMaxWidth()) {
            // Hard bottom tactile dock shadow
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(y = 4.dp)
                    .clip(dockShape)
                    .background(pulseColors.shadowInk)
            )
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = dockShape,
                color = pulseColors.cardSurface,
                border = BorderStroke(2.dp, pulseColors.outlineInk)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MainTab.entries.forEach { tab ->
                        val selected = tab == currentTab
                        val itemBg by animateColorAsState(
                            targetValue = if (selected) pulseColors.yellow else Color.Transparent,
                            animationSpec = tween(110),
                            label = "dock_tab_bg"
                        )
                        val tabShape = RoundedCornerShape(16.dp)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 3.dp)
                        ) {
                            if (selected) {
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .offset(y = 2.dp)
                                        .clip(tabShape)
                                        .background(pulseColors.shadowInk)
                                )
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(tabShape)
                                    .background(itemBg)
                                    .then(
                                        if (selected) {
                                            Modifier.border(1.5.dp, pulseColors.outlineInk, tabShape)
                                        } else Modifier
                                    )
                                    .clickable { onSelectTab(tab) }
                                    .padding(vertical = 7.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                val tabTitle = stringResource(tab.labelRes())
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tabTitle,
                                    tint = if (selected) pulseColors.onFabContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = tabTitle,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) pulseColors.onFabContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PulseAddPlanFab(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pulseColors = PulseTheme.colors
    TactileButton(
        onClick = onClick,
        modifier = modifier,
        containerColor = pulseColors.yellow,
        contentColor = pulseColors.onFabContainer,
        borderWidth = 2.dp,
        shadowOffset = 3.dp,
        cornerRadius = 16.dp,
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Add,
            contentDescription = null,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = stringResource(R.string.chrome_add_plan),
            style = MaterialTheme.typography.labelLarge
        )
    }
}
