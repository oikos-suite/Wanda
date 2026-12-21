package com.wander.android.ui.screens.player.lens

import com.wander.android.data.model.Refrain
import com.wander.android.data.model.TrackRelief
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LensMarksTest {

    @Test
    fun theLensLeavesTheEndsAndItsOwnFocusWhereTheyAre() {
        for (focus in listOf(0f, 0.3f, 1f)) {
            assertEquals(0f, throughLens(0f, focus, power = 6f), 1e-5f)
            assertEquals(focus, throughLens(focus, focus, power = 6f), 1e-5f)
            assertEquals(1f, throughLens(1f, focus, power = 6f), 1e-5f)
        }
    }

    @Test
    fun theLensSpreadsWhatIsUnderItAndKeepsTheOrder() {
        val seen = (0..100).map { throughLens(it / 100f, focus = 0.4f, power = 4f) }

        assertTrue(seen.zipWithNext().all { (a, b) -> b > a })
        assertEquals(0.05f, seen[41] - seen[40], 0.005f)
        assertTrue(seen[100] - seen[99] < 0.01f)
    }

    @Test
    fun closedTheLensChangesNothing() {
        assertEquals(0.7f, throughLens(0.7f, focus = 0.2f, power = 0f), 1e-6f)
    }

    @Test
    fun aFingerIsOnlyFinerOnceRaisedAndNeverPastTheFinest() {
        assertEquals(1f, finenessAt(lift = -80f, unit = 34f), 0f)
        assertEquals(1f, finenessAt(lift = 20f, unit = 34f), 0f)
        assertEquals(3f, finenessAt(lift = 34f * 2.7f, unit = 34f), 1e-4f)
        assertEquals(FINEST, finenessAt(lift = 2_000f, unit = 34f), 0f)
    }

    @Test
    fun theRulerStandsTallestOnTheMinute() {
        val marks = LensMarks.ofTime(emptyList(), durationMs = 185_000)

        assertEquals(186, marks.count)
        assertTrue(marks.heights[60] > marks.heights[30])
        assertTrue(marks.heights[30] > marks.heights[10])
        assertTrue(marks.heights[10] > marks.heights[7])
        assertEquals(60, marks.ranks[120])
        assertEquals(1, marks.ranks[7])
    }

    @Test
    fun aLongRecordingIsRuledInCoarserSteps() {
        val marks = LensMarks.ofTime(emptyList(), durationMs = 7_200_000)

        assertEquals(1_441, marks.count)
        assertEquals(1, marks.ranks[1])
    }

    @Test
    fun theShapeIsJoinedUpBetweenWhatWasMeasured() {
        val relief = TrackRelief(levels = listOf(0f, 1f), coveredMs = 2_000, refrains = emptyList())

        val marks = LensMarks.ofShape(relief, listOf(Refrain(1_000, 2_000)), durationMs = 2_000)

        assertTrue(marks.heights.toList().zipWithNext().all { (a, b) -> b >= a })
        assertEquals((marks.heights.first() + marks.heights.last()) / 2, marks.heights[marks.count / 2], 1e-3f)
        assertFalse(marks.inRefrain.first())
        assertTrue(marks.inRefrain.last())
    }
}
