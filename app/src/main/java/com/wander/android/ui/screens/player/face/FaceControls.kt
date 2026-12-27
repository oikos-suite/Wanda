package com.wander.android.ui.screens.player.face

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.wander.android.core.playback.PlaybackState
import com.wander.android.core.playback.indexInPlayOrder
import com.wander.android.ui.screens.player.PlayerControls
import com.wander.android.ui.screens.player.TransportCalls
import com.wander.android.ui.screens.player.lens.SeekLens
import com.wander.android.ui.screens.player.lens.clearsFor

/**
 * Everything you touch to play: the wavy seek bar, the transport, and the way to the lyrics and the
 * queue with the next song's name between them. The same under every face, in the same place.
 */
@Composable
internal fun FaceControls(
    faces: PlayerFaces,
    lens: SeekLens,
    state: PlaybackState,
    calls: TransportCalls,
    onOpenQueue: () -> Unit,
    modifier: Modifier = Modifier,
    seekBar: @Composable () -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .keepsTouches()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
            .padding(start = 24.dp, end = 24.dp, bottom = 6.dp)
    ) {
        seekBar()
        PlayerControls(
            state = state,
            calls = calls,
            modifier = Modifier.padding(top = 14.dp).clearsFor(lens, ControlsDrop)
        )
        FaceFoot(
            face = faces.face,
            // Play order, not index order: under shuffle this has to be the track a skip lands on.
            next = state.indexInPlayOrder(1)?.let(state.queue::getOrNull),
            isRadioMode = state.isRadioMode,
            onToggleLyrics = { faces.toggle(PlayerFace.LYRICS) },
            onToggleQueue = onOpenQueue,
            modifier = Modifier.padding(top = 10.dp).clearsFor(lens, FootDrop)
        )
    }
}

/**
 * Makes the controls the thing a touch among them lands on, without consuming anything.
 *
 * In the immersive layout the cover is a sibling *under* them, and Compose hands a touch to the
 * topmost sibling that has pointer input: without one here, a tap between two buttons fell through
 * and opened the lyrics. Nothing is consumed, so the sheet's own drags still see it all.
 */
private fun Modifier.keepsTouches(): Modifier = pointerInput(Unit) {
    awaitEachGesture { awaitFirstDown(requireUnconsumed = false) }
}

/** How far each row goes as it clears out of the lens's way. */
internal val ControlsDrop = 170.dp
private val FootDrop = 120.dp
