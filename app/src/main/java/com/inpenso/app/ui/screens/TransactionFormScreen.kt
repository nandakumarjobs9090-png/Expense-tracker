package com.inpenso.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.inpenso.app.MainViewModel
import com.inpenso.app.data.Transaction
import com.inpenso.app.data.TransactionType
import com.inpenso.app.ui.components.CategoryBadge
import com.inpenso.app.ui.components.SectionCard
import com.inpenso.app.util.Money
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Currency
import java.util.Locale
import java.util.UUID

/** Add (transactionId == null) or edit a transaction. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TransactionFormScreen(
    vm: MainViewModel,
    transactionId: String?,
    onClose: () -> Unit,
) {
    val existing = remember(transactionId) { transactionId?.let(vm::transaction) }
    val catalog by vm.catalog.collectAsStateWithLifecycle()
    val currency by vm.currency.collectAsStateWithLifecycle()
    val defaultCategory by vm.defaultCategoryId.collectAsStateWithLifecycle()

    var typeKey by rememberSaveable { mutableStateOf(existing?.type?.key ?: TransactionType.EXPENSE.key) }
    var title by rememberSaveable { mutableStateOf(existing?.title.orEmpty()) }
    var amountText by rememberSaveable { mutableStateOf(existing?.let { Money.editable(it.amount) }.orEmpty()) }
    var categoryId by rememberSaveable {
        mutableStateOf(existing?.categoryId ?: catalog.preferredCategoryId(defaultCategory))
    }
    var epochDay by rememberSaveable { mutableLongStateOf((existing?.localDate ?: LocalDate.now()).toEpochDay()) }
    var notes by rememberSaveable { mutableStateOf(existing?.notes.orEmpty()) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    val isEdit = existing != null
    val type = TransactionType.fromKey(typeKey)
    val currencySymbol = remember(currency) {
        runCatching { Currency.getInstance(currency).getSymbol(Locale.getDefault()) }.getOrDefault(currency)
    }
    val formValid = title.isNotBlank() && amountText.isNotBlank()

    fun save() {
        val trimmedTitle = title.trim()
        if (trimmedTitle.isEmpty()) { error = "Please enter a title."; return }
        if (amountText.isBlank()) { error = "Please enter an amount."; return }
        val amount = Money.parse(amountText)
        if (amount == null || !amount.isFinite() || amount <= 0.0) { error = "Please enter a valid amount."; return }

        val date = LocalDate.ofEpochDay(epochDay)
        val millis = when {
            // Keep the original time of day when the date wasn't touched, so ordering stays stable.
            existing != null && existing.localDate == date -> existing.dateMillis
            date == LocalDate.now() -> System.currentTimeMillis()
            else -> date.atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        }

        vm.saveTransaction(
            Transaction(
                id = existing?.id ?: UUID.randomUUID().toString(),
                title = trimmedTitle,
                amount = amount,
                dateMillis = millis,
                categoryId = categoryId,
                type = type,
                notes = notes.trim().ifEmpty { null },
            )
        )
        vm.notify(if (isEdit) "Transaction updated" else "Transaction added")
        onClose()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isEdit) "Edit Transaction" else "Add Transaction") },
                navigationIcon = {
                    IconButton(onClick = onClose) { Icon(Icons.Filled.Close, contentDescription = "Cancel") }
                },
                actions = {
                    if (isEdit) {
                        IconButton(onClick = { confirmDelete = true }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete")
                        }
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SectionCard(title = "Transaction Details") {
                val types = TransactionType.entries
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    types.forEachIndexed { index, option ->
                        SegmentedButton(
                            selected = option == type,
                            onClick = { typeKey = option.key },
                            shape = SegmentedButtonDefaults.itemShape(index, types.size),
                        ) { Text(option.displayName) }
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; error = null },
                    label = { Text("Title") },
                    placeholder = { Text(if (type == TransactionType.EXPENSE) "Expense title" else "Income title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { input ->
                        // Digits plus at most one decimal separator.
                        if (input.all { it.isDigit() || it == '.' || it == ',' } &&
                            input.count { it == '.' || it == ',' } <= 1
                        ) {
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
            }

            SectionCard(title = "Category") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    for (category in catalog.categoriesForPicker(including = categoryId)) {
                        FilterChip(
                            selected = category.id == categoryId,
                            onClick = { categoryId = category.id },
                            label = { Text(category.displayName) },
                            leadingIcon = { CategoryBadge(category, size = 22.dp) },
                        )
                    }
                }
            }

            SectionCard(title = "Date") {
                OutlinedButton(onClick = { showDatePicker = true }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.DateRange, contentDescription = null)
                    Text(
                        text = LocalDate.ofEpochDay(epochDay)
                            .format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)),
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }

            SectionCard(title = "Notes (Optional)") {
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            error?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }

            Button(
                onClick = ::save,
                enabled = formValid,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) { Text(if (isEdit) "Save Changes" else "Save Transaction") }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = LocalDate.ofEpochDay(epochDay)
                .atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        // The Material date picker reports midnight UTC of the chosen day.
                        epochDay = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate().toEpochDay()
                    }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } },
        ) { DatePicker(state = pickerState) }
    }

    if (confirmDelete && existing != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete transaction?") },
            text = { Text("\"${existing.title}\" will be removed.") },
            confirmButton = {
                TextButton(onClick = {
                    vm.deleteTransactions(listOf(existing))
                    confirmDelete = false
                    vm.notify("Transaction deleted")
                    onClose()
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
        )
    }
}
