package com.wander.android.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import com.wander.android.data.model.SourceType

/** How much the library holds, counted without reading a row of it. For the bug report. */
@Dao
interface LibrarySizeDao {

    @Query("SELECT source, COUNT(*) AS tracks FROM tracks GROUP BY source ORDER BY tracks DESC")
    suspend fun tracksBySource(): List<SourceSize>

    @Query("SELECT COUNT(*) FROM albums")
    suspend fun albums(): Int

    /** Wanda's own playlists, and its copies of those kept by a server or a service. */
    @Query("SELECT (SELECT COUNT(*) FROM local_playlists) + (SELECT COUNT(*) FROM remote_playlists)")
    suspend fun playlists(): Int

    @Query("SELECT COUNT(*) FROM history")
    suspend fun plays(): Int
}

data class SourceSize(val source: SourceType, val tracks: Int)
