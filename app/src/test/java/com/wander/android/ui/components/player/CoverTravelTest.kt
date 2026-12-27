package com.wander.android.ui.components.player

import androidx.compose.ui.geometry.Rect
import org.junit.Assert.assertEquals
import org.junit.Test

class CoverTravelTest {
    private var progress = 0f
    private var cornered = 0f
    private val travel = CoverTravel({ progress.coerceIn(0f, 1f) }, { progress }, { cornered }, { 0f })

    private val mini = Rect(8f, 8f, 52f, 52f)
    private val full = Rect(0f, 0f, 412f, 520f)
    private val corner = Rect(24f, 50f, 88f, 114f)

    @Test
    fun `it rests on the strip, at the top and in the corner`() {
        assertEquals(mini, travel.rect(mini, full, corner))
        progress = 1f
        assertEquals(full, travel.rect(mini, full, corner))
        cornered = 1f
        assertEquals(corner, travel.rect(mini, full, corner))
    }

    @Test
    fun `closing the player under the queue takes the cover straight from its corner`() {
        cornered = 1f
        assertEquals(mini, travel.rect(mini, full, corner))
    }

    @Test
    fun `it stays on the strip until the player has been measured`() {
        progress = 0.5f
        assertEquals(mini, travel.rect(mini, full = null, corner))
    }

    @Test
    fun `it runs on past its place as the spring does`() {
        progress = 1.1f
        assertEquals(full.width + (full.width - mini.width) * 0.1f, travel.rect(mini, full, corner).width, 0.01f)
    }

    @Test
    fun `it melts into the page only at the top of the open player`() {
        assertEquals(0f, travel.melt)
        progress = 1f
        assertEquals(1f, travel.melt)
        cornered = 1f
        assertEquals(0f, travel.melt)
    }
}
