package com.wander.android.ui.components.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.wander.android.core.playback.PlaybackState
import com.wander.android.core.playback.PlayerConnection
import com.wander.android.core.playback.indexInPlayOrder

/** The sideways drags that skip, on the docked strip and on the full player's cover. */
internal class PlayerSwipes(val mini: Modifier, val full: Modifier, val neighbours: CoverNeighbours)

/**
 * The neighbours are the ones in play order, not index order: under shuffle the cover a swipe
 * reveals has to be the track the skip actually lands on.
 *
 * @param isCarousel the full player's cover scrolls itself and needs no drag of its own.
 * @param waitInSight see [CoverNeighbours.waitInSight].
 */
@Composable
internal fun rememberPlayerSwipes(
    swipe: TrackSwipeState,
    playback: PlaybackState,
    playerConnection: PlayerConnection,
    isCarousel: Boolean,
    waitInSight: Boolean
): PlayerSwipes {
    val restartsCurrent = remember(swipe.isSwiping) { swipe.isSwiping && playerConnection.restartsOnPrevious }
    val before = playback.indexInPlayOrder(-1)?.let(playback.queue::getOrNull)
    val after = playback.indexInPlayOrder(1)?.let(playback.queue::getOrNull)
    val previousUrl = if (restartsCurrent) playback.shownTrack?.artworkUrl else before?.artworkUrl

    val mini = Modifier.swipeToChangeTrack(
        state = swipe,
        onNext = playerConnection::next,
        onPrevious = {
            val restarts = playerConnection.restartsOnPrevious
            playerConnection.previous()
            if (restarts) swipe.clearPending()
        },
        nextArtworkUrl = after?.artworkUrl,
        previousArtworkUrl = previousUrl,
        canNext = after != null,
        canPrevious = restartsCurrent || before != null,
        exitDistance = DockedExitDistance
    )
    val full = if (isCarousel) {
        Modifier
    } else {
        Modifier.swipeToChangeTrack(
            state = swipe,
            onNext = playerConnection::next,
            onPrevious = playerConnection::previousTrack,
            nextArtworkUrl = after?.artworkUrl,
            previousArtworkUrl = previousUrl,
            canNext = after != null,
            canPrevious = before != null
        )
    }
    return PlayerSwipes(
        mini,
        full,
        CoverNeighbours(previousUrl.takeIf { before != null || restartsCurrent }, after?.artworkUrl, waitInSight)
    )
}
