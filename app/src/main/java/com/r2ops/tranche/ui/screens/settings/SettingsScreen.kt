package com.r2ops.tranche.ui.screens.settings

import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Schedule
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToLong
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
import com.r2ops.tranche.domain.util.Formatters
import com.r2ops.tranche.ui.components.PulseStackTopBar
import com.r2ops.tranche.ui.components.TactileCard
import com.r2ops.tranche.ui.components.TactileColorPickerDialog
import com.r2ops.tranche.ui.components.TactileIconSquare
import com.r2ops.tranche.ui.theme.AppColorPresets
import com.r2ops.tranche.ui.util.appAccentLabelRes
import com.r2ops.tranche.ui.util.labelRes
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
    onUpdateQuietHoursRange: (Int, Int) -> Unit,
    onSendTestReminder: () -> Unit,
    onToggleBiometricLock: (Boolean) -> Unit,
    onToggleFlagSecure: (Boolean) -> Unit,
    onOpenMessageDisclosure: () -> Unit,
    onOpenParserTemplates: () -> Unit = {},
    onUpdateThemeMode: (AppThemeMode) -> Unit,
    onUpdateAppAccent: (Int?) -> Unit,
    onUpdateMonthlyBudgetCap: (Long?) -> Unit,
    onUpdateCurrency: (String) -> Unit,
    onToggleDynamicColor: (Boolean) -> Unit,
    onExportCsv: () -> Unit,
    onExportIcs: () -> Unit = {},
    onExportPdf: () -> Unit = {},
    onBackupEncrypted: () -> Unit,
    onRestoreBackup: () -> Unit,
    onPickAutoBackupFolder: () -> Unit = {},
    onToggleAutoBackup: (Boolean) -> Unit = {},
    onRunAutoBackupNow: () -> Unit = {},
    onReplayOnboarding: () -> Unit,
    onClearAllData: () -> Unit
) {
    val pulseColors = PulseTheme.colors
    var showNameDialog by remember { mutableStateOf(false) }
    var showBudgetCapDialog by remember { mutableStateOf(false) }
    var showQuietHoursDialog by remember { mutableStateOf(false) }
    var showClearDataDialog by remember { mutableStateOf(false) }
    var showAccentPickerDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = pulseColors.canvas,
        topBar = {
            PulseStackTopBar(title = stringResource(R.string.settings_title), onBackClick = onBack)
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
                SettingsGroup(title = stringResource(R.string.settings_section_profile)) {
                    SettingsNavRow(
                        icon = Icons.Rounded.Palette,
                        iconBg = pulseColors.yellowSoft,
                        title = stringResource(R.string.settings_display_name),
                        subtitle = prefs.userName.ifBlank { stringResource(R.string.settings_display_name_empty) },
                        onClick = { showNameDialog = true }
                    )
                }
            }

            // Budget & Safe-Spend Cap
            item(key = "budget") {
                SettingsGroup(title = stringResource(R.string.settings_section_budget)) {
                    SettingsNavRow(
                        icon = Icons.Rounded.Calculate,
                        iconBg = pulseColors.sageSoft,
                        title = stringResource(R.string.settings_monthly_cap_title),
                        subtitle = prefs.monthlyBudgetCapCents?.let { cap ->
                            stringResource(
                                R.string.settings_monthly_cap_value,
                                Formatters.formatMoney(cap, prefs.defaultCurrency, showCents = false)
                            )
                        } ?: stringResource(R.string.settings_monthly_cap_empty),
                        onClick = { showBudgetCapDialog = true }
                    )
                }
            }

            // Reminders Section
            item(key = "reminders") {
                SettingsGroup(title = stringResource(R.string.settings_section_reminders)) {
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
                                    text = stringResource(R.string.settings_remind_before),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = stringResource(R.string.settings_remind_days_subtitle, prefs.reminderDaysBefore),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { onUpdateReminderDays((prefs.reminderDaysBefore - 1).coerceAtLeast(0)) }
                            ) {
                                Icon(
                                    Icons.Rounded.Remove,
                                    contentDescription = stringResource(R.string.cd_decrease),
                                    tint = pulseColors.borderInk
                                )
                            }
                            Text(
                                text = stringResource(R.string.settings_days_short, prefs.reminderDaysBefore),
                                style = MaterialTheme.typography.titleSmall.monoTabular(),
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(
                                onClick = { onUpdateReminderDays((prefs.reminderDaysBefore + 1).coerceAtMost(14)) }
                            ) {
                                Icon(
                                    Icons.Rounded.Add,
                                    contentDescription = stringResource(R.string.cd_increase),
                                    tint = pulseColors.borderInk
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = pulseColors.outlineInk.copy(alpha = 0.35f))
                    val quietStartLabel = Formatters.formatHourOfDay(prefs.quietStartHour)
                    val quietEndLabel = Formatters.formatHourOfDay(prefs.quietEndHour)
                    SettingsSwitchRow(
                        icon = Icons.Rounded.NotificationsActive,
                        iconBg = pulseColors.lavenderSoft,
                        title = stringResource(R.string.settings_quiet_hours_range, quietStartLabel, quietEndLabel),
                        subtitle = stringResource(R.string.settings_quiet_hours_subtitle),
                        checked = prefs.quietHoursEnabled,
                        onCheckedChange = onToggleQuietHours
                    )
                    if (prefs.quietHoursEnabled) {
                        HorizontalDivider(color = pulseColors.outlineInk.copy(alpha = 0.35f))
                        SettingsNavRow(
                            icon = Icons.Rounded.Schedule,
                            iconBg = pulseColors.lavenderSoft,
                            title = stringResource(R.string.settings_quiet_hours_window_title),
                            subtitle = stringResource(
                                R.string.settings_quiet_hours_window_subtitle,
                                quietStartLabel,
                                quietEndLabel
                            ),
                            onClick = { showQuietHoursDialog = true }
                        )
                    }
                    HorizontalDivider(color = pulseColors.outlineInk.copy(alpha = 0.35f))
                    SettingsNavRow(
                        icon = Icons.Rounded.NotificationsActive,
                        iconBg = pulseColors.yellowSoft,
                        title = stringResource(R.string.settings_test_reminder),
                        subtitle = stringResource(R.string.settings_test_reminder_subtitle),
                        onClick = onSendTestReminder
                    )
                }
            }

            // Security & Privacy
            item(key = "security") {
                SettingsGroup(title = stringResource(R.string.settings_section_security)) {
                    SettingsSwitchRow(
                        icon = Icons.Rounded.Fingerprint,
                        iconBg = pulseColors.sageSoft,
                        title = stringResource(R.string.settings_app_lock),
                        subtitle = stringResource(R.string.settings_app_lock_subtitle),
                        checked = prefs.biometricLockEnabled,
                        onCheckedChange = onToggleBiometricLock
                    )
                    HorizontalDivider(color = pulseColors.outlineInk.copy(alpha = 0.35f))
                    SettingsSwitchRow(
                        icon = Icons.Rounded.PrivacyTip,
                        iconBg = pulseColors.peachSoft,
                        title = stringResource(R.string.settings_flag_secure),
                        subtitle = stringResource(R.string.settings_flag_secure_subtitle),
                        checked = prefs.flagSecureEnabled,
                        onCheckedChange = onToggleFlagSecure
                    )
                }
            }

            // Auto-Detection
            item(key = "detection") {
                SettingsGroup(title = stringResource(R.string.settings_section_detection)) {
                    SettingsNavRow(
                        icon = Icons.Rounded.Sms,
                        iconBg = pulseColors.yellowSoft,
                        title = stringResource(R.string.settings_listener_title),
                        subtitle = stringResource(
                            if (prefs.autoDetectionEnabled && listenerPermissionGranted) {
                                R.string.settings_listener_enabled
                            } else if (listenerPermissionGranted) {
                                R.string.settings_listener_paused
                            } else {
                                R.string.settings_listener_disabled
                            }
                        ),
                        onClick = onOpenMessageDisclosure
                    )
                    HorizontalDivider(color = pulseColors.outlineInk.copy(alpha = 0.35f))
                    SettingsNavRow(
                        icon = Icons.Rounded.Code,
                        iconBg = pulseColors.lavenderSoft,
                        title = stringResource(R.string.settings_parser_manager_title),
                        subtitle = stringResource(R.string.settings_parser_manager_subtitle),
                        onClick = onOpenParserTemplates
                    )
                }
            }

            // Appearance
            item(key = "appearance") {
                SettingsGroup(title = stringResource(R.string.settings_section_appearance)) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.settings_theme),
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
                                        text = stringResource(mode.labelRes()),
                                        style = MaterialTheme.typography.labelMedium.monoTabular(),
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) pulseColors.onFabContainer else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = pulseColors.outlineInk.copy(alpha = 0.35f))
                    // App Accent Color Swatches + Custom Color Picker
                    val activeAccent = prefs.appAccentArgb ?: AppColorPresets.Butter.argb
                    val isCustomAccent = prefs.appAccentArgb != null &&
                        AppColorPresets.all.none { it.argb == prefs.appAccentArgb }
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = stringResource(R.string.settings_app_accent_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = stringResource(
                                        if (prefs.dynamicColorEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                            R.string.settings_app_accent_dynamic_on
                                        } else {
                                            R.string.settings_app_accent_subtitle
                                        }
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (prefs.appAccentArgb != null) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = pulseColors.puttyWell,
                                    border = BorderStroke(1.2.dp, pulseColors.outlineInk),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable { onUpdateAppAccent(null) }
                                ) {
                                    Text(
                                        text = stringResource(R.string.action_reset),
                                        style = MaterialTheme.typography.labelSmall.monoTabular(),
                                        fontWeight = FontWeight.Bold,
                                        color = pulseColors.borderInk,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AppColorPresets.all.forEach { preset ->
                                val selected = if (prefs.appAccentArgb == null) {
                                    preset.argb == AppColorPresets.Butter.argb
                                } else {
                                    preset.argb == prefs.appAccentArgb
                                }
                                val presetColor = Color(preset.argb)
                                val checkInk = if (presetColor.luminance() > 0.36f) {
                                    Color(0xFF1A1614)
                                } else {
                                    Color.White
                                }
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(presetColor)
                                        .border(
                                            width = if (selected) 2.5.dp else 1.5.dp,
                                            color = if (selected) pulseColors.borderInk else pulseColors.outlineInk,
                                            shape = CircleShape
                                        )
                                        .clickable {
                                            val target = if (preset.argb == AppColorPresets.Butter.argb) null else preset.argb
                                            onUpdateAppAccent(target)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = stringResource(appAccentLabelRes(preset.name)),
                                            tint = checkInk,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }

                            val customColor = Color(activeAccent)
                            val customIconTint = if (isCustomAccent) {
                                if (customColor.luminance() > 0.36f) Color(0xFF1A1614) else Color.White
                            } else {
                                pulseColors.borderInk
                            }
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(if (isCustomAccent) customColor else pulseColors.puttyWell)
                                    .border(
                                        width = if (isCustomAccent) 2.5.dp else 1.5.dp,
                                        color = if (isCustomAccent) pulseColors.borderInk else pulseColors.outlineInk,
                                        shape = CircleShape
                                    )
                                    .clickable { showAccentPickerDialog = true },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Palette,
                                    contentDescription = stringResource(R.string.cd_custom_accent_color),
                                    tint = customIconTint,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        HorizontalDivider(color = pulseColors.outlineInk.copy(alpha = 0.35f))
                        SettingsSwitchRow(
                            icon = Icons.Rounded.Palette,
                            iconBg = pulseColors.lavenderSoft,
                            title = stringResource(R.string.settings_dynamic_color),
                            subtitle = stringResource(R.string.settings_dynamic_color_subtitle),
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
                            text = stringResource(R.string.settings_default_currency),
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
                                        color = if (selected) pulseColors.onFabContainer else MaterialTheme.colorScheme.onSurface,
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
                SettingsGroup(title = stringResource(R.string.settings_section_data)) {
                    SettingsNavRow(
                        icon = Icons.Rounded.FileDownload,
                        iconBg = pulseColors.blueSoft,
                        title = stringResource(R.string.settings_export_csv),
                        subtitle = stringResource(R.string.settings_export_csv_subtitle),
                        onClick = onExportCsv
                    )
                    HorizontalDivider(color = pulseColors.outlineInk.copy(alpha = 0.35f))
                    SettingsNavRow(
                        icon = Icons.Rounded.Event,
                        iconBg = pulseColors.yellowSoft,
                        title = stringResource(R.string.settings_export_ics),
                        subtitle = stringResource(R.string.settings_export_ics_subtitle),
                        onClick = onExportIcs
                    )
                    HorizontalDivider(color = pulseColors.outlineInk.copy(alpha = 0.35f))
                    SettingsNavRow(
                        icon = Icons.Rounded.PictureAsPdf,
                        iconBg = pulseColors.peachSoft,
                        title = stringResource(R.string.settings_export_pdf),
                        subtitle = stringResource(R.string.settings_export_pdf_subtitle),
                        onClick = onExportPdf
                    )
                    HorizontalDivider(color = pulseColors.outlineInk.copy(alpha = 0.35f))
                    val hasFolder = !prefs.autoBackupTreeUri.isNullOrBlank()
                    val lastRunLabel = prefs.autoBackupLastRunEpochMs?.let { ms ->
                        val ts = Formatters.formatTimestamp(java.time.Instant.ofEpochMilli(ms))
                        val status = prefs.autoBackupLastStatus ?: "OK"
                        "$ts ($status)"
                    } ?: stringResource(R.string.settings_auto_backup_never)
                    if (hasFolder) {
                        SettingsSwitchRow(
                            icon = Icons.Rounded.FolderOpen,
                            iconBg = pulseColors.sageSoft,
                            title = stringResource(R.string.settings_auto_backup_title),
                            subtitle = stringResource(
                                R.string.settings_auto_backup_status,
                                prefs.autoBackupFolderLabel ?: "Folder",
                                lastRunLabel
                            ),
                            checked = prefs.autoBackupEnabled,
                            onCheckedChange = onToggleAutoBackup
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 58.dp, end = 14.dp, bottom = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TextButton(onClick = onRunAutoBackupNow, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)) {
                                Text(stringResource(R.string.settings_auto_backup_run_now), fontWeight = FontWeight.Bold)
                            }
                            TextButton(onClick = onPickAutoBackupFolder, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)) {
                                Text(stringResource(R.string.settings_auto_backup_change_folder))
                            }
                        }
                    } else {
                        SettingsNavRow(
                            icon = Icons.Rounded.FolderOpen,
                            iconBg = pulseColors.sageSoft,
                            title = stringResource(R.string.settings_auto_backup_title),
                            subtitle = stringResource(R.string.settings_auto_backup_unconfigured),
                            onClick = onPickAutoBackupFolder
                        )
                    }
                    HorizontalDivider(color = pulseColors.outlineInk.copy(alpha = 0.35f))
                    SettingsNavRow(
                        icon = Icons.Rounded.Backup,
                        iconBg = pulseColors.sageSoft,
                        title = stringResource(R.string.settings_create_backup),
                        subtitle = stringResource(R.string.settings_create_backup_subtitle),
                        onClick = onBackupEncrypted
                    )
                    HorizontalDivider(color = pulseColors.outlineInk.copy(alpha = 0.35f))
                    SettingsNavRow(
                        icon = Icons.Rounded.Restore,
                        iconBg = pulseColors.lavenderSoft,
                        title = stringResource(R.string.settings_restore_backup),
                        subtitle = stringResource(R.string.settings_restore_backup_subtitle),
                        onClick = onRestoreBackup
                    )
                    HorizontalDivider(color = pulseColors.outlineInk.copy(alpha = 0.35f))
                    SettingsNavRow(
                        icon = Icons.Rounded.Replay,
                        iconBg = pulseColors.puttyWell,
                        title = stringResource(R.string.settings_replay_onboarding),
                        subtitle = stringResource(R.string.settings_replay_onboarding_subtitle),
                        onClick = onReplayOnboarding
                    )
                    HorizontalDivider(color = pulseColors.outlineInk.copy(alpha = 0.35f))
                    SettingsNavRow(
                        icon = Icons.Rounded.DeleteSweep,
                        iconBg = pulseColors.coralSoft,
                        title = stringResource(R.string.settings_clear_all),
                        subtitle = stringResource(R.string.settings_clear_all_subtitle),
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
            title = { Text(stringResource(R.string.settings_display_name), fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    singleLine = true,
                    label = { Text(stringResource(R.string.settings_your_name_label)) },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateUserName(nameInput)
                    showNameDialog = false
                }) {
                    Text(stringResource(R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showNameDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    if (showBudgetCapDialog) {
        var capInput by remember(prefs.monthlyBudgetCapCents) {
            mutableStateOf(
                prefs.monthlyBudgetCapCents?.let { (it / 100L).toString() }.orEmpty()
            )
        }
        AlertDialog(
            onDismissRequest = { showBudgetCapDialog = false },
            containerColor = pulseColors.cardSurface,
            title = { Text(stringResource(R.string.settings_monthly_cap_dialog_title), fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.settings_monthly_cap_dialog_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = capInput,
                        onValueChange = { capInput = it },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        label = {
                            Text(stringResource(R.string.settings_monthly_cap_field_label, prefs.defaultCurrency))
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (prefs.monthlyBudgetCapCents != null) {
                        TextButton(
                            onClick = {
                                onUpdateMonthlyBudgetCap(null)
                                showBudgetCapDialog = false
                            },
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.action_clear_cap),
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val capCents = capInput.toDoubleOrNull()
                        ?.takeIf { it > 0.0 }
                        ?.let { (it * 100.0).roundToLong() }
                    onUpdateMonthlyBudgetCap(capCents)
                    showBudgetCapDialog = false
                }) {
                    Text(stringResource(R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showBudgetCapDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    if (showQuietHoursDialog) {
        var startHour by remember(prefs.quietStartHour) { mutableStateOf(prefs.quietStartHour) }
        var endHour by remember(prefs.quietEndHour) { mutableStateOf(prefs.quietEndHour) }
        val isInvalidRange = startHour == endHour
        val durationHours = if (startHour < endHour) endHour - startHour else (24 - startHour) + endHour
        val presets = listOf(22 to 7, 23 to 8, 21 to 6)

        AlertDialog(
            onDismissRequest = { showQuietHoursDialog = false },
            containerColor = pulseColors.cardSurface,
            title = {
                Text(
                    stringResource(R.string.settings_quiet_hours_dialog_title),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = stringResource(R.string.settings_quiet_hours_dialog_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(R.string.settings_quiet_hours_presets),
                            style = MaterialTheme.typography.labelSmall.monoTabular(),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            presets.forEach { (presetStart, presetEnd) ->
                                val selected = startHour == presetStart && endHour == presetEnd
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) pulseColors.yellow else pulseColors.puttyWell,
                                    border = BorderStroke(1.2.dp, pulseColors.outlineInk),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            startHour = presetStart
                                            endHour = presetEnd
                                        }
                                ) {
                                    Text(
                                        text = "${Formatters.formatHourOfDay(presetStart)} – ${Formatters.formatHourOfDay(presetEnd)}",
                                        style = MaterialTheme.typography.labelMedium.monoTabular(),
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) pulseColors.onFabContainer else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }

                    QuietHourStepperRow(
                        label = stringResource(R.string.settings_quiet_hours_start_label),
                        hour = startHour,
                        onDecrement = { startHour = (startHour + 23) % 24 },
                        onIncrement = { startHour = (startHour + 1) % 24 }
                    )

                    QuietHourStepperRow(
                        label = stringResource(R.string.settings_quiet_hours_end_label),
                        hour = endHour,
                        onDecrement = { endHour = (endHour + 23) % 24 },
                        onIncrement = { endHour = (endHour + 1) % 24 }
                    )

                    if (isInvalidRange) {
                        Text(
                            text = stringResource(R.string.settings_quiet_hours_same_error),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.error
                        )
                    } else {
                        Text(
                            text = stringResource(
                                if (startHour > endHour) {
                                    R.string.settings_quiet_hours_duration_overnight
                                } else {
                                    R.string.settings_quiet_hours_duration_daytime
                                },
                                durationHours
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !isInvalidRange,
                    onClick = {
                        onUpdateQuietHoursRange(startHour, endHour)
                        showQuietHoursDialog = false
                    }
                ) {
                    Text(stringResource(R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showQuietHoursDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    if (showAccentPickerDialog) {
        TactileColorPickerDialog(
            title = stringResource(R.string.settings_app_accent_title),
            initialColorArgb = prefs.appAccentArgb ?: AppColorPresets.Butter.argb,
            quickPresets = AppColorPresets.all.map { it.argb },
            onDismiss = { showAccentPickerDialog = false },
            onSelectColor = { picked ->
                onUpdateAppAccent(picked)
                showAccentPickerDialog = false
            },
            onResetDefault = { onUpdateAppAccent(null) }
        )
    }

    if (showClearDataDialog) {
        AlertDialog(
            onDismissRequest = { showClearDataDialog = false },
            containerColor = pulseColors.cardSurface,
            title = { Text(stringResource(R.string.settings_clear_dialog_title), fontWeight = FontWeight.Bold) },
            text = {
                Text(stringResource(R.string.settings_clear_dialog_body))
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
                    Text(stringResource(R.string.settings_clear_dialog_cta))
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDataDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun QuietHourStepperRow(
    label: String,
    hour: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit
) {
    val pulseColors = PulseTheme.colors
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = pulseColors.puttyWell,
        border = BorderStroke(1.dp, pulseColors.outlineInk),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onDecrement) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = stringResource(R.string.cd_decrease),
                        tint = pulseColors.borderInk
                    )
                }
                Text(
                    text = Formatters.formatHourOfDay(hour),
                    style = MaterialTheme.typography.titleSmall.monoTabular(),
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                IconButton(onClick = onIncrement) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.cd_increase),
                        tint = pulseColors.borderInk
                    )
                }
            }
        }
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

    val (versionName, versionCode) = remember(context) {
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
        val resolvedName = packageInfo?.versionName ?: "1.0"
        val resolvedCode = if (packageInfo != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                packageInfo.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                packageInfo.versionCode.toLong()
            }
        } else 1L
        resolvedName to resolvedCode
    }
    val versionLabel = stringResource(R.string.settings_version_format, versionName, versionCode)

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
                    text = stringResource(R.string.settings_footer_credit),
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
