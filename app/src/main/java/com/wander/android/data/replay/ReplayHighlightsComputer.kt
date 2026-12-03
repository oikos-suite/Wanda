package com.wander.android.data.replay

import com.wander.android.core.database.dao.PlayedTrack
import java.time.Instant
import java.time.ZoneId

/**
 * Builds [ReplayHighlights] out of this device's own plays.
 *
 * **A port of `compute_highlights` in Agro's `src/stats_wrapped/highlights.rs`, kept in lockstep
 * with it** for the reason [ReplayComputer] gives: pairing a server must widen the view, not
 * change the answers. Same tiebreaks (the name breaks a tie in a ranking, the earlier month a tie
 * in the peak), same streak, same day share.
 *
 * Pure, like [ReplayComputer], so `ReplayHighlightsComputerTest` can assert the Rust tests' answers.
 */
internal object ReplayHighlightsComputer {

    /**
     * @param plays every play inside the recap year, in any order.
     * @param discoveredBefore the first play before the year of each `Title — Artist`, in millis.
     * @param topArtists and [topTracks] as [ReplayComputer] ranked them.
     */
    fun compute(
        plays: List<PlayedTrack>,
        discoveredBefore: Map<String, Long>,
        zone: ZoneId,
        topArtists: List<ReplayEntry>,
        topTracks: List<ReplayEntry>
    ): ReplayHighlights {
        val artists = mutableMapOf<String, Tally>()
        val tracks = mutableMapOf<String, Tally>()
        val albums = mutableSetOf<Pair<String, String>>()
        val monthArtists = List(MONTHS) { mutableMapOf<String, Long>() }
        val dayArtists = mutableMapOf<Long, MutableMap<String, Long>>()
        var first: PlayedTrack? = null

        for (play in plays) {
            val local = Instant.ofEpochMilli(play.playedAt).atZone(zone)
            val month = local.monthValue - 1
            val day = local.toLocalDate().toEpochDay()
            if (first == null || play.playedAt < first.playedAt) first = play
            artists.getOrPut(play.artist) { Tally() }.add(play, month, day)
            tracks.getOrPut(key(play.title, play.artist)) { Tally() }.add(play, month, day)
            play.album?.takeIf { it.isNotBlank() }?.let { albums += it to play.artist }
            monthArtists[month].increment(play.artist)
            dayArtists.getOrPut(day) { mutableMapOf() }.increment(play.artist)
        }

        return ReplayHighlights(
            firstPlay = first?.let { ReplayFirstPlay(it.title, it.artist, it.album, it.playedAt) },
            artists = topArtists.take(TRADING_CARDS).mapNotNull { entry ->
                artists[entry.name]?.let { artistCard(entry.name, it) }
            },
            tracks = topTracks.mapNotNull { entry ->
                tracks[entry.name]?.let { trackStory(entry.name, it, discoveredBefore[entry.name]) }
            },
            totalTracks = tracks.size,
            totalAlbums = albums.size,
            topArtistByMonth = monthArtists.map { leader(it) },
            topArtistDayShare = dayShare(topArtists.firstOrNull()?.name, dayArtists)
        )
    }

    private class Tally {
        var plays = 0L
        var secs = 0L
        var firstAt = Long.MAX_VALUE
        val byMonth = LongArray(MONTHS)
        val tracks = mutableMapOf<String, Long>()
        val days = mutableSetOf<Long>()

        fun add(play: PlayedTrack, month: Int, day: Long) {
            plays++
            secs += play.durationMs.coerceAtLeast(0L) / MILLIS_PER_SECOND
            firstAt = minOf(firstAt, play.playedAt)
            byMonth[month]++
            tracks.increment(play.title)
            days += day
        }
    }

    private fun artistCard(name: String, tally: Tally): ReplayArtistCard? {
        val topTrack = leader(tally.tracks)
        val peak = tally.byMonth.withIndex()
            .filter { it.value > 0 }
            .maxWithOrNull(compareBy<IndexedValue<Long>> { it.value }.thenByDescending { it.index })
        if (topTrack == null || peak == null) return null
        return ReplayArtistCard(
            name = name,
            plays = tally.plays,
            minutes = tally.secs / SECONDS_PER_MINUTE,
            firstPlayMillis = tally.firstAt,
            topTrack = topTrack,
            peakMonth = peak.index + 1
        )
    }

    private fun trackStory(key: String, tally: Tally, before: Long?): ReplayTrackStory? {
        val split = key.lastIndexOf(ReplayComputer.NAME_SEPARATOR)
        if (split <= 0) return null
        return ReplayTrackStory(
            title = key.take(split),
            artist = key.substring(split + ReplayComputer.NAME_SEPARATOR.length),
            plays = tally.plays,
            minutes = tally.secs / SECONDS_PER_MINUTE,
            discoveredMillis = minOf(before ?: Long.MAX_VALUE, tally.firstAt),
            longestStreakDays = ReplayComputer.longestStreak(tally.days)
        )
    }

    /** The name with the most plays; on a tie, the name that sorts first. */
    private fun leader(counts: Map<String, Long>): String? =
        counts.entries
            .maxWithOrNull(compareBy<Map.Entry<String, Long>> { it.value }.thenByDescending { it.key })
            ?.key

    private fun dayShare(top: String?, days: Map<Long, Map<String, Long>>): Int? {
        if (top == null || days.isEmpty()) return null
        val led = days.values.count { artists ->
            val best = artists.values.maxOrNull() ?: 0L
            artists[top] == best
        }
        return led * PERCENT / days.size
    }

    private fun key(title: String, artist: String) = "$title${ReplayComputer.NAME_SEPARATOR}$artist"

    private fun MutableMap<String, Long>.increment(key: String) {
        this[key] = (this[key] ?: 0L) + 1L
    }

    /** Wrapped's pack of five; `TRADING_CARDS` on the server. */
    private const val TRADING_CARDS = 5
    private const val MONTHS = 12
    private const val PERCENT = 100
    private const val MILLIS_PER_SECOND = 1_000L
    private const val SECONDS_PER_MINUTE = 60L
}
