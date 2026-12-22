package com.wander.android.data.repository

import com.wander.android.data.model.InstantMatch
import com.wander.android.data.model.SourceType
import com.wander.android.data.model.UnifiedAlbum
import com.wander.android.data.model.UnifiedTrack
import org.junit.Assert.assertEquals
import org.junit.Test

class InstantSearchTest {

    private fun records(vararg titles: String) = titles.map {
        InstantMatch.Record(UnifiedAlbum(id = it, source = SourceType.LOCAL, title = it, artist = "artist"))
    }

    private fun songs(vararg titles: String) = titles.map {
        InstantMatch.Song(UnifiedTrack(id = it, source = SourceType.LOCAL, title = it, artist = "artist"))
    }

    private fun picked(query: String, records: List<InstantMatch.Record>, songs: List<InstantMatch.Song>) =
        InstantSearch.pick(query, records, songs).map(InstantMatch::title)

    @Test
    fun aRecordStandsAheadOfASongThatAnswersAsWell() {
        assertEquals(listOf("Celeste", "Cello"), picked("cel", records("Celeste"), songs("Cello")))
    }

    @Test
    fun aSongNamedExactlyThatIsTheBestMatch() {
        assertEquals("Sun", picked("sun", records("Sunrise"), songs("Sun")).first())
    }

    @Test
    fun aNameThatStartsWithItComesBeforeOneThatOnlyHoldsTheWord() {
        assertEquals(listOf("Summer", "Late Summer"), picked("sum", records("Late Summer"), songs("Summer")))
    }

    @Test
    fun songsKeepTheirPlaceWhenManyRecordsMatch() {
        val found = picked("c", records("Ca", "Cb", "Cc", "Cd"), songs("Ce", "Cf", "Cg"))

        assertEquals(listOf("Ca", "Cb", "Ce", "Cf"), found)
    }

    @Test
    fun recordsFillThePlacesNoSongTakes() {
        assertEquals(listOf("Ca", "Cb", "Cc", "Ce"), picked("c", records("Ca", "Cb", "Cc", "Cd"), songs("Ce")))
    }
}
