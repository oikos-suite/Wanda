package com.wander.android.ui.screens.search.living

import androidx.compose.ui.unit.Density
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LivingPlacesTest {
    private val places = LivingPlaces(Density(2f), width = 700f)

    @Test
    fun onlyTheBestMatchIsLargeAndItTakesTheWholeWidth() {
        assertTrue(places[0].isBest)
        assertEquals(700f, places[0].cover.width, 0f)
        assertTrue((1..3).none { places[it].isBest })
    }

    @Test
    fun rowsFollowTheCardWithoutTouchingAndTheHeightHoldsThemAll() {
        val covers = (0..3).map { places[it].cover }

        assertTrue(covers.zipWithNext().all { (above, below) -> below.top > above.bottom })
        assertEquals(covers[3].bottom, places.heightOf(4), 0.5f)
        assertEquals(0f, places.heightOf(0), 0f)
    }

    @Test
    fun largeSystemTextMakesRowsTallerThanTheirCovers() {
        val large = LivingPlaces(Density(2f, fontScale = 2f), width = 700f)

        assertTrue(large.rowHeight > places.rowHeight)
        assertTrue(large[2].cover.top - large[1].cover.top > large.rowHeight)
        assertEquals(places[1].cover.height, large[1].cover.height, 0f)
    }
}
