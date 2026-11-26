package com.innout.app.data

import android.content.Context
import android.content.SharedPreferences
import com.innout.app.shake.ShakeSensitivity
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

    private val _biometricLockEnabled = MutableStateFlow(prefs.getBoolean(KEY_BIOMETRIC_LOCK, false))
    val biometricLockEnabled: StateFlow<Boolean> = _biometricLockEnabled.asStateFlow()

    private val _autoBackupTreeUri = MutableStateFlow(prefs.getString(KEY_AUTO_BACKUP_URI, null))
    val autoBackupTreeUri: StateFlow<String?> = _autoBackupTreeUri.asStateFlow()

    private val _autoBackupSchedule = MutableStateFlow(
        AutoBackupSchedule.fromKey(prefs.getString(KEY_AUTO_BACKUP_SCHEDULE, null))
    )
    val autoBackupSchedule: StateFlow<AutoBackupSchedule> = _autoBackupSchedule.asStateFlow()

    private val _lastAutoBackupMillis = MutableStateFlow(prefs.getLong(KEY_LAST_AUTO_BACKUP_MILLIS, 0L))
    val lastAutoBackupMillis: StateFlow<Long> = _lastAutoBackupMillis.asStateFlow()

    private val _lastAutoBackupStatus = MutableStateFlow(prefs.getString(KEY_LAST_AUTO_BACKUP_STATUS, null))
    val lastAutoBackupStatus: StateFlow<String?> = _lastAutoBackupStatus.asStateFlow()

    private val _dismissedUpdateId = MutableStateFlow(prefs.getString(KEY_DISMISSED_UPDATE_ID, null))
    val dismissedUpdateId: StateFlow<String?> = _dismissedUpdateId.asStateFlow()

    private val _lastUpdateCheckMillis = MutableStateFlow(prefs.getLong(KEY_LAST_UPDATE_CHECK_MILLIS, 0L))
    val lastUpdateCheckMillis: StateFlow<Long> = _lastUpdateCheckMillis.asStateFlow()

    private val _dailyReminderEnabled = MutableStateFlow(prefs.getBoolean(KEY_DAILY_REMINDER_ENABLED, false))
    val dailyReminderEnabled: StateFlow<Boolean> = _dailyReminderEnabled.asStateFlow()

    private val _dailyReminderHour = MutableStateFlow(prefs.getInt(KEY_DAILY_REMINDER_HOUR, 20))
    val dailyReminderHour: StateFlow<Int> = _dailyReminderHour.asStateFlow()

    private val _dailyReminderMinute = MutableStateFlow(prefs.getInt(KEY_DAILY_REMINDER_MINUTE, 0))
    val dailyReminderMinute: StateFlow<Int> = _dailyReminderMinute.asStateFlow()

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

    fun setBiometricLockEnabled(enabled: Boolean) {
        _biometricLockEnabled.value = enabled
        prefs.edit().putBoolean(KEY_BIOMETRIC_LOCK, enabled).apply()
    }

    fun setAutoBackupTreeUri(uri: String?) {
        _autoBackupTreeUri.value = uri
        prefs.edit().putString(KEY_AUTO_BACKUP_URI, uri).apply()
    }

    fun setAutoBackupSchedule(schedule: AutoBackupSchedule) {
        _autoBackupSchedule.value = schedule
        prefs.edit().putString(KEY_AUTO_BACKUP_SCHEDULE, schedule.key).apply()
    }

    fun recordAutoBackupResult(timestampMillis: Long, status: String) {
        _lastAutoBackupMillis.value = timestampMillis
        _lastAutoBackupStatus.value = status
        prefs.edit()
            .putLong(KEY_LAST_AUTO_BACKUP_MILLIS, timestampMillis)
            .putString(KEY_LAST_AUTO_BACKUP_STATUS, status)
            .apply()
    }

    fun setDismissedUpdateId(id: String?) {
        _dismissedUpdateId.value = id
        prefs.edit().putString(KEY_DISMISSED_UPDATE_ID, id).apply()
    }

    fun setLastUpdateCheckMillis(timestampMillis: Long) {
        _lastUpdateCheckMillis.value = timestampMillis
        prefs.edit().putLong(KEY_LAST_UPDATE_CHECK_MILLIS, timestampMillis).apply()
    }

    fun setDailyReminderEnabled(enabled: Boolean) {
        _dailyReminderEnabled.value = enabled
        prefs.edit().putBoolean(KEY_DAILY_REMINDER_ENABLED, enabled).apply()
    }

    fun setDailyReminderTime(hour: Int, minute: Int) {
        _dailyReminderHour.value = hour
        _dailyReminderMinute.value = minute
        prefs.edit()
            .putInt(KEY_DAILY_REMINDER_HOUR, hour)
            .putInt(KEY_DAILY_REMINDER_MINUTE, minute)
            .apply()
    }

    fun readAlertedBudgetKeys(): Set<String> =
        prefs.getStringSet(KEY_ALERTED_BUDGET_KEYS, emptySet())?.toSet() ?: emptySet()

    fun addAlertedBudgetKeys(newKeys: Set<String>) {
        if (newKeys.isEmpty()) return
        val merged = readAlertedBudgetKeys() + newKeys
        prefs.edit().putStringSet(KEY_ALERTED_BUDGET_KEYS, merged).apply()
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
        _biometricLockEnabled.value = false
        _autoBackupTreeUri.value = null
        _autoBackupSchedule.value = AutoBackupSchedule.OFF
        _lastAutoBackupMillis.value = 0L
        _lastAutoBackupStatus.value = null
        _dismissedUpdateId.value = null
        _lastUpdateCheckMillis.value = 0L
        _dailyReminderEnabled.value = false
        _dailyReminderHour.value = 20
        _dailyReminderMinute.value = 0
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
        const val PREFS_NAME = "innout_prefs"
        private const val KEY_CURRENCY = "selectedCurrency"
        private const val KEY_THEME = "selectedTheme"
        private const val KEY_DEFAULT_CATEGORY = "defaultCategoryID"
        private const val KEY_LAST_USED_CATEGORY = "lastUsedCategoryID"
        private const val KEY_SHAKE_ENABLED = "shakeEnabled"
        private const val KEY_SHAKE_SENSITIVITY = "shakeSensitivity"
        private const val KEY_BIOMETRIC_LOCK = "biometricLockEnabled"
        private const val KEY_AUTO_BACKUP_URI = "autoBackupTreeUri"
        private const val KEY_AUTO_BACKUP_SCHEDULE = "autoBackupSchedule"
        private const val KEY_LAST_AUTO_BACKUP_MILLIS = "lastAutoBackupMillis"
        private const val KEY_LAST_AUTO_BACKUP_STATUS = "lastAutoBackupStatus"
        private const val KEY_DISMISSED_UPDATE_ID = "dismissedUpdateId"
        private const val KEY_LAST_UPDATE_CHECK_MILLIS = "lastUpdateCheckMillis"
        private const val KEY_DAILY_REMINDER_ENABLED = "dailyReminderEnabled"
        private const val KEY_DAILY_REMINDER_HOUR = "dailyReminderHour"
        private const val KEY_DAILY_REMINDER_MINUTE = "dailyReminderMinute"
        private const val KEY_ALERTED_BUDGET_KEYS = "alertedBudgetKeys"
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
