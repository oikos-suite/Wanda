package com.wander.android

import com.wander.android.core.database.dao.PlayedTrack
import com.wander.android.data.replay.ReplayComputer
import com.wander.android.data.replay.ReplayHighlights
import com.wander.android.data.replay.ReplayHighlightsComputer
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The local half of Replay's highlights. Mirrors Agro's `src/stats_wrapped/highlights/tests.rs`
 * case for case: when one side's rules change, both sets change together.
 */
class ReplayHighlightsComputerTest {

    private fun play(artist: String, title: String, at: String) = PlayedTrack(
        playedAt = millis(at),
        trackId = "$artist:$title",
        title = title,
        artist = artist,
        album = "$artist LP",
        artworkUrl = null,
        durationMs = 240_000L,
        genre = null
    )

    private fun millis(at: String) = OffsetDateTime.parse(at).toInstant().toEpochMilli()

    /** Splits the plays the way the repository does: the year's, and the first play before it. */
    private fun highlights(plays: List<PlayedTrack>, zone: ZoneId = ZoneOffset.UTC): ReplayHighlights {
        val start = java.time.LocalDate.of(YEAR, 1, 1).atStartOfDay(zone).toInstant().toEpochMilli()
        val (before, during) = plays.partition { it.playedAt < start }
        val report = ReplayComputer.compute(YEAR, during, emptySet(), zone, generatedAtMillis = 0L)
        val discovered = before.groupBy { "${it.title}${ReplayComputer.NAME_SEPARATOR}${it.artist}" }
            .mapValues { (_, earlier) -> earlier.minOf { it.playedAt } }
        return ReplayHighlightsComputer.compute(during, discovered, zone, report.topArtists, report.topTracks)
    }

    @Test
    fun `the first track is the first of the year on the listener clock`() {
        val plays = listOf(
            play("Old", "Last of 2025", "2025-12-31T22:30:00+00:00"),
            play("Justice", "Neon", "2026-01-01T00:14:00+01:00"),
            play("Justice", "Generator", "2026-03-01T12:00:00+01:00")
        )
        val first = highlights(plays, ZoneOffset.ofHours(1)).firstPlay!!
        assertEquals("Neon", first.title)
        assertEquals(millis("2026-01-01T00:14:00+01:00"), first.playedAtMillis)
    }

    @Test
    fun `each top artist card has minutes its top track and peak month`() {
        val plays = listOf(
            play("Justice", "Neon", "2026-01-02T10:00:00+00:00"),
            play("Justice", "Neon", "2026-06-02T10:00:00+00:00"),
            play("Justice", "Neon", "2026-06-03T10:00:00+00:00"),
            play("Justice", "Genesis", "2026-06-04T10:00:00+00:00"),
            play("Clara", "Le reste", "2026-02-01T10:00:00+00:00")
        )
        val cards = highlights(plays).artists
        assertEquals(2, cards.size)
        val justice = cards[0]
        assertEquals("Justice", justice.name)
        assertEquals(4L, justice.plays)
        assertEquals(16L, justice.minutes)
        assertEquals("Neon", justice.topTrack)
        assertEquals(6, justice.peakMonth)
        assertEquals(millis("2026-01-02T10:00:00+00:00"), justice.firstPlayMillis)
    }

    @Test
    fun `a track is discovered when first heard ever and its streak counts days in the year`() {
        val plays = listOf(
            play("Justice", "Neon", "2024-05-01T10:00:00+00:00"),
            play("Justice", "Neon", "2026-03-12T10:00:00+00:00"),
            play("Justice", "Neon", "2026-03-13T10:00:00+00:00"),
            play("Justice", "Neon", "2026-03-14T10:00:00+00:00"),
            play("Justice", "Neon", "2026-04-01T10:00:00+00:00")
        )
        val story = highlights(plays).tracks[0]
        assertEquals("Neon" to "Justice", story.title to story.artist)
        assertEquals(4L, story.plays)
        assertEquals(millis("2024-05-01T10:00:00+00:00"), story.discoveredMillis)
        assertEquals(3, story.longestStreakDays)
    }

    @Test
    fun `a title containing the separator keeps it`() {
        val story = highlights(listOf(play("Air", "Sunset — Reprise", "2026-01-01T10:00:00+00:00"))).tracks[0]
        assertEquals("Sunset — Reprise", story.title)
        assertEquals("Air", story.artist)
    }

    @Test
    fun `months have their leader and silent months have none`() {
        val plays = listOf(
            play("A", "x", "2026-01-01T10:00:00+00:00"),
            play("B", "y", "2026-01-02T10:00:00+00:00"),
            play("B", "y", "2026-01-03T10:00:00+00:00"),
            play("A", "x", "2026-03-01T10:00:00+00:00")
        )
        val months = highlights(plays).topArtistByMonth
        assertEquals(12, months.size)
        assertEquals("B", months[0])
        assertNull(months[1])
        assertEquals("A", months[2])
    }

    @Test
    fun `day share counts days the number one also led`() {
        val plays = listOf(
            play("A", "x", "2026-01-01T10:00:00+00:00"),
            play("A", "x", "2026-01-01T11:00:00+00:00"),
            play("A", "x", "2026-01-02T10:00:00+00:00"),
            play("B", "y", "2026-01-03T10:00:00+00:00"),
            play("B", "y", "2026-01-04T10:00:00+00:00")
        )
        val h = highlights(plays)
        assertEquals(50, h.topArtistDayShare)
        assertEquals(2, h.totalTracks)
        assertEquals(2, h.totalAlbums)
    }

    @Test
    fun `an empty year has no highlights`() {
        val h = highlights(listOf(play("A", "x", "2025-01-01T10:00:00+00:00")))
        assertNull(h.firstPlay)
        assertTrue(h.artists.isEmpty() && h.tracks.isEmpty())
        assertNull(h.topArtistDayShare)
    }

    private companion object {
        const val YEAR = 2026
    }
}
