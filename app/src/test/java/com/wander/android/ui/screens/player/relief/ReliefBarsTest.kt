package com.wander.android.ui.screens.player.relief

import com.wander.android.data.model.Refrain
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class ReliefBarsTest {

    @Test
    fun eachBarIsTheMeanOfTheLevelsMeasuredUnderIt() {
        val heights = ReliefBars.heights(listOf(0f, 1f, 0.5f, 0.5f), coveredMs = 4_000, durationMs = 4_000, count = 2)

        assertArrayEquals(floatArrayOf(0.5f, 0.5f), heights, 1e-6f)
    }

    @Test
    fun barsPastWhatWasMeasuredStayFlat() {
        // Twenty seconds measured of a forty-second track: the second half is unknown, not guessed.
        val heights = ReliefBars.heights(List(10) { 1f }, coveredMs = 20_000, durationMs = 40_000, count = 4)

        assertArrayEquals(floatArrayOf(1f, 1f, 0f, 0f), heights, 1e-6f)
    }

    @Test
    fun anUnknownDurationDrawsNothing() {
        val heights = ReliefBars.heights(listOf(1f), coveredMs = 1_000, durationMs = 0, count = 3)

        assertArrayEquals(FloatArray(3), heights, 0f)
    }

    @Test
    fun theTracksOwnRangeIsSpreadOverTheWholeBar() {
        // A few decibels between verse and chorus: nearly equal bars, until spread.
        val spread = ReliefBars.spread(floatArrayOf(0.8f, 0.85f, 0.9f, 1f))

        assertArrayEquals(floatArrayOf(0.15f, 0.3625f, 0.575f, 1f), spread, 1e-5f)
    }

    @Test
    fun theQuietestTenthSitsOnTheFloorSoAFadeDoesNotSetTheScale() {
        val heights = floatArrayOf(0.1f, 0.5f) + FloatArray(8) { 1f }

        val spread = ReliefBars.spread(heights)

        assertArrayEquals(floatArrayOf(0.15f, 0.15f) + FloatArray(8) { 1f }, spread, 1e-5f)
    }

    @Test
    fun spreadingLeavesTheUnmeasuredFlatAndAFlatTrackFull() {
        val spread = ReliefBars.spread(floatArrayOf(0.7f, 0.7f, 0f))

        assertArrayEquals(floatArrayOf(1f, 1f, 0f), spread, 0f)
    }

    @Test
    fun aBarIsARefrainsWhenItsMiddleIsSungInOne() {
        val refrains = listOf(Refrain(startMs = 2_000, endMs = 4_000))

        val sung = ReliefBars.inRefrain(refrains, durationMs = 10_000, count = 5)

        assertEquals(listOf(false, true, false, false, false), sung.toList())
        assertEquals(0, ReliefBars.refrainAt(refrains, 3_999))
        assertEquals(-1, ReliefBars.refrainAt(refrains, 4_000))
    }
}
