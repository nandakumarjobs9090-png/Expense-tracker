package com.innout.app.data

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.put
import java.time.Instant
import java.util.UUID

/**
 * Reads and writes JSON backups as an array of
 * `{ id, title, price, date, category, type, categoryID, notes }`.
 *
 * Numeric dates use seconds since 2001-01-01 UTC; ISO-8601 strings are also accepted on import.
 */
object Backup {
    /** Seconds between the Unix epoch (1970) and the 2001-01-01 numeric backup epoch. */
    private const val REFERENCE_EPOCH_OFFSET_SECONDS = 978_307_200.0

    private val json = Json { prettyPrint = true }

    fun encode(transactions: List<Transaction>): String {
        val array = buildJsonArray {
            for (t in transactions.sortedBy { it.dateMillis }) {
                add(buildJsonObject {
                    put("id", t.id.uppercase())
                    put("title", t.title)
                    put("price", t.amount)
                    put("date", t.dateMillis / 1000.0 - REFERENCE_EPOCH_OFFSET_SECONDS)
                    // Keep standard `category` key populated for compatibility; `categoryID` stores the exact id.
                    put("category", legacyCategoryKey(t.categoryId))
                    put("type", t.type.key)
                    put("categoryID", t.categoryId)
                    if (t.notes != null) put("notes", t.notes)
                    if (t.paymentMethod != PaymentMethod.UNSPECIFIED) put("paymentMethod", t.paymentMethod.key)
                    if (t.cardLast4 != null) put("cardLast4", t.cardLast4)
                })
            }
        }
        return json.encodeToString(JsonArray.serializer(), array)
    }

    /** @throws IllegalArgumentException if the text is not a valid transactions array. */
    fun decode(text: String): List<Transaction> {
        val root = try {
            Json.parseToJsonElement(text)
        } catch (e: Exception) {
            throw IllegalArgumentException("This file isn't valid JSON.", e)
        }
        val array = root as? JsonArray ?: throw IllegalArgumentException("Expected a list of transactions.")
        return array.map { parseTransaction(it) }
    }

    private fun legacyCategoryKey(categoryId: String): String =
        BuiltInCategory.fromCategoryId(categoryId)?.key ?: BuiltInCategory.OTHERS.key

    private fun parseTransaction(element: JsonElement): Transaction {
        val obj = element as? JsonObject ?: throw IllegalArgumentException("Unexpected entry in file.")
        fun string(key: String): String? = (obj[key] as? JsonPrimitive)?.takeIf { it !is JsonNull }?.contentOrNull

        val title = string("title") ?: throw IllegalArgumentException("A transaction is missing its title.")
        val price = (obj["price"] as? JsonPrimitive)?.doubleOrNull
            ?: throw IllegalArgumentException("\"$title\" is missing its price.")
        val date = parseDate(obj["date"] as? JsonPrimitive)
            ?: throw IllegalArgumentException("\"$title\" has an unreadable date.")

        val legacyCategory = BuiltInCategory.fromKey(string("category")) ?: BuiltInCategory.OTHERS
        val categoryId = string("categoryID")?.takeIf { it.isNotEmpty() } ?: legacyCategory.categoryId

        val id = string("id")?.let { raw -> runCatching { UUID.fromString(raw).toString() }.getOrNull() }
            ?: UUID.randomUUID().toString()

        return Transaction(
            id = id,
            title = title,
            amount = price,
            dateMillis = date,
            categoryId = categoryId,
            type = TransactionType.fromKey(string("type")),
            notes = string("notes")?.takeIf { it.isNotEmpty() },
            paymentMethod = PaymentMethod.fromKey(string("paymentMethod")),
            cardLast4 = string("cardLast4")?.takeIf { it.isNotEmpty() },
        )
    }

    private fun parseDate(primitive: JsonPrimitive?): Long? {
        primitive ?: return null
        primitive.doubleOrNull?.let { seconds ->
            return ((seconds + REFERENCE_EPOCH_OFFSET_SECONDS) * 1000).toLong()
        }
        val text = primitive.contentOrNull ?: return null
        return runCatching { Instant.parse(text).toEpochMilli() }.getOrNull()
    }
}
