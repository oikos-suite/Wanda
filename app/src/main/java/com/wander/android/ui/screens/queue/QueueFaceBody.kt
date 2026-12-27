package com.wander.android.ui.screens.queue

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.wander.android.ui.screens.player.face.dissolvingEdges

/** What comes next, or what has played, under a line that says which and for how long. */
@Composable
internal fun QueueFaceBody(
    entries: List<QueueEntry>,
    canReorder: Boolean,
    timeline: TimelineInput,
    onMove: (from: Int, to: Int) -> Unit,
    onLongPress: (QueueEntry) -> Unit,
    onRemove: (QueueEntry) -> Unit
) {
    var tab by rememberSaveable { mutableStateOf(QueueTab.UP_NEXT) }
    val evening = rememberEveningView()
    val played = remember(entries) { entries.filter { it.role == QueueItemRole.PREVIOUS } }
    val onPlay: (Int) -> Unit = { timeline.playerConnection.seekToIndex(it) }

    Column(Modifier.fillMaxSize()) {
        QueueHead(
            tab = tab,
            meta = {
                when (tab) {
                    QueueTab.UP_NEXT -> UpNextMeta(timeline.playerConnection, timeline.state, entries, timeline.timer)
                    QueueTab.HISTORY -> HistoryMeta(played.size)
                }
            },
            menu = { QueueMenu(tab, evening, timeline, onTab = { tab = it }) }
        )
        Crossfade(
            targetState = tab,
            animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
            label = "queueTab",
            modifier = Modifier.fillMaxSize().dissolvingEdges(top = 12.dp) { 32.dp }
        ) { shown ->
            when (shown) {
                QueueTab.UP_NEXT -> QueueUpNextPane(timeline, evening) {
                    QueueUpNext(
                        entries = entries,
                        canReorder = canReorder,
                        onPlay = onPlay,
                        onMove = onMove,
                        onLongPress = onLongPress,
                        onRemove = onRemove,
                        footer = radioFooter(timeline)
                    )
                }
                QueueTab.HISTORY -> QueueHistory(played, onPlay, onLongPress, onRemove)
            }
        }
    }
}

/** What follows the last song. Null in a jam or a listen-along, where that is somebody else's to say. */
private fun radioFooter(timeline: TimelineInput): (@Composable () -> Unit)? {
    val state = timeline.state
    if (state.orderLocked) return null
    return {
        QueueRadioRow(
            isRadioMode = state.isRadioMode,
            artist = state.currentTrack?.artist,
            onRadioModeChange = { timeline.playerConnection.setRadioMode(it) }
        )
    }
}
