package com.wander.android.data.repository

import com.wander.android.core.audio.fingerprint.AudioEmbedder
import com.wander.android.core.database.dao.TrackDao
import com.wander.android.core.database.dao.TrackEmbeddingDao
import com.wander.android.data.model.BridgeRadio
import com.wander.android.data.model.BridgeStop
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.data.repository.SonicNeighbours.Companion.meanUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Builds a [BridgeRadio] from the audio embeddings the fingerprint index keeps: the same per-track
 * centroids "Sonic radio" reads, so it costs one table read and some arithmetic, never a decode.
 */
@Singleton
class BridgeRadioRepository @Inject constructor(
    private val embeddingDao: TrackEmbeddingDao,
    private val trackDao: TrackDao
) {

    suspend fun bridge(from: UnifiedTrack, to: UnifiedTrack): BridgeRadio {
        val rows = withContext(Dispatchers.IO) {
            embeddingDao.musicCentroids(AudioEmbedder.MODEL_NAME, AudioEmbedder.EMBEDDER_VERSION)
        }
        val sounds = withContext(Dispatchers.Default) {
            rows.mapNotNull { row -> row.centroid?.let(::meanUnit)?.let { row.trackId to it } }.toMap()
        }
        val start = sounds[from.id]
        val end = sounds[to.id]
        return when {
            start == null -> BridgeRadio.NotAnalysed(from)
            end == null -> BridgeRadio.NotAnalysed(to)
            else -> lay(from, to, start, end, sounds - from.id - to.id)
        }
    }

    private suspend fun lay(
        from: UnifiedTrack,
        to: UnifiedTrack,
        start: FloatArray,
        end: FloatArray,
        between: Map<String, FloatArray>
    ): BridgeRadio {
        val path = withContext(Dispatchers.Default) { BridgePath.between(start, end, between, STOPS) }
        val byId = withContext(Dispatchers.IO) { trackDao.getTracksByIds(path.map { it.trackId }) }
            .associateBy { it.id }
        val stops = path.mapNotNull { stop -> byId[stop.trackId]?.let { BridgeStop(it.toUnifiedTrack(), stop.along) } }
        return if (stops.isEmpty()) BridgeRadio.NothingBetween else BridgeRadio.Ready(from, to, stops)
    }

    private companion object {
        /** Twenty-two between the two ends: an hour and a half or so, long enough to travel. */
        const val STOPS = 22
    }
}
