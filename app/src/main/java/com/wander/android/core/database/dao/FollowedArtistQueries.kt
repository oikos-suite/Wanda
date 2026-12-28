package com.wander.android.core.database.dao

import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.wander.android.core.database.entity.FollowedArtistEntity

/** The artists followed, one row each. Part of [ArtistReleaseDao], which keeps their releases in step. */
interface FollowedArtistQueries {

    /** Longest unchecked first. */
    @Query("SELECT * FROM followed_artists ORDER BY checkedAt")
    suspend fun followed(): List<FollowedArtistEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertFollows(rows: List<FollowedArtistEntity>)

    @Query("UPDATE followed_artists SET name = :name, externalId = :externalId WHERE artistId = :artistId")
    suspend fun rename(artistId: String, name: String, externalId: String?)

    @Query("UPDATE followed_artists SET deezerId = :deezerId, checkedAt = :at WHERE artistId = :artistId")
    suspend fun markChecked(artistId: String, deezerId: String?, at: Long)

    @Query("DELETE FROM followed_artists WHERE artistId = :artistId")
    suspend fun deleteFollow(artistId: String)

    @Query("DELETE FROM followed_artists")
    suspend fun clearFollows()
}
