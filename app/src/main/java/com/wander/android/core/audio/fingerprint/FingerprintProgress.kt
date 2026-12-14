package com.wander.android.core.audio.fingerprint

import com.wander.android.core.database.dao.TrackAttemptDao
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Which track the indexer is decoding at this moment, if any.
 *
 * In memory and nowhere else, on purpose. This is not a fact about the library — it is a fact about
 * a worker that is running right now, true for the seconds one decode takes and meaningless
 * afterwards. Writing it to Room would leave a "processing" row behind every time the process is
 * killed mid-track, and a badge that says a track is being worked on when nothing is running is
 * worse than no badge.
 *
 * A `@Singleton` rather than something the worker owns, because the worker is created per run by
 * WorkManager and the screen watching it outlives any one run.
 */
@Singleton
class FingerprintProgress @Inject constructor(
    private val trackAttemptDao: TrackAttemptDao
) {

    private val _indexing = MutableStateFlow<Set<String>>(emptySet())

    /**
     * The track ids being decoded now: empty when nothing is, and more than one while the
     * analysis runs several lanes on the charger (see `AnalysisLanes`).
     */
    val indexing: StateFlow<Set<String>> = _indexing.asStateFlow()

    internal fun started(trackId: String) {
        _indexing.update { it + trackId }
    }

    /**
     * Clears [trackId], and only [trackId].
     *
     * Guarded rather than unconditional so a run finishing cannot wipe the marker a newer run has
     * already set — `enqueueNow` uses `REPLACE`, so two runs can briefly overlap.
     */
    internal fun finished(trackId: String) {
        _indexing.update { it - trackId }
    }

    /**
     * Forgets whatever was being decoded.
     *
     * Called when the work is paused or cancelled. The worker clears its own marker in a `finally`,
     * but a run stopped mid-decode can take seconds to unwind, and for those seconds every badge in
     * the app would say a paused indexer was busy — including the wave on the fingerprints screen,
     * whose whole job is to distinguish "moving" from "stopped".
     */
    fun clear() {
        _indexing.value = emptySet()
    }

    /**
     * Tracks whose audio could not be reached, so a run does not stop on them again.
     *
     * The worker's own documentation claimed failures were "skipped, not retried", and within one
     * run they were — but the candidate list is rebuilt from the database each run and a track that
     * never got measured is, by construction, still missing a measurement. So the failures floated
     * back to the head of the very next batch and the run spent its whole budget on them again.
     *
     * On a library that streams, that is not a rare case: a Navidrome track behind an expired
     * session, a YouTube Music item that no longer resolves. A hundred of those at the top of the
     * list and the sweep makes no progress at all, while its notification counts happily from zero
     * to a hundred — which is exactly what "it says it is scanning but the number never moves"
     * looks like from outside.
     *
     * In memory, and only for [UNREACHABLE_FOR_MS]. This records "could not reach it just now",
     * which is usually a network or a token rather than a property of the track. It used to last
     * for the whole process, so one Wi-Fi drop in the middle of a run left every streamed track it
     * touched skipped until the app was killed: measuring looked stopped for no reason anyone
     * could see.
     */
    private val unreachable = java.util.concurrent.ConcurrentHashMap<String, Long>()

    internal fun couldNotReach(trackId: String, now: Long = System.currentTimeMillis()) {
        unreachable[trackId] = now
    }

    internal fun isUnreachable(trackId: String, now: Long = System.currentTimeMillis()): Boolean {
        val since = unreachable[trackId]
        val fresh = since != null && now - since < UNREACHABLE_FOR_MS
        if (since != null && !fresh) unreachable.remove(trackId, since)
        return fresh
    }

    /** Forgets the failures, so an explicit "measure now" really does try everything again. */
    fun retryFailures() {
        unreachable.clear()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            trackAttemptDao.clearAllAttempts()
        }
    }

    private companion object {
        /** How long a track that could not be reached is left out of new runs. */
        const val UNREACHABLE_FOR_MS = 30 * 60 * 1000L
    }
}
