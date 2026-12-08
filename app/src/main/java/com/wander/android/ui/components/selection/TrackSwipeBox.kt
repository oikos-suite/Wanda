package com.wander.android.ui.components.selection

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.graphics.shapes.RoundedPolygon
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wander.android.R
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.ui.components.AddToPlaylistViewModel
import com.wander.android.ui.components.ElasticSwipeBox
import com.wander.android.ui.components.SwipeSide
import com.wander.android.ui.components.TrackDetailsSlide
import com.wander.android.ui.components.isPlayableNow

/**
 * A track row's swipe shortcuts, two steps a side. Toward the end (right, in left-to-right) the
 * first step plays it next and the second adds it to the end of the queue; toward the start the
 * first likes it (or unlikes it) and the second opens the add-to-playlist picker. Each step ticks
 * as the pull passes into it, and every one but the picker confirms with a snackbar that offers to
 * undo it, since the row itself springs back unchanged. What the swipe offers, the row's long-press
 * arc leaves out, but for playing next ([LocalRowSwipes]).
 *
 * The queue side needs a track that would play right now; liking and adding to a playlist do not.
 * The picker is the screen's own: every screen with these rows hosts `AddToPlaylistHost`, and the
 * view model here is that same one, so opening it here raises the screen's sheet.
 *
 * Off while [enabled] is false — during a selection a swipe would be a second gesture on a row
 * whose tap already means something else. Not for the queue, whose own swipe removes the row, nor
 * for a list inside a horizontal pager, where a sideways drag already means "next page".
 *
 * Inside a [com.wander.android.ui.components.TrackDetailsHost] the row also slides left with its
 * list, under two fingers, to show its format, source and whether it is on the phone.
 */
@Composable
fun TrackSwipeBox(
    track: UnifiedTrack,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val actions: TrackSelectionViewModel = hiltViewModel()
    val playlists: AddToPlaylistViewModel = hiltViewModel()
    val likedIds by actions.likedIds.collectAsStateWithLifecycle()
    TrackSwipeSteps(
        track = track,
        liked = track.id in likedIds,
        enabled = enabled,
        actions = RowSwipeActions(
            playNext = { actions.playNext(listOf(track), it) },
            queue = { actions.addToQueue(listOf(track), it) },
            like = { done, failed -> actions.toggleLiked(track, done, failed) },
            playlist = { playlists.open(track) }.takeIf { playlists.canAdd(track) }
        ),
        modifier = modifier,
        content = content
    )
}

/** What a row's swipe steps do, each told what to say once it is done. */
internal class RowSwipeActions(
    val playNext: (message: String) -> Unit,
    val queue: (message: String) -> Unit,
    val like: (done: String, failed: String) -> Unit,
    /** Null where the track cannot be added to a playlist; the side then has one step. */
    val playlist: (() -> Unit)?
)

/** [TrackSwipeBox] once its view models have answered: whether the track is liked, what each step does. */
@Composable
internal fun TrackSwipeSteps(
    track: UnifiedTrack,
    liked: Boolean,
    enabled: Boolean,
    actions: RowSwipeActions,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val text = swipeText(track, liked)
    val looks = swipeLooks(text, liked)
    val start = if (enabled && track.isPlayableNow()) {
        listOf<() -> Unit>({ actions.playNext(text.playingNext) }, { actions.queue(text.queued) })
    } else {
        emptyList()
    }
    val end = if (enabled) {
        listOfNotNull<() -> Unit>({ actions.like(text.likeDone, text.likeFailed) }, actions.playlist)
    } else {
        emptyList()
    }
    ElasticSwipeBox(
        start = start,
        end = end,
        enabled = enabled,
        modifier = modifier,
        background = { side, step, progress ->
            val steps = if (side == SwipeSide.START) looks.take(2) else looks.drop(2).take(end.size)
            SwipeStepHint(side, step, progress, steps)
        },
        content = {
            CompositionLocalProvider(LocalRowSwipes provides enabled) { TrackDetailsSlide(track, content) }
        }
    )
}

/**
 * Whether the row being composed already offers playing next, queueing, liking and adding to a
 * playlist by swiping, so its long-press arc can give that room to everything else.
 */
internal val LocalRowSwipes = staticCompositionLocalOf { false }

/** One step of a row's swipe as the pull draws it: what it does, in which colours and shape. */
@Immutable
internal class SwipeStepLook(
    val icon: ImageVector,
    val label: String,
    val container: Color,
    val content: Color,
    val shape: RoundedPolygon
)

/** Every word a row's swipe says, resolved once in composition. */
private class SwipeText(
    val playNext: String,
    val queue: String,
    val like: String,
    val playlist: String,
    val playingNext: String,
    val queued: String,
    val likeDone: String,
    val likeFailed: String
)

@Composable
private fun swipeText(track: UnifiedTrack, liked: Boolean) = SwipeText(
    playNext = stringResource(R.string.action_play_next),
    queue = stringResource(R.string.action_queue),
    like = stringResource(if (liked) R.string.action_unlike else R.string.action_like),
    playlist = stringResource(R.string.swipe_add_to_playlist),
    playingNext = stringResource(R.string.swipe_playing_next, track.title),
    queued = stringResource(R.string.swipe_added_to_queue, track.title),
    likeDone = stringResource(if (liked) R.string.swipe_unliked else R.string.swipe_liked, track.title),
    likeFailed = stringResource(R.string.swipe_like_failed, track.title)
)

/** The four steps as they look: playing next and queueing, then liking and the playlist. */
@Composable
private fun swipeLooks(text: SwipeText, liked: Boolean): List<SwipeStepLook> {
    val colors = MaterialTheme.colorScheme
    return listOf(
        SwipeStepLook(
            Icons.AutoMirrored.Rounded.PlaylistAdd, text.playNext,
            colors.secondaryContainer, colors.onSecondaryContainer, MaterialShapes.Cookie9Sided
        ),
        SwipeStepLook(
            Icons.AutoMirrored.Rounded.QueueMusic, text.queue,
            colors.primaryContainer, colors.onPrimaryContainer, MaterialShapes.Clover4Leaf
        ),
        SwipeStepLook(
            if (liked) Icons.Rounded.FavoriteBorder else Icons.Rounded.Favorite, text.like,
            colors.tertiaryContainer, colors.onTertiaryContainer, MaterialShapes.Flower
        ),
        SwipeStepLook(
            Icons.Rounded.LibraryAdd, text.playlist,
            colors.surfaceContainerHighest, colors.primary, MaterialShapes.Gem
        )
    )
}
