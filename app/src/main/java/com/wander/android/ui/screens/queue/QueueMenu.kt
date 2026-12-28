package com.wander.android.ui.screens.queue

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.wander.android.R
import com.wander.android.core.playback.PlaybackState
import com.wander.android.ui.components.ConfirmDialog
import com.wander.android.ui.components.WandaMenu
import com.wander.android.ui.components.newplaylist.NewPlaylistSheet
import com.wander.android.ui.components.newplaylist.plainSourceFor

/**
 * What the queue offers as a whole: the other list, the evening's timeline, saving it as a playlist
 * and clearing it. Clearing still asks first, since a long queue built by hand is gone in one tap
 * otherwise, and is not offered while a jam or a listen-along owns the order.
 */
@Composable
internal fun QueueMenu(tab: QueueTab, evening: EveningView, timeline: TimelineInput, onTab: (QueueTab) -> Unit) {
    val state = timeline.state
    var isOpen by remember { mutableStateOf(false) }
    var naming by rememberSaveable { mutableStateOf(false) }
    var confirming by remember { mutableStateOf(false) }
    val pick: (() -> Unit) -> () -> Unit = { action -> { isOpen = false; action() } }

    Box {
        IconButton(onClick = { isOpen = true }) {
            Icon(Icons.Rounded.MoreVert, stringResource(R.string.common_more_options))
        }
        WandaMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
            if (tab == QueueTab.UP_NEXT) {
                Choice(QueueTab.HISTORY.icon, QueueTab.HISTORY.label, pick { onTab(QueueTab.HISTORY) })
                val label = if (evening.isShown) R.string.queue_timeline_hide else R.string.queue_timeline_show
                Choice(Icons.Rounded.Timeline, label, pick { evening.toggle() })
            } else {
                Choice(QueueTab.UP_NEXT.icon, QueueTab.UP_NEXT.label, pick { onTab(QueueTab.UP_NEXT) })
            }
            if (state.queue.isNotEmpty()) {
                val save = pick { naming = true }
                Choice(Icons.AutoMirrored.Rounded.PlaylistAdd, R.string.queue_save_as_playlist, save)
                if (!state.orderLocked) {
                    Choice(Icons.Rounded.DeleteSweep, R.string.action_clear_queue, pick { confirming = true }, true)
                }
            }
        }
    }
    if (naming) SaveQueue(state) { naming = false }
    if (confirming) {
        ConfirmDialog(
            title = stringResource(R.string.confirm_clear_queue_title),
            message = pluralStringResource(
                R.plurals.confirm_clear_queue_message,
                state.queue.size,
                state.queue.size
            ),
            confirmLabel = stringResource(R.string.action_clear_queue),
            onConfirm = { timeline.playerConnection.clearQueue() },
            onDismiss = { confirming = false }
        )
    }
}

@Composable
private fun Choice(icon: ImageVector, @StringRes label: Int, onClick: () -> Unit, removes: Boolean = false) {
    val error = MaterialTheme.colorScheme.error
    DropdownMenuItem(
        text = { Text(stringResource(label)) },
        leadingIcon = { Icon(icon, contentDescription = null) },
        colors = if (removes) {
            MenuDefaults.itemColors(textColor = error, leadingIconColor = error)
        } else {
            MenuDefaults.itemColors()
        },
        onClick = onClick
    )
}

/** The songs are read when the sheet's Create is pressed, so one that ended in between is still saved. */
@Composable
private fun SaveQueue(state: PlaybackState, onDone: () -> Unit) = NewPlaylistSheet(
    onCreated = { onDone() },
    onDismiss = onDone,
    tracks = state.queue,
    plainSource = plainSourceFor(state.queue),
    allowBlend = false
)
