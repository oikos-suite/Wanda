package com.wander.android.data.repository

import com.wander.android.core.audio.fingerprint.AudioFormat
import com.wander.android.core.audio.relief.ReliefMeter
import com.wander.android.core.database.dao.TrackReliefDao
import com.wander.android.core.database.entity.TrackReliefEntity
import com.wander.android.data.model.TrackRelief
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/** Measures and reads the tracks' shapes, for the player's relief. */
@Singleton
class TrackReliefRepository @Inject constructor(private val dao: TrackReliefDao) {

    /**
     * Measures and keeps the shape of [samples], a whole-track decode at [AudioFormat.SAMPLE_RATE];
     * false when there is nothing to measure (too short, or silent).
     */
    suspend fun measure(trackId: String, samples: FloatArray): Boolean {
        val levels = withContext(Dispatchers.Default) { ReliefMeter.levels(samples) } ?: return false
        val coveredMs = samples.size * MS_PER_SECOND / AudioFormat.SAMPLE_RATE
        dao.put(TrackReliefEntity(trackId, levels, coveredMs, ReliefMeter.VERSION))
        return true
    }

    /** Fingerprinted tracks still waiting for a shape. */
    suspend fun unshaped(): Set<String> = dao.unshaped(ReliefMeter.VERSION).toSet()

    /**
     * [trackId]'s shape, null until it is measured. Its refrains are left empty here: they are read
     * from the lyrics, which the player holds, not from anything measured.
     */
    fun shape(trackId: String): Flow<TrackRelief?> =
        dao.observe(trackId, ReliefMeter.VERSION).map { row ->
            row?.let { relief ->
                TrackRelief(
                    levels = relief.levels.map { (it.toInt() and BYTE_MASK) / MAX_LEVEL },
                    coveredMs = relief.coveredMs,
                    refrains = emptyList()
                )
            }
        }

    private companion object {
        const val MS_PER_SECOND = 1_000L
        const val BYTE_MASK = 0xFF
        const val MAX_LEVEL = 255f
    }
}
