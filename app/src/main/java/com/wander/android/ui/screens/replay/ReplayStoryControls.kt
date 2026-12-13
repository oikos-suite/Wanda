package com.wander.android.ui.screens.replay

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.ui.components.ConnectedGap
import com.wander.android.ui.components.ConnectedSegment

/**
 * Sound and pause as one connected pair, then close in its own round button, top right of the
 * story. Sharing moved to its own wide button at the foot, [ReplayShareButton].
 *
 * Pause is a toggle, not a hold: holding a finger down still freezes the card, but somebody who
 * wants to read the list of their top artists properly should not have to keep their thumb on the
 * glass to do it. It fills solid while paused, the icon cut out in the card's colour, so the state
 * reads at a glance.
 */
@Composable
internal fun ReplayStoryControls(
    isPaused: Boolean,
    /** The card's background, which the paused button's icon is cut out in. */
    container: Color,
    canPause: Boolean,
    onTogglePause: () -> Unit,
    onClose: () -> Unit,
    /** Whether the songs under the cards are off. */
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    modifier: Modifier = Modifier
) {
    val content = LocalContentColor.current
    val glass = content.copy(alpha = CONTROL_ALPHA)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ControlGap),
        modifier = modifier
    ) {
        SoundAndPause(isPaused, container, canPause, onTogglePause, isMuted, onToggleMute)
        FilledIconButton(
            onClick = onClose,
            shapes = IconButtonDefaults.shapes(),
            colors = IconButtonDefaults.filledIconButtonColors(containerColor = glass, contentColor = content),
            modifier = Modifier.size(ControlSize)
        ) {
            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.replay_close))
        }
    }
}

/** Sound, and pause beside it where something counts down, as one connected pair on glass. */
@Composable
private fun SoundAndPause(
    isPaused: Boolean,
    container: Color,
    canPause: Boolean,
    onTogglePause: () -> Unit,
    isMuted: Boolean,
    onToggleMute: () -> Unit
) {
    val content = LocalContentColor.current
    val glass = content.copy(alpha = CONTROL_ALPHA)
    Row(
        horizontalArrangement = Arrangement.spacedBy(ConnectedGap),
        modifier = Modifier.height(ControlSize).width(if (canPause) SegmentWidth * 2 else SegmentWidth)
    ) {
        ConnectedSegment(
            onClick = onToggleMute,
            container = glass,
            content = content,
            outerCorner = ControlSize / 2,
            first = true,
            last = !canPause
        ) {
            Icon(
                imageVector = if (isMuted) {
                    Icons.AutoMirrored.Rounded.VolumeOff
                } else {
                    Icons.AutoMirrored.Rounded.VolumeUp
                },
                contentDescription = stringResource(
                    if (isMuted) R.string.replay_sound_on else R.string.replay_sound_off
                ),
                modifier = Modifier.size(22.dp)
            )
        }
        if (canPause) {
            ConnectedSegment(
                onClick = onTogglePause,
                container = if (isPaused) content else glass,
                content = if (isPaused) container else content,
                outerCorner = ControlSize / 2,
                first = false,
                last = true
            ) {
                Icon(
                    imageVector = if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                    contentDescription = stringResource(
                        if (isPaused) R.string.replay_resume else R.string.replay_pause
                    ),
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

/** "Partager cette carte", wide at the foot of the story: the card's own colour on white. */
@Composable
internal fun ReplayShareButton(onShare: () -> Unit, modifier: Modifier = Modifier) {
    val ink = LocalReplayContainer.current
    Surface(
        onClick = onShare,
        shape = CircleShape,
        color = LocalContentColor.current,
        contentColor = ink,
        modifier = modifier.fillMaxWidth().height(ShareHeight)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
        ) {
            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(22.dp))
            Text(
                text = stringResource(R.string.replay_share),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

private val ControlGap = 8.dp
private val ControlSize = 48.dp
private val SegmentWidth = 52.dp
private val ShareHeight = 56.dp
private const val CONTROL_ALPHA = 0.22f
