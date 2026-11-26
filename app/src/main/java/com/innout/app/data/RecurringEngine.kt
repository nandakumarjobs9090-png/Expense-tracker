package com.innout.app.data

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.UUID

data class RecurringOccurrence(
    val transaction: Transaction,
    val rule: RecurringTransaction,
)

data class RecurringGenerationResult(
    val created: List<RecurringOccurrence>,
    val updatedRules: List<RecurringTransaction>,
)

/** Pure-Kotlin scheduler that materializes due recurring transactions up to [today]. */
object RecurringEngine {

    private const val MAX_CATCHUP_OCCURRENCES = 60

    fun generateDue(
        rules: List<RecurringTransaction>,
        today: LocalDate,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): RecurringGenerationResult {
        val created = mutableListOf<RecurringOccurrence>()
        val updated = mutableListOf<RecurringTransaction>()

        for (rule in rules) {
            if (!rule.enabled || rule.amount <= 0.0) continue
            var due = rule.nextDueDate
            if (due.isAfter(today)) continue

            var count = 0
            while (!due.isAfter(today) && count < MAX_CATCHUP_OCCURRENCES) {
                val millis = due.atTime(LocalTime.of(9, 0))
                    .atZone(zoneId)
                    .toInstant()
                    .toEpochMilli()
                val tx = Transaction(
                    id = UUID.randomUUID().toString(),
                    title = rule.title,
                    amount = rule.amount,
                    dateMillis = millis,
                    categoryId = rule.categoryId,
                    type = rule.type,
                    notes = rule.notes,
                )
                created.add(RecurringOccurrence(tx, rule))
                due = rule.frequency.nextDate(due)
                count++
            }
            updated.add(rule.copy(nextDueDate = due))
        }

        return RecurringGenerationResult(created, updated)
    }
}
