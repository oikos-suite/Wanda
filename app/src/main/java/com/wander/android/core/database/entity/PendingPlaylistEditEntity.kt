package com.wander.android.core.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * An edit to a backend's playlist (Navidrome, YouTube Music, Deezer) made in Wanda that the backend
 * has not taken yet. Applied to Room's copy at once, so the playlist reads edited offline, and
 * sent in the order made, oldest [id] first.
 *
 * - `ADD`: [trackIds] comma-joined, appended.
 * - `REMOVE`: the entry at [fromIndex], which held [trackIds] (one id) when it was removed.
 * - `MOVE`: the entry at [fromIndex], holding [trackIds] (one id), to [toIndex].
 * - `DETAILS`: [name] and [comment].
 * - `DELETE`: the playlist itself.
 *
 * The track id of a remove or a move is what is checked against the backend's list before sending,
 * so an entry that moved on the server in the meantime is found where it is now, not guessed at.
 */
@Entity(tableName = "pending_playlist_edits", indices = [Index("playlistId")])
data class PendingPlaylistEditEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val playlistId: String,
    val kind: String,
    val trackIds: String? = null,
    val fromIndex: Int? = null,
    val toIndex: Int? = null,
    val name: String? = null,
    val comment: String? = null,
    val attempts: Int = 0,
    val queuedAt: Long
) {
    fun ids(): List<String> = trackIds?.split(',')?.filter { it.isNotBlank() }.orEmpty()

    companion object {
        const val ADD = "ADD"
        const val REMOVE = "REMOVE"
        const val MOVE = "MOVE"
        const val DETAILS = "DETAILS"
        const val DELETE = "DELETE"
    }
}
