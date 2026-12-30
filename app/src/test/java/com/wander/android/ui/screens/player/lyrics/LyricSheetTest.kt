package com.wander.android.ui.screens.player.lyrics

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
    fun `a word goes where it says it is, not where its letters are first found`() {
        val words = listOf(LyricWord("love", 0, 100, at = 5), LyricWord("me", 100, 200, at = 10))
        assertEquals(listOf(5 to 9, 10 to 12), placeWords("love love me", words).map { it.start to it.end })
    }

    @Test
    fun `syllables of one word follow each other`() {
        assertEquals(listOf("lo" to 0L, "lo" to 100L, "la" to 200L), placed("lolo la", "lo", "lo", "la"))
    }

    @Test
    fun `the syllables of a word are lifted as that word, and only those`() {
        assertEquals(listOf("lola", "lola", "la"), whole("lola la", "lo", "la", "la"))
        assertEquals(listOf(0L to 200L, 0L to 200L, 200L to 300L), wholeTimes("lola la", "lo", "la", "la"))
        assertEquals(listOf("눈을", "눈을", "뜬"), whole("눈을 뜬", "눈", "을", "뜬"))
    }

    @Test
    fun `where words are written without spaces, each piece is its own`() {
        assertEquals(listOf("君", "の", "名"), whole("君の名", "君", "の", "名"))
    }

    private fun wholeWords(text: String, words: Array<out String>) = writtenWords(
        text,
        placeWords(text, words.mapIndexed { i, word -> LyricWord(word, i * 100L, i * 100L + 100L) })
    )

    private fun whole(text: String, vararg words: String) =
        wholeWords(text, words).map { text.substring(it.start, it.end) }

    private fun wholeTimes(text: String, vararg words: String) = wholeWords(text, words).map { it.fromMs to it.toMs }
}
