package com.wander.android.data.repository

import kotlin.math.cos
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** How a bridge lays the library's tracks between two sounds. */
class BridgePathTest {

    /** Sounds as directions in a plane: 0° is the first end, 90° the second. */
    private fun at(degrees: Double): FloatArray {
        val radians = Math.toRadians(degrees)
        return floatArrayOf(cos(radians).toFloat(), sin(radians).toFloat())
    }

    private val from = at(0.0)
    private val to = at(90.0)

    @Test
    fun stopsGoFromTheFirstSoundToTheSecond() {
        val candidates = mapOf("near-end" to at(80.0), "middle" to at(45.0), "near-start" to at(10.0))
        val path = BridgePath.between(from, to, candidates, stops = 3)
        assertEquals(listOf("near-start", "middle", "near-end"), path.map { it.trackId })
    }

    @Test
    fun noTrackIsPlayedTwiceAndThereAreNeverMoreStopsThanTracks() {
        val candidates = mapOf("a" to at(30.0), "b" to at(60.0))
        val path = BridgePath.between(from, to, candidates, stops = 5)
        assertEquals(2, path.size)
        assertEquals(setOf("a", "b"), path.map { it.trackId }.toSet())
    }

    @Test
    fun alongIsWhereTheTrackSitsBetweenTheEnds() {
        val candidates = mapOf("start" to at(0.0), "middle" to at(45.0), "end" to at(90.0))
        val along = BridgePath.between(from, to, candidates, stops = 3).associate { it.trackId to it.along }
        assertEquals(0f, along.getValue("start"), 1e-4f)
        assertEquals(0.5f, along.getValue("middle"), 1e-4f)
        assertEquals(1f, along.getValue("end"), 1e-4f)
    }

    @Test
    fun aTrackBeyondEitherEndIsHeldAtThatEnd() {
        val path = BridgePath.between(from, to, mapOf("past" to at(-60.0)), stops = 1)
        assertEquals(0f, path.single().along, 0f)
    }

    @Test
    fun nothingToLayIsAnEmptyPath() {
        assertTrue(BridgePath.between(from, to, emptyMap(), stops = 22).isEmpty())
    }
}
