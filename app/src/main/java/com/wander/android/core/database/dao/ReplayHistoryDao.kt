package com.wander.android.core.database.dao

import androidx.room.Dao
import androidx.room.Query

/** When a track was first played: the day it was discovered. */
data class FirstPlay(val title: String, val artist: String, val firstAt: Long)

/** What Agro Replay reads from history and the library beyond the year itself. */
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

    /** A cover for an album by its names, for the album crate. Any track of it that has one. */
    @Query(
        """
        SELECT artworkUrl FROM tracks
        WHERE album = :album COLLATE NOCASE AND artist = :artist COLLATE NOCASE
          AND artworkUrl IS NOT NULL AND artworkUrl != ''
        LIMIT 1
        """
    )
    suspend fun albumArtwork(album: String, artist: String): String?

    /** The release year the library knows for a song, for « ton époque ». */
    @Query(
        """
        SELECT year FROM tracks
        WHERE title = :title COLLATE NOCASE AND artist = :artist COLLATE NOCASE AND year > 0
        LIMIT 1
        """
    )
    suspend fun releaseYear(title: String, artist: String): Int?

    /**
     * A playable library track of [genre], for the genres card's tap. Random, so a second tap on
     * the same genre plays something else.
     */
    @Query(
        """
        SELECT id FROM tracks
        WHERE genre = :genre COLLATE NOCASE AND isLibrary = 1
          AND source NOT IN ('UNRESOLVED', 'AGRO', 'PODCAST')
        ORDER BY RANDOM() LIMIT 1
        """
    )
    suspend fun trackOfGenre(genre: String): String?

    /** A playable track by its names, the library's own copy first. */
    @Query(
        """
        SELECT id FROM tracks
        WHERE title = :title COLLATE NOCASE AND artist = :artist COLLATE NOCASE
          AND source NOT IN ('UNRESOLVED', 'AGRO', 'PODCAST')
        ORDER BY isLibrary DESC LIMIT 1
        """
    )
    suspend fun playableTrack(title: String, artist: String): String?
}
