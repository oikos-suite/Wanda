package com.wander.android.ui.components

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.data.model.UnifiedTrack

/**
 * A song in a list whose cover is already at the top of the page: its [number], its name and how
 * long it is. The one that is on trades its number for the moving bars.
 */
@Composable
internal fun NumberedTrackRow(
    track: UnifiedTrack,
    number: Int,
    onPlay: () -> Unit,
    onLongPress: (() -> Unit)?,
    modifier: Modifier = Modifier,
    /** Who sings it, where that is not simply whose page this is. */
    artist: String? = null,
    /** Null outside selection mode. Inside it, whether this row is one of the selected. */
    selected: Boolean? = null
) {
    val enabled = track.isPlayableNow()
    val isOn = isSounding(track.id)
    val interaction = remember { MutableInteractionSource() }
    val pressScale = rememberPressScale(interaction, label = "numberedRowPress")
    val quiet = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = pressScale.value
                scaleY = pressScale.value
                alpha = if (enabled) 1f else DISABLED_ALPHA
            }
            .combinedClickable(
                role = Role.Button,
                interactionSource = interaction,
                indication = null,
                onClick = { if (enabled || selected != null) onPlay() },
                onLongClickLabel = stringResource(R.string.common_more_options),
                onLongClick = onLongPress
            )
            .then(if (selected != null) Modifier.semantics { this.selected = selected } else Modifier)
            .heightIn(min = RowHeight)
            .padding(horizontal = PageInset, vertical = 6.dp)
    ) {
        Box(Modifier.widthIn(min = NumberWidth)) {
            when {
                selected == true -> Icon(Icons.Rounded.CheckCircle, null, tint = MaterialTheme.colorScheme.primary)
                isOn -> KineticEqualizer(isPlaying = LocalSounding.current?.isPlaying == true)
                else -> Text(number.toString(), style = MaterialTheme.typography.bodyLarge, color = quiet)
            }
        }
        NumberedTrackWords(track, artist, isOn, enabled, Modifier.weight(1f).padding(end = 12.dp))
        TrackDownloadBadge(track)
        if (track.durationMs > 0) {
            Text(track.durationFormatted, style = MaterialTheme.typography.bodyMedium, color = quiet)
        }
    }
}

@Composable
private fun NumberedTrackWords(
    track: UnifiedTrack,
    artist: String?,
    isOn: Boolean,
    enabled: Boolean,
    modifier: Modifier
) {
    Column(modifier) {
        Text(
            text = track.title,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontWeight = if (isOn) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (isOn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (artist != null) {
            Text(
                text = artist,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        OfflineUnavailableNote(track, enabled)
    }
}

private val RowHeight = 56.dp
private val NumberWidth = 32.dp

/** Material's disabled-content opacity. */
private const val DISABLED_ALPHA = 0.38f
