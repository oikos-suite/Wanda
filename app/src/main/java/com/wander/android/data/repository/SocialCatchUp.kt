package com.wander.android.data.repository

import com.wander.android.core.notification.DropNotifier
import com.wander.android.core.notification.FriendNotifier
import com.wander.android.data.sources.agro.FriendEvent
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Finds out what friends did while the app was closed, and says so: songs sent, requests made or
 * accepted, and blend invitations.
 *
 * Agro pushes all of these over the sync socket, which is open only while Wanda is on screen. Each
 * is also kept by the server, so this asks for the lists and announces what this device had not
 * stored yet. Whatever came in over the socket, or was already on screen, is stored and stays quiet.
 *
 * It tidies up too. A request answered or a song heard on another device takes its notification
 * down here, instead of leaving one that no longer means anything.
 */
@Singleton
internal class SocialCatchUp @Inject constructor(
    private val social: SocialRepository,
    private val drops: DropsRepository,
    private val blends: BlendRepository,
    private val friendNotifier: FriendNotifier,
    private val dropNotifier: DropNotifier
) {
    /** Each list on its own, so one the server refuses does not silence the others. */
    suspend fun run() {
        social.refreshGraph().onSuccess { change ->
            friendNotifier.keepRequestsFrom(change.waiting)
            change.requestedBy.forEach { friendNotifier.announce(FriendEvent.Requested(it)) }
            change.acceptedBy.forEach { friendNotifier.announce(FriendEvent.Accepted(it)) }
        }
        drops.refreshInbox().onSuccess { inbox ->
            dropNotifier.keepThreadsFrom(inbox.unreadFrom)
            dropNotifier.announce(inbox.arrived)
        }
        blends.refreshInvites().onSuccess { fresh -> fresh.forEach { friendNotifier.announceBlendInvite(it) } }
    }
}
