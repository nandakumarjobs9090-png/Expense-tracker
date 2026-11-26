package com.inpenso.app.data

import java.util.UUID

/**
 * Immutable port of the iOS `CategoryStore`. Wraps a [CategoryCatalogState] and answers lookups; every
 * mutation returns a new state that the caller persists.
 *
 * Categories are never truly deleted — "deleting" hides them — so old transactions keep resolving their
 * category. This mirrors the iOS behaviour.
 */
class CategoryCatalog(rawState: CategoryCatalogState) {

    val state: CategoryCatalogState = normalized(rawState)

    private val knownCategories: List<FinanceCategory> =
        builtInWithOverrides(state) + state.customCategories

    private val byId: Map<String, FinanceCategory> = knownCategories.associateBy { it.id }

    val visibleCategories: List<FinanceCategory> get() = ordered(includeHidden = false)

    val hiddenCategories: List<FinanceCategory>
        get() = ordered(includeHidden = true).filter { it.id in state.hiddenCategoryIds }

    fun category(id: String): FinanceCategory = byId[id] ?: FinanceCategory.fallback

    fun category(transaction: Transaction): FinanceCategory = category(transaction.categoryId)

    fun categoriesForPicker(including: String? = null): List<FinanceCategory> {
        val categories = visibleCategories.toMutableList()
        if (!including.isNullOrEmpty() && categories.none { it.id == including }) {
            byId[including]?.let { categories.add(it) }
        }
        return categories
    }

    /** Visible categories plus any hidden ones that are still referenced by transactions. */
    fun categoriesForFilter(usedCategoryIds: Set<String>): List<FinanceCategory> {
        val visible = visibleCategories
        val visibleIds = visible.map { it.id }.toSet()
        val extra = orderedIds(usedCategoryIds - visibleIds).mapNotNull { byId[it] }
        return visible + extra
    }

    fun orderedIds(ids: Set<String>): List<String> {
        val ordered = state.orderedCategoryIds.filter { it in ids }
        val unordered = (ids - ordered.toSet())
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { category(it).displayName })
        return ordered + unordered
    }

    fun preferredCategoryId(id: String?): String {
        if (id != null && id !in state.hiddenCategoryIds && byId.containsKey(id)) return id
        return visibleCategories.firstOrNull()?.id ?: FinanceCategory.fallback.id
    }

    fun isHidden(id: String): Boolean = id in state.hiddenCategoryIds

    fun hasBuiltInOverride(id: String): Boolean = state.builtInOverrides.containsKey(id)

    // ---- mutations (return the next state) ----

    fun adding(name: String, iconKey: String, colorHex: String): CategoryCatalogState {
        val category = FinanceCategory(
            id = "custom-${UUID.randomUUID()}",
            name = name.trim(),
            iconKey = iconKey,
            colorHex = colorHex,
            isCustom = true,
        )
        return state.copy(
            customCategories = state.customCategories + category,
            orderedCategoryIds = state.orderedCategoryIds + category.id,
        )
    }

    fun updating(category: FinanceCategory): CategoryCatalogState {
        return if (category.isCustom) {
            val index = state.customCategories.indexOfFirst { it.id == category.id }
            if (index < 0) return state
            val list = state.customCategories.toMutableList()
            list[index] = category.copy(isCustom = true)
            state.copy(customCategories = list)
        } else if (category.id in BUILT_IN_IDS) {
            state.copy(builtInOverrides = state.builtInOverrides + (category.id to category.copy(isCustom = false)))
        } else {
            state
        }
    }

    /** Hides a category. The last visible category can never be hidden. */
    fun hiding(category: FinanceCategory): CategoryCatalogState {
        if (!byId.containsKey(category.id) ||
            category.id in state.hiddenCategoryIds ||
            visibleCategories.size <= 1
        ) return state
        return state.copy(hiddenCategoryIds = state.hiddenCategoryIds + category.id)
    }

    fun restoring(category: FinanceCategory): CategoryCatalogState {
        if (!byId.containsKey(category.id)) return state
        val order = if (category.id in state.orderedCategoryIds) {
            state.orderedCategoryIds
        } else {
            state.orderedCategoryIds + category.id
        }
        return state.copy(
            hiddenCategoryIds = state.hiddenCategoryIds - category.id,
            orderedCategoryIds = order,
        )
    }

    /** Moves a category up (delta = -1) or down (delta = +1) among the visible categories. */
    fun moving(id: String, delta: Int): CategoryCatalogState {
        val visibleIds = visibleCategories.map { it.id }
        val from = visibleIds.indexOf(id)
        val to = from + delta
        if (from < 0 || to !in visibleIds.indices) return state

        val order = state.orderedCategoryIds.toMutableList()
        order.remove(id)
        val anchorIndex = order.indexOf(visibleIds[to])
        // After removing `id`, inserting at the anchor's index puts it before the anchor (moving up);
        // moving down needs to land after it.
        order.add(if (delta > 0) anchorIndex + 1 else anchorIndex, id)
        return state.copy(orderedCategoryIds = order)
    }

    fun resettingOverride(id: String): CategoryCatalogState {
        if (id !in BUILT_IN_IDS) return state
        return state.copy(builtInOverrides = state.builtInOverrides - id)
    }

    // ---- helpers ----

    private fun ordered(includeHidden: Boolean): List<FinanceCategory> =
        state.orderedCategoryIds.mapNotNull { id ->
            if (!includeHidden && id in state.hiddenCategoryIds) null else byId[id]
        }

    companion object {
        private val BUILT_IN_IDS: Set<String> = FinanceCategory.builtIn.map { it.id }.toSet()

        fun initialState(): CategoryCatalogState = CategoryCatalogState(
            orderedCategoryIds = FinanceCategory.builtIn.map { it.id },
        )

        private fun builtInWithOverrides(state: CategoryCatalogState): List<FinanceCategory> =
            FinanceCategory.builtIn.map { state.builtInOverrides[it.id] ?: it }

        /** Drops unknown/duplicate ids and appends any category missing from the ordering. */
        fun normalized(state: CategoryCatalogState): CategoryCatalogState {
            val seenCustom = mutableSetOf<String>()
            val custom = state.customCategories.mapNotNull { category ->
                if (category.id in BUILT_IN_IDS || !seenCustom.add(category.id)) null
                else category.copy(isCustom = true)
            }

            val overrides = state.builtInOverrides
                .filterKeys { it in BUILT_IN_IDS }
                .mapValues { (id, category) -> category.copy(id = id, isCustom = false) }

            val knownIds = FinanceCategory.builtIn.map { it.id } + custom.map { it.id }
            val knownSet = knownIds.toSet()

            val seenOrdered = mutableSetOf<String>()
            val order = mutableListOf<String>()
            for (id in state.orderedCategoryIds) {
                if (id in knownSet && seenOrdered.add(id)) order.add(id)
            }
            for (id in knownIds) {
                if (seenOrdered.add(id)) order.add(id)
            }

            return CategoryCatalogState(
                orderedCategoryIds = order,
                customCategories = custom,
                builtInOverrides = overrides,
                hiddenCategoryIds = state.hiddenCategoryIds.intersect(knownSet),
            )
        }
    }
}
