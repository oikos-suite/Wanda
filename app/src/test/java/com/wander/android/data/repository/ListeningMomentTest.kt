package com.wander.android.data.repository

import com.wander.android.core.database.dao.PastPlay
import com.wander.android.core.database.entity.TrackEntity
import com.wander.android.data.model.PastStep
import com.wander.android.data.model.SourceType
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** How far each step of Home's pull reaches back, and what a moment there is made of. */
class ListeningMomentTest {

    @Test
    fun stepsAreCalendarStepsAtTheSameTimeOfDay() {
        val now = ZonedDateTime.of(2026, 3, 3, 21, 40, 0, 0, PARIS)
        val reached = PastStep.entries.map { it.from(now) }
        assertEquals(
            listOf(
                ZonedDateTime.of(2026, 3, 2, 21, 40, 0, 0, PARIS),
                ZonedDateTime.of(2026, 2, 24, 21, 40, 0, 0, PARIS),
                ZonedDateTime.of(2026, 2, 3, 21, 40, 0, 0, PARIS),
                ZonedDateTime.of(2025, 3, 3, 21, 40, 0, 0, PARIS)
            ),
            reached
        )
    }

    @Test
    fun yesterdayAcrossTheClockChangeIsTheSameWallClockTime() {
        // Clocks went forward in Paris early on 29 March 2026: 24 hours back would be 20:00.
        val now = ZonedDateTime.of(2026, 3, 29, 21, 0, 0, 0, PARIS)
        assertEquals(ZonedDateTime.of(2026, 3, 28, 21, 0, 0, 0, PARIS), PastStep.YESTERDAY.from(now))
    }

    @Test
    fun theTrackPlayedMostIsTheLoopWhenItRepeated() {
        val moment = momentOf(PastStep.WEEK, AT, listOf(play("1", 1), play("2", 3), play("3", 2)))
        assertEquals(listOf("Track 1", "Track 2", "Track 3"), moment.tracks.map { it.title })
        assertEquals("Track 2", moment.loop?.track?.title)
        assertEquals(3, moment.loop?.times)
    }

    @Test
    fun noLoopWhenNothingPlayedTwice() {
        assertNull(momentOf(PastStep.WEEK, AT, listOf(play("1", 1), play("2", 1))).loop)
    }

    @Test
    fun nothingPlayedIsAnEmptyMoment() {
        val moment = momentOf(PastStep.YEAR, AT, emptyList())
        assertEquals(emptyList<Any>(), moment.tracks)
        assertNull(moment.loop)
        assertEquals(AT, moment.atMs)
    }

    private fun play(id: String, times: Int) = PastPlay(track(id), timesPlayed = times, firstPlayedAt = AT)

    private fun track(id: String) = TrackEntity(
        id = "navidrome:$id",
        sourceTrackId = id,
        source = SourceType.NAVIDROME,
        title = "Track $id",
        artist = "Artist",
        album = "Album",
        albumId = "navidrome:Album",
        artistId = null,
        durationMs = 1_000,
        artworkUrl = null,
        streamUri = null,
        trackNumber = null,
        discNumber = null,
        year = null,
        genre = null,
        bitRateKbps = null,
        format = null,
        isLive = false,
        isEpisode = false
    )

    private companion object {
        val PARIS: ZoneId = ZoneId.of("Europe/Paris")
        const val AT = 1_000_000L
    }
}
