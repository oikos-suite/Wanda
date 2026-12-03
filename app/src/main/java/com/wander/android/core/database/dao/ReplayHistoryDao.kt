package com.wander.android.core.database.dao

import androidx.room.Dao
import androidx.room.Query

/** When a track was first played: the day it was discovered. */
data class FirstPlay(val title: String, val artist: String, val firstAt: Long)

/** What Agro Replay reads from history beyond the year itself. */
@Dao
interface ReplayHistoryDao {

    /**
     * The first play of every track played before [before], one row per title and artist.
     *
     * Lets the number one song's card say when it was discovered, which is usually before the
     * recap year. Grouped on the names rather than the track id, because the same song can sit
     * under several ids across sources and the recap ranks it by its names.
     */
    @Query(
        """
        SELECT t.title AS title, t.artist AS artist, MIN(h.playedAt) AS firstAt FROM history h
        INNER JOIN tracks t ON t.id = h.trackId
        WHERE h.playedAt < :before
        GROUP BY t.title, t.artist
        """
    )
    suspend fun firstPlaysBefore(before: Long): List<FirstPlay>
}
