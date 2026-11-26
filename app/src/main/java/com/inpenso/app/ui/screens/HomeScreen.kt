package com.inpenso.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.inpenso.app.MainViewModel
import com.inpenso.app.data.Transaction
import com.inpenso.app.data.TransactionType
import com.inpenso.app.ui.components.BarChart
import com.inpenso.app.ui.components.CategoryBadge
import com.inpenso.app.ui.components.EmptyNote
import com.inpenso.app.ui.components.SectionCard
import com.inpenso.app.ui.theme.InpensoTheme
import com.inpenso.app.util.Money
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.util.Locale

private const val RECENT_DAYS = 7

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    vm: MainViewModel,
    onAdd: () -> Unit,
    onEdit: (String) -> Unit,
    onViewAll: () -> Unit,
) {
    val analytics by vm.homeAnalytics.collectAsStateWithLifecycle()
    val transactions by vm.transactions.collectAsStateWithLifecycle()
    val catalog by vm.catalog.collectAsStateWithLifecycle()
    val currency by vm.currency.collectAsStateWithLifecycle()
    var showRecent by rememberSaveable { mutableStateOf(true) }
    val colors = InpensoTheme.colors

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Home") },
                actions = {
                    TextButton(onClick = onAdd) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Text("Add", fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 4.dp))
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
            // ---- header: cashflow + budget ----
            SectionCard {
                Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Monthly Cashflow", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = Money.format(analytics.netCashflow, currency),
                        fontSize = 38.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (analytics.netCashflow >= 0) colors.green else colors.red,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Metric("Income", Money.format(analytics.totalIncome, currency), colors.green, Modifier.weight(1f))
                    VerticalRule()
                    Metric("Spent", Money.format(analytics.totalSpent, currency), MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
                    VerticalRule()
                    Metric(
                        "Net", Money.format(analytics.netCashflow, currency),
                        if (analytics.netCashflow >= 0) colors.green else colors.red, Modifier.weight(1f),
                    )
                }
                if (analytics.budget > 0) {
                    val progress = (analytics.totalSpent / analytics.budget).coerceAtMost(1.0).toFloat()
                    val progressColor = when {
                        progress < 0.75f -> colors.blue
                        progress < 0.9f -> colors.orange
                        else -> colors.red
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(6.dp)),
                            color = progressColor,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${(progress * 100).toInt()}% of budget", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${analytics.daysRemainingInMonth} days left", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            // ---- last 7 days ----
            SectionCard(title = "Recent Spending") {
                val today = LocalDate.now()
                val recent = analytics.dailySpending.filter { !it.date.isAfter(today) && !it.date.isBefore(today.minusDays((RECENT_DAYS - 1).toLong())) }
                when {
                    analytics.dailySpending.isEmpty() -> EmptyNote("No recent spending data")
                    recent.sumOf { it.amount } <= 0.0 -> EmptyNote("No spending in the last $RECENT_DAYS days")
                    else -> {
                        BarChart(
                            values = recent.map { it.amount },
                            labels = recent.map { it.date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()) },
                            averageLine = analytics.averageDailySpend,
                            averageColor = colors.green,
                            barColor = colors.blue,
                            maxLabel = null,
                        )
                        Text(
                            "Showing spending for the last $RECENT_DAYS days · dashed line is your daily average",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            // ---- top categories ----
            SectionCard(title = "Spending by Category") {
                val top = analytics.spendingByCategory.entries.sortedByDescending { it.value }.take(5)
                if (top.isEmpty()) {
                    EmptyNote("No category data available")
                } else {
                    top.forEachIndexed { index, (categoryId, amount) ->
                        val category = catalog.category(categoryId)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CategoryBadge(category)
                            Text(category.displayName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, modifier = Modifier.padding(start = 10.dp).weight(1f))
                            Column(horizontalAlignment = Alignment.End) {
                                Text(Money.format(amount, currency), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                if (analytics.totalSpent > 0) {
                                    Text("${((amount / analytics.totalSpent) * 100).toInt()}%", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        if (index != top.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }

            // ---- recent transactions ----
            SectionCard {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Recent Transactions", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    TextButton(onClick = { showRecent = !showRecent }) {
                        Icon(if (showRecent) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown, contentDescription = null)
                        Text(if (showRecent) "Hide" else "Show")
                    }
                }
                if (showRecent) {
                    if (transactions.isEmpty()) {
                        EmptyNote("No transactions yet")
                    } else {
                        val latest = transactions.sortedByDescending { it.dateMillis }.take(5)
                        latest.forEachIndexed { index, transaction ->
                            RecentRow(transaction, vm, currency) { onEdit(transaction.id) }
                            if (index != latest.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                        OutlinedButton(onClick = onViewAll, modifier = Modifier.fillMaxWidth()) {
                            Text("View All Transactions")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Metric(title: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun VerticalRule() {
    Box(
        Modifier
            .width(1.dp)
            .height(28.dp)
            .background(MaterialTheme.colorScheme.outlineVariant),
    )
}

@Composable
private fun RecentRow(transaction: Transaction, vm: MainViewModel, currency: String, onClick: () -> Unit) {
    val catalog by vm.catalog.collectAsStateWithLifecycle()
    val category = catalog.category(transaction.categoryId)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CategoryBadge(category, size = 28.dp)
        Column(modifier = Modifier.padding(start = 12.dp).weight(1f)) {
            Text(transaction.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                transaction.localDate.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = amountLabel(transaction, currency),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = amountColor(transaction.type),
        )
    }
}

fun amountLabel(transaction: Transaction, currency: String): String {
    val formatted = Money.format(transaction.amount, currency)
    return if (transaction.type == TransactionType.INCOME) "+$formatted" else formatted
}

@Composable
fun amountColor(type: TransactionType): Color =
    if (type == TransactionType.INCOME) InpensoTheme.colors.income else MaterialTheme.colorScheme.onSurface
