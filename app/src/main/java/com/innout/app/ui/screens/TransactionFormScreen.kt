package com.innout.app.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Schedule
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
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.innout.app.MainViewModel
import com.innout.app.data.PaymentMethod
import com.innout.app.data.Transaction
import com.innout.app.data.TransactionType
import com.innout.app.smart.AutoCategorizer
import com.innout.app.smart.ReceiptScanner
import com.innout.app.smart.TransactionTextParser
import com.innout.app.ui.components.CategoryBadge
import com.innout.app.ui.components.SectionCard
import com.innout.app.util.Money
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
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
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val catalog by vm.catalog.collectAsStateWithLifecycle()
    val currency by vm.currency.collectAsStateWithLifecycle()
    val defaultCategory by vm.defaultCategoryId.collectAsStateWithLifecycle()
    val defaultPaymentMethod by vm.defaultPaymentMethod.collectAsStateWithLifecycle()
    val learnedRules by vm.learnedCategoryRules.collectAsStateWithLifecycle()

    var typeKey by rememberSaveable { mutableStateOf(existing?.type?.key ?: TransactionType.EXPENSE.key) }
    var title by rememberSaveable { mutableStateOf(existing?.title.orEmpty()) }
    var amountText by rememberSaveable { mutableStateOf(existing?.let { Money.editable(it.amount) }.orEmpty()) }
    var categoryId by rememberSaveable {
        mutableStateOf(existing?.categoryId ?: catalog.preferredCategoryId(defaultCategory))
    }
    var categoryManuallySelected by rememberSaveable { mutableStateOf(existing != null) }
    var paymentMethodKey by rememberSaveable {
        mutableStateOf(existing?.paymentMethod?.key ?: defaultPaymentMethod.key)
    }
    val initialZdt = remember(existing?.id) {
        existing?.let { Instant.ofEpochMilli(it.dateMillis).atZone(ZoneId.systemDefault()) }
            ?: Instant.now().atZone(ZoneId.systemDefault())
    }
    var epochDay by rememberSaveable { mutableLongStateOf(initialZdt.toLocalDate().toEpochDay()) }
    var hour by rememberSaveable { mutableIntStateOf(initialZdt.hour) }
    var minute by rememberSaveable { mutableIntStateOf(initialZdt.minute) }
    var timeManuallyPicked by rememberSaveable { mutableStateOf(existing != null) }
    var notes by rememberSaveable { mutableStateOf(existing?.notes.orEmpty()) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    val voiceLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                .orEmpty()
            val parsed = TransactionTextParser.parseVoiceOrSharedText(spoken, learnedRules, catalog)
            if (parsed != null) {
                title = parsed.title
                amountText = Money.editable(parsed.amount)
                typeKey = parsed.type.key
                parsed.categoryId?.let { categoryId = it }
                error = null
            } else {
                Toast.makeText(context, "Could not detect an amount from \"$spoken\"", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val receiptLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val parsed = ReceiptScanner.scanReceipt(context, uri, learnedRules, catalog)
                if (parsed != null) {
                    title = parsed.title
                    amountText = Money.editable(parsed.amount)
                    typeKey = parsed.type.key
                    parsed.categoryId?.let { categoryId = it }
                    error = null
                } else {
                    Toast.makeText(context, "Could not find a receipt total.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val isEdit = existing != null
    val type = TransactionType.fromKey(typeKey)
    val paymentMethod = PaymentMethod.fromKey(paymentMethodKey)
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
            existing == null && !timeManuallyPicked && date == LocalDate.now() -> System.currentTimeMillis()
            else -> date.atTime(hour, minute).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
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
                paymentMethod = if (type == TransactionType.EXPENSE) paymentMethod else PaymentMethod.UNSPECIFIED,
                cardLast4 = existing?.cardLast4,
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
                    IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, contentDescription = "Cancel") }
                },
                actions = {
                    if (isEdit) {
                        IconButton(onClick = { confirmDelete = true }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete")
                        }
                    } else {
                        IconButton(
                            onClick = {
                                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                    putExtra(
                                        RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                        RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
                                    )
                                }
                                vm.suppressLockOnce = true
                                runCatching { voiceLauncher.launch(intent) }.onFailure {
                                    Toast.makeText(context, "Voice input unavailable.", Toast.LENGTH_SHORT).show()
                                }
                            },
                        ) {
                            Icon(Icons.Rounded.Mic, contentDescription = "Voice entry")
                        }
                        IconButton(
                            onClick = {
                                vm.suppressLockOnce = true
                                receiptLauncher.launch("image/*")
                            },
                        ) {
                            Icon(Icons.Rounded.CameraAlt, contentDescription = "Scan receipt")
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
                    onValueChange = { next ->
                        title = next
                        error = null
                        if (!categoryManuallySelected) {
                            AutoCategorizer.suggestCategoryId(next, learnedRules, catalog)?.let {
                                categoryId = it
                            }
                        }
                    },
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
                if (type == TransactionType.EXPENSE) {
                    Text(
                        "Payment source",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    val cardOptions = listOf(
                        PaymentMethod.DEBIT_CARD,
                        PaymentMethod.CREDIT_CARD,
                        PaymentMethod.UNSPECIFIED,
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        cardOptions.forEachIndexed { index, option ->
                            SegmentedButton(
                                selected = option == paymentMethod,
                                onClick = { paymentMethodKey = option.key },
                                shape = SegmentedButtonDefaults.itemShape(index, cardOptions.size),
                            ) { Text(option.displayName, maxLines = 1) }
                        }
                    }
                }
            }

            SectionCard(title = "Category") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    for (category in catalog.categoriesForPicker(including = categoryId)) {
                        FilterChip(
                            selected = category.id == categoryId,
                            onClick = {
                                categoryId = category.id
                                categoryManuallySelected = true
                            },
                            label = { Text(category.displayName) },
                            leadingIcon = { CategoryBadge(category, size = 22.dp) },
                        )
                    }
                }
            }

            SectionCard(title = "Date & Time") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        modifier = Modifier.weight(1.3f),
                    ) {
                        Icon(Icons.Rounded.DateRange, contentDescription = null)
                        Text(
                            text = LocalDate.ofEpochDay(epochDay)
                                .format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)),
                            modifier = Modifier.padding(start = 6.dp),
                        )
                    }
                    OutlinedButton(
                        onClick = { showTimePicker = true },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.Schedule, contentDescription = null)
                        Text(
                            text = LocalTime.of(hour, minute)
                                .format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)),
                            modifier = Modifier.padding(start = 6.dp),
                        )
                    }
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

    if (showTimePicker) {
        val timeState = rememberTimePickerState(
            initialHour = hour,
            initialMinute = minute,
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Select time") },
            text = { TimePicker(state = timeState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        hour = timeState.hour
                        minute = timeState.minute
                        timeManuallyPicked = true
                        showTimePicker = false
                    },
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Cancel") }
            },
        )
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
