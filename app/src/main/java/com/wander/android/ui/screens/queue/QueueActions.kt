package com.wander.android.ui.screens.queue

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.wander.android.R
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.ui.components.ActionEmphasis
import com.wander.android.ui.components.ConfirmDialog
import com.wander.android.ui.components.ConnectedGroup
import com.wander.android.ui.components.ConnectedSize
import com.wander.android.ui.components.MenuAction
import com.wander.android.ui.components.newplaylist.NewPlaylistSheet
import com.wander.android.ui.components.newplaylist.plainSourceFor

/**
 * What the queue offers as a whole, as one connected row above the list: save it as a playlist,
 * and clear it, in the error colour like every removing action in the menus. Clearing still asks
 * first — a long queue built by hand is gone in one tap otherwise — and is not offered at all when
 * [canClear] is false, which is while something else (a jam, a listen-along) owns the order.
 */
@Composable
internal fun QueueActions(
    queue: List<UnifiedTrack>,
    canClear: Boolean,
    onClearQueue: () -> Unit,
    modifier: Modifier = Modifier
) {
    var naming by rememberSaveable { mutableStateOf(false) }
    var confirming by remember { mutableStateOf(false) }

    val save = MenuAction(
        icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
        label = stringResource(R.string.queue_save_as_playlist),
        emphasis = ActionEmphasis.SECONDARY,
        onClick = { naming = true }
    )
    val clear = MenuAction(
        icon = Icons.Rounded.DeleteSweep,
        label = stringResource(R.string.action_clear_queue),
        emphasis = ActionEmphasis.DANGER,
        onClick = { confirming = true }
    )
    val actions = if (canClear) listOf(save, clear) else listOf(save)
    ConnectedGroup(
        actions = actions,
        size = ConnectedSize.FOOT,
        weights = actions.map { if (it === save) SAVE_WEIGHT else 1f },
        // Clearing is the narrow end: its icon, in the error colour, says enough beside the label.
        text = { if (it === save) it.label else "" },
        modifier = modifier
    )

    // The tracks are read when the sheet's Create is pressed, not when the button is, so a track
    // that finished in between is still in the playlist.
    if (naming) {
        NewPlaylistSheet(
            onCreated = { naming = false },
            onDismiss = { naming = false },
            tracks = queue,
            plainSource = plainSourceFor(queue),
            allowBlend = false
        )
    }
    if (confirming) {
        ConfirmDialog(
            title = stringResource(R.string.confirm_clear_queue_title),
            message = pluralStringResource(R.plurals.confirm_clear_queue_message, queue.size, queue.size),
            confirmLabel = stringResource(R.string.action_clear_queue),
            onConfirm = onClearQueue,
            onDismiss = { confirming = false }
        )
    }
}

/** Save takes most of the row: it is the one with a label. */
private const val SAVE_WEIGHT = 3f
