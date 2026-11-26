package com.innout.app

import com.innout.app.data.BudgetAlertEvaluator
import com.innout.app.data.BudgetAlertLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BudgetAlertEvaluatorTest {

    @Test
    fun triggers80And100AlertsOncePerScopeAndMonth() {
        val initial = BudgetAlertEvaluator.evaluate(
            monthKey = "03-2026",
            overallSpent = 850.0,
            overallLimit = 1000.0,
            categorySpent = mapOf("builtin-food" to 220.0),
            categoryLimits = mapOf("builtin-food" to 200.0),
            categoryName = { "Food" },
            alreadyAlertedKeys = emptySet(),
        )
        assertEquals(2, initial.size)
        assertEquals(BudgetAlertLevel.WARNING_80, initial[0].level)
        assertEquals(BudgetAlertLevel.EXCEEDED_100, initial[1].level)

        val recorded = initial.flatMap { it.keysToRecord }.toSet()
        // Re-evaluating at same spending produces no duplicates.
        val repeated = BudgetAlertEvaluator.evaluate(
            monthKey = "03-2026",
            overallSpent = 850.0,
            overallLimit = 1000.0,
            categorySpent = mapOf("builtin-food" to 220.0),
            categoryLimits = mapOf("builtin-food" to 200.0),
            categoryName = { "Food" },
            alreadyAlertedKeys = recorded,
        )
        assertTrue(repeated.isEmpty())

        // Crossing 100% on overall still fires EXCEEDED_100.
        val escalated = BudgetAlertEvaluator.evaluate(
            monthKey = "03-2026",
            overallSpent = 1020.0,
            overallLimit = 1000.0,
            categorySpent = mapOf("builtin-food" to 220.0),
            categoryLimits = mapOf("builtin-food" to 200.0),
            categoryName = { "Food" },
            alreadyAlertedKeys = recorded,
        )
        assertEquals(1, escalated.size)
        assertEquals(BudgetAlertLevel.EXCEEDED_100, escalated.single().level)
    }
}
