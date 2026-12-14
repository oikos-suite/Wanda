package com.wander.android.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Check
import androidx.compose.ui.graphics.vector.ImageVector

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
