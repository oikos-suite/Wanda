package com.wander.android.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.wander.android.R
import com.wander.android.data.model.SourceType
import com.wander.android.data.model.UnifiedTrack

/**
 * "Not on this phone", opening under a track's subtitle when the app is cut off and this track
 * needs the network, so a dimmed row says why it is dimmed. Folds away when the network is back.
 */
@Composable
internal fun OfflineUnavailableNote(track: UnifiedTrack, enabled: Boolean) {
    val motion = MaterialTheme.motionScheme
    AnimatedVisibility(
        visible = !enabled && LocalOfflinePlayback.current && track.source != SourceType.UNRESOLVED,
        enter = expandVertically(motion.defaultSpatialSpec()) + fadeIn(motion.defaultEffectsSpec()),
        exit = shrinkVertically(motion.defaultSpatialSpec()) + fadeOut(motion.fastEffectsSpec())
    ) {
        Text(
            text = stringResource(R.string.track_not_on_phone),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.error,
            maxLines = 1
        )
    }
}
