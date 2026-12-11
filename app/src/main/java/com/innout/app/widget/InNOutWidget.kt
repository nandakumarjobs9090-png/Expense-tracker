package com.innout.app.widget

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.ActionParameters
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.innout.app.MainActivity
import com.innout.app.QuickAddActivity
import com.innout.app.data.AnalyticsCalculator
import com.innout.app.data.CategoryCatalog
import com.innout.app.data.InNOutRepository
import com.innout.app.data.SettingsStore
import com.innout.app.data.Transaction
import com.innout.app.util.Money
import java.time.LocalDate
import java.time.Month
import java.time.format.TextStyle as JavaTextStyle
import java.util.Locale
import kotlin.math.abs

private data class WidgetCategoryButton(
    val id: String,
    val label: String,
    val colorInt: Int,
)

/** What the widget shows. Computed once per refresh so the composable stays dumb. */
private data class WidgetData(
    val monthTitle: String,
    val net: String,
    val netIsNegative: Boolean,
    val income: String,
    val spent: String,
    val debitSpent: String,
    val creditSpent: String,
    val showCardSplit: Boolean,
    val budget: Double,
    val budgetFraction: Float,
    val budgetLine: String?,
    val overBudget: Boolean,
    val masked: Boolean,
    val quickCategories: List<WidgetCategoryButton>,
)

class ToggleWidgetMaskAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val settings = InNOutRepository.get(context).settings
        settings.setMaskWidgetAmounts(!settings.maskWidgetAmounts.value)
        InNOutWidget.refresh(context)
    }
}

/**
 * Home-screen widget: this month's spending, income vs. net, budget progress,
 * a quick privacy mask toggle, "+ Add", and category shortcut buttons to open [QuickAddActivity].
 */
class InNOutWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repository = InNOutRepository.get(context)
        val initialTransactions = repository.currentTransactions()
        val initialBudgets = repository.currentBudgets()
        val initialCurrency = SettingsStore.readCurrency(context)
        val initialCatalog = repository.settings.catalog.value
        val initialFavIds = SettingsStore.readFavouriteCategoryIds(context)
        val initialMasked = SettingsStore.readMaskWidgetAmounts(context)

        provideContent {
            val transactions by repository.transactions.collectAsState(initial = initialTransactions)
            val budgets by repository.budgets.collectAsState(initial = initialBudgets)
            val currency by repository.settings.currency.collectAsState(initial = initialCurrency)
            val catalog by repository.settings.catalog.collectAsState(initial = initialCatalog)
            val favIds by repository.settings.favouriteCategoryIds.collectAsState(initial = initialFavIds)
            val masked by repository.settings.maskWidgetAmounts.collectAsState(initial = initialMasked)

            val data = remember(transactions, budgets, currency, catalog, favIds, masked) {
                buildWidgetData(
                    transactions = transactions,
                    budgets = budgets,
                    currency = currency,
                    catalog = catalog,
                    favouriteCategoryIds = favIds,
                    masked = masked,
                )
            }
            GlanceTheme { WidgetContent(context, data) }
        }
    }

    private fun buildWidgetData(
        transactions: List<Transaction>,
        budgets: Map<String, Double>,
        currency: String,
        catalog: CategoryCatalog,
        favouriteCategoryIds: List<String>,
        masked: Boolean,
    ): WidgetData {
        val today = LocalDate.now()

        val state = AnalyticsCalculator.compute(
            transactions = transactions,
            month = today.monthValue,
            year = today.year,
            budgets = budgets,
            today = today,
            categoryName = { it },
            formatMoney = { Money.format(it, currency) },
        )

        val net = state.totalIncome - state.totalSpent
        val budget = state.budget
        val fraction = if (budget > 0) (state.totalSpent / budget).toFloat().coerceIn(0f, 1f) else 0f
        val over = budget > 0 && state.totalSpent > budget

        val budgetLine = when {
            budget <= 0 -> null
            masked -> "Budget ${(fraction * 100).toInt()}% used"
            over -> "${Money.format(state.totalSpent - budget, currency)} over budget"
            else -> {
                val left = Money.format(budget - state.totalSpent, currency)
                val days = state.daysRemainingInMonth
                if (days > 0) "$left left · $days day${if (days == 1) "" else "s"}" else "$left left"
            }
        }

        val visible = catalog.visibleCategories
        val favSet = favouriteCategoryIds.toSet()
        val ordered = visible.filter { it.id in favSet } + visible.filter { it.id !in favSet }
        val quickButtons = ordered.take(4).map { cat ->
            val parsedColor = runCatching { android.graphics.Color.parseColor(cat.colorHex) }
                .getOrDefault(0xFF2B6CF6.toInt())
            WidgetCategoryButton(
                id = cat.id,
                label = cat.displayName.take(9),
                colorInt = parsedColor,
            )
        }

        return WidgetData(
            monthTitle = "${Month.of(today.monthValue).getDisplayName(JavaTextStyle.FULL, Locale.getDefault())} ${today.year}",
            net = if (masked) "••••" else (if (net < 0) "−" else "") + Money.format(abs(net), currency),
            netIsNegative = net < 0,
            income = if (masked) "••••" else Money.format(state.totalIncome, currency),
            spent = if (masked) "••••" else Money.format(state.totalSpent, currency),
            debitSpent = if (masked) "••••" else Money.format(state.debitSpent, currency),
            creditSpent = if (masked) "••••" else Money.format(state.creditSpent, currency),
            showCardSplit = state.debitSpent > 0.0 || state.creditSpent > 0.0,
            budget = budget,
            budgetFraction = fraction,
            budgetLine = budgetLine,
            overBudget = over,
            masked = masked,
            quickCategories = quickButtons,
        )
    }

    companion object {
        suspend fun refresh(context: Context) {
            runCatching { InNOutWidget().updateAll(context.applicationContext) }
        }
    }
}

private val IslandBg = ColorProvider(Color(0xFF0A0C0E))
private val IslandTrack = ColorProvider(Color(0xFF171B23))
private val HeroInk = ColorProvider(Color(0xFFF3F6F8))
private val HeroMuted = ColorProvider(Color(0xFF8E98A8))
private val SapphireAccent = ColorProvider(Color(0xFF3474FF))
private val CreditSky = ColorProvider(Color(0xFF60A5FA))
private val IncomeGreen = ColorProvider(Color(0xFF3DDC84))
private val ExpenseRed = ColorProvider(Color(0xFFFF6B5E))

@androidx.compose.runtime.Composable
private fun WidgetContent(context: Context, data: WidgetData) {
    val openApp = actionStartActivity(
        Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    )
    val openAdd = actionStartActivity(
        Intent(context, MainActivity::class.java)
            .setAction(MainActivity.ACTION_ADD_TRANSACTION)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    )

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(IslandBg)
            .cornerRadius(26.dp)
            .padding(14.dp)
            .clickable(openApp),
        verticalAlignment = Alignment.Vertical.Top,
    ) {
        Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.Vertical.CenterVertically) {
            Text(
                text = data.monthTitle,
                style = TextStyle(
                    color = HeroMuted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                ),
                modifier = GlanceModifier.defaultWeight(),
            )
            Box(
                modifier = GlanceModifier
                    .background(IslandTrack)
                    .cornerRadius(14.dp)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
                    .clickable(actionRunCallback<ToggleWidgetMaskAction>()),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (data.masked) "Show" else "Hide",
                    style = TextStyle(color = HeroInk, fontSize = 11.sp, fontWeight = FontWeight.Medium),
                )
            }
            Spacer(GlanceModifier.width(6.dp))
            Box(
                modifier = GlanceModifier
                    .background(SapphireAccent)
                    .cornerRadius(14.dp)
                    .padding(horizontal = 12.dp, vertical = 4.dp)
                    .clickable(openAdd),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "+ Add",
                    style = TextStyle(color = HeroInk, fontSize = 12.sp, fontWeight = FontWeight.Bold),
                )
            }
        }

        Spacer(GlanceModifier.height(4.dp))

        Text(
            text = data.spent,
            style = TextStyle(
                color = if (data.overBudget && !data.masked) ExpenseRed else HeroInk,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
            ),
        )
        Text(
            text = "Spent this month",
            style = TextStyle(color = HeroMuted, fontSize = 11.sp),
        )

        if (data.showCardSplit) {
            Spacer(GlanceModifier.height(4.dp))
            Row(modifier = GlanceModifier.fillMaxWidth()) {
                Text(
                    text = "• Debit ${data.debitSpent}",
                    style = TextStyle(color = ExpenseRed, fontSize = 11.sp, fontWeight = FontWeight.Medium),
                    modifier = GlanceModifier.defaultWeight(),
                )
                Text(
                    text = "• Credit ${data.creditSpent}",
                    style = TextStyle(color = CreditSky, fontSize = 11.sp, fontWeight = FontWeight.Medium),
                    modifier = GlanceModifier.defaultWeight(),
                )
            }
        }

        Spacer(GlanceModifier.height(6.dp))

        Row(modifier = GlanceModifier.fillMaxWidth()) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text("Income", style = TextStyle(color = HeroMuted, fontSize = 11.sp))
                Text(
                    data.income,
                    style = TextStyle(color = IncomeGreen, fontSize = 14.sp, fontWeight = FontWeight.Bold),
                )
            }
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text("Net", style = TextStyle(color = HeroMuted, fontSize = 11.sp))
                Text(
                    data.net,
                    style = TextStyle(
                        color = if (!data.masked && data.netIsNegative) ExpenseRed else HeroInk,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                )
            }
        }

        if (data.budgetLine != null) {
            Spacer(GlanceModifier.height(8.dp))
            LinearProgressIndicator(
                progress = data.budgetFraction,
                modifier = GlanceModifier.fillMaxWidth().height(6.dp),
                color = if (data.overBudget) ExpenseRed else SapphireAccent,
                backgroundColor = IslandTrack,
            )
            Spacer(GlanceModifier.height(4.dp))
            Row(modifier = GlanceModifier.fillMaxWidth()) {
                Text(
                    text = data.budgetLine,
                    style = TextStyle(
                        color = if (data.overBudget) ExpenseRed else HeroMuted,
                        fontSize = 11.sp,
                    ),
                )
            }
        }

        if (data.quickCategories.isNotEmpty()) {
            Spacer(GlanceModifier.height(8.dp))
            Row(modifier = GlanceModifier.fillMaxWidth()) {
                data.quickCategories.forEachIndexed { index, cat ->
                    if (index > 0) Spacer(GlanceModifier.width(6.dp))
                    val catIntent = Intent(context, QuickAddActivity::class.java).apply {
                        this.data = Uri.parse("innout://quickadd/${cat.id}")
                        putExtra(QuickAddActivity.EXTRA_CATEGORY_ID, cat.id)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    Box(
                        modifier = GlanceModifier
                            .defaultWeight()
                            .background(ColorProvider(Color(cat.colorInt)))
                            .cornerRadius(10.dp)
                            .padding(horizontal = 4.dp, vertical = 6.dp)
                            .clickable(actionStartActivity(catIntent)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = cat.label,
                            maxLines = 1,
                            style = TextStyle(
                                color = ColorProvider(Color.White),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                        )
                    }
                }
            }
        }
    }
}
