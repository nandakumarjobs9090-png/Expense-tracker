package com.inpenso.app

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.inpenso.app.data.InpensoRepository
import com.inpenso.app.data.Transaction
import com.inpenso.app.data.TransactionType
import com.inpenso.app.ui.components.CategoryBadge
import com.inpenso.app.ui.theme.InpensoTheme
import com.inpenso.app.util.Money
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Currency
import java.util.Locale
import java.util.UUID

/**
 * Translucent popup sheet shown over other apps (via shake trigger or Quick Settings tile) to log a
 * transaction without bringing [MainActivity] to the front.
 */
class QuickAddActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val repository = InpensoRepository.get(this)
        val settings = repository.settings

        setContent {
            val theme by settings.theme.collectAsStateWithLifecycle()
            val currency by settings.currency.collectAsStateWithLifecycle()
            val catalog by settings.catalog.collectAsStateWithLifecycle()
            val defaultCategoryId by settings.defaultCategoryId.collectAsStateWithLifecycle()
            val lastUsedCategoryId by settings.lastUsedCategoryId.collectAsStateWithLifecycle()

            InpensoTheme(theme) {
                BackHandler { finishAndRemoveTask() }

                QuickAddSheet(
                    currency = currency,
                    catalog = catalog,
                    defaultCategoryId = defaultCategoryId,
                    lastUsedCategoryId = lastUsedCategoryId,
                    onDismiss = { finishAndRemoveTask() },
                    onSave = { amount, type, category, dateMillis ->
                        val tx = Transaction(
                            id = UUID.randomUUID().toString(),
                            title = category.displayName,
                            amount = amount,
                            dateMillis = dateMillis,
                            categoryId = category.id,
                            type = type,
                            notes = null,
                        )
                        settings.setLastUsedCategoryId(category.id)
                        (applicationContext as InpensoApplication).appScope.launch {
                            repository.save(tx)
                        }
                        Toast.makeText(
                            applicationContext,
                            "Saved ${String.format(Locale.getDefault(), "%.2f", amount)} · ${category.displayName}",
                            Toast.LENGTH_SHORT,
                        ).show()
                        finishAndRemoveTask()
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuickAddSheet(
    currency: String,
    catalog: com.inpenso.app.data.CategoryCatalog,
    defaultCategoryId: String,
    lastUsedCategoryId: String?,
    onDismiss: () -> Unit,
    onSave: (
        amount: Double,
        type: TransactionType,
        category: com.inpenso.app.data.FinanceCategory,
        dateMillis: Long,
    ) -> Unit,
) {
    val visibleCategories = remember(catalog) { catalog.visibleCategories }
    val initialCategoryId = remember(catalog, defaultCategoryId, lastUsedCategoryId) {
        val last = lastUsedCategoryId
        if (!last.isNullOrEmpty() && !catalog.isHidden(last) && visibleCategories.any { it.id == last }) {
            last
        } else {
            catalog.preferredCategoryId(defaultCategoryId)
        }
    }

    var typeKey by rememberSaveable { mutableStateOf(TransactionType.EXPENSE.key) }
    var amountText by rememberSaveable { mutableStateOf("") }
    var selectedCategoryId by rememberSaveable { mutableStateOf(initialCategoryId) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }

    var isNow by rememberSaveable { mutableStateOf(true) }
    var customEpochDay by rememberSaveable { mutableLongStateOf(LocalDate.now().toEpochDay()) }
    var customHour by rememberSaveable { mutableIntStateOf(LocalTime.now().hour) }
    var customMinute by rememberSaveable { mutableIntStateOf(LocalTime.now().minute) }

    var pendingEpochDay by remember { mutableLongStateOf(customEpochDay) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    val type = TransactionType.fromKey(typeKey)
    val currencySymbol = remember(currency) {
        runCatching { Currency.getInstance(currency).getSymbol(Locale.getDefault()) }.getOrDefault(currency)
    }

    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val categoryListState = rememberLazyListState()

    LaunchedEffect(Unit) {
        val idx = visibleCategories.indexOfFirst { it.id == selectedCategoryId }
        if (idx > 0) categoryListState.scrollToItem(idx)
        focusRequester.requestFocus()
        keyboardController?.show()
    }

    fun submit() {
        val amount = Money.parse(amountText)
        if (amount == null || !amount.isFinite() || amount <= 0.0) {
            error = "Please enter a valid amount."
            return
        }
        val category = visibleCategories.firstOrNull { it.id == selectedCategoryId }
            ?: catalog.category(selectedCategoryId)
        val dateMillis = if (isNow) {
            System.currentTimeMillis()
        } else {
            LocalDate.ofEpochDay(customEpochDay)
                .atTime(customHour, customMinute)
                .atZone(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli()
        }
        onSave(amount, type, category, dateMillis)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick = onDismiss,
            )
            .imePadding(),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                    onClick = {},
                ),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 4.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Subtle sheet handle
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(36.dp)
                        .height(4.dp)
                        .background(
                            MaterialTheme.colorScheme.outlineVariant,
                            RoundedCornerShape(2.dp),
                        ),
                )

                // (a) Expense / Income toggle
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

                // (b) Amount input
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { input ->
                        if (input.all { it.isDigit() || it == '.' || it == ',' } &&
                            input.count { it == '.' || it == ',' } <= 1
                        ) {
                            amountText = input
                            error = null
                        }
                    },
                    label = { Text("Amount") },
                    placeholder = { Text("0.00") },
                    prefix = { Text(currencySymbol) },
                    singleLine = true,
                    isError = error != null,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { submit() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                )

                error?.let {
                    Text(
                        text = it,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }

                // (c) Horizontally scrollable category chips
                LazyRow(
                    state = categoryListState,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(visibleCategories, key = { it.id }) { category ->
                        FilterChip(
                            selected = category.id == selectedCategoryId,
                            onClick = { selectedCategoryId = category.id },
                            label = { Text(category.displayName) },
                            leadingIcon = { CategoryBadge(category, size = 22.dp) },
                        )
                    }
                }

                // (d) Date/time row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = isNow,
                        onClick = { isNow = true },
                        label = { Text("Now") },
                        leadingIcon = {
                            Icon(Icons.Filled.Schedule, contentDescription = null)
                        },
                    )
                    if (!isNow) {
                        val formatted = remember(customEpochDay, customHour, customMinute) {
                            LocalDateTime.of(
                                LocalDate.ofEpochDay(customEpochDay),
                                LocalTime.of(customHour, customMinute),
                            ).format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT))
                        }
                        FilterChip(
                            selected = true,
                            onClick = {
                                pendingEpochDay = customEpochDay
                                showDatePicker = true
                            },
                            label = { Text(formatted) },
                        )
                    } else {
                        TextButton(
                            onClick = {
                                pendingEpochDay = LocalDate.now().toEpochDay()
                                showDatePicker = true
                            },
                        ) {
                            Text("Change")
                        }
                    }
                }

                // (e) Save button
                Button(
                    onClick = ::submit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                ) {
                    Text("Save")
                }
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = LocalDate.ofEpochDay(pendingEpochDay)
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant()
                .toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            pendingEpochDay = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                                .toEpochDay()
                        }
                        showDatePicker = false
                        showTimePicker = true
                    },
                ) { Text("Next") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val initialTime = remember(isNow, customHour, customMinute) {
            if (isNow) LocalTime.now() else LocalTime.of(customHour, customMinute)
        }
        val timePickerState = rememberTimePickerState(
            initialHour = initialTime.hour,
            initialMinute = initialTime.minute,
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Select time") },
            text = { TimePicker(state = timePickerState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        customEpochDay = pendingEpochDay
                        customHour = timePickerState.hour
                        customMinute = timePickerState.minute
                        isNow = false
                        showTimePicker = false
                    },
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Cancel") }
            },
        )
    }
}
