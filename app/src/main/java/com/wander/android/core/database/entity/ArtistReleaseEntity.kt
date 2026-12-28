package com.wander.android.core.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * A record a followed artist put out lately, with the verdict on whether it is new music.
 *
 * Reissues are kept too, with [isNew] false: deciding costs a request, and a row is what stops the
 * same old record being looked up again at every check.
 */
@Entity(tableName = "artist_releases", indices = [Index("artistId"), Index("releasedOn")])
data class ArtistReleaseEntity(
    /** The record at its source, such as `deezer:302127`. */
    @PrimaryKey val id: String,
    val artistId: String,
    val title: String,
    /** A `ReleaseKind` name. */
    val kind: String,
    /** The day it came out, as an epoch day. */
    val releasedOn: Long,
    val artworkUrl: String?,
    val isNew: Boolean,
    /** When a notification said so, in epoch milliseconds; null while none has. */
    val announcedAt: Long? = null
)
