package com.wander.android.ui.screens.player

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import com.wander.android.data.model.UnifiedTrack

/**
 * The place of the whole cover, with its gestures on it and the double-tap heart over it: one tap
 * shows the lyrics, two like, a long press opens speed and pitch. The cover itself is the player
 * sheet's, since it travels between here, the corner and the docked strip: [slot] only reserves and
 * reports the space.
 *
 * While [isAway] the place is kept, so the cover knows its way back, but takes no touch.
 */
@Composable
internal fun PlayerCover(
    track: UnifiedTrack,
    isAway: Boolean,
    isLiked: Boolean,
    onLike: (UnifiedTrack) -> Unit,
    onOpenLyrics: () -> Unit,
    onOpenSpeedPitch: () -> Unit,
    /** The sheet's drag-to-skip, applied here so the gesture lives on the artwork it moves. */
    skipSwipe: Modifier,
    slot: @Composable () -> Unit
) {
    // `pointerInput` is keyed on the like state, which outlives every recomposition, and the
    // lambdas the screen passes are fresh each time — so the gestures read the current callbacks
    // through these rather than capturing the ones that existed when the detector started.
    val openLyrics by rememberUpdatedState(onOpenLyrics)
    val openSpeedPitch by rememberUpdatedState(onOpenSpeedPitch)
    val doubleTapLike = rememberCoverDoubleTapLike(track, isLiked, onLike)
    val gestures = if (isAway) {
        Modifier
    } else {
        // Controls drawn over the cover take their own touches; only bare cover reaches this.
        skipSwipe.coverTapGestures(doubleTapLike, onTap = { openLyrics() }, onLongPress = { openSpeedPitch() })
    }
    Box(Modifier.fillMaxSize().then(gestures)) {
        slot()
        CoverHeartOverlay(doubleTapLike)
    }
}
