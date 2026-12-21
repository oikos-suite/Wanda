package com.wander.android.ui.screens.player.lyrics

import androidx.compose.ui.geometry.Rect
import com.wander.android.data.model.LyricWord
import org.junit.Assert.assertEquals
import org.junit.Test

class LyricSheetTest {
    private fun placed(text: String, vararg words: String) =
        placeWords(text, words.mapIndexed { i, word -> LyricWord(word, i * 100L, i * 100L + 100L) })
            .map { text.substring(it.start, it.end) to it.fromMs }

    @Test
    fun `a word sung twice is found twice, in order`() {
        assertEquals(
            listOf("rouge" to 0L, "et" to 100L, "rouge" to 200L),
            placed("rouge et rouge", "rouge", "et", "rouge")
        )
    }

    @Test
    fun `a word that is not in the line is left out without losing the rest`() {
        assertEquals(listOf("un" to 0L, "deux" to 200L), placed("un deux", "un", "trois", "deux"))
    }

    @Test
    fun `the cover leaves from the player's and lands in the corner`() {
        val whole = Rect(0f, 0f, 400f, 520f)
        val corner = Rect(20f, 40f, 76f, 96f)
        assertEquals(whole, coverAt(whole, corner, 0f))
        assertEquals(corner, coverAt(whole, corner, 1f))
        assertEquals(Rect(10f, 20f, 238f, 308f), coverAt(whole, corner, 0.5f))
    }
}
