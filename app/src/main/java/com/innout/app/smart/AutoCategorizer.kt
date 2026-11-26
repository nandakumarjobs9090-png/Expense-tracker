package com.innout.app.smart

import com.innout.app.data.BuiltInCategory
import com.innout.app.data.CategoryCatalog

/**
 * Pure-Kotlin merchant/keyword categoriser. Combines user-learned merchant rules with sensible
 * built-in defaults (e.g. "Swiggy" -> Eating Out).
 */
object AutoCategorizer {

    private val noiseWords = setOf(
        "upi", "imps", "neft", "rtgs", "pos", "txn", "payment", "paid", "to", "from", "at", "on",
        "by", "via", "for", "of", "the", "a", "an", "rs", "inr", "usd", "eur", "gbp", "spent",
        "received", "credited", "debited", "sent", "transfer", "ref", "id",
    )

    private val builtInKeywords: List<Pair<String, BuiltInCategory>> = listOf(
        // Eating Out
        "swiggy" to BuiltInCategory.EATING_OUT,
        "zomato" to BuiltInCategory.EATING_OUT,
        "uber eats" to BuiltInCategory.EATING_OUT,
        "ubereats" to BuiltInCategory.EATING_OUT,
        "dominos" to BuiltInCategory.EATING_OUT,
        "starbucks" to BuiltInCategory.EATING_OUT,
        "mcdonald" to BuiltInCategory.EATING_OUT,
        "kfc" to BuiltInCategory.EATING_OUT,
        "restaurant" to BuiltInCategory.EATING_OUT,
        "cafe" to BuiltInCategory.EATING_OUT,
        "coffee" to BuiltInCategory.EATING_OUT,
        "pizza" to BuiltInCategory.EATING_OUT,
        "biryani" to BuiltInCategory.EATING_OUT,
        "dining" to BuiltInCategory.EATING_OUT,
        // Food / Groceries
        "bigbasket" to BuiltInCategory.FOOD,
        "blinkit" to BuiltInCategory.FOOD,
        "zepto" to BuiltInCategory.FOOD,
        "instamart" to BuiltInCategory.FOOD,
        "dmart" to BuiltInCategory.FOOD,
        "supermarket" to BuiltInCategory.FOOD,
        "grocery" to BuiltInCategory.FOOD,
        "groceries" to BuiltInCategory.FOOD,
        "bakery" to BuiltInCategory.FOOD,
        "walmart" to BuiltInCategory.FOOD,
        "costco" to BuiltInCategory.FOOD,
        "aldi" to BuiltInCategory.FOOD,
        // Transportation
        "uber" to BuiltInCategory.TRANSPORTATION,
        "ola" to BuiltInCategory.TRANSPORTATION,
        "rapido" to BuiltInCategory.TRANSPORTATION,
        "lyft" to BuiltInCategory.TRANSPORTATION,
        "metro" to BuiltInCategory.TRANSPORTATION,
        "irctc" to BuiltInCategory.TRANSPORTATION,
        "petrol" to BuiltInCategory.TRANSPORTATION,
        "diesel" to BuiltInCategory.TRANSPORTATION,
        "fuel" to BuiltInCategory.TRANSPORTATION,
        "shell" to BuiltInCategory.TRANSPORTATION,
        "parking" to BuiltInCategory.TRANSPORTATION,
        "toll" to BuiltInCategory.TRANSPORTATION,
        "fastag" to BuiltInCategory.TRANSPORTATION,
        // Shopping
        "amazon" to BuiltInCategory.SHOPPING,
        "flipkart" to BuiltInCategory.SHOPPING,
        "myntra" to BuiltInCategory.SHOPPING,
        "ajio" to BuiltInCategory.SHOPPING,
        "ikea" to BuiltInCategory.SHOPPING,
        "zara" to BuiltInCategory.SHOPPING,
        "nike" to BuiltInCategory.SHOPPING,
        // Subscriptions
        "netflix" to BuiltInCategory.SUBSCRIPTIONS,
        "spotify" to BuiltInCategory.SUBSCRIPTIONS,
        "youtube" to BuiltInCategory.SUBSCRIPTIONS,
        "hotstar" to BuiltInCategory.SUBSCRIPTIONS,
        "prime video" to BuiltInCategory.SUBSCRIPTIONS,
        "icloud" to BuiltInCategory.SUBSCRIPTIONS,
        "chatgpt" to BuiltInCategory.SUBSCRIPTIONS,
        "openai" to BuiltInCategory.SUBSCRIPTIONS,
        // Utilities
        "electricity" to BuiltInCategory.UTILITIES,
        "bescom" to BuiltInCategory.UTILITIES,
        "broadband" to BuiltInCategory.UTILITIES,
        "airtel" to BuiltInCategory.UTILITIES,
        "jio" to BuiltInCategory.UTILITIES,
        "vodafone" to BuiltInCategory.UTILITIES,
        "recharge" to BuiltInCategory.UTILITIES,
        "water bill" to BuiltInCategory.UTILITIES,
        "gas bill" to BuiltInCategory.UTILITIES,
        "wifi" to BuiltInCategory.UTILITIES,
        // Healthcare
        "apollo" to BuiltInCategory.HEALTHCARE,
        "medplus" to BuiltInCategory.HEALTHCARE,
        "pharmeasy" to BuiltInCategory.HEALTHCARE,
        "1mg" to BuiltInCategory.HEALTHCARE,
        "pharmacy" to BuiltInCategory.HEALTHCARE,
        "hospital" to BuiltInCategory.HEALTHCARE,
        "clinic" to BuiltInCategory.HEALTHCARE,
        "doctor" to BuiltInCategory.HEALTHCARE,
        // Entertainment
        "bookmyshow" to BuiltInCategory.ENTERTAINMENT,
        "pvr" to BuiltInCategory.ENTERTAINMENT,
        "inox" to BuiltInCategory.ENTERTAINMENT,
        "cinema" to BuiltInCategory.ENTERTAINMENT,
        "movie" to BuiltInCategory.ENTERTAINMENT,
        // Education
        "udemy" to BuiltInCategory.EDUCATION,
        "coursera" to BuiltInCategory.EDUCATION,
        "tuition" to BuiltInCategory.EDUCATION,
        // Rent
        "rent" to BuiltInCategory.RENT,
        "landlord" to BuiltInCategory.RENT,
        "maintenance" to BuiltInCategory.RENT,
    )

    fun extractMerchantKey(raw: String): String? {
        val tokens = raw.lowercase()
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .split(Regex("\\s+"))
            .filter { token ->
                token.length >= 2 &&
                    token !in noiseWords &&
                    !token.all { it.isDigit() }
            }
        if (tokens.isEmpty()) return null
        return tokens.take(2).joinToString(" ")
    }

    fun learn(
        merchantOrTitle: String,
        categoryId: String,
        catalog: CategoryCatalog,
        existingRules: Map<String, String>,
    ): Map<String, String> {
        val key = extractMerchantKey(merchantOrTitle) ?: return existingRules
        val categoryName = catalog.category(categoryId).displayName.lowercase()
        // Don't trivially learn a category's own display name as a merchant rule.
        if (key == categoryName) return existingRules
        return existingRules + (key to categoryId)
    }

    fun suggestCategoryId(
        text: String,
        learnedRules: Map<String, String>,
        catalog: CategoryCatalog,
    ): String? {
        val normalized = text.lowercase()
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (normalized.isEmpty()) return null

        // 1. Check user-learned rules first (longest keyword match wins).
        val learnedMatch = learnedRules.entries
            .sortedByDescending { it.key.length }
            .firstOrNull { (keyword, catId) ->
                keyword.isNotBlank() &&
                    !catalog.isHidden(catId) &&
                    containsKeyword(normalized, keyword.lowercase())
            }
        if (learnedMatch != null) return learnedMatch.value

        // 2. Match visible category display names explicitly mentioned (e.g. voice "250 food").
        val categoryNameMatch = catalog.visibleCategories
            .sortedByDescending { it.displayName.length }
            .firstOrNull { cat -> containsKeyword(normalized, cat.displayName.lowercase()) }
        if (categoryNameMatch != null) return categoryNameMatch.id

        // 3. Fall back to built-in merchant keyword table.
        val builtInMatch = builtInKeywords.firstOrNull { (keyword, _) ->
            containsKeyword(normalized, keyword)
        }?.second
        if (builtInMatch != null && !catalog.isHidden(builtInMatch.categoryId)) {
            return builtInMatch.categoryId
        }
        return null
    }

    private fun containsKeyword(haystack: String, keyword: String): Boolean =
        haystack == keyword ||
            haystack.startsWith("$keyword ") ||
            haystack.endsWith(" $keyword") ||
            haystack.contains(" $keyword ")
}
