package com.wander.android.ui.screens.home.deck

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Where the cards of Home's stack go, on a phone 411 × 914 dp with a 48 dp status bar. */
class DeckGeometryTest {
    private val geometry = DeckGeometry(width = 411f, height = 914f, inset = 48f, restTop = 152f)

    @Test
    fun `the stack goes round`() {
        assertEquals(0f, depthOf(0, 5, 0f), EXACT)
        assertEquals(4f, depthOf(4, 5, 0f), EXACT)
        // Half turned: the first card is half gone, the second half way to the front.
        assertEquals(-0.5f, depthOf(0, 5, 0.5f), EXACT)
        assertEquals(0.5f, depthOf(1, 5, 0.5f), EXACT)
        assertEquals(0f, depthOf(0, 5, 5f), EXACT)
        assertEquals(0f, depthOf(4, 5, -1f), EXACT)
        assertEquals(4, frontIndex(5, -1f))
    }

    @Test
    fun `a flick never skips a card`() {
        assertEquals(1, settleTurn(from = 0, turn = 0.2f, velocity = 40f))
        assertEquals(-1, settleTurn(from = 0, turn = -0.2f, velocity = -40f))
        assertEquals(0, settleTurn(from = 0, turn = 0.3f, velocity = 0f))
        assertEquals(1, settleTurn(from = 0, turn = 0.6f, velocity = 0f))
    }

    @Test
    fun `a card a little further back is a little higher and smaller`() {
        val poses = List(3) { geometry.pose(it, 5, 0f, 0f) }
        assertTrue(
            poses.zipWithNext().all { (near, far) ->
                far.y < near.y && far.scale < near.scale && far.dim > near.dim
            }
        )
        assertTrue(poses.zipWithNext().all { (near, far) -> far.layer < near.layer })
    }

    /** The front card must land at the back of the stack without a jump. */
    @Test
    fun `turning never makes a visible card jump`() {
        for (count in 2..6) {
            var before = List(count) { geometry.pose(it, count, 0f, 0f) }
            for (step in 1..count * STEPS) {
                val now = List(count) { geometry.pose(it, count, step / STEPS.toFloat(), 0f) }
                before.zip(now).forEachIndexed { index, (old, new) ->
                    assertEquals("card $index of $count fades smoothly at $step", old.alpha, new.alpha, 0.12f)
                    if (old.alpha > 0.1f && new.alpha > 0.1f) {
                        assertEquals("card $index of $count moves smoothly at $step", old.x, new.x, 12f)
                    }
                }
                before = now
            }
        }
    }

    @Test
    fun `folded, the cards sit side by side in the bar`() {
        assertEquals(1f, geometry.fold(10_000f), EXACT)
        val folded = List(5) { geometry.pose(it, 5, 2f, 1f) }
        assertTrue(folded.zipWithNext().all { (left, right) -> right.x > left.x + geometry.widthOf(1f, 0f) })
        assertTrue(folded.all { it.scale == 1f && it.rotation == 0f && it.alpha == 1f })
        assertTrue(folded.all { it.y > geometry.inset && it.y + geometry.heightOf(1f, 0f) < geometry.barBottom })
    }

    @Test
    fun `an open card is the whole page, from the stack and from the bar`() {
        for (fold in listOf(0f, 1f)) {
            val open = geometry.pose(3, 5, 3f, fold, open = 1f)
            assertEquals(0f, open.x, EXACT)
            assertEquals(0f, open.y, EXACT)
            assertEquals(1f, open.scale, EXACT)
            assertEquals(0f, open.corner, EXACT)
            assertEquals(411f, geometry.widthOf(fold, 1f), EXACT)
            assertEquals(914f, geometry.heightOf(fold, 1f), EXACT)
        }
    }

    private companion object {
        const val EXACT = 0.001f
        const val STEPS = 60
    }
}
