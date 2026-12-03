package com.wander.android.core.audio.relief

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReliefMeterTest {

    @Test
    fun silenceAndScrapsHaveNoShape() {
        assertNull(ReliefMeter.levels(FloatArray(10_000)))
        assertNull(ReliefMeter.levels(FloatArray(ReliefMeter.SLICES - 1) { 0.5f }))
    }

    @Test
    fun theLoudestSliceIsTheTopAndQuieterOnesSitBelowItInDecibels() {
        // First half at a tenth of the second's amplitude: 20 dB down, two thirds of the 30 dB range.
        val samples = FloatArray(ReliefMeter.SLICES * 80) { i -> if (i < ReliefMeter.SLICES * 40) 0.05f else 0.5f }

        val levels = checkNotNull(ReliefMeter.levels(samples)).map { it.toInt() and 0xFF }

        assertEquals(ReliefMeter.SLICES, levels.size)
        assertEquals(255, levels.last())
        assertEquals(85f, levels.first().toFloat(), 1f)
    }

    @Test
    fun anythingThirtyDecibelsDownOrMoreIsTheFloor() {
        val samples = FloatArray(ReliefMeter.SLICES * 10) { i -> if (i < 10) 0.0001f else 0.8f }

        val levels = checkNotNull(ReliefMeter.levels(samples)).map { it.toInt() and 0xFF }

        assertEquals(0, levels.first())
        assertTrue(levels.drop(1).all { it == 255 })
    }
}
