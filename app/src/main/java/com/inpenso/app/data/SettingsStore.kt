package com.inpenso.app.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Small key/value settings (theme, currency, default category) plus the category catalog.
 * Backed by SharedPreferences; exposed as StateFlows so Compose recomposes on change.
 * The home-screen widget reads the same preferences file.
 */
class SettingsStore(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val json = Json { ignoreUnknownKeys = true }

    private val _currency = MutableStateFlow(prefs.getString(KEY_CURRENCY, null) ?: "USD")
    val currency: StateFlow<String> = _currency.asStateFlow()

    private val _theme = MutableStateFlow(AppTheme.fromKey(prefs.getString(KEY_THEME, null)))
    val theme: StateFlow<AppTheme> = _theme.asStateFlow()

    private val _defaultCategoryId = MutableStateFlow(
        prefs.getString(KEY_DEFAULT_CATEGORY, null) ?: BuiltInCategory.FOOD.categoryId
    )
    val defaultCategoryId: StateFlow<String> = _defaultCategoryId.asStateFlow()

    private val _catalog = MutableStateFlow(loadCatalog())
    val catalog: StateFlow<CategoryCatalog> = _catalog.asStateFlow()

    fun setCurrency(code: String) {
        _currency.value = code
        prefs.edit().putString(KEY_CURRENCY, code).apply()
    }

    fun setTheme(theme: AppTheme) {
        _theme.value = theme
        prefs.edit().putString(KEY_THEME, theme.key).apply()
    }

    fun setDefaultCategoryId(id: String) {
        _defaultCategoryId.value = id
        prefs.edit().putString(KEY_DEFAULT_CATEGORY, id).apply()
    }

    fun updateCatalog(state: CategoryCatalogState) {
        val catalog = CategoryCatalog(state)
        _catalog.value = catalog
        prefs.edit().putString(KEY_CATALOG, json.encodeToString(catalog.state)).apply()
        // Keep the default category valid if the user just hid it.
        val preferred = catalog.preferredCategoryId(_defaultCategoryId.value)
        if (preferred != _defaultCategoryId.value) setDefaultCategoryId(preferred)
    }

    fun resetCatalogAndSettings() {
        prefs.edit().clear().apply()
        _currency.value = "USD"
        _theme.value = AppTheme.SYSTEM
        _defaultCategoryId.value = BuiltInCategory.FOOD.categoryId
        _catalog.value = CategoryCatalog(CategoryCatalog.initialState())
    }

    private fun loadCatalog(): CategoryCatalog {
        val saved = prefs.getString(KEY_CATALOG, null)
        val state = saved?.let {
            runCatching { json.decodeFromString<CategoryCatalogState>(it) }.getOrNull()
        } ?: CategoryCatalog.initialState()
        return CategoryCatalog(state)
    }

    companion object {
        const val PREFS_NAME = "inpenso_prefs"
        private const val KEY_CURRENCY = "selectedCurrency"
        private const val KEY_THEME = "selectedTheme"
        private const val KEY_DEFAULT_CATEGORY = "defaultCategoryID"
        private const val KEY_CATALOG = "categoryCatalogState"

        /** Reads the currency without constructing a full store — used by the widget. */
        fun readCurrency(context: Context): String =
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_CURRENCY, null) ?: "USD"
    }
}
