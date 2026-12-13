package com.wander.android.ui.screens.queue

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.unit.dp
import com.wander.android.core.playback.PlaybackState
import com.wander.android.core.playback.PlayerConnection
import com.wander.android.core.playback.SleepTimerState
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.ui.components.sheetGlow
import com.wander.android.ui.theme.rememberCoverSeedColor

/**
 * What the queue drawer holds: what is playing under a soft glow of its cover, then the Up next and
 * History tabs, the queue's own actions, and the list of whichever tab is picked. The host,
 * [QueueDrawer], owns the gestures, the long-press sheet and the undo snackbar; everything here is
 * laid out on its surface.
 */
@Composable
internal fun QueueDrawerBody(
    state: PlaybackState,
    entries: List<QueueEntry>,
    canReorder: Boolean,
    playerConnection: PlayerConnection,
    sleepTimer: SleepTimerState,
    onStopAfter: (UnifiedTrack?) -> Unit,
    surfaceColor: Color,
    onMove: (from: Int, to: Int) -> Unit,
    onLongPress: (QueueEntry) -> Unit,
    onRemove: (QueueEntry) -> Unit
) {
    var tab by rememberSaveable { mutableStateOf(QueueTab.UP_NEXT) }
    val current = entries.firstOrNull { it.role == QueueItemRole.CURRENT }
    val played = remember(entries) { entries.filter { it.role == QueueItemRole.PREVIOUS } }

    val track = current?.track ?: state.currentTrack
    val glow = rememberCoverSeedColor(track?.artworkUrl) ?: MaterialTheme.colorScheme.primary
    Column(modifier = Modifier.fillMaxSize().sheetGlow(surfaceColor, glow, RectangleShape) { 0f }) {
        QueueNowPlaying(
            track = track,
            isPlaying = state.isPlaying,
            isBuffering = state.isBuffering,
            onTogglePlay = { playerConnection.togglePlayPause() },
            onLongPressTrack = current?.let { now -> { onLongPress(now) } }
        )

        Column(modifier = Modifier.weight(1f).fillMaxWidth().navigationBarsPadding()) {
            QueueTabsHeader(
                selected = tab,
                onSelect = { tab = it },
                meta = {
                    when (tab) {
                        QueueTab.UP_NEXT -> UpNextMeta(playerConnection, state, entries, sleepTimer)
                        QueueTab.HISTORY -> HistoryMeta(played.size)
                    }
                }
            )
            AnimatedVisibility(visible = tab == QueueTab.UP_NEXT && state.queue.isNotEmpty()) {
                QueueActions(
                    queue = state.queue,
                    canClear = !state.orderLocked,
                    onClearQueue = { playerConnection.clearQueue() },
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
                )
            }
            Crossfade(
                targetState = tab,
                animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
                label = "queueTab",
                modifier = Modifier.fillMaxSize()
            ) { shown ->
                QueueTabList(
                    shown = shown,
                    timeline = TimelineInput(state, entries, playerConnection, sleepTimer, onStopAfter),
                    entries = entries,
                    played = played,
                    currentEntry = current,
                    canReorder = canReorder,
                    playerConnection = playerConnection,
                    onMove = onMove,
                    onLongPress = onLongPress,
                    onRemove = onRemove
                )
            }
        }
    }
}

/** The list under the tabs: what plays next, ending on the radio row, or what has played. */
@Composable
private fun QueueTabList(
    shown: QueueTab,
    timeline: TimelineInput,
    entries: List<QueueEntry>,
    played: List<QueueEntry>,
    currentEntry: QueueEntry?,
    canReorder: Boolean,
    playerConnection: PlayerConnection,
    onMove: (from: Int, to: Int) -> Unit,
    onLongPress: (QueueEntry) -> Unit,
    onRemove: (QueueEntry) -> Unit
) {
    val onPlay: (Int) -> Unit = { playerConnection.seekToIndex(it) }
    val state = timeline.state
    when (shown) {
        QueueTab.UP_NEXT -> QueueUpNextPane(timeline) {
            QueueUpNext(
                entries = entries,
                canReorder = canReorder,
                onPlay = onPlay,
                onMove = onMove,
                onLongPress = onLongPress,
                onRemove = onRemove,
                // Something else decides what follows a jam or a listen-along.
                footer = if (state.orderLocked) {
                    null
                } else {
                    {
                        QueueRadioRow(
                            isRadioMode = state.isRadioMode,
                            artist = (currentEntry?.track ?: state.currentTrack)?.artist,
                            onRadioModeChange = { playerConnection.setRadioMode(it) }
                        )
                    }
                }
            )
        }
        QueueTab.HISTORY -> QueueHistory(
            played = played,
            onPlay = onPlay,
            onLongPress = onLongPress,
            onRemove = onRemove
        )
    }
}
