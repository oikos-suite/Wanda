package com.wander.android.data.repository

import android.util.Log
import com.wander.android.core.audio.fingerprint.AudioEmbedder
import com.wander.android.core.database.dao.DuplicateCheckDao
import com.wander.android.core.database.entity.DuplicateCheckEntity
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Finds which tracks are the same recording and links them, once for each track.
 *
 * The analysis links each track *it* measures, which is enough while the phone is the only thing
 * that measures anything. It is not enough for fingerprints that arrive ready made, from a restored
 * backup or a desktop indexer: an unlinked duplicate is worse than no duplicate at all.
 * `EmbeddingRepository.findCompetitor` skips a runner-up it knows to be the same recording, and
 * cannot skip one nobody told it about, so the pair defeat each other on
 * [EmbeddingRepository.MIN_MARGIN] and *neither* is ever recognised. Measured on a real library: a
 * flawless excerpt of one track led its own copy by 0.018 against a 0.04 margin, so no recording
 * however good could have identified it.
 *
 * The pass over the library used to start again whenever it ended, so 300 tracks were compared at
 * every song change for as long as the app was used, whether or not anything had changed: about
 * eight seconds of a desktop computer's CPU each time, on a library of 4,644. [DuplicateCheckEntity] is what
 * lets it end. The comparison is symmetric, so a track that arrives or changes finds its duplicates
 * among the others when its own turn comes, and the others need no second look.
 */
@Singleton
class DuplicateLinker @Inject constructor(
    private val identity: RecordingIdentityRepository,
    private val links: RecordingLinkRepository,
    private val checkDao: DuplicateCheckDao
) {

    /** Links [trackId], just fingerprinted, to every other copy of its recording. */
    suspend fun link(trackId: String) {
        checkDao.asItIs(trackId, AudioEmbedder.MODEL_NAME, AudioEmbedder.EMBEDDER_VERSION)?.let { compare(it) }
    }

    /**
     * Links the tracks nothing has compared yet, at most [limit] of them so a run stays short; the
     * next run goes on from there. Returns how many were compared: none once the library is done.
     */
    suspend fun linkUnchecked(limit: Int = CHECKS_PER_RUN): Int {
        val unchecked = checkDao.unchecked(AudioEmbedder.MODEL_NAME, AudioEmbedder.EMBEDDER_VERSION, limit)
        if (unchecked.isEmpty()) return 0
        val linked = unchecked.count { compare(it) }
        Log.i(TAG, "Duplicate link pass: compared ${unchecked.size}, linked $linked")
        return unchecked.size
    }

    /**
     * Compares one track and records what it found, also when that is nothing: a link a fresh
     * fingerprint no longer supports has to be able to go away. [track] is what was read before the
     * comparison, so a track that changes during it does not count as compared. True if linked.
     */
    private suspend fun compare(track: DuplicateCheckEntity): Boolean {
        val matches = identity.matchesFor(track.trackId)
        links.record(track.trackId, matches)
        checkDao.put(track)
        return matches.isNotEmpty()
    }

    private companion object {
        const val TAG = "DuplicateLinker"
        const val CHECKS_PER_RUN = 300
    }
}
