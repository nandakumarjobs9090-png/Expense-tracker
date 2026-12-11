package com.innout.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.innout.app.MainViewModel
import com.innout.app.data.FinanceCategory
import com.innout.app.ui.components.AppIcon
import com.innout.app.ui.components.AppIcons
import com.innout.app.ui.components.CategoryBadge
import com.innout.app.ui.components.EmptyNote
import com.innout.app.ui.components.SectionCard
import com.innout.app.ui.components.categoryPalette
import com.innout.app.ui.theme.parseHexColor

/** Which editor is open: nothing, a new category, or an existing one (by id). */
private sealed interface EditorTarget {
    data object New : EditorTarget
    data class Existing(val id: String) : EditorTarget
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryManagementScreen(vm: MainViewModel, onBack: () -> Unit) {
    val catalog by vm.catalog.collectAsStateWithLifecycle()
    var editor by remember { mutableStateOf<EditorTarget?>(null) }

    val visible = catalog.visibleCategories
    val hidden = catalog.hiddenCategories

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Categories") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { editor = EditorTarget.New }) {
                Icon(Icons.Rounded.Add, contentDescription = "Add category")
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SectionCard(title = "Active") {
                Text(
                    "These appear when adding a transaction. Hiding a category keeps it on past " +
                        "transactions. At least one category must stay active.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                visible.forEachIndexed { index, category ->
                    if (index > 0) HorizontalDivider()
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        CategoryBadge(category)
                        Text(
                            category.displayName,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 8.dp),
                        )
                        IconButton(
                            onClick = { vm.updateCatalog { it.moving(category.id, -1) } },
                            enabled = index > 0,
                        ) { Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Move up") }
                        IconButton(
                            onClick = { vm.updateCatalog { it.moving(category.id, 1) } },
                            enabled = index < visible.lastIndex,
                        ) { Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Move down") }
                        IconButton(onClick = { editor = EditorTarget.Existing(category.id) }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit")
                        }
                        IconButton(
                            onClick = { vm.updateCatalog { it.hiding(category) } },
                            enabled = visible.size > 1,
                        ) { Icon(Icons.Rounded.VisibilityOff, contentDescription = "Hide") }
                    }
                }
            }

            SectionCard(title = "Hidden") {
                if (hidden.isEmpty()) {
                    EmptyNote("No hidden categories.")
                } else {
                    hidden.forEachIndexed { index, category ->
                        if (index > 0) HorizontalDivider()
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            CategoryBadge(category)
                            Text(
                                category.displayName,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(onClick = { vm.updateCatalog { it.restoring(category) } }) {
                                Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text("  Restore")
                            }
                        }
                    }
                }
            }
        }
    }

    when (val target = editor) {
        null -> Unit
        EditorTarget.New -> CategoryEditorDialog(
            initial = null,
            canReset = false,
            onDismiss = { editor = null },
            onReset = null,
            onSave = { name, iconKey, colorHex ->
                vm.updateCatalog { it.adding(name, iconKey, colorHex) }
                editor = null
            },
        )
        is EditorTarget.Existing -> {
            val category = catalog.category(target.id)
            CategoryEditorDialog(
                initial = category,
                canReset = !category.isCustom && catalog.hasBuiltInOverride(category.id),
                onDismiss = { editor = null },
                onReset = {
                    vm.updateCatalog { it.resettingOverride(category.id) }
                    editor = null
                },
                onSave = { name, iconKey, colorHex ->
                    vm.updateCatalog {
                        it.updating(category.copy(name = name.trim(), iconKey = iconKey, colorHex = colorHex))
                    }
                    editor = null
                },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryEditorDialog(
    initial: FinanceCategory?,
    canReset: Boolean,
    onDismiss: () -> Unit,
    onReset: (() -> Unit)?,
    onSave: (name: String, iconKey: String, colorHex: String) -> Unit,
) {
    var name by rememberSaveable(initial?.id) { mutableStateOf(initial?.name.orEmpty()) }
    var iconKey by rememberSaveable(initial?.id) { mutableStateOf(initial?.iconKey ?: AppIcons.pickable.first()) }
    var colorHex by rememberSaveable(initial?.id) { mutableStateOf(initial?.colorHex ?: categoryPalette.first()) }

    val canSave = name.isNotBlank()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "New category" else "Edit category") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 30) name = it },
                    label = { Text("Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                Text("Icon", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AppIcons.pickable.forEach { key ->
                        val selected = key == iconKey
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(
                                    if (selected) parseHexColor(colorHex) else MaterialTheme.colorScheme.surfaceContainerHigh,
                                    RoundedCornerShape(10.dp),
                                )
                                .clickable { iconKey = key },
                            contentAlignment = Alignment.Center,
                        ) {
                            AppIcon(
                                key,
                                modifier = Modifier.size(22.dp),
                                tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                Text("Colour", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    categoryPalette.forEach { hex ->
                        val selected = hex.equals(colorHex, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .background(parseHexColor(hex), CircleShape)
                                .then(
                                    if (selected) Modifier.border(
                                        BorderStroke(3.dp, MaterialTheme.colorScheme.onSurface), CircleShape
                                    ) else Modifier
                                )
                                .clickable { colorHex = hex },
                        )
                    }
                }

                if (canReset && onReset != null) {
                    TextButton(onClick = onReset) { Text("Reset to default") }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(name, iconKey, colorHex) }, enabled = canSave) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
