package com.wander.android.ui.components

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.wander.android.ui.theme.within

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
 * Carries a cover from the card that was tapped into the page it opens, and back again.
 *
 * Not on a back swipe. The page is then a card in the finger's hold, and its cover stays on it as
 * the cell beneath keeps its own ([StaysOnCard]); flown home instead, it slid off the card and
 * across the title while the finger was still deciding.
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
 * - The bounds move on the scheme's own springs, flying home faster than out ([flightTransform]).
 *   A spring, not a timed curve: the page under the cover scales in as it flies, moving the
 *   target every frame, and a timed curve restarts on each move, so the cover jumped about.
 *
 * [key] null, no shell around it, or a key already flying from elsewhere on this screen (an album
 * listed twice) leaves the artwork where it is: two covers answering to one key flicker.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.sharedArtwork(key: String?, restingCorner: Float, travelCorner: Float): Modifier {
    val shared = LocalSharedTransitionScope.current
    val destination = LocalDestinationScope.current
    val placed = coverSpot(key)
    if (shared == null || destination == null || key == null) return placed
    val claimed = rememberSharedKeyClaim(key)
    val carried = rememberBackSwipe().carries(destination.transition)
    val onCard = rememberUpdatedState(carried)
    val config = remember { StaysOnCard(onCard) }
    val motion = MaterialTheme.motionScheme
    // At the flight's own pace, so the corner squares off as the cover grows, not before. A cover
    // that stays on its card has no corner to turn, and a spring here would outlast the swipe.
    val corner by destination.transition.animateFloat(
        transitionSpec = { if (carried) snap() else motion.defaultSpatialSpec() },
        label = "artworkCorner"
    ) { state ->
        if (state == EnterExitState.Visible) restingCorner else travelCorner
    }
    val clip = remember { CornerClip() }
    clip.fraction = { corner }
    // How far toward the hero the flight is, where one end is a hero: 0 at the other end, 1 there.
    val widest = maxOf(restingCorner, travelCorner)
    val heroEnd = minOf(restingCorner, travelCorner) == HERO_ARTWORK_CORNER && widest > 0f
    clip.heroness = if (heroEnd) ({ 1f - corner / widest }) else ({ 0f })
    val effects = motion.fastEffectsSpec<Float>()
    val flight = remember(motion) { flightTransform(motion) }
    return if (!claimed) {
        placed
    } else {
        with(shared) {
            placed.sharedBounds(
                sharedContentState = rememberSharedContentState(key, config),
                animatedVisibilityScope = destination,
                enter = fadeIn(effects),
                exit = fadeOut(effects),
                boundsTransform = flight,
                resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
                clipInOverlayDuringTransition = clip
            )
        }
    }
}

/** Lets a cover fly except while [onCard]: while a back swipe has its page as a card. */
@OptIn(ExperimentalSharedTransitionApi::class)
private class StaysOnCard(private val onCard: State<Boolean>) : SharedTransitionScope.SharedContentConfig {
    override val SharedTransitionScope.SharedContentState.isEnabled: Boolean get() = !onCard.value
}

/** Out to the larger end at the pace of what arrives, home to the smaller at the pace of a way back. */
@OptIn(ExperimentalSharedTransitionApi::class)
private fun flightTransform(motion: MotionScheme): BoundsTransform {
    val out = motion.defaultSpatialSpec<Rect>().within(Rect.VisibilityThreshold)
    val home = motion.fastSpatialSpec<Rect>().within(Rect.VisibilityThreshold)
    return BoundsTransform { initial, target -> if (target.width < initial.width) home else out }
}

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
        // Cubed: only the last stretch toward the hero cuts anything, so a cover still card-sized
        // is never eaten by a sheet's worth of rise.
        val share = heroness().coerceIn(0f, 1f).let { it * it * it }
        if (share <= 0f) return card
        val rise = minOf(with(density) { HeroSheetOverlap.toPx() }, bounds.height * MAX_CUT) * share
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

/** The most of a flying cover's height the sheet's cut may take: a sheet's rise over a hero. */
private const val MAX_CUT = 0.12f

/**
 * Keeps this above a travelling cover: the top bar's back button, which a cover landing in the
 * hero under it would otherwise hide until it landed. While a cover is in flight it is drawn in
 * the shared layout's overlay ([layer]: higher draws later), which the page's own fade does not
 * reach, so it fades in and out itself, in step with the page. Whole from the first frame, it
 * sat over the screen being left, a second top bar over the first.
 *
 * On a back swipe it stays on the card with everything else on the page.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.aboveSharedArtwork(layer: Float = 1f): Modifier {
    val shared = LocalSharedTransitionScope.current
    val destination = LocalDestinationScope.current
    if (shared == null || destination == null) return this
    val effects = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    val onCard = rememberBackSwipe().carries(destination.transition)
    return with(shared) {
        with(destination) {
            this@aboveSharedArtwork
                .renderInSharedTransitionScopeOverlay(zIndexInOverlay = layer)
                .animateEnterExit(
                    enter = if (onCard) EnterTransition.None else fadeIn(effects),
                    exit = if (onCard) ExitTransition.None else fadeOut(effects)
                )
        }
    }
}
