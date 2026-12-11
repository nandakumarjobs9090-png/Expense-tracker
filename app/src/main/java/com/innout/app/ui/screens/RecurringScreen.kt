package com.innout.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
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
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.innout.app.MainViewModel
import com.innout.app.data.CategoryCatalog
import com.innout.app.data.RecurrenceFrequency
import com.innout.app.data.RecurringTransaction
import com.innout.app.data.TransactionType
import com.innout.app.ui.components.CategoryBadge
import com.innout.app.ui.components.EmptyNote
import com.innout.app.ui.components.SectionCard
import com.innout.app.ui.theme.InNOutTheme
import com.innout.app.util.Money
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Currency
import java.util.Locale
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecurringScreen(vm: MainViewModel, onBack: () -> Unit) {
    val rules by vm.recurringTransactions.collectAsStateWithLifecycle()
    val catalog by vm.catalog.collectAsStateWithLifecycle()
    val currency by vm.currency.collectAsStateWithLifecycle()
    val defaultCategoryId by vm.defaultCategoryId.collectAsStateWithLifecycle()

    var editingRule by remember { mutableStateOf<RecurringTransaction?>(null) }
    var creatingNew by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Recurring Transactions") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { creatingNew = true }) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add recurring")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SectionCard {
                Text(
                    "Rent, subscriptions, and salary rules are added automatically on their due dates.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (rules.isEmpty()) {
                    EmptyNote("No recurring transactions yet")
                } else {
                    rules.sortedBy { it.nextDueDate }.forEachIndexed { index, rule ->
                        val category = catalog.category(rule.categoryId)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { editingRule = rule }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CategoryBadge(category, size = 32.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rule.title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                                val nextStr = rule.nextDueDate.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))
                                Text(
                                    "${rule.frequency.displayName} · Next: $nextStr",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                text = (if (rule.type == TransactionType.INCOME) "+" else "") +
                                    Money.format(rule.amount, currency),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (rule.type == TransactionType.INCOME) InNOutTheme.colors.income else MaterialTheme.colorScheme.onSurface,
                            )
                            Switch(
                                checked = rule.enabled,
                                onCheckedChange = { vm.saveRecurring(rule.copy(enabled = it)) },
                            )
                        }
                        if (index != rules.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                }
            }
        }
    }

    if (creatingNew || editingRule != null) {
        RecurringRuleDialog(
            initial = editingRule,
            catalog = catalog,
            currency = currency,
            defaultCategoryId = defaultCategoryId,
            onDismiss = {
                creatingNew = false
                editingRule = null
            },
            onSave = { rule ->
                vm.saveRecurring(rule)
                creatingNew = false
                editingRule = null
                vm.notify("Recurring rule saved")
            },
            onDelete = editingRule?.let { rule ->
                {
                    vm.deleteRecurring(rule.id)
                    editingRule = null
                    vm.notify("Recurring rule deleted")
                }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecurringRuleDialog(
    initial: RecurringTransaction?,
    catalog: CategoryCatalog,
    currency: String,
    defaultCategoryId: String,
    onDismiss: () -> Unit,
    onSave: (RecurringTransaction) -> Unit,
    onDelete: (() -> Unit)?,
) {
    var typeKey by rememberSaveable { mutableStateOf(initial?.type?.key ?: TransactionType.EXPENSE.key) }
    var title by rememberSaveable { mutableStateOf(initial?.title.orEmpty()) }
    var amountText by rememberSaveable { mutableStateOf(initial?.let { Money.editable(it.amount) }.orEmpty()) }
    var categoryId by rememberSaveable { mutableStateOf(initial?.categoryId ?: catalog.preferredCategoryId(defaultCategoryId)) }
    var freqKey by rememberSaveable { mutableStateOf(initial?.frequency?.key ?: RecurrenceFrequency.MONTHLY.key) }
    var nextEpochDay by rememberSaveable { mutableLongStateOf((initial?.nextDueDate ?: LocalDate.now()).toEpochDay()) }
    var notifyWhenAdded by rememberSaveable { mutableStateOf(initial?.notifyWhenAdded ?: true) }
    var error by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var catExpanded by remember { mutableStateOf(false) }

    val type = TransactionType.fromKey(typeKey)
    val frequency = RecurrenceFrequency.fromKey(freqKey)
    val currencySymbol = remember(currency) {
        runCatching { Currency.getInstance(currency).getSymbol(Locale.getDefault()) }.getOrDefault(currency)
    }
    val pickableCategories = remember(catalog, categoryId) { catalog.categoriesForPicker(including = categoryId) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(if (initial == null) "New Recurring Rule" else "Edit Recurring Rule")
                if (onDelete != null) {
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    TransactionType.entries.forEachIndexed { index, option ->
                        SegmentedButton(
                            selected = option == type,
                            onClick = { typeKey = option.key },
                            shape = SegmentedButtonDefaults.itemShape(index, TransactionType.entries.size),
                        ) { Text(option.displayName) }
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; error = null },
                    label = { Text("Title (e.g. Rent, Salary)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { input ->
                        if (input.all { it.isDigit() || it == '.' || it == ',' } && input.count { it == '.' || it == ',' } <= 1) {
                            amountText = input
                            error = null
                        }
                    },
                    label = { Text("Amount") },
                    prefix = { Text(currencySymbol) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
                ExposedDropdownMenuBox(expanded = catExpanded, onExpandedChange = { catExpanded = it }) {
                    OutlinedTextField(
                        value = catalog.category(categoryId).displayName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Category") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth(),
                    )
                    ExposedDropdownMenu(expanded = catExpanded, onDismissRequest = { catExpanded = false }) {
                        pickableCategories.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat.displayName) },
                                onClick = {
                                    categoryId = cat.id
                                    catExpanded = false
                                },
                            )
                        }
                    }
                }
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    RecurrenceFrequency.entries.forEachIndexed { index, option ->
                        SegmentedButton(
                            selected = option == frequency,
                            onClick = { freqKey = option.key },
                            shape = SegmentedButtonDefaults.itemShape(index, RecurrenceFrequency.entries.size),
                        ) { Text(option.displayName, style = MaterialTheme.typography.labelSmall, maxLines = 1) }
                    }
                }
                OutlinedButton(onClick = { showDatePicker = true }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.DateRange, contentDescription = null)
                    Text(
                        "Next due: ${LocalDate.ofEpochDay(nextEpochDay).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))}",
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Notify when added", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = notifyWhenAdded, onCheckedChange = { notifyWhenAdded = it })
                }
                error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val trimmed = title.trim()
                    val parsed = Money.parse(amountText)
                    when {
                        trimmed.isEmpty() -> error = "Enter a title."
                        parsed == null || !parsed.isFinite() || parsed <= 0.0 -> error = "Enter a valid amount."
                        else -> onSave(
                            RecurringTransaction(
                                id = initial?.id ?: UUID.randomUUID().toString(),
                                title = trimmed,
                                amount = parsed,
                                categoryId = categoryId,
                                type = type,
                                notes = initial?.notes,
                                frequency = frequency,
                                nextDueDate = LocalDate.ofEpochDay(nextEpochDay),
                                notifyWhenAdded = notifyWhenAdded,
                                enabled = initial?.enabled ?: true,
                            )
                        )
                    }
                },
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )

    if (showDatePicker) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = LocalDate.ofEpochDay(nextEpochDay)
                .atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { millis ->
                        nextEpochDay = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate().toEpochDay()
                    }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } },
        ) { DatePicker(state = state) }
    }
}
