package com.wander.android.ui.screens.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Where Home's pull turns from refreshing into going back in time, notch by notch. */
class TimeNotchTest {

    @Test
    fun aShortPullDoesNothing() {
        assertEquals(TimeNotch.NONE, notchAt(0f))
        assertEquals(TimeNotch.NONE, notchAt(FIRST_NOTCH_DP - 0.1f))
    }

    @Test
    fun theFirstNotchRefreshesAsTheOldPullDid() {
        assertEquals(TimeNotch.REFRESH, notchAt(FIRST_NOTCH_DP))
        assertEquals(TimeNotch.REFRESH, notchAt(PAST_DP - 0.1f))
    }

    @Test
    fun refreshingTakesMuchLessPullThanGoingBack() {
        assertTrue(PAST_DP - FIRST_NOTCH_DP > NOTCH_DP)
    }

    @Test
    fun eachNotchAfterReachesOneStepFurtherBack() {
        val steps = (0..3).map { notchAt(PAST_DP + it * NOTCH_DP) }
        assertEquals(listOf(TimeNotch.YESTERDAY, TimeNotch.WEEK, TimeNotch.MONTH, TimeNotch.YEAR), steps)
    }

    @Test
    fun pullingPastTheLastNotchStaysOnIt() {
        assertEquals(TimeNotch.YEAR, notchAt(PAST_DP + 20 * NOTCH_DP))
    }
}
