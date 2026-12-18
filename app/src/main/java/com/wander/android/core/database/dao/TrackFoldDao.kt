package com.wander.android.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import com.wander.android.core.database.entity.TrackEntity
import com.wander.android.core.database.entity.TrackFoldEntity
import kotlinx.coroutines.flow.Flow

/** What `LibraryFold` reads to decide the folds, and the folds it writes. */
@Dao
interface TrackFoldDao {

    /**
     * Changes when a fold could: a row joins or leaves the collection, a like or a download moves,
     * or the user's pins or the fingerprinter's links change. Aggregates only, so the re-run Room
     * does on every play reads no row into memory.
     */
    @Query(
        """
        SELECT COUNT(*) || ':' || TOTAL(isLiked) || ':' || TOTAL(isDownloaded) || ':' ||
            TOTAL(durationMs) || ':' || IFNULL(MAX(addedTimestamp), 0) || ':' ||
            (SELECT COUNT(*) FROM recording_splits) || ':' || (SELECT COUNT(*) FROM recording_links)
        FROM tracks WHERE $FOLD_CANDIDATES
        """
    )
    fun observeStamp(): Flow<String>

    /** The rows a fold is decided over, read whole in one snapshot. */
    @Transaction
    @Query("SELECT * FROM tracks WHERE $FOLD_CANDIDATES")
    suspend fun candidates(): List<TrackEntity>

    @Query("SELECT * FROM track_folds")
    suspend fun getAllOnce(): List<TrackFoldEntity>

    /** The ids shown as one song with [trackId], itself excluded. */
    @Query(
        """
        SELECT trackId FROM track_folds
        WHERE keeperId = (SELECT IFNULL((SELECT keeperId FROM track_folds WHERE trackId = :trackId), :trackId))
        UNION
        SELECT keeperId FROM track_folds WHERE trackId = :trackId
        """
    )
    suspend fun foldMatesOf(trackId: String): List<String>

    @Query("DELETE FROM track_folds")
    suspend fun clear()

    @Insert
    suspend fun insert(folds: List<TrackFoldEntity>)

    @Transaction
    suspend fun replaceAll(folds: List<TrackFoldEntity>) {
        clear()
        if (folds.isNotEmpty()) insert(folds)
    }
}

/** Songs that are the user's: in the collection, liked or downloaded. */
internal const val FOLD_CANDIDATES =
    "isEpisode = 0 AND (isLibrary = 1 OR isLiked = 1 OR isDownloaded = 1)"
