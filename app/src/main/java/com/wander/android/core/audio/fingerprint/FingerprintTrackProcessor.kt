package com.wander.android.core.audio.fingerprint

import com.wander.android.core.database.dao.TrackAttemptDao
import com.wander.android.core.database.entity.TrackEntity
import com.wander.android.core.playback.LIVE_SUFFIX
import com.wander.android.data.model.isOneShotTrackId
import com.wander.android.data.repository.AcousticFeatureRepository
import com.wander.android.data.repository.EmbeddingRepository
import com.wander.android.data.repository.MusicRepository
import com.wander.android.data.repository.RecordingIdentityRepository
import com.wander.android.data.repository.RecordingLinkRepository
import com.wander.android.data.repository.TrackReliefRepository
import com.wander.android.data.sources.StreamInfo
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Handles audio decoding, feature extraction, contour indexing, and neural embedding for a single track.
 */
@Singleton
class FingerprintTrackProcessor @Inject constructor(
    private val acousticFeatures: AcousticFeatureRepository,
    private val embeddingSearch: EmbeddingRepository,
    private val recordingIdentity: RecordingIdentityRepository,
    private val recordingLinks: RecordingLinkRepository,
    private val decoder: PcmDecoder,
    private val playbackChain: PlaybackChainSource,
    private val progress: FingerprintProgress,
    private val musicRepository: MusicRepository,
    private val trackAttemptDao: TrackAttemptDao,
    private val relief: TrackReliefRepository
) {
    /**
     * Decodes and indexes the requested measurements for a single track.
     */
    suspend fun processTrack(
        track: TrackEntity,
        needsFeatures: Boolean,
        needsEmbedding: Boolean,
        needsRelief: Boolean = false
    ) {
        progress.started(track.id)
        try {
            val source = audioSourceFor(track)
            if (source == null) {
                progress.couldNotReach(track.id)
                trackAttemptDao.recordAttempt(track.id, System.currentTimeMillis())
                return
            }
            // Only the embedding and the shape want the whole track. Features and contours are
            // measured over the first minute, so reading twenty for a track that needs one of
            // those and nothing else is nineteen minutes of decode, and of memory, for samples
            // that are then thrown away.
            val wantsWholeTrack = needsEmbedding || needsRelief
            val maxSeconds = if (wantsWholeTrack) {
                AudioEmbedder.MAX_INDEXED_SECONDS
            } else {
                PcmDecoder.DEFAULT_MAX_SECONDS
            }
            val samples = atBackgroundPriority { decode(source, maxSeconds) }
            if (samples == null) {
                progress.couldNotReach(track.id)
                trackAttemptDao.recordAttempt(track.id, System.currentTimeMillis())
                return
            }
            // The head of the same decode. Features and contours were measured over the first
            // minute and their stored `version` says so, so handing them the whole track now
            // would silently change every number they have ever written without anything
            // marking the change. The embedding is the one that wanted the rest of the song.
            val head = samples.headSeconds(PcmDecoder.DEFAULT_MAX_SECONDS)
            val measured = !needsFeatures || acousticFeatures.measure(track.id, head)
            val embedded = !needsEmbedding || embed(track, samples)
            // The shape comes free with any whole-track decode, so it is kept whenever there is
            // one; it only decides whether the track is finished when it is what was asked for.
            val shaped = wantsWholeTrack && relief.measure(track.id, samples)
            val reliefDone = shaped || !needsRelief

            // Finished only when every measurement asked for was stored *and* will not be asked
            // for again. Anything short of that — a silent intro that measures to nothing, a
            // decode that ended well before the declared duration — leaves the track in the
            // pending queries, and clearing its attempts here used to mean it was decoded again,
            // in full, at the head of every run. Backing off lets the rest of the library through.
            if (measured && embedded && reliefDone) {
                if (track.attempts > 0) trackAttemptDao.clearAttempts(track.id)
            } else {
                trackAttemptDao.recordAttempt(track.id, System.currentTimeMillis())
            }
        } finally {
            progress.finished(track.id)
        }
    }

    /** Stores the embedding, links duplicates, and says whether the track now counts as covered. */
    private suspend fun embed(track: TrackEntity, samples: FloatArray): Boolean {
        val segments = embeddingSearch.index(track.id, samples)
        if (segments == 0) return false
        // With neural embeddings now stored, find duplicates among other indexed tracks
        // and record links in recording_links. Recorded even when there are none: a
        // re-index is a correction, and a link the fresh fingerprint no longer supports
        // has to be able to go away.
        recordingLinks.record(track.id, recordingIdentity.matchesFor(track.id))
        return EmbeddingRepository.coversTrack(track.durationMs, segments)
    }

    /** Decodes [source], closing whatever it opened. */
    private fun decode(source: AudioSource, maxSeconds: Int): FloatArray? = when (source) {
        is AudioSource.OnDevice -> decoder.decode(source.path, maxSeconds = maxSeconds)
        is AudioSource.Streamed -> {
            val opened = try {
                playbackChain.open(source.trackId, source.stream)
            } catch (e: IllegalStateException) {
                android.util.Log.w(TAG, "Could not open stream: ${e.javaClass.simpleName}")
                null
            }
            opened?.use { decoder.decode(it, maxSeconds) }
        }
    }

    /**
     * Where to read this track's audio: the file on the device, or the stream the player would
     * play — through the player's own chain, so a Deezer stream is decrypted and a track already
     * in the stream cache costs no network. See [PlaybackChainSource].
     */
    private suspend fun audioSourceFor(track: TrackEntity): AudioSource? {
        val path = track.localFilePath?.takeIf { it.isNotBlank() && File(it).exists() }
        return when {
            path != null -> AudioSource.OnDevice(path)
            track.isLive || isOneShotTrackId(track.id) -> null
            else -> musicRepository.getStreamInfo(track.id).getOrNull()
                ?.takeUnless { it.uri.endsWith(LIVE_SUFFIX) }
                ?.let { AudioSource.Streamed(track.id, it) }
        }
    }

    private sealed interface AudioSource {
        data class OnDevice(val path: String) : AudioSource
        data class Streamed(val trackId: String, val stream: StreamInfo) : AudioSource
    }

    private companion object {
        const val TAG = "FingerprintTrack"
    }
}

/**
 * The first [seconds] of a decoded clip, or the clip itself when it is already shorter.
 */
private fun FloatArray.headSeconds(seconds: Int): FloatArray {
    val wanted = seconds * AudioFormat.SAMPLE_RATE
    return if (size <= wanted) this else copyOf(wanted)
}
