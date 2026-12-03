package com.wander.android.ui.screens.queue

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.core.playback.rememberPlaybackPosition
import com.wander.android.ui.components.EmptyState
import kotlinx.coroutines.launch

/**
 * The Up next tab, as [list] or as the evening's timeline. Pinching the list draws it together
 * into the timeline; spreading two fingers on the timeline lays it back out as the list. Both ways
 * the blocks travel between their row and their time rather than cutting from one to the other.
 * A screen reader gets the same switch as an action on the pane.
 */
@Composable
internal fun QueueUpNextPane(input: TimelineInput, list: @Composable () -> Unit) {
    var timeline by rememberSaveable { mutableStateOf(false) }
    val progress = remember { Animatable(if (timeline) 1f else 0f) }
    val scope = rememberCoroutineScope()
    val spec = MaterialTheme.motionScheme.slowSpatialSpec<Float>()
    val show: () -> Unit = {
        timeline = true
        scope.launch { progress.animateTo(1f, spec) }
    }
    val hide: () -> Unit = {
        scope.launch {
            progress.animateTo(0f, spec)
            timeline = false
        }
    }
    val action = stringResource(if (timeline) R.string.queue_timeline_hide else R.string.queue_timeline_show)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pinchToggle(onPinchIn = { if (!timeline) show() }, onPinchOut = { if (timeline) hide() })
            .semantics {
                customActions = listOf(
                    CustomAccessibilityAction(action) {
                        if (timeline) hide() else show()
                        true
                    }
                )
            }
    ) {
        if (timeline) TimelineContent(input, progress.value) else list()
    }
}

/** The timeline for what is left of the queue, re-read once a second as the playing track runs down. */
@Composable
private fun TimelineContent(input: TimelineInput, progress: Float) {
    val position by rememberPlaybackPosition(input.playerConnection, intervalMs = POSITION_SAMPLE_MS)
    val current = input.entries.firstOrNull { it.role == QueueItemRole.CURRENT }
    val upcoming = remember(input.entries) { input.entries.filter { it.role == QueueItemRole.UP_NEXT } }
    val duration = input.state.durationMs.takeIf { it > 0L } ?: current?.track?.durationMs ?: 0L
    val spans = timelineSpans(current, duration, position.positionMs, upcoming)
    if (spans.isNullOrEmpty()) {
        val untimed = spans == null
        EmptyState(
            title = if (untimed) R.string.queue_timeline_untimed_title else R.string.queue_queue_empty,
            message = if (untimed) {
                R.string.queue_timeline_untimed_message
            } else {
                R.string.queue_play_something_will_show_up
            },
            modifier = Modifier.padding(top = 48.dp)
        )
        return
    }
    // Off the wall clock at each position sample. Paused, there are none, so the clock marks hold
    // where they were until playback or the queue changes — as the time beside "Up next" does.
    val now = remember(position, spans.size) { System.currentTimeMillis() }
    QueueTimeline(
        spans = spans,
        kept = keptBy(spans, input.timer),
        nowWallMs = now,
        progress = progress,
        onStop = { kept -> input.onStopAfter(if (kept >= spans.size) null else spans[kept - 1].entry.track) }
    )
}

/** Once a second, like the end time beside "Up next": the marks move by minutes, not frames. */
private const val POSITION_SAMPLE_MS = 1_000L
