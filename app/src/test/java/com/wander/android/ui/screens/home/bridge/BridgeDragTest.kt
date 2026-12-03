package com.wander.android.ui.screens.home.bridge

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import com.wander.android.data.model.SourceType
import com.wander.android.data.model.UnifiedTrack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Carrying one track's cover onto another on Home, and the screen reader's way to the same. */
class BridgeDragTest {
    private val bridged = mutableListOf<Pair<String, String>>()
    private var lifts = 0
    private val drag = BridgeDrag(onLift = { lifts++ }, onBridge = { from, to -> bridged += from.id to to.id })

    private val first = Any()
    private val second = Any()
    private val sameTrackElsewhere = Any()

    init {
        drag.place(first, track("a")) { Rect(0f, 0f, 100f, 100f) }
        drag.place(second, track("b")) { Rect(0f, 200f, 100f, 300f) }
        drag.place(sameTrackElsewhere, track("a")) { Rect(0f, 400f, 100f, 500f) }
    }

    @Test
    fun droppingOnAnotherTrackBridgesTheTwoOnceTheCoverLands() {
        drag.lift(first, Offset(50f, 50f))
        drag.moveTo(Offset(50f, 250f))
        assertEquals("b", drag.target?.id)

        drag.drop()
        assertEquals(Offset(50f, 250f), drag.landing)
        assertTrue(bridged.isEmpty())

        drag.landed()
        assertEquals(listOf("a" to "b"), bridged)
        assertNull(drag.source)
        assertEquals(1, lifts)
    }

    @Test
    fun droppingOnNothingFliesTheCoverHomeAndBridgesNothing() {
        drag.lift(first, Offset(50f, 50f))
        drag.moveTo(Offset(50f, 150f))
        drag.drop()
        assertEquals(Offset(50f, 50f), drag.landing)

        drag.landed()
        assertTrue(bridged.isEmpty())
    }

    @Test
    fun theSameTrackOnAnotherShelfIsNotATarget() {
        drag.lift(first, Offset(50f, 50f))
        drag.moveTo(Offset(50f, 450f))
        assertNull(drag.target)
    }

    @Test
    fun aCarryTakenAwayBeforeTheDropBridgesNothing() {
        drag.lift(first, Offset(50f, 50f))
        drag.moveTo(Offset(50f, 250f))
        drag.cancel()
        assertNull(drag.source)
        assertTrue(bridged.isEmpty())
    }

    @Test
    fun aScreenReaderArmsOneEndThenPicksTheOther() {
        drag.arm(track("a"))
        drag.bridgeTo(track("b"))
        assertEquals(listOf("a" to "b"), bridged)
        assertNull(drag.armed)
    }

    private fun track(id: String) =
        UnifiedTrack(id = id, source = SourceType.NAVIDROME, title = "Track $id", artist = "Artist")
}
