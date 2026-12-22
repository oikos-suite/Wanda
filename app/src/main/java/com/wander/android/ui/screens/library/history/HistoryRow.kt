package com.wander.android.ui.screens.library.history

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.wander.android.data.model.HistoryTrack
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.ui.components.TrackRow
import com.wander.android.ui.components.groupedListItem
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** What puts a row's swipe shortcuts around it: `TrackSwipeBox`, which needs view models of its own. */
internal typealias RowSwipe =
    @Composable (
        track: UnifiedTrack,
        enabled: Boolean,
        modifier: Modifier,
        content: @Composable BoxScope.() -> Unit
    ) -> Unit

private val PlayTime: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

/**
 * One play of a day, the [index]th of [count]: the track, the time it was played, and the row's swipe shortcuts —
 * off while [swipeEnabled] is false, during a selection.
 */
@Composable
internal fun HistoryRow(
    entry: HistoryTrack,
    index: Int,
    count: Int,
    onPlay: () -> Unit,
    onToggleLike: () -> Unit,
    onLongPress: (() -> Unit)?,
    selected: Boolean?,
    swipe: RowSwipe,
    swipeEnabled: Boolean,
    zone: ZoneId,
    modifier: Modifier = Modifier
) {
    // The day's card goes on the swipe box, so the pull's backdrop is clipped to it.
    swipe(entry.track, swipeEnabled, modifier.groupedListItem(index, count)) {
        TrackRow(
            track = entry.track,
            onPlay = onPlay,
            onToggleLike = onToggleLike,
            onLongPress = onLongPress,
            selected = selected,
            trailingLabel = Instant.ofEpochMilli(entry.playedAt).atZone(zone).toLocalTime().format(PlayTime)
        )
    }
}
