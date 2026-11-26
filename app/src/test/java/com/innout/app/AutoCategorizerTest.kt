package com.innout.app

import com.innout.app.data.BuiltInCategory
import com.innout.app.data.CategoryCatalog
import com.innout.app.smart.AutoCategorizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AutoCategorizerTest {

    private val catalog = CategoryCatalog(CategoryCatalog.initialState())

    @Test
    fun builtInRuleMapsSwiggyToEatingOut() {
        assertEquals(
            BuiltInCategory.EATING_OUT.categoryId,
            AutoCategorizer.suggestCategoryId("Paid Rs.240 to Swiggy via UPI", emptyMap(), catalog),
        )
    }

    @Test
    fun learnedRuleOverridesBuiltInDefaults() {
        val learned = AutoCategorizer.learn(
            merchantOrTitle = "Swiggy Instamart",
            categoryId = BuiltInCategory.FOOD.categoryId,
            catalog = catalog,
            existingRules = emptyMap(),
        )
        assertEquals(
            BuiltInCategory.FOOD.categoryId,
            AutoCategorizer.suggestCategoryId("Order from Swiggy Instamart", learned, catalog),
        )
    }

    @Test
    fun categoryDisplayNameIsNotLearnedAsMerchantRule() {
        val learned = AutoCategorizer.learn(
            merchantOrTitle = "Food",
            categoryId = BuiltInCategory.FOOD.categoryId,
            catalog = catalog,
            existingRules = emptyMap(),
        )
        assertNull(learned["food"])
    }
}
