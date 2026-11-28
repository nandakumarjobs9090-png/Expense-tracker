package com.innout.app

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.innout.app.data.CategoryCatalog
import com.innout.app.data.FinanceCategory
import com.innout.app.data.InNOutRepository
import com.innout.app.data.Transaction
import com.innout.app.data.TransactionType
import com.innout.app.smart.AutoCategorizer
import com.innout.app.smart.ReceiptScanner
import com.innout.app.smart.TransactionTextParser
import com.innout.app.ui.components.CategoryBadge
import com.innout.app.ui.theme.InNOutTheme
import com.innout.app.util.Money
import kotlinx.coroutines.launch
import java.io.File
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
 * Translucent popup sheet shown over other apps (via shake trigger, Quick Settings tile, widget,
 * notification, or Share sheet) to log or edit a quick transaction without opening [MainActivity].
 */
class QuickAddActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val repository = InNOutRepository.get(this)
        val settings = repository.settings

        val initialCategoryExtra = intent?.getStringExtra(EXTRA_CATEGORY_ID)
        val editTransactionIdExtra = intent?.getStringExtra(EXTRA_EDIT_TRANSACTION_ID)
        val prefillAmountExtra = if (intent?.hasExtra(EXTRA_PREFILL_AMOUNT) == true) {
            intent.getDoubleExtra(EXTRA_PREFILL_AMOUNT, 0.0).takeIf { it > 0.0 }
        } else null
        val prefillTitleExtra = intent?.getStringExtra(EXTRA_PREFILL_TITLE)
        val prefillTypeExtra = intent?.getStringExtra(EXTRA_PREFILL_TYPE)

        setContent {
            val theme by settings.theme.collectAsStateWithLifecycle()
            val currency by settings.currency.collectAsStateWithLifecycle()
            val catalog by settings.catalog.collectAsStateWithLifecycle()
            val defaultCategoryId by settings.defaultCategoryId.collectAsStateWithLifecycle()
            val lastUsedCategoryId by settings.lastUsedCategoryId.collectAsStateWithLifecycle()
            val favouriteCategoryIds by settings.favouriteCategoryIds.collectAsStateWithLifecycle()
            val quickAmounts by settings.quickAmounts.collectAsStateWithLifecycle()
            val lastQuickTxId by settings.lastQuickTransactionId.collectAsStateWithLifecycle()
            val learnedRules by settings.learnedCategoryRules.collectAsStateWithLifecycle()

            var lastQuickTx by remember { mutableStateOf<Transaction?>(null) }
            var directEditTx by remember { mutableStateOf<Transaction?>(null) }

            LaunchedEffect(lastQuickTxId) {
                lastQuickTx = lastQuickTxId?.let { repository.transactionById(it) }
            }
            LaunchedEffect(editTransactionIdExtra) {
                if (!editTransactionIdExtra.isNullOrBlank()) {
                    directEditTx = repository.transactionById(editTransactionIdExtra)
                }
            }

            InNOutTheme(theme) {
                BackHandler { finishAndRemoveTask() }

                QuickAddSheet(
                    currency = currency,
                    catalog = catalog,
                    defaultCategoryId = defaultCategoryId,
                    lastUsedCategoryId = lastUsedCategoryId,
                    favouriteCategoryIds = favouriteCategoryIds,
                    quickAmounts = quickAmounts,
                    learnedRules = learnedRules,
                    lastQuickTx = lastQuickTx,
                    directEditTx = directEditTx,
                    initialCategoryExtra = initialCategoryExtra,
                    prefillAmount = prefillAmountExtra,
                    prefillTitle = prefillTitleExtra,
                    prefillTypeKey = prefillTypeExtra,
                    onToggleFavourite = { catId ->
                        settings.toggleFavouriteCategory(catId)
                        (applicationContext as InNOutApplication).appScope.launch {
                            repository.refreshWidget()
                        }
                    },
                    onUndoLast = { tx ->
                        settings.setLastQuickTransactionId(null)
                        (applicationContext as InNOutApplication).appScope.launch {
                            repository.delete(listOf(tx.id))
                        }
                        Toast.makeText(applicationContext, "Undid ${tx.title}", Toast.LENGTH_SHORT).show()
                        finishAndRemoveTask()
                    },
                    onDismiss = { finishAndRemoveTask() },
                    onSave = { existingId, titleOverride, amount, type, category, dateMillis ->
                        val txId = existingId ?: UUID.randomUUID().toString()
                        val resolvedTitle = titleOverride?.trim()?.takeIf { it.isNotEmpty() } ?: category.displayName
                        val tx = Transaction(
                            id = txId,
                            title = resolvedTitle,
                            amount = amount,
                            dateMillis = dateMillis,
                            categoryId = category.id,
                            type = type,
                            notes = null,
                        )
                        settings.setLastUsedCategoryId(category.id)
                        settings.setLastQuickTransactionId(tx.id)
                        (applicationContext as InNOutApplication).appScope.launch {
                            repository.save(tx)
                        }
                        Toast.makeText(
                            applicationContext,
                            "Saved ${String.format(Locale.getDefault(), "%.2f", amount)} · $resolvedTitle",
                            Toast.LENGTH_SHORT,
                        ).show()
                        finishAndRemoveTask()
                    },
                )
            }
        }
    }

    companion object {
        const val EXTRA_CATEGORY_ID = "extra_category_id"
        const val EXTRA_EDIT_TRANSACTION_ID = "extra_edit_transaction_id"
        const val EXTRA_PREFILL_AMOUNT = "extra_prefill_amount"
        const val EXTRA_PREFILL_TITLE = "extra_prefill_title"
        const val EXTRA_PREFILL_TYPE = "extra_prefill_type"
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun QuickAddSheet(
    currency: String,
    catalog: CategoryCatalog,
    defaultCategoryId: String,
    lastUsedCategoryId: String?,
    favouriteCategoryIds: List<String>,
    quickAmounts: List<Double>,
    learnedRules: Map<String, String>,
    lastQuickTx: Transaction?,
    directEditTx: Transaction?,
    initialCategoryExtra: String?,
    prefillAmount: Double?,
    prefillTitle: String?,
    prefillTypeKey: String?,
    onToggleFavourite: (String) -> Unit,
    onUndoLast: (Transaction) -> Unit,
    onDismiss: () -> Unit,
    onSave: (
        existingId: String?,
        titleOverride: String?,
        amount: Double,
        type: TransactionType,
        category: FinanceCategory,
        dateMillis: Long,
    ) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val visibleCategories = remember(catalog) { catalog.visibleCategories }
    val orderedCategories = remember(visibleCategories, favouriteCategoryIds) {
        val favSet = favouriteCategoryIds.toSet()
        val favs = visibleCategories.filter { it.id in favSet }
        val rest = visibleCategories.filter { it.id !in favSet }
        favs + rest
    }

    val initialCategoryId = remember(catalog, defaultCategoryId, lastUsedCategoryId, initialCategoryExtra) {
        val requested = initialCategoryExtra?.takeIf {
            !catalog.isHidden(it) && visibleCategories.any { cat -> cat.id == it }
        }
        val last = lastUsedCategoryId?.takeIf {
            !catalog.isHidden(it) && visibleCategories.any { cat -> cat.id == it }
        }
        requested ?: last ?: catalog.preferredCategoryId(defaultCategoryId)
    }

    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    var itemText by rememberSaveable { mutableStateOf(prefillTitle.orEmpty()) }
    var categoryManuallySelected by rememberSaveable { mutableStateOf(initialCategoryExtra != null) }
    var typeKey by rememberSaveable { mutableStateOf(prefillTypeKey ?: TransactionType.EXPENSE.key) }
    var amountText by rememberSaveable {
        mutableStateOf(prefillAmount?.let { Money.editable(it) }.orEmpty())
    }
    var selectedCategoryId by rememberSaveable { mutableStateOf(initialCategoryId) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }

    var isNow by rememberSaveable { mutableStateOf(true) }
    var customEpochDay by rememberSaveable { mutableLongStateOf(LocalDate.now().toEpochDay()) }
    var customHour by rememberSaveable { mutableIntStateOf(LocalTime.now().hour) }
    var customMinute by rememberSaveable { mutableIntStateOf(LocalTime.now().minute) }

    var pendingEpochDay by remember { mutableLongStateOf(customEpochDay) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showScanMenu by remember { mutableStateOf(false) }
    var pendingPhotoUri by remember { mutableStateOf<Uri?>(null) }

    fun loadForEdit(tx: Transaction) {
        editingId = tx.id
        itemText = tx.title
        typeKey = tx.type.key
        amountText = Money.editable(tx.amount)
        selectedCategoryId = tx.categoryId
        categoryManuallySelected = true
        val zdt = Instant.ofEpochMilli(tx.dateMillis).atZone(ZoneId.systemDefault())
        customEpochDay = zdt.toLocalDate().toEpochDay()
        customHour = zdt.hour
        customMinute = zdt.minute
        isNow = false
        error = null
    }

    LaunchedEffect(directEditTx?.id) {
        directEditTx?.let(::loadForEdit)
    }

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
                amountText = Money.editable(parsed.amount)
                typeKey = parsed.type.key
                itemText = parsed.title
                parsed.categoryId?.let {
                    selectedCategoryId = it
                    categoryManuallySelected = false
                }
                error = null
            } else {
                Toast.makeText(context, "Could not detect an amount from \"$spoken\"", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun handleReceiptUri(uri: Uri) {
        scope.launch {
            val parsed = ReceiptScanner.scanReceipt(context, uri, learnedRules, catalog)
            if (parsed != null) {
                amountText = Money.editable(parsed.amount)
                typeKey = parsed.type.key
                itemText = parsed.title
                parsed.categoryId?.let {
                    selectedCategoryId = it
                    categoryManuallySelected = false
                }
                error = null
                Toast.makeText(context, "Scanned ${parsed.title}", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Could not find a receipt total.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri -> uri?.let { handleReceiptUri(it) } }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingPhotoUri
        if (success && uri != null) handleReceiptUri(uri)
    }

    val type = TransactionType.fromKey(typeKey)
    val currencySymbol = remember(currency) {
        runCatching { Currency.getInstance(currency).getSymbol(Locale.getDefault()) }.getOrDefault(currency)
    }

    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val categoryListState = rememberLazyListState()

    LaunchedEffect(Unit) {
        val idx = orderedCategories.indexOfFirst { it.id == selectedCategoryId }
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
        onSave(editingId, itemText, amount, type, category, dateMillis)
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
        val colors = InNOutTheme.colors
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                    onClick = {},
                ),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            color = if (colors.isDark) colors.heroCard else MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, if (colors.isDark) colors.heroBorder else MaterialTheme.colorScheme.outlineVariant),
            tonalElevation = 0.dp,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(colors.heroAccent),
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = if (editingId != null) "EDIT ENTRY" else "QUICK ADD",
                            style = MaterialTheme.typography.labelMedium,
                            letterSpacing = 1.2.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Box(
                            modifier = Modifier
                                .width(36.dp)
                                .height(4.dp)
                                .background(
                                    MaterialTheme.colorScheme.outlineVariant,
                                    RoundedCornerShape(2.dp),
                                ),
                        )
                        Text(
                            text = "IN N OUT",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }

                // Undo / edit last quick entry bar
                if (editingId == null && lastQuickTx != null) {
                    val lastCat = catalog.category(lastQuickTx.categoryId)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                MaterialTheme.colorScheme.surfaceContainerHigh,
                                RoundedCornerShape(12.dp),
                            )
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Last: ${Money.editable(lastQuickTx.amount)} · ${lastCat.displayName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = { loadForEdit(lastQuickTx) }) { Text("Edit") }
                        TextButton(onClick = { onUndoLast(lastQuickTx) }) {
                            Text("Undo", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }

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

                // (b) Amount input + Voice + Receipt Scan actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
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
                            .weight(1f)
                            .focusRequester(focusRequester),
                    )
                    IconButton(
                        onClick = {
                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(
                                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
                                )
                                putExtra(RecognizerIntent.EXTRA_PROMPT, "e.g. Spent 250 on Swiggy")
                            }
                            runCatching { voiceLauncher.launch(intent) }.onFailure {
                                Toast.makeText(context, "Voice input unavailable on this device.", Toast.LENGTH_SHORT).show()
                            }
                        },
                    ) {
                        Icon(Icons.Filled.Mic, contentDescription = "Voice entry")
                    }
                    IconButton(onClick = { showScanMenu = true }) {
                        Icon(Icons.Filled.CameraAlt, contentDescription = "Scan receipt")
                    }
                }

                // Item (for Expense) or Source / Note (for Income)
                OutlinedTextField(
                    value = itemText,
                    onValueChange = { next ->
                        itemText = next
                        if (!categoryManuallySelected) {
                            AutoCategorizer.suggestCategoryId(next, learnedRules, catalog)?.let {
                                selectedCategoryId = it
                            }
                        }
                    },
                    label = {
                        Text(
                            if (type == TransactionType.EXPENSE) "Item / merchant (optional)"
                            else "Source / note (optional)"
                        )
                    },
                    placeholder = {
                        Text(
                            if (type == TransactionType.EXPENSE) "e.g. Coffee, Swiggy, Groceries"
                            else "e.g. Salary, Freelance, Refund"
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submit() }),
                    modifier = Modifier.fillMaxWidth(),
                )

                // Quick-amount chips
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(quickAmounts) { quick ->
                        val label = Money.editable(quick)
                        FilterChip(
                            selected = amountText == label,
                            onClick = {
                                amountText = label
                                error = null
                            },
                            label = { Text("$currencySymbol$label") },
                        )
                    }
                }

                error?.let {
                    Text(
                        text = it,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }

                // (c) Favourite + visible category chips (tap to select, long-press to pin/unpin favourite)
                val favSet = remember(favouriteCategoryIds) { favouriteCategoryIds.toSet() }
                LazyRow(
                    state = categoryListState,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(orderedCategories, key = { it.id }) { category ->
                        val selected = category.id == selectedCategoryId
                        val isFav = category.id in favSet
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .combinedClickable(
                                    onClick = {
                                        selectedCategoryId = category.id
                                        categoryManuallySelected = true
                                    },
                                    onLongClick = {
                                        onToggleFavourite(category.id)
                                        val msg = if (isFav) "Removed ${category.displayName} from favourites"
                                        else "Pinned ${category.displayName} as favourite"
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    },
                                ),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                CategoryBadge(category, size = 22.dp)
                                if (isFav) {
                                    Icon(
                                        Icons.Filled.Star,
                                        contentDescription = "Favourite",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                                Text(
                                    text = category.displayName,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                )
                            }
                        }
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
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.heroAccent,
                        contentColor = Color(0xFF0F2E22),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                ) {
                    Text(
                        text = if (editingId != null) "Update" else "Save",
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            }
        }
    }

    if (showScanMenu) {
        AlertDialog(
            onDismissRequest = { showScanMenu = false },
            title = { Text("Scan receipt") },
            text = { Text("Capture a receipt photo or pick one from your gallery to extract the total.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showScanMenu = false
                        val dir = File(context.cacheDir, "scans").apply { mkdirs() }
                        val file = File(dir, "receipt_${System.currentTimeMillis()}.jpg")
                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                        pendingPhotoUri = uri
                        runCatching { cameraLauncher.launch(uri) }.onFailure {
                            Toast.makeText(context, "Camera unavailable.", Toast.LENGTH_SHORT).show()
                        }
                    },
                ) {
                    Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.padding(end = 6.dp))
                    Text("Camera")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showScanMenu = false
                        galleryLauncher.launch("image/*")
                    },
                ) {
                    Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.padding(end = 6.dp))
                    Text("Gallery")
                }
            },
        )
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
