package com.wander.android.ui.screens.replay

import androidx.compose.runtime.Immutable
import com.wander.android.data.replay.ReplayCircle
import com.wander.android.data.replay.ReplayEntry
import com.wander.android.data.replay.ReplayReport

/**
 * One screen of the story.
 *
 * A card exists only when there is something behind it. That is why this is a sealed hierarchy of
 * *already-resolved* values rather than a list of enum tags the cards look data up from: building
 * the deck is the single place that decides whether a card has anything to say, so no card has to
 * render a defensive "no data" state, and the progress bar is built from what will actually be
 * shown rather than from what might be.
 */
@Immutable
sealed interface ReplayCard {

    /** How long the card stays before the story moves on by itself. */
    val durationMs: Int get() = DEFAULT_CARD_MS

    @Immutable
    data class Intro(val year: Int, val isFleetWide: Boolean) : ReplayCard

    /** The minutes, and where they stand on the server when it says. */
    @Immutable
    data class Minutes(val minutes: Long, val plays: Long, val percentile: Int?, val cohortSize: Int) : ReplayCard

    /** "One name keeps coming back…", then the number one artist, full screen. */
    @Immutable
    data class TopArtistReveal(val name: String, val plays: Long, val minutes: Long?) : ReplayCard {
        override val durationMs: Int get() = REVEAL_CARD_MS
    }

    /** The top five artists as collectable cards, and in a list under them. */
    @Immutable
    data class TopArtists(val artists: List<ReplayEntry>) : ReplayCard {
        override val durationMs: Int get() = LONG_CARD_MS
    }

    /** The top five songs as a stair of covers, `Title — Artist` each. */
    @Immutable
    data class TopSongs(val songs: List<ReplayEntry>) : ReplayCard

    @Immutable
    data class TopSong(val title: String, val artist: String, val plays: Long) : ReplayCard

    @Immutable
    data class Genres(val genres: List<ReplayEntry>) : ReplayCard

    /** When the year's songs came out. */
    @Immutable
    data class Era(val decades: List<ReplayEntry>, val medianYear: Int) : ReplayCard

    @Immutable
    data class Circle(val circle: ReplayCircle) : ReplayCard

    /** The top songs printed as a till receipt. */
    @Immutable
    data class Receipt(
        val year: Int,
        val tracks: List<ReplayEntry>,
        val totalPlays: Long,
        val totalMinutes: Long
    ) : ReplayCard {
        override val durationMs: Int get() = LONG_CARD_MS
    }

    /** The whole year on one poster, made to be shared. */
    @Immutable
    data class Poster(
        val year: Int,
        val artists: List<String>,
        val songs: List<String>,
        val minutes: Long,
        val genre: String?
    ) : ReplayCard

    /** Nothing was played. One card, honestly, instead of eleven empty ones. */
    @Immutable
    data class Silence(val year: Int) : ReplayCard

    @Immutable
    data class Outro(val report: ReplayReport) : ReplayCard
}

/**
 * Turns a year into the story it can actually tell: at most twelve cards, the ones a recap is
 * remembered by, in the order Wrapped tells them.
 *
 * Pure, so `ReplayDeckTest` can assert what a sparse year drops without touching Compose.
 *
 * Nothing here substitutes a zero to keep a card on screen. A recap without dated songs has no
 * era card, somebody with no friends on the server has no circle card, and the story is shorter
 * rather than padded.
 */
fun buildReplayDeck(report: ReplayReport): List<ReplayCard> {
    if (report.isEmpty) {
        return listOf(ReplayCard.Silence(report.year), ReplayCard.Outro(report))
    }
    val artists = report.topArtists.take(TOP_FIVE)
    val songs = report.topTracks.take(TOP_FIVE)
    return buildList {
        add(ReplayCard.Intro(report.year, report.isFleetWide))
        add(ReplayCard.Minutes(report.totalMinutes, report.totalPlays, report.chartPercentile, report.chartCohortSize))
        artists.firstOrNull()?.let { top ->
            val minutes = report.highlights?.artists?.firstOrNull { it.name == top.name }?.minutes
            add(ReplayCard.TopArtistReveal(top.name, top.value, minutes))
        }
        if (artists.size > 1) add(ReplayCard.TopArtists(artists))
        if (songs.size > 1) add(ReplayCard.TopSongs(songs))
        songs.firstOrNull()?.let { top ->
            val (title, artist) = splitJoinedName(top.name)
            add(ReplayCard.TopSong(title, artist, top.value))
        }
        if (report.topGenres.isNotEmpty()) add(ReplayCard.Genres(report.topGenres.take(TOP_FIVE)))
        eraCard(report)?.let { add(it) }
        report.circle?.takeIf { it.isWorthShowing }?.let { add(ReplayCard.Circle(it)) }
        receiptCard(report)?.let { add(it) }
        add(
            ReplayCard.Poster(
                year = report.year,
                artists = artists.map { it.name },
                songs = songs.map { splitJoinedName(it.name).first },
                minutes = report.totalMinutes,
                genre = report.topGenres.firstOrNull()?.name
            )
        )
        add(ReplayCard.Outro(report))
    }
}

private fun eraCard(report: ReplayReport): ReplayCard.Era? {
    val median = report.medianReleaseYear ?: return null
    return report.decades.takeIf { it.isNotEmpty() }?.let { ReplayCard.Era(it, median) }
}

/** A receipt of a few lines is not one; it needs at least [RECEIPT_MIN] songs. */
internal fun receiptCard(report: ReplayReport): ReplayCard.Receipt? {
    if (report.topTracks.size < RECEIPT_MIN) return null
    return ReplayCard.Receipt(
        year = report.year,
        tracks = report.topTracks.take(RECEIPT_MAX),
        totalPlays = report.totalPlays,
        totalMinutes = report.totalMinutes
    )
}

/**
 * Splits `Title — Artist` back apart.
 *
 * `lastIndexOf` rather than `indexOf`, for the reason `StatsRepository` already gives: a title
 * containing an em dash is a real title, and an artist containing one is rarer than a song called
 * `Sunset — Reprise`.
 */
internal fun splitJoinedName(name: String): Pair<String, String> {
    val split = name.lastIndexOf(NAME_SEPARATOR)
    if (split <= 0) return name to ""
    return name.take(split) to name.substring(split + NAME_SEPARATOR.length)
}

private const val NAME_SEPARATOR = " — "
private const val TOP_FIVE = 5
private const val RECEIPT_MIN = 5
private const val RECEIPT_MAX = 20

/** Long enough to read a headline, a number and the line under it without holding the screen. */
internal const val DEFAULT_CARD_MS = 8_000

/** A card with a list or twenty lines on it. */
internal const val LONG_CARD_MS = 12_000
