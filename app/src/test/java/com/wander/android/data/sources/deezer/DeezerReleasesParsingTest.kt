package com.wander.android.data.sources.deezer

import com.wander.android.data.repository.releases.DeezerArtistFinder
import java.time.LocalDate
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class DeezerReleasesParsingTest {

    @Test
    fun `a record carries the day it came out`() {
        val records = DeezerReleasesApi.parseRecords(
            json(
                """{"data":[{"id":302127,"title":"Discovery","record_type":"album",
                    "release_date":"2001-03-07","cover_big":"https://c"}]}"""
            )
        )
        val discovery = DeezerRecord("302127", "Discovery", "album", LocalDate.of(2001, 3, 7), "https://c")
        assertEquals(listOf(discovery), records)
    }

    @Test
    fun `a record without a readable day is left out rather than dated today`() {
        val records = DeezerReleasesApi.parseRecords(
            json(
                """{"data":[{"id":1,"title":"a","release_date":"0000-00-00"},{"id":2,"title":"b"},
                    {"id":3,"title":"c","release_date":null}]}"""
            )
        )
        assertEquals(emptyList<DeezerRecord>(), records)
    }

    @Test
    fun `recording codes are read where there are any`() {
        val tracks = json("""{"data":[{"id":1,"isrc":"GBDUW0000059"},{"id":2,"isrc":""},{"id":3}]}""")
        assertEquals(listOf("GBDUW0000059"), DeezerReleasesApi.parseCodes(tracks))
    }

    @Test
    fun `only an artist of the same name is a match, the best known first`() {
        val found = DeezerReleasesApi.parseArtists(
            json(
                """{"data":[{"id":1,"name":"Dominic Fike","nb_fan":900},{"id":2,"name":"SOMI","nb_fan":10},
                    {"id":3,"name":"Somi","nb_fan":400},{"id":4,"name":"Jeon Somi","nb_fan":800}]}"""
            )
        )
        assertEquals(listOf("3", "2"), DeezerArtistFinder.namesakes(found, "Somi").map { it.id })
        assertEquals(emptyList<DeezerArtistMatch>(), DeezerArtistFinder.namesakes(found, "Nobody"))
    }

    private fun json(text: String) = Json.parseToJsonElement(text)
}
