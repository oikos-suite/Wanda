package com.wander.android.core.database.dao

import androidx.room.Query

/**
 * Who has been listened to lately, for Home's rail of artists. Apart from [HistoryDao], which is
 * at the file-size cap.
 */
interface ListenedArtistQueries {

    /**
     * Each artist credit played since [since], with how much it has been listened to, heaviest
     * first.
     *
     * A play counts for less the older it is: `halfLife / (halfLife + age)` is 1 for a play just
     * now, ½ for one [halfLife] ago and ⅓ for one twice that. A month spent on one artist then still
     * weighs, but this week's listening decides the front of the rail.
     *
     * Grouped on the credit without regard to case, since sources disagree on it. `artist` and
     * `artistId` are bare columns: with one `MAX()` in the query, SQLite takes them from the row of
     * the latest play, so the spelling and id are the ones heard last. Hidden plays were taken out
     * of the history on purpose, and episodes and live streams are not artists' songs.
     */
    @Query(
        """
        SELECT t.artist AS artist, t.artistId AS artistId, MAX(h.playedAt) AS lastPlayed,
            SUM(:halfLife / (:halfLife + (:now - h.playedAt) * 1.0)) AS weight
        FROM history h
        INNER JOIN tracks t ON t.id = h.trackId
        WHERE h.hidden = 0 AND h.playedAt >= :since
            AND t.isEpisode = 0 AND t.isLive = 0 AND TRIM(t.artist) != ''
        GROUP BY t.artist COLLATE NOCASE
        ORDER BY weight DESC
        LIMIT :limit
        """
    )
    suspend fun listenedCredits(since: Long, now: Long, halfLife: Long, limit: Int): List<ListenedCredit>
}

/** One artist credit as heard lately: see [ListenedArtistQueries.listenedCredits]. */
data class ListenedCredit(
    val artist: String,
    val artistId: String?,
    val lastPlayed: Long,
    val weight: Double
)
