package com.wander.android.data.replay

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable

/**
 * The details behind Replay's richer cards: the year's first song, each top artist as a trading
 * card, the number one song's story, and the year's totals.
 *
 * Computed by Agro's `stats_wrapped::highlights` when a server is paired and advertises
 * `replay.highlights`, or by [ReplayHighlightsComputer] from Room otherwise. Null on a report from
 * an older server and on a recap saved before these cards existed: those years simply show the
 * cards they always showed.
 */
@Serializable
@Immutable
data class ReplayHighlights(
    val firstPlay: ReplayFirstPlay?,
    /** Up to five, in the order of the report's top artists. */
    val artists: List<ReplayArtistCard>,
    /** The report's top tracks, in the same order, each with its story. */
    val tracks: List<ReplayTrackStory>,
    val totalTracks: Int,
    val totalAlbums: Int,
    /** The most-played artist of each month, January first; null for a silent month. */
    val topArtistByMonth: List<String?>,
    /** Of the days with a play, the percentage the number one artist also led. */
    val topArtistDayShare: Int?
)

/** The first play of the year. */
@Serializable
@Immutable
data class ReplayFirstPlay(
    val title: String,
    val artist: String,
    val album: String?,
    val playedAtMillis: Long
)

/** One top artist, as much as a trading card shows. */
@Serializable
@Immutable
data class ReplayArtistCard(
    val name: String,
    val plays: Long,
    val minutes: Long,
    /** The artist's first play of the year. */
    val firstPlayMillis: Long,
    /** The artist's most-played track of the year. */
    val topTrack: String,
    /** 1 to 12. */
    val peakMonth: Int
)

/** One top track, for the number one's story and the receipt. */
@Serializable
@Immutable
data class ReplayTrackStory(
    val title: String,
    val artist: String,
    val plays: Long,
    val minutes: Long,
    /** The very first play of the track in the whole history, not only this year. */
    val discoveredMillis: Long,
    /** The longest run of consecutive days the track was played on, within the year. */
    val longestStreakDays: Int
)
