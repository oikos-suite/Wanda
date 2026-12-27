package com.wander.android.ui.components.player

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.wander.android.ui.screens.player.face.cornerCover
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * A subtle "settle," not a dramatic shrink — the docked cover barely moves, it just stops
 * breathing. Docked only: the full player's cover runs edge to edge, where any shrink would open a
 * gap at the screen's edges, so it breathes by [PLAYING_ZOOM] inside its frame instead.
 */
private const val PAUSED_SCALE = 0.96f

/**
 * How far the full player's cover zooms into its own frame while playing, easing back on pause.
 * The picture moves, never its edges. Shared with [PlayerCoverCarousel] so the hand-off matches.
 */
internal const val PLAYING_ZOOM = 1.04f

/**
 * Decode size for the travelling cover. **Constant on purpose.**
 *
 * Deriving it from the measured bounds meant the first frames of a drag — before the full player
 * had reported its bounds — asked for a 48 dp bitmap, and the next frame asked for a 360 dp one.
 * That is a different `ImageRequest`, so Coil decoded a second bitmap and swapped it in: the
 * "small blurry cover that grows, then gets replaced by a big one" bug. One size, one request,
 * one bitmap, for the whole gesture. Shared with [PeekArtwork], which decodes neighbour covers at
 * the same size.
 */
internal val MorphArtworkSize = 360.dp

/**
 * Corner as a percentage of the box, so the radius grows with the cover on its own. A fixed dp
 * radius would need a second animated value and would read as a small corner stretched across a
 * large image. Shared with [PeekArtwork], which is never docked and so never needs [MorphingCoverShape].
 */
internal val MorphShape = RoundedCornerShape(percent = 12)

/**
 * Space between the current cover and the neighbours waiting either side of it.
 *
 * Wide enough to park them off-screen at rest. The cover stops short of the full width now, which
 * left a margin either side — at the old 16dp the neighbours sat *in* that margin and were simply
 * visible, so the player showed three covers when it meant to show one. This is the gap that keeps
 * them past the screen edge until a swipe actually pulls one in.
 */
internal val PeekGap = 72.dp

/**
 * The single cover art shared by the docked strip and the full player, plus the previous and next
 * covers waiting either side of it.
 *
 * Composed once; only its geometry changes, inside deferred `layout` lambdas, so dragging the
 * sheet, swiping the cover or sending it to the corner neither recomposes it nor re-requests the
 * image. Where it is on its way is [travel]'s to say.
 *
 * The neighbours are composed only while a swipe is in flight ([TrackSwipeState.isSwiping], which
 * flips twice per gesture rather than every frame) and are faded out entirely while the player is
 * docked — the strip is far too small for a three-cover filmstrip to read as anything but noise.
 */
@Composable
internal fun MorphingArtwork(
    url: String?,
    contentDescription: String?,
    anchors: PlayerArtworkAnchors,
    travel: CoverTravel,
    swipe: TrackSwipeState,
    neighbours: CoverNeighbours,
    modifier: Modifier = Modifier,
    alpha: () -> Float = { 1f },
    /** The picture fills the whole screen rather than melting into the page under it. */
    fill: Boolean = false,
    isPlaying: Boolean = true,
    /** Drawn over the cover inside its shape, so it travels and shrinks with it — the video clip. */
    overlay: @Composable () -> Unit = {}
) {
    // A small settle on pause, springing back on resume — the same "breathing" idiom as the
    // player's own transport buttons, just on the thing those buttons control. The frame settles
    // while docked; open, the picture zooms inside a frame that stays put (see [PLAYING_ZOOM]).
    val pauseScale by animateFloatAsState(
        targetValue = if (isPlaying) 1f else PAUSED_SCALE,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "coverPauseScale"
    )
    val playingZoom by animateFloatAsState(
        targetValue = if (isPlaying) PLAYING_ZOOM else 1f,
        animationSpec = MaterialTheme.motionScheme.slowSpatialSpec(),
        label = "coverPlayingZoom"
    )

    // Checked here rather than inside the layout block below: the docked strip reports its bounds
    // one pass after the sheet first appears, and a `layout` lambda **must** measure its
    // measurable exactly once on every path. Bailing out inside it threw as soon as a track
    // started playing.
    val mini = anchors.miniBounds ?: return
    val insets = WindowInsets.safeDrawing
    val place: Density.() -> Rect = { travel.rect(mini, anchors.fullBounds, cornerCover(insets)) }

    if (swipe.isSwiping || (neighbours.waitInSight && travel.raw() > 0.8f)) {
        // Drawn before the current cover so it stays on top as the neighbours slide under it.
        neighbours.previousUrl?.let { PeekArtwork(it, place, travel, swipe, side = -1, neighbours.waitInSight) }
        neighbours.nextUrl?.let { PeekArtwork(it, place, travel, swipe, side = 1, neighbours.waitInSight) }
    }

    Box(
        // `graphicsLayer` goes *inside* `layout`, and the order is load-bearing. An alpha below 1
        // forces an offscreen layer, and that layer is clipped to the bounds of the node it sits
        // on. Outside the `layout` those bounds are this node's own box at the parent's origin,
        // while the cover is placed far down the screen at `rect.top` — so fading it showed only
        // the sliver where the two happened to overlap, which is the "top half of the cover"
        // effect. Inside, the layer is the placeable itself and travels with it.
        modifier = modifier
            .placeCover(place, swipe)
            .graphicsLayer {
                this.alpha = alpha()
                val settle = lerpFloat(pauseScale, 1f, travel.progress().coerceIn(0f, 1f))
                scaleX = settle
                scaleY = settle
                if (neighbours.waitInSight && travel.progress() > 0.8f) tiltWithSwipe(swipe)
            }
            .meltsIntoPage(whole = fill) { travel.melt }
            .clip(travel.shape)
    ) {
        MeltingCover(
            // While a skip is settling this is the cover the gesture already put in the slot;
            // see [TrackSwipeState.pendingArtworkUrl].
            url = swipe.pendingArtworkUrl ?: url,
            contentDescription = contentDescription,
            melt = { travel.melt },
            zoom = { lerpFloat(1f, playingZoom, travel.progress().coerceIn(0f, 1f) * (1f - travel.away)) },
            fill = fill,
            modifier = Modifier.fillMaxSize(),
            overlay = overlay
        )
    }
}

/** The covers either side of the playing one; null where a swipe that way has nothing to land on. */
internal class CoverNeighbours(
    val previousUrl: String?,
    val nextUrl: String?,
    /** They stand a little in sight beside the cover, as in a carousel, rather than only during a swipe. */
    val waitInSight: Boolean
)

/** Sizes and places the cover, shifted by the live swipe. Measures exactly once, as a `layout` must. */
private fun Modifier.placeCover(place: Density.() -> Rect, swipe: TrackSwipeState): Modifier =
    layout { measurable, _ ->
        val rect = place()
        val width = rect.width.roundToInt().coerceAtLeast(0)
        val height = rect.height.roundToInt().coerceAtLeast(0)
        val placeable = measurable.measure(Constraints.fixed(width, height))
        // The pitch the neighbours are spaced by, published so a committed swipe carries this cover
        // off by exactly one slot instead of an arbitrary distance.
        swipe.stepPx = rect.width + PeekGap.toPx()
        layout(width, height) {
            placeable.place(x = (rect.left + swipe.shift).roundToInt(), y = rect.top.roundToInt())
        }
    }

/** Shrinks the open cover and turns it on its vertical axis as a swipe carries it away. */
private fun GraphicsLayerScope.tiltWithSwipe(swipe: TrackSwipeState) {
    val step = swipe.stepPx.takeIf { it > 0f } ?: FullExitDistance
    val offset = swipe.shift
    val progressAway = (abs(offset) / step).coerceIn(0f, 1f)
    val swipeScale = lerpFloat(1f, 0.85f, progressAway)
    scaleX *= swipeScale
    scaleY *= swipeScale
    rotationY = (-offset / step * 12f).coerceIn(-14f, 14f)
    cameraDistance = 12f * density
}
