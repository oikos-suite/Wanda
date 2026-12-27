package com.wander.android.ui.screens.library

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.ui.components.TrackRow

/**
 * A Library track row: the shared [TrackRow] with a ⋮ at its end in place of the heart.
 *
 * The ⋮ opens the same sheet a long press does, which is where Like lives too: a row in a list of
 * hundreds is for finding and playing, and a press that is not on the cover or the title should
 * not change the library under the finger.
 */
@Composable
internal fun LibraryTrackRow(
    track: UnifiedTrack,
    onPlay: () -> Unit,
    onLongPress: (() -> Unit)?,
    onMore: () -> Unit,
    selected: Boolean?,
    modifier: Modifier = Modifier,
    reason: String? = null
) {
    TrackRow(
        track = track,
        onPlay = onPlay,
        onLongPress = onLongPress,
        selected = selected,
        reason = reason,
        // Mid-selection a second target on the row would do something other than select it.
        onMore = onMore.takeIf { selected == null },
        modifier = modifier
    )
}
