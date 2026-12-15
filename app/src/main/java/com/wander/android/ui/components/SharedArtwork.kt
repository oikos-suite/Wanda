package com.wander.android.ui.components

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.ArcAnimationSpec
import androidx.compose.animation.core.ArcMode
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.ExperimentalAnimationSpecApi
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection

/**
 * The shell's [SharedTransitionScope], wrapped around the nav host. Null outside it (previews, a
 * dialog's own window), where [sharedArtwork] does nothing.
 */
val LocalSharedTransitionScope = staticCompositionLocalOf<SharedTransitionScope?> { null }

/** The destination's own enter/exit scope, provided by every nav destination. */
val LocalDestinationScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

/**
 * Wraps the nav host so covers can travel between destinations ([sharedArtwork]). What travels is
 * drawn in this layout's overlay: above the destinations, below the dock and the player.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun SharedArtworkLayout(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    SharedTransitionLayout(modifier) {
        CompositionLocalProvider(LocalSharedTransitionScope provides this, content = content)
    }
}

/** The key an album's cover travels under, from wherever it was tapped to the album's page. */
fun albumArtKey(albumId: String): String = "art:album:$albumId"

/** The same, for a playlist's cover. */
fun playlistArtKey(playlistId: String): String = "art:playlist:$playlistId"

/** A card's corner, as a share of its shorter side: close to `MaterialShapes.Square` at rest. */
const val CARD_ARTWORK_CORNER = 0.15f

/** A hero runs edge to edge: square corners. */
const val HERO_ARTWORK_CORNER = 0f

/**
 * Carries a cover from the card that was tapped into the page it opens, and back again (a back
 * swipe seeks it with the finger, like the rest of the transition).
 *
 * - The flight is clipped to a plain rounded rectangle whose corner goes from [restingCorner] (this
 *   end's) to [travelCorner] (the other end's) with the page's own transition, so both ends draw
 *   the same corner at every frame. Clipping to the card's own shape instead flew its press morph,
 *   half way to a circle at the moment of the tap, and grew it to the hero's size.
 * - Where one end is a hero ([HERO_ARTWORK_CORNER]), the hero's title sheet rises over its foot.
 *   The cover flies over the whole page, so a sheet drawn under it vanished as the cover landed,
 *   and one drawn over it hid the cover for most of its trip. Instead the flight cuts the sheet's
 *   rounded top out of its own foot, growing as it nears the hero ([CornerClip]): it lands
 *   exactly into the frame the sheet leaves for it, with the sheet fading in with its page.
 * - Both ends are laid out at the moving size, not scaled, so a card's corners are not blown up
 *   with it; each picture fades quickly to the other.
 * - The bounds travel on an arc, not a straight line ([FlightPath]), quick off the mark and easing
 *   in with the slightest settle past the end ([FlightEasing]), over a fixed [FLIGHT_MS]. A spring
 *   that overshot grew the cover visibly past the hero and held the page's taps for its long tail;
 *   the standard one that did not read as a flat, linear slide.
 *
 * [key] null, no shell around it, or a key already flying from elsewhere on this screen (an album
 * listed twice) leaves the artwork where it is: two covers answering to one key flicker.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.sharedArtwork(key: String?, restingCorner: Float, travelCorner: Float): Modifier {
    val shared = LocalSharedTransitionScope.current
    val destination = LocalDestinationScope.current
    if (shared == null || destination == null || key == null) return this
    val claimed = rememberSharedKeyClaim(key)
    val corner by destination.transition.animateFloat(label = "artworkCorner") { state ->
        if (state == EnterExitState.Visible) restingCorner else travelCorner
    }
    val clip = remember { CornerClip() }
    clip.fraction = { corner }
    // How far toward the hero the flight is, where one end is a hero: 0 at the other end, 1 there.
    val widest = maxOf(restingCorner, travelCorner)
    val heroEnd = minOf(restingCorner, travelCorner) == HERO_ARTWORK_CORNER && widest > 0f
    clip.heroness = if (heroEnd) ({ 1f - corner / widest }) else ({ 0f })
    val effects = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    return if (!claimed) {
        this
    } else {
        with(shared) {
            this@sharedArtwork.sharedBounds(
                sharedContentState = rememberSharedContentState(key),
                animatedVisibilityScope = destination,
                enter = fadeIn(effects),
                exit = fadeOut(effects),
                boundsTransform = FlightTransform,
                resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
                clipInOverlayDuringTransition = clip
            )
        }
    }
}

/** The cover's flight: an arc, quick to leave and settling ever so slightly past where it lands. */
@OptIn(ExperimentalSharedTransitionApi::class, ExperimentalAnimationSpecApi::class)
private val FlightTransform = BoundsTransform { _, _ ->
    ArcAnimationSpec(mode = FlightPath, durationMillis = FLIGHT_MS, easing = FlightEasing)
}

/**
 * Which side of the straight line the arc bows to. Each corner of the cover travels its own
 * quarter ellipse, so a cover rising to the hero swings out and up rather than sliding.
 */
private val FlightPath = ArcMode.ArcBelow

/** Leaves fast, lands soft, about 2% past the end at two thirds of the way, then settles back. */
private val FlightEasing = CubicBezierEasing(0.2f, 0.9f, 0.25f, 1.08f)

/** Long enough to follow the arc, short enough that the page answers taps again quickly. */
private const val FLIGHT_MS = 520

/**
 * A rounded rectangle over the moving bounds, its corner a share of their shorter side, less the
 * hero sheet's rounded top across its foot, [heroness] of the way to the sheet's full rise.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
private class CornerClip : SharedTransitionScope.OverlayClip {
    var fraction: () -> Float = { 0f }
    var heroness: () -> Float = { 0f }
    private val card = Path()
    private val sheet = Path()
    private val path = Path()

    override fun getClipPath(
        sharedContentState: SharedTransitionScope.SharedContentState,
        bounds: Rect,
        layoutDirection: LayoutDirection,
        density: Density
    ): Path {
        val radius = bounds.minDimension * fraction().coerceIn(0f, 0.5f)
        card.reset()
        card.addRoundRect(RoundRect(bounds, CornerRadius(radius)))
        val share = heroness().coerceIn(0f, 1f)
        if (share <= 0f) return card
        val rise = with(density) { HeroSheetOverlap.toPx() } * share
        val top = with(density) { HeroSheetCorner.toPx() } * share
        sheet.reset()
        sheet.addRoundRect(
            RoundRect(
                left = bounds.left,
                top = bounds.bottom - rise,
                right = bounds.right,
                bottom = bounds.bottom + top,
                topLeftCornerRadius = CornerRadius(top),
                topRightCornerRadius = CornerRadius(top)
            )
        )
        path.reset()
        path.op(card, sheet, PathOperation.Difference)
        return path
    }
}

/**
 * Keeps this above a travelling cover: the top bar's back button, which a cover landing in the
 * hero under it would otherwise hide until it landed. While a cover is in flight it is drawn in
 * the shared layout's overlay ([layer]: higher draws later), which the page's own fade does not
 * reach, so it fades in and out itself, in step with the page. Whole from the first frame, it
 * sat over the screen being left, a second top bar over the first.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.aboveSharedArtwork(layer: Float = 1f): Modifier {
    val shared = LocalSharedTransitionScope.current
    val destination = LocalDestinationScope.current
    if (shared == null || destination == null) return this
    val effects = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    return with(shared) {
        with(destination) {
            this@aboveSharedArtwork
                .renderInSharedTransitionScopeOverlay(zIndexInOverlay = layer)
                .animateEnterExit(enter = fadeIn(effects), exit = fadeOut(effects))
        }
    }
}
