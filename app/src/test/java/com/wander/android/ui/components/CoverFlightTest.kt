package com.wander.android.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import org.junit.Assert.assertEquals
import org.junit.Test

/** Where a menu's cover flies, from its row into the sheet's header, and how the sheet's move is undone. */
class CoverFlightTest {

    private val row = Rect(10f, 20f, 62f, 72f)
    private val slot = Rect(40f, 600f, 116f, 676f)
    private val foot = Offset(200f, 800f)

    @Test
    fun startsOnTheRowsCover() {
        assertRect(row, flightBounds(row, slot, 0f))
    }

    @Test
    fun landsInTheSlot() {
        assertRect(slot, flightBounds(row, slot, 1f))
    }

    @Test
    fun isHalfwayAtHalf() {
        assertRect(Rect(25f, 310f, 89f, 374f), flightBounds(row, slot, 0.5f))
    }

    @Test
    fun withNoRowItSitsInTheSlot() {
        assertRect(slot, flightBounds(null, slot, 0f))
    }

    @Test
    fun followsTheSheetDown() {
        val local = stageToPanel(Rect(16f, 530f, 92f, 606f), foot, offset = 100f, scale = 1f)
        assertRect(Rect(16f, 430f, 92f, 506f), local)
    }

    @Test
    fun shrinksTowardTheFoot() {
        val local = stageToPanel(Rect(34.4f, 467f, 102.8f, 535.4f), foot, offset = 0f, scale = 0.9f)
        assertRect(Rect(16f, 430f, 92f, 506f), local)
    }

    @Test
    fun aimsWhereTheSlotWillRest() {
        // The sheet still has 300 px to rise: the cover heads for where the slot will be, not where it is.
        assertRect(Rect(40f, 300f, 116f, 376f), restingSlot(slot, away = 300f, scale = 1f))
    }

    @Test
    fun aimsWhereTheSlotWillRestWhileShrunk() {
        // Shrunk to 0.75 by a back swipe, 300 px on screen are 400 of the sheet's own.
        assertRect(Rect(40f, 200f, 116f, 276f), restingSlot(slot, away = 300f, scale = 0.75f))
    }

    @Test
    fun theRowsOwnCoverGivesWayEarly() {
        assertEquals(1f, faceAlpha(0f), DELTA)
        assertEquals(0.5f, faceAlpha(0.175f), DELTA)
        assertEquals(0f, faceAlpha(0.35f), DELTA)
        assertEquals(0f, faceAlpha(1f), DELTA)
    }

    private fun assertRect(expected: Rect, actual: Rect) {
        assertEquals(expected.left, actual.left, DELTA)
        assertEquals(expected.top, actual.top, DELTA)
        assertEquals(expected.right, actual.right, DELTA)
        assertEquals(expected.bottom, actual.bottom, DELTA)
    }
}

private const val DELTA = 0.01f
