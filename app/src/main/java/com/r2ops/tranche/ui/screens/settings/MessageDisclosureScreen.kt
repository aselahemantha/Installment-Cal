package com.r2ops.tranche.ui.screens.settings

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.r2ops.tranche.ui.components.PulseStackTopBar
import com.r2ops.tranche.ui.components.TactileButton
import com.r2ops.tranche.ui.components.TactileCard
import com.r2ops.tranche.ui.components.TactileIconSquare
import com.r2ops.tranche.ui.theme.PulseTheme
import com.r2ops.tranche.ui.theme.monoTabular

@Composable
fun MessageDisclosureScreen(
    autoDetectionEnabled: Boolean,
    listenerPermissionGranted: Boolean,
    onToggleAutoDetection: (Boolean) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val pulseColors = PulseTheme.colors

    Scaffold(
        containerColor = pulseColors.canvas,
        topBar = {
            PulseStackTopBar(title = "Message Access Disclosure", onBackClick = onBack)
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            TactileCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = pulseColors.sageSoft,
                cornerRadius = 18.dp,
                shadowOffset = 3.dp
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TactileIconSquare(
                        containerColor = pulseColors.sage,
                        size = 44.dp,
                        cornerRadius = 11.dp,
                        shadowOffset = 2.dp
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = pulseColors.inkOnAccent
                        )
                    }
                    Column {
                        Text(
                            text = "Prominent Privacy Disclosure",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "100% On-Device Parsing · Zero Cloud Transmission",
                            style = MaterialTheme.typography.labelSmall.monoTabular(),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            DisclosureItem(
                icon = Icons.Rounded.NotificationsNone,
                iconBg = pulseColors.yellowSoft,
                title = "What Tranche reads",
                body = "When you opt in, our Notification Listener inspects incoming bank/SMS notifications locally to detect installment deductions, new conversions, statements, and payments."
            )

            DisclosureItem(
                icon = Icons.Rounded.Lock,
                iconBg = pulseColors.lavenderSoft,
                title = "How your data is protected",
                body = "All regex matching and amount extraction happen strictly on your phone. Tranche never requests READ_SMS permission, never uploads messages, and stores data in an AES-256 SQLCipher encrypted database."
            )

            TactileCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = pulseColors.cardSurface,
                cornerRadius = 16.dp,
                shadowOffset = 3.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                    ) {
                        Text(
                            text = "Enable Auto-Detection",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (listenerPermissionGranted) {
                                "System notification access is granted."
                            } else {
                                "Requires granting Notification Access in Android Settings."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = autoDetectionEnabled,
                        onCheckedChange = onToggleAutoDetection
                    )
                }
            }

            TactileButton(
                onClick = {
                    onToggleAutoDetection(true)
                    context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                },
                containerColor = pulseColors.yellow,
                contentColor = pulseColors.borderInk,
                cornerRadius = 14.dp,
                shadowOffset = 3.dp,
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Open Android Notification Access",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            TactileButton(
                onClick = onBack,
                containerColor = pulseColors.cardSurface,
                contentColor = pulseColors.borderInk,
                cornerRadius = 14.dp,
                shadowOffset = 2.dp,
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Use Share-to-App Only",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun DisclosureItem(
    icon: ImageVector,
    iconBg: Color,
    title: String,
    body: String
) {
    val pulseColors = PulseTheme.colors
    TactileCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = pulseColors.cardSurface,
        cornerRadius = 16.dp,
        shadowOffset = 2.dp
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            TactileIconSquare(
                containerColor = iconBg,
                size = 38.dp,
                cornerRadius = 10.dp,
                shadowOffset = 1.dp
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = pulseColors.borderInk,
                    modifier = Modifier.size(19.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(text = body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
