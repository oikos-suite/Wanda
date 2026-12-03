package com.wander.android

import com.wander.android.data.replay.ReplayEntry
import com.wander.android.data.replay.ReplayEra
import com.wander.android.data.replay.ReplayReport
import com.wander.android.ui.screens.replay.ReplayCard
import com.wander.android.ui.screens.replay.ReplayStatus
import com.wander.android.ui.screens.replay.buildReplayDeck
import com.wander.android.ui.screens.replay.soundStatusOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The status the year is given, the era it is placed in, and the time machine's years. */
class ReplayStatusAndEraTest {

    private fun report(artists: List<Long>, totalArtists: Int = 50, newArtists: Int = 25) = ReplayReport(
        year = 2026,
        isFleetWide = false,
        totalMinutes = 1_000,
        totalPlays = 100,
        topArtists = artists.mapIndexed { index, plays -> ReplayEntry("Artist $index", plays) },
        topTracks = listOf(ReplayEntry("Song — Artist 0", 10)),
        topAlbums = emptyList(),
        topGenres = emptyList(),
        topHourLocal = 20,
        longestStreakDays = 3,
        activeDaysCount = 30,
        newArtistsCount = newArtists,
        totalArtists = totalArtists,
        byMonth = List(12) { 5L },
        byHour = List(24) { 2L },
        byDevice = emptyList()
    )

    @Test
    fun `statuses go from one big love to none`() {
        assertEquals(ReplayStatus.Married, soundStatusOf(report(listOf(40, 5))))
        assertEquals(ReplayStatus.Triangle, soundStatusOf(report(listOf(20, 18))))
        assertEquals(ReplayStatus.Couple, soundStatusOf(report(listOf(20, 5))))
        assertEquals(ReplayStatus.OldFlames, soundStatusOf(report(listOf(8, 5), newArtists = 2)))
        assertEquals(ReplayStatus.Artichoke, soundStatusOf(report(listOf(4, 3), totalArtists = 200, newArtists = 100)))
        assertEquals(ReplayStatus.Single, soundStatusOf(report(listOf(8, 5))))
    }

    @Test
    fun `decades and the median weigh songs by their plays`() {
        val dated = listOf(1994 to 10L, 1999 to 5L, 2004 to 40L, 2011 to 5L, 2023 to 10L)
        assertEquals(
            listOf(ReplayEntry("1990", 15), ReplayEntry("2000", 40), ReplayEntry("2010", 5), ReplayEntry("2020", 10)),
            ReplayEra.decadesOf(dated)
        )
        assertEquals(2004, ReplayEra.medianOf(dated))
    }

    @Test
    fun `too few dated songs make no era`() {
        val dated = listOf(1994 to 10L, 2004 to 40L)
        assertTrue(ReplayEra.decadesOf(dated).isEmpty())
        assertNull(ReplayEra.medianOf(dated))
    }

    @Test
    fun `the time machine needs another year to go to`() {
        val alone = buildReplayDeck(report(listOf(8, 5)), years = listOf(2026))
        assertTrue(alone.none { it is ReplayCard.TimeMachine })
        val more = buildReplayDeck(report(listOf(8, 5)), years = listOf(2026, 2025))
        assertEquals(ReplayCard.Outro::class, more.last()::class)
        assertTrue(more[more.lastIndex - 1] is ReplayCard.TimeMachine)
    }
}
