package com.wander.android.ui.screens.queue

import android.text.format.DateFormat
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.wander.android.R
import com.wander.android.core.playback.PlaybackState
import com.wander.android.core.playback.PlayerConnection
import com.wander.android.core.playback.SleepTimerState
import com.wander.android.core.playback.playPosition
import com.wander.android.core.playback.rememberPlaybackPosition
import java.util.Date

/**
 * Beside "Up next": how long the queue has left, and the clock time it runs out — what is left of
 * the playing track plus every upcoming one. The clock follows the phone's 12/24-hour setting. Once a
 * stop line is drawn on the timeline, the time playback stops instead, and after which track, in the
 * timeline's own colour.
 *
 * Only when every one of those durations is known; a queue with a stream or an untimed track in it
 * says where it is in the queue instead, rather than an end time that is wrong. It is the only
 * reader of the position in the list view, sampled once a second, so only this line recomposes on it.
 */
@Composable
internal fun UpNextMeta(
    playerConnection: PlayerConnection,
    state: PlaybackState,
    entries: List<QueueEntry>,
    timer: SleepTimerState
) {
    if (state.queue.isEmpty()) return
    val position by rememberPlaybackPosition(playerConnection, intervalMs = POSITION_SAMPLE_MS)
    val context = LocalContext.current
    val clock = remember(context) { DateFormat.getTimeFormat(context) }

    val current = entries.firstOrNull { it.role == QueueItemRole.CURRENT }
    val upcoming = remember(entries) { entries.filter { it.role == QueueItemRole.UP_NEXT } }
    val currentDuration = state.durationMs.takeIf { it > 0L } ?: current?.track?.durationMs ?: 0L
    val spans = current?.let { timelineSpans(it, currentDuration, position.positionMs, upcoming) }
    if (spans.isNullOrEmpty()) {
        QueueMetaText(stringResource(R.string.queue_tracks, state.playPosition + 1, state.queue.size))
        return
    }
    val kept = keptBy(spans, timer)
    val stopsEarly = timer is SleepTimerState.AfterTrack && spans.any { it.entry.track.id == timer.trackId }
    val leftMs = spans[kept - 1].endMs
    // Off the wall clock at every sample. Paused, there are no samples, so the end time holds
    // where it was until playback or the queue changes — never a second ticker for it.
    val endsAt = clock.format(Date(System.currentTimeMillis() + leftMs))
    if (stopsEarly) {
        QueueMetaText(
            text = stringResource(R.string.queue_timeline_stops_at, endsAt, spans[kept - 1].entry.track.title),
            color = MaterialTheme.colorScheme.tertiary
        )
    } else {
        val minutes = ((leftMs + HALF_MINUTE_MS) / MINUTE_MS).toInt()
        QueueMetaText(pluralStringResource(R.plurals.queue_next_time_left, minutes, minutes, endsAt))
    }
}

/** Beside "History": how many tracks have played. */
@Composable
internal fun HistoryMeta(playedCount: Int) {
    QueueMetaText(pluralStringResource(R.plurals.queue_next_played_count, playedCount, playedCount))
}

@Composable
private fun QueueMetaText(text: String, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = color,
        textAlign = TextAlign.Start,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

/** Once a second: the line shows whole minutes, so anything faster would only cost wakeups. */
private const val POSITION_SAMPLE_MS = 1_000L
private const val MINUTE_MS = 60_000L
private const val HALF_MINUTE_MS = 30_000L
