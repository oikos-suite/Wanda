package com.wander.android.ui.screens.queue

import android.text.format.DateFormat
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.ui.components.rememberHaptics
import java.util.Date

/**
 * The line under the last track that plays tonight. It starts at the end of the queue, labelled
 * with the time the queue runs out; dragged up, it snaps from one track's end to the next and says
 * when playback will stop and after what. Letting go calls [onStop] with how many blocks keep
 * playing, which the drawer turns into the sleep timer's "after this track".
 */
@Composable
internal fun TimelineStopLine(
    spans: List<TimelineSpan>,
    kept: Int,
    scale: TimelineScale,
    nowWallMs: Long,
    progress: Float,
    end: TimelineTail,
    onStop: (kept: Int) -> Unit
) {
    val drag = remember { StopLineDrag() }
    // A released line holds where it was let go until the timer it set comes back as [kept], so it
    // does not jump back to its old place for the frames in between.
    LaunchedEffect(kept) { drag.settle() }
    val shown = (drag.dragged ?: kept).coerceIn(1, spans.size)
    val y by animateDpAsState(
        targetValue = scale.at(spans[shown - 1].endMs),
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "timelineStopLine"
    )
    val label = stopLabel(spans, shown, nowWallMs, end)
    val haptics = rememberHaptics()
    val description = stringResource(R.string.queue_timeline_stop_line)
    val earlier = stringResource(R.string.queue_timeline_stop_earlier)
    val later = stringResource(R.string.queue_timeline_stop_later)

    Box(
        modifier = Modifier
            .offset(y = y - HitHeight / 2)
            .padding(start = TimelineStart)
            .fillMaxWidth()
            .height(HitHeight)
            .graphicsLayer { alpha = progress }
            .semantics {
                contentDescription = description
                stateDescription = label
                customActions = listOfNotNull(
                    stepAction(earlier, shown - 1, onStop).takeIf { shown > 1 },
                    stepAction(later, shown + 1, onStop).takeIf { shown < spans.size }
                )
            }
            .stopLineDrag(
                drag = drag,
                read = { StopLineFrame(spans, scale, shown) },
                haptics = haptics,
                onStop = onStop
            )
    ) {
        StopLineMarks(label)
    }
}

/** The line, its knob at the right end, and the time it stops above the knob. */
@Composable
private fun BoxScope.StopLineMarks(label: String) {
    val color = MaterialTheme.colorScheme.tertiary
    Box(
        Modifier
            .align(Alignment.CenterStart)
            .padding(end = TimelineEnd)
            .fillMaxWidth()
            .height(LineThickness)
            .background(color)
    )
    Box(
        Modifier
            .align(Alignment.CenterEnd)
            .padding(end = TimelineEnd - KnobOverhang)
            .size(KnobSize)
            .background(color, CircleShape)
    )
    Surface(
        color = color,
        contentColor = MaterialTheme.colorScheme.onTertiary,
        shape = CircleShape,
        modifier = Modifier.align(Alignment.TopEnd).padding(end = TimelineEnd + KnobSize + LabelInset)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
        )
    }
}

/** A screen reader's way to move the line one track at a time. */
private fun stepAction(label: String, kept: Int, onStop: (Int) -> Unit) = CustomAccessibilityAction(label) {
    onStop(kept)
    true
}

/**
 * "Stops at 22:31 · after …" anywhere above the bottom. At the bottom, it depends on what the
 * bottom is ([end]): "Ends at 23:12" where the queue ends, "Lengths known until 23:12" where only
 * the timeline does, or the stop the timer already set there.
 */
@Composable
private fun stopLabel(spans: List<TimelineSpan>, kept: Int, nowWallMs: Long, end: TimelineTail): String {
    val context = LocalContext.current
    val clock = remember(context) { DateFormat.getTimeFormat(context) }
    val at = clock.format(Date(nowWallMs + spans[kept - 1].endMs))
    val bottom = if (kept >= spans.size) end else TimelineTail.STOPS
    return when (bottom) {
        TimelineTail.QUEUE_ENDS -> stringResource(R.string.queue_timeline_ends_at, at)
        TimelineTail.LENGTHS_END -> stringResource(R.string.queue_timeline_known_until, at)
        TimelineTail.STOPS -> stringResource(R.string.queue_timeline_stops_at, at, spans[kept - 1].entry.track.title)
    }
}

/** A finger-sized band around the line, so it can be caught without hunting for two dp. */
private val HitHeight = 48.dp
private val LineThickness = 2.dp
private val KnobSize = 18.dp

/** The knob sits on the line's right end, half past the blocks' edge, where a thumb reaches it. */
private val KnobOverhang = 4.dp
private val LabelInset = 8.dp
