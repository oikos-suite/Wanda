package com.wander.android.data.history

/** Where listening history can be imported from, in the order offered: the free one first. */
enum class HistoryImportSource { LISTENBRAINZ, LASTFM }

/**
 * One listen as a service reported it.
 *
 * [startedAtSeconds] is the service's own timestamp, which for both is when the track started.
 * [uid] is the listen's identity, built exactly as Agro's dashboard builds it when it imports an
 * export file (`dashboard/src/history/`), so the same listen imported both ways is one play on the
 * server.
 */
data class ImportedListen(
    val title: String,
    val artist: String,
    val album: String?,
    /** Zero when the service did not say. */
    val durationMs: Long,
    val startedAtSeconds: Long,
    val uid: String
)

/** One page of a service's history, newest first, and where the next (older) page starts. */
data class ImportedPage(
    val listens: List<ImportedListen>,
    /** Entries that were not listens: a track playing right now, or one missing its title. */
    val skipped: Int,
    /** Null when this was the last page. */
    val next: Long?
)

internal fun lastFmUid(seconds: Long, artist: String, title: String) = "lastfm:$seconds:$artist|$title"

internal fun listenBrainzUid(msid: String?, seconds: Long, artist: String, title: String) =
    "listenbrainz:${msid ?: "$artist|$title"}:$seconds"
