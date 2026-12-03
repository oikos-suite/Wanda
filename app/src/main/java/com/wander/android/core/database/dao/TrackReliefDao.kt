package com.wander.android.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.wander.android.core.database.entity.TrackReliefEntity
import kotlinx.coroutines.flow.Flow

/** The tracks' shapes, for the player's relief; see [TrackReliefEntity]. */
@Dao
interface TrackReliefDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(relief: TrackReliefEntity)

    @Query("SELECT * FROM track_reliefs WHERE trackId = :trackId AND version = :version")
    fun observe(trackId: String, version: Int): Flow<TrackReliefEntity?>

    /**
     * Music tracks with no shape of this [version] yet. Every one, not a page: the fingerprint
     * sweep narrows them to the tracks it can measure and backs off from the ones it cannot, as it
     * does for its other measurements. Live streams and podcast episodes have no relief.
     */
    @Query(
        """
        SELECT t.id FROM tracks t
        LEFT JOIN track_reliefs r ON r.trackId = t.id AND r.version = :version
        WHERE t.isLive = 0 AND t.isEpisode = 0 AND r.trackId IS NULL
        """
    )
    suspend fun unshaped(version: Int): List<String>
}
