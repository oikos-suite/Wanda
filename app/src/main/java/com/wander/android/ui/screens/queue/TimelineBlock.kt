package com.wander.android.ui.screens.queue

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.lerp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.ui.components.Artwork
import com.wander.android.ui.theme.rememberCoverSeedColor

/**
 * One entry of the queue's timeline, tinted with its own cover. At [progress] 0 it is the Up next
 * row it grows out of — a full cover, title and artist; at 1 a slim block with a small cover, the
 * title and the length, as tall as the track is long. The playing track is ringed. Past the stop
 * line it is [dimmed]: still in the queue, but not playing tonight.
 */
@Composable
internal fun TimelineBlock(span: TimelineSpan, frame: BlockFrame, progress: Float, dimmed: Boolean) {
    val track = span.entry.track
    val base = MaterialTheme.colorScheme.surfaceContainerHigh
    val seed = rememberCoverSeedColor(track.artworkUrl)
    val tinted = seed?.let { lerp(base, it, COVER_TINT) } ?: base
    val fade by animateFloatAsState(
        targetValue = if (dimmed) DIMMED_ALPHA else 1f,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "timelineBlockAlpha"
    )
    val playing = span.entry.role == QueueItemRole.CURRENT
    val showsText = frame.height >= MinTextHeight

    Surface(
        color = lerp(base, tinted, progress),
        shape = RoundedCornerShape(lerp(RowCorner, BlockCorner, progress)),
        border = if (playing) BorderStroke(PlayingRing, MaterialTheme.colorScheme.primary) else null,
        modifier = Modifier
            .offset(y = frame.top)
            .padding(start = frame.start, end = TimelineEnd)
            .fillMaxWidth()
            .height(frame.height)
            .graphicsLayer { this.alpha = fade * if (playing) progress else 1f }
    ) {
        if (showsText) BlockContent(track, progress)
    }
}

/** The row's cover, title and artist, shrinking to a block's small cover, title and length. */
@Composable
private fun BlockContent(track: UnifiedTrack, progress: Float) {
    val coverSize = lerp(RowCover, BlockCover, progress)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(lerp(RowGutter, BlockGutter, progress)),
        modifier = Modifier.fillMaxSize().padding(horizontal = lerp(RowPadding, BlockPadding, progress))
    ) {
        Artwork(
            url = track.artworkUrl,
            contentDescription = null,
            sizeDp = coverSize,
            shape = RoundedCornerShape(lerp(RowCoverCorner, BlockCoverCorner, progress)),
            modifier = Modifier.size(coverSize)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                style = lerp(MaterialTheme.typography.bodyLarge, MaterialTheme.typography.labelMedium, progress),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (progress < 1f) {
                Text(
                    text = track.artist,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .graphicsLayer { this.alpha = 1f - progress }
                        .height(lerp(ArtistLine, 0.dp, progress))
                )
            }
        }
        Text(
            text = track.durationFormatted,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** How much of the cover's colour a block takes on, and how far a block past the stop line fades. */
private const val COVER_TINT = 0.42f
private const val DIMMED_ALPHA = 0.25f

/** Below this a block is a coloured bar: no room for a line of text. */
private val MinTextHeight = 16.dp
private val PlayingRing = 1.5.dp

/** The Up next row a block starts as (see `TrackRow`), and the block it becomes. */
private val RowCover = 52.dp
private val BlockCover = 16.dp
private val RowCorner = 16.dp
private val BlockCorner = 10.dp
private val RowCoverCorner = 12.dp
private val BlockCoverCorner = 5.dp
private val RowGutter = 12.dp
private val BlockGutter = 8.dp
private val RowPadding = 8.dp
private val BlockPadding = 6.dp
private val ArtistLine = 20.dp
