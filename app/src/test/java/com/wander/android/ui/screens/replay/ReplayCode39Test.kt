package com.wander.android.ui.screens.replay

import org.junit.Assert.assertEquals
import org.junit.Test

/** The receipt's barcode has to scan, so its encoding is checked against Code 39 itself. */
class ReplayCode39Test {
    @Test
    fun foldsTitlesToWhatCode39Knows() {
        assertEquals("CIEL DE CRAIE", ReplayCode39.fold("Ciel de Craie"))
        assertEquals("ETE INDIEN", ReplayCode39.fold("Été indien !"))
        assertEquals("ABCDEFGHIJKLMNOP", ReplayCode39.fold("abcdefghijklmnopqrstuvwxyz"))
    }

    @Test
    fun everyCharacterIsNineElementsWithThreeWide() {
        val widths = ReplayCode39.widths("A1")
        // Start, A, 1, stop: four characters of nine elements, three one-unit gaps between them.
        assertEquals(4 * 9 + 3, widths.size)
        assertEquals(4 * 3, widths.count { it == 3 })
    }

    @Test
    fun startsWithTheStar() {
        // '*' is narrow-wide-narrow-narrow-wide-narrow-wide-narrow-narrow.
        assertEquals(listOf(1, 3, 1, 1, 3, 1, 3, 1, 1), ReplayCode39.widths("").take(9))
    }
}
