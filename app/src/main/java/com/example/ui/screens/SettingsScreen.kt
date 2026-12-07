package com.example.ui.screens

import android.Manifest
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.notifications.PillReminderScheduler
import com.example.security.BiometricAvailability
import com.example.security.BiometricLockHelper
import com.example.ui.viewmodel.AuraCycleUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    uiState: AuraCycleUiState,
    onUpdateCycleSettings: (cycleLength: Int, periodLength: Int, waterGoal: Int) -> Unit,
    onUpdatePillReminder: (enabled: Boolean, hour: Int, minute: Int, label: String) -> Unit,
    onSendTestNotification: (String) -> Unit,
    onSetPin: (String) -> Unit,
    onToggleBiometric: (Boolean) -> Unit,
    onDisablePin: () -> Unit,
    onLockAppNow: () -> Unit,
    onExportBackup: (Uri) -> Unit,
    onPickRestoreBackup: (Uri) -> Unit,
    onConfirmRestoreBackup: () -> Unit,
    onDismissRestoreBackup: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val prefs = uiState.preferences
    val biometricAvailability = BiometricLockHelper.checkAvailability(context)

    var pillLabel by remember(prefs.pillReminderLabel) { mutableStateOf(prefs.pillReminderLabel) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showPinSetup by remember { mutableStateOf(false) }
    var notificationPermissionNotice by remember { mutableStateOf<String?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            notificationPermissionNotice = null
            onUpdatePillReminder(true, prefs.pillReminderHour, prefs.pillReminderMinute, pillLabel)
        } else {
            notificationPermissionNotice =
                "Notification permission denied. Enable notifications in Android Settings to receive daily pill alerts."
            onUpdatePillReminder(false, prefs.pillReminderHour, prefs.pillReminderMinute, pillLabel)
        }
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            onExportBackup(uri)
        }
    }

    val restoreBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onPickRestoreBackup(uri)
        }
    }

    fun requestEnablePillReminder() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !PillReminderScheduler.hasNotificationPermission(context)
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            notificationPermissionNotice = null
            onUpdatePillReminder(true, prefs.pillReminderHour, prefs.pillReminderMinute, pillLabel)
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    text = "Reminders & Privacy",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            // Botanical Header Art
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box {
                        Image(
                            painter = painterResource(id = R.drawable.img_botanical_header_1796329395125),
                            contentDescription = stringResource(R.string.botanical_banner_cd),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(132.dp)
                                .clip(MaterialTheme.shapes.large)
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(16.dp)
                        ) {
                            Text(
                                text = "Private & On-Device",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Your cycle logs stay safely stored across updates.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Pill Reminder Settings
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Medication,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                                Column {
                                    Text(
                                        text = "Daily Pill Reminder",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = if (prefs.pillReminderEnabled) {
                                            "Active daily at %02d:%02d • Survives restarts".format(
                                                prefs.pillReminderHour,
                                                prefs.pillReminderMinute
                                            )
                                        } else {
                                            "Off"
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = prefs.pillReminderEnabled,
                                onCheckedChange = { enabled ->
                                    if (enabled) {
                                        requestEnablePillReminder()
                                    } else {
                                        onUpdatePillReminder(
                                            false,
                                            prefs.pillReminderHour,
                                            prefs.pillReminderMinute,
                                            pillLabel
                                        )
                                    }
                                },
                                modifier = Modifier.testTag("pill_reminder_switch")
                            )
                        }

                        if (notificationPermissionNotice != null) {
                            Text(
                                text = notificationPermissionNotice.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        OutlinedTextField(
                            value = pillLabel,
                            onValueChange = { if (it.length <= 40) pillLabel = it },
                            label = { Text("Pill or Supplement Label") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pill_label_input")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FilledTonalButton(
                                onClick = { showTimePicker = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("pill_time_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Schedule,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    "%02d:%02d".format(
                                        prefs.pillReminderHour,
                                        prefs.pillReminderMinute
                                    )
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        !PillReminderScheduler.hasNotificationPermission(context)
                                    ) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        onUpdatePillReminder(
                                            prefs.pillReminderEnabled,
                                            prefs.pillReminderHour,
                                            prefs.pillReminderMinute,
                                            pillLabel
                                        )
                                        onSendTestNotification(pillLabel)
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("pill_test_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.NotificationsActive,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Test Alert")
                            }
                        }
                    }
                }
            }

            // 4-Digit PIN Lock Section
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column {
                                Text(
                                    text = "4-Digit PIN Lock",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = if (prefs.pinEnabled) {
                                        "Enabled — AuraCycle opens behind your 4-digit PIN."
                                    } else {
                                        "Add a 4-digit PIN to keep your calendar and notes private."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FilledTonalButton(
                                onClick = { showPinSetup = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("configure_pin_button")
                            ) {
                                Text(if (prefs.pinEnabled) "Change PIN" else "Set 4-Digit PIN")
                            }

                            if (prefs.pinEnabled) {
                                OutlinedButton(
                                    onClick = onLockAppNow,
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("settings_lock_now_button")
                                ) {
                                    Text("Lock Now")
                                }
                            }
                        }

                        if (prefs.pinEnabled) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Fingerprint,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary
                                    )
                                    Column {
                                        Text(
                                            text = "Unlock with Fingerprint",
                                            style = MaterialTheme.typography.bodyLarge
                                        )
                                        val subtitle = when (biometricAvailability) {
                                            BiometricAvailability.READY ->
                                                "Optional quick unlock with 4-digit PIN fallback"
                                            BiometricAvailability.NOT_ENROLLED ->
                                                "No fingerprint enrolled on this device yet"
                                            BiometricAvailability.UNAVAILABLE ->
                                                "Biometric hardware unavailable on this device"
                                        }
                                        Text(
                                            text = subtitle,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Switch(
                                    checked = prefs.biometricEnabled && biometricAvailability == BiometricAvailability.READY,
                                    enabled = biometricAvailability == BiometricAvailability.READY,
                                    onCheckedChange = onToggleBiometric,
                                    modifier = Modifier.testTag("biometric_unlock_switch")
                                )
                            }

                            if (biometricAvailability == BiometricAvailability.NOT_ENROLLED) {
                                TextButton(
                                    onClick = {
                                        BiometricLockHelper.buildEnrollIntent()?.let { intent ->
                                            runCatching { context.startActivity(intent) }
                                        }
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("enroll_biometric_button")
                                ) {
                                    Text("Set Up Device Fingerprint")
                                }
                            }

                            TextButton(
                                onClick = onDisablePin,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("disable_pin_button")
                            ) {
                                Text(
                                    text = "Remove PIN Lock",
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }

            // Data & Portable Backups Section
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Backup,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Column {
                                Text(
                                    text = "Data & Backups",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "Data persists automatically across app updates. Export a JSON copy anytime for device switches.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    exportBackupLauncher.launch(
                                        "auracycle-backup-${uiState.today.toIsoString()}.json"
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("export_backup_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Download,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Export")
                            }

                            OutlinedButton(
                                onClick = {
                                    restoreBackupLauncher.launch(arrayOf("application/json", "*/*"))
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("restore_backup_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Restore,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Restore")
                            }
                        }
                    }
                }
            }

            // Cycle & Hydration Preferences
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Spa,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary
                            )
                            Text(
                                text = "Cycle & Hydration Defaults",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }

                        PreferenceStepperRow(
                            title = "Typical Cycle Length",
                            valueText = "${prefs.defaultCycleLength} days",
                            canDecrease = prefs.defaultCycleLength > 21,
                            canIncrease = prefs.defaultCycleLength < 45,
                            onDecrease = {
                                onUpdateCycleSettings(
                                    prefs.defaultCycleLength - 1,
                                    prefs.defaultPeriodLength,
                                    prefs.waterGoalGlasses
                                )
                            },
                            onIncrease = {
                                onUpdateCycleSettings(
                                    prefs.defaultCycleLength + 1,
                                    prefs.defaultPeriodLength,
                                    prefs.waterGoalGlasses
                                )
                            },
                            tagPrefix = "cycle_length"
                        )

                        PreferenceStepperRow(
                            title = "Typical Period Duration",
                            valueText = "${prefs.defaultPeriodLength} days",
                            canDecrease = prefs.defaultPeriodLength > 2,
                            canIncrease = prefs.defaultPeriodLength < 10,
                            onDecrease = {
                                onUpdateCycleSettings(
                                    prefs.defaultCycleLength,
                                    prefs.defaultPeriodLength - 1,
                                    prefs.waterGoalGlasses
                                )
                            },
                            onIncrease = {
                                onUpdateCycleSettings(
                                    prefs.defaultCycleLength,
                                    prefs.defaultPeriodLength + 1,
                                    prefs.waterGoalGlasses
                                )
                            },
                            tagPrefix = "period_length"
                        )

                        PreferenceStepperRow(
                            title = "Daily Water Goal",
                            valueText = "${prefs.waterGoalGlasses} glasses",
                            canDecrease = prefs.waterGoalGlasses > 4,
                            canIncrease = prefs.waterGoalGlasses < 14,
                            onDecrease = {
                                onUpdateCycleSettings(
                                    prefs.defaultCycleLength,
                                    prefs.defaultPeriodLength,
                                    prefs.waterGoalGlasses - 1
                                )
                            },
                            onIncrease = {
                                onUpdateCycleSettings(
                                    prefs.defaultCycleLength,
                                    prefs.defaultPeriodLength,
                                    prefs.waterGoalGlasses + 1
                                )
                            },
                            tagPrefix = "water_goal"
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }

    if (showTimePicker) {
        val timePickerState = rememberTimePickerState(
            initialHour = prefs.pillReminderHour,
            initialMinute = prefs.pillReminderMinute,
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Reminder Time") },
            text = {
                TimePicker(state = timePickerState)
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showTimePicker = false
                        val shouldEnable = prefs.pillReminderEnabled ||
                            PillReminderScheduler.hasNotificationPermission(context)
                        if (shouldEnable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            !PillReminderScheduler.hasNotificationPermission(context)
                        ) {
                            onUpdatePillReminder(
                                false,
                                timePickerState.hour,
                                timePickerState.minute,
                                pillLabel
                            )
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            onUpdatePillReminder(
                                true,
                                timePickerState.hour,
                                timePickerState.minute,
                                pillLabel
                            )
                        }
                    },
                    modifier = Modifier.testTag("time_picker_confirm")
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showPinSetup) {
        PinSetupDialog(
            onDismiss = { showPinSetup = false },
            onPinConfirmed = { newPin ->
                showPinSetup = false
                onSetPin(newPin)
            }
        )
    }

    val pendingBackup = uiState.pendingRestoreBackup
    if (pendingBackup != null) {
        AlertDialog(
            onDismissRequest = onDismissRestoreBackup,
            title = { Text("Restore Backup?") },
            text = {
                Text(
                    "Found ${pendingBackup.periods.size} period cycles and ${pendingBackup.dailyLogs.size} daily logs exported on ${pendingBackup.exportedAt}. Restoring will replace your current on-device records."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = onConfirmRestoreBackup,
                    modifier = Modifier.testTag("confirm_restore_backup_button")
                ) {
                    Text("Restore")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = onDismissRestoreBackup,
                    modifier = Modifier.testTag("cancel_restore_backup_button")
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun PreferenceStepperRow(
    title: String,
    valueText: String,
    canDecrease: Boolean,
    canIncrease: Boolean,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    tagPrefix: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = valueText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onDecrease,
                enabled = canDecrease,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("${tagPrefix}_minus")
            ) {
                Icon(Icons.Filled.Remove, contentDescription = "Decrease $title")
            }
            IconButton(
                onClick = onIncrease,
                enabled = canIncrease,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("${tagPrefix}_plus")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Increase $title")
            }
        }
    }
}
