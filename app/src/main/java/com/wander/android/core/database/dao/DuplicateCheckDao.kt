package com.wander.android.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.wander.android.core.database.entity.DuplicateCheckEntity

/** Which fingerprinted tracks have been compared for duplicates; see [DuplicateCheckEntity]. */
@Dao
interface DuplicateCheckDao {

    /**
     * Fingerprinted tracks not compared yet as they are now: never, or before their fingerprint or
     * their declared duration changed. Each comes back as the row to [put] once it is compared.
     */
    @Query(
        """
        SELECT e.trackId, e.computedAt, t.durationMs FROM track_embeddings e
        JOIN tracks t ON t.id = e.trackId
        LEFT JOIN duplicate_checks c ON c.trackId = e.trackId
        WHERE e.model = :model AND e.version = :version
          AND (c.trackId IS NULL OR c.computedAt != e.computedAt OR c.durationMs != t.durationMs)
        LIMIT :limit
        """
    )
    suspend fun unchecked(model: String, version: Int, limit: Int): List<DuplicateCheckEntity>

    /** [trackId] as it is now, to [put] once it is compared; null when it has no fingerprint. */
    @Query(
        """
        SELECT e.trackId, e.computedAt, t.durationMs FROM track_embeddings e
        JOIN tracks t ON t.id = e.trackId
        WHERE e.trackId = :trackId AND e.model = :model AND e.version = :version
        """
    )
    suspend fun asItIs(trackId: String, model: String, version: Int): DuplicateCheckEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(check: DuplicateCheckEntity)
}
