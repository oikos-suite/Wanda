package com.wander.android.data.history

import com.wander.android.core.database.dao.OwnPlay
import com.wander.android.data.repository.TrackNormalizer
import com.wander.android.data.sources.scrobble.countedAfterMs
import kotlin.math.abs

/**
 * Which imported listens are plays Wanda already has.
 *
 * The usual case is Wanda's own scrobbles coming back: a play made here was sent to Last.fm, and
 * importing Last.fm returns it. It is the same title and artist (after the normalisation the
 * library's own deduplication uses) starting within [WINDOW_SECONDS] of when the play here
 * started. Each play here can stand for one listen only, so two real listens of a song a few
 * seconds apart are not folded into one.
 *
 * Pure, so `HistoryImportDedupTest` can check the edges without Room.
 */
internal object HistoryImportDedup {

    /** How far apart two starts can be and still be one play: clocks and services disagree. */
    const val WINDOW_SECONDS = 120L

    /** The listens in [page] that are not already among [own]. */
    fun fresh(page: List<ImportedListen>, own: List<OwnPlay>): List<ImportedListen> {
        val unclaimed = own.groupByTo(HashMap()) { keyOf(it.artist, it.title) }
        return page.filter { listen ->
            val candidates = unclaimed[keyOf(listen.artist, listen.title)] ?: return@filter true
            val match = candidates.firstOrNull { abs(startSeconds(it) - listen.startedAtSeconds) <= WINDOW_SECONDS }
                ?: return@filter true
            candidates.remove(match)
            false
        }
    }

    /** The span of plays here, in epoch ms, that could match anything in [page]. */
    fun window(page: List<ImportedListen>): LongRange? {
        val first = page.minOfOrNull { it.startedAtSeconds } ?: return null
        val last = page.maxOf { it.startedAtSeconds }
        // A play here is stored when it counted, up to four minutes after it started.
        return (first - WINDOW_SECONDS) * MS until (last + WINDOW_SECONDS) * MS + MAX_COUNTED_MS + 1
    }

    fun keyOf(artist: String, title: String): String =
        TrackNormalizer.normalizeArtist(artist) + "\u0000" + TrackNormalizer.normalizeTitle(title)

    private fun startSeconds(play: OwnPlay): Long = (play.playedAt - countedAfterMs(play.durationMs)) / MS

    private const val MS = 1000L
    private const val MAX_COUNTED_MS = 240_000L
}
