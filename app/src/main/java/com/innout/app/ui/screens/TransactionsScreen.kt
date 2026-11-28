package com.innout.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.innout.app.MainViewModel
import com.innout.app.data.AnalyticsCalculator
import com.innout.app.data.FinanceCategory
import com.innout.app.data.SortOption
import com.innout.app.data.Transaction
import com.innout.app.data.TransactionQuery
import com.innout.app.data.TransactionType
import com.innout.app.data.TypeFilter
import com.innout.app.ui.components.AppIcon
import com.innout.app.ui.components.CategoryBadge
import com.innout.app.ui.components.MonthSwitcher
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

@OptIn(ExperimentalMaterial3Api::class)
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
    var showCategorySheet by remember { mutableStateOf(false) }

    val visible = remember(transactions, filters, catalog) {
        TransactionQuery.apply(transactions, filters) { catalog.category(it).displayName }
    }
    val grouped = remember(visible) { visible.groupBy { it.categoryId } }
    val orderedIds = remember(grouped, catalog) { catalog.orderedIds(grouped.keys) }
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
                        Icon(Icons.Filled.Add, contentDescription = null)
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
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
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
                val shown = filterCategories.count { it.id !in filters.excludedCategoryIds }
                AssistChip(
                    onClick = { showCategorySheet = true },
                    label = {
                        Text(if (filters.excludedCategoryIds.isEmpty()) "Categories" else "Categories ($shown/${filterCategories.size})")
                    },
                    trailingIcon = { Icon(Icons.Filled.ArrowDropDown, contentDescription = null, modifier = Modifier.size(18.dp)) },
                )
            }

            if (visible.isNotEmpty()) {
                SectionCard(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SummaryMetric("Income", Money.format(totalIncome, currency), colors.green, Modifier.weight(1f))
                        SummaryMetric("Spent", Money.format(totalSpent, currency), MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
                        SummaryMetric("Net", Money.format(net, currency), if (net >= 0) colors.green else colors.red, Modifier.weight(1f))
                        SummaryMetric("Items", visible.size.toString(), MaterialTheme.colorScheme.onSurface, Modifier.width(48.dp))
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
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    for (categoryId in orderedIds) {
                        val category = catalog.category(categoryId)
                        val group = grouped[categoryId].orEmpty()
                        item(key = "header-$categoryId") {
                            GroupHeader(category, TransactionQuery.net(group), currency)
                        }
                        items(group, key = { it.id }) { transaction ->
                            SwipeableTransaction(
                                transaction = transaction,
                                category = category,
                                currency = currency,
                                onEdit = { onEdit(transaction.id) },
                                onDelete = { vm.deleteWithUndo(transaction) },
                            )
                        }
                    }
                    item { Box(Modifier.height(24.dp)) }
                }
            }
        }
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
private fun SummaryMetric(title: String, value: String, color: Color, modifier: Modifier = Modifier) {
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
            trailingIcon = { Icon(Icons.Filled.ArrowDropDown, contentDescription = null, modifier = Modifier.size(18.dp)) },
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            for (option in options) {
                DropdownMenuItem(
                    text = { Text(optionLabel(option)) },
                    onClick = { onSelect(option); expanded = false },
                    trailingIcon = if (option == selected) {
                        { Icon(Icons.Filled.Check, contentDescription = "Selected") }
                    } else null,
                )
            }
        }
    }
}

@Composable
private fun GroupHeader(category: FinanceCategory, net: Double, currency: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CategoryBadge(category, size = 28.dp)
        Text(category.displayName, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(start = 10.dp).weight(1f))
        Text(
            Money.format(net, currency),
            style = MaterialTheme.typography.bodyMedium,
            color = if (net >= 0) InNOutTheme.colors.green else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * Swipe left to delete (with undo), swipe right to edit, or just tap to edit.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableTransaction(
    transaction: Transaction,
    category: FinanceCategory,
    currency: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = InNOutTheme.colors
    val state = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            when (value) {
                SwipeToDismissBoxValue.EndToStart -> { onDelete(); true }
                SwipeToDismissBoxValue.StartToEnd -> { onEdit(); false } // snap back; the edit screen opens
                SwipeToDismissBoxValue.Settled -> false
            }
        },
    )
    SwipeToDismissBox(
        state = state,
        backgroundContent = {
            val direction = state.dismissDirection
            val background = when (direction) {
                SwipeToDismissBoxValue.EndToStart -> colors.red
                SwipeToDismissBoxValue.StartToEnd -> colors.blue
                SwipeToDismissBoxValue.Settled -> Color.Transparent
            }
            Box(
                modifier = Modifier.fillMaxSize().background(background).padding(horizontal = 24.dp),
                contentAlignment = if (direction == SwipeToDismissBoxValue.StartToEnd) Alignment.CenterStart else Alignment.CenterEnd,
            ) {
                if (direction != SwipeToDismissBoxValue.Settled) {
                    Icon(
                        if (direction == SwipeToDismissBoxValue.StartToEnd) Icons.Filled.Edit else Icons.Filled.Delete,
                        contentDescription = null,
                        tint = Color.White,
                    )
                }
            }
        },
    ) {
        TransactionRow(transaction, category, currency, Modifier.clickable(onClick = onEdit))
    }
}

@Composable
private fun TransactionRow(transaction: Transaction, category: FinanceCategory, currency: String, modifier: Modifier = Modifier) {
    val zdt = Instant.ofEpochMilli(transaction.dateMillis).atZone(ZoneId.systemDefault())
    val date = zdt.toLocalDate()
    val timeLabel = zdt.format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))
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
                .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(8.dp))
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
        Column(modifier = Modifier.padding(start = 12.dp).weight(1f)) {
            Text(transaction.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
            text = amountLabel(transaction, currency),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = amountColor(transaction.type),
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
        Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.outlineVariant)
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
            hasCategoryFilter -> OutlinedButton(onClick = onResetFilters, modifier = Modifier.padding(top = 16.dp)) { Text("Reset Filters") }
            else -> Button(onClick = onAdd, modifier = Modifier.padding(top = 16.dp)) {
                Icon(Icons.Filled.Add, contentDescription = null)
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
