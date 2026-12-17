package com.wander.android.data.repository

import com.wander.android.core.database.entity.PendingPlaylistEditEntity

/**
 * What a pending edit does to a playlist's track ids, before its backend has taken it.
 *
 * Used both on Room's copy when the edit is made, and on the backend's answer while the edit is
 * still owed, so a playlist opened online between the two does not show the edit undone.
 */
internal object PlaylistEditOverlay {

    fun apply(ids: List<String>, edit: PendingPlaylistEditEntity): List<String> = when (edit.kind) {
        PendingPlaylistEditEntity.ADD -> ids + edit.ids()
        PendingPlaylistEditEntity.REMOVE -> ids.toMutableList().apply {
            locate(ids, edit)?.let { removeAt(it) }
        }
        PendingPlaylistEditEntity.MOVE -> ids.toMutableList().apply {
            locate(ids, edit)?.let { from -> add((edit.toIndex ?: from).coerceIn(0, lastIndex), removeAt(from)) }
        }
        else -> ids
    }

    fun applyAll(ids: List<String>, edits: List<PendingPlaylistEditEntity>): List<String> =
        edits.fold(ids) { current, edit -> apply(current, edit) }

    /**
     * Where the entry an edit names is in [ids] now: at the index it was edited at if it is still
     * there, else its occurrence nearest that index, else null (it is gone). An edit made on a list
     * Room never held names no entry, only the index.
     */
    fun locate(ids: List<String>, edit: PendingPlaylistEditEntity): Int? {
        val at = edit.fromIndex ?: 0
        val trackId = edit.ids().firstOrNull() ?: return at.takeIf { it in ids.indices }
        return ids.indices.filter { ids[it] == trackId }.minByOrNull { kotlin.math.abs(it - at) }
    }
}
