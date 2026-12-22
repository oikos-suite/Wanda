package com.wander.android.ui.screens.library.history

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.data.model.PlayedTrackCount
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.ui.components.TrackRow
import com.wander.android.ui.components.groupedListItem

/**
 * The month's most played songs, under its weeks, as many as there is [room] for. They rise in one
 * after the other as the month comes near, and give way while it is swiped to the next one.
 */
@Composable
internal fun MonthBest(
    state: HistoryZoom,
    geometry: CalendarGeometry,
    best: List<PlayedTrackCount>?,
    room: Float,
    onPlay: (List<UnifiedTrack>, Int) -> Unit,
    onLongPress: (UnifiedTrack) -> Unit
) {
    val isNear by remember(state) { derivedStateOf { state.zoom.value > RISE_FROM } }
    if (best == null || !isNear) return
    val top = geometry.monthFoot(state.shownMonth) + GAP
    val fitting = ((room - top - HEADING) / ROW).toInt().coerceIn(0, best.size)
    if (fitting == 0 && best.isNotEmpty()) return
    Column(Modifier.fillMaxWidth().offset(y = top.dp)) {
        Text(
            text = stringResource(if (best.isEmpty()) R.string.history_month_empty else R.string.history_month_best),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 10.dp).risesInMonth(state, 0)
        )
        val shown = best.take(fitting)
        shown.forEachIndexed { index, (track, plays) ->
            TrackRow(
                track = track,
                onPlay = { onPlay(shown.map { it.track }, index) },
                onLongPress = { onLongPress(track) },
                trailingLabel = pluralStringResource(R.plurals.history_times, plays, plays),
                modifier = Modifier.risesInMonth(state, index + 1).groupedListItem(index, shown.size)
            )
        }
    }
}

private fun Modifier.risesInMonth(state: HistoryZoom, order: Int): Modifier = graphicsLayer {
    val risen = ((state.zoom.value - RISE_FROM - order * RISE_STEP) / RISE_SPAN).coerceIn(0f, 1f)
    alpha = risen * pageFade(state.month.value)
    translationY = (1f - risen) * 40.dp.toPx()
}

private const val GAP = 20f
private const val HEADING = 34f
private const val ROW = 70f
private const val RISE_FROM = 0.45f
private const val RISE_STEP = 0.07f
private const val RISE_SPAN = 0.3f
