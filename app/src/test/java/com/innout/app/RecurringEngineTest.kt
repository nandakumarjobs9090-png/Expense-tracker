package com.innout.app

import com.innout.app.data.RecurrenceFrequency
import com.innout.app.data.RecurringEngine
import com.innout.app.data.RecurringTransaction
import com.innout.app.data.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class RecurringEngineTest {

    private fun rule(
        id: String = "r1",
        freq: RecurrenceFrequency = RecurrenceFrequency.MONTHLY,
        nextDue: LocalDate = LocalDate.of(2026, 3, 1),
        enabled: Boolean = true,
    ) = RecurringTransaction(
        id = id,
        title = "Rent",
        amount = 1000.0,
        categoryId = "builtin-rent",
        type = TransactionType.EXPENSE,
        notes = "Auto",
        frequency = freq,
        nextDueDate = nextDue,
        notifyWhenAdded = true,
        enabled = enabled,
    )

    @Test
    fun generatesMultipleMissedOccurrencesAndAdvancesNextDueDate() {
        val result = RecurringEngine.generateDue(
            rules = listOf(rule(freq = RecurrenceFrequency.MONTHLY, nextDue = LocalDate.of(2026, 1, 15))),
            today = LocalDate.of(2026, 3, 20),
            zoneId = ZoneId.of("UTC"),
        )
        assertEquals(3, result.created.size)
        assertEquals(LocalDate.of(2026, 4, 15), result.updatedRules.single().nextDueDate)
    }

    @Test
    fun disabledOrFutureRulesGenerateNothing() {
        val result = RecurringEngine.generateDue(
            rules = listOf(
                rule(id = "disabled", nextDue = LocalDate.of(2026, 3, 1), enabled = false),
                rule(id = "future", nextDue = LocalDate.of(2026, 4, 1), enabled = true),
            ),
            today = LocalDate.of(2026, 3, 15),
            zoneId = ZoneId.of("UTC"),
        )
        assertTrue(result.created.isEmpty())
        assertTrue(result.updatedRules.isEmpty())
    }
}
