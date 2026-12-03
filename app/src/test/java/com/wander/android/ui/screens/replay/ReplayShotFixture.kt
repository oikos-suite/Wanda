package com.wander.android.ui.screens.replay

import com.wander.android.data.replay.ReplayArtistCard
import com.wander.android.data.replay.ReplayCircle
import com.wander.android.data.replay.ReplayEntry
import com.wander.android.data.replay.ReplayFirstPlay
import com.wander.android.data.replay.ReplayHighlights
import com.wander.android.data.replay.ReplayReport
import com.wander.android.data.replay.ReplayTrackStory

/**
 * A full year for the screenshots: every card has something to show. Made-up names, so the
 * pictures say nothing about anybody's real listening.
 */
internal object ReplayShotFixture {
    private val artists = listOf(
        "Lune Rouge" to 412L, "Les Néons" to 377L, "Marée Haute" to 290L, "Sable" to 244L,
        "Coralie V." to 198L, "Ferraille" to 150L, "Nuit Blanche" to 131L, "Vega" to 120L,
        "Orage" to 96L, "Kilomètre 0" to 88L
    )
    private val songs = listOf(
        "Plein Phare" to "Lune Rouge", "Ciel de Craie" to "Les Néons", "Dernier Métro" to "Marée Haute",
        "Sel" to "Sable", "Velours" to "Coralie V.", "Rouille" to "Ferraille", "Insomnie" to "Nuit Blanche",
        "Orbite" to "Vega", "Grêle" to "Orage", "Départ" to "Kilomètre 0"
    )

    val report = ReplayReport(
        year = 2026,
        isFleetWide = true,
        totalMinutes = 38_412,
        totalPlays = 11_208,
        topArtists = artists.map { (name, plays) -> ReplayEntry(name, plays) },
        topTracks = songs.mapIndexed { i, (title, artist) -> ReplayEntry("$title — $artist", 96L - i * 7) },
        topAlbums = listOf(
            ReplayEntry("Phares — Lune Rouge", 210), ReplayEntry("Électricité — Les Néons", 180),
            ReplayEntry("Écume — Marée Haute", 150), ReplayEntry("Dunes — Sable", 121),
            ReplayEntry("Soie — Coralie V.", 98)
        ),
        topGenres = listOf(
            ReplayEntry("Synthpop", 3_100), ReplayEntry("Indie Rock", 2_400), ReplayEntry("Chanson", 1_900),
            ReplayEntry("House", 1_200), ReplayEntry("Trip Hop", 800)
        ),
        topHourLocal = 22,
        longestStreakDays = 47,
        activeDaysCount = 301,
        newArtistsCount = 64,
        totalArtists = 538,
        byMonth = listOf(700L, 640, 820, 910, 1_020, 980, 1_240, 1_100, 870, 930, 990, 1_008),
        byHour = List(24) { hour -> if (hour in 7..23) 200L + hour * 30 else 40L },
        byDevice = listOf(ReplayEntry("Pixel", 7_400), ReplayEntry("Wander (PC)", 3_808)),
        chartPercentile = 4,
        chartCohortSize = 37,
        circle = ReplayCircle(
            members = listOf("Toi", "Camille", "Sam", "Noé"),
            anthemTitle = "Plein Phare",
            anthemArtist = "Lune Rouge",
            anthemPlays = 240,
            trendsetter = "Camille",
            trendsetterFirsts = 12,
            closestFriend = "Sam",
            closestScore = 78
        ),
        highlights = ReplayHighlights(
            firstPlay = ReplayFirstPlay("Départ", "Kilomètre 0", "Kilomètre 0", JAN_FIRST_00_04),
            artists = artists.take(5).mapIndexed { i, (name, plays) ->
                ReplayArtistCard(name, plays, plays * 4, JAN_FIRST_00_04 + i * WEEK, songs[i].first, i + 2)
            },
            tracks = songs.take(5).mapIndexed { i, (title, artist) ->
                ReplayTrackStory(title, artist, 96L - i * 7, (96L - i * 7) * 4, JAN_FIRST_00_04 + i * WEEK, 12 - i)
            },
            totalTracks = 3_412,
            totalAlbums = 890,
            topArtistByMonth = List(12) { artists[it % 3].first },
            topArtistDayShare = 18
        ),
        decades = listOf(
            ReplayEntry("1980", 40), ReplayEntry("2000", 120), ReplayEntry("2010", 300), ReplayEntry("2020", 420)
        ),
        medianReleaseYear = 2017
    )

    val years = listOf(2026, 2025, 2024, 2023)

    private const val JAN_FIRST_00_04 = 1_767_225_840_000L
    private const val WEEK = 604_800_000L
}
