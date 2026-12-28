package com.wander.android.data.repository

import com.wander.android.core.database.entity.FriendEntity
import com.wander.android.data.sources.agro.AgroProfile

/**
 * What a re-read of the friend graph found that was not there at the last one.
 *
 * The sync socket says these things as they happen, but only while the app is on screen. Comparing
 * what the server answers with what Room held is how the rest are noticed.
 */
internal data class GraphChange(
    /** Everybody now waiting on this account's answer. */
    val waiting: Set<String>,
    /** Those of [waiting] who asked since the last read. */
    val requestedBy: List<String>,
    /** People this account had asked, who have said yes. */
    val acceptedBy: List<String>
) {
    companion object {
        fun between(before: List<FriendEntity>, friends: List<AgroProfile>, requests: List<AgroProfile>): GraphChange {
            val pending = before.filter { it.state == "pending" }
            val asked = pending.filterNot { it.outgoing }.mapTo(HashSet()) { it.username.lowercase() }
            val asking = pending.filter { it.outgoing }.mapTo(HashSet()) { it.username.lowercase() }
            val incoming = requests.filterNot { it.outgoing }.map { it.username }
            return GraphChange(
                waiting = incoming.toSet(),
                requestedBy = incoming.filter { it.lowercase() !in asked },
                acceptedBy = friends.map { it.username }.filter { it.lowercase() in asking }
            )
        }
    }
}
