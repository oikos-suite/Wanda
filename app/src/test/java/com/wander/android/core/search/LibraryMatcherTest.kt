package com.wander.android.core.search

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryMatcherTest {

    private fun track(id: String, title: String, artist: String, album: String? = null, plays: Int = 0) = SearchEntry(
        id = id,
        rank = plays,
        fields = listOf(
            SearchField(title, LibraryMatcher.NAME_WEIGHT),
            SearchField(artist, LibraryMatcher.CREDIT_WEIGHT),
            SearchField(album, LibraryMatcher.RECORD_WEIGHT)
        )
    )

    private val library = listOf(
        track("halo", "Halo", "Beyoncé", "I Am... Sasha Fierce"),
        track("omt", "One More Time", "Daft Punk", "Discovery"),
        track("creep", "Creep", "Radiohead", "Pablo Honey"),
        track("tnt", "T.N.T.", "AC/DC", "High Voltage"),
        track("one", "One", "Metallica", "...And Justice for All", plays = 3),
        track("onemore", "One More Night", "Maroon 5", "Overexposed"),
        track("strasse", "Große Straße", "Kraftwerk")
    )

    private fun find(query: String) = LibraryMatcher.search(library, SearchQuery(query), 10)

    @Test
    fun accentsAreIgnored() {
        assertEquals(listOf("halo"), find("beyonce"))
        assertEquals(listOf("strasse"), find("grosse strasse"))
    }

    @Test
    fun wordsMaySpreadOverFields() {
        assertEquals(listOf("omt"), find("daft one more"))
    }

    @Test
    fun aTypoIsForgiven() {
        assertEquals(listOf("creep"), find("radiohed"))
        assertEquals(listOf("halo"), find("beyonec"))
    }

    @Test
    fun shortWordsAreNotGuessed() {
        assertTrue(find("cep").isEmpty())
    }

    @Test
    fun punctuationIsIgnored() {
        assertEquals(listOf("tnt"), find("acdc"))
        assertEquals(listOf("tnt"), find("ac dc"))
        assertEquals(listOf("tnt"), find("tnt"))
    }

    @Test
    fun theTitleItselfComesFirst() {
        assertEquals("one", find("one").first())
        assertEquals(listOf("omt", "onemore"), find("one more").take(2))
    }

    @Test
    fun startsOfWordsCountWhileTyping() {
        assertEquals(listOf("omt"), find("daft on"))
    }

    @Test
    fun editsStopAtTheLimit() {
        val scratch = EditScratch()
        assertTrue(scratch.withinEdits("radiohed", "radiohead", 1))
        assertTrue(scratch.withinEdits("baeyonce", "beyonce", 2))
        assertTrue(scratch.withinEdits("beyocne", "beyonce", 1))
        assertFalse(scratch.withinEdits("metal", "radiohead", 2))
        assertTrue(scratch.withinEdits("creep", "the creep song", 4, 9, 0))
    }
}
