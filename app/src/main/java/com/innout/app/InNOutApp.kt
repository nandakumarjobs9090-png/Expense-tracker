package com.innout.app

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.innout.app.ui.screens.AnalyticsScreen
import com.innout.app.ui.screens.CategoryManagementScreen
import com.innout.app.ui.screens.HomeScreen
import com.innout.app.ui.screens.RecurringScreen
import com.innout.app.ui.screens.SettingsScreen
import com.innout.app.ui.screens.TransactionFormScreen
import com.innout.app.ui.screens.TransactionsScreen
import com.innout.app.update.AppUpdater
import com.innout.app.update.InstallUpdateState

private object Routes {
    const val HOME = "home"
    const val ANALYTICS = "analytics"
    const val TRANSACTIONS = "transactions"
    const val SETTINGS = "settings"
    const val CATEGORIES = "categories"
    const val RECURRING = "recurring"
    const val FORM = "form/{id}"
    const val NEW_ID = "new"

    fun form(id: String?) = "form/${id ?: NEW_ID}"
}

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab(Routes.HOME, "Home", Icons.Rounded.Home),
    Tab(Routes.ANALYTICS, "Analytics", Icons.Rounded.PieChart),
    Tab(Routes.TRANSACTIONS, "Transactions", Icons.Rounded.Receipt),
    Tab(Routes.SETTINGS, "Settings", Icons.Rounded.Settings),
)

/**
 * App shell: bottom navigation for the four tabs, a shared snackbar host, in-app update dialog,
 * and full-screen routes for the add/edit form, recurring rules, and category management.
 */
@Composable
fun InNOutApp(vm: MainViewModel, addRequest: Int) {
    val context = LocalContext.current
    val nav = rememberNavController()
    val snackbar = remember { SnackbarHostState() }
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route
    val updateInfo by vm.updateInfo.collectAsStateWithLifecycle()
    val installState by vm.updateInstallState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        vm.messages.collect { message ->
            snackbar.currentSnackbarData?.dismiss()
            val result = snackbar.showSnackbar(
                message = message.text,
                actionLabel = message.actionLabel,
                withDismissAction = message.actionLabel == null,
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) message.onAction?.invoke()
        }
    }

    LaunchedEffect(addRequest) {
        if (addRequest > 0) nav.navigate(Routes.form(null)) { launchSingleTop = true }
    }

    val showBottomBar = route in tabs.map { it.route }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            if (showBottomBar) {
                Column {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                        tabs.forEach { tab ->
                            NavigationBarItem(
                                selected = route == tab.route,
                                onClick = {
                                    nav.navigate(tab.route) {
                                        popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = { Icon(tab.icon, contentDescription = null) },
                                label = { Text(tab.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                            )
                        }
                    }
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = Routes.HOME,
            modifier = Modifier
                .padding(padding)
                .consumeWindowInsets(padding),
        ) {
            composable(Routes.HOME) {
                HomeScreen(
                    vm = vm,
                    onAdd = { nav.navigate(Routes.form(null)) },
                    onEdit = { id -> nav.navigate(Routes.form(id)) },
                    onViewAll = {
                        nav.navigate(Routes.TRANSACTIONS) {
                            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                )
            }
            composable(Routes.ANALYTICS) { AnalyticsScreen(vm) }
            composable(Routes.TRANSACTIONS) {
                TransactionsScreen(
                    vm = vm,
                    onAdd = { nav.navigate(Routes.form(null)) },
                    onEdit = { id -> nav.navigate(Routes.form(id)) },
                )
            }
            composable(Routes.SETTINGS) {
                SettingsScreen(
                    vm = vm,
                    onManageCategories = { nav.navigate(Routes.CATEGORIES) },
                    onManageRecurring = { nav.navigate(Routes.RECURRING) },
                )
            }
            composable(Routes.CATEGORIES) {
                CategoryManagementScreen(vm, onBack = { nav.popBackStack() })
            }
            composable(Routes.RECURRING) {
                RecurringScreen(vm, onBack = { nav.popBackStack() })
            }
            composable(
                route = Routes.FORM,
                arguments = listOf(navArgument("id") { type = NavType.StringType }),
            ) { entry ->
                val id = entry.arguments?.getString("id")?.takeIf { it != Routes.NEW_ID }
                TransactionFormScreen(vm = vm, transactionId = id, onClose = { nav.popBackStack() })
            }
        }
    }

    updateInfo?.let { info ->
        val downloading = installState as? InstallUpdateState.Downloading
        val needsPerm = installState is InstallUpdateState.NeedsInstallPermission
        val errorState = installState as? InstallUpdateState.Error

        AlertDialog(
            onDismissRequest = {
                if (downloading == null) vm.dismissUpdate()
            },
            shape = RoundedCornerShape(28.dp),
            title = { Text(info.title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(info.message)
                    if (downloading != null) {
                        val pctText = downloading.progress?.let { "Downloading ${(it * 100).toInt()}%…" }
                            ?: "Downloading update APK…"
                        Text(pctText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        if (downloading.progress != null) {
                            LinearProgressIndicator(
                                progress = { downloading.progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                            )
                        } else {
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                            )
                        }
                    }
                    if (needsPerm) {
                        Text(
                            "Allow \"Install unknown apps\" for IN N OUT so it can update itself directly.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    if (errorState != null) {
                        Text(
                            errorState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            },
            confirmButton = {
                when {
                    downloading != null -> Unit
                    needsPerm -> {
                        TextButton(
                            onClick = {
                                vm.suppressLockOnce = true
                                vm.resetUpdateInstallState()
                                runCatching {
                                    context.startActivity(AppUpdater.buildInstallPermissionIntent(context))
                                }
                            },
                        ) { Text("Allow installs") }
                    }
                    else -> {
                        TextButton(
                            onClick = { vm.installAvailableUpdate(context, info) },
                        ) {
                            Text(if (info.apkUrl != null) "Update now" else "Open release")
                        }
                    }
                }
            },
            dismissButton = {
                if (downloading == null) {
                    RowButtons(
                        showBrowserFallback = info.apkUrl != null && errorState != null,
                        onOpenBrowser = {
                            vm.dismissUpdate()
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(info.url)))
                            }
                        },
                        onLater = { vm.dismissUpdate() },
                    )
                }
            },
        )
    }
}

@Composable
private fun RowButtons(
    showBrowserFallback: Boolean,
    onOpenBrowser: () -> Unit,
    onLater: () -> Unit,
) {
    androidx.compose.foundation.layout.Row {
        if (showBrowserFallback) {
            TextButton(onClick = onOpenBrowser) { Text("Open link") }
        }
        TextButton(onClick = onLater) { Text("Later") }
    }
}
