package com.wander.android.ui.screens.replay

import androidx.compose.runtime.Immutable
import com.wander.android.data.replay.ReplayArtistCard
import com.wander.android.data.replay.ReplayCircle
import com.wander.android.data.replay.ReplayEntry
import com.wander.android.data.replay.ReplayFirstPlay
import com.wander.android.data.replay.ReplayReport
import com.wander.android.data.replay.ReplayTrackStory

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

    /** The year's very first play. */
    @Immutable
    data class FirstSong(val play: ReplayFirstPlay) : ReplayCard

    /** How many artists, songs and albums the year held. */
    @Immutable
    data class Teasers(val artists: Int, val tracks: Int, val albums: Int) : ReplayCard

    /** The top artists as a pack of cards to open, number five first. */
    @Immutable
    data class ArtistPack(val cards: List<ReplayArtistCard>) : ReplayCard {
        override val durationMs: Int get() = INTERACTIVE_CARD_MS
    }

    /** Guess how often the number one was played, before the story tells. */
    @Immutable
    data class SongQuiz(val title: String, val artist: String, val plays: Long, val options: List<Long>) :
        ReplayCard {
        override val durationMs: Int get() = INTERACTIVE_CARD_MS
    }

    /** The number one's story, with the songs that followed it. */
    @Immutable
    data class SongStory(val story: ReplayTrackStory, val runnersUp: List<ReplayTrackStory>) : ReplayCard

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

    @Immutable
    data class Minutes(val minutes: Long, val plays: Long) : ReplayCard

    /** Twelve months of plays, and the heaviest one. */
    @Immutable
    data class Shape(val byMonth: List<Long>, val peakMonth: Int) : ReplayCard

    @Immutable
    data class Hours(val byHour: List<Long>, val peakHour: Int) : ReplayCard

    @Immutable
    data class TopArtists(val artists: List<ReplayEntry>, val totalArtists: Int) : ReplayCard

    /** "One name keeps coming back…", then the number one artist, full screen. */
    @Immutable
    data class TopArtistReveal(val name: String, val plays: Long, val minutes: Long?) : ReplayCard {
        override val durationMs: Int get() = REVEAL_CARD_MS
    }

    @Immutable
    data class TopSong(val title: String, val artist: String, val plays: Long) : ReplayCard

    @Immutable
    data class Genres(val genres: List<ReplayEntry>) : ReplayCard

    @Immutable
    data class Discovery(val newArtists: Int, val names: List<String>) : ReplayCard

    @Immutable
    data class Streak(val longestStreakDays: Int, val activeDays: Int) : ReplayCard

    @Immutable
    data class Devices(val devices: List<ReplayEntry>) : ReplayCard

    @Immutable
    data class Charts(val percentile: Int, val cohortSize: Int) : ReplayCard

    @Immutable
    data class Circle(val circle: ReplayCircle) : ReplayCard

    /** The top albums, flipped through like records in a crate. */
    @Immutable
    data class AlbumCrate(val albums: List<ReplayEntry>) : ReplayCard

    /** What the year says about how the listener loves artists. */
    @Immutable
    data class SoundStatus(val status: ReplayStatus, val topArtist: String) : ReplayCard

    /** When the year's songs came out. */
    @Immutable
    data class Era(val decades: List<ReplayEntry>, val medianYear: Int) : ReplayCard

    /** The whole year on one poster, made to be shared. */
    @Immutable
    data class Poster(
        val year: Int,
        val artists: List<String>,
        val songs: List<String>,
        val minutes: Long,
        val genre: String?,
        val status: ReplayStatus
    ) : ReplayCard

    /** Every other year there is a recap for, to jump to. */
    @Immutable
    data class TimeMachine(val years: List<Int>, val current: Int) : ReplayCard {
        override val durationMs: Int get() = INTERACTIVE_CARD_MS
    }

    /** Nothing was played. One card, honestly, instead of eleven empty ones. */
    @Immutable
    data class Silence(val year: Int) : ReplayCard

    @Immutable
    data class Outro(val report: ReplayReport) : ReplayCard
}

/**
 * Turns a year into the story it can actually tell.
 *
 * Pure, so `ReplayDeckTest` can assert what a sparse year drops without touching Compose.
 *
 * Nothing here substitutes a zero to keep a card on screen. A phone with no server paired has no
 * devices card, a server too small to rank has no charts card, and somebody with no friends on it
 * has no circle card — and the story is shorter rather than padded.
 */
fun buildReplayDeck(report: ReplayReport, years: List<Int> = emptyList()): List<ReplayCard> {
    if (report.isEmpty) {
        return listOf(ReplayCard.Silence(report.year), ReplayCard.Outro(report))
    }

    val cards = mutableListOf<ReplayCard>(ReplayCard.Intro(report.year, report.isFleetWide))
    report.highlights?.firstPlay?.let { cards += ReplayCard.FirstSong(it) }
    cards += ReplayCard.Minutes(report.totalMinutes, report.totalPlays)
    teasersCard(report)?.let { cards += it }

    report.byMonth.peakIndex()?.let { cards += ReplayCard.Shape(report.byMonth, it) }
    report.topHourLocal?.let { cards += ReplayCard.Hours(report.byHour, it) }

    val status = soundStatusOf(report)
    cards += tasteCards(report, status)
    if (report.topGenres.isNotEmpty()) {
        cards += ReplayCard.Genres(report.topGenres.take(TOP_GENRES))
    }
    eraCard(report)?.let { cards += it }
    if (report.newArtistsCount > 0) {
        // Named from the top artists, which is where the ones worth naming are. A new artist
        // played once is true but not a headline.
        cards += ReplayCard.Discovery(
            newArtists = report.newArtistsCount,
            names = report.topArtists.take(TOP_DISCOVERIES).map { it.name }
        )
    }
    if (report.longestStreakDays > 1) {
        cards += ReplayCard.Streak(report.longestStreakDays, report.activeDaysCount)
    }
    // One device is not a breakdown, and the local path reports none at all.
    if (report.byDevice.size > 1) {
        cards += ReplayCard.Devices(report.byDevice)
    }
    report.chartPercentile?.let { percentile ->
        cards += ReplayCard.Charts(percentile, report.chartCohortSize)
    }
    report.circle?.takeIf { it.isWorthShowing }?.let { cards += ReplayCard.Circle(it) }
    cards += closingCards(report, status, years)

    cards += ReplayCard.Outro(report)
    return cards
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

/** The busiest index, or null when nothing was played — never index zero by default. */
private fun List<Long>.peakIndex(): Int? =
    withIndex().maxByOrNull { it.value }?.takeIf { it.value > 0 }?.index

private const val NAME_SEPARATOR = " — "
internal const val TOP_ARTISTS = 5
private const val TOP_GENRES = 5
private const val TOP_DISCOVERIES = 3
