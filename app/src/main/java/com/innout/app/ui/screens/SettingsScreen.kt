package com.innout.app.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.documentfile.provider.DocumentFile
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.innout.app.BuildConfig
import com.innout.app.MainViewModel
import com.innout.app.data.AppTheme
import com.innout.app.data.AutoBackupSchedule
import com.innout.app.data.PaymentMethod
import com.innout.app.data.availableCurrencies
import com.innout.app.security.BiometricLock
import com.innout.app.shake.ShakeSensitivity
import com.innout.app.shake.ShakeService
import com.innout.app.smart.TransactionTextParser
import com.innout.app.ui.components.CategoryBadge
import com.innout.app.ui.components.MonthSwitcher
import com.innout.app.ui.components.SectionCard
import com.innout.app.util.Money
import java.time.Instant
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    vm: MainViewModel,
    onManageCategories: () -> Unit,
    onManageRecurring: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currency by vm.currency.collectAsStateWithLifecycle()
    val theme by vm.theme.collectAsStateWithLifecycle()
    val catalog by vm.catalog.collectAsStateWithLifecycle()
    val defaultCategoryId by vm.defaultCategoryId.collectAsStateWithLifecycle()
    val shakeEnabled by vm.shakeEnabled.collectAsStateWithLifecycle()
    val shakeSensitivity by vm.shakeSensitivity.collectAsStateWithLifecycle()
    val biometricLockEnabled by vm.biometricLockEnabled.collectAsStateWithLifecycle()
    val maskWidgetAmounts by vm.maskWidgetAmounts.collectAsStateWithLifecycle()
    val maskAppAmounts by vm.maskAppAmounts.collectAsStateWithLifecycle()
    val cardNicknames by vm.cardNicknames.collectAsStateWithLifecycle()
    val autoBackupTreeUri by vm.autoBackupTreeUri.collectAsStateWithLifecycle()
    val autoBackupSchedule by vm.autoBackupSchedule.collectAsStateWithLifecycle()
    val lastAutoBackupMillis by vm.lastAutoBackupMillis.collectAsStateWithLifecycle()
    val lastAutoBackupStatus by vm.lastAutoBackupStatus.collectAsStateWithLifecycle()
    val recurringTransactions by vm.recurringTransactions.collectAsStateWithLifecycle()
    val dailyReminderEnabled by vm.dailyReminderEnabled.collectAsStateWithLifecycle()
    val dailyReminderHour by vm.dailyReminderHour.collectAsStateWithLifecycle()
    val dailyReminderMinute by vm.dailyReminderMinute.collectAsStateWithLifecycle()
    val learnedRules by vm.learnedCategoryRules.collectAsStateWithLifecycle()
    val learnedPaymentRules by vm.learnedPaymentMethodRules.collectAsStateWithLifecycle()
    val autoCaptureNotifications by vm.autoCaptureNotificationsEnabled.collectAsStateWithLifecycle()
    val autoCaptureSms by vm.autoCaptureSmsEnabled.collectAsStateWithLifecycle()
    val showCardBreakdownOnHome by vm.showCardBreakdownOnHome.collectAsStateWithLifecycle()
    val promptUnknownCardFromSms by vm.promptUnknownCardFromSms.collectAsStateWithLifecycle()
    val defaultPaymentMethod by vm.defaultPaymentMethod.collectAsStateWithLifecycle()
    val updateSourceUrl by vm.updateSourceUrl.collectAsStateWithLifecycle()
    var confirmReset by rememberSaveable { mutableStateOf(false) }
    var showMissingPermissions by rememberSaveable { mutableStateOf(false) }
    var permissionRefreshTick by remember { mutableIntStateOf(0) }
    var reportMonth by remember { mutableStateOf(YearMonth.now()) }
    var biometricMessage by remember { mutableStateOf<String?>(null) }
    var showReminderTimePicker by remember { mutableStateOf(false) }
    var reminderPermissionNote by remember { mutableStateOf<String?>(null) }
    var smsPermissionNote by remember { mutableStateOf<String?>(null) }
    var showLearnedRulesDialog by remember { mutableStateOf(false) }
    var showLearnedCardRulesDialog by remember { mutableStateOf(false) }
    var showUpdateSourceDialog by remember { mutableStateOf(false) }
    var showSmsTesterDialog by remember { mutableStateOf(false) }
    var editingNicknameLast4 by remember { mutableStateOf<String?>(null) }

    val smsPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            smsPermissionNote = null
            vm.setAutoCaptureSmsEnabled(true)
        } else {
            smsPermissionNote = "SMS permission is required to read bank/UPI transaction alerts."
        }
    }

    val readSmsPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            smsPermissionNote = null
            vm.scanRecentSmsInbox(context)
        } else {
            smsPermissionNote = "Read SMS permission is needed to scan your past messages."
        }
    }

    val notificationAccessLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        permissionRefreshTick++
        if (hasNotificationListenerAccess(context)) {
            vm.setAutoCaptureNotificationsEnabled(true)
        }
    }

    val reminderPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            reminderPermissionNote = null
            vm.setDailyReminder(true)
        } else {
            reminderPermissionNote = "Notification permission is needed for evening reminders."
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permissionRefreshTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val missingPermissions = remember(permissionRefreshTick) {
        missingQuickAddPermissions(context)
    }

    val stepRunner = remember {
        object {
            var run: () -> Unit = {}
        }
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        permissionRefreshTick++
        if (granted) {
            stepRunner.run()
        } else {
            showMissingPermissions = true
        }
    }

    val overlayLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        permissionRefreshTick++
        if (hasOverlayPermission(context)) {
            stepRunner.run()
        } else {
            showMissingPermissions = true
        }
    }

    val batteryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        permissionRefreshTick++
        if (hasBatteryOptimizationExemption(context)) {
            stepRunner.run()
        } else {
            showMissingPermissions = true
        }
    }

    stepRunner.run = {
        when {
            !hasNotificationPermission(context) -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    vm.suppressLockOnce = true
                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
            !hasOverlayPermission(context) -> {
                val intent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:${context.packageName}"),
                )
                vm.suppressLockOnce = true
                runCatching { overlayLauncher.launch(intent) }.onFailure {
                    runCatching {
                        overlayLauncher.launch(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION))
                    }
                }
            }
            !hasBatteryOptimizationExemption(context) -> {
                launchBatteryOptimizationRequest(context) { intent ->
                    vm.suppressLockOnce = true
                    batteryLauncher.launch(intent)
                }
            }
            else -> {
                showMissingPermissions = false
                vm.setShakeEnabled(true)
                ShakeService.start(context)
            }
        }
    }

    var backupError by remember { mutableStateOf<String?>(null) }

    val backupFolderLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            val granted = runCatching {
                val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                context.contentResolver.takePersistableUriPermission(uri, flags)
            }
            val writable = runCatching {
                DocumentFile.fromTreeUri(context, uri)?.canWrite() == true
            }.getOrDefault(false)

            if (writable && granted.isSuccess) {
                backupError = null
                vm.setAutoBackupFolder(uri)
            } else {
                backupError = "Cannot write to that folder. Pick a writable local subfolder or use the built-in app backup folder."
            }
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> uri?.let(vm::exportTo) }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let(vm::importFrom) }

    val csvExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri -> uri?.let(vm::exportCsvTo) }

    val pdfExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri -> uri?.let { vm.exportMonthlyPdfTo(it, reportMonth) } }

    Scaffold(topBar = { TopAppBar(title = { Text("Settings") }) }) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SectionCard(title = "Security") {
                val canAuth = remember { BiometricLock.canAuthenticate(context) }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text("Biometric app lock", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "Require fingerprint, face, or device PIN when opening IN N OUT",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = biometricLockEnabled,
                        onCheckedChange = { checked ->
                            if (!checked) {
                                biometricMessage = null
                                vm.setBiometricLockEnabled(false)
                            } else if (!canAuth) {
                                biometricMessage = "Set up a screen lock or biometrics in Android Settings first."
                            } else {
                                val activity = context as? FragmentActivity
                                if (activity == null) {
                                    biometricMessage = "Biometric prompt is unavailable in this host."
                                } else {
                                    BiometricLock.authenticate(
                                        activity = activity,
                                        title = "Enable app lock",
                                        subtitle = "Confirm your identity to protect IN N OUT",
                                        onSuccess = {
                                            biometricMessage = null
                                            vm.setBiometricLockEnabled(true)
                                        },
                                        onError = { err -> biometricMessage = err },
                                    )
                                }
                            }
                        },
                    )
                }
                biometricMessage?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text("Mask widget amounts", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "Hide balance & spending figures on your home-screen widget (••••)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = maskWidgetAmounts,
                        onCheckedChange = vm::setMaskWidgetAmounts,
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text("Hide amounts in app", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "Mask spending & balance totals across Home, Transactions, and Analytics (••••)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = maskAppAmounts,
                        onCheckedChange = vm::setMaskAppAmounts,
                    )
                }
            }

            SectionCard(title = "Quick add") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text("Shake to add expense", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "Open the quick entry popup over any app by shaking your phone",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = shakeEnabled,
                        onCheckedChange = { checked ->
                            if (checked) {
                                showMissingPermissions = true
                                stepRunner.run()
                            } else {
                                showMissingPermissions = false
                                vm.setShakeEnabled(false)
                                ShakeService.stop(context)
                            }
                        },
                    )
                }

                if ((showMissingPermissions || shakeEnabled) && missingPermissions.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Missing required permissions: ${missingPermissions.joinToString(", ")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { stepRunner.run() }) {
                                Text("Grant permissions")
                            }
                            if (!hasNotificationPermission(context)) {
                                TextButton(
                                    onClick = {
                                        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                        runCatching { context.startActivity(intent) }
                                    },
                                ) {
                                    Text("Notification settings")
                                }
                            }
                        }
                    }
                }

                Text(
                    "Sensitivity",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    ShakeSensitivity.entries.forEachIndexed { index, option ->
                        SegmentedButton(
                            selected = option == shakeSensitivity,
                            onClick = { vm.setShakeSensitivity(option) },
                            shape = SegmentedButtonDefaults.itemShape(index, ShakeSensitivity.entries.size),
                        ) { Text(option.displayName) }
                    }
                }
            }

            SectionCard(title = "Recurring & Reminders") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onManageRecurring),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    val activeCount = recurringTransactions.count { it.enabled }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Recurring transactions", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "$activeCount active · ${recurringTransactions.size} total",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text("Daily evening reminder", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "Nudge you if no transactions were logged today",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = dailyReminderEnabled,
                        onCheckedChange = { checked ->
                            if (!checked) {
                                reminderPermissionNote = null
                                vm.setDailyReminder(false)
                            } else if (hasNotificationPermission(context)) {
                                reminderPermissionNote = null
                                vm.setDailyReminder(true)
                            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                vm.suppressLockOnce = true
                                reminderPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        },
                    )
                }

                val formattedTime = remember(dailyReminderHour, dailyReminderMinute) {
                    LocalTime.of(dailyReminderHour, dailyReminderMinute)
                        .format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))
                }
                OutlinedButton(
                    onClick = { showReminderTimePicker = true },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Reminder time: $formattedTime")
                }

                reminderPermissionNote?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }

            SectionCard(title = "Smart Capture & Rules") {
                val hasNotifAccess = remember(permissionRefreshTick) { hasNotificationListenerAccess(context) }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text("Auto-capture from notifications", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "Log payment app & bank notifications automatically",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = autoCaptureNotifications && hasNotifAccess,
                        onCheckedChange = { checked ->
                            if (!checked) {
                                vm.setAutoCaptureNotificationsEnabled(false)
                            } else if (hasNotifAccess) {
                                vm.setAutoCaptureNotificationsEnabled(true)
                            } else {
                                vm.suppressLockOnce = true
                                runCatching {
                                    notificationAccessLauncher.launch(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                                }
                            }
                        },
                    )
                }
                if (autoCaptureNotifications && !hasNotifAccess) {
                    TextButton(
                        onClick = {
                            vm.suppressLockOnce = true
                            runCatching {
                                notificationAccessLauncher.launch(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                            }
                        },
                    ) { Text("Grant Notification Access") }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text("Auto-capture from bank SMS", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "Read bank/UPI debit and credit SMS messages on-device",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = autoCaptureSms,
                        onCheckedChange = { checked ->
                            if (!checked) {
                                smsPermissionNote = null
                                vm.setAutoCaptureSmsEnabled(false)
                            } else if (hasSmsPermission(context)) {
                                smsPermissionNote = null
                                vm.setAutoCaptureSmsEnabled(true)
                            } else {
                                vm.suppressLockOnce = true
                                smsPermissionLauncher.launch(Manifest.permission.RECEIVE_SMS)
                            }
                        },
                    )
                }
                smsPermissionNote?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text("Ask for card when SMS is unclear", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "Show the Island prompt when Debit vs Credit card can't be detected automatically, and learn your choice",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = promptUnknownCardFromSms,
                        onCheckedChange = vm::setPromptUnknownCardFromSms,
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            val hasReadSms = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.READ_SMS,
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasReadSms) {
                                smsPermissionNote = null
                                vm.scanRecentSmsInbox(context)
                            } else {
                                vm.suppressLockOnce = true
                                readSmsPermissionLauncher.launch(Manifest.permission.READ_SMS)
                            }
                        },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Scan last 30 days SMS", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "Import recent bank/card SMS and queue unknown cards for review",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showLearnedRulesDialog = true },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Auto-categorisation rules", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "${learnedRules.size} learned merchant rule${if (learnedRules.size == 1) "" else "s"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showLearnedCardRulesDialog = true },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Learned card rules", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "${learnedPaymentRules.size} learned Debit / Credit rule${if (learnedPaymentRules.size == 1) "" else "s"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showSmsTesterDialog = true },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Test SMS parsing", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "Paste any bank SMS to preview amount, merchant, category, and card",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
                }
            }

            SectionCard(title = "Reports") {
                MonthSwitcher(
                    month = reportMonth,
                    onChange = { reportMonth = it },
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            vm.suppressLockOnce = true
                            pdfExportLauncher.launch("IN-N-OUT-${reportMonth}.pdf")
                        },
                        modifier = Modifier.weight(1f),
                    ) { Text("Save PDF") }
                    OutlinedButton(
                        onClick = { vm.shareMonthlyPdf(context, reportMonth) },
                        modifier = Modifier.weight(1f),
                    ) { Text("Share PDF") }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            vm.suppressLockOnce = true
                            csvExportLauncher.launch("IN-N-OUT-Transactions.csv")
                        },
                        modifier = Modifier.weight(1f),
                    ) { Text("Save CSV") }
                    OutlinedButton(
                        onClick = { vm.shareCsv(context) },
                        modifier = Modifier.weight(1f),
                    ) { Text("Share CSV") }
                }
            }

            SectionCard(title = "Appearance") {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    AppTheme.entries.forEachIndexed { index, option ->
                        SegmentedButton(
                            selected = option == theme,
                            onClick = { vm.setTheme(option) },
                            shape = SegmentedButtonDefaults.itemShape(index, AppTheme.entries.size),
                        ) { Text(option.displayName) }
                    }
                }
            }

            SectionCard(title = "Preferences") {
                val selectedCurrency = availableCurrencies.firstOrNull { it.code == currency }
                DropdownField(
                    label = "Currency",
                    value = selectedCurrency?.let { "${it.symbol}  ${it.code} — ${it.name}" } ?: currency,
                    options = availableCurrencies.map { "${it.symbol}  ${it.code} — ${it.name}" },
                    onSelect = { index -> vm.setCurrency(availableCurrencies[index].code) },
                )

                val pickable = catalog.categoriesForPicker(including = defaultCategoryId)
                DropdownField(
                    label = "Default category",
                    value = catalog.category(defaultCategoryId).displayName,
                    options = pickable.map { it.displayName },
                    onSelect = { index -> vm.setDefaultCategory(pickable[index].id) },
                )

                Text(
                    "Default payment method",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val cardDefaults = listOf(
                    PaymentMethod.DEBIT_CARD,
                    PaymentMethod.CREDIT_CARD,
                    PaymentMethod.UNSPECIFIED,
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    cardDefaults.forEachIndexed { index, option ->
                        SegmentedButton(
                            selected = option == defaultPaymentMethod,
                            onClick = { vm.setDefaultPaymentMethod(option) },
                            shape = SegmentedButtonDefaults.itemShape(index, cardDefaults.size),
                        ) { Text(option.displayName, maxLines = 1) }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text("Show Debit / Credit split on Home", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "Break down Spent This Month by Debit Card and Credit Card",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = showCardBreakdownOnHome,
                        onCheckedChange = vm::setShowCardBreakdownOnHome,
                    )
                }
            }

            SectionCard(title = "Categories") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onManageCategories),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CategoryBadge(catalog.category(defaultCategoryId))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Manage categories", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "${catalog.visibleCategories.size} active · ${catalog.hiddenCategories.size} hidden",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
                }
            }

            SectionCard(title = "Updates & About") {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Version")
                    val buildTag = if (BuildConfig.GIT_COMMIT_SHA.isNotBlank()) {
                        "${BuildConfig.VERSION_NAME} (${BuildConfig.GIT_COMMIT_SHA})"
                    } else {
                        BuildConfig.VERSION_NAME
                    }
                    Text(buildTag, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showUpdateSourceDialog = true },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text("Update source", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            text = updateSourceUrl.ifBlank { "GitHub (${BuildConfig.GITHUB_REPO})" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
                }
                OutlinedButton(
                    onClick = { vm.checkForUpdates(manual = true) },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Check & install updates") }
                Text(
                    "IN N OUT — Personal expense, income, and savings tracker. Your data stays on this device.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            SectionCard(title = "Backup & Data") {
                val folderName = remember(autoBackupTreeUri) {
                    autoBackupTreeUri?.let { raw ->
                        runCatching { DocumentFile.fromTreeUri(context, Uri.parse(raw))?.name }.getOrNull()
                    }
                }
                Text(
                    text = if (autoBackupTreeUri != null) {
                        "Auto-backup folder: ${folderName ?: "Selected folder"} (survives uninstall)"
                    } else {
                        "Auto-backup location: App backups folder on this device. Choose a folder or export a JSON snapshot for cloud/uninstall safety."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                backupError?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                if (lastAutoBackupMillis > 0L) {
                    val formattedTime = remember(lastAutoBackupMillis) {
                        Instant.ofEpochMilli(lastAutoBackupMillis)
                            .atZone(ZoneId.systemDefault())
                            .format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT))
                    }
                    Text(
                        text = "Last backup: $formattedTime · ${lastAutoBackupStatus.orEmpty()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            backupError = null
                            vm.suppressLockOnce = true
                            runCatching { backupFolderLauncher.launch(null) }
                                .onFailure {
                                    vm.suppressLockOnce = false
                                    backupError = "No folder picker available on this device. Automatic backups will still save to the app backups folder."
                                }
                        },
                        modifier = Modifier.weight(1f),
                    ) { Text(if (autoBackupTreeUri == null) "Choose folder" else "Change folder") }
                    OutlinedButton(
                        onClick = { vm.runAutoBackupNow() },
                        modifier = Modifier.weight(1f),
                    ) { Text("Back up now") }
                }
                if (autoBackupTreeUri != null) {
                    TextButton(
                        onClick = {
                            backupError = null
                            vm.clearAutoBackupFolder()
                        },
                    ) { Text("Reset to default app folder") }
                }
                Text(
                    "Auto-backup schedule",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    AutoBackupSchedule.entries.forEachIndexed { index, option ->
                        SegmentedButton(
                            selected = option == autoBackupSchedule,
                            onClick = { vm.setAutoBackupSchedule(option) },
                            shape = SegmentedButtonDefaults.itemShape(index, AutoBackupSchedule.entries.size),
                        ) { Text(option.displayName) }
                    }
                }
                OutlinedButton(
                    onClick = {
                        backupError = null
                        vm.suppressLockOnce = true
                        runCatching { exportLauncher.launch("IN-N-OUT-Backup.json") }
                            .onFailure {
                                vm.suppressLockOnce = false
                                backupError = "Could not open file saver on this device."
                            }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Save snapshot to Drive / Files") }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Text(
                    "Manual JSON export/import keeps full transaction backups. Importing merges by " +
                        "transaction id and never deletes existing entries.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            vm.suppressLockOnce = true
                            exportLauncher.launch("IN-N-OUT-Export.json")
                        },
                        modifier = Modifier.weight(1f),
                    ) { Text("Export JSON") }
                    OutlinedButton(
                        onClick = {
                            vm.suppressLockOnce = true
                            importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                        },
                        modifier = Modifier.weight(1f),
                    ) { Text("Import JSON") }
                }
                TextButton(
                    onClick = { confirmReset = true },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Reset all data", color = MaterialTheme.colorScheme.error) }
            }
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Reset all data?") },
            text = {
                Text(
                    "This permanently deletes every transaction and budget and restores default settings " +
                        "and categories. This can't be undone."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmReset = false
                    vm.resetAllData()
                }) { Text("Reset", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Cancel") } },
        )
    }

    if (showReminderTimePicker) {
        val timeState = rememberTimePickerState(
            initialHour = dailyReminderHour,
            initialMinute = dailyReminderMinute,
        )
        AlertDialog(
            onDismissRequest = { showReminderTimePicker = false },
            title = { Text("Daily reminder time") },
            text = { TimePicker(state = timeState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        vm.setDailyReminder(dailyReminderEnabled, timeState.hour, timeState.minute)
                        showReminderTimePicker = false
                    },
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showReminderTimePicker = false }) { Text("Cancel") }
            },
        )
    }

    if (showUpdateSourceDialog) {
        var sourceText by rememberSaveable(updateSourceUrl) { mutableStateOf(updateSourceUrl) }
        AlertDialog(
            onDismissRequest = { showUpdateSourceDialog = false },
            title = { Text("Update source") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Leave blank for official GitHub (${BuildConfig.GITHUB_REPO}), or enter a custom GitHub repo (owner/repo), JSON manifest URL, or direct APK URL.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = sourceText,
                        onValueChange = { sourceText = it },
                        label = { Text("Repo or URL") },
                        placeholder = { Text(BuildConfig.GITHUB_REPO) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        vm.setUpdateSourceUrl(sourceText)
                        showUpdateSourceDialog = false
                    },
                ) { Text("Save") }
            },
            dismissButton = {
                Row {
                    if (sourceText.isNotBlank()) {
                        TextButton(
                            onClick = {
                                vm.setUpdateSourceUrl("")
                                showUpdateSourceDialog = false
                            },
                        ) { Text("Reset") }
                    }
                    TextButton(onClick = { showUpdateSourceDialog = false }) { Text("Cancel") }
                }
            },
        )
    }

    if (showLearnedCardRulesDialog) {
        AlertDialog(
            onDismissRequest = { showLearnedCardRulesDialog = false },
            title = { Text("Learned card rules") },
            text = {
                if (learnedPaymentRules.isEmpty()) {
                    Text(
                        "When an SMS doesn't specify Debit Card or Credit Card, your choice is saved here automatically (e.g. Card ••4417 → Credit Card).",
                        style = MaterialTheme.typography.bodySmall,
                    )
                } else {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                    ) {
                        learnedPaymentRules.entries.sortedBy { it.key }.forEach { (ruleKey, methodKey) ->
                            val last4 = ruleKey.removePrefix("card:").takeIf { ruleKey.startsWith("card:") }
                            val nickname = last4?.let { cardNicknames[it] }
                            val friendlyKey = when {
                                last4 != null && !nickname.isNullOrBlank() -> "$nickname ($last4)"
                                last4 != null -> "Card $last4"
                                ruleKey.startsWith("sender:") -> "Sender: ${ruleKey.removePrefix("sender:").uppercase()}"
                                ruleKey.startsWith("merchant:") -> "Merchant: ${ruleKey.removePrefix("merchant:")}"
                                else -> ruleKey
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    "$friendlyKey → ${PaymentMethod.fromKey(methodKey).displayName}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f),
                                )
                                if (last4 != null) {
                                    IconButton(onClick = { editingNicknameLast4 = last4 }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Rename card")
                                    }
                                }
                                IconButton(onClick = { vm.removeLearnedPaymentRule(ruleKey) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete rule")
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLearnedCardRulesDialog = false }) { Text("Done") }
            },
            dismissButton = {
                if (learnedPaymentRules.isNotEmpty()) {
                    TextButton(
                        onClick = {
                            vm.clearLearnedPaymentRules()
                            showLearnedCardRulesDialog = false
                        },
                    ) { Text("Clear all", color = MaterialTheme.colorScheme.error) }
                }
            },
        )
    }

    if (showLearnedRulesDialog) {
        AlertDialog(
            onDismissRequest = { showLearnedRulesDialog = false },
            title = { Text("Learned merchant rules") },
            text = {
                if (learnedRules.isEmpty()) {
                    Text(
                        "Rules are learned automatically as you save transactions (e.g. Swiggy → Eating Out).",
                        style = MaterialTheme.typography.bodySmall,
                    )
                } else {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                    ) {
                        learnedRules.entries.sortedBy { it.key }.forEach { (keyword, catId) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    "$keyword → ${catalog.category(catId).displayName}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(onClick = { vm.removeLearnedRule(keyword) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete rule")
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLearnedRulesDialog = false }) { Text("Done") }
            },
            dismissButton = {
                if (learnedRules.isNotEmpty()) {
                    TextButton(
                        onClick = {
                            vm.clearLearnedRules()
                            showLearnedRulesDialog = false
                        },
                    ) { Text("Clear all", color = MaterialTheme.colorScheme.error) }
                }
            },
        )
    }

    editingNicknameLast4?.let { last4 ->
        var nicknameInput by rememberSaveable(last4) { mutableStateOf(cardNicknames[last4].orEmpty()) }
        AlertDialog(
            onDismissRequest = { editingNicknameLast4 = null },
            title = { Text("Nickname for Card $last4") },
            text = {
                OutlinedTextField(
                    value = nicknameInput,
                    onValueChange = { nicknameInput = it },
                    label = { Text("Card name (optional)") },
                    placeholder = { Text("e.g. HDFC Millennia") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        vm.setCardNickname(last4, nicknameInput)
                        editingNicknameLast4 = null
                    },
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingNicknameLast4 = null }) { Text("Cancel") }
            },
        )
    }

    if (showSmsTesterDialog) {
        var sampleSms by rememberSaveable {
            mutableStateOf("Spent Rs. 420.00 on HDFC Card XX4417 at Blue Bottle Coffee on 11-12-26.")
        }
        var sampleSender by rememberSaveable { mutableStateOf("HDFCBK") }
        val preview = remember(sampleSms, sampleSender, learnedRules, learnedPaymentRules, catalog) {
            TransactionTextParser.parseNotificationOrSms(
                text = sampleSms,
                sender = sampleSender.ifBlank { null },
                learnedRules = learnedRules,
                learnedPaymentRules = learnedPaymentRules,
                catalog = catalog,
            )
        }
        AlertDialog(
            onDismissRequest = { showSmsTesterDialog = false },
            title = { Text("Test SMS parsing") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = sampleSender,
                        onValueChange = { sampleSender = it },
                        label = { Text("Sender (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = sampleSms,
                        onValueChange = { sampleSms = it },
                        label = { Text("SMS text") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (preview == null) {
                        Text(
                            "Not recognized as a bank/UPI transaction.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    } else {
                        val catName = preview.categoryId?.let { catalog.category(it).displayName } ?: "Default category"
                        val cardLabel = preview.paymentMethod?.displayName
                            ?: if (preview.cardLast4 != null) "Unknown (will ask & learn ${preview.cardLast4})" else "Unknown (will ask)"
                        Text(
                            text = buildString {
                                appendLine("Type: ${preview.type.displayName}")
                                appendLine("Amount: ${Money.format(preview.amount, currency)}")
                                appendLine("Title: ${preview.title}")
                                appendLine("Category: $catName")
                                append("Card: $cardLabel")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSmsTesterDialog = false }) { Text("Done") }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DropdownField(
    label: String,
    value: String,
    options: List<String>,
    onSelect: (Int) -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor()
                .fillMaxWidth(),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEachIndexed { index, option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        onSelect(index)
                        expanded = false
                    },
                )
            }
        }
    }
}

private fun hasNotificationPermission(context: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED

private fun hasOverlayPermission(context: Context): Boolean =
    Settings.canDrawOverlays(context)

private fun hasBatteryOptimizationExemption(context: Context): Boolean =
    context.getSystemService(PowerManager::class.java)
        ?.isIgnoringBatteryOptimizations(context.packageName) == true

private fun hasNotificationListenerAccess(context: Context): Boolean =
    NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)

private fun hasSmsPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.RECEIVE_SMS) ==
        PackageManager.PERMISSION_GRANTED

private fun missingQuickAddPermissions(context: Context): List<String> = buildList {
    if (!hasNotificationPermission(context)) add("Notifications")
    if (!hasOverlayPermission(context)) add("Display over other apps")
    if (!hasBatteryOptimizationExemption(context)) add("Battery optimisation exemption")
}

@SuppressLint("BatteryLife")
private fun launchBatteryOptimizationRequest(context: Context, launch: (Intent) -> Unit) {
    val directIntent = Intent(
        Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
        Uri.parse("package:${context.packageName}"),
    )
    runCatching { launch(directIntent) }.onFailure {
        runCatching { launch(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }
    }
}
