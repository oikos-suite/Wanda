package com.wander.android.ui.screens.player

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Forward30
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.core.playback.EpisodeJumps
import com.wander.android.core.playback.PlaybackState
import com.wander.android.core.playback.PlayerConnection
import com.wander.android.core.playback.RepeatMode
import com.wander.android.ui.components.ConnectedGap
import com.wander.android.ui.components.ConnectedSegment
import com.wander.android.ui.components.player.PlayPauseIcon
import com.wander.android.ui.components.rememberHaptics

/** What the transport asks of the player. */
internal class TransportCalls(
    val onPlayPause: () -> Unit,
    val onPrevious: () -> Unit,
    val onNext: () -> Unit,
    /** An episode's jumps, in milliseconds and below zero to go back. */
    val onSeekBy: (Long) -> Unit,
    /** One step of a held skip; false once there is nowhere further to go. */
    val onHoldSeek: (Long) -> Boolean,
    val onShuffle: () -> Unit,
    val onRepeat: () -> Unit
) {
    constructor(connection: PlayerConnection) : this(
        onPlayPause = connection::togglePlayPause,
        onPrevious = connection::previous,
        onNext = connection::next,
        onSeekBy = connection::seekBy,
        onHoldSeek = { !connection.isFollowing && connection.holdSeekStep(it) },
        onShuffle = connection::toggleShuffle,
        onRepeat = connection::toggleRepeat
    )
}

/**
 * The transport, as one M3 Expressive connected group: shuffle · previous · play/pause · next ·
 * repeat — or, for a podcast episode, back 10s and forward 30s in place of the skips, since missing
 * a sentence is far more common than wanting another episode. Holding either skip scrubs instead,
 * until the finger lifts.
 *
 * The same group the long-press menu is built from: a hair apart, round at the two ends, nearly
 * square where neighbours meet; a pressed button widens while the others give way. Play is the
 * widest and the only primary one, so the eye lands on it first, and its shape carries the state:
 * a stadium while paused, squarer while music plays.
 */
@Composable
internal fun PlayerControls(
    state: PlaybackState,
    calls: TransportCalls,
    modifier: Modifier = Modifier
) {
    val isEpisode = state.currentTrack?.isEpisode == true
    val prevInteraction = remember { MutableInteractionSource() }
    val nextInteraction = remember { MutableInteractionSource() }
    val canHoldSeek = state.isSeekable && state.currentTrack?.isLive != true
    val prevHold = rememberHoldToSeek(prevInteraction, calls, direction = -1, enabled = canHoldSeek)
    val nextHold = rememberHoldToSeek(nextInteraction, calls, direction = 1, enabled = canHoldSeek)

    Row(
        horizontalArrangement = Arrangement.spacedBy(ConnectedGap),
        modifier = modifier.fillMaxWidth().height(TransportHeight)
    ) {
        ShuffleSegment(state, calls)
        SkipSegment(
            onClick = {
                when {
                    prevHold.consumeClick() -> Unit
                    isEpisode -> calls.onSeekBy(-EpisodeJumps.BACK_MS)
                    else -> calls.onPrevious()
                }
            },
            interaction = prevInteraction,
            icon = if (isEpisode) Icons.Rounded.Replay10 else Icons.Rounded.SkipPrevious,
            description = stringResource(if (isEpisode) R.string.player_rewind_10 else R.string.action_previous)
        )
        PlaySegment(state, calls)
        SkipSegment(
            onClick = {
                when {
                    nextHold.consumeClick() -> Unit
                    isEpisode -> calls.onSeekBy(EpisodeJumps.FORWARD_MS)
                    else -> calls.onNext()
                }
            },
            interaction = nextInteraction,
            icon = if (isEpisode) Icons.Rounded.Forward30 else Icons.Rounded.SkipNext,
            description = stringResource(if (isEpisode) R.string.player_forward_30 else R.string.action_next)
        )
        RepeatSegment(state, calls)
    }
}

@Composable
private fun RowScope.PlaySegment(state: PlaybackState, calls: TransportCalls) {
    val haptics = rememberHaptics()
    val label = stringResource(if (state.isPlaying) R.string.action_pause else R.string.action_play)
    ConnectedSegment(
        onClick = {
            haptics.toggled(!state.isPlaying)
            calls.onPlayPause()
        },
        container = MaterialTheme.colorScheme.primary,
        content = MaterialTheme.colorScheme.onPrimary,
        outerCorner = TransportCorner,
        first = false,
        last = false,
        baseWeight = PLAY_WEIGHT,
        restCorner = if (state.isPlaying) PlayingCorner else TransportCorner,
        modifier = Modifier.semantics { contentDescription = label }
    ) {
        // The button says play or pause; the icon would only say it again.
        Box(Modifier.clearAndSetSemantics { }) {
            PlayPauseIcon(isPlaying = state.isPlaying, isBuffering = state.isBuffering, iconSize = PlayIconSize)
        }
    }
}

@Composable
private fun RowScope.SkipSegment(
    onClick: () -> Unit,
    interaction: MutableInteractionSource,
    icon: ImageVector,
    description: String
) {
    ConnectedSegment(
        onClick = onClick,
        container = MaterialTheme.colorScheme.surfaceContainerHigh,
        content = MaterialTheme.colorScheme.onSurface,
        outerCorner = TransportCorner,
        first = false,
        last = false,
        interactionSource = interaction
    ) {
        Icon(icon, contentDescription = description, modifier = Modifier.size(SkipIconSize))
    }
}

@Composable
private fun RowScope.ShuffleSegment(state: PlaybackState, calls: TransportCalls) {
    PlayerOrderSegment(
        icon = Icons.Rounded.Shuffle,
        description = stringResource(R.string.action_shuffle),
        unavailableDescription = stringResource(R.string.player_shuffle_unavailable),
        active = state.isShuffle,
        enabled = !state.orderLocked,
        onToggle = calls.onShuffle,
        first = true,
        last = false,
        spinOnToggle = true
    )
}

@Composable
private fun RowScope.RepeatSegment(state: PlaybackState, calls: TransportCalls) {
    val one = state.repeatMode == RepeatMode.ONE
    PlayerOrderSegment(
        icon = if (one) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
        description = stringResource(if (one) R.string.action_repeat_one else R.string.action_repeat),
        unavailableDescription = stringResource(R.string.player_repeat_unavailable),
        active = state.repeatMode != RepeatMode.OFF,
        enabled = !state.orderLocked,
        onToggle = calls.onRepeat,
        first = false,
        last = true
    )
}

private val TransportHeight = 72.dp

/** Half the group's height: the round ends, and play's shape while paused. */
internal val TransportCorner = 36.dp

/** Play's corners while music plays: still soft, clearly squarer than the paused stadium. */
private val PlayingCorner = 26.dp

private val SkipIconSize = 32.dp
private val PlayIconSize = 40.dp

/** Play's share of the row against 1 for each of the others. */
private const val PLAY_WEIGHT = 1.9f
