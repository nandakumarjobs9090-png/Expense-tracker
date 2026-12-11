package com.innout.app

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.innout.app.data.AnalyticsCalculator
import com.innout.app.data.CategoryCatalog
import com.innout.app.data.FinanceCategory
import com.innout.app.data.InNOutRepository
import com.innout.app.data.PaymentMethod
import com.innout.app.data.Transaction
import com.innout.app.data.TransactionType
import com.innout.app.notifications.NotificationHelper
import com.innout.app.smart.AutoCategorizer
import com.innout.app.ui.components.CategoryBadge
import com.innout.app.ui.theme.InNOutTheme
import com.innout.app.util.Money
import kotlinx.coroutines.delay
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

private val IslandBg = Color(0xFF0A0C0E)
private val IslandSurface = Color(0xFF15181C)
private val IslandBorder = Color(0xFF252A30)
private val IslandInk = Color(0xFFF3F6F8)
private val IslandMuted = Color(0xFF939CA6)
private val IslandActionBlue = Color(0xFF3474FF)
private val IslandDebitCoral = Color(0xFFFF6B5E)
private val IslandCreditSky = Color(0xFF60A5FA)
private val IslandAmber = Color(0xFFF59E0B)
private val IslandConfirmGreen = Color(0xFF3DDC84)

private const val LAST_ENTRY_VISIBLE_WINDOW_MS = 60_000L

private data class ConfirmedIslandInfo(
    val transaction: Transaction,
    val categoryName: String,
    val budgetRatio: Float?,
    val budgetPercentLabel: String?,
    val learnedRuleKey: String?,
)

/**
 * Floating top Dynamic Island popup shown over other apps (via bank SMS capture, notification,
 * shake trigger, Quick Settings tile, widget, or Share sheet) for fast expense logging and
 * Debit/Credit card classification without opening [MainActivity].
 */
class QuickAddActivity : ComponentActivity() {

    private var activeIntent by mutableStateOf<Intent?>(null)
    private var intentVersion by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        activeIntent = intent

        val repository = InNOutRepository.get(this)
        val settings = repository.settings

        setContent {
            val currentIntent = activeIntent
            val launchKey = intentVersion
            val theme by settings.theme.collectAsStateWithLifecycle()
            val currency by settings.currency.collectAsStateWithLifecycle()
            val catalog by settings.catalog.collectAsStateWithLifecycle()
            val defaultCategoryId by settings.defaultCategoryId.collectAsStateWithLifecycle()
            val defaultPaymentMethod by settings.defaultPaymentMethod.collectAsStateWithLifecycle()
            val lastUsedCategoryId by settings.lastUsedCategoryId.collectAsStateWithLifecycle()
            val favouriteCategoryIds by settings.favouriteCategoryIds.collectAsStateWithLifecycle()
            val lastQuickTxId by settings.lastQuickTransactionId.collectAsStateWithLifecycle()
            val lastQuickSavedAtMillis by settings.lastQuickSavedAtMillis.collectAsStateWithLifecycle()
            val learnedRules by settings.learnedCategoryRules.collectAsStateWithLifecycle()
            val transactions by repository.transactions.collectAsStateWithLifecycle(initialValue = emptyList())
            val budgets by repository.budgets.collectAsStateWithLifecycle(initialValue = emptyMap())

            val initialCategoryExtra = currentIntent?.getStringExtra(EXTRA_CATEGORY_ID)
            val editTransactionIdExtra = currentIntent?.getStringExtra(EXTRA_EDIT_TRANSACTION_ID)
            val prefillAmountExtra = if (currentIntent?.hasExtra(EXTRA_PREFILL_AMOUNT) == true) {
                currentIntent.getDoubleExtra(EXTRA_PREFILL_AMOUNT, 0.0).takeIf { it > 0.0 }
            } else null
            val prefillTitleExtra = currentIntent?.getStringExtra(EXTRA_PREFILL_TITLE)
            val prefillTypeExtra = currentIntent?.getStringExtra(EXTRA_PREFILL_TYPE)
            val prefillPaymentMethodExtra = currentIntent?.getStringExtra(EXTRA_PREFILL_PAYMENT_METHOD)
            val cardLast4Extra = currentIntent?.getStringExtra(EXTRA_CARD_LAST4)
            val cardRuleKeyExtra = currentIntent?.getStringExtra(EXTRA_CARD_RULE_KEY)
            val smsSenderExtra = currentIntent?.getStringExtra(EXTRA_SMS_SENDER)
            val smsBodyExtra = currentIntent?.getStringExtra(EXTRA_SMS_BODY)
            val sourceLabelExtra = currentIntent?.getStringExtra(EXTRA_SOURCE_LABEL)
            val needsPaymentMethodExtra = currentIntent?.getBooleanExtra(EXTRA_NEEDS_PAYMENT_METHOD, false) == true
            val pendingCaptureIdExtra = currentIntent?.getStringExtra(EXTRA_PENDING_CAPTURE_ID)

            var lastQuickTx by remember { mutableStateOf<Transaction?>(null) }
            var directEditTx by remember { mutableStateOf<Transaction?>(null) }
            var confirmedInfo by remember(launchKey) { mutableStateOf<ConfirmedIslandInfo?>(null) }

            LaunchedEffect(lastQuickTxId) {
                lastQuickTx = lastQuickTxId?.let { repository.transactionById(it) }
            }
            LaunchedEffect(editTransactionIdExtra, launchKey) {
                directEditTx = if (!editTransactionIdExtra.isNullOrBlank()) {
                    repository.transactionById(editTransactionIdExtra)
                } else {
                    null
                }
            }

            InNOutTheme(theme) {
                BackHandler { finishAndRemoveTask() }

                IslandPromptHost(
                    launchKey = launchKey,
                    currency = currency,
                    catalog = catalog,
                    defaultCategoryId = defaultCategoryId,
                    defaultPaymentMethod = defaultPaymentMethod,
                    lastUsedCategoryId = lastUsedCategoryId,
                    favouriteCategoryIds = favouriteCategoryIds,
                    learnedRules = learnedRules,
                    transactions = transactions,
                    lastQuickTx = lastQuickTx,
                    lastQuickSavedAtMillis = lastQuickSavedAtMillis,
                    directEditTx = directEditTx,
                    initialCategoryExtra = initialCategoryExtra,
                    prefillAmount = prefillAmountExtra,
                    prefillTitle = prefillTitleExtra,
                    prefillTypeKey = prefillTypeExtra,
                    prefillPaymentMethodKey = prefillPaymentMethodExtra,
                    cardLast4 = cardLast4Extra,
                    cardRuleKey = cardRuleKeyExtra,
                    smsSender = smsSenderExtra,
                    smsBody = smsBodyExtra,
                    sourceLabel = sourceLabelExtra,
                    needsPaymentMethod = needsPaymentMethodExtra,
                    confirmedInfo = confirmedInfo,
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
                    onUndoConfirmed = { info ->
                        confirmedInfo = null
                        settings.setLastQuickTransactionId(null)
                        if (info.learnedRuleKey != null) {
                            settings.setLearnedPaymentMethodRules(
                                settings.learnedPaymentMethodRules.value - info.learnedRuleKey
                            )
                        }
                        (applicationContext as InNOutApplication).appScope.launch {
                            repository.delete(listOf(info.transaction.id))
                        }
                        Toast.makeText(applicationContext, "Removed ${info.transaction.title}", Toast.LENGTH_SHORT).show()
                        finishAndRemoveTask()
                    },
                    onDismiss = {
                        if (!pendingCaptureIdExtra.isNullOrBlank()) {
                            settings.removePendingSmsCapture(pendingCaptureIdExtra)
                            NotificationHelper.cancelPendingCaptureNotification(applicationContext, pendingCaptureIdExtra)
                        }
                        finishAndRemoveTask()
                    },
                    onCompleteAndClose = { finishAndRemoveTask() },
                    onSave = { existingId, titleOverride, amount, type, category, dateMillis, paymentMethod ->
                        val nowSaved = System.currentTimeMillis()
                        val txId = existingId ?: UUID.randomUUID().toString()
                        val resolvedTitle = titleOverride?.trim()?.takeIf { it.isNotEmpty() } ?: category.displayName
                        val tx = Transaction(
                            id = txId,
                            title = resolvedTitle,
                            amount = amount,
                            dateMillis = dateMillis,
                            categoryId = category.id,
                            type = type,
                            notes = smsBodyExtra?.let { "Captured from ${sourceLabelExtra ?: "SMS"}" },
                            paymentMethod = paymentMethod,
                            cardLast4 = cardLast4Extra,
                        )
                        settings.setLastUsedCategoryId(category.id)
                        settings.setLastQuickTransactionId(tx.id, nowSaved)

                        var learnedKey: String? = null
                        if (!cardRuleKeyExtra.isNullOrBlank() &&
                            (paymentMethod == PaymentMethod.DEBIT_CARD || paymentMethod == PaymentMethod.CREDIT_CARD)
                        ) {
                            settings.learnPaymentMethodRule(cardRuleKeyExtra, paymentMethod)
                            learnedKey = cardRuleKeyExtra
                        }

                        if (!pendingCaptureIdExtra.isNullOrBlank()) {
                            settings.removePendingSmsCapture(pendingCaptureIdExtra)
                            NotificationHelper.cancelPendingCaptureNotification(applicationContext, pendingCaptureIdExtra)
                        }

                        (applicationContext as InNOutApplication).appScope.launch {
                            repository.save(tx)
                        }

                        val nowYm = LocalDate.now()
                        val monthBudget = budgets[AnalyticsCalculator.budgetKey(nowYm.monthValue, nowYm.year)] ?: 0.0
                        val spentAfter = transactions
                            .filter {
                                val d = it.localDate
                                it.id != tx.id &&
                                    it.type == TransactionType.EXPENSE &&
                                    d.monthValue == nowYm.monthValue &&
                                    d.year == nowYm.year
                            }
                            .sumOf { it.amount } + if (type == TransactionType.EXPENSE) amount else 0.0

                        val budgetRatio = if (monthBudget > 0) (spentAfter / monthBudget).coerceIn(0.0, 1.0).toFloat() else null
                        val budgetPctLabel = if (monthBudget > 0) "${((spentAfter / monthBudget) * 100).toInt()}% of monthly budget used" else null

                        confirmedInfo = ConfirmedIslandInfo(
                            transaction = tx,
                            categoryName = category.displayName,
                            budgetRatio = budgetRatio,
                            budgetPercentLabel = budgetPctLabel,
                            learnedRuleKey = learnedKey,
                        )
                    },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        activeIntent = intent
        intentVersion++
    }

    companion object {
        const val EXTRA_CATEGORY_ID = "extra_category_id"
        const val EXTRA_EDIT_TRANSACTION_ID = "extra_edit_transaction_id"
        const val EXTRA_PREFILL_AMOUNT = "extra_prefill_amount"
        const val EXTRA_PREFILL_TITLE = "extra_prefill_title"
        const val EXTRA_PREFILL_TYPE = "extra_prefill_type"
        const val EXTRA_PREFILL_PAYMENT_METHOD = "extra_prefill_payment_method"
        const val EXTRA_CARD_LAST4 = "extra_card_last4"
        const val EXTRA_CARD_RULE_KEY = "extra_card_rule_key"
        const val EXTRA_SMS_SENDER = "extra_sms_sender"
        const val EXTRA_SMS_BODY = "extra_sms_body"
        const val EXTRA_SOURCE_LABEL = "extra_source_label"
        const val EXTRA_NEEDS_PAYMENT_METHOD = "extra_needs_payment_method"
        const val EXTRA_PENDING_CAPTURE_ID = "extra_pending_capture_id"
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
private fun IslandPromptHost(
    launchKey: Int,
    currency: String,
    catalog: CategoryCatalog,
    defaultCategoryId: String,
    defaultPaymentMethod: PaymentMethod,
    lastUsedCategoryId: String?,
    favouriteCategoryIds: List<String>,
    learnedRules: Map<String, String>,
    transactions: List<Transaction>,
    lastQuickTx: Transaction?,
    lastQuickSavedAtMillis: Long,
    directEditTx: Transaction?,
    initialCategoryExtra: String?,
    prefillAmount: Double?,
    prefillTitle: String?,
    prefillTypeKey: String?,
    prefillPaymentMethodKey: String?,
    cardLast4: String?,
    cardRuleKey: String?,
    smsSender: String?,
    smsBody: String?,
    sourceLabel: String?,
    needsPaymentMethod: Boolean,
    confirmedInfo: ConfirmedIslandInfo?,
    onToggleFavourite: (String) -> Unit,
    onUndoLast: (Transaction) -> Unit,
    onUndoConfirmed: (ConfirmedIslandInfo) -> Unit,
    onDismiss: () -> Unit,
    onCompleteAndClose: () -> Unit,
    onSave: (
        existingId: String?,
        titleOverride: String?,
        amount: Double,
        type: TransactionType,
        category: FinanceCategory,
        dateMillis: Long,
        paymentMethod: PaymentMethod,
    ) -> Unit,
) {
    val context = LocalContext.current
    val visibleCategories = remember(catalog) { catalog.visibleCategories }
    val orderedCategories = remember(visibleCategories, favouriteCategoryIds) {
        val favSet = favouriteCategoryIds.toSet()
        val favs = visibleCategories.filter { it.id in favSet }
        val rest = visibleCategories.filter { it.id !in favSet }
        favs + rest
    }

    val initialCategoryId = remember(launchKey, catalog, defaultCategoryId, lastUsedCategoryId, initialCategoryExtra) {
        val requested = initialCategoryExtra?.takeIf {
            !catalog.isHidden(it) && visibleCategories.any { cat -> cat.id == it }
        }
        val last = lastUsedCategoryId?.takeIf {
            !catalog.isHidden(it) && visibleCategories.any { cat -> cat.id == it }
        }
        requested ?: last ?: catalog.preferredCategoryId(defaultCategoryId)
    }

    val isSmsPrompt = smsBody != null || needsPaymentMethod
    var editingId by rememberSaveable(launchKey) { mutableStateOf<String?>(null) }
    var itemText by rememberSaveable(launchKey) { mutableStateOf(prefillTitle.orEmpty()) }
    var categoryManuallySelected by rememberSaveable(launchKey) { mutableStateOf(initialCategoryExtra != null) }
    var typeKey by rememberSaveable(launchKey) { mutableStateOf(prefillTypeKey ?: TransactionType.EXPENSE.key) }
    var amountText by rememberSaveable(launchKey) {
        mutableStateOf(prefillAmount?.let { Money.editable(it) }.orEmpty())
    }
    var selectedCategoryId by rememberSaveable(launchKey) { mutableStateOf(initialCategoryId) }
    var paymentMethodKey by rememberSaveable(launchKey) {
        mutableStateOf(
            when {
                !prefillPaymentMethodKey.isNullOrBlank() -> prefillPaymentMethodKey
                needsPaymentMethod -> PaymentMethod.UNSPECIFIED.key
                else -> defaultPaymentMethod.key
            }
        )
    }
    var cardPickedExplicitly by rememberSaveable(launchKey) {
        mutableStateOf(!needsPaymentMethod || (!prefillPaymentMethodKey.isNullOrBlank() && prefillPaymentMethodKey != PaymentMethod.UNSPECIFIED.key))
    }
    var editingAmountInline by rememberSaveable(launchKey) { mutableStateOf(prefillAmount == null) }
    var editingTitleInline by rememberSaveable(launchKey) { mutableStateOf(prefillAmount == null) }
    var showCategoryPicker by rememberSaveable(launchKey) { mutableStateOf(!isSmsPrompt) }
    var error by rememberSaveable(launchKey) { mutableStateOf<String?>(null) }

    var isNow by rememberSaveable(launchKey) { mutableStateOf(true) }
    var customEpochDay by rememberSaveable(launchKey) { mutableLongStateOf(LocalDate.now().toEpochDay()) }
    var customHour by rememberSaveable(launchKey) { mutableIntStateOf(LocalTime.now().hour) }
    var customMinute by rememberSaveable(launchKey) { mutableIntStateOf(LocalTime.now().minute) }

    var pendingEpochDay by remember { mutableLongStateOf(customEpochDay) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    // Edit & Undo bar is only shown within 1 minute of saving via Quick Add.
    var withinOneMinuteWindow by remember(lastQuickSavedAtMillis, launchKey) {
        val elapsed = System.currentTimeMillis() - lastQuickSavedAtMillis
        mutableStateOf(lastQuickSavedAtMillis > 0L && elapsed in 0L..LAST_ENTRY_VISIBLE_WINDOW_MS)
    }
    LaunchedEffect(lastQuickSavedAtMillis, launchKey) {
        if (lastQuickSavedAtMillis <= 0L) {
            withinOneMinuteWindow = false
            return@LaunchedEffect
        }
        val remaining = LAST_ENTRY_VISIBLE_WINDOW_MS - (System.currentTimeMillis() - lastQuickSavedAtMillis)
        if (remaining <= 0L) {
            withinOneMinuteWindow = false
        } else {
            withinOneMinuteWindow = true
            delay(remaining)
            withinOneMinuteWindow = false
        }
    }

    fun loadForEdit(tx: Transaction) {
        editingId = tx.id
        itemText = tx.title
        typeKey = tx.type.key
        amountText = Money.editable(tx.amount)
        selectedCategoryId = tx.categoryId
        paymentMethodKey = tx.paymentMethod.key
        cardPickedExplicitly = true
        categoryManuallySelected = true
        val zdt = Instant.ofEpochMilli(tx.dateMillis).atZone(ZoneId.systemDefault())
        customEpochDay = zdt.toLocalDate().toEpochDay()
        customHour = zdt.hour
        customMinute = zdt.minute
        isNow = false
        editingAmountInline = true
        editingTitleInline = true
        showCategoryPicker = true
        error = null
    }

    LaunchedEffect(directEditTx?.id, launchKey) {
        directEditTx?.let(::loadForEdit)
    }

    LaunchedEffect(confirmedInfo) {
        if (confirmedInfo != null) {
            delay(2_300L)
            onCompleteAndClose()
        }
    }

    val type = TransactionType.fromKey(typeKey)
    val paymentMethod = PaymentMethod.fromKey(paymentMethodKey)
    val currencySymbol = remember(currency) {
        runCatching { Currency.getInstance(currency).getSymbol(Locale.getDefault()) }.getOrDefault(currency)
    }

    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val categoryListState = rememberLazyListState()

    LaunchedEffect(launchKey, editingAmountInline) {
        val idx = orderedCategories.indexOfFirst { it.id == selectedCategoryId }
        if (idx > 0 && showCategoryPicker) categoryListState.scrollToItem(idx)
        if (prefillAmount == null && editingAmountInline && confirmedInfo == null) {
            focusRequester.requestFocus()
            keyboardController?.show()
        }
    }

    fun submit() {
        val amount = Money.parse(amountText)
        if (amount == null || !amount.isFinite() || amount <= 0.0) {
            error = "Please enter a valid amount."
            return
        }
        if (needsPaymentMethod && type == TransactionType.EXPENSE && !cardPickedExplicitly) {
            error = "Select Debit Card, Credit Card, or Other to continue."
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
        keyboardController?.hide()
        onSave(editingId, itemText, amount, type, category, dateMillis, paymentMethod)
    }

    val darkTextColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = IslandInk,
        unfocusedTextColor = IslandInk,
        focusedBorderColor = IslandActionBlue,
        unfocusedBorderColor = IslandBorder,
        focusedLabelColor = IslandActionBlue,
        unfocusedLabelColor = IslandMuted,
        cursorColor = IslandActionBlue,
        focusedPrefixColor = IslandActionBlue,
        unfocusedPrefixColor = IslandMuted,
        focusedContainerColor = IslandSurface,
        unfocusedContainerColor = IslandSurface,
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.42f))
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick = {
                    if (confirmedInfo != null) onCompleteAndClose() else onDismiss()
                },
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        AnimatedContent(
            targetState = confirmedInfo,
            transitionSpec = {
                (fadeIn() + slideInVertically { -it / 4 }) togetherWith fadeOut()
            },
            label = "islandState",
        ) { info ->
            if (info != null) {
                ConfirmedIslandPill(
                    info = info,
                    currency = currency,
                    onUndo = { onUndoConfirmed(info) },
                )
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateContentSize()
                            .clickable(
                                indication = null,
                                interactionSource = remember { MutableInteractionSource() },
                                onClick = {},
                            ),
                        shape = RoundedCornerShape(30.dp),
                        color = IslandBg,
                        border = BorderStroke(1.dp, IslandBorder),
                        shadowElevation = 18.dp,
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 18.dp, vertical = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            // ---- Header bar ----
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .background(IslandActionBlue, RoundedCornerShape(7.dp)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = "N",
                                            color = Color.White,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Black,
                                        )
                                    }
                                    Text(
                                        text = buildString {
                                            append("IN N OUT")
                                            when {
                                                editingId != null -> append(" · edit")
                                                !sourceLabel.isNullOrBlank() -> append(" · from $sourceLabel")
                                                else -> append(" · quick expense")
                                            }
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = IslandInk,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }

                                val (badgeColor, badgeBg, badgeText) = when {
                                    type == TransactionType.INCOME -> Triple(
                                        IslandConfirmGreen,
                                        Color(0xFF102A1B),
                                        "Income",
                                    )
                                    paymentMethod == PaymentMethod.CREDIT_CARD -> Triple(
                                        IslandCreditSky,
                                        Color(0xFF122138),
                                        if (cardLast4 != null) "Credit ·•$cardLast4" else "Credit Card",
                                    )
                                    paymentMethod == PaymentMethod.DEBIT_CARD -> Triple(
                                        IslandDebitCoral,
                                        Color(0xFF2D1517),
                                        if (cardLast4 != null) "Debit ·•$cardLast4" else "Debit Card",
                                    )
                                    needsPaymentMethod -> Triple(
                                        IslandAmber,
                                        Color(0xFF2C210F),
                                        if (cardLast4 != null) "Card? ·•$cardLast4" else "Select Card",
                                    )
                                    else -> Triple(
                                        IslandDebitCoral,
                                        Color(0xFF2B1417),
                                        "Expense",
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = badgeBg,
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .background(badgeColor, CircleShape),
                                        )
                                        Text(
                                            text = badgeText,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = badgeColor,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                }
                            }

                            // ---- Recent quick entry bar (visible ONLY within 1 minute of saving) ----
                            if (editingId == null && !isSmsPrompt && lastQuickTx != null && withinOneMinuteWindow) {
                                val lastCat = catalog.category(lastQuickTx.categoryId)
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = IslandSurface,
                                    border = BorderStroke(1.dp, IslandBorder),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "Last: ${Money.editable(lastQuickTx.amount)} · ${lastCat.displayName}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = IslandMuted,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Text(
                                            text = "Edit",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = IslandCreditSky,
                                            modifier = Modifier
                                                .clickable { loadForEdit(lastQuickTx) }
                                                .padding(horizontal = 8.dp, vertical = 4.dp),
                                        )
                                        Text(
                                            text = "Undo",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = IslandDebitCoral,
                                            modifier = Modifier
                                                .clickable { onUndoLast(lastQuickTx) }
                                                .padding(horizontal = 4.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                            }

                            // ---- Item / Merchant + Amount ----
                            if (editingTitleInline) {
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
                                        Text(if (type == TransactionType.EXPENSE) "Item / merchant" else "Source / note")
                                    },
                                    placeholder = {
                                        Text(
                                            if (type == TransactionType.EXPENSE) "e.g. Coffee, Swiggy, Groceries"
                                            else "e.g. Refund, Salary",
                                            color = IslandMuted,
                                        )
                                    },
                                    singleLine = true,
                                    colors = darkTextColors,
                                    shape = RoundedCornerShape(16.dp),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                    keyboardActions = KeyboardActions(onDone = { submit() }),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            } else {
                                Text(
                                    text = itemText.ifBlank { catalog.category(selectedCategoryId).displayName },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = IslandMuted,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .combinedClickable(
                                            onClick = { editingTitleInline = true },
                                            onLongClick = { editingTitleInline = true },
                                        ),
                                )
                            }

                            if (!editingAmountInline && prefillAmount != null) {
                                val parsedNow = Money.parse(amountText) ?: prefillAmount
                                Text(
                                    text = Money.format(parsedNow, currency),
                                    style = TextStyle(
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 36.sp,
                                        letterSpacing = (-1.5).sp,
                                        fontFeatureSettings = "tnum",
                                        color = IslandInk,
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .combinedClickable(
                                            onClick = { editingAmountInline = true },
                                            onLongClick = { editingAmountInline = true },
                                        ),
                                )
                            } else {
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
                                    placeholder = { Text("0.00", color = IslandMuted) },
                                    prefix = { Text(currencySymbol) },
                                    singleLine = true,
                                    textStyle = TextStyle(
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 24.sp,
                                        fontFeatureSettings = "tnum",
                                    ),
                                    colors = darkTextColors,
                                    shape = RoundedCornerShape(16.dp),
                                    isError = error != null && (Money.parse(amountText) ?: 0.0) <= 0.0,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Decimal,
                                        imeAction = ImeAction.Done,
                                    ),
                                    keyboardActions = KeyboardActions(onDone = { submit() }),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusRequester(focusRequester),
                                )
                            }

                            // ---- Category Pill + Date/Time Pill ----
                            val selectedCategory = visibleCategories.firstOrNull { it.id == selectedCategoryId }
                                ?: catalog.category(selectedCategoryId)
                            val timeChipLabel = remember(isNow, customEpochDay, customHour, customMinute) {
                                if (isNow) {
                                    val nowTime = LocalTime.now().format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))
                                    "Today · $nowTime"
                                } else {
                                    val date = LocalDate.ofEpochDay(customEpochDay)
                                    val time = LocalTime.of(customHour, customMinute)
                                    if (date == LocalDate.now()) {
                                        "Today · ${time.format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))}"
                                    } else {
                                        LocalDateTime.of(date, time)
                                            .format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT))
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = IslandSurface,
                                    border = BorderStroke(1.dp, IslandBorder),
                                    modifier = Modifier.combinedClickable(
                                        onClick = { showCategoryPicker = !showCategoryPicker },
                                        onLongClick = { showCategoryPicker = true },
                                    ),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        CategoryBadge(selectedCategory, size = 20.dp)
                                        Text(
                                            text = selectedCategory.displayName,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = IslandInk,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Icon(
                                            imageVector = if (showCategoryPicker) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                                            contentDescription = "Choose category",
                                            tint = IslandMuted,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = IslandSurface,
                                    border = BorderStroke(1.dp, IslandBorder),
                                    modifier = Modifier.clickable {
                                        pendingEpochDay = if (isNow) LocalDate.now().toEpochDay() else customEpochDay
                                        showDatePicker = true
                                    },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Icon(
                                            Icons.Filled.Schedule,
                                            contentDescription = null,
                                            tint = IslandMuted,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            text = timeChipLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = IslandMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }

                            if (showCategoryPicker) {
                                val favSet = remember(favouriteCategoryIds) { favouriteCategoryIds.toSet() }
                                LazyRow(
                                    state = categoryListState,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    items(orderedCategories, key = { it.id }) { category ->
                                        val selected = category.id == selectedCategoryId
                                        val isFav = category.id in favSet
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = if (selected) Color(0xFF162540) else IslandSurface,
                                            border = BorderStroke(
                                                1.dp,
                                                if (selected) IslandActionBlue else IslandBorder,
                                            ),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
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
                                                CategoryBadge(category, size = 18.dp)
                                                if (isFav) {
                                                    Icon(
                                                        Icons.Filled.Star,
                                                        contentDescription = "Favourite",
                                                        tint = IslandCreditSky,
                                                        modifier = Modifier.size(12.dp),
                                                    )
                                                }
                                                Text(
                                                    text = category.displayName,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = if (selected) IslandInk else IslandMuted,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // ---- Debit Card / Credit Card / Other selector ----
                            if (type == TransactionType.EXPENSE) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = IslandSurface,
                                    border = BorderStroke(
                                        1.dp,
                                        if (needsPaymentMethod && !cardPickedExplicitly) IslandAmber.copy(alpha = 0.65f) else IslandBorder,
                                    ),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(
                                            text = when {
                                                needsPaymentMethod && cardLast4 != null && !cardRuleKey.isNullOrBlank() ->
                                                    "Which card is ••$cardLast4? IN N OUT will remember next time"
                                                needsPaymentMethod ->
                                                    "Which card was used? IN N OUT will learn from this"
                                                else -> "Payment source (tap to switch)"
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (needsPaymentMethod && !cardPickedExplicitly) IslandAmber else IslandMuted,
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            PaymentMethodOptionPill(
                                                label = "Debit Card",
                                                dotColor = IslandDebitCoral,
                                                selected = paymentMethod == PaymentMethod.DEBIT_CARD && cardPickedExplicitly,
                                                onClick = {
                                                    paymentMethodKey = PaymentMethod.DEBIT_CARD.key
                                                    cardPickedExplicitly = true
                                                    error = null
                                                },
                                            )
                                            PaymentMethodOptionPill(
                                                label = "Credit Card",
                                                dotColor = IslandCreditSky,
                                                selected = paymentMethod == PaymentMethod.CREDIT_CARD && cardPickedExplicitly,
                                                onClick = {
                                                    paymentMethodKey = PaymentMethod.CREDIT_CARD.key
                                                    cardPickedExplicitly = true
                                                    error = null
                                                },
                                            )
                                            PaymentMethodOptionPill(
                                                label = "Other",
                                                dotColor = IslandMuted,
                                                selected = paymentMethod == PaymentMethod.UNSPECIFIED && (!needsPaymentMethod || cardPickedExplicitly),
                                                onClick = {
                                                    paymentMethodKey = PaymentMethod.UNSPECIFIED.key
                                                    cardPickedExplicitly = true
                                                    error = null
                                                },
                                            )
                                        }
                                    }
                                }
                            }

                            // ---- Quoted SMS message card ----
                            if (!smsBody.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = Color(0xFF14161A),
                                    border = BorderStroke(1.dp, IslandBorder),
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(9.dp)
                                                    .background(IslandCreditSky, RoundedCornerShape(3.dp)),
                                            )
                                            Text(
                                                text = "Message from ${smsSender ?: sourceLabel ?: "SMS"}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = IslandMuted,
                                            )
                                        }
                                        Text(
                                            text = smsBody,
                                            style = TextStyle(
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 12.sp,
                                                lineHeight = 16.sp,
                                                color = Color(0xFFD5DCE2),
                                            ),
                                            maxLines = 4,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }

                            // ---- Smart insight line ----
                            val insightText = remember(itemText, transactions, selectedCategoryId, needsPaymentMethod, cardLast4, paymentMethod) {
                                val nowDate = LocalDate.now()
                                val matchCount = itemText.trim().takeIf { it.length >= 2 }?.let { query ->
                                    transactions.count {
                                        it.localDate.monthValue == nowDate.monthValue &&
                                            it.localDate.year == nowDate.year &&
                                            it.title.contains(query, ignoreCase = true)
                                    }
                                } ?: 0
                                when {
                                    needsPaymentMethod && cardLast4 != null &&
                                        (paymentMethod == PaymentMethod.DEBIT_CARD || paymentMethod == PaymentMethod.CREDIT_CARD) ->
                                        "Will auto-tag ••$cardLast4 as ${paymentMethod.displayName} next time"
                                    matchCount >= 1 ->
                                        "Logged ${itemText.trim()} ${matchCount + 1}× this month"
                                    else ->
                                        "Category auto-matched · tap or hold to adjust"
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = IslandCreditSky,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = insightText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = IslandMuted,
                                )
                            }

                            error?.let {
                                Text(
                                    text = it,
                                    color = IslandDebitCoral,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                )
                            }

                            // ---- Bottom Action Row ----
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Button(
                                    onClick = onDismiss,
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFF1D2025),
                                        contentColor = IslandInk,
                                    ),
                                    contentPadding = PaddingValues(vertical = 13.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(
                                        text = if (isSmsPrompt) "Ignore" else "Cancel",
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }

                                Button(
                                    onClick = ::submit,
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = IslandActionBlue,
                                        contentColor = Color.White,
                                    ),
                                    contentPadding = PaddingValues(vertical = 13.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(
                                        Icons.Filled.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = when {
                                            editingId != null -> "Update"
                                            type == TransactionType.EXPENSE -> "Add expense"
                                            else -> "Add income"
                                        },
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(start = 6.dp),
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = "Press and hold amount, item, or category to edit",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.72f),
                    )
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

@Composable
private fun PaymentMethodOptionPill(
    label: String,
    dotColor: Color,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (selected) dotColor.copy(alpha = 0.16f) else IslandBg,
        border = BorderStroke(
            1.dp,
            if (selected) dotColor else IslandBorder,
        ),
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .background(dotColor, CircleShape),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) IslandInk else IslandMuted,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            )
        }
    }
}

@Composable
private fun ConfirmedIslandPill(
    info: ConfirmedIslandInfo,
    currency: String,
    onUndo: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = IslandBg,
        border = BorderStroke(1.dp, IslandBorder),
        shadowElevation = 16.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick = {},
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .background(IslandConfirmGreen, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Filled.Check,
                    contentDescription = null,
                    tint = Color(0xFF07140D),
                    modifier = Modifier.size(18.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "Added to ${info.categoryName}",
                    style = MaterialTheme.typography.labelLarge,
                    color = IslandInk,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val methodSuffix = if (info.transaction.paymentMethod != PaymentMethod.UNSPECIFIED) {
                    " · ${info.transaction.paymentMethod.displayName}"
                } else ""
                val budgetSuffix = info.budgetPercentLabel?.let { " · $it" }.orEmpty()
                Text(
                    text = "${Money.format(info.transaction.amount, currency)}$methodSuffix$budgetSuffix",
                    style = MaterialTheme.typography.bodySmall,
                    color = IslandMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                info.budgetRatio?.let { ratio ->
                    LinearProgressIndicator(
                        progress = { ratio },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = IslandActionBlue,
                        trackColor = Color(0xFF23282E),
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = Color(0xFF1B2330),
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onUndo),
            ) {
                Text(
                    text = "Undo",
                    style = MaterialTheme.typography.labelLarge,
                    color = IslandCreditSky,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                )
            }
        }
    }
}
