package com.wander.android.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.data.model.SourceType
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.data.model.shortNameRes

/**
 * A track row that slides left with its list to uncover a column of details at its end.
 *
 * Outside a [TrackDetailsHost] this draws [content] and nothing more.
 */
@Composable
internal fun BoxScope.TrackDetailsSlide(track: UnifiedTrack, content: @Composable BoxScope.() -> Unit) {
    val reveal = LocalDetailsReveal.current
    if (reveal == null) {
        content()
        return
    }
    Box(
        propagateMinConstraints = true,
        modifier = Modifier.graphicsLayer { translationX = reveal.offset },
        content = content
    )
    TrackDetailsColumn(
        track = track,
        modifier = Modifier
            .align(Alignment.CenterEnd)
            .width(DETAILS_WIDTH.dp)
            .graphicsLayer {
                translationX = size.width + reveal.offset
                alpha = reveal.progress
            }
    )
}

@Composable
private fun TrackDetailsColumn(track: UnifiedTrack, modifier: Modifier) {
    Column(
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = modifier.padding(end = 16.dp)
    ) {
        track.audioQualityLabel?.let { AudioQualityBadge(it) }
        Text(
            text = stringResource(track.source.shortNameRes),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
        Text(
            text = stringResource(track.availabilityRes()),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

private fun UnifiedTrack.availabilityRes(): Int = when {
    source == SourceType.LOCAL -> R.string.track_details_on_phone
    isDownloaded -> R.string.track_info_status_downloaded
    isCached -> R.string.track_info_status_cached
    else -> R.string.track_details_streamed
}
