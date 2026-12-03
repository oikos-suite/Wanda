package com.wander.android.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.wander.android.core.database.entity.HistoryEntity
import com.wander.android.core.database.entity.TrackEntity

/** A play made on this device, as much of it as telling it apart from an imported one takes. */
data class OwnPlay(
    val playedAt: Long,
    val title: String,
    val artist: String,
    val durationMs: Long
)

/**
 * What importing listening history from Last.fm or ListenBrainz reads and writes.
 *
 * Its own DAO rather than more of [HistoryDao]: the import is the only thing that writes plays in
 * bulk, or writes plays for tracks no source has.
 */
@Dao
interface HistoryImportDao {

    /** Which of [uids] are already in the history: imported before, by any run. */
    @Query("SELECT importUid FROM history WHERE importUid IN (:uids)")
    suspend fun knownImportUids(uids: List<String>): List<String>

    /** Plays made here, not imported, counted between [from] and [until] (epoch ms, inclusive). */
    @Query(
        """
        SELECT h.playedAt AS playedAt, t.title AS title, t.artist AS artist, t.durationMs AS durationMs
        FROM history h INNER JOIN tracks t ON t.id = h.trackId
        WHERE h.importUid IS NULL AND h.playedAt BETWEEN :from AND :until
        """
    )
    suspend fun ownPlaysBetween(from: Long, until: Long): List<OwnPlay>

    /**
     * A playable track with exactly this title and artist, ignoring case, library tracks first.
     * Null when none: the import then keeps the play on a placeholder.
     */
    @Query(
        """
        SELECT id FROM tracks
        WHERE title = :title COLLATE NOCASE AND artist = :artist COLLATE NOCASE
          AND source NOT IN ('UNRESOLVED', 'AGRO', 'PODCAST')
        ORDER BY isLibrary DESC LIMIT 1
        """
    )
    suspend fun playableTrackId(title: String, artist: String): String?

    /** Placeholders for tracks no source has. Ignored when one already exists for the same listen. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPlaceholders(tracks: List<TrackEntity>)

    /** Ignored per row when its [HistoryEntity.importUid] is already there. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPlays(plays: List<HistoryEntity>): List<Long>
}
