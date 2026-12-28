package com.wander.android.data.repository

import com.wander.android.core.database.entity.FriendEntity
import com.wander.android.data.sources.agro.AgroProfile
import com.wander.android.data.sources.agro.FriendState
import org.junit.Assert.assertEquals
import org.junit.Test

class GraphChangeTest {

    @Test
    fun `a request made since the last read is news, once`() {
        val first = GraphChange.between(emptyList(), emptyList(), listOf(asking("ana")))
        assertEquals(listOf("ana"), first.requestedBy)

        val second = GraphChange.between(listOf(stored("ana", outgoing = false)), emptyList(), listOf(asking("Ana")))
        assertEquals(emptyList<String>(), second.requestedBy)
        assertEquals(setOf("Ana"), second.waiting)
    }

    @Test
    fun `somebody who said yes is news, an old friend is not`() {
        val before = listOf(stored("ana", outgoing = true), stored("bo", state = "accepted"))
        val change = GraphChange.between(before, listOf(friend("ana"), friend("bo")), emptyList())
        assertEquals(listOf("ana"), change.acceptedBy)
    }

    @Test
    fun `a request this account accepted or made is not announced to itself`() {
        val accepted = GraphChange.between(listOf(stored("ana", outgoing = false)), listOf(friend("ana")), emptyList())
        assertEquals(emptyList<String>(), accepted.acceptedBy)

        val made = GraphChange.between(emptyList(), emptyList(), listOf(asking("bo", outgoing = true)))
        assertEquals(emptyList<String>(), made.requestedBy)
        assertEquals(emptySet<String>(), made.waiting)
    }

    private fun friend(name: String) = profile(name, FriendState.ACCEPTED, outgoing = false)

    private fun asking(name: String, outgoing: Boolean = false) = profile(name, FriendState.PENDING, outgoing)

    private fun profile(name: String, state: FriendState, outgoing: Boolean) = AgroProfile(
        username = name,
        displayName = null,
        bio = null,
        avatarUrl = null,
        createdAt = "",
        friendState = state,
        outgoing = outgoing,
        showNowPlaying = false,
        showStats = false,
        discoverable = false
    )

    private fun stored(name: String, state: String = "pending", outgoing: Boolean = false) = FriendEntity(
        username = name,
        displayName = null,
        bio = null,
        avatarUrl = null,
        state = state,
        outgoing = outgoing,
        showNowPlaying = false,
        showStats = false,
        syncedAt = 0
    )
}
