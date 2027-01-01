package com.wander.android.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * That a fingerprinted track has been compared with the rest of the library for duplicates, and
 * what it was then: the fingerprint of [computedAt], on a track declaring [durationMs].
 *
 * Those two are all the comparison reads of a track, so a row that still matches them is a track
 * whose answer cannot have changed on its own side; and a track that changes, or arrives, is
 * compared with every other when its own turn comes. Its own table because `recording_links`
 * cannot say it: a track with no duplicate and a track never looked at are the same absence there.
 *
 * A change to what counts as a duplicate has to empty this table, in a migration.
 */
@Entity(tableName = "duplicate_checks")
data class DuplicateCheckEntity(
    @PrimaryKey val trackId: String,
    val computedAt: Long,
    val durationMs: Long
)
