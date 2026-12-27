package com.wander.android.ui.screens.artist

import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.ui.components.NumberedTrackRow
import com.wander.android.ui.components.TrackRow
import com.wander.android.ui.components.arrives
import com.wander.android.ui.components.flatListItem
import com.wander.android.ui.components.selection.TrackSwipeBox

/**
 * One song in a track bucket of the artist page, with the swipe shortcuts on. Always on: the artist
 * page has no multi-select for a swipe to compete with. [number] sets it in a list of songs the
 * page is about, without their covers; without one the row has its own cover.
 */
@Composable
internal fun LazyItemScope.ArtistTrackRow(
    track: UnifiedTrack,
    index: Int,
    onPlay: () -> Unit,
    onLongPress: () -> Unit,
    number: Int? = null
) {
    TrackSwipeBox(track = track, enabled = true, modifier = Modifier.animateItem().arrives(index)) {
        if (number != null) {
            NumberedTrackRow(track = track, number = number, onPlay = onPlay, onLongPress = onLongPress)
        } else {
            TrackRow(
                track = track,
                onPlay = onPlay,
                onLongPress = onLongPress,
                modifier = Modifier.flatListItem()
            )
        }
    }
}
