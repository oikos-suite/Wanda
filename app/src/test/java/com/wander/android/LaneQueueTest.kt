package com.wander.android

import com.wander.android.core.audio.fingerprint.forEachOnLanes
import java.util.Collections
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class LaneQueueTest {

    @Test
    fun `every item is worked on exactly once across the lanes`() = runBlocking {
        val seen = Collections.synchronizedList(mutableListOf<Int>())
        forEachOnLanes((1..50).toList(), lanes = 4, stop = { false }) { seen += it }
        assertEquals((1..50).toList(), seen.sorted())
    }

    @Test
    fun `lanes run side by side`() = runBlocking {
        val running = AtomicInteger(0)
        val peak = AtomicInteger(0)
        forEachOnLanes((1..8).toList(), lanes = 4, stop = { false }) {
            peak.accumulateAndGet(running.incrementAndGet(), ::maxOf)
            delay(50)
            running.decrementAndGet()
        }
        assertEquals(4, peak.get())
    }

    @Test
    fun `once told to stop no lane takes a new item`() = runBlocking {
        val done = AtomicInteger(0)
        forEachOnLanes((1..20).toList(), lanes = 1, stop = { done.get() >= 5 }) { done.incrementAndGet() }
        assertEquals(5, done.get())
    }
}
