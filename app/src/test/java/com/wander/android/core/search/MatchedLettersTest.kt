package com.wander.android.core.search

import org.junit.Assert.assertEquals
import org.junit.Test

class MatchedLettersTest {

    private fun lit(text: String, query: String) = matchedLetters(text, query).map { text.substring(it) }

    @Test
    fun theStartOfAWordIsLitBeforeTheSameLettersInsideAnother() {
        assertEquals(listOf(8..9), matchedLetters("Resound Sound", "so"))
    }

    @Test
    fun lettersInsideAWordAreLitWhenNoWordStartsWithThem() {
        assertEquals(listOf("light"), lit("Daylight", "light"))
    }

    @Test
    fun accentsAndPunctuationStayInTheLitLetters() {
        assertEquals(listOf("Été"), lit("L’Été indien", "ete"))
        assertEquals(listOf("Beyoncé"), lit("Beyoncé", "beyonce"))
    }

    @Test
    fun aLetterWrittenAsTwoIsLitWhole() {
        assertEquals(listOf("Straß"), lit("Straße", "strass"))
    }

    @Test
    fun eachWordOfTheQueryIsLit() {
        assertEquals(listOf("More", "One"), lit("One More Time", "more one"))
    }

    @Test
    fun aWordFoundOnlyThroughATypoLightsNothing() {
        assertEquals(emptyList<String>(), lit("Radiohead", "radiohed"))
    }
}
