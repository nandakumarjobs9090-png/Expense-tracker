package com.inpenso.app

import com.inpenso.app.shake.ShakeDetector
import com.inpenso.app.shake.ShakeSensitivity
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShakeDetectorTest {

    @Test
    fun restingGravityNeverTriggersInAnyOrientation() {
        val detector = ShakeDetector(ShakeSensitivity.HIGH)
        val samples = listOf(
            0f to 9.81f to 0f,
            9.81f to 0f to 0f,
            0f to 0f to 9.81f,
            5.66f to 5.66f to 5.66f,
        )
        var t = 0L
        for ((xy, z) in samples) {
            val (x, y) = xy
            assertFalse(detector.onAccelerometerEvent(t, x, y, z))
            t += 200L
        }
    }

    @Test
    fun singleBumpDoesNotTriggerEvenAcrossMultipleSensorFrames() {
        val detector = ShakeDetector(ShakeSensitivity.HIGH)
        assertFalse(detector.onAccelerometerEvent(0L, 30f, 9.81f, 0f))
        assertFalse(detector.onAccelerometerEvent(40L, 30f, 9.81f, 0f))
        assertFalse(detector.onAccelerometerEvent(80L, 30f, 9.81f, 0f))
        assertFalse(detector.onAccelerometerEvent(120L, 30f, 9.81f, 0f))
    }

    @Test
    fun threeHardShakesWithinWindowTrigger() {
        val detector = ShakeDetector(ShakeSensitivity.MEDIUM)
        assertFalse(detector.onAccelerometerEvent(0L, 25f, 9.81f, 0f))
        assertFalse(detector.onAccelerometerEvent(250L, 25f, 9.81f, 0f))
        assertTrue(detector.onAccelerometerEvent(500L, 25f, 9.81f, 0f))
    }

    @Test
    fun shakesSpreadBeyondWindowDoNotTrigger() {
        val detector = ShakeDetector(ShakeSensitivity.MEDIUM)
        assertFalse(detector.onAccelerometerEvent(0L, 25f, 9.81f, 0f))
        assertFalse(detector.onAccelerometerEvent(400L, 25f, 9.81f, 0f))
        // 1300ms > 1200ms after first peak; first peak expires leaving only 2 peaks.
        assertFalse(detector.onAccelerometerEvent(1_300L, 25f, 9.81f, 0f))
        // Adding one more within 1200ms of 400ms completes 3 peaks [400, 1300, 1550].
        assertTrue(detector.onAccelerometerEvent(1_550L, 25f, 9.81f, 0f))
    }

    @Test
    fun cooldownBlocksRetriggerThenAllowsAfterward() {
        val detector = ShakeDetector(ShakeSensitivity.MEDIUM)
        assertFalse(detector.onAccelerometerEvent(0L, 25f, 9.81f, 0f))
        assertFalse(detector.onAccelerometerEvent(200L, 25f, 9.81f, 0f))
        assertTrue(detector.onAccelerometerEvent(400L, 25f, 9.81f, 0f))

        // Inside 2500ms cooldown (400..2900)
        assertFalse(detector.onAccelerometerEvent(1_000L, 25f, 9.81f, 0f))
        assertFalse(detector.onAccelerometerEvent(1_250L, 25f, 9.81f, 0f))
        assertFalse(detector.onAccelerometerEvent(1_500L, 25f, 9.81f, 0f))

        // After cooldown expires (>= 2900)
        assertFalse(detector.onAccelerometerEvent(3_000L, 25f, 9.81f, 0f))
        assertFalse(detector.onAccelerometerEvent(3_250L, 25f, 9.81f, 0f))
        assertTrue(detector.onAccelerometerEvent(3_500L, 25f, 9.81f, 0f))
    }

    @Test
    fun sensitivityThresholdsDifferentiateShakeStrength() {
        // Gravity-removed acceleration = |22.0 - 9.80665| ~= 12.19 m/s²
        // Triggers HIGH (10.0) but not MEDIUM (14.0) or LOW (19.0).
        val high = ShakeDetector(ShakeSensitivity.HIGH)
        val medium = ShakeDetector(ShakeSensitivity.MEDIUM)
        val low = ShakeDetector(ShakeSensitivity.LOW)

        val times = listOf(0L, 250L, 500L)
        val highResults = times.map { high.onAccelerometerEvent(it, 22f, 0f, 0f) }
        val mediumResults = times.map { medium.onAccelerometerEvent(it, 22f, 0f, 0f) }
        val lowResults = times.map { low.onAccelerometerEvent(it, 22f, 0f, 0f) }

        assertTrue(highResults.last())
        assertFalse(mediumResults.last())
        assertFalse(lowResults.last())

        // Gravity-removed = |26.0 - 9.80665| ~= 16.19 -> triggers MEDIUM, still below LOW.
        medium.reset()
        low.reset()
        assertTrue(times.map { medium.onAccelerometerEvent(it, 26f, 0f, 0f) }.last())
        assertFalse(times.map { low.onAccelerometerEvent(it, 26f, 0f, 0f) }.last())

        // Gravity-removed = |30.0 - 9.80665| ~= 20.19 -> triggers LOW.
        low.reset()
        assertTrue(times.map { low.onAccelerometerEvent(it, 30f, 0f, 0f) }.last())
    }
}
