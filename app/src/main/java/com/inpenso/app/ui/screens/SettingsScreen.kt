package com.inpenso.app.ui.screens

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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.material3.TopAppBar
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
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.inpenso.app.BuildConfig
import com.inpenso.app.MainViewModel
import com.inpenso.app.data.AppTheme
import com.inpenso.app.data.availableCurrencies
import com.inpenso.app.shake.ShakeSensitivity
import com.inpenso.app.shake.ShakeService
import com.inpenso.app.ui.components.CategoryBadge
import com.inpenso.app.ui.components.SectionCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(vm: MainViewModel, onManageCategories: () -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currency by vm.currency.collectAsStateWithLifecycle()
    val theme by vm.theme.collectAsStateWithLifecycle()
    val catalog by vm.catalog.collectAsStateWithLifecycle()
    val defaultCategoryId by vm.defaultCategoryId.collectAsStateWithLifecycle()
    val shakeEnabled by vm.shakeEnabled.collectAsStateWithLifecycle()
    val shakeSensitivity by vm.shakeSensitivity.collectAsStateWithLifecycle()
    var confirmReset by rememberSaveable { mutableStateOf(false) }
    var showMissingPermissions by rememberSaveable { mutableStateOf(false) }
    var permissionRefreshTick by remember { mutableIntStateOf(0) }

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
                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
            !hasOverlayPermission(context) -> {
                val intent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:${context.packageName}"),
                )
                overlayLauncher.launch(intent)
            }
            !hasBatteryOptimizationExemption(context) -> {
                launchBatteryOptimizationRequest(context) { intent ->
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

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> uri?.let(vm::exportTo) }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let(vm::importFrom) }

    Scaffold(topBar = { TopAppBar(title = { Text("Settings") }) }) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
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
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                }
            }

            SectionCard(title = "Data") {
                Text(
                    "Backups are JSON files and use the same format as the iOS app, so you can move " +
                        "transactions between the two. Importing merges by transaction id and never deletes " +
                        "existing entries.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(
                    onClick = { exportLauncher.launch("Inpenso-Export.json") },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Export data") }
                OutlinedButton(
                    onClick = { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Import data") }
                TextButton(
                    onClick = { confirmReset = true },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Reset all data", color = MaterialTheme.colorScheme.error) }
            }

            SectionCard(title = "About") {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Version")
                    Text(BuildConfig.VERSION_NAME, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(
                    "Android port of Inpenso (MIT licensed). Your data stays on this device.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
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
