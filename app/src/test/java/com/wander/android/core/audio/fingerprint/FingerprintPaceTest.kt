package com.wander.android.core.audio.fingerprint

import com.wander.android.core.notification.WorkEta
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * The sweep's count and time left, across the batches it runs as.
 *
 * Each batch used to count and time itself alone, so the bar restarted every few minutes and the
 * time left was a batch's: half an hour shown on a library that needed a night.
 */
class FingerprintPaceTest {

    private val start = 1_000_000L

    @Test
    fun `the count carries on across the batches of one sweep`() {
        val pace = FingerprintPace()
        pace.runStarted(lanes = 1, remaining = 1000, newSweep = true, nowMs = start)
        repeat(10) { pace.trackDone(start + (it + 1) * 20_000L) }
        pace.runEnded(start + 200_000)

        val next = pace.runStarted(lanes = 1, remaining = 990, newSweep = false, nowMs = start + 500_000)

        assertEquals(10, next.measured)
        assertEquals(1000, next.total)
    }

    @Test
    fun `the time left covers every song left, not the batch`() {
        val pace = FingerprintPace()
        pace.runStarted(lanes = 1, remaining = 1000, newSweep = true, nowMs = start)
        var last: FingerprintPace.Progress? = null
        repeat(10) { last = pace.trackDone(start + (it + 1) * 20_000L) }

        // 20 s a song, 990 left: 5 h 30 min.
        assertEquals(WorkEta.Estimate.Hours(5, 30), last?.left)
    }

    @Test
    fun `the wait between two batches is not counted as measuring time`() {
        val pace = FingerprintPace()
        pace.runStarted(lanes = 1, remaining = 1000, newSweep = true, nowMs = start)
        repeat(10) { pace.trackDone(start + (it + 1) * 20_000L) }
        pace.runEnded(start + 200_000)

        // An hour waiting for Wi-Fi, then the next batch: still 20 s a song.
        val next = pace.runStarted(lanes = 1, remaining = 990, newSweep = false, nowMs = start + 3_800_000)

        assertEquals(WorkEta.Estimate.Hours(5, 30), next.left)
    }

    @Test
    fun `more lanes start a fresh pace`() {
        val pace = FingerprintPace()
        pace.runStarted(lanes = 1, remaining = 1000, newSweep = true, nowMs = start)
        repeat(10) { pace.trackDone(start + (it + 1) * 20_000L) }
        pace.runEnded(start + 200_000)

        // On the charger: four at once, so the one-lane average no longer says anything.
        val charging = pace.runStarted(lanes = 4, remaining = 990, newSweep = false, nowMs = start + 300_000)
        assertNull(charging.left)
        assertEquals(10, charging.measured)

        var last: FingerprintPace.Progress? = null
        repeat(4) { last = pace.trackDone(start + 300_000 + (it + 1) * 5_000L) }
        // 5 s a song, 986 left: 1 h 22 min.
        assertEquals(WorkEta.Estimate.Hours(1, 22), last?.left)
    }

    @Test
    fun `a new sweep counts from zero and the screen loses its time left between runs`() {
        val pace = FingerprintPace()
        pace.runStarted(lanes = 1, remaining = 10, newSweep = true, nowMs = start)
        repeat(5) { pace.trackDone(start + (it + 1) * 20_000L) }
        pace.runEnded(start + 100_000)
        assertNull(pace.left.value)

        val fresh = pace.runStarted(lanes = 1, remaining = 3, newSweep = true, nowMs = start + 200_000)

        assertEquals(0, fresh.measured)
        assertEquals(3, fresh.total)
        assertNull(fresh.left)
    }
}
