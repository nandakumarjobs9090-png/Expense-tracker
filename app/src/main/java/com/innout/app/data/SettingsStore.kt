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

    private val _maskWidgetAmounts = MutableStateFlow(prefs.getBoolean(KEY_MASK_WIDGET_AMOUNTS, false))
    val maskWidgetAmounts: StateFlow<Boolean> = _maskWidgetAmounts.asStateFlow()

    private val _maskAppAmounts = MutableStateFlow(prefs.getBoolean(KEY_MASK_APP_AMOUNTS, false))
    val maskAppAmounts: StateFlow<Boolean> = _maskAppAmounts.asStateFlow()

    private val _cardNicknames = MutableStateFlow(loadCardNicknames())
    val cardNicknames: StateFlow<Map<String, String>> = _cardNicknames.asStateFlow()

    private val _showCardBreakdownOnHome = MutableStateFlow(prefs.getBoolean(KEY_SHOW_CARD_BREAKDOWN_HOME, true))
    val showCardBreakdownOnHome: StateFlow<Boolean> = _showCardBreakdownOnHome.asStateFlow()

    private val _promptUnknownCardFromSms = MutableStateFlow(prefs.getBoolean(KEY_PROMPT_UNKNOWN_CARD_SMS, true))
    val promptUnknownCardFromSms: StateFlow<Boolean> = _promptUnknownCardFromSms.asStateFlow()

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

    private val _learnedCategoryRules = MutableStateFlow(loadLearnedRules())
    val learnedCategoryRules: StateFlow<Map<String, String>> = _learnedCategoryRules.asStateFlow()

    private val _learnedPaymentMethodRules = MutableStateFlow(loadLearnedPaymentRules())
    val learnedPaymentMethodRules: StateFlow<Map<String, String>> = _learnedPaymentMethodRules.asStateFlow()

    private val _pendingSmsCaptures = MutableStateFlow(loadPendingSmsCaptures())
    val pendingSmsCaptures: StateFlow<List<PendingSmsCapture>> = _pendingSmsCaptures.asStateFlow()

    private val _favouriteCategoryIds = MutableStateFlow(loadFavouriteIds())
    val favouriteCategoryIds: StateFlow<List<String>> = _favouriteCategoryIds.asStateFlow()

    private val _quickAmounts = MutableStateFlow(loadQuickAmounts())
    val quickAmounts: StateFlow<List<Double>> = _quickAmounts.asStateFlow()

    private val _lastQuickTransactionId = MutableStateFlow(prefs.getString(KEY_LAST_QUICK_TX_ID, null))
    val lastQuickTransactionId: StateFlow<String?> = _lastQuickTransactionId.asStateFlow()

    private val _lastQuickSavedAtMillis = MutableStateFlow(prefs.getLong(KEY_LAST_QUICK_SAVED_AT_MILLIS, 0L))
    val lastQuickSavedAtMillis: StateFlow<Long> = _lastQuickSavedAtMillis.asStateFlow()

    private val _defaultPaymentMethod = MutableStateFlow(
        PaymentMethod.fromKey(prefs.getString(KEY_DEFAULT_PAYMENT_METHOD, null))
    )
    val defaultPaymentMethod: StateFlow<PaymentMethod> = _defaultPaymentMethod.asStateFlow()

    private val _updateSourceUrl = MutableStateFlow(prefs.getString(KEY_UPDATE_SOURCE_URL, null).orEmpty())
    val updateSourceUrl: StateFlow<String> = _updateSourceUrl.asStateFlow()

    private val _autoCaptureNotificationsEnabled = MutableStateFlow(
        prefs.getBoolean(KEY_AUTO_CAPTURE_NOTIFICATIONS, false)
    )
    val autoCaptureNotificationsEnabled: StateFlow<Boolean> = _autoCaptureNotificationsEnabled.asStateFlow()

    private val _autoCaptureSmsEnabled = MutableStateFlow(
        prefs.getBoolean(KEY_AUTO_CAPTURE_SMS, false)
    )
    val autoCaptureSmsEnabled: StateFlow<Boolean> = _autoCaptureSmsEnabled.asStateFlow()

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

    fun setMaskWidgetAmounts(masked: Boolean) {
        _maskWidgetAmounts.value = masked
        prefs.edit().putBoolean(KEY_MASK_WIDGET_AMOUNTS, masked).apply()
    }

    fun setShowCardBreakdownOnHome(show: Boolean) {
        _showCardBreakdownOnHome.value = show
        prefs.edit().putBoolean(KEY_SHOW_CARD_BREAKDOWN_HOME, show).apply()
    }

    fun setPromptUnknownCardFromSms(enabled: Boolean) {
        _promptUnknownCardFromSms.value = enabled
        prefs.edit().putBoolean(KEY_PROMPT_UNKNOWN_CARD_SMS, enabled).apply()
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

    fun setLearnedCategoryRules(rules: Map<String, String>) {
        _learnedCategoryRules.value = rules
        prefs.edit().putString(KEY_LEARNED_RULES, json.encodeToString(rules)).apply()
    }

    fun setLearnedPaymentMethodRules(rules: Map<String, String>) {
        _learnedPaymentMethodRules.value = rules
        prefs.edit().putString(KEY_LEARNED_PAYMENT_RULES, json.encodeToString(rules)).apply()
    }

    fun learnPaymentMethodRule(ruleKey: String?, method: PaymentMethod) {
        val cleaned = ruleKey?.trim()?.takeIf { it.isNotEmpty() } ?: return
        if (method != PaymentMethod.DEBIT_CARD && method != PaymentMethod.CREDIT_CARD) return
        val updated = _learnedPaymentMethodRules.value + (cleaned to method.key)
        setLearnedPaymentMethodRules(updated)
    }

    fun addPendingSmsCapture(capture: PendingSmsCapture) {
        val current = _pendingSmsCaptures.value.filterNot { it.id == capture.id }
        val updated = (listOf(capture) + current).take(20)
        _pendingSmsCaptures.value = updated
        prefs.edit().putString(KEY_PENDING_SMS_CAPTURES, json.encodeToString(updated)).apply()
    }

    fun removePendingSmsCapture(id: String) {
        val updated = _pendingSmsCaptures.value.filterNot { it.id == id }
        _pendingSmsCaptures.value = updated
        prefs.edit().putString(KEY_PENDING_SMS_CAPTURES, json.encodeToString(updated)).apply()
    }

    fun clearPendingSmsCaptures() {
        _pendingSmsCaptures.value = emptyList()
        prefs.edit().remove(KEY_PENDING_SMS_CAPTURES).apply()
    }

    fun toggleFavouriteCategory(categoryId: String) {
        val current = _favouriteCategoryIds.value.toMutableList()
        if (categoryId in current) current.remove(categoryId) else current.add(categoryId)
        _favouriteCategoryIds.value = current
        prefs.edit().putString(KEY_FAVOURITE_CATEGORIES, json.encodeToString(current)).apply()
    }

    fun setQuickAmounts(amounts: List<Double>) {
        val cleaned = amounts.filter { it > 0.0 && it.isFinite() }.distinct()
        val finalAmounts = if (cleaned.isEmpty()) DEFAULT_QUICK_AMOUNTS else cleaned
        _quickAmounts.value = finalAmounts
        prefs.edit().putString(KEY_QUICK_AMOUNTS, json.encodeToString(finalAmounts)).apply()
    }

    fun setLastQuickTransactionId(id: String?, savedAtMillis: Long = System.currentTimeMillis()) {
        _lastQuickTransactionId.value = id
        val finalMillis = if (id == null) 0L else savedAtMillis
        _lastQuickSavedAtMillis.value = finalMillis
        prefs.edit()
            .putString(KEY_LAST_QUICK_TX_ID, id)
            .putLong(KEY_LAST_QUICK_SAVED_AT_MILLIS, finalMillis)
            .apply()
    }

    fun setDefaultPaymentMethod(method: PaymentMethod) {
        _defaultPaymentMethod.value = method
        prefs.edit().putString(KEY_DEFAULT_PAYMENT_METHOD, method.key).apply()
    }

    fun setUpdateSourceUrl(source: String) {
        val cleaned = source.trim()
        _updateSourceUrl.value = cleaned
        prefs.edit().putString(KEY_UPDATE_SOURCE_URL, cleaned).apply()
    }

    fun setMaskAppAmounts(masked: Boolean) {
        _maskAppAmounts.value = masked
        prefs.edit().putBoolean(KEY_MASK_APP_AMOUNTS, masked).apply()
    }

    fun setCardNickname(cardLast4: String, nickname: String?) {
        val cleaned4 = cardLast4.trim().take(8)
        if (cleaned4.isEmpty()) return
        val name = nickname?.trim().orEmpty()
        val updated = if (name.isEmpty()) {
            _cardNicknames.value - cleaned4
        } else {
            _cardNicknames.value + (cleaned4 to name.take(24))
        }
        _cardNicknames.value = updated
        prefs.edit().putString(KEY_CARD_NICKNAMES, json.encodeToString(updated)).apply()
    }

    fun setAutoCaptureNotificationsEnabled(enabled: Boolean) {
        _autoCaptureNotificationsEnabled.value = enabled
        prefs.edit().putBoolean(KEY_AUTO_CAPTURE_NOTIFICATIONS, enabled).apply()
    }

    fun setAutoCaptureSmsEnabled(enabled: Boolean) {
        _autoCaptureSmsEnabled.value = enabled
        prefs.edit().putBoolean(KEY_AUTO_CAPTURE_SMS, enabled).apply()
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
        _maskWidgetAmounts.value = false
        _maskAppAmounts.value = false
        _cardNicknames.value = emptyMap()
        _showCardBreakdownOnHome.value = true
        _promptUnknownCardFromSms.value = true
        _autoBackupTreeUri.value = null
        _autoBackupSchedule.value = AutoBackupSchedule.OFF
        _lastAutoBackupMillis.value = 0L
        _lastAutoBackupStatus.value = null
        _dismissedUpdateId.value = null
        _lastUpdateCheckMillis.value = 0L
        _dailyReminderEnabled.value = false
        _dailyReminderHour.value = 20
        _dailyReminderMinute.value = 0
        _learnedCategoryRules.value = emptyMap()
        _learnedPaymentMethodRules.value = emptyMap()
        _pendingSmsCaptures.value = emptyList()
        _favouriteCategoryIds.value = emptyList()
        _quickAmounts.value = DEFAULT_QUICK_AMOUNTS
        _lastQuickTransactionId.value = null
        _lastQuickSavedAtMillis.value = 0L
        _defaultPaymentMethod.value = PaymentMethod.UNSPECIFIED
        _updateSourceUrl.value = ""
        _autoCaptureNotificationsEnabled.value = false
        _autoCaptureSmsEnabled.value = false
        _catalog.value = CategoryCatalog(CategoryCatalog.initialState())
    }

    private fun loadLearnedRules(): Map<String, String> {
        val raw = prefs.getString(KEY_LEARNED_RULES, null) ?: return emptyMap()
        return runCatching { json.decodeFromString<Map<String, String>>(raw) }.getOrDefault(emptyMap())
    }

    private fun loadCardNicknames(): Map<String, String> {
        val raw = prefs.getString(KEY_CARD_NICKNAMES, null) ?: return emptyMap()
        return runCatching { json.decodeFromString<Map<String, String>>(raw) }.getOrDefault(emptyMap())
    }

    private fun loadLearnedPaymentRules(): Map<String, String> {
        val raw = prefs.getString(KEY_LEARNED_PAYMENT_RULES, null) ?: return emptyMap()
        return runCatching { json.decodeFromString<Map<String, String>>(raw) }.getOrDefault(emptyMap())
    }

    private fun loadPendingSmsCaptures(): List<PendingSmsCapture> {
        val raw = prefs.getString(KEY_PENDING_SMS_CAPTURES, null) ?: return emptyList()
        return runCatching { json.decodeFromString<List<PendingSmsCapture>>(raw) }.getOrDefault(emptyList())
    }

    private fun loadFavouriteIds(): List<String> {
        val raw = prefs.getString(KEY_FAVOURITE_CATEGORIES, null) ?: return emptyList()
        return runCatching { json.decodeFromString<List<String>>(raw) }.getOrDefault(emptyList())
    }

    private fun loadQuickAmounts(): List<Double> {
        val raw = prefs.getString(KEY_QUICK_AMOUNTS, null) ?: return DEFAULT_QUICK_AMOUNTS
        return runCatching { json.decodeFromString<List<Double>>(raw) }
            .getOrNull()?.takeIf { it.isNotEmpty() } ?: DEFAULT_QUICK_AMOUNTS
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
        private const val KEY_MASK_WIDGET_AMOUNTS = "maskWidgetAmounts"
        private const val KEY_MASK_APP_AMOUNTS = "maskAppAmounts"
        private const val KEY_CARD_NICKNAMES = "cardNicknames"
        private const val KEY_SHOW_CARD_BREAKDOWN_HOME = "showCardBreakdownOnHome"
        private const val KEY_PROMPT_UNKNOWN_CARD_SMS = "promptUnknownCardFromSms"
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
        private const val KEY_LEARNED_RULES = "learnedCategoryRules"
        private const val KEY_LEARNED_PAYMENT_RULES = "learnedPaymentMethodRules"
        private const val KEY_PENDING_SMS_CAPTURES = "pendingSmsCaptures"
        private const val KEY_FAVOURITE_CATEGORIES = "favouriteCategoryIDs"
        private const val KEY_QUICK_AMOUNTS = "quickAmounts"
        private const val KEY_LAST_QUICK_TX_ID = "lastQuickTransactionID"
        private const val KEY_LAST_QUICK_SAVED_AT_MILLIS = "lastQuickSavedAtMillis"
        private const val KEY_DEFAULT_PAYMENT_METHOD = "defaultPaymentMethod"
        private const val KEY_UPDATE_SOURCE_URL = "updateSourceUrl"
        private const val KEY_AUTO_CAPTURE_NOTIFICATIONS = "autoCaptureNotifications"
        private const val KEY_AUTO_CAPTURE_SMS = "autoCaptureSms"
        private const val KEY_CATALOG = "categoryCatalogState"

        val DEFAULT_QUICK_AMOUNTS: List<Double> = listOf(50.0, 100.0, 250.0, 500.0, 1000.0)

        /** Reads the currency without constructing a full store — used by the widget. */
        fun readCurrency(context: Context): String =
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_CURRENCY, null) ?: "USD"

        fun readShakeEnabled(context: Context): Boolean =
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getBoolean(KEY_SHAKE_ENABLED, false)

        fun readAutoCaptureSmsEnabled(context: Context): Boolean =
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getBoolean(KEY_AUTO_CAPTURE_SMS, false)

        fun readFavouriteCategoryIds(context: Context): List<String> {
            val raw = context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_FAVOURITE_CATEGORIES, null) ?: return emptyList()
            return runCatching { Json.decodeFromString<List<String>>(raw) }.getOrDefault(emptyList())
        }

        fun readMaskWidgetAmounts(context: Context): Boolean =
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getBoolean(KEY_MASK_WIDGET_AMOUNTS, false)

        fun readPromptUnknownCardFromSms(context: Context): Boolean =
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getBoolean(KEY_PROMPT_UNKNOWN_CARD_SMS, true)
    }
}
