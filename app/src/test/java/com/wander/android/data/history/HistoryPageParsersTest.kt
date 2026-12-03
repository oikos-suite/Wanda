package com.wander.android.data.history

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Reading recorded pages from both services, including their quirks. */
class HistoryPageParsersTest {

    private fun json(text: String) = Json.parseToJsonElement(text) as JsonObject

    @Test
    fun `last fm page skips the track playing now and builds the dashboard's id`() {
        val page = HistoryPageParsers.lastFm(
            json(
                """
                {"recenttracks":{"track":[
                  {"artist":{"#text":"Justice"},"name":"Neon","album":{"#text":""},"@attr":{"nowplaying":"true"}},
                  {"artist":{"#text":" Justice "},"name":"Neon","album":{"#text":"Hyperdrama"},"date":{"uts":"1767225600"}},
                  {"artist":{"#text":""},"name":"Nobody","date":{"uts":"1767225000"}}
                ],"@attr":{"page":"1","totalPages":"3"}}}
                """
            ),
            page = 1
        )
        assertEquals(1, page.listens.size)
        assertEquals(1, page.skipped)
        val listen = page.listens.single()
        assertEquals("Justice", listen.artist)
        assertEquals("Hyperdrama", listen.album)
        assertEquals("lastfm:1767225600:Justice|Neon", listen.uid)
        assertEquals(2L, page.next)
    }

    @Test
    fun `last fm page of one is an object, and the last page has no next`() {
        val page = HistoryPageParsers.lastFm(
            json(
                """{"recenttracks":{"track":{"artist":{"#text":"A"},"name":"T","date":{"uts":"10"}},
                "@attr":{"page":"3","totalPages":"3"}}}"""
            ),
            page = 3
        )
        assertEquals(1, page.listens.size)
        assertNull(page.next)
    }

    @Test
    fun `listen brainz page steps back one second past its oldest listen when full`() {
        val listens = (0 until 2).joinToString(",") { i ->
            """{"listened_at":${100 - i},"recording_msid":"m$i",
               "track_metadata":{"artist_name":"A","track_name":"T$i","additional_info":{"duration_ms":180000}}}"""
        }
        val page = HistoryPageParsers.listenBrainz(json("""{"payload":{"listens":[$listens]}}"""), requested = 2)
        assertEquals(listOf("listenbrainz:m0:100", "listenbrainz:m1:99"), page.listens.map { it.uid })
        assertEquals(180_000L, page.listens.first().durationMs)
        assertEquals(100L, page.next)
    }

    @Test
    fun `listen brainz short page is the end, and a listen without an msid falls back to its names`() {
        val page = HistoryPageParsers.listenBrainz(
            json(
                """{"payload":{"listens":[
                {"listened_at":5,"track_metadata":{"artist_name":"A","track_name":"T"}}]}}"""
            ),
            requested = 1000
        )
        assertEquals("listenbrainz:A|T:5", page.listens.single().uid)
        assertNull(page.next)
    }
}
