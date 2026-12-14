package com.wander.android.ui.screens.library.soundmap

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BubbleChart
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wander.android.R
import com.wander.android.data.soundmap.SoundMapPoint
import com.wander.android.ui.components.ConnectedSegment
import com.wander.android.ui.components.ConnectedSize
import com.wander.android.ui.components.EmptyState
import com.wander.android.ui.components.nestedListInset

/**
 * The Tracks section as a map: the songs by tempo and energy, the song under the finger in a card
 * below, and the two ways to keep listening from there.
 */
@Composable
internal fun SoundMapPage(
    contentPadding: PaddingValues,
    viewModel: SoundMapViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val pick by viewModel.pick.collectAsStateWithLifecycle()
    if (!state.isLoading && state.points.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            EmptyState(
                title = R.string.soundmap_empty_title,
                message = R.string.soundmap_empty_message,
                icon = Icons.Rounded.BubbleChart
            )
        }
        return
    }
    SoundMapContent(
        points = state.points,
        pick = pick,
        gestures = SoundMapGestures(viewModel::hover, viewModel::release, viewModel::cancel),
        onPlay = viewModel::playChosen,
        onRadio = viewModel::radioHere,
        contentPadding = contentPadding
    )
}

/** The map, the card and the two buttons, as the page lays them out for [points] and [pick]. */
@Composable
internal fun SoundMapContent(
    points: List<SoundMapPoint>,
    pick: SoundMapPick?,
    gestures: SoundMapGestures,
    onPlay: () -> Unit,
    onRadio: () -> Unit,
    contentPadding: PaddingValues
) {
    Column(modifier = Modifier.fillMaxSize().padding(contentPadding.nestedListInset())) {
        SoundMapCanvas(
            points = points,
            selected = pick?.index ?: -1,
            gestures = gestures,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(top = 4.dp)
        )
        SoundMapCard(pick, modifier = Modifier.padding(horizontal = 16.dp).padding(top = 16.dp))
        Actions(enabled = pick != null, onPlay = onPlay, onRadio = onRadio)
    }
}

@Composable
private fun Actions(enabled: Boolean, onPlay: () -> Unit, onRadio: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val size = ConnectedSize.ROW
    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(top = 12.dp, bottom = 12.dp)
            .height(size.height)
    ) {
        ConnectedSegment(
            onClick = onPlay,
            container = scheme.surfaceContainerHighest,
            content = scheme.onSurface,
            outerCorner = size.outerCorner,
            first = true,
            last = false,
            enabled = enabled
        ) { ActionLabel(Icons.Rounded.PlayArrow, stringResource(R.string.soundmap_play)) }
        ConnectedSegment(
            onClick = onRadio,
            container = scheme.primary,
            content = scheme.onPrimary,
            outerCorner = size.outerCorner,
            first = false,
            last = true,
            baseWeight = RADIO_WEIGHT,
            enabled = enabled
        ) { ActionLabel(Icons.Rounded.Radio, stringResource(R.string.soundmap_radio_here)) }
    }
}

@Composable
private fun ActionLabel(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(icon, contentDescription = null)
        Text(text, style = MaterialTheme.typography.titleSmall)
    }
}

/** The radio button is the one the map leads to: a little wider than "play". */
private const val RADIO_WEIGHT = 1.2f
