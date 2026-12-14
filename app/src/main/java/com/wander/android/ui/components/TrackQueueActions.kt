package com.wander.android.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Check
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import com.wander.android.data.model.UnifiedTrack
import kotlinx.coroutines.delay

/**
 * "Play next" and "Add to queue". Once one is tapped its tile turns into a check that says where
 * the track went ([queued]) and the menu closes a beat later, so the tap is answered where it was
 * made instead of the menu simply vanishing. A second tap while it shows does nothing.
 */
internal fun queueActions(
    names: TrackActionNames,
    queued: QueueKind?,
    callbacks: TrackActionCallbacks,
    onQueued: (QueueKind) -> Unit
): List<MenuAction> {
    fun action(
        kind: QueueKind,
        icon: ImageVector,
        label: String,
        answer: String,
        emphasis: ActionEmphasis,
        queue: () -> Unit
    ) = if (queued == kind) {
        MenuAction(Icons.Rounded.Check, answer, emphasis, selected = true) {}
    } else {
        MenuAction(icon, label, emphasis) {
            if (queued == null) {
                queue()
                onQueued(kind)
            }
        }
    }
    return listOf(
        action(
            QueueKind.NEXT,
            Icons.AutoMirrored.Rounded.PlaylistAdd,
            names.playNext,
            names.answerNext,
            ActionEmphasis.PRIMARY,
            callbacks.onPlayNext
        ),
        action(
            QueueKind.END,
            Icons.AutoMirrored.Rounded.QueueMusic,
            names.queue,
            names.answerQueued,
            ActionEmphasis.SECONDARY,
            callbacks.onAddToQueue
        )
    )
}

/** Where an open menu just queued its track, if it did, and how its queue actions say they did. */
internal class MenuQueueAnswer(val queued: QueueKind?, val onQueued: (QueueKind) -> Unit)

/**
 * The menu's side of a queue action's answer: the tile's check while it shows, the menu closing a
 * beat later ([animatedDismiss]), and the answer handed on ([QueueAnswer.publish]) once the menu
 * has gone, for the cover's flight and the mini player's line.
 */
@Composable
internal fun rememberMenuQueueAnswer(track: UnifiedTrack, animatedDismiss: () -> Unit): MenuQueueAnswer {
    var queued by remember { mutableStateOf<QueuedTrack?>(null) }
    DisposableEffect(Unit) { onDispose { queued?.let(QueueAnswer::publish) } }
    LaunchedEffect(queued) {
        if (queued != null) {
            delay(QUEUE_ANSWER_BEAT_MS)
            animatedDismiss()
        }
    }
    return MenuQueueAnswer(queued?.kind) { kind ->
        queued = QueuedTrack(track.title, track.artworkUrl, kind, QueueAnswer.menuCover, System.nanoTime())
    }
}

/** How long a queue action's check shows on its tile before the menu closes. */
private const val QUEUE_ANSWER_BEAT_MS = 450L
