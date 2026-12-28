package com.wander.android.core.database.dao

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.wander.android.core.database.entity.ArtistReleaseEntity
import com.wander.android.core.database.entity.FollowedArtistEntity
import kotlinx.coroutines.flow.Flow

/** The artists followed and what they put out lately. */
@Dao
interface ArtistReleaseDao : FollowedArtistQueries {

    @Query("DELETE FROM artist_releases WHERE artistId NOT IN (SELECT artistId FROM followed_artists)")
    suspend fun deleteOrphanReleases()

    /**
     * Makes the table agree with [rows], the server's whole answer. What is already here keeps its
     * day, its Deezer id and its last check; an artist no longer followed goes, releases included.
     */
    @Transaction
    suspend fun replaceFollows(rows: List<FollowedArtistEntity>) {
        val wanted = rows.mapTo(HashSet()) { it.artistId }
        followed().filterNot { it.artistId in wanted }.forEach { deleteFollow(it.artistId) }
        insertFollows(rows)
        rows.forEach { rename(it.artistId, it.name, it.externalId) }
        deleteOrphanReleases()
    }

    @Query("SELECT * FROM artist_releases WHERE artistId = :artistId")
    suspend fun releasesOf(artistId: String): List<ArtistReleaseEntity>

    /** `IGNORE`, so a record already announced is never made new again. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertReleases(rows: List<ArtistReleaseEntity>)

    /** New music that came out on [since] or later, newest first. */
    @Transaction
    @Query(
        """
        SELECT r.*, f.name AS artistName, f.externalId AS artistExternalId
        FROM artist_releases r JOIN followed_artists f ON f.artistId = r.artistId
        WHERE r.isNew = 1 AND r.releasedOn >= :since
        ORDER BY r.releasedOn DESC, r.id DESC
        """
    )
    fun observeNew(since: Long): Flow<List<FollowedRelease>>

    /** New music no notification has mentioned, out since [since] and since the artist was followed. */
    @Transaction
    @Query(
        """
        SELECT r.*, f.name AS artistName, f.externalId AS artistExternalId
        FROM artist_releases r JOIN followed_artists f ON f.artistId = r.artistId
        WHERE r.isNew = 1 AND r.announcedAt IS NULL AND r.releasedOn >= :since AND r.releasedOn >= f.followedOn
        ORDER BY r.releasedOn DESC, r.id DESC
        """
    )
    suspend fun unannounced(since: Long): List<FollowedRelease>

    @Query("UPDATE artist_releases SET announcedAt = :at WHERE id IN (:ids)")
    suspend fun markAnnounced(ids: List<String>, at: Long)

    @Query("DELETE FROM artist_releases WHERE releasedOn < :before")
    suspend fun prune(before: Long)

    @Transaction
    suspend fun clear() {
        clearFollows()
        deleteOrphanReleases()
    }
}

/** A release and who it is by. */
data class FollowedRelease(
    @Embedded val release: ArtistReleaseEntity,
    val artistName: String,
    val artistExternalId: String?
)
