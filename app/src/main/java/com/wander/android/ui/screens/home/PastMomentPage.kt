package com.wander.android.ui.screens.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.data.model.ListeningMoment
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.ui.components.EmptyState
import com.wander.android.ui.components.TrackRow
import com.wander.android.ui.components.rememberScrollFromTop
import com.wander.android.ui.components.topWash
import com.wander.android.ui.theme.rememberCoverSeedColor

/**
 * What Home shows after a pull let go on a step back: what was playing at this time of day then,
 * in the order it was first heard, with the track that evening kept coming back to above it.
 * Washed in the colour of the first cover, so a moment looks like its music rather than like Home.
 * Back, or "Back to now", returns to today.
 */
@Composable
internal fun PastMomentPage(
    moment: ListeningMoment,
    contentPadding: PaddingValues,
    onBack: () -> Unit,
    onPlay: (List<UnifiedTrack>, Int) -> Unit
) {
    BackHandler(onBack = onBack)
    val listState = rememberLazyListState()
    val seed = rememberCoverSeedColor(moment.tracks.firstOrNull()?.artworkUrl) ?: MaterialTheme.colorScheme.primary
    LazyColumn(
        state = listState,
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        // Its own ground first, so Home's glow underneath does not mix into the cover's.
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .topWash(seed, rememberScrollFromTop(listState))
    ) {
        item(key = "heading", contentType = "heading") {
            MomentHeading(moment, onBack) { onPlay(moment.tracks, 0) }
        }
        if (moment.tracks.isEmpty()) {
            item(key = "empty", contentType = "empty") {
                EmptyState(
                    title = R.string.home_time_nothing,
                    message = R.string.home_time_nothing_message,
                    modifier = Modifier.fillMaxWidth().padding(top = 48.dp)
                )
            }
        } else {
            momentTracks(moment, onPlay)
        }
    }
}

private fun LazyListScope.momentTracks(moment: ListeningMoment, onPlay: (List<UnifiedTrack>, Int) -> Unit) {
    moment.loop?.let { loop ->
        item(key = "loop_title", contentType = "title") {
            SectionTitle(pluralStringResource(R.plurals.home_time_on_repeat, loop.times, loop.times))
        }
        item(key = "loop", contentType = "track") {
            TrackRow(track = loop.track, onPlay = { onPlay(listOf(loop.track), 0) })
        }
    }
    item(key = "then_title", contentType = "title") {
        SectionTitle(stringResource(R.string.home_time_listening_then))
    }
    itemsIndexed(
        items = moment.tracks,
        key = { _, track -> "then_${track.id}" },
        contentType = { _, _ -> "track" }
    ) { index, track ->
        TrackRow(track = track, onPlay = { onPlay(moment.tracks, index) })
    }
}

/** The way back, which step this is and when, and a button to play the whole moment again. */
@Composable
private fun MomentHeading(moment: ListeningMoment, onBack: () -> Unit, onPlayAll: () -> Unit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 8.dp)
    ) {
        AssistChip(
            onClick = onBack,
            label = { Text(stringResource(R.string.home_time_back_to_now)) },
            leadingIcon = {
                Icon(Icons.Rounded.ArrowUpward, contentDescription = null)
            },
            colors = AssistChipDefaults.assistChipColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
            )
        )
        Text(
            text = stringResource(moment.step.label()),
            style = MaterialTheme.typography.headlineLarge,
            modifier = Modifier.padding(top = 8.dp)
        )
        Text(
            text = momentDate(moment),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (moment.tracks.isNotEmpty()) {
            Button(
                onClick = onPlayAll,
                contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                modifier = Modifier.padding(top = 12.dp)
            ) {
                Icon(
                    Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.padding(end = ButtonDefaults.IconSpacing)
                )
                Text(stringResource(R.string.home_time_play_all))
            }
        }
    }
}
