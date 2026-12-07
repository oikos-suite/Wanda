package com.wander.android.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

/** Which step of a row's swipe a pull has reached. */
class SwipeStepTest {

    @Test
    fun aShortPullReachesNoStep() {
        assertEquals(0, swipeStep(travel = 100f, width = 1_000, steps = 2))
    }

    @Test
    fun eachStepBeginsFurtherAlongEitherWay() {
        assertEquals(1, swipeStep(travel = 300f, width = 1_000, steps = 2))
        assertEquals(2, swipeStep(travel = 600f, width = 1_000, steps = 2))
        assertEquals(2, swipeStep(travel = -600f, width = 1_000, steps = 2))
    }

    @Test
    fun aSideWithOneActionStopsAtIt() {
        assertEquals(1, swipeStep(travel = 900f, width = 1_000, steps = 1))
        assertEquals(0, swipeStep(travel = 900f, width = 1_000, steps = 0))
    }

    @Test
    fun anUnmeasuredRowReachesNothing() {
        assertEquals(0, swipeStep(travel = 900f, width = 0, steps = 2))
    }
}
