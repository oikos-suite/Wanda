package com.wander.android.ui.screens.home.bridge

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.toUpperCase
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.wander.android.R
import com.wander.android.data.model.BridgeRadio
import com.wander.android.data.model.BridgeStop
import com.wander.android.ui.components.Artwork
import com.wander.android.ui.components.WandaSheet
import com.wander.android.ui.theme.rememberCoverSeedColor

/**
 * The bridge between two tracks, once one cover has been dropped on the other: where it goes, the
 * first few tracks it passes through and how far along each sounds, and a button that plays it.
 * Playing sends a light down the road from one cover to the other before the sheet closes.
 */
@Composable
internal fun BridgeSheet(state: BridgeSheetState, onPlay: () -> Unit, onDismiss: () -> Unit) {
    WandaSheet(onDismissRequest = onDismiss) { animatedDismiss ->
        val fromColor = rememberCoverSeedColor(state.from.artworkUrl) ?: MaterialTheme.colorScheme.primary
        val toColor = rememberCoverSeedColor(state.to.artworkUrl) ?: MaterialTheme.colorScheme.tertiary
        var travelling by remember { mutableStateOf(false) }
        Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 16.dp)) {
            BridgeHeading(state)
            BridgeLine(
                from = state.from,
                to = state.to,
                fromColor = fromColor,
                toColor = toColor,
                travelling = travelling,
                onArrived = animatedDismiss,
                modifier = Modifier.padding(top = 16.dp, bottom = 10.dp)
            )
            when (val radio = state.radio) {
                null -> LoadingIndicator(Modifier.align(Alignment.CenterHorizontally).size(48.dp))
                is BridgeRadio.Ready -> {
                    radio.stops.take(PREVIEW_STOPS).forEach { StopRow(it, fromColor, toColor) }
                    Button(
                        onClick = {
                            onPlay()
                            travelling = true
                        },
                        enabled = !travelling,
                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp).height(44.dp)
                    ) {
                        Icon(
                            Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        Text(stringResource(R.string.bridge_play), fontWeight = FontWeight.Bold)
                    }
                }
                is BridgeRadio.NotAnalysed ->
                    BridgeProblem(stringResource(R.string.bridge_not_analysed, radio.track.title))
                BridgeRadio.NothingBetween -> BridgeProblem(stringResource(R.string.bridge_nothing_between))
            }
        }
    }
}

@Composable
private fun BridgeHeading(state: BridgeSheetState) {
    Text(
        text = stringResource(R.string.bridge_kicker).toUpperCase(Locale.current),
        style = MaterialTheme.typography.labelMedium,
        letterSpacing = KICKER_SPACING.em,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Text(
        text = stringResource(R.string.bridge_title, state.from.title, state.to.title),
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.ExtraBold,
        modifier = Modifier.padding(top = 4.dp)
    )
    val radio = state.radio
    val line = when (radio) {
        is BridgeRadio.Ready -> pluralStringResource(R.plurals.bridge_count, radio.tracks.size, radio.tracks.size)
        null -> stringResource(R.string.bridge_building)
        else -> null
    }
    line?.let {
        Text(
            text = it,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}

/** One of the first tracks on the way, and where along the way it sits. */
@Composable
private fun StopRow(stop: BridgeStop, fromColor: Color, toColor: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp)
    ) {
        Artwork(
            url = stop.track.artworkUrl,
            contentDescription = null,
            sizeDp = StopCover,
            shape = RoundedCornerShape(9.dp),
            modifier = Modifier.size(StopCover)
        )
        Column(Modifier.weight(1f)) {
            Text(
                text = stop.track.title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = stop.track.artist,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        AlongGauge(stop.along, fromColor, toColor)
    }
}

@Composable
private fun BridgeProblem(message: String) {
    Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(vertical = 8.dp)
    )
}

private const val PREVIEW_STOPS = 3
private const val KICKER_SPACING = 0.08f
private val StopCover = 34.dp
