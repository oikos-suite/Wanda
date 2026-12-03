package com.wander.android.ui.screens.replay

import com.wander.android.data.replay.ReplayReport

// The second set of richer cards: albums, era and the poster.

/** Who and what the year loved: the artists, the status, the songs and the albums. */
internal fun tasteCards(report: ReplayReport, status: ReplayStatus): List<ReplayCard> = buildList {
    report.topArtists.firstOrNull()?.let { top ->
        val minutes = report.highlights?.artists?.firstOrNull { it.name == top.name }?.minutes
        add(ReplayCard.TopArtistReveal(top.name, top.value, minutes))
    }
    artistsCard(report)?.let { add(it) }
    report.topArtists.firstOrNull()?.let { add(ReplayCard.SoundStatus(status, it.name)) }
    addAll(songCards(report))
    albumCrateCard(report)?.let { add(it) }
}

/** The receipt, the poster, and the way to the other years, just before the outro. */
internal fun closingCards(report: ReplayReport, status: ReplayStatus, years: List<Int>): List<ReplayCard> =
    buildList {
        receiptCard(report)?.let { add(it) }
        add(posterCard(report, status))
        if (years.any { it != report.year }) add(ReplayCard.TimeMachine(years, report.year))
    }

/** Three albums at least, or the crate has nothing to flip through. */
internal fun albumCrateCard(report: ReplayReport): ReplayCard.AlbumCrate? =
    report.topAlbums.take(CRATE_MAX).takeIf { it.size >= CRATE_MIN }?.let { ReplayCard.AlbumCrate(it) }

internal fun eraCard(report: ReplayReport): ReplayCard.Era? {
    val median = report.medianReleaseYear ?: return null
    return report.decades.takeIf { it.isNotEmpty() }?.let { ReplayCard.Era(it, median) }
}

internal fun posterCard(report: ReplayReport, status: ReplayStatus) = ReplayCard.Poster(
    year = report.year,
    artists = report.topArtists.take(POSTER_LINES).map { it.name },
    songs = report.topTracks.take(POSTER_LINES).map { splitJoinedName(it.name).first },
    minutes = report.totalMinutes,
    genre = report.topGenres.firstOrNull()?.name,
    status = status
)

private const val CRATE_MIN = 3
private const val CRATE_MAX = 5
private const val POSTER_LINES = 5
