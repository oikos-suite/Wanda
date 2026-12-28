package com.wander.android.data.repository

import com.wander.android.data.model.InstantAnswer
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

    private fun artist(name: String) = InstantMatch.Artist(name, artistId = null, songs = 3)

    private fun picked(
        query: String,
        records: List<InstantMatch.Record>,
        songs: List<InstantMatch.Song>,
        artist: InstantMatch.Artist? = null
    ) = InstantSearch.pick(query, artist, records, songs)

    private fun titles(answer: InstantAnswer) = answer.matches.map(InstantMatch::title)

    @Test
    fun aRecordStandsAheadOfASongThatAnswersAsWell() {
        assertEquals(listOf("Celeste", "Cello"), titles(picked("cel", records("Celeste"), songs("Cello"))))
    }

    @Test
    fun anArtistStandsAheadOfARecordThatAnswersAsWell() {
        val found = picked("cel", records("Celeste"), songs("Cello"), artist("Celia"))

        assertEquals(listOf("Celia", "Cello"), titles(found))
        assertEquals(listOf("Celeste"), found.records.map { it.title })
    }

    @Test
    fun aSongNamedExactlyThatIsTheBestMatch() {
        val found = picked("sun", records("Sunrise"), songs("Sunday", "Sun"), artist("Sunny"))

        assertEquals(listOf("Sun", "Sunday"), titles(found))
    }

    @Test
    fun aNameThatStartsWithItComesBeforeOneThatOnlyHoldsTheWord() {
        assertEquals("Summer", titles(picked("sum", records("Late Summer"), songs("Summer"))).first())
    }

    @Test
    fun onlySongsFollowTheBestAnswerAndTheOtherRecordsAreKeptApart() {
        val found = picked("c", records("Ca", "Cb", "Cc"), songs("Cd", "Ce", "Cf", "Cg"))

        assertEquals(listOf("Ca", "Cd", "Ce", "Cf"), titles(found))
        assertEquals(listOf("Cb", "Cc"), found.records.map { it.title })
    }

    @Test
    fun nothingFoundIsNoAnswer() {
        assertEquals(InstantAnswer("c"), picked("c", records(), songs()))
    }
}
