package com.innout.app.shake

import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Pure-Kotlin shake gesture detector.
 *
 * Expects accelerometer readings in m/s² (including Earth gravity). Removes gravity magnitude and
 * fires `true` once [REQUIRED_SHAKES] distinct acceleration peaks occur within [SHAKE_WINDOW_MS],
 * followed by a [COOLDOWN_MS] quiet period so a single gesture never triggers twice.
 */
class ShakeDetector(initialSensitivity: ShakeSensitivity = ShakeSensitivity.MEDIUM) {

    @Volatile
    var sensitivity: ShakeSensitivity = initialSensitivity

    private val peakTimestamps = ArrayDeque<Long>()
    private var lastPeakMillis: Long = Long.MIN_VALUE
    private var cooldownUntilMillis: Long = Long.MIN_VALUE

    @Synchronized
    fun onAccelerometerEvent(timestampMillis: Long, x: Float, y: Float, z: Float): Boolean {
        if (cooldownUntilMillis != Long.MIN_VALUE) {
            if (cooldownUntilMillis - timestampMillis > COOLDOWN_MS * 2) {
                cooldownUntilMillis = Long.MIN_VALUE
            } else if (timestampMillis < cooldownUntilMillis) {
                return false
            }
        }

        val totalAccel = sqrt((x * x + y * y + z * z).toDouble())
        val gravityRemoved = abs(totalAccel - GRAVITY_EARTH)
        if (gravityRemoved < sensitivity.thresholdMps2) {
            return false
        }

        // Collapse multiple sensor frames belonging to the same physical bump into a single peak.
        if (lastPeakMillis != Long.MIN_VALUE &&
            timestampMillis >= lastPeakMillis &&
            timestampMillis - lastPeakMillis < MIN_PEAK_GAP_MS
        ) {
            return false
        }

        if (timestampMillis < lastPeakMillis) {
            peakTimestamps.clear()
        }
        lastPeakMillis = timestampMillis

        while (peakTimestamps.isNotEmpty() && timestampMillis - peakTimestamps.first() > SHAKE_WINDOW_MS) {
            peakTimestamps.removeFirst()
        }
        peakTimestamps.addLast(timestampMillis)

        if (peakTimestamps.size >= REQUIRED_SHAKES) {
            peakTimestamps.clear()
            lastPeakMillis = Long.MIN_VALUE
            cooldownUntilMillis = timestampMillis + COOLDOWN_MS
            return true
        }
        return false
    }

    @Synchronized
    fun reset() {
        peakTimestamps.clear()
        lastPeakMillis = Long.MIN_VALUE
        cooldownUntilMillis = Long.MIN_VALUE
    }

    companion object {
        const val GRAVITY_EARTH = 9.80665
        const val REQUIRED_SHAKES = 3
        const val SHAKE_WINDOW_MS = 1_200L
        const val MIN_PEAK_GAP_MS = 150L
        const val COOLDOWN_MS = 2_500L
    }
}
