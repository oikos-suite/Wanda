package com.wander.android.ui.bar

import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.wander.android.ui.navigation.DockRowHeight
import org.junit.Assert.assertEquals
import org.junit.Test

class BarMotionTest {
    private val music = mutableFloatStateOf(1f)
    private val dock = mutableFloatStateOf(1f)
    private val present = mutableFloatStateOf(1f)
    private val typing = mutableFloatStateOf(0f)
    private var keyboard = 0.dp
    private val bar = BarMotion(music, dock, present, typing, { 24.dp }, { keyboard })

    private fun assertSame(expected: Dp, actual: Dp) = assertEquals(expected.value, actual.value, 0.01f)

    @Test
    fun `the player stands a gap over the dock, and takes its place once it is gone`() {
        assertSame(bar.ground + DockRowHeight + BarGap, bar.stripGround)
        dock.floatValue = 0f
        assertSame(bar.ground, bar.stripGround)
    }

    @Test
    fun `a page with neither has both wholly under the window`() {
        present.floatValue = 0f
        assertSame(DockRowHeight + bar.ground, bar.dockSunk)
        assertSame(BarStripHeight + bar.stripGround, bar.stripSunk)
        assertSame(29.dp, bar.covered)
    }

    @Test
    fun `they stand over the keyboard for the dock's own field, and for no other`() {
        keyboard = 300.dp
        assertSame(29.dp, bar.ground)
        typing.floatValue = 1f
        assertSame(305.dp, bar.ground)
    }

    @Test
    fun `a page leaves room for what stands on it, and does not shift as the dock steps aside`() {
        val needs = BarNeeds(hasChrome = true, hasDock = true, isDockAway = false, hasMusic = true, isTyping = false)
        assertSame(bar.covered, needs.covers(24.dp))
        assertSame(bar.covered, needs.copy(isDockAway = true).covers(24.dp))
        assertSame(93.dp, needs.copy(hasDock = false).covers(24.dp))
        assertSame(109.dp, needs.copy(hasMusic = false).covers(24.dp))
        assertSame(29.dp, needs.copy(hasDock = false, hasChrome = false).covers(24.dp))
    }
}
