package com.wander.android.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.wander.android.core.database.entity.PendingPlaylistEditEntity
import kotlinx.coroutines.flow.Flow

/** The outbox of playlist edits a backend has not taken yet; see `PlaylistEditOutbox`. */
@Dao
interface PlaylistEditDao {

    @Insert
    suspend fun queue(edit: PendingPlaylistEditEntity): Long

    /** Every edit still owed, oldest first: they are sent in the order they were made. */
    @Query("SELECT * FROM pending_playlist_edits ORDER BY id ASC")
    suspend fun pending(): List<PendingPlaylistEditEntity>

    @Query("SELECT * FROM pending_playlist_edits WHERE playlistId = :playlistId ORDER BY id ASC")
    suspend fun pendingFor(playlistId: String): List<PendingPlaylistEditEntity>

    /** How many edits are still owed, for the library to say so. */
    @Query("SELECT COUNT(*) FROM pending_playlist_edits")
    fun observeCount(): Flow<Int>

    @Query("DELETE FROM pending_playlist_edits WHERE id = :id")
    suspend fun settle(id: Long)

    /** Drops what is still owed to a playlist that is gone, or that was given up on. */
    @Query("DELETE FROM pending_playlist_edits WHERE playlistId = :playlistId")
    suspend fun forget(playlistId: String)

    @Query("UPDATE pending_playlist_edits SET attempts = attempts + 1 WHERE id = :id")
    suspend fun countAttempt(id: Long)
}
