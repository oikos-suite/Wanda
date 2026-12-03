package com.wander.android

import com.wander.android.data.replay.ReplayCircle
import com.wander.android.data.replay.ReplayEntry
import com.wander.android.data.replay.ReplayReport
import com.wander.android.ui.screens.replay.ReplayCard
import com.wander.android.ui.screens.replay.buildReplayDeck
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * What the story shows, and — mostly — what it refuses to show.
 *
 * The rule every case here is an instance of: a card exists only when there is something behind it.
 * A shorter recap is the correct answer for a sparse year; a padded one would be inventing numbers.
 */
class ReplayDeckTest {

    private fun report(
        plays: Long = 100,
        topArtists: List<ReplayEntry> = listOf(ReplayEntry("Aphex Twin", 40)),
        topTracks: List<ReplayEntry> = listOf(ReplayEntry("Xtal — Aphex Twin", 12)),
        topGenres: List<ReplayEntry> = listOf(ReplayEntry("Ambient", 30)),
        byMonth: List<Long> = List(12) { 5L },
        byHour: List<Long> = List(24) { 2L },
        topHourLocal: Int? = 21,
        longestStreakDays: Int = 9,
        newArtistsCount: Int = 7,
        byDevice: List<ReplayEntry> = emptyList(),
        chartPercentile: Int? = null,
        circle: ReplayCircle? = null,
        isFleetWide: Boolean = false
    ) = ReplayReport(
        year = 2026,
        isFleetWide = isFleetWide,
        totalMinutes = 4_000,
        totalPlays = plays,
        topArtists = topArtists,
        topTracks = topTracks,
        topAlbums = emptyList(),
        topGenres = topGenres,
        topHourLocal = topHourLocal,
        longestStreakDays = longestStreakDays,
        activeDaysCount = 200,
        newArtistsCount = newArtistsCount,
        totalArtists = 120,
        byMonth = byMonth,
        byHour = byHour,
        byDevice = byDevice,
        chartPercentile = chartPercentile,
        circle = circle
    )

    private fun circle(members: List<String>) = ReplayCircle(
        members = members,
        anthemTitle = "Windowlicker",
        anthemArtist = "Aphex Twin",
        anthemPlays = 30,
        trendsetter = "beta",
        trendsetterFirsts = 4,
        closestFriend = "beta",
        closestScore = 71
    )

    private inline fun <reified T> List<ReplayCard>.has(): Boolean = any { it is T }

    private val five = listOf("A", "B", "C", "D", "E")

    @Test
    fun `a full year is at most twelve cards, intro first and outro last`() {
        val deck = buildReplayDeck(
            report(
                topArtists = five.map { ReplayEntry(it, 10) },
                topTracks = five.map { ReplayEntry("$it — $it", 10) },
                chartPercentile = 4,
                circle = circle(listOf("me", "beta"))
            ).copy(decades = listOf(ReplayEntry("2010", 30)), medianReleaseYear = 2014)
        )

        assertTrue(deck.size <= 12)
        assertTrue(deck.first() is ReplayCard.Intro)
        assertTrue(deck.last() is ReplayCard.Outro)
        listOf(
            deck.has<ReplayCard.Minutes>(), deck.has<ReplayCard.TopArtistReveal>(), deck.has<ReplayCard.TopArtists>(),
            deck.has<ReplayCard.TopSongs>(), deck.has<ReplayCard.TopSong>(), deck.has<ReplayCard.Genres>(),
            deck.has<ReplayCard.Era>(), deck.has<ReplayCard.Circle>(), deck.has<ReplayCard.Receipt>(),
            deck.has<ReplayCard.Poster>()
        ).forEach { assertTrue(it) }
    }

    @Test
    fun `the minutes carry the server standing only when there is one`() {
        val none = buildReplayDeck(report()).filterIsInstance<ReplayCard.Minutes>().single()
        assertEquals(null, none.percentile)
        // Zero is a real answer for the busiest listener, and is still shown.
        val top = buildReplayDeck(report(chartPercentile = 0)).filterIsInstance<ReplayCard.Minutes>().single()
        assertEquals(0, top.percentile)
    }

    @Test
    fun `a circle of one is not a circle card`() {
        assertFalse(buildReplayDeck(report(circle = circle(listOf("me")))).has<ReplayCard.Circle>())
        assertTrue(buildReplayDeck(report(circle = circle(listOf("me", "beta")))).has<ReplayCard.Circle>())
    }

    /** One artist or one song is not a ranking, and a library with no genre tags has no genres. */
    @Test
    fun `absent sources drop their own card and nothing else`() {
        val deck = buildReplayDeck(report(topGenres = emptyList()))

        assertFalse(deck.has<ReplayCard.Genres>())
        assertFalse(deck.has<ReplayCard.TopArtists>())
        assertFalse(deck.has<ReplayCard.TopSongs>())
        assertFalse("no dated songs, no era", deck.has<ReplayCard.Era>())
        assertFalse("a receipt needs five songs", deck.has<ReplayCard.Receipt>())
        assertTrue(deck.has<ReplayCard.Minutes>())
        assertTrue(deck.has<ReplayCard.TopArtistReveal>())
        assertTrue(deck.has<ReplayCard.TopSong>())
    }

    /** A year with nothing in it says so once, rather than eleven times with zeros. */
    @Test
    fun `an empty year is two cards`() {
        val deck = buildReplayDeck(report(plays = 0))

        assertEquals(2, deck.size)
        assertTrue(deck.first() is ReplayCard.Silence)
        assertTrue(deck.last() is ReplayCard.Outro)
    }

    @Test
    fun `the top song is split back into a title and an artist`() {
        val deck = buildReplayDeck(report(topTracks = listOf(ReplayEntry("Sunset — Reprise — Boards of Canada", 9))))
        val song = deck.filterIsInstance<ReplayCard.TopSong>().single()

        assertEquals("Sunset — Reprise", song.title)
        assertEquals("Boards of Canada", song.artist)
    }

    @Test
    fun `the receipt stops at twenty songs`() {
        val tracks = List(25) { ReplayEntry("Song $it — Artist", 25L - it) }
        val receipt = buildReplayDeck(report(topTracks = tracks)).filterIsInstance<ReplayCard.Receipt>().single()
        assertEquals(20, receipt.tracks.size)
    }
}
