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
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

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
     *
     * Never lets one track stop the run: a failure, expected or not, is recorded on the track with
     * its reason (shown on the Fingerprints screen) and the lane moves on to the next. An exception
     * thrown out of here used to fail the whole batch, and since the failing track had no attempt
     * recorded it came first again in the next run, and failed it again.
     *
     * All of it runs on [AnalysisThreads], in the background, whoever asks.
     */
    suspend fun processTrack(
        track: TrackEntity,
        needsFeatures: Boolean,
        needsEmbedding: Boolean,
        needsRelief: Boolean = false
    ) = withContext(AnalysisThreads.dispatcher) {
        progress.started(track.id)
        try {
            val failure = try {
                measure(track, Wanted(needsFeatures, needsEmbedding, needsRelief))
            } catch (e: IOException) {
                unexpected(e)
            } catch (e: IllegalStateException) {
                unexpected(e)
            } catch (e: IllegalArgumentException) {
                unexpected(e)
            }
            // Finished only when every measurement asked for was stored *and* will not be asked
            // for again. Anything short of that — a silent intro that measures to nothing, a
            // decode that ended well before the declared duration — leaves the track in the
            // pending queries, and clearing its attempts here used to mean it was decoded again,
            // in full, at the head of every run. Backing off lets the rest of the library through.
            if (failure == null) {
                if (track.attempts > 0) trackAttemptDao.clearAttempts(track.id)
            } else {
                if (failure == AnalysisFailure.UNREACHABLE) progress.couldNotReach(track.id)
                trackAttemptDao.recordAttempt(track.id, System.currentTimeMillis(), failure.name)
            }
        } finally {
            progress.finished(track.id)
        }
    }

    /** What a run wants measured on one track. */
    private data class Wanted(val features: Boolean, val embedding: Boolean, val relief: Boolean) {
        /** Only the embedding and the shape want the whole track; the rest reads its first minute. */
        val wholeTrack: Boolean get() = embedding || relief
    }

    /** Measures what [wanted] asks for: null when all of it was stored, otherwise why not. */
    private suspend fun measure(track: TrackEntity, wanted: Wanted): AnalysisFailure? {
        // Reading twenty minutes for a track that needs its first minute and nothing else is
        // nineteen minutes of decode, and of memory, for samples that are then thrown away.
        val maxSeconds = if (wanted.wholeTrack) AudioEmbedder.MAX_INDEXED_SECONDS else PcmDecoder.DEFAULT_MAX_SECONDS
        val decoded = audioSourceFor(track)
            ?.let { source -> decode(source, maxSeconds) }
            ?: Decoded.failed(AnalysisFailure.UNREACHABLE)
        val samples = decoded.samples
        return when {
            samples == null -> decoded.failure
            store(track, samples, wanted) -> null
            else -> AnalysisFailure.INCOMPLETE
        }
    }

    /** Stores every measurement [wanted] asks for; true when all of them were stored. */
    private suspend fun store(track: TrackEntity, samples: FloatArray, wanted: Wanted): Boolean {
        // The head of the same decode. Features and contours were measured over the first
        // minute and their stored `version` says so, so handing them the whole track now
        // would silently change every number they have ever written without anything
        // marking the change. The embedding is the one that wanted the rest of the song.
        val head = samples.headSeconds(PcmDecoder.DEFAULT_MAX_SECONDS)
        val measured = !wanted.features || acousticFeatures.measure(track.id, head)
        val embedded = !wanted.embedding || embed(track, samples)
        // The shape comes free with any whole-track decode, so it is kept whenever there is
        // one; it only decides whether the track is finished when it is what was asked for.
        val shaped = wanted.wholeTrack && relief.measure(track.id, samples)
        return measured && embedded && (shaped || !wanted.relief)
    }

    /** An exception that is not the run being cancelled: logged by kind, and the track moves on. */
    private suspend fun unexpected(e: Exception): AnalysisFailure {
        // A cancelled lane surfaces as an IllegalStateException too; that one is not the track's.
        currentCoroutineContext().ensureActive()
        android.util.Log.w(TAG, "Analysis failed: ${e.javaClass.simpleName}")
        return AnalysisFailure.ERROR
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

    /**
     * Decodes [source], closing whatever it opened. A stream that could not be read is
     * [AnalysisFailure.UNREACHABLE]; audio that came but would not decode is
     * [AnalysisFailure.UNREADABLE].
     */
    private fun decode(source: AudioSource, maxSeconds: Int): Decoded = when (source) {
        is AudioSource.OnDevice -> decoded(decoder.decode(source.path, maxSeconds = maxSeconds), readFailed = false)
        is AudioSource.Streamed -> try {
            playbackChain.open(source.trackId, source.stream).use { stream ->
                decoded(decoder.decode(stream, maxSeconds), stream.readFailed)
            }
        } catch (e: IllegalStateException) {
            android.util.Log.w(TAG, "Could not open stream: ${e.javaClass.simpleName}")
            Decoded.failed(AnalysisFailure.UNREACHABLE)
        }
    }

    private fun decoded(samples: FloatArray?, readFailed: Boolean): Decoded = when {
        samples != null -> Decoded(samples, failure = null)
        readFailed -> Decoded.failed(AnalysisFailure.UNREACHABLE)
        else -> Decoded.failed(AnalysisFailure.UNREADABLE)
    }

    /** A decode's outcome: its [samples], or why there are none. */
    private class Decoded(val samples: FloatArray?, val failure: AnalysisFailure?) {
        companion object {
            fun failed(reason: AnalysisFailure) = Decoded(samples = null, failure = reason)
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
