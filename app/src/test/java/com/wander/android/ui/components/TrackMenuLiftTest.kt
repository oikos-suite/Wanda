package com.wander.android.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** How a long-pressed row is handed to its menu, and how the finger that pressed it follows. */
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
    fun theFingerReachesTheMenuOnlyWhileItsRowIsHeldUp() {
        val anchor = TrackMenuAnchor()
        val token = Any()
        anchor.follow(token, Offset(1f, 2f), down = true)
        assertNull(anchor.finger)

        anchor.lift(token) { 1f }
        anchor.follow(Any(), Offset(1f, 2f), down = true)
        assertNull(anchor.finger)
        anchor.follow(token, Offset(5f, 6f), down = false)
        assertEquals(Offset(5f, 6f), anchor.finger?.at)

        anchor.drop(token)
        assertNull(anchor.finger)
    }

    @Test
    fun theArcIsLeftBehindPastItsFarthestShapeOrToTheOtherSide() {
        val over = ArcReach(below = false, outer = 200f, away = 50f)
        assertFalse(over.leftBehind(Offset(0f, -150f)))
        assertTrue(over.leftBehind(Offset(0f, -210f)))
        // Down, away from an arc over the row, it goes sooner.
        assertTrue(over.leftBehind(Offset(0f, 60f)))

        val under = ArcReach(below = true, outer = 200f, away = 50f)
        assertTrue(under.leftBehind(Offset(0f, -60f)))
        assertFalse(under.leftBehind(Offset(0f, 150f)))
    }

    private fun pressed(key: String, at: Long): PressedRow {
        val bounds = Rect(0f, 0f, 100f, 60f)
        return PressedRow(Any(), key, bounds, bounds, at, copy = {})
    }

    private companion object {
        const val DELTA = 0.001f
    }
}
