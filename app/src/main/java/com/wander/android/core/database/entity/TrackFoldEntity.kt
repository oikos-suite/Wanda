package com.wander.android.core.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * A library row shown as another: [trackId] is a copy of the song [keeperId] already stands for.
 *
 * Its own table rather than a column on `tracks`, because every sync and every search rewrites
 * track rows from what a backend sent, and a column would be wiped by the next upsert. Written
 * whole by `LibraryFold` and read only by the Library's queries; nothing is deleted from `tracks`,
 * so a fold that should not have happened undoes itself the moment its rows are kept apart.
 */
@Entity(
    tableName = "track_folds",
    indices = [Index(value = ["keeperId"])]
)
data class TrackFoldEntity(
    @PrimaryKey val trackId: String,
    val keeperId: String
)
