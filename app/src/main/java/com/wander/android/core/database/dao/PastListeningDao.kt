package com.wander.android.core.database.dao

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Query
import com.wander.android.core.database.entity.TrackEntity

/** What was listened to at a given moment in the past, read from the play history for Home. */
@Dao
interface PastListeningDao {

    /**
     * Every track played between [since] and [until], once each, in the order it was first heard
     * in that window, with how many times it played there.
     *
     * Half-open, like `HistoryDao.getPlaysBetween`. Hidden plays were taken out of the history on
     * purpose, and a live stream has nothing to play again. `INNER JOIN` because a play whose
     * track has since left the library has nothing to show.
     */
    @Query(
        """
        SELECT t.*, COUNT(*) AS timesPlayed, MIN(h.playedAt) AS firstPlayedAt
        FROM history h
        INNER JOIN tracks t ON t.id = h.trackId
        WHERE h.hidden = 0 AND h.playedAt >= :since AND h.playedAt < :until AND t.isLive = 0
        GROUP BY h.trackId
        ORDER BY firstPlayedAt ASC
        LIMIT :limit
        """
    )
    suspend fun playedBetween(since: Long, until: Long, limit: Int): List<PastPlay>
}

/** One track as heard in a past window: see [PastListeningDao.playedBetween]. */
data class PastPlay(
    @Embedded val track: TrackEntity,
    val timesPlayed: Int,
    val firstPlayedAt: Long
)
