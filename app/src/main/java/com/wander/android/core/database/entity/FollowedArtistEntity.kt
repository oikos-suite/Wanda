package com.wander.android.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * An artist this account follows, kept here so releases can be checked while the Agro server is out
 * of reach: a server at home does not answer from a train, and the records still come out.
 */
@Entity(tableName = "followed_artists")
data class FollowedArtistEntity(
    /** Agro's id for the artist. */
    @PrimaryKey val artistId: String,
    val name: String,
    /** The artist's id at a source, such as `ytm:UC…`, when the follow carries one. */
    val externalId: String?,
    /**
     * The day this device first saw the follow, as an epoch day. Nothing released before it is
     * announced: following an artist is not a request to hear about last week.
     */
    val followedOn: Long,
    /** The artist on Deezer, or null while none has been found. */
    val deezerId: String? = null,
    /** When the discography was last read, in epoch milliseconds; null when it never was. */
    val checkedAt: Long? = null
)
