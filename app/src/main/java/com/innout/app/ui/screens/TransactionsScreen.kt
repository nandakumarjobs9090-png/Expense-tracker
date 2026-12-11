package com.innout.app.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.innout.app.MainViewModel
import com.innout.app.data.AnalyticsCalculator
import com.innout.app.data.FinanceCategory
import com.innout.app.data.PaymentMethod
import com.innout.app.data.PaymentMethodFilter
import com.innout.app.data.SortOption
import com.innout.app.data.Transaction
import com.innout.app.data.TransactionQuery
import com.innout.app.data.TransactionType
import com.innout.app.data.TypeFilter
import com.innout.app.ui.components.AppIcon
import com.innout.app.ui.components.CategoryBadge
import com.innout.app.ui.components.IslandGeometry
import com.innout.app.ui.components.MonthSwitcher
import com.innout.app.ui.components.PaymentMethodBadge
import com.innout.app.ui.components.SectionCard
import com.innout.app.ui.theme.InNOutTheme
import com.innout.app.ui.theme.parseHexColor
import com.innout.app.util.Money
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.util.Locale

private const val MONTH_HISTORY = 60L

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun TransactionsScreen(
    vm: MainViewModel,
    onAdd: () -> Unit,
    onEdit: (String) -> Unit,
) {
    val transactions by vm.transactions.collectAsStateWithLifecycle()
    val catalog by vm.catalog.collectAsStateWithLifecycle()
    val currency by vm.currency.collectAsStateWithLifecycle()
    val filters by vm.filters.collectAsStateWithLifecycle()
    val budgets by vm.budgets.collectAsStateWithLifecycle()
    val maskAppAmounts by vm.maskAppAmounts.collectAsStateWithLifecycle()
    val cardNicknames by vm.cardNicknames.collectAsStateWithLifecycle()
    var showCategorySheet by remember { mutableStateOf(false) }
    var selectedForAction by remember { mutableStateOf<Transaction?>(null) }

    val visible = remember(transactions, filters, catalog) {
        TransactionQuery.apply(transactions, filters) { catalog.category(it).displayName }
    }
    val filterCategories = remember(transactions, catalog) {
        catalog.categoriesForFilter(transactions.map { it.categoryId }.toSet())
    }

    val totalSpent = visible.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
    val totalIncome = visible.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
    val net = totalIncome - totalSpent
    val budget = budgets[AnalyticsCalculator.budgetKey(filters.month.monthValue, filters.month.year)] ?: 0.0
    val colors = InNOutTheme.colors
    val now = YearMonth.now()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Transactions") },
                actions = {
                    TextButton(onClick = onAdd) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(IslandGeometry.IconCompact))
                        Text("Add", fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 4.dp))
                    }
                },
            )
        },
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            MonthSwitcher(
                month = filters.month,
                onChange = { month -> vm.updateFilters { it.copy(month = month) } },
                modifier = Modifier.padding(horizontal = 8.dp),
                earliest = now.minusMonths(MONTH_HISTORY),
                latest = now,
            )

            OutlinedTextField(
                value = filters.search,
                onValueChange = { text -> vm.updateFilters { it.copy(search = text) } },
                placeholder = { Text("Search transactions") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(IslandGeometry.IconStandard)) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            )

            Row(
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DropdownChip(
                    prefix = "Sort",
                    options = SortOption.entries,
                    selected = filters.sort,
                    optionLabel = { it.label },
                    onSelect = { choice -> vm.updateFilters { it.copy(sort = choice) } },
                )
                DropdownChip(
                    prefix = "Type",
                    options = TypeFilter.entries,
                    selected = filters.type,
                    optionLabel = { it.label },
                    onSelect = { choice -> vm.updateFilters { it.copy(type = choice) } },
                )
                DropdownChip(
                    prefix = "Card",
                    options = PaymentMethodFilter.entries,
                    selected = filters.paymentMethod,
                    optionLabel = { it.label },
                    onSelect = { choice -> vm.updateFilters { it.copy(paymentMethod = choice) } },
                )
                val shown = filterCategories.count { it.id !in filters.excludedCategoryIds }
                AssistChip(
                    onClick = { showCategorySheet = true },
                    label = {
                        Text(if (filters.excludedCategoryIds.isEmpty()) "Categories" else "Categories ($shown/${filterCategories.size})")
                    },
                    trailingIcon = { Icon(Icons.Rounded.ArrowDropDown, contentDescription = null, modifier = Modifier.size(18.dp)) },
                )
            }

            if (visible.isNotEmpty()) {
                val netColor = if (net >= 0) colors.green else colors.red
                val spentColor = MaterialTheme.colorScheme.onSurface
                SectionCard(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SummaryMetric("Income", if (maskAppAmounts) AnnotatedString("••••") else Money.formatStyledWithColor(totalIncome, currency, colors.green), colors.green, Modifier.weight(1f))
                        SummaryMetric("Spent", if (maskAppAmounts) AnnotatedString("••••") else Money.formatStyledWithColor(totalSpent, currency, spentColor), spentColor, Modifier.weight(1f))
                        SummaryMetric("Net", if (maskAppAmounts) AnnotatedString("••••") else Money.formatStyledWithColor(net, currency, netColor), netColor, Modifier.weight(1f))
                        SummaryMetric("Items", AnnotatedString(visible.size.toString()), spentColor, Modifier.width(48.dp))
                    }
                    if (budget > 0) {
                        val progress = (totalSpent / budget).coerceAtMost(1.0).toFloat()
                        val progressColor = when {
                            progress < 0.75f -> colors.blue
                            progress < 0.9f -> colors.orange
                            else -> colors.red
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Monthly Budget", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    "${Money.format(totalSpent, currency)} of ${Money.format(budget, currency)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
                                color = progressColor,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            )
                        }
                    }
                }
            }

            if (visible.isEmpty()) {
                EmptyState(
                    month = filters.month,
                    hasSearch = filters.search.isNotEmpty(),
                    hasCategoryFilter = filters.excludedCategoryIds.isNotEmpty(),
                    onResetFilters = { vm.updateFilters { it.copy(excludedCategoryIds = emptySet()) } },
                    onAdd = onAdd,
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(visible, key = { it.id }) { transaction ->
                        val category = catalog.category(transaction.categoryId)
                        TransactionRow(
                            transaction = transaction,
                            category = category,
                            currency = currency,
                            masked = maskAppAmounts,
                            cardNicknames = cardNicknames,
                            modifier = Modifier.combinedClickable(
                                onClick = { onEdit(transaction.id) },
                                onLongClick = { selectedForAction = transaction },
                            ),
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                    item { Box(Modifier.height(24.dp)) }
                }
            }
        }
    }

    selectedForAction?.let { tx ->
        AlertDialog(
            onDismissRequest = { selectedForAction = null },
            title = { Text(tx.title) },
            text = {
                val methodInfo = if (tx.paymentMethod != PaymentMethod.UNSPECIFIED) {
                    " · ${tx.paymentMethod.displayName}"
                } else ""
                Text(
                    "${catalog.category(tx.categoryId).displayName}$methodInfo · ${Money.format(tx.amount, currency)}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        selectedForAction = null
                        onEdit(tx.id)
                    },
                ) { Text("Edit") }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = {
                            selectedForAction = null
                            vm.deleteWithUndo(tx)
                        },
                    ) { Text("Delete", color = colors.red) }
                    TextButton(onClick = { selectedForAction = null }) {
                        Text("Cancel")
                    }
                }
            },
        )
    }

    if (showCategorySheet) {
        CategoryFilterSheet(
            categories = filterCategories,
            excluded = filters.excludedCategoryIds,
            onChange = { updated -> vm.updateFilters { it.copy(excludedCategoryIds = updated) } },
            onDismiss = { showCategorySheet = false },
        )
    }
}

@Composable
private fun SummaryMetric(title: String, value: AnnotatedString, color: Color, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(title, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun <T> DropdownChip(
    prefix: String,
    options: List<T>,
    selected: T,
    optionLabel: (T) -> String,
    onSelect: (T) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        AssistChip(
            onClick = { expanded = true },
            label = { Text("$prefix: ${optionLabel(selected)}") },
            trailingIcon = { Icon(Icons.Rounded.ArrowDropDown, contentDescription = null, modifier = Modifier.size(18.dp)) },
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            for (option in options) {
                DropdownMenuItem(
                    text = { Text(optionLabel(option)) },
                    onClick = { onSelect(option); expanded = false },
                    trailingIcon = if (option == selected) {
                        { Icon(Icons.Rounded.Check, contentDescription = "Selected") }
                    } else null,
                )
            }
        }
    }
}

@Composable
private fun TransactionRow(
    transaction: Transaction,
    category: FinanceCategory,
    currency: String,
    masked: Boolean,
    cardNicknames: Map<String, String>,
    modifier: Modifier = Modifier,
) {
    val zdt = Instant.ofEpochMilli(transaction.dateMillis).atZone(ZoneId.systemDefault())
    val date = zdt.toLocalDate()
    val timeLabel = zdt.format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))
    val rowColor = amountColor(transaction.type)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier
                .width(44.dp)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(IslandGeometry.CardInner))
                .padding(vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(date.dayOfMonth.toString(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(
                date.month.getDisplayName(TextStyle.SHORT, Locale.getDefault()).uppercase(Locale.getDefault()),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Column(modifier = Modifier.padding(start = 12.dp).weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    transaction.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (transaction.paymentMethod != PaymentMethod.UNSPECIFIED) {
                    PaymentMethodBadge(
                        paymentMethod = transaction.paymentMethod,
                        cardLast4 = transaction.cardLast4,
                        nickname = transaction.cardLast4?.let { cardNicknames[it] },
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppIcon(category.iconKey, modifier = Modifier.size(13.dp), tint = parseHexColor(category.colorHex))
                Text(
                    text = "  ${category.displayName} • ${date.format(DateTimeFormatter.ofPattern("E, d MMM"))} · $timeLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Text(
            text = if (masked) AnnotatedString("••••") else amountStyledLabel(transaction, currency, rowColor),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = rowColor,
            modifier = Modifier.padding(start = 8.dp),
        )
    }
}

@Composable
private fun EmptyState(
    month: YearMonth,
    hasSearch: Boolean,
    hasCategoryFilter: Boolean,
    onResetFilters: () -> Unit,
    onAdd: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(56.dp), tint = MaterialTheme.colorScheme.outline)
        Text("No Transactions Found", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 16.dp))
        val message = when {
            hasSearch -> "Try adjusting your search or filters"
            hasCategoryFilter -> "Try selecting more categories in the filter"
            else -> "Add your first transaction for ${month.month.getDisplayName(TextStyle.FULL, Locale.getDefault())} ${month.year}"
        }
        Text(
            message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp),
        )
        when {
            hasSearch -> Unit
            hasCategoryFilter -> OutlinedButton(onClick = onResetFilters, shape = RoundedCornerShape(IslandGeometry.CardInner), modifier = Modifier.padding(top = 16.dp)) { Text("Reset Filters") }
            else -> Button(onClick = onAdd, shape = RoundedCornerShape(50), modifier = Modifier.padding(top = 16.dp)) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(IslandGeometry.IconCompact))
                Text("Add Transaction", modifier = Modifier.padding(start = 8.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategoryFilterSheet(
    categories: List<FinanceCategory>,
    excluded: Set<String>,
    onChange: (Set<String>) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Filter", style = MaterialTheme.typography.titleLarge)
                    Text("Select which categories to display", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TextButton(onClick = { onChange(emptySet()) }, enabled = excluded.isNotEmpty()) { Text("Select all") }
            }
            for (category in categories) {
                val checked = category.id !in excluded
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            // At least one category must stay selected.
                            val remaining = categories.count { it.id !in excluded }
                            if (checked) {
                                if (remaining > 1) onChange(excluded + category.id)
                            } else {
                                onChange(excluded - category.id)
                            }
                        }
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CategoryBadge(category, size = 28.dp)
                    Text(category.displayName, modifier = Modifier.padding(start = 12.dp).weight(1f))
                    Checkbox(checked = checked, onCheckedChange = null)
                }
            }
        }
    }
}
