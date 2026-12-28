package com.wander.android.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import com.wander.android.core.database.entity.AlbumEntity
import com.wander.android.data.model.SourceType

/** The columns library search matches a track on; see `LibrarySearchIndex`. */
data class TrackSearchRow(
    val id: String,
    val source: SourceType,
    val title: String,
    val artist: String,
    val album: String?,
    val playCount: Int
)

/** The columns library search matches an album on. */
data class AlbumSearchRow(val id: String, val title: String, val artist: String)

/** An artist in the library, and how many of the library's songs from one source are theirs. */
data class ArtistSearchRow(
    val name: String,
    val artistId: String?,
    val source: SourceType,
    val trackCount: Int,
    val plays: Int
)

/**
 * The reads behind library search: every row's searchable text, once per rebuild of the index,
 * and the full rows of the few that matched.
 *
 * The matching itself is done in memory rather than with `LIKE`, which can neither ignore accents
 * nor look for several words across title, artist and album, nor forgive a typo.
 */
@Dao
interface LibrarySearchDao {

    @Query("SELECT id, source, title, artist, album, playCount FROM tracks WHERE source != 'UNRESOLVED'")
    suspend fun trackRows(): List<TrackSearchRow>

    @Query("SELECT id, title, artist FROM albums WHERE isLibrary = 1")
    suspend fun albumRows(): List<AlbumSearchRow>

    @Query(
        """
        SELECT artist AS name, MAX(artistId) AS artistId, source, COUNT(*) AS trackCount, SUM(playCount) AS plays
        FROM tracks WHERE $LIBRARY_TRACKS AND TRIM(artist) != ''
        GROUP BY artist COLLATE NOCASE, source
        """
    )
    suspend fun artistRows(sources: List<SourceType>): List<ArtistSearchRow>

    @Query("SELECT * FROM albums WHERE id IN (:ids)")
    suspend fun albumsByIds(ids: List<String>): List<AlbumEntity>
}
