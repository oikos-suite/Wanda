package com.wander.android.ui.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.ui.components.player.MiniEndSlot
import com.wander.android.ui.components.player.MiniProgress
import com.wander.android.ui.components.player.MiniStripCover
import com.wander.android.ui.components.player.MiniStripSubtitle
import com.wander.android.ui.components.player.PlayPauseIcon
import kotlin.math.abs

/**
 * The docked player: a line of cover, title, play and one more button, on the bar's glass.
 *
 * With the bar folded ([look]) the cover is a disc inside a ring of progress, and the last button
 * searches, for the tabs and their field are away; otherwise it skips, and progress is a line
 * along the foot. Everything in [look] changes from frame to frame and is read while drawing.
 *
 * [progress] is read only as it is drawn: a tick must not compose the line again.
 */
@Composable
internal fun MiniPlayer(
    track: UnifiedTrack?,
    isPlaying: Boolean,
    isBuffering: Boolean,
    progress: () -> Float,
    calls: MiniCalls,
    look: MiniLook,
    modifier: Modifier = Modifier,
    coverModifier: Modifier = Modifier
) {
    if (track == null) return
    DisposableEffect(Unit) { onDispose { QueueAnswer.miniCover = null } }

    Box(
        modifier
            .fillMaxSize()
            // In landscape a navigation bar or a cutout can stand on a side edge.
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
    ) {
        MiniProgress(progress, look)
        MiniStripCover(
            url = track.artworkUrl,
            look = look,
            modifier = coverModifier
                .align(Alignment.CenterStart)
                .offset(x = MiniCoverInset)
                // A queued track's cover lands on this one.
                .reportsScreenBounds {
                    QueueAnswer.miniCover = it
                    QueueAnswer.miniShown = { look.cover() > MINI_SHOWN_ALPHA }
                }
                .size(MiniCoverSize)
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxSize()
                .padding(start = MiniCoverInset + MiniCoverSize + 12.dp, end = MiniCoverInset)
        ) {
            FixedHeightText {
                MiniStripText(track, look, Modifier.weight(1f).padding(end = 8.dp))
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.graphicsLayer { alpha = look.content() }
            ) {
                MiniPlayButton(isPlaying, isBuffering, calls.onToggle)
                MiniEndSlot(look.fold, calls.onNext, calls.onSearch)
            }
        }
    }
}

/** What the docked player's buttons do. */
internal class MiniCalls(val onToggle: () -> Unit, val onNext: () -> Unit, val onSearch: () -> Unit)

/** How the docked player looks from frame to frame. */
internal class MiniLook(
    /** How far the bar is folded. */
    val fold: () -> Float,
    /** How much of the text, the buttons and the progress shows. */
    val content: () -> Float,
    /** How much of the cover shows: none once the travelling one has taken over. */
    val cover: () -> Float,
    /** How far a finger has pulled the title aside, to skip. */
    val swipe: () -> Float
)

/** The title and artist, the only part of the line that follows a finger swiping it aside. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun MiniStripText(track: UnifiedTrack, look: MiniLook, modifier: Modifier = Modifier) {
    Column(
        verticalArrangement = Arrangement.Center,
        // As tall as its two lines, over the row's own height where larger text needs it.
        modifier = modifier.wrapContentHeight(unbounded = true).graphicsLayer {
            val swipe = look.swipe()
            translationX = swipe
            // Gone exactly where letting go would skip.
            alpha = look.content() * (1f - (abs(swipe) / SWIPE_FADE_DISTANCE_PX).coerceIn(0f, 1f))
        }
    ) {
        Text(
            text = track.title,
            style = MaterialTheme.typography.titleSmallEmphasized,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Clip,
            modifier = Modifier.scrollingTitle()
        )
        MiniStripSubtitle(track.artist)
    }
}

/** Play or pause; the icon names itself. */
@Composable
private fun MiniPlayButton(isPlaying: Boolean, isBuffering: Boolean, onToggle: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val scale by rememberPressScale(interaction)
    IconButton(
        onClick = onToggle,
        interactionSource = interaction,
        modifier = Modifier.size(48.dp).graphicsLayer { scaleX = scale; scaleY = scale }
    ) {
        PlayPauseIcon(isPlaying = isPlaying, isBuffering = isBuffering, iconSize = 28.dp)
    }
}

/** The cover, and the gap between it and the line's edges. */
internal val MiniCoverSize = 44.dp
internal val MiniCoverInset = 8.dp

/** The swipe's own commit distance (see `TrackSwipe.kt`). */
private const val SWIPE_FADE_DISTANCE_PX = 120f

/** Above this the cover counts as showing, for a queued one to land on. */
private const val MINI_SHOWN_ALPHA = 0.5f
