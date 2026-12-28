package com.wander.android.ui.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.ui.components.FixedHeightText
import com.wander.android.ui.components.player.CookiePlayButton
import com.wander.android.ui.components.player.MiniBleedingCover
import com.wander.android.ui.components.player.MiniCoverBleedWidth
import com.wander.android.ui.components.player.MiniProgressHairline
import com.wander.android.ui.components.player.MiniProgressHeight
import com.wander.android.ui.components.player.MiniStripSubtitle
import kotlin.math.abs

/**
 * The docked player, on its card's glass (`ShellBar`): the cover bleeds in from the leading edge and
 * fades into the card, with the title starting over the fade, then play and next; how far the song
 * is runs along the foot. [coverModifier] goes on the cover, where the travelling one sets out from.
 *
 * Everything in [look] and [progress] changes from frame to frame and is read only while drawing: a
 * tick must not compose the strip again.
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

    Box(modifier.fillMaxSize()) {
        // Edge to edge, under any side inset: stopping short of the card's edge would leave a strip
        // of card between the two.
        MiniBleedingCover(
            url = track.artworkUrl,
            alpha = look.cover,
            modifier = coverModifier
                // A queued track's cover lands on the square at the strip's start.
                .reportsScreenBounds {
                    QueueAnswer.miniCover = Rect(it.left, it.top, it.left + it.height, it.bottom)
                    QueueAnswer.miniShown = { look.cover() > MINI_SHOWN_ALPHA }
                }
                .width(MiniCoverBleedWidth)
                .fillMaxHeight()
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxSize()
                // In landscape a navigation bar or a cutout can stand on a side edge.
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .padding(start = MiniTextInset, end = 8.dp)
        ) {
            FixedHeightText {
                MiniStripText(track, look, Modifier.weight(1f).padding(end = 8.dp))
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.graphicsLayer { alpha = look.content() }
            ) {
                CookiePlayButton(isPlaying, isBuffering, calls.onToggle)
                MiniNextButton(calls.onNext)
            }
        }
        MiniProgressHairline(
            progress = progress,
            alpha = look.content,
            modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().height(MiniProgressHeight)
        )
    }
}

/** What the docked player's buttons do. */
internal class MiniCalls(val onToggle: () -> Unit, val onNext: () -> Unit)

/** How the docked player looks from frame to frame. */
internal class MiniLook(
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
            style = MaterialTheme.typography.titleMediumEmphasized,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Clip,
            modifier = Modifier.scrollingTitle()
        )
        MiniStripSubtitle(track.artist)
    }
}

/** The next song, one tap away on every page. */
@Composable
private fun MiniNextButton(onNext: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val scale by rememberPressScale(interaction)
    IconButton(
        onClick = onNext,
        interactionSource = interaction,
        colors = IconButtonDefaults.iconButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant),
        modifier = Modifier.graphicsLayer { scaleX = scale; scaleY = scale }
    ) {
        Icon(Icons.Rounded.SkipNext, contentDescription = stringResource(R.string.action_next))
    }
}

/** Where the title starts: halfway across the cover's fade, so it reads on the art. */
private val MiniTextInset = 64.dp

/** The swipe's own commit distance (see `TrackSwipe.kt`). */
private const val SWIPE_FADE_DISTANCE_PX = 120f

/** Above this the cover counts as showing, for a queued one to land on. */
private const val MINI_SHOWN_ALPHA = 0.5f
