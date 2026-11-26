package com.inpenso.app

import com.inpenso.app.data.CategoryCatalog
import com.inpenso.app.data.CategoryCatalogState
import com.inpenso.app.data.FinanceCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CategoryCatalogTest {

    private fun catalog() = CategoryCatalog(CategoryCatalog.initialState())

    @Test
    fun startsWithElevenVisibleBuiltIns() {
        val c = catalog()
        assertEquals(11, c.visibleCategories.size)
        assertEquals("builtin-food", c.visibleCategories.first().id)
        assertEquals("builtin-others", c.visibleCategories.last().id)
    }

    @Test
    fun unknownIdFallsBackToOthers() {
        assertEquals("builtin-others", catalog().category("custom-missing").id)
    }

    @Test
    fun addingAppendsCustomCategory() {
        val c = CategoryCatalog(catalog().adding("  Pets ", "paw", "#123456"))
        val pets = c.visibleCategories.last()
        assertEquals("Pets", pets.name)
        assertTrue(pets.isCustom)
        assertEquals(12, c.visibleCategories.size)
    }

    @Test
    fun hidingAndRestoring() {
        var c = catalog()
        val food = c.category("builtin-food")
        c = CategoryCatalog(c.hiding(food))
        assertEquals(10, c.visibleCategories.size)
        assertTrue(c.isHidden("builtin-food"))
        // A hidden category still resolves, so old transactions keep their label.
        assertEquals("Food", c.category("builtin-food").name)

        c = CategoryCatalog(c.restoring(food))
        assertEquals(11, c.visibleCategories.size)
        assertFalse(c.isHidden("builtin-food"))
    }

    @Test
    fun lastVisibleCategoryCannotBeHidden() {
        var c = catalog()
        for (category in c.visibleCategories.dropLast(1)) {
            c = CategoryCatalog(c.hiding(category))
        }
        assertEquals(1, c.visibleCategories.size)
        val only = c.visibleCategories.single()
        c = CategoryCatalog(c.hiding(only))
        assertEquals(1, c.visibleCategories.size)
    }

    @Test
    fun movingReordersVisibleCategories() {
        var c = catalog()
        c = CategoryCatalog(c.moving("builtin-food", +1))
        assertEquals(listOf("builtin-eatingOut", "builtin-food"), c.visibleCategories.take(2).map { it.id })
        c = CategoryCatalog(c.moving("builtin-food", -1))
        assertEquals(listOf("builtin-food", "builtin-eatingOut"), c.visibleCategories.take(2).map { it.id })
        // Moving past either end is a no-op.
        c = CategoryCatalog(c.moving("builtin-food", -1))
        assertEquals("builtin-food", c.visibleCategories.first().id)
    }

    @Test
    fun overridesRenameBuiltInsAndCanBeReset() {
        var c = catalog()
        c = CategoryCatalog(c.updating(c.category("builtin-food").copy(name = "Groceries")))
        assertEquals("Groceries", c.category("builtin-food").name)
        assertTrue(c.hasBuiltInOverride("builtin-food"))
        c = CategoryCatalog(c.resettingOverride("builtin-food"))
        assertEquals("Food", c.category("builtin-food").name)
    }

    @Test
    fun normalizationDropsUnknownAndAppendsMissing() {
        val messy = CategoryCatalogState(
            orderedCategoryIds = listOf("ghost", "builtin-rent", "builtin-rent"),
            hiddenCategoryIds = setOf("ghost", "builtin-food"),
        )
        val c = CategoryCatalog(messy)
        assertEquals("builtin-rent", c.state.orderedCategoryIds.first())
        assertEquals(FinanceCategory.builtIn.size, c.state.orderedCategoryIds.size)
        assertEquals(setOf("builtin-food"), c.state.hiddenCategoryIds)
    }

    @Test
    fun preferredCategoryFallsBackWhenHidden() {
        var c = catalog()
        c = CategoryCatalog(c.hiding(c.category("builtin-food")))
        assertEquals("builtin-eatingOut", c.preferredCategoryId("builtin-food"))
        assertEquals("builtin-rent", c.preferredCategoryId("builtin-rent"))
    }
}
