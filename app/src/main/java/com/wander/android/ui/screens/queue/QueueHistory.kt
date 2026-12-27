package com.wander.android.ui.screens.queue

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.ui.components.GroupedItemGap
import com.wander.android.ui.components.groupedItemShape
import com.wander.android.ui.components.rememberRubberBandOverscroll

/**
 * What has already played in this queue, most recent first — the track just
 * finished is the one you are likeliest to want back. Each row plays again from its trailing
 * button as well as from a tap, and still swipes away like an upcoming one.
 */
@Composable
internal fun QueueHistory(
    played: List<QueueEntry>,
    onPlay: (Int) -> Unit,
    onLongPress: (QueueEntry) -> Unit,
    onRemove: (QueueEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    if (played.isEmpty()) {
        Text(
            text = stringResource(R.string.queue_next_history_empty),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp)
        )
        return
    }
    val recentFirst = played.asReversed()
    LazyColumn(
        contentPadding = QueueListPadding,
        overscrollEffect = rememberRubberBandOverscroll(),
        modifier = modifier.fillMaxWidth()
    ) {
        items(recentFirst, key = { it.key }, contentType = { "queue-track" }) { entry ->
            QueueSwipeToRemove(enabled = true, onRemove = { onRemove(entry) }) {
                QueueTrackTile(
                    entry = entry,
                    isDragging = false,
                    onPlay = { onPlay(entry.queueIndex) },
                    onLongPress = { onLongPress(entry) },
                    onPlayAgain = { onPlay(entry.queueIndex) }
                )
            }
        }
    }
}
