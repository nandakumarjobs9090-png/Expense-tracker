package com.innout.app

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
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
    Tab(Routes.HOME, "Home", Icons.Filled.Home),
    Tab(Routes.ANALYTICS, "Analytics", Icons.Filled.PieChart),
    Tab(Routes.TRANSACTIONS, "Transactions", Icons.Filled.Receipt),
    Tab(Routes.SETTINGS, "Settings", Icons.Filled.Settings),
)

/**
 * App shell: bottom navigation for the four tabs, a shared snackbar host, and full-screen routes for the
 * add/edit form and category management.
 *
 * [addRequest] is bumped by the activity each time the "Add transaction" shortcut or widget button launches
 * the app; any value above zero opens the add form once per change.
 */
@Composable
fun InNOutApp(vm: MainViewModel, addRequest: Int) {
    val context = LocalContext.current
    val nav = rememberNavController()
    val snackbar = remember { SnackbarHostState() }
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route
    val updateInfo by vm.updateInfo.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        vm.messages.collect { message ->
            snackbar.currentSnackbarData?.dismiss()
            val result = snackbar.showSnackbar(
                message = message.text,
                actionLabel = message.actionLabel,
                withDismissAction = message.actionLabel == null,
                // Without this, a snackbar with an action never times out and blocks later messages.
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
        // Each screen has its own Scaffold that handles insets; the shell only reserves bar space.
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
                                    selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.onBackground,
                                    indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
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
        AlertDialog(
            onDismissRequest = vm::dismissUpdate,
            title = { Text(info.title) },
            text = { Text(info.message) },
            confirmButton = {
                TextButton(
                    onClick = {
                        vm.dismissUpdate()
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(info.url)))
                        }
                    },
                ) { Text("Get update") }
            },
            dismissButton = {
                TextButton(onClick = vm::dismissUpdate) { Text("Later") }
            },
        )
    }
}
