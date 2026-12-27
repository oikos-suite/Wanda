package com.wander.android.ui.bar

import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

class BarMotionTest {
    private val music = mutableFloatStateOf(1f)
    private val present = mutableFloatStateOf(1f)
    private val typing = mutableFloatStateOf(0f)
    private var navigationBar = 24.dp
    private var keyboard = 0.dp
    private val bar = BarMotion(music, present, typing, { navigationBar }, { keyboard })

    private fun assertSame(expected: Dp, actual: Dp) = assertEquals(expected.value, actual.value, 0.01f)

    @Test
    fun `the docked player stays at the top of the glass while the music comes and goes`() {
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
    fun `it stands over the keyboard for its own field, and for no other`() {
        keyboard = 300.dp
        assertSame(24.dp, bar.ground)
        typing.floatValue = 1f
        assertSame(308.dp, bar.ground)
    }

    @Test
    fun `it keeps off the window's foot where the phone has no navigation bar`() {
        navigationBar = 0.dp
        assertSame(12.dp, bar.ground)
    }

    @Test
    fun `a page leaves room for the bar as it is on that page`() {
        val needs = BarNeeds(hasChrome = true, hasMusic = true, isTyping = false)
        assertSame(136.dp, needs.covers(24.dp))
        assertSame(80.dp, needs.copy(hasMusic = false).covers(24.dp))
        assertSame(24.dp, needs.copy(hasChrome = false).covers(24.dp))
    }
}
