package com.wander.android.ui.components

import androidx.compose.ui.geometry.Rect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

/** How a long-pressed row is handed to its menu, and where the lifted row settles. */
class TrackMenuLiftTest {

    @Test
    fun theMenuClaimsTheRowJustPressedForItsTrack() {
        val anchor = TrackMenuAnchor()
        val row = pressed("t1", at = 1_000L)
        anchor.press(row)

        assertSame(row, anchor.claim("t1", now = 1_200L))
        // Handed over once: a second menu for the same track finds nothing to lift.
        assertNull(anchor.claim("t1", now = 1_250L))
    }

    @Test
    fun aPressForAnotherTrackOrLongAgoLiftsNothing() {
        val anchor = TrackMenuAnchor()
        anchor.press(pressed("t1", at = 1_000L))
        assertNull(anchor.claim("t2", now = 1_100L))

        anchor.press(pressed("t1", at = 1_000L))
        assertNull(anchor.claim("t1", now = 9_000L))
    }

    @Test
    fun onlyTheLiftedRowStepsAside() {
        val anchor = TrackMenuAnchor()
        val token = Any()
        anchor.lift(token)
        anchor.drop(Any())
        assertSame(token, anchor.lifted)

        anchor.drop(token)
        assertNull(anchor.lifted)
    }

    @Test
    fun aRowWithRoomBelowStaysWhereItWas() {
        assertEquals(300f, liftedTop(rowTop = 300f, rowHeight = 70f, below = 140f, ceiling = 40f, floor = 1_000f))
    }

    @Test
    fun aRowNearTheBottomRisesJustEnoughForTheBubble() {
        assertEquals(790f, liftedTop(rowTop = 900f, rowHeight = 70f, below = 140f, ceiling = 40f, floor = 1_000f))
    }

    @Test
    fun aRowNeverRisesPastTheTop() {
        assertEquals(40f, liftedTop(rowTop = 10f, rowHeight = 70f, below = 140f, ceiling = 40f, floor = 1_000f))
    }

    private fun pressed(trackId: String, at: Long) = PressedRow(Any(), trackId, Rect(0f, 0f, 100f, 60f), at)
}
