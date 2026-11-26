package com.inpenso.app.shake

/** Sensitivity presets for shake detection (gravity-removed acceleration in m/s²). */
enum class ShakeSensitivity(
    val key: String,
    val displayName: String,
    val thresholdMps2: Double,
) {
    LOW("low", "Low", 19.0),
    MEDIUM("medium", "Medium", 14.0),
    HIGH("high", "High", 10.0);

    companion object {
        fun fromKey(key: String?): ShakeSensitivity =
            entries.firstOrNull { it.key == key } ?: MEDIUM
    }
}
