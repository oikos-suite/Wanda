package com.wander.android.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Where the arc's shapes fall around the thumb, and which one is under the finger. */
class TrackMenuArcPlanTest {

    private val measures = ArcMeasures(radius = 176f, button = 56f, gap = 10f, margin = 12f, labelRoom = 48f)

    @Test
    fun theArcOpensOverTheRowAroundTheThumb() {
        val plan = plan(5, Rect(0f, 1_000f, 1_080f, 1_140f), touchX = 540f)

        assertFalse(plan.below)
        assertEquals(5, plan.centers.size)
        // Symmetric about the thumb, highest in the middle, every shape above the row.
        assertEquals(540f, plan.centers[2].x, DELTA)
        assertEquals(540f - plan.centers[0].x, plan.centers[4].x - 540f, DELTA)
        assertTrue(plan.centers.all { it.y + measures.button / 2 < 1_000f })
        assertTrue(plan.centers.zipWithNext().all { (a, b) -> a.x < b.x })
        assertTrue(plan.centers[2].y < plan.centers[1].y && plan.centers[1].y < plan.centers[0].y)
    }

    @Test
    fun theArcHugsTheRow() {
        val plan = plan(5, Rect(0f, 1_000f, 1_080f, 1_140f), touchX = 540f)

        // The ends sit a gap off the row, and the middle rises less than one shape above them.
        assertEquals(1_000f - 10f - 28f, plan.centers[0].y, DELTA)
        assertEquals(1_000f - 10f - 28f, plan.centers[4].y, DELTA)
        assertTrue(plan.centers[0].y - plan.centers[2].y < measures.button)
        // Neighbours stay clear of each other.
        assertTrue(plan.centers.zipWithNext().all { (a, b) -> (b - a).getDistance() >= measures.button })
    }

    @Test
    fun nearTheTopItOpensUnderTheRow() {
        val plan = plan(4, Rect(0f, 120f, 1_080f, 260f), touchX = 540f)

        assertTrue(plan.below)
        assertTrue(plan.centers.all { it.y > 260f })
        assertTrue(plan.label.y > plan.centers.maxOf { it.y })
    }

    @Test
    fun nearAnEdgeItStaysOnScreen() {
        val plan = plan(5, Rect(0f, 1_000f, 1_080f, 1_140f), touchX = 10f)

        assertTrue(plan.centers.all { it.x - measures.button / 2 >= measures.margin - DELTA })
    }

    @Test
    fun theShapeUnderTheFingerIsTheNearestWithinReach() {
        val plan = plan(3, Rect(0f, 1_000f, 1_080f, 1_140f), touchX = 540f)

        assertEquals(1, plan.shapeAt(plan.centers[1] + Offset(10f, 5f), reach = 40f))
        assertNull(plan.shapeAt(Offset(540f, 1_070f), reach = 40f))
    }

    @Test
    fun theFingerLeavesTheArcBehindPastItsFarthestShape() {
        val touch = Offset(540f, 1_070f)
        val plan = plan(5, Rect(0f, 1_000f, 1_080f, 1_140f), touchX = 540f)
        val reach = plan.reach(touch, button = 56f, away = 48f)

        assertFalse(reach.leftBehind(plan.centers[2] - touch))
        assertTrue(reach.leftBehind(Offset(0f, 60f)))
    }

    private fun plan(count: Int, row: Rect, touchX: Float) =
        planArc(count, row, touchX, width = 1_080f, ceiling = 80f, m = measures)

    private companion object {
        const val DELTA = 0.01f
    }
}
