package com.innout.app.data

enum class AutoBackupSchedule(val key: String, val displayName: String, val intervalDays: Long) {
    OFF("off", "Off", 0L),
    DAILY("daily", "Daily", 1L),
    WEEKLY("weekly", "Weekly", 7L);

    companion object {
        fun fromKey(key: String?): AutoBackupSchedule =
            entries.firstOrNull { it.key == key } ?: OFF
    }
}
