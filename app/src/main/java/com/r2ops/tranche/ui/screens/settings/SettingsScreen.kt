package com.r2ops.tranche.ui.screens.settings

import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.airbnb.lottie.LottieProperty
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import com.airbnb.lottie.compose.rememberLottieDynamicProperties
import com.airbnb.lottie.compose.rememberLottieDynamicProperty
import com.r2ops.tranche.R
import com.r2ops.tranche.domain.model.AppThemeMode
import com.r2ops.tranche.domain.model.UserPreferences
import com.r2ops.tranche.ui.components.PulseStackTopBar
import com.r2ops.tranche.ui.components.TactileCard
import com.r2ops.tranche.ui.components.TactileIconSquare
import com.r2ops.tranche.ui.theme.PulseTheme
import com.r2ops.tranche.ui.theme.monoTabular

@Composable
fun SettingsScreen(
    prefs: UserPreferences,
    listenerPermissionGranted: Boolean,
    onBack: () -> Unit,
    onUpdateUserName: (String) -> Unit,
    onUpdateReminderDays: (Int) -> Unit,
    onToggleQuietHours: (Boolean) -> Unit,
    onSendTestReminder: () -> Unit,
    onToggleBiometricLock: (Boolean) -> Unit,
    onToggleFlagSecure: (Boolean) -> Unit,
    onOpenMessageDisclosure: () -> Unit,
    onUpdateThemeMode: (AppThemeMode) -> Unit,
    onUpdateCurrency: (String) -> Unit,
    onToggleDynamicColor: (Boolean) -> Unit,
    onExportCsv: () -> Unit,
    onBackupEncrypted: () -> Unit,
    onRestoreBackup: () -> Unit,
    onReplayOnboarding: () -> Unit,
    onClearAllData: () -> Unit
) {
    val pulseColors = PulseTheme.colors
    var showNameDialog by remember { mutableStateOf(false) }
    var showClearDataDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = pulseColors.canvas,
        topBar = {
            PulseStackTopBar(title = "Settings", onBackClick = onBack)
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Profile Section
            item(key = "profile") {
                SettingsGroup(title = "PROFILE") {
                    SettingsNavRow(
                        icon = Icons.Rounded.Palette,
                        iconBg = pulseColors.yellowSoft,
                        title = "Display Name",
                        subtitle = prefs.userName.ifBlank { "Not set (tap to personalize)" },
                        onClick = { showNameDialog = true }
                    )
                }
            }

            // Reminders Section
            item(key = "reminders") {
                SettingsGroup(title = "REMINDERS & QUIET HOURS") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            TactileIconSquare(
                                containerColor = pulseColors.blueSoft,
                                size = 34.dp,
                                cornerRadius = 9.dp,
                                shadowOffset = 1.dp
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsActive,
                                    contentDescription = null,
                                    tint = pulseColors.borderInk,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "Remind Before Deduction",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${prefs.reminderDaysBefore} days before due date",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { onUpdateReminderDays((prefs.reminderDaysBefore - 1).coerceAtLeast(0)) }
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = "Decrease", tint = pulseColors.borderInk)
                            }
                            Text(
                                text = "${prefs.reminderDaysBefore}d",
                                style = MaterialTheme.typography.titleSmall.monoTabular(),
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(
                                onClick = { onUpdateReminderDays((prefs.reminderDaysBefore + 1).coerceAtMost(14)) }
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Increase", tint = pulseColors.borderInk)
                            }
                        }
                    }
                    HorizontalDivider(color = pulseColors.outlineInk.copy(alpha = 0.35f))
                    SettingsSwitchRow(
                        icon = Icons.Rounded.NotificationsActive,
                        iconBg = pulseColors.lavenderSoft,
                        title = "Quiet Hours (10 PM – 7 AM)",
                        subtitle = "Silence background reminders overnight",
                        checked = prefs.quietHoursEnabled,
                        onCheckedChange = onToggleQuietHours
                    )
                    HorizontalDivider(color = pulseColors.outlineInk.copy(alpha = 0.35f))
                    SettingsNavRow(
                        icon = Icons.Rounded.NotificationsActive,
                        iconBg = pulseColors.yellowSoft,
                        title = "Send Test Reminder",
                        subtitle = "Verify notification channel delivery",
                        onClick = onSendTestReminder
                    )
                }
            }

            // Security & Privacy
            item(key = "security") {
                SettingsGroup(title = "SECURITY & PRIVACY") {
                    SettingsSwitchRow(
                        icon = Icons.Rounded.Fingerprint,
                        iconBg = pulseColors.sageSoft,
                        title = "Biometric / PIN App Lock",
                        subtitle = "Require fingerprint or device PIN on open",
                        checked = prefs.biometricLockEnabled,
                        onCheckedChange = onToggleBiometricLock
                    )
                    HorizontalDivider(color = pulseColors.outlineInk.copy(alpha = 0.35f))
                    SettingsSwitchRow(
                        icon = Icons.Rounded.PrivacyTip,
                        iconBg = pulseColors.peachSoft,
                        title = "Hide Screen in App Switcher",
                        subtitle = "Enable FLAG_SECURE against screenshots",
                        checked = prefs.flagSecureEnabled,
                        onCheckedChange = onToggleFlagSecure
                    )
                }
            }

            // Auto-Detection
            item(key = "detection") {
                SettingsGroup(title = "ON-DEVICE MESSAGE DETECTION") {
                    SettingsNavRow(
                        icon = Icons.Rounded.Sms,
                        iconBg = pulseColors.yellowSoft,
                        title = "Bank Notification Listener",
                        subtitle = if (prefs.autoDetectionEnabled && listenerPermissionGranted) {
                            "Enabled · On-device only"
                        } else if (listenerPermissionGranted) {
                            "Permission granted · Paused in app"
                        } else {
                            "Tap to review prominent disclosure & enable"
                        },
                        onClick = onOpenMessageDisclosure
                    )
                }
            }

            // Appearance
            item(key = "appearance") {
                SettingsGroup(title = "APPEARANCE") {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Theme",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AppThemeMode.entries.forEach { mode ->
                                val selected = prefs.themeMode == mode
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) pulseColors.yellow else pulseColors.puttyWell,
                                    border = BorderStroke(1.2.dp, pulseColors.outlineInk),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onUpdateThemeMode(mode) }
                                ) {
                                    Text(
                                        text = mode.displayName,
                                        style = MaterialTheme.typography.labelMedium.monoTabular(),
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) pulseColors.inkOnAccent else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        HorizontalDivider(color = pulseColors.outlineInk.copy(alpha = 0.35f))
                        SettingsSwitchRow(
                            icon = Icons.Rounded.Palette,
                            iconBg = pulseColors.lavenderSoft,
                            title = "Dynamic Color Accent",
                            subtitle = "Optional system wallpaper adaptation",
                            checked = prefs.dynamicColorEnabled,
                            onCheckedChange = onToggleDynamicColor
                        )
                    }
                    HorizontalDivider(color = pulseColors.outlineInk.copy(alpha = 0.35f))
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Default Currency",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("USD", "LKR", "EUR", "GBP", "INR", "AED", "AUD", "CAD").forEach { code ->
                                val selected = prefs.defaultCurrency == code
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) pulseColors.yellow else pulseColors.puttyWell,
                                    border = BorderStroke(1.2.dp, pulseColors.outlineInk),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onUpdateCurrency(code) }
                                ) {
                                    Text(
                                        text = code,
                                        style = MaterialTheme.typography.labelMedium.monoTabular(),
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) pulseColors.inkOnAccent else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Data & Backup
            item(key = "data") {
                SettingsGroup(title = "DATA & ENCRYPTED BACKUP") {
                    SettingsNavRow(
                        icon = Icons.Rounded.FileDownload,
                        iconBg = pulseColors.blueSoft,
                        title = "Export Plans to CSV",
                        subtitle = "Save spreadsheet summary locally",
                        onClick = onExportCsv
                    )
                    HorizontalDivider(color = pulseColors.outlineInk.copy(alpha = 0.35f))
                    SettingsNavRow(
                        icon = Icons.Rounded.Backup,
                        iconBg = pulseColors.sageSoft,
                        title = "Create Encrypted Local Backup",
                        subtitle = "AES-256-GCM password-protected file",
                        onClick = onBackupEncrypted
                    )
                    HorizontalDivider(color = pulseColors.outlineInk.copy(alpha = 0.35f))
                    SettingsNavRow(
                        icon = Icons.Rounded.Restore,
                        iconBg = pulseColors.lavenderSoft,
                        title = "Restore from Local Backup",
                        subtitle = "Import encrypted .trbak file",
                        onClick = onRestoreBackup
                    )
                    HorizontalDivider(color = pulseColors.outlineInk.copy(alpha = 0.35f))
                    SettingsNavRow(
                        icon = Icons.Rounded.Replay,
                        iconBg = pulseColors.puttyWell,
                        title = "Replay Welcome Onboarding",
                        subtitle = "View privacy & setup overview",
                        onClick = onReplayOnboarding
                    )
                    HorizontalDivider(color = pulseColors.outlineInk.copy(alpha = 0.35f))
                    SettingsNavRow(
                        icon = Icons.Rounded.DeleteSweep,
                        iconBg = pulseColors.coralSoft,
                        title = "Clear All Data",
                        subtitle = "Remove all cards, plans, and detected messages",
                        onClick = { showClearDataDialog = true }
                    )
                }
            }

            item(key = "developer_footer") {
                DeveloperSupportFooter()
            }

            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showNameDialog) {
        var nameInput by remember { mutableStateOf(prefs.userName) }
        AlertDialog(
            onDismissRequest = { showNameDialog = false },
            containerColor = pulseColors.cardSurface,
            title = { Text("Display Name", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    singleLine = true,
                    label = { Text("Your Name") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateUserName(nameInput)
                    showNameDialog = false
                }) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNameDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showClearDataDialog) {
        AlertDialog(
            onDismissRequest = { showClearDataDialog = false },
            containerColor = pulseColors.cardSurface,
            title = { Text("Clear All Data?", fontWeight = FontWeight.Bold) },
            text = {
                Text("This permanently deletes all credit cards, installment plans, schedules, and detected messages from this device.")
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    onClick = {
                        showClearDataDialog = false
                        onClearAllData()
                    }
                ) {
                    Text("Clear Everything")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDataDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun SettingsGroup(
    title: String,
    content: @Composable () -> Unit
) {
    val pulseColors = PulseTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall.monoTabular(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        TactileCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = pulseColors.cardSurface,
            cornerRadius = 18.dp,
            shadowOffset = 3.dp
        ) {
            Column { content() }
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    iconBg: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val pulseColors = PulseTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        ) {
            TactileIconSquare(
                containerColor = iconBg,
                size = 34.dp,
                cornerRadius = 9.dp,
                shadowOffset = 1.dp
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = pulseColors.borderInk,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingsNavRow(
    icon: ImageVector,
    iconBg: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val pulseColors = PulseTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        ) {
            TactileIconSquare(
                containerColor = iconBg,
                size = 34.dp,
                cornerRadius = 9.dp,
                shadowOffset = 1.dp
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = pulseColors.borderInk,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = pulseColors.borderInk,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun DeveloperSupportFooter() {
    val pulseColors = PulseTheme.colors
    val context = LocalContext.current
    val isLight = pulseColors.canvas.luminance() > 0.5f

    val composition by rememberLottieComposition(
        LottieCompositionSpec.RawRes(R.raw.developer_support)
    )
    val lottieProgress = animateLottieCompositionAsState(
        composition = composition,
        iterations = LottieConstants.IterateForever
    )

    val borderInkRgb = Color(0xFF2D2926).toArgb()
    val yellowRgb = pulseColors.yellow.toArgb()
    val cardSurfaceRgb = pulseColors.cardSurface.toArgb()
    val puttyRgb = pulseColors.puttyWell.toArgb()
    val espressoSoftRgb = Color(0xFF3B342E).toArgb()
    val warmTanRgb = Color(0xFFD6CCB8).toArgb()
    val darkCreamRgb = Color(0xFFF5EFE6).toArgb()
    val darkMidGrayRgb = Color(0xFF3E3731).toArgb()
    val darkStrokeRgb = Color(0xFF524942).toArgb()

    val dynamicProperties = rememberLottieDynamicProperties(
        rememberLottieDynamicProperty(
            property = LottieProperty.COLOR,
            keyPath = arrayOf("**")
        ) { frameInfo ->
            val rgb = frameInfo.startValue and 0x00FFFFFF
            val alpha = frameInfo.startValue and 0xFF000000.toInt()
            val mappedRgb = if (isLight) {
                when (rgb) {
                    0x371A45 -> borderInkRgb
                    0x17273A, 0x20272C -> espressoSoftRgb
                    0xD9E0E6, 0xE8EBED -> puttyRgb
                    0xAFB3B7, 0xCCCCCC -> warmTanRgb
                    0xFFFFFF -> cardSurfaceRgb
                    else -> frameInfo.startValue
                }
            } else {
                when (rgb) {
                    0x371A45 -> darkCreamRgb
                    0x17273A, 0x20272C -> yellowRgb
                    0xFFFFFF -> puttyRgb
                    0xD9E0E6, 0xE8EBED -> darkMidGrayRgb
                    0xAFB3B7, 0xCCCCCC -> darkStrokeRgb
                    else -> frameInfo.startValue
                }
            }
            if (mappedRgb == frameInfo.startValue) frameInfo.startValue
            else alpha or (mappedRgb and 0x00FFFFFF)
        }
    )

    val versionLabel = remember(context) {
        val packageInfo = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0)
            }
        }.getOrNull()
        val versionName = packageInfo?.versionName ?: "1.0"
        val versionCode = if (packageInfo != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                packageInfo.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                packageInfo.versionCode.toLong()
            }
        } else 1L
        "Tranche v$versionName ($versionCode)"
    }

    TactileCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = pulseColors.cardSurface,
        cornerRadius = 20.dp,
        shadowOffset = 3.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            LottieAnimation(
                composition = composition,
                progress = { lottieProgress.value },
                dynamicProperties = dynamicProperties,
                modifier = Modifier.size(144.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "MADE WITH PRECISION IN SRI LANKA",
                    style = MaterialTheme.typography.labelSmall.monoTabular().copy(
                        letterSpacing = 1.1.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Icon(
                    imageVector = Icons.Rounded.Favorite,
                    contentDescription = null,
                    tint = pulseColors.coral,
                    modifier = Modifier.size(14.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = pulseColors.puttyWell,
                border = BorderStroke(1.dp, pulseColors.outlineInk)
            ) {
                Text(
                    text = versionLabel,
                    style = MaterialTheme.typography.labelSmall.monoTabular(),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
        }
    }
}
