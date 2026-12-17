package com.wander.android.data.repository

import com.wander.android.core.database.entity.PendingPlaylistEditEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private const val ADD = PendingPlaylistEditEntity.ADD
private const val REMOVE = PendingPlaylistEditEntity.REMOVE
private const val MOVE = PendingPlaylistEditEntity.MOVE

class PlaylistEditOverlayTest {

    private fun edit(kind: String, trackIds: String? = null, from: Int? = null, to: Int? = null) =
        PendingPlaylistEditEntity(
            playlistId = "navidrome:p",
            kind = kind,
            trackIds = trackIds,
            fromIndex = from,
            toIndex = to,
            queuedAt = 0
        )

    private fun apply(ids: List<String>, edit: PendingPlaylistEditEntity) = PlaylistEditOverlay.apply(ids, edit)

    private val list = listOf("a", "b", "c", "d")

    @Test
    fun additionsGoAtTheEnd() {
        assertEquals(list + listOf("x", "y"), apply(list, edit(ADD, "x,y")))
    }

    @Test
    fun aRemovalFindsItsEntryWhereItIsNow() {
        // Removed at 1 here, but the server has since put another song in front of it.
        val server = listOf("z", "a", "b", "c", "d")
        assertEquals(listOf("z", "a", "c", "d"), apply(server, edit(REMOVE, "b", from = 1)))
    }

    @Test
    fun aRemovedEntryAlreadyGoneLeavesTheListAlone() {
        assertEquals(list, apply(list, edit(REMOVE, "q", from = 1)))
        assertNull(PlaylistEditOverlay.locate(list, edit(REMOVE, "q", from = 1)))
    }

    @Test
    fun aSongListedTwiceLosesTheCopyThatWasTapped() {
        val twice = listOf("a", "b", "a", "c")
        assertEquals(listOf("a", "b", "c"), apply(twice, edit(REMOVE, "a", from = 2)))
    }

    @Test
    fun movesAndRemovalsReplayInOrder() {
        val edits = listOf(
            edit(MOVE, "d", from = 3, to = 0),
            edit(REMOVE, "b", from = 2),
            edit(ADD, "e")
        )
        assertEquals(listOf("d", "a", "c", "e"), PlaylistEditOverlay.applyAll(list, edits))
    }

    @Test
    fun aMovePastTheEndStopsAtTheEnd() {
        assertEquals(listOf("b", "c", "d", "a"), apply(list, edit(MOVE, "a", from = 0, to = 9)))
    }
}
