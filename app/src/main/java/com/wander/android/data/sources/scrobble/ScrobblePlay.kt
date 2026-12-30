package com.wander.android.data.sources.scrobble

import com.wander.android.core.database.dao.PendingScrobble

/** How a batch went, in the terms the forwarding worker acts on. */
sealed interface ScrobbleOutcome {
    /** Sent — or refused for good, like a play Last.fm ignores; either way, not to be sent again. */
    data object Done : ScrobbleOutcome

    /** Worth trying again later: offline, the service down, or asked to slow down. */
    data class Retry(val reason: String) : ScrobbleOutcome

    /** The token or session no longer works; nothing will until the user connects again. */
    data class Unauthorized(val reason: String, val refused: RefusedCredential = RefusedCredential.SIGN_IN) :
        ScrobbleOutcome
}

/** What a service stopped accepting: the user's own sign-in, or the API key the app speaks with. */
enum class RefusedCredential { SIGN_IN, API_KEY }

/** What is being played right now, for the services' "now playing". */
data class NowPlaying(val title: String, val artist: String, val album: String?, val durationMs: Long)

/** The client name every service is told, so a listen says where it came from. */
internal const val SUBMISSION_CLIENT = "Wanda"

/**
 * When a play started, in Unix seconds, which is what both services ask for.
 *
 * `history.playedAt` is when the play *counted* — the moment playback passed the threshold in
 * `PlaybackService` (three quarters of the track, at most four minutes) — so the start is that
 * much earlier. Unknown length falls back to the thirty seconds the same rule uses.
 */
internal fun PendingScrobble.startedAtSeconds(): Long = (playedAt - countedAfterMs(durationMs)) / 1000

/**
 * How long after its start a play of [durationMs] counts. The other direction of
 * [startedAtSeconds]: an imported listen, which arrives with its start, is stored at the moment it
 * would have counted, so it reads back like any other play.
 */
internal fun countedAfterMs(durationMs: Long): Long =
    if (durationMs > 0) {
        minOf((durationMs * COUNTED_SHARE).toLong(), COUNTED_MAX_MS).coerceAtLeast(COUNTED_MIN_MS)
    } else {
        COUNTED_UNKNOWN_MS
    }

private const val COUNTED_SHARE = 0.75
private const val COUNTED_MAX_MS = 240_000L
private const val COUNTED_MIN_MS = 15_000L
private const val COUNTED_UNKNOWN_MS = 30_000L
