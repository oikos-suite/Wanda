package com.wander.android.ui.screens.player

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.wander.android.R

/**
 * Synced or static, as the same connected group every other either-or in the app uses.
 *
 * `ButtonGroup` + `toggleableItem` rather than two hand-shaped surfaces: it is what
 * `SourceToggleChips` and the activity filters are built from, and it brings the expressive
 * squash — the checked member widens and its neighbour gives way — which is the animation that
 * was missing. Two Surfaces with a press-scale could imitate the look but never that.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SyncedStaticToggle(
    showStatic: Boolean,
    onSelect: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    // Resolved here, not at the call: ButtonGroup's toggleableItem is a scope function rather
    // than a composable, so a stringResource() in its arguments has no composition to read from.
    val syncedLabel = stringResource(R.string.player_synced)
    val staticLabel = stringResource(R.string.player_static)

    // The group sits *in* a container rather than loose on the background. Without it the
    // unchecked half has nothing behind it — `ButtonGroup`'s members are transparent until
    // checked — so the control read as one button beside a floating word.
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = CONTAINER_ALPHA),
        shape = RoundedCornerShape(ContainerRadius),
        modifier = modifier
    ) {
        ButtonGroup(
            overflowIndicator = {},
            modifier = Modifier
                .fillMaxWidth()
                .padding(ContainerInset)
                // Clipped to the frame's *inner* curve, concentric with the container.
                //
                // `ButtonGroup` shapes its own members, and the two on the ends carry square outer
                // corners — so at rest they poked into the container's rounded corners, and the
                // expressive squash pushed the checked one past the edge entirely. Clipping here
                // makes the group physically unable to leave the frame, whatever width the
                // animation gives a member mid-squash.
                .clip(RoundedCornerShape(ContainerRadius - ContainerInset))
        ) {
            toggleableItem(
                checked = !showStatic,
                label = syncedLabel,
                onCheckedChange = { onSelect(false) },
                weight = 1f
            )
            toggleableItem(
                checked = showStatic,
                label = staticLabel,
                onCheckedChange = { onSelect(true) },
                weight = 1f
            )
        }
    }
}

/**
 * Nudges the lyrics' timing for this track by half a second either way, with the current
 * correction between the two buttons. Sits beside the synced/static toggle and is disabled while
 * the static block is showing, since a block has no timing to correct.
 */
@Composable
internal fun LyricsOffsetControl(
    offsetMs: Long,
    enabled: Boolean,
    onAdjust: (deltaMs: Long) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = CONTAINER_ALPHA),
        shape = RoundedCornerShape(ContainerRadius),
        modifier = modifier
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(ContainerInset)) {
            IconButton(onClick = { onAdjust(-OffsetStepMs) }, enabled = enabled) {
                Icon(Icons.Rounded.Remove, contentDescription = stringResource(R.string.lyrics_offset_earlier))
            }
            Text(
                text = stringResource(R.string.lyrics_offset_value, offsetMs / MsPerSecond),
                style = MaterialTheme.typography.labelLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(min = OffsetLabelWidth)
            )
            IconButton(onClick = { onAdjust(OffsetStepMs) }, enabled = enabled) {
                Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.lyrics_offset_later))
            }
        }
    }
}

/** Half a second: small enough to land on a word, large enough that a few taps fix most tracks. */
private const val OffsetStepMs = 500L
private const val MsPerSecond = 1_000f
private val OffsetLabelWidth = 52.dp

/** Translucent, so the group reads as part of the tinted screen rather than a card pasted on it. */
private const val CONTAINER_ALPHA = 0.55f
private val ContainerInset = 6.dp

/** Explicit, because the inner clip is derived from it — concentric corners need both radii. */
private val ContainerRadius = 26.dp
