package com.wander.android.ui.components.player

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import com.wander.android.R
import com.wander.android.core.playback.PlaybackState
import com.wander.android.core.playback.PlayerConnection
import com.wander.android.core.playback.progressOf
import com.wander.android.core.playback.rememberPlaybackPosition
import com.wander.android.ui.bar.BarSideGap
import com.wander.android.ui.bar.BarStripHeight
import com.wander.android.ui.components.MiniCalls
import com.wander.android.ui.components.MiniLook
import com.wander.android.ui.components.MiniPlayer

/** The docked player's line at the top of the sheet, on the bar's glass. */
@Composable
internal fun BoxScope.PlayerSheetDockedSection(
    playback: PlaybackState,
    playerConnection: PlayerConnection,
    look: MiniLook,
    docked: Boolean,
    swipe: Modifier,
    anchors: PlayerArtworkAnchors,
    onExpand: () -> Unit,
    onSearch: () -> Unit
) {
    // Skipping back is otherwise only a swipe, which TalkBack and Switch Access cannot make; both
    // directions are offered as actions on the strip itself.
    val previousLabel = stringResource(R.string.action_previous)
    val nextLabel = stringResource(R.string.action_next)
    val skipActions = remember(playerConnection, previousLabel, nextLabel) {
        listOf(
            CustomAccessibilityAction(previousLabel) { playerConnection.previous(); true },
            CustomAccessibilityAction(nextLabel) { playerConnection.next(); true }
        )
    }
    val position = rememberPlaybackPosition(playerConnection)
    MiniPlayer(
        track = playback.shownTrack,
        isPlaying = playback.isPlaying,
        isBuffering = playback.isBuffering,
        // Of the length the player reports: a track's own is missing from some sources.
        progress = { progressOf(position.value.positionMs, playback.durationMs) },
        calls = MiniCalls(playerConnection::togglePlayPause, playerConnection::next, onSearch),
        look = look,
        // Where the travelling cover sets out from.
        coverModifier = Modifier.onGloballyPositioned(anchors::onMiniPositioned),
        modifier = Modifier
            .align(Alignment.TopCenter)
            .fillMaxWidth()
            .padding(horizontal = BarSideGap)
            .height(BarStripHeight)
            .then(if (docked) swipe else Modifier)
            .clickable(
                role = Role.Button,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = docked,
                onClickLabel = stringResource(R.string.player_open),
                onClick = onExpand
            )
            .then(if (docked) Modifier.semantics { customActions = skipActions } else Modifier)
    )
}
