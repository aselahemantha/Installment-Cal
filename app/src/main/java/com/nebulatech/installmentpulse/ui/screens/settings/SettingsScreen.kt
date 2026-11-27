package com.nebulatech.installmentpulse.ui.screens.settings

import android.os.Build
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.DeleteSweep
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
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nebulatech.installmentpulse.domain.model.AppThemeMode
import com.nebulatech.installmentpulse.domain.model.UserPreferences
import com.nebulatech.installmentpulse.ui.components.PulseStackTopBar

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
    var showNameDialog by remember { mutableStateOf(false) }
    var showClearDataDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            PulseStackTopBar(title = "Settings", onBackClick = onBack)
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
            // Profile Section
            SettingsGroup(title = "Profile") {
                SettingsNavRow(
                    icon = Icons.Rounded.Palette,
                    title = "Display Name",
                    subtitle = prefs.userName.ifBlank { "Not set (tap to personalize)" },
                    onClick = { showNameDialog = true }
                )
            }

            // Reminders Section
            SettingsGroup(title = "Reminders & Quiet Hours") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text("Remind Before Deduction", style = MaterialTheme.typography.titleSmall)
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
                            Icon(Icons.Rounded.Remove, contentDescription = "Decrease")
                        }
                        Text(
                            text = "${prefs.reminderDaysBefore}d",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(
                            onClick = { onUpdateReminderDays((prefs.reminderDaysBefore + 1).coerceAtMost(14)) }
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Increase")
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainerHigh)
                SettingsSwitchRow(
                    icon = Icons.Rounded.NotificationsActive,
                    title = "Quiet Hours (10 PM – 7 AM)",
                    subtitle = "Silence background reminders overnight",
                    checked = prefs.quietHoursEnabled,
                    onCheckedChange = onToggleQuietHours
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainerHigh)
                SettingsNavRow(
                    icon = Icons.Rounded.NotificationsActive,
                    title = "Send Test Reminder",
                    subtitle = "Verify notification channel delivery",
                    onClick = onSendTestReminder
                )
            }

            // Security & Privacy
            SettingsGroup(title = "Security & Privacy") {
                SettingsSwitchRow(
                    icon = Icons.Rounded.Fingerprint,
                    title = "Biometric / PIN App Lock",
                    subtitle = "Require fingerprint or device PIN on open",
                    checked = prefs.biometricLockEnabled,
                    onCheckedChange = onToggleBiometricLock
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainerHigh)
                SettingsSwitchRow(
                    icon = Icons.Rounded.PrivacyTip,
                    title = "Hide Screen in App Switcher",
                    subtitle = "Enable FLAG_SECURE against screenshots",
                    checked = prefs.flagSecureEnabled,
                    onCheckedChange = onToggleFlagSecure
                )
            }

            // Auto-Detection
            SettingsGroup(title = "On-Device Message Detection") {
                SettingsNavRow(
                    icon = Icons.Rounded.Sms,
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

            // Appearance
            SettingsGroup(title = "Appearance") {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Theme", style = MaterialTheme.typography.titleSmall)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = prefs.themeMode == mode,
                                onClick = { onUpdateThemeMode(mode) },
                                label = { Text(mode.displayName) }
                            )
                        }
                    }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainerHigh)
                    SettingsSwitchRow(
                        icon = Icons.Rounded.Palette,
                        title = "Material You Dynamic Color",
                        subtitle = "Adapt palette to device wallpaper",
                        checked = prefs.dynamicColorEnabled,
                        onCheckedChange = onToggleDynamicColor
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainerHigh)
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Default Currency", style = MaterialTheme.typography.titleSmall)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("USD", "LKR", "EUR", "GBP", "INR", "AED", "AUD", "CAD").forEach { code ->
                            FilterChip(
                                selected = prefs.defaultCurrency == code,
                                onClick = { onUpdateCurrency(code) },
                                label = { Text(code) }
                            )
                        }
                    }
                }
            }

            // Data & Backup
            SettingsGroup(title = "Data & Encrypted Backup") {
                SettingsNavRow(
                    icon = Icons.Rounded.FileDownload,
                    title = "Export Plans to CSV",
                    subtitle = "Save spreadsheet summary locally",
                    onClick = onExportCsv
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainerHigh)
                SettingsNavRow(
                    icon = Icons.Rounded.Backup,
                    title = "Create Encrypted Local Backup",
                    subtitle = "AES-256-GCM password-protected file",
                    onClick = onBackupEncrypted
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainerHigh)
                SettingsNavRow(
                    icon = Icons.Rounded.Restore,
                    title = "Restore from Local Backup",
                    subtitle = "Import encrypted .ipbak file",
                    onClick = onRestoreBackup
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainerHigh)
                SettingsNavRow(
                    icon = Icons.Rounded.Replay,
                    title = "Replay Welcome Onboarding",
                    subtitle = "View privacy & setup overview",
                    onClick = onReplayOnboarding
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainerHigh)
                SettingsNavRow(
                    icon = Icons.Rounded.DeleteSweep,
                    title = "Clear All Data",
                    subtitle = "Remove all cards, plans, and detected messages",
                    onClick = { showClearDataDialog = true }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showNameDialog) {
        var nameInput by remember { mutableStateOf(prefs.userName) }
        AlertDialog(
            onDismissRequest = { showNameDialog = false },
            title = { Text("Display Name") },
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
            title = { Text("Clear All Data?") },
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
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shadowElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column { content() }
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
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
            modifier = Modifier.weight(1f).padding(end = 8.dp)
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column {
                Text(text = title, style = MaterialTheme.typography.titleSmall)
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
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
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
            modifier = Modifier.weight(1f).padding(end = 8.dp)
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column {
                Text(text = title, style = MaterialTheme.typography.titleSmall)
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
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
}
