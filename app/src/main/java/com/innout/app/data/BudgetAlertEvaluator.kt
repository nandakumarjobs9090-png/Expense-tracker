package com.innout.app.data

enum class BudgetAlertLevel(val thresholdPercent: Int) {
    WARNING_80(80),
    EXCEEDED_100(100),
}

data class BudgetAlert(
    val keysToRecord: Set<String>,
    val label: String,
    val level: BudgetAlertLevel,
    val spent: Double,
    val limit: Double,
)

/** Evaluates overall and per-category monthly budgets for newly crossed 80% and 100% thresholds. */
object BudgetAlertEvaluator {

    fun evaluate(
        monthKey: String,
        overallSpent: Double,
        overallLimit: Double,
        categorySpent: Map<String, Double>,
        categoryLimits: Map<String, Double>,
        categoryName: (String) -> String,
        alreadyAlertedKeys: Set<String>,
    ): List<BudgetAlert> {
        val alerts = mutableListOf<BudgetAlert>()

        checkScope(
            monthKey = monthKey,
            scopeId = "overall",
            label = "Monthly budget",
            spent = overallSpent,
            limit = overallLimit,
            alreadyAlertedKeys = alreadyAlertedKeys,
        )?.let(alerts::add)

        for ((categoryId, limit) in categoryLimits) {
            val spent = categorySpent[categoryId] ?: 0.0
            checkScope(
                monthKey = monthKey,
                scopeId = categoryId,
                label = "${categoryName(categoryId)} budget",
                spent = spent,
                limit = limit,
                alreadyAlertedKeys = alreadyAlertedKeys,
            )?.let(alerts::add)
        }

        return alerts
    }

    private fun checkScope(
        monthKey: String,
        scopeId: String,
        label: String,
        spent: Double,
        limit: Double,
        alreadyAlertedKeys: Set<String>,
    ): BudgetAlert? {
        if (limit <= 0.0 || spent <= 0.0) return null
        val key80 = "$monthKey:$scopeId:80"
        val key100 = "$monthKey:$scopeId:100"
        val ratio = spent / limit

        return when {
            ratio >= 1.0 && key100 !in alreadyAlertedKeys -> BudgetAlert(
                keysToRecord = setOf(key80, key100),
                label = label,
                level = BudgetAlertLevel.EXCEEDED_100,
                spent = spent,
                limit = limit,
            )
            ratio >= 0.8 && key80 !in alreadyAlertedKeys -> BudgetAlert(
                keysToRecord = setOf(key80),
                label = label,
                level = BudgetAlertLevel.WARNING_80,
                spent = spent,
                limit = limit,
            )
            else -> null
        }
    }
}
