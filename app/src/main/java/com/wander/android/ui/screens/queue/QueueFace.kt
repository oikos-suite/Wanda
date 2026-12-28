package com.wander.android.ui.screens.queue

import android.annotation.SuppressLint
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wander.android.R
import com.wander.android.core.playback.PlaybackState
import com.wander.android.core.playback.PlayerConnection
import com.wander.android.ui.components.AddToPlaylistHost
import com.wander.android.ui.components.PulledPage
import com.wander.android.ui.components.WandaNoticeHost
import com.wander.android.ui.components.rememberHaptics
import com.wander.android.ui.components.rememberPagePull
import kotlinx.coroutines.launch

/**
 * The queue as one of the player's faces: what comes next, in the cover's place, over controls that
 * never move. Pulled down from its top it gives the place back; [page] is the player's to say how far.
 *
 * Only the local queue. A jam's order is voted on rather than dragged, and that screen is
 * substantially its own thing: the player sends a jam to [QueueScreen] instead.
 */
@SuppressLint("LocalContextGetResourceValueCall")
@Composable
internal fun QueueFace(
    page: PulledPage,
    state: PlaybackState,
    playerConnection: PlayerConnection,
    onOpenArtist: ((String, String?) -> Unit)?,
    onOpenAlbum: ((String) -> Unit)?,
    modifier: Modifier = Modifier,
    queueViewModel: QueueViewModel = hiltViewModel()
) {
    val sleepTimer by queueViewModel.sleepTimerState.collectAsStateWithLifecycle()
    var actionsFor by remember { mutableStateOf<QueueEntry?>(null) }
    val addToPlaylist = AddToPlaylistHost()
    val haptics = rememberHaptics()
    val scope = rememberCoroutineScope()
    // The snackbar is raised from inside a coroutine, which is not a composition — so its text
    // comes from the Context rather than from stringResource().
    val context = LocalContext.current
    // The face's own, not the app's: a snackbar raised at the shell comes up over the controls.
    val notices = remember { SnackbarHostState() }
    var itemGenerations by remember { mutableStateOf(mapOf<String, Int>()) }

    val entries = rememberQueueEntries(state, itemGenerations)
    // Under shuffle the rows are in play order and a move reorders the player's index order,
    // which is not what the drag would appear to do.
    val canReorder = !state.orderLocked && !state.isShuffle

    actionsFor?.let { pressed ->
        QueueTrackActions(
            pressed = pressed,
            entries = entries,
            queue = state.queue,
            canReorder = canReorder,
            queueViewModel = queueViewModel,
            addToPlaylist = addToPlaylist,
            onOpenArtist = onOpenArtist,
            onDismiss = { actionsFor = null },
            onOpenAlbum = onOpenAlbum
        )
    }

    val onRemove: (QueueEntry) -> Unit = { entry ->
        queueViewModel.removeFromQueue(entry.queueIndex)
        scope.launch {
            val result = notices.showSnackbar(
                message = context.getString(R.string.queue_removed, entry.track.title),
                actionLabel = context.getString(R.string.common_undo),
                withDismissAction = true
            )
            if (result == SnackbarResult.ActionPerformed) {
                itemGenerations = itemGenerations + (entry.track.id to (itemGenerations[entry.track.id] ?: 0) + 1)
                queueViewModel.insertInQueue(entry.queueIndex, entry.track)
            }
        }
    }

    Box(
        modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            .nestedScroll(rememberPagePull(page))
    ) {
        QueueFaceBody(
            entries = entries,
            canReorder = canReorder,
            timeline = TimelineInput(state, entries, playerConnection, sleepTimer, queueViewModel::setStopLine),
            onMove = { from, to ->
                playerConnection.moveInQueue(from, to)
                haptics.settled()
            },
            onLongPress = { actionsFor = it },
            onRemove = onRemove
        )
        WandaNoticeHost(hostState = notices, modifier = Modifier.align(Alignment.BottomCenter))
    }
}
