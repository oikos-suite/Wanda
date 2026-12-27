package com.wander.android.ui.bar

import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BarMotionTest {
    private val fold = mutableFloatStateOf(0f)
    private val music = mutableFloatStateOf(1f)
    private val present = mutableFloatStateOf(1f)
    private var navigationBar = 24.dp
    private var keyboard = 0.dp
    private val bar = BarMotion(fold, music, present, { navigationBar }, { keyboard })

    private fun assertSame(expected: Dp, actual: Dp) = assertEquals(expected.value, actual.value, 0.01f)

    @Test
    fun `the docked player stays at the top of the glass however far it is folded`() {
        for (step in 0..10) {
            fold.floatValue = step / 10f
            assertSame(bar.ground + bar.height, bar.stripGround + BarStripHeight - bar.stripSunk)
        }
    }

    @Test
    fun `it stays there while the music comes and goes`() {
        for (step in 0..10) {
            music.floatValue = step / 10f
            assertSame(bar.ground + bar.height, bar.stripGround + BarStripHeight - bar.stripSunk)
        }
    }

    @Test
    fun `a page without the bar has it wholly under the window`() {
        present.floatValue = 0f
        assertSame(bar.height + bar.ground, bar.sunk)
        assertSame(24.dp, bar.covered)
    }

    @Test
    fun `it stands over the keyboard with its field out, and leaves it once folded`() {
        keyboard = 300.dp
        assertSame(308.dp, bar.ground)
        fold.floatValue = 1f
        assertSame(24.dp, bar.ground)
    }

    @Test
    fun `it keeps off the window's foot where the phone has no navigation bar`() {
        navigationBar = 0.dp
        assertSame(12.dp, bar.ground)
    }

    @Test
    fun `it folds as a page is read, but never to nothing`() {
        val reading = BarNeeds(hasChrome = true, hasTabs = true, hasMusic = true, isReading = true)
        assertTrue(reading.isFolded)
        assertFalse(reading.copy(hasMusic = false).isFolded)
        assertTrue(reading.copy(hasTabs = false, isReading = false).isFolded)
        assertFalse(reading.copy(hasTabs = false, hasMusic = false).isPresent)
    }

    @Test
    fun `reading does not change the room a page leaves for it`() {
        val still = BarNeeds(hasChrome = true, hasTabs = true, hasMusic = true, isReading = false)
        assertSame(148.dp, still.covers(24.dp))
        assertSame(148.dp, still.copy(isReading = true).covers(24.dp))
        assertSame(84.dp, still.copy(hasTabs = false).covers(24.dp))
        assertSame(24.dp, still.copy(hasChrome = false).covers(24.dp))
    }
}
