package com.wander.android.ui.screens.library.history

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.data.model.HistoryTrack
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.ui.components.TrackDetailsHost
import com.wander.android.ui.components.groupedListItem
import com.wander.android.ui.components.nestedListInset
import com.wander.android.ui.components.selection.TrackSelectionState
import com.wander.android.ui.theme.heroTitle
import com.wander.android.ui.theme.listTitle
import java.time.LocalDate
import java.time.ZoneId

/** What a row or a button of the day's page does. */
internal class DayPageActions(
    val onPlay: (List<UnifiedTrack>, Int) -> Unit,
    val onToggleLike: (UnifiedTrack) -> Unit,
    val onLongPress: (HistoryTrack) -> Unit,
    val onShowDay: (LocalDate) -> Unit,
    val swipe: RowSwipe
)

/**
 * One day of listening: its name over the foot of the cover, all of it to play again in the order
 * it was, then every play, newest first, and the way to the last day before it that has any.
 */
@Composable
internal fun DayPage(
    day: LocalDate,
    content: DayPlays?,
    listState: LazyListState,
    pull: NestedScrollConnection,
    contentPadding: PaddingValues,
    selection: TrackSelectionState,
    opening: () -> Float,
    actions: DayPageActions
) {
    val zone = remember { ZoneId.systemDefault() }
    val plays = content?.plays.orEmpty()
    TrackDetailsHost {
        LazyColumn(
            state = listState,
            contentPadding = contentPadding.nestedListInset(extraBottom = 16.dp),
            modifier = Modifier.fillMaxSize().nestedScroll(pull)
        ) {
            item(key = "head", contentType = "head") {
                Column(
                    verticalArrangement = Arrangement.Bottom,
                    modifier = Modifier.fillMaxWidth().height(HeroHeight).padding(horizontal = 20.dp)
                ) {
                    Text(dayTitle(day), style = MaterialTheme.typography.heroTitle)
                    if (content != null) {
                        Text(
                            text = if (plays.isEmpty()) {
                                stringResource(R.string.history_day_emptied)
                            } else {
                                daySummary(plays, zone)
                            },
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            if (plays.isNotEmpty()) {
                item(key = "replay", contentType = "replay") {
                    ReplayDay(mainPart(plays, zone), Modifier.risesInDay(opening, 0)) {
                        actions.onPlay(plays.asReversed().map { it.track }.distinctBy { it.id }, 0)
                    }
                }
            }
            itemsIndexed(plays, key = { _, play -> play.historyId }, contentType = { _, _ -> "play" }) { index, entry ->
                val item = entry.selectionItem()
                HistoryRow(
                    entry = entry,
                    index = index,
                    count = plays.size,
                    onPlay = selection.onTap(item) { actions.onPlay(plays.map { it.track }, index) },
                    onToggleLike = { actions.onToggleLike(entry.track) },
                    onLongPress = selection.onLongPress(item) { actions.onLongPress(entry) },
                    selected = selection.stateOf(item.key),
                    swipe = actions.swipe,
                    swipeEnabled = !selection.isActive,
                    zone = zone,
                    modifier = Modifier.animateItem().risesInDay(opening, index + 1)
                )
            }
            content?.dayBefore?.let { before ->
                item(key = "before", contentType = "before") {
                    DayBefore(before, Modifier.padding(top = 16.dp)) { actions.onShowDay(before) }
                }
            }
        }
    }
}

@Composable
private fun ReplayDay(part: DayPart?, modifier: Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        shapes = ButtonDefaults.shapes(),
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 12.dp)
            .height(52.dp)
    ) {
        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(24.dp))
        Text(stringResource(part?.replay ?: R.string.history_replay_day), modifier = Modifier.padding(start = 8.dp))
    }
}

@Composable
private fun DayBefore(day: LocalDate, modifier: Modifier, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .groupedListItem(index = 0, count = 1)
            .clickable(onClick = onClick)
            .heightIn(min = 64.dp)
            .padding(horizontal = 16.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.history_day_before),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(dayTitle(day), style = MaterialTheme.typography.listTitle)
        }
        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
    }
}

/** Rises into place as the day opens, each row a little after the one before; past a screenful, together. */
private fun Modifier.risesInDay(opening: () -> Float, order: Int): Modifier = graphicsLayer {
    val risen = ((opening() - RISE_FROM - order.coerceAtMost(LAST_STAGGERED) * RISE_STEP) / RISE_SPAN).coerceIn(0f, 1f)
    alpha = risen
    translationY = (1f - risen) * 36.dp.toPx()
}

private const val RISE_FROM = 0.35f
private const val RISE_STEP = 0.05f
private const val RISE_SPAN = 0.3f
private const val LAST_STAGGERED = 6
