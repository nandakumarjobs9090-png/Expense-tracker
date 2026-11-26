package com.innout.app.data

data class MonthEndForecast(
    val projectedSpend: Double,
    val projectedNetSavings: Double,
    /** Positive means projected under budget; negative means projected over budget; null if no budget set. */
    val budgetVariance: Double?,
)

/** Pure-Kotlin month-end projection helper. */
object ForecastCalculator {
    fun compute(analytics: AnalyticsState): MonthEndForecast {
        val projectedSpend = analytics.projectedMonthlySpend
        val projectedNet = analytics.totalIncome - projectedSpend
        val variance = if (analytics.budget > 0) analytics.budget - projectedSpend else null
        return MonthEndForecast(
            projectedSpend = projectedSpend,
            projectedNetSavings = projectedNet,
            budgetVariance = variance,
        )
    }
}
