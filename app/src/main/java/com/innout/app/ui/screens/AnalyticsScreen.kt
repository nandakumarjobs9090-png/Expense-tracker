package com.innout.app.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.innout.app.MainViewModel
import com.innout.app.data.AnalyticsCalculator
import com.innout.app.data.AnalyticsState
import com.innout.app.data.CategoryCatalog
import com.innout.app.data.PatternAnalysis
import com.innout.app.data.SpendingInsight
import com.innout.app.data.Tone
import com.innout.app.ui.components.AppIcon
import com.innout.app.ui.components.BarChart
import com.innout.app.ui.components.CategoryBadge
import com.innout.app.ui.components.DonutChart
import com.innout.app.ui.components.DonutSlice
import com.innout.app.ui.components.EmptyNote
import com.innout.app.ui.components.IslandGeometry
import com.innout.app.ui.components.LineChart
import com.innout.app.ui.components.MonthSwitcher
import com.innout.app.ui.components.SectionCard
import com.innout.app.ui.components.softIslandShadow
import com.innout.app.ui.theme.InNOutColors
import com.innout.app.ui.theme.InNOutTheme
import com.innout.app.ui.theme.parseHexColor
import com.innout.app.util.Money
import java.time.YearMonth
import kotlin.math.abs

private enum class AnalyticsTab(val label: String) { OVERVIEW("Overview"), TRENDS("Trends"), INSIGHTS("Insights"), BUDGET("Budget") }

private const val MONTH_HISTORY = 35L

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalyticsScreen(vm: MainViewModel) {
    val state by vm.analytics.collectAsStateWithLifecycle()
    val month by vm.analyticsMonth.collectAsStateWithLifecycle()
    val catalog by vm.catalog.collectAsStateWithLifecycle()
    val currency by vm.currency.collectAsStateWithLifecycle()
    val masked by vm.maskAppAmounts.collectAsStateWithLifecycle()
    var tabIndex by rememberSaveable { mutableStateOf(0) }
    val tabs = AnalyticsTab.entries
    val now = YearMonth.now()

    Scaffold(topBar = { TopAppBar(title = { Text("Analytics") }) }) { padding ->
        Column(modifier = Modifier.padding(padding)) {
            MonthSwitcher(
                month = month,
                onChange = vm::setAnalyticsMonth,
                modifier = Modifier.padding(horizontal = 8.dp),
                earliest = now.minusMonths(MONTH_HISTORY),
                latest = now.plusMonths(12), // budgets can be planned for upcoming months
            )
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                tabs.forEachIndexed { index, tab ->
                    SegmentedButton(
                        selected = index == tabIndex,
                        onClick = { tabIndex = index },
                        shape = SegmentedButtonDefaults.itemShape(index, tabs.size),
                    ) { Text(tab.label, maxLines = 1, style = MaterialTheme.typography.labelMedium) }
                }
            }
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                when (tabs[tabIndex]) {
                    AnalyticsTab.OVERVIEW -> OverviewTab(state, catalog, currency, masked)
                    AnalyticsTab.TRENDS -> TrendsTab(state, catalog, currency)
                    AnalyticsTab.INSIGHTS -> InsightsTab(state, catalog, currency)
                    AnalyticsTab.BUDGET -> BudgetTab(state, catalog, currency, vm)
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Overview

@Composable
private fun OverviewTab(state: AnalyticsState, catalog: CategoryCatalog, currency: String, masked: Boolean) {
    val colors = InNOutTheme.colors
    val budgetPercent = if (state.budget > 0) minOf(100.0, state.totalSpent / state.budget * 100) else 0.0
    val defaultInk = MaterialTheme.colorScheme.onSurface

    val cards = listOf(
        SummaryCardData(
            "Total Spent",
            if (masked) AnnotatedString("••••") else Money.formatStyledWithColor(state.totalSpent, currency, defaultInk),
            "money",
            colors.blue,
        ),
        SummaryCardData(
            "Income",
            if (masked) AnnotatedString("••••") else Money.formatStyledWithColor(state.totalIncome, currency, colors.green),
            "arrow_down",
            colors.green,
            valueColor = colors.green,
        ),
        SummaryCardData(
            "Net",
            if (masked) AnnotatedString("••••") else Money.formatStyledWithColor(state.netCashflow, currency, if (state.netCashflow >= 0) colors.green else colors.red),
            "net",
            if (state.netCashflow >= 0) colors.green else colors.red,
            valueColor = if (state.netCashflow >= 0) colors.green else colors.red,
        ),
        SummaryCardData(
            "Daily Average",
            if (masked) AnnotatedString("••••") else Money.formatStyledWithColor(state.averageDailySpend, currency, defaultInk),
            "schedule",
            colors.green,
        ),
        if (state.budget > 0) {
            val budgetTone = if (budgetPercent >= 90) colors.red else if (budgetPercent >= 75) colors.orange else colors.blue
            SummaryCardData(
                "Budget Used", AnnotatedString("${budgetPercent.toInt()}%"), "pie",
                budgetTone,
                valueColor = budgetTone,
            )
        } else {
            SummaryCardData("Budget", AnnotatedString("Not Set"), "pie", MaterialTheme.colorScheme.outline, valueColor = MaterialTheme.colorScheme.onSurfaceVariant)
        },
        if (state.budget > 0 && state.daysRemainingInMonth > 0) {
            SummaryCardData(
                "Per Day Left",
                if (masked) AnnotatedString("••••") else Money.formatStyledWithColor(state.budgetRemainingPerDay, currency, defaultInk),
                "schedule",
                colors.purple,
            )
        } else {
            SummaryCardData("Days Left", AnnotatedString("${state.daysRemainingInMonth} days"), "calendar", colors.purple)
        },
    )
    cards.chunked(2).forEach { pair ->
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            pair.forEach { SummaryCard(it, Modifier.weight(1f)) }
        }
    }

    if (state.totalSpent > 0.0 && (state.debitSpent > 0.0 || state.creditSpent > 0.0)) {
        SectionCard(title = "Spending by Card") {
            val entries = listOf(
                Triple("Debit Card", state.debitSpent, colors.debitCoral),
                Triple("Credit Card", state.creditSpent, colors.creditBlue),
                Triple("Other / Unassigned", state.unspecifiedSpent, MaterialTheme.colorScheme.outline),
            ).filter { it.second > 0.0 }

            entries.forEach { (label, amount, barColor) ->
                val pct = ((amount / state.totalSpent) * 100).toInt()
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(Modifier.size(8.dp).background(barColor, CircleShape))
                            Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        }
                        Text(
                            text = if (masked) AnnotatedString("•••• · $pct%") else Money.formatStyledWithColor(amount, currency, defaultInk),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    LinearProgressIndicator(
                        progress = { (amount / state.totalSpent).toFloat().coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
                        color = barColor,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    )
                }
            }
        }
    }

    if (state.topMerchants.isNotEmpty()) {
        SectionCard(title = "Top Merchants") {
            state.topMerchants.forEachIndexed { index, merchant ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(merchant.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${merchant.count} transaction${if (merchant.count == 1) "" else "s"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(
                        text = if (masked) AnnotatedString("••••") else Money.formatStyledWithColor(merchant.totalAmount, currency, defaultInk),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = defaultInk,
                    )
                }
                if (index != state.topMerchants.lastIndex) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
    }

    SectionCard(title = "Daily Spending") {
        if (state.dailySpending.isEmpty()) {
            EmptyNote("No data available")
        } else {
            BarChart(
                values = state.dailySpending.map { it.amount },
                labels = state.dailySpending.map { it.dayOfMonth.toString() },
                labelEvery = 5,
                averageLine = state.averageDailySpend,
                averageColor = colors.green,
                barColor = colors.blue,
                height = 200.dp,
            )
            if (state.averageDailySpend > 0) {
                Text(
                    "Dashed line: average on days with spending (${Money.format(state.averageDailySpend, currency)})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    SectionCard(title = "Spending by Category") {
        if (state.spendingByCategory.isEmpty()) {
            EmptyNote("No data available")
        } else {
            val sorted = state.spendingByCategory.entries.sortedByDescending { it.value }
            DonutChart(
                slices = sorted.map { DonutSlice(it.value, parseHexColor(catalog.category(it.key).colorHex)) },
                modifier = Modifier.fillMaxWidth().height(200.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                for ((categoryId, amount) in sorted) {
                    val category = catalog.category(categoryId)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Dot(parseHexColor(category.colorHex))
                        Text(category.displayName, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(start = 8.dp).weight(1f))
                        Column(horizontalAlignment = Alignment.End) {
                            Text(Money.format(amount, currency), style = MaterialTheme.typography.bodyMedium)
                            if (state.totalSpent > 0) {
                                Text("${((amount / state.totalSpent) * 100).toInt()}%", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class SummaryCardData(
    val title: String,
    val value: AnnotatedString,
    val iconKey: String,
    val iconColor: Color,
    val valueColor: Color? = null,
)

@Composable
private fun SummaryCard(data: SummaryCardData, modifier: Modifier = Modifier) {
    val colors = InNOutTheme.colors
    val ink = data.valueColor ?: MaterialTheme.colorScheme.onSurface
    Card(
        modifier = modifier
            .height(104.dp)
            .softIslandShadow(IslandGeometry.CardOuter, colors.softShadow, colors.isDark, elevation = 8.dp),
        shape = RoundedCornerShape(IslandGeometry.CardOuter),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(IslandGeometry.CardPadding), verticalArrangement = Arrangement.SpaceBetween) {
            Row(verticalAlignment = Alignment.Top) {
                AppIcon(data.iconKey, modifier = Modifier.size(18.dp), tint = data.iconColor)
                Text(
                    data.title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    modifier = Modifier.padding(start = 6.dp),
                )
            }
            Text(
                data.value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun Dot(color: Color, size: Int = 12) {
    Box(Modifier.size(size.dp).background(color, CircleShape))
}

// ------------------------------------------------------------------ Trends

@Composable
private fun TrendsTab(state: AnalyticsState, catalog: CategoryCatalog, currency: String) {
    val colors = InNOutTheme.colors

    SectionCard(title = "Monthly Spending") {
        val trends = state.monthlyTrends
        if (trends.isEmpty()) {
            EmptyNote("No data available")
        } else {
            LineChart(
                values = trends.map { it.amount },
                labels = trends.map { it.monthName },
                lineColor = colors.blue,
                height = 200.dp,
            )
            val first = trends.first()
            val last = trends.last()
            if (first.amount > 0 && last.amount > 0) {
                val change = (last.amount - first.amount) / first.amount * 100
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        if (change >= 0) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward,
                        contentDescription = null,
                        tint = if (change >= 0) colors.red else colors.green,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        "${abs(change).toInt()}% ${if (change >= 0) "increase" else "decrease"} over ${trends.size} months",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(start = 6.dp),
                    )
                }
            }
        }
    }

    SectionCard(title = "Category Changes") {
        val changes = state.categoryTrends
            .filter { it.previousAmount > 0 }
            .sortedByDescending { abs(it.percentChange) }
            .take(4)
        if (state.categoryTrends.isEmpty()) {
            EmptyNote("No data available for comparison")
        } else {
            for (trend in changes) {
                val category = catalog.category(trend.categoryId)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Dot(parseHexColor(category.colorHex))
                    Text(category.displayName, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(start = 8.dp).weight(1f))
                    Icon(
                        if (trend.isIncreasing) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward,
                        contentDescription = null,
                        tint = if (trend.isIncreasing) colors.red else colors.green,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        "${abs(trend.percentChange).toInt()}%",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (trend.isIncreasing) colors.red else colors.green,
                        modifier = Modifier.padding(horizontal = 8.dp),
                    )
                    Column(horizontalAlignment = Alignment.End) {
                        Text(Money.format(trend.currentAmount, currency), style = MaterialTheme.typography.bodyMedium)
                        Text(Money.format(trend.previousAmount, currency), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            if (changes.isEmpty()) EmptyNote("No data available for comparison")
        }
    }

    if (state.projectedMonthlySpend > 0) {
        SectionCard(title = "Monthly Projection") {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                LabeledValue("Projected", Money.format(state.projectedMonthlySpend, currency), Modifier.weight(1f))
                if (state.budget > 0) {
                    LabeledValue("Budget", Money.format(state.budget, currency), Modifier.weight(1f))
                    val difference = state.projectedMonthlySpend - state.budget
                    LabeledValue(
                        "Difference", Money.format(abs(difference), currency), Modifier.weight(1f),
                        valueColor = if (difference > 0) colors.red else colors.green,
                    )
                }
            }
            if (state.budget > 0) {
                val over = state.projectedMonthlySpend > state.budget
                Text(
                    if (over) "You are projected to exceed your budget" else "You are projected to stay under budget",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (over) colors.red else colors.green,
                )
            }
        }
    }
}

@Composable
private fun LabeledValue(label: String, value: String, modifier: Modifier = Modifier, valueColor: Color? = null) {
    Column(modifier = modifier) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = valueColor ?: MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

// ---------------------------------------------------------------- Insights

@Composable
private fun InsightsTab(state: AnalyticsState, catalog: CategoryCatalog, currency: String) {
    SectionCard(title = "Key Statistics") {
        val biggest = state.biggestExpenseCategory
        if (biggest == null && state.mostActiveWeekday == null) {
            EmptyNote("No data available")
        }
        if (biggest != null) {
            val category = catalog.category(biggest.first)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Top Spending Category", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Dot(parseHexColor(category.colorHex))
                        Text(category.displayName, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(start = 8.dp))
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    if (state.totalSpent > 0) {
                        Text("${((biggest.second / state.totalSpent) * 100).toInt()}% of total", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(Money.format(biggest.second, currency), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
            }
        }
        state.mostActiveWeekday?.let { weekday ->
            if (biggest != null) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Most Active Days", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(weekday, style = MaterialTheme.typography.titleSmall)
                }
                AppIcon("schedule", tint = InNOutTheme.colors.blue)
            }
        }
    }

    SectionCard(title = "Smart Insights") {
        if (state.insights.isEmpty()) {
            EmptyNote("No insights available yet")
        } else {
            state.insights.forEach { InsightRow(it) }
        }
    }

    SectionCard(title = "Spending Patterns") {
        if (state.weekdayVsWeekend == null && state.monthlyPattern == null) {
            EmptyNote("Not enough data")
        } else {
            state.weekdayVsWeekend?.let { PatternRow("Weekday vs Weekend", it) }
            state.monthlyPattern?.let { PatternRow("Monthly Pattern", it) }
        }
    }
}

@Composable
private fun InsightRow(insight: SpendingInsight) {
    ToneRow(insight.tone, insight.iconKey, insight.title, insight.description, caption = null)
}

@Composable
private fun PatternRow(caption: String, pattern: PatternAnalysis) {
    ToneRow(pattern.tone, pattern.iconKey, pattern.title, pattern.description, caption)
}

@Composable
private fun ToneRow(tone: Tone, iconKey: String, title: String, description: String, caption: String?) {
    val color = InNOutTheme.colors.tone(tone)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(color.copy(alpha = 0.10f), RoundedCornerShape(12.dp))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(iconKey, modifier = Modifier.size(26.dp), tint = color)
        Column(modifier = Modifier.padding(start = 14.dp)) {
            if (caption != null) Text(caption, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// ------------------------------------------------------------------ Budget

@Composable
private fun BudgetTab(state: AnalyticsState, catalog: CategoryCatalog, currency: String, vm: MainViewModel) {
    val colors = InNOutTheme.colors
    val allCategoryBudgets by vm.categoryBudgets.collectAsStateWithLifecycle()
    val monthKey = remember(state.month, state.year) { AnalyticsCalculator.budgetKey(state.month, state.year) }
    val monthCategoryBudgets = remember(allCategoryBudgets, monthKey) {
        allCategoryBudgets.filter { it.monthKey == monthKey }
    }
    var input by rememberSaveable(state.month, state.year, state.budget) { mutableStateOf(Money.editable(state.budget)) }
    var categoryDialogTarget by remember { mutableStateOf<Pair<String, Double>?>(null) }

    SectionCard(title = "Set Monthly Budget") {
        OutlinedTextField(
            value = input,
            onValueChange = { text ->
                if (text.all { it.isDigit() || it == '.' || it == ',' } && text.count { it == '.' || it == ',' } <= 1) input = text
            },
            label = { Text("Budget Amount") },
            prefix = {
                Text(runCatching { java.util.Currency.getInstance(currency).getSymbol(java.util.Locale.getDefault()) }.getOrDefault(currency))
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth(),
        )
        Button(
            onClick = {
                val amount = if (input.isBlank()) 0.0 else Money.parse(input)
                if (amount == null || !amount.isFinite() || amount < 0) {
                    vm.notify("Please enter a valid amount.")
                } else {
                    vm.saveBudget(state.month, state.year, amount)
                    vm.notify(if (amount > 0) "Your monthly budget has been saved successfully." else "Budget removed.")
                }
            },
            modifier = Modifier.fillMaxWidth().height(48.dp),
        ) { Text("Save Budget") }
    }

    if (state.budget > 0) {
        val progress = (state.totalSpent / state.budget).coerceAtMost(1.0)
        val progressColor = when {
            progress < 0.75 -> colors.blue
            progress < 0.9 -> colors.orange
            else -> colors.red
        }
        SectionCard(title = "Budget Status") {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${(progress * 100).toInt()}% Used", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("${((1 - progress) * 100).toInt()}% Remaining", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            LinearProgressIndicator(
                progress = { progress.toFloat() },
                modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(6.dp)),
                color = progressColor,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
            )
            Row(modifier = Modifier.fillMaxWidth()) {
                LabeledValue("Spent", Money.format(state.totalSpent, currency), Modifier.weight(1f))
                LabeledValue("Remaining", Money.format(maxOf(0.0, state.budget - state.totalSpent), currency), Modifier.weight(1f))
            }
            if (state.daysRemainingInMonth > 0) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(modifier = Modifier.fillMaxWidth()) {
                    LabeledValue("Days Remaining", "${state.daysRemainingInMonth} days", Modifier.weight(1f))
                    LabeledValue("Daily Budget Left", Money.format(state.budgetRemainingPerDay, currency), Modifier.weight(1f))
                }
            }
        }

        RecommendationsCard(state, catalog, currency)
    }

    SectionCard {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Category Budgets", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            TextButton(
                onClick = {
                    val defaultId = catalog.visibleCategories.firstOrNull()?.id ?: "builtin-food"
                    val existing = monthCategoryBudgets.firstOrNull { it.categoryId == defaultId }?.amount ?: 0.0
                    categoryDialogTarget = defaultId to existing
                },
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Text("Set", modifier = Modifier.padding(start = 4.dp))
            }
        }
        if (monthCategoryBudgets.isEmpty()) {
            EmptyNote("No per-category budgets set for this month. Alerts fire at 80% and 100%.")
        } else {
            monthCategoryBudgets.forEachIndexed { index, cb ->
                val cat = catalog.category(cb.categoryId)
                val spent = state.spendingByCategory[cb.categoryId] ?: 0.0
                val ratio = if (cb.amount > 0) (spent / cb.amount).coerceAtMost(1.0) else 0.0
                val barColor = when {
                    ratio < 0.8 -> colors.blue
                    ratio < 1.0 -> colors.orange
                    else -> colors.red
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { categoryDialogTarget = cb.categoryId to cb.amount }
                        .padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CategoryBadge(cat, size = 26.dp)
                        Text(cat.displayName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                        Text(
                            "${Money.format(spent, currency)} / ${Money.format(cb.amount, currency)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (spent >= cb.amount) colors.red else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    LinearProgressIndicator(
                        progress = { ratio.toFloat() },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
                        color = barColor,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    )
                }
                if (index != monthCategoryBudgets.lastIndex) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
    }

    categoryDialogTarget?.let { (initialCategoryId, initialAmount) ->
        CategoryBudgetDialog(
            catalog = catalog,
            currency = currency,
            initialCategoryId = initialCategoryId,
            initialAmount = initialAmount,
            existingAmounts = monthCategoryBudgets.associate { it.categoryId to it.amount },
            onDismiss = { categoryDialogTarget = null },
            onSave = { categoryId, amount ->
                vm.saveCategoryBudget(state.month, state.year, categoryId, amount)
                categoryDialogTarget = null
                vm.notify(if (amount > 0) "Category budget saved" else "Category budget removed")
            },
        )
    }

    SectionCard(title = "Budget History") {
        if (state.budgetHistory.isEmpty()) {
            EmptyNote("Not enough budget history yet")
        } else {
            BarChart(
                values = state.budgetHistory.map { it.percent },
                labels = state.budgetHistory.map { it.monthName },
                barColors = state.budgetHistory.map { colors.tone(it.tone) },
                averageLine = 100.0,
                averageColor = Color.Gray,
                maxLabel = "dashed line = 100% of budget",
                height = 200.dp,
            )
            val onBudget = state.budgetHistory.count { it.percent <= 100 }
            Text(
                "$onBudget of ${state.budgetHistory.size} months on or under budget",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun RecommendationsCard(state: AnalyticsState, catalog: CategoryCatalog, currency: String) {
    val colors: InNOutColors = InNOutTheme.colors
    val biggest = state.biggestExpenseCategory
    val overBudget = state.totalSpent > state.budget
    val showReduce = biggest != null && overBudget
    val showBackOnTrack = overBudget && state.daysRemainingInMonth > 0
    val suggested = state.suggestedBudget
    val showSuggested = suggested > 0 && abs(suggested - state.budget) / state.budget > 0.1
    if (!showReduce && !showBackOnTrack && !showSuggested) return

    SectionCard(title = "Recommendations") {
        if (showReduce && biggest != null) {
            val category = catalog.category(biggest.first)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Consider Reducing", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Dot(parseHexColor(category.colorHex))
                        Text(category.displayName, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(start = 8.dp))
                    }
                }
                Text(Money.format(biggest.second, currency), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
        }
        if (showBackOnTrack) {
            val amount = abs(state.budget * 0.9 - state.totalSpent)
            Column {
                Text("To Get Back on Track", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    "You need to spend ${Money.format(amount, currency)} less than budgeted for the rest of the month.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        if (showSuggested) {
            val change = ((suggested - state.budget) / state.budget * 100).toInt()
            Column {
                Text("Suggested Next Month", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(Money.format(suggested, currency), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        text = if (suggested > state.budget) " (+$change%)" else " (${change}%)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (suggested > state.budget) colors.red else colors.green,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategoryBudgetDialog(
    catalog: CategoryCatalog,
    currency: String,
    initialCategoryId: String,
    initialAmount: Double,
    existingAmounts: Map<String, Double>,
    onDismiss: () -> Unit,
    onSave: (String, Double) -> Unit,
) {
    var categoryId by rememberSaveable { mutableStateOf(initialCategoryId) }
    var amountText by rememberSaveable { mutableStateOf(Money.editable(initialAmount)) }
    var expanded by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val symbol = remember(currency) {
        runCatching { java.util.Currency.getInstance(currency).getSymbol(java.util.Locale.getDefault()) }.getOrDefault(currency)
    }
    val pickable = remember(catalog, categoryId) { catalog.categoriesForPicker(including = categoryId) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Category Budget") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
                    OutlinedTextField(
                        value = catalog.category(categoryId).displayName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Category") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth(),
                    )
                    ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        pickable.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat.displayName) },
                                onClick = {
                                    categoryId = cat.id
                                    amountText = Money.editable(existingAmounts[cat.id] ?: 0.0)
                                    expanded = false
                                },
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { input ->
                        if (input.all { it.isDigit() || it == '.' || it == ',' } && input.count { it == '.' || it == ',' } <= 1) {
                            amountText = input
                            error = null
                        }
                    },
                    label = { Text("Monthly limit (0 to remove)") },
                    prefix = { Text(symbol) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
                error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val amount = if (amountText.isBlank()) 0.0 else Money.parse(amountText)
                    if (amount == null || !amount.isFinite() || amount < 0.0) {
                        error = "Enter a valid amount."
                    } else {
                        onSave(categoryId, amount)
                    }
                },
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
