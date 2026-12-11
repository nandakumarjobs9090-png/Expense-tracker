package com.innout.app.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle as ComposeTextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.innout.app.MainViewModel
import com.innout.app.capture.CapturedTransactionDispatcher
import com.innout.app.data.ForecastCalculator
import com.innout.app.data.PaymentMethod
import com.innout.app.data.SavingsGoal
import com.innout.app.data.Transaction
import com.innout.app.data.TransactionType
import com.innout.app.ui.components.BarChart
import com.innout.app.ui.components.CategoryBadge
import com.innout.app.ui.components.EmptyNote
import com.innout.app.ui.components.IslandGeometry
import com.innout.app.ui.components.PaymentMethodBadge
import com.innout.app.ui.components.SectionCard
import com.innout.app.ui.components.softIslandShadow
import com.innout.app.ui.theme.InNOutTheme
import com.innout.app.ui.theme.parseHexColor
import com.innout.app.util.Money
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.util.Currency
import java.util.Locale
import java.util.UUID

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
    val savingsGoals by vm.savingsGoals.collectAsStateWithLifecycle()
    val catalog by vm.catalog.collectAsStateWithLifecycle()
    val currency by vm.currency.collectAsStateWithLifecycle()
    val showCardBreakdown by vm.showCardBreakdownOnHome.collectAsStateWithLifecycle()
    val maskAppAmounts by vm.maskAppAmounts.collectAsStateWithLifecycle()
    val cardNicknames by vm.cardNicknames.collectAsStateWithLifecycle()
    val pendingSmsCaptures by vm.pendingSmsCaptures.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var showRecent by rememberSaveable { mutableStateOf(true) }
    var editingGoal by remember { mutableStateOf<SavingsGoal?>(null) }
    var creatingGoal by remember { mutableStateOf(false) }
    var contributingGoal by remember { mutableStateOf<SavingsGoal?>(null) }
    val colors = InNOutTheme.colors

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
                title = {
                    Text(
                        text = buildAnnotatedString {
                            append("IN ")
                            withStyle(SpanStyle(color = MaterialTheme.colorScheme.primary)) {
                                append("N")
                            }
                            append(" OUT")
                        },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                    )
                },
                actions = {
                    Button(
                        onClick = onAdd,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.heroAccent,
                            contentColor = Color.White,
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        modifier = Modifier
                            .padding(end = 12.dp)
                            .height(36.dp),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(IslandGeometry.IconCompact))
                        Text("Add", fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 4.dp))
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
            // ---- pending SMS card classification island pill ----
            if (pendingSmsCaptures.isNotEmpty()) {
                val firstPending = pendingSmsCaptures.first()
                Surface(
                    shape = RoundedCornerShape(50),
                    color = colors.islandBg,
                    border = BorderStroke(1.dp, colors.orange.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .softIslandShadow(50.dp, colors.softShadow, colors.isDark, elevation = 10.dp)
                        .clip(RoundedCornerShape(50))
                        .clickable {
                            runCatching {
                                context.startActivity(
                                    CapturedTransactionDispatcher.buildQuickAddIntent(context, firstPending)
                                )
                            }
                        },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .background(colors.islandSurface, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Rounded.CreditCard,
                                contentDescription = null,
                                tint = colors.orange,
                                modifier = Modifier.size(IslandGeometry.IconCompact),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${pendingSmsCaptures.size} SMS to review · Debit or Credit",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.heroInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${firstPending.title} · ${if (maskAppAmounts) "••••" else Money.format(firstPending.amount, currency)} · tap to classify",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.heroMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            text = "Review",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.orange,
                        )
                    }
                }
            }

            // ---- hero island card: spent this month + debit/credit split + income/net/budget ----
            val netAccent = if (analytics.netCashflow >= 0) colors.heroAccent else colors.debitCoral
            val overBudget = analytics.budget > 0 && analytics.totalSpent > analytics.budget
            val heroSpentColor = if (overBudget) colors.debitCoral else colors.heroInk
            val animatedBudgetRatio by animateFloatAsState(
                targetValue = if (analytics.budget > 0) (analytics.totalSpent / analytics.budget).coerceAtMost(1.0).toFloat() else 0f,
                label = "heroBudgetProgress",
            )
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .softIslandShadow(IslandGeometry.HeroOuter, colors.softShadow, colors.isDark, elevation = 14.dp),
                shape = RoundedCornerShape(IslandGeometry.HeroOuter),
                colors = CardDefaults.cardColors(containerColor = colors.islandBg),
                border = BorderStroke(1.dp, colors.islandBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            ) {
                Column(
                    modifier = Modifier.padding(IslandGeometry.HeroPadding),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "SPENT THIS MONTH",
                            style = MaterialTheme.typography.labelMedium,
                            letterSpacing = 1.sp,
                            color = colors.heroMuted,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = colors.islandSurface,
                                border = BorderStroke(1.dp, colors.islandBorder),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        vm.setMaskAppAmounts(!maskAppAmounts)
                                    },
                            ) {
                                Icon(
                                    imageVector = if (maskAppAmounts) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (maskAppAmounts) "Show amounts" else "Hide amounts",
                                    tint = if (maskAppAmounts) colors.heroAccent else colors.heroMuted,
                                    modifier = Modifier
                                        .padding(horizontal = 8.dp, vertical = 5.dp)
                                        .size(14.dp),
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = colors.islandSurface,
                                border = BorderStroke(1.dp, colors.islandBorder),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        vm.setShowCardBreakdownOnHome(!showCardBreakdown)
                                    },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CreditCard,
                                        contentDescription = "Toggle Debit and Credit breakdown",
                                        tint = if (showCardBreakdown) colors.heroAccent else colors.heroMuted,
                                        modifier = Modifier.size(13.dp),
                                    )
                                    Text(
                                        text = if (showCardBreakdown) "Cards" else "Cards off",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (showCardBreakdown) colors.heroInk else colors.heroMuted,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = if (maskAppAmounts) {
                            AnnotatedString("••••")
                        } else {
                            Money.formatStyledWithColor(analytics.totalSpent, currency, heroSpentColor)
                        },
                        style = ComposeTextStyle(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Black,
                            fontSize = 36.sp,
                            letterSpacing = (-1.5).sp,
                            fontFeatureSettings = "tnum",
                        ),
                        color = heroSpentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    if (showCardBreakdown) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            CardSplitPill(
                                label = "Debit Card",
                                amount = if (maskAppAmounts) AnnotatedString("••••") else Money.formatStyledWithColor(analytics.debitSpent, currency, colors.heroInk),
                                count = analytics.debitCount,
                                dotColor = colors.debitCoral,
                                containerColor = colors.islandSurface,
                                borderColor = colors.islandBorder,
                                inkColor = colors.heroInk,
                                mutedColor = colors.heroMuted,
                                modifier = Modifier.weight(1f),
                            )
                            CardSplitPill(
                                label = "Credit Card",
                                amount = if (maskAppAmounts) AnnotatedString("••••") else Money.formatStyledWithColor(analytics.creditSpent, currency, colors.heroInk),
                                count = analytics.creditCount,
                                dotColor = colors.creditBlue,
                                containerColor = colors.islandSurface,
                                borderColor = colors.islandBorder,
                                inkColor = colors.heroInk,
                                mutedColor = colors.heroMuted,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (analytics.totalSpent > 0.0) {
                            val debitFraction = (analytics.debitSpent / analytics.totalSpent).toFloat().coerceIn(0f, 1f)
                            val creditFraction = (analytics.creditSpent / analytics.totalSpent).toFloat().coerceIn(0f, 1f)
                            val otherFraction = (1f - debitFraction - creditFraction).coerceAtLeast(0f)
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(colors.heroTrack),
                                ) {
                                    if (debitFraction > 0f) {
                                        Box(Modifier.weight(debitFraction).height(6.dp).background(colors.debitCoral))
                                    }
                                    if (creditFraction > 0f) {
                                        Box(Modifier.weight(creditFraction).height(6.dp).background(colors.creditBlue))
                                    }
                                    if (otherFraction > 0f) {
                                        Box(Modifier.weight(otherFraction).height(6.dp).background(colors.heroMuted.copy(alpha = 0.45f)))
                                    }
                                }
                                if (analytics.unspecifiedSpent > 0.0) {
                                    Text(
                                        text = if (maskAppAmounts) {
                                            "Other / unassigned: ••••"
                                        } else {
                                            "Other / unassigned: ${Money.format(analytics.unspecifiedSpent, currency)}"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.heroMuted,
                                    )
                                }
                            }
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        val incomeInk = Color(0xFF4FB885)
                        HeroMetric(
                            "Income",
                            if (maskAppAmounts) AnnotatedString("••••") else Money.formatStyledWithColor(analytics.totalIncome, currency, incomeInk),
                            incomeInk,
                            colors.heroMuted,
                            Modifier.weight(1f),
                        )
                        Box(Modifier.width(1.dp).height(28.dp).background(colors.heroTrack))
                        HeroMetric(
                            "Net",
                            if (maskAppAmounts) AnnotatedString("••••") else Money.formatStyledWithColor(analytics.netCashflow, currency, netAccent),
                            netAccent,
                            colors.heroMuted,
                            Modifier.weight(1f),
                        )
                        if (analytics.budget > 0) {
                            Box(Modifier.width(1.dp).height(28.dp).background(colors.heroTrack))
                            HeroMetric(
                                "Budget",
                                if (maskAppAmounts) AnnotatedString("••••") else Money.formatStyledWithColor(analytics.budget, currency, colors.heroInk),
                                colors.heroInk,
                                colors.heroMuted,
                                Modifier.weight(1f),
                            )
                        }
                    }
                    if (analytics.budget > 0) {
                        val progressColor = when {
                            animatedBudgetRatio < 0.75f -> colors.heroAccent
                            animatedBudgetRatio < 0.9f -> colors.orange
                            else -> colors.debitCoral
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            LinearProgressIndicator(
                                progress = { animatedBudgetRatio },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(6.dp)),
                                color = progressColor,
                                trackColor = colors.heroTrack,
                            )
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${(animatedBudgetRatio * 100).toInt()}% of budget", style = MaterialTheme.typography.bodySmall, color = colors.heroMuted)
                                Text("${analytics.daysRemainingInMonth} days left", style = MaterialTheme.typography.bodySmall, color = colors.heroMuted)
                            }
                        }
                    }
                }
            }

            // ---- month-end forecast ----
            val forecast = remember(analytics) { ForecastCalculator.compute(analytics) }
            SectionCard(title = "Month-End Forecast") {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    val projectedInk = MaterialTheme.colorScheme.onSurface
                    val projectedNetInk = if (forecast.projectedNetSavings >= 0) colors.green else colors.red
                    Metric(
                        title = "Projected Spend",
                        value = if (maskAppAmounts) AnnotatedString("••••") else Money.formatStyledWithColor(forecast.projectedSpend, currency, projectedInk),
                        color = projectedInk,
                        modifier = Modifier.weight(1f),
                    )
                    VerticalRule()
                    Metric(
                        title = "Projected Net",
                        value = if (maskAppAmounts) AnnotatedString("••••") else Money.formatStyledWithColor(forecast.projectedNetSavings, currency, projectedNetInk),
                        color = projectedNetInk,
                        modifier = Modifier.weight(1f),
                    )
                }
                forecast.budgetVariance?.let { variance ->
                    Text(
                        text = if (maskAppAmounts) {
                            "Budget forecast hidden"
                        } else if (variance >= 0) {
                            "On pace to finish ${Money.format(variance, currency)} under budget."
                        } else {
                            "At this pace, spending will exceed budget by ${Money.format(-variance, currency)}."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (variance >= 0) colors.green else colors.red,
                    )
                }
            }

            // ---- savings goals ----
            SectionCard {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Savings Goals", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    TextButton(onClick = { creatingGoal = true }) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(IslandGeometry.IconCompact))
                        Text("New Goal", modifier = Modifier.padding(start = 4.dp))
                    }
                }
                if (savingsGoals.isEmpty()) {
                    EmptyNote("No savings goals yet")
                } else {
                    savingsGoals.forEachIndexed { index, goal ->
                        val goalColor = parseHexColor(goal.colorHex)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { editingGoal = goal }
                                .padding(vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(goal.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                                    val targetDateText = goal.targetDate?.let {
                                        " · Target ${it.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))}"
                                    }.orEmpty()
                                    Text(
                                        "${Money.format(goal.savedAmount, currency)} of ${Money.format(goal.targetAmount, currency)}$targetDateText",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                TextButton(onClick = { contributingGoal = goal }) {
                                    Text("+ Add")
                                }
                            }
                            LinearProgressIndicator(
                                progress = { goal.progress.toFloat() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(6.dp)),
                                color = goalColor,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            )
                        }
                        if (index != savingsGoals.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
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
                        val rowInk = MaterialTheme.colorScheme.onSurface
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CategoryBadge(category)
                            Text(category.displayName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, modifier = Modifier.padding(start = 10.dp).weight(1f))
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = if (maskAppAmounts) AnnotatedString("••••") else Money.formatStyledWithColor(amount, currency, rowInk),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = rowInk,
                                )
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
                        Icon(if (showRecent) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown, contentDescription = null, modifier = Modifier.size(IslandGeometry.IconCompact))
                        Text(if (showRecent) "Hide" else "Show")
                    }
                }
                if (showRecent) {
                    if (transactions.isEmpty()) {
                        EmptyNote("No transactions yet")
                    } else {
                        val latest = transactions.sortedByDescending { it.dateMillis }.take(5)
                        latest.forEachIndexed { index, transaction ->
                            RecentRow(transaction, vm, currency, maskAppAmounts, cardNicknames) { onEdit(transaction.id) }
                            if (index != latest.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                        OutlinedButton(onClick = onViewAll, shape = RoundedCornerShape(IslandGeometry.CardInner), modifier = Modifier.fillMaxWidth()) {
                            Text("View All Transactions")
                        }
                    }
                }
            }
        }
    }

    if (creatingGoal || editingGoal != null) {
        SavingsGoalDialog(
            initial = editingGoal,
            currency = currency,
            onDismiss = {
                creatingGoal = false
                editingGoal = null
            },
            onSave = { goal ->
                vm.saveSavingsGoal(goal)
                creatingGoal = false
                editingGoal = null
                vm.notify("Savings goal saved")
            },
            onDelete = editingGoal?.let { goal ->
                {
                    vm.deleteSavingsGoal(goal.id)
                    editingGoal = null
                    vm.notify("Savings goal deleted")
                }
            },
        )
    }

    contributingGoal?.let { goal ->
        ContributeGoalDialog(
            goal = goal,
            currency = currency,
            onDismiss = { contributingGoal = null },
            onAdd = { delta ->
                vm.contributeToGoal(goal.id, delta)
                contributingGoal = null
                vm.notify("Added ${Money.format(delta, currency)} to ${goal.name}")
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SavingsGoalDialog(
    initial: SavingsGoal?,
    currency: String,
    onDismiss: () -> Unit,
    onSave: (SavingsGoal) -> Unit,
    onDelete: (() -> Unit)?,
) {
    var name by rememberSaveable { mutableStateOf(initial?.name.orEmpty()) }
    var targetText by rememberSaveable { mutableStateOf(initial?.let { Money.editable(it.targetAmount) }.orEmpty()) }
    var savedText by rememberSaveable { mutableStateOf(initial?.let { Money.editable(it.savedAmount) } ?: "0") }
    var hasTargetDate by rememberSaveable { mutableStateOf(initial?.targetDate != null) }
    var targetEpochDay by rememberSaveable {
        mutableLongStateOf((initial?.targetDate ?: LocalDate.now().plusMonths(3)).toEpochDay())
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val symbol = remember(currency) {
        runCatching { Currency.getInstance(currency).getSymbol(Locale.getDefault()) }.getOrDefault(currency)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(if (initial == null) "New Savings Goal" else "Edit Savings Goal")
                if (onDelete != null) {
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    label = { Text("Goal name (e.g. Emergency Fund)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = targetText,
                    onValueChange = { input ->
                        if (input.all { it.isDigit() || it == '.' || it == ',' } && input.count { it == '.' || it == ',' } <= 1) {
                            targetText = input
                            error = null
                        }
                    },
                    label = { Text("Target amount") },
                    prefix = { Text(symbol) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = savedText,
                    onValueChange = { input ->
                        if (input.all { it.isDigit() || it == '.' || it == ',' } && input.count { it == '.' || it == ',' } <= 1) {
                            savedText = input
                            error = null
                        }
                    },
                    label = { Text("Saved so far") },
                    prefix = { Text(symbol) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Rounded.DateRange, contentDescription = null, modifier = Modifier.size(IslandGeometry.IconCompact))
                    Text(
                        text = if (hasTargetDate) {
                            "Target: ${LocalDate.ofEpochDay(targetEpochDay).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))}"
                        } else {
                            "Set target date (optional)"
                        },
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
                if (hasTargetDate) {
                    TextButton(onClick = { hasTargetDate = false }) { Text("Clear target date") }
                }
                error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val trimmed = name.trim()
                    val target = Money.parse(targetText)
                    val saved = if (savedText.isBlank()) 0.0 else Money.parse(savedText)
                    when {
                        trimmed.isEmpty() -> error = "Enter a goal name."
                        target == null || !target.isFinite() || target <= 0.0 -> error = "Enter a valid target amount."
                        saved == null || !saved.isFinite() || saved < 0.0 -> error = "Enter a valid saved amount."
                        else -> onSave(
                            SavingsGoal(
                                id = initial?.id ?: UUID.randomUUID().toString(),
                                name = trimmed,
                                targetAmount = target,
                                savedAmount = saved,
                                targetDate = if (hasTargetDate) LocalDate.ofEpochDay(targetEpochDay) else null,
                                colorHex = initial?.colorHex ?: "#3474FF",
                                iconKey = initial?.iconKey ?: "bank",
                            )
                        )
                    }
                },
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )

    if (showDatePicker) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = LocalDate.ofEpochDay(targetEpochDay)
                .atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { millis ->
                        targetEpochDay = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate().toEpochDay()
                        hasTargetDate = true
                    }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } },
        ) { DatePicker(state = state) }
    }
}

@Composable
private fun ContributeGoalDialog(
    goal: SavingsGoal,
    currency: String,
    onDismiss: () -> Unit,
    onAdd: (Double) -> Unit,
) {
    var amountText by rememberSaveable { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val symbol = remember(currency) {
        runCatching { Currency.getInstance(currency).getSymbol(Locale.getDefault()) }.getOrDefault(currency)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add to ${goal.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { input ->
                        if (input.all { it.isDigit() || it == '.' || it == ',' } && input.count { it == '.' || it == ',' } <= 1) {
                            amountText = input
                            error = null
                        }
                    },
                    label = { Text("Amount") },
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
                    val amount = Money.parse(amountText)
                    if (amount == null || !amount.isFinite() || amount <= 0.0) {
                        error = "Enter a valid amount."
                    } else {
                        onAdd(amount)
                    }
                },
            ) { Text("Add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun Metric(title: String, value: AnnotatedString, color: Color, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun CardSplitPill(
    label: String,
    amount: AnnotatedString,
    count: Int,
    dotColor: Color,
    containerColor: Color,
    borderColor: Color,
    inkColor: Color,
    mutedColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(IslandGeometry.HeroInner),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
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
                    style = MaterialTheme.typography.labelSmall,
                    color = mutedColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = amount,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = inkColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "$count txn${if (count == 1) "" else "s"}",
                style = MaterialTheme.typography.labelSmall,
                color = mutedColor,
            )
        }
    }
}

@Composable
private fun HeroMetric(title: String, value: AnnotatedString, color: Color, labelColor: Color, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, style = MaterialTheme.typography.labelMedium, color = labelColor)
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
private fun RecentRow(
    transaction: Transaction,
    vm: MainViewModel,
    currency: String,
    masked: Boolean,
    cardNicknames: Map<String, String>,
    onClick: () -> Unit,
) {
    val catalog by vm.catalog.collectAsStateWithLifecycle()
    val category = catalog.category(transaction.categoryId)
    val rowColor = amountColor(transaction.type)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CategoryBadge(category, size = 28.dp)
        Column(modifier = Modifier.padding(start = 12.dp).weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    transaction.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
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
            Text(
                Instant.ofEpochMilli(transaction.dateMillis)
                    .atZone(ZoneId.systemDefault())
                    .format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = if (masked) AnnotatedString("••••") else amountStyledLabel(transaction, currency, rowColor),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = rowColor,
        )
    }
}

fun amountLabel(transaction: Transaction, currency: String): String {
    val formatted = Money.format(transaction.amount, currency)
    return if (transaction.type == TransactionType.INCOME) "+$formatted" else formatted
}

fun amountStyledLabel(transaction: Transaction, currency: String, color: Color): AnnotatedString {
    val prefix = if (transaction.type == TransactionType.INCOME) "+" else ""
    return Money.formatStyledWithColor(transaction.amount, currency, color, prefix = prefix)
}

@Composable
fun amountColor(type: TransactionType): Color =
    if (type == TransactionType.INCOME) InNOutTheme.colors.income else MaterialTheme.colorScheme.onSurface
