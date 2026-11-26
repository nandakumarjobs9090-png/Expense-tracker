package com.inpenso.app.data

import android.content.Context
import android.content.SharedPreferences
import com.inpenso.app.shake.ShakeSensitivity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Small key/value settings (theme, currency, default category, quick-add preferences) plus the category
 * catalog. Backed by SharedPreferences; exposed as StateFlows so Compose recomposes on change.
 * The home-screen widget and shake service read the same preferences file.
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

    private val _lastUsedCategoryId = MutableStateFlow(prefs.getString(KEY_LAST_USED_CATEGORY, null))
    val lastUsedCategoryId: StateFlow<String?> = _lastUsedCategoryId.asStateFlow()

    private val _shakeEnabled = MutableStateFlow(prefs.getBoolean(KEY_SHAKE_ENABLED, false))
    val shakeEnabled: StateFlow<Boolean> = _shakeEnabled.asStateFlow()

    private val _shakeSensitivity = MutableStateFlow(
        ShakeSensitivity.fromKey(prefs.getString(KEY_SHAKE_SENSITIVITY, null))
    )
    val shakeSensitivity: StateFlow<ShakeSensitivity> = _shakeSensitivity.asStateFlow()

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

    fun setLastUsedCategoryId(id: String) {
        _lastUsedCategoryId.value = id
        prefs.edit().putString(KEY_LAST_USED_CATEGORY, id).apply()
    }

    fun setShakeEnabled(enabled: Boolean) {
        _shakeEnabled.value = enabled
        prefs.edit().putBoolean(KEY_SHAKE_ENABLED, enabled).apply()
    }

    fun setShakeSensitivity(sensitivity: ShakeSensitivity) {
        _shakeSensitivity.value = sensitivity
        prefs.edit().putString(KEY_SHAKE_SENSITIVITY, sensitivity.key).apply()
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
        _lastUsedCategoryId.value = null
        _shakeEnabled.value = false
        _shakeSensitivity.value = ShakeSensitivity.MEDIUM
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
        private const val KEY_LAST_USED_CATEGORY = "lastUsedCategoryID"
        private const val KEY_SHAKE_ENABLED = "shakeEnabled"
        private const val KEY_SHAKE_SENSITIVITY = "shakeSensitivity"
        private const val KEY_CATALOG = "categoryCatalogState"

        /** Reads the currency without constructing a full store — used by the widget. */
        fun readCurrency(context: Context): String =
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_CURRENCY, null) ?: "USD"

        fun readShakeEnabled(context: Context): Boolean =
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getBoolean(KEY_SHAKE_ENABLED, false)
    }
}
