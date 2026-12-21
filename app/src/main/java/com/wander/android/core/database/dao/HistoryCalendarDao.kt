package com.wander.android.core.database.dao

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Query
import com.wander.android.core.database.entity.TrackEntity
import kotlinx.coroutines.flow.Flow

/**
 * The play log by calendar: a year's days, a month's songs, a day's plays. Only plays still in
 * History: a removed one is `hidden`, and counts for nothing here.
 */
@Dao
interface HistoryCalendarDao {

    /**
     * How often each cover was played on each day inside `[since, until)`. By cover rather than by
     * song, so a day spent with one album wears that album.
     */
    @Query(
        """
        SELECT CAST(strftime('%j', h.playedAt / 1000, 'unixepoch', 'localtime') AS INTEGER) AS dayOfYear,
               t.artworkUrl AS artworkUrl, COUNT(*) AS plays
        FROM history h INNER JOIN tracks t ON t.id = h.trackId
        WHERE h.hidden = 0 AND h.playedAt >= :since AND h.playedAt < :until
        GROUP BY dayOfYear, t.artworkUrl
        """
    )
    fun dayCovers(since: Long, until: Long): Flow<List<DayCover>>

    @Query(
        """
        SELECT t.*, COUNT(*) AS plays FROM history h INNER JOIN tracks t ON t.id = h.trackId
        WHERE h.hidden = 0 AND t.source != 'UNRESOLVED' AND h.playedAt >= :since AND h.playedAt < :until
        GROUP BY t.id ORDER BY plays DESC, MAX(h.playedAt) DESC LIMIT :limit
        """
    )
    fun mostPlayed(since: Long, until: Long, limit: Int): Flow<List<PlayedTimes>>

    /** Every play inside `[since, until)`, newest first, one row each. */
    @Query(
        """
        SELECT h.historyId AS historyId, h.playedAt AS playedAt, t.*
        FROM history h INNER JOIN tracks t ON t.id = h.trackId
        WHERE h.hidden = 0 AND h.playedAt >= :since AND h.playedAt < :until
        ORDER BY h.playedAt DESC
        """
    )
    fun playsBetween(since: Long, until: Long): Flow<List<HistoryTrackEntry>>

    @Query("SELECT MIN(h.playedAt) FROM history h INNER JOIN tracks t ON t.id = h.trackId WHERE h.hidden = 0")
    fun firstPlayAt(): Flow<Long?>

    /** The last play before [before]: which day to step back to. */
    @Query(
        """
        SELECT MAX(h.playedAt) FROM history h INNER JOIN tracks t ON t.id = h.trackId
        WHERE h.hidden = 0 AND h.playedAt < :before
        """
    )
    fun lastPlayBefore(before: Long): Flow<Long?>
}

/** One cover's plays on one day of a year, the 1st being the 1st of January. */
data class DayCover(val dayOfYear: Int, val artworkUrl: String?, val plays: Int)

/** A track and how often it was played. */
data class PlayedTimes(@Embedded val track: TrackEntity, val plays: Int)
