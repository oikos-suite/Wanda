package com.wander.android

import com.wander.android.core.audio.fingerprint.AnalysisLanes
import org.junit.Assert.assertEquals
import org.junit.Test

class AnalysisLanesTest {

    private val gb = 1024L * 1024 * 1024

    @Test
    fun `off the charger the analysis keeps to one lane`() {
        assertEquals(1, AnalysisLanes.lanesFor(fast = false, cores = 8, availableBytes = 8 * gb, lowRam = false))
    }

    @Test
    fun `on the charger it takes half the cores`() {
        assertEquals(3, AnalysisLanes.lanesFor(fast = true, cores = 6, availableBytes = 8 * gb, lowRam = false))
    }

    @Test
    fun `never more than the cap however big the phone`() {
        val lanes = AnalysisLanes.lanesFor(fast = true, cores = 12, availableBytes = 16 * gb, lowRam = false)
        assertEquals(AnalysisLanes.MAX_LANES, lanes)
    }

    @Test
    fun `free memory bounds the lanes`() {
        // A quarter of 1.2 GB is 300 MB: two lanes of 150 MB.
        val available = 1200L * 1024 * 1024
        assertEquals(2, AnalysisLanes.lanesFor(fast = true, cores = 8, availableBytes = available, lowRam = false))
    }

    @Test
    fun `charging runs wide only with the app off screen`() {
        assertEquals(true, AnalysisLanes.isFast(charging = true, explicit = false, onScreen = false))
        assertEquals(false, AnalysisLanes.isFast(charging = true, explicit = false, onScreen = true))
        assertEquals(false, AnalysisLanes.isFast(charging = false, explicit = false, onScreen = false))
    }

    @Test
    fun `measure now runs wide even on screen`() {
        assertEquals(true, AnalysisLanes.isFast(charging = false, explicit = true, onScreen = true))
    }

    @Test
    fun `a low-RAM device and a starved one stay at one`() {
        assertEquals(1, AnalysisLanes.lanesFor(fast = true, cores = 8, availableBytes = 8 * gb, lowRam = true))
        val starved = 100L * 1024 * 1024
        assertEquals(1, AnalysisLanes.lanesFor(fast = true, cores = 8, availableBytes = starved, lowRam = false))
    }
}
