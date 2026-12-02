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
        anchor.lift(token) { 1f }
        anchor.drop(Any())
        assertEquals(1f, anchor.hidden(token))
        assertEquals(0f, anchor.hidden(Any()))

        anchor.drop(token)
        assertEquals(0f, anchor.hidden(token))
    }

    @Test
    fun theRowFadesBackInAsItsCopyLands() {
        val anchor = TrackMenuAnchor()
        val token = Any()
        var veil = 3f
        anchor.lift(token) { veil }
        // Held fully aside however far past the end the copy's spring reads...
        assertEquals(1f, anchor.hidden(token))
        // ...and drawn again, partly then wholly, as the copy comes down over it.
        veil = 0.4f
        assertEquals(0.4f, anchor.hidden(token))
        veil = -0.1f
        assertEquals(0f, anchor.hidden(token))
    }

    @Test
    fun aPressedRowLandsBackAtItsFullSize() {
        // Pressed down to 0.9 about its centre: 90 x 54 around (50, 30).
        val pressed = Rect(5f, 3f, 95f, 57f)
        val rest = pressed.unscaled(0.9f)
        assertEquals(0f, rest.left, DELTA)
        assertEquals(0f, rest.top, DELTA)
        assertEquals(100f, rest.right, DELTA)
        assertEquals(60f, rest.bottom, DELTA)
        assertSame(pressed, pressed.unscaled(1f))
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

    private fun pressed(key: String, at: Long): PressedRow {
        val bounds = Rect(0f, 0f, 100f, 60f)
        return PressedRow(Any(), key, bounds, bounds, at) {}
    }

    private companion object {
        const val DELTA = 0.001f
    }
}
