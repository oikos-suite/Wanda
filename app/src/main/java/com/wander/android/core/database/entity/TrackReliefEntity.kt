package com.wander.android.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * The shape of a track: how loud it is along its length, as [levels], one byte per equal slice of
 * the first [coveredMs] of audio (0 quiet, 255 its loudest slice).
 *
 * Measured from the same whole-track decode the neural fingerprint makes, so it costs nothing on
 * its own for a track being fingerprinted. Its own table, like the fingerprint, because `tracks`
 * is rewritten from the backend on every refetch. [version] marks how it was measured: a row from
 * another version is treated as absent and measured again.
 */
@Entity(tableName = "track_reliefs")
data class TrackReliefEntity(
    @PrimaryKey val trackId: String,
    val levels: ByteArray,
    val coveredMs: Long,
    val version: Int
) {
    // A data class compares a ByteArray by identity; these compare its contents.
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is TrackReliefEntity) return false
        return trackId == other.trackId && levels.contentEquals(other.levels) &&
            coveredMs == other.coveredMs && version == other.version
    }

    override fun hashCode(): Int = ((trackId.hashCode() * 31 + levels.contentHashCode()) * 31 + coveredMs.hashCode()) *
        31 + version
}
