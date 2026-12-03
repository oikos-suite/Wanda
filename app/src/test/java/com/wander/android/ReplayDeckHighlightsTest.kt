package com.wander.android

import com.wander.android.data.replay.ReplayArtistCard
import com.wander.android.data.replay.ReplayEntry
import com.wander.android.data.replay.ReplayFirstPlay
import com.wander.android.data.replay.ReplayHighlights
import com.wander.android.data.replay.ReplayReport
import com.wander.android.data.replay.ReplayTrackStory
import com.wander.android.ui.screens.replay.ReplayCard
import com.wander.android.ui.screens.replay.buildReplayDeck
import com.wander.android.ui.screens.replay.quizOptions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The richer cards: built from the highlights when a report has them, the older cards otherwise. */
class ReplayDeckHighlightsTest {

    private fun story(title: String, plays: Long) =
        ReplayTrackStory(title, "Justice", plays, plays * 4, discoveredMillis = 0L, longestStreakDays = 3)

    private fun report(highlights: ReplayHighlights?, tracks: Int = 1) = ReplayReport(
        year = 2026,
        isFleetWide = true,
        totalMinutes = 4_000,
        totalPlays = 100,
        topArtists = listOf(ReplayEntry("Justice", 40)),
        topTracks = List(tracks) { ReplayEntry("Song $it — Justice", 20L - it) },
        topAlbums = emptyList(),
        topGenres = emptyList(),
        topHourLocal = 21,
        longestStreakDays = 9,
        activeDaysCount = 200,
        newArtistsCount = 0,
        totalArtists = 120,
        byMonth = List(12) { 5L },
        byHour = List(24) { 2L },
        byDevice = emptyList(),
        highlights = highlights
    )

    private fun highlights(topPlays: Long) = ReplayHighlights(
        firstPlay = ReplayFirstPlay("Neon", "Justice", null, 0L),
        artists = listOf(ReplayArtistCard("Justice", 40, 160, 0L, "Neon", 6)),
        tracks = listOf(story("Neon", topPlays), story("Genesis", 5)),
        totalTracks = 300,
        totalAlbums = 40,
        topArtistByMonth = List(12) { "Justice" },
        topArtistDayShare = 30
    )

    private inline fun <reified T> List<ReplayCard>.has(): Boolean = any { it is T }

    @Test
    fun `highlights bring the first song, the counts, the pack, the quiz and the story`() {
        val deck = buildReplayDeck(report(highlights(topPlays = 20)))

        assertTrue(deck[1] is ReplayCard.FirstSong)
        assertTrue(deck.has<ReplayCard.Teasers>())
        assertTrue(deck.has<ReplayCard.ArtistPack>())
        assertFalse("the pack replaces the list", deck.has<ReplayCard.TopArtists>())
        val quiz = deck.indexOfFirst { it is ReplayCard.SongQuiz }
        assertTrue("the quiz comes right before the story", deck[quiz + 1] is ReplayCard.SongStory)
        assertFalse(deck.has<ReplayCard.TopSong>())
    }

    @Test
    fun `a report without highlights keeps the older cards`() {
        val deck = buildReplayDeck(report(highlights = null))

        assertTrue(deck.has<ReplayCard.TopArtists>())
        assertTrue(deck.has<ReplayCard.TopSong>())
        assertFalse(deck.has<ReplayCard.FirstSong>() || deck.has<ReplayCard.Teasers>())
    }

    @Test
    fun `a number one played a handful of times gets no quiz`() {
        val deck = buildReplayDeck(report(highlights(topPlays = 3)))

        assertFalse(deck.has<ReplayCard.SongQuiz>())
        assertTrue(deck.has<ReplayCard.SongStory>())
    }

    @Test
    fun `the receipt needs five songs and stops at twenty`() {
        assertFalse(buildReplayDeck(report(null, tracks = 4)).has<ReplayCard.Receipt>())
        val receipt = buildReplayDeck(report(null, tracks = 25)).filterIsInstance<ReplayCard.Receipt>().single()
        assertEquals(20, receipt.tracks.size)
    }

    @Test
    fun `the quiz offers the true count and two distinct others`() {
        for (plays in 6L..200L) {
            val options = quizOptions(plays)
            assertEquals(3, options.toSet().size)
            assertTrue(plays in options)
        }
    }
}
