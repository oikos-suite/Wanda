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

/** A card's corner, as a share of its shorter side. */
const val CARD_ARTWORK_CORNER = 0.11f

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

/** A rounded rectangle over the moving bounds, its corner a share of their shorter side. */
@OptIn(ExperimentalSharedTransitionApi::class)
private class CornerClip : SharedTransitionScope.OverlayClip {
    var fraction: () -> Float = { 0f }
    private val card = Path()

    override fun getClipPath(
        sharedContentState: SharedTransitionScope.SharedContentState,
        bounds: Rect,
        layoutDirection: LayoutDirection,
        density: Density
    ): Path {
        val radius = bounds.minDimension * fraction().coerceIn(0f, 0.5f)
        card.reset()
        card.addRoundRect(RoundRect(bounds, CornerRadius(radius)))
        return card
    }
}

/**
 * How far a hero has landed on its page, 0 to 1, read as it draws: what makes it part of the page
 * (its foot melting into it) comes as the cover does, not on a card still in the air.
 */
@Composable
internal fun rememberHeroLanding(): () -> Float {
    val destination = LocalDestinationScope.current ?: return { 1f }
    val carried = rememberBackSwipe().carries(destination.transition)
    val motion = MaterialTheme.motionScheme
    val landed = destination.transition.animateFloat(
        transitionSpec = { motion.defaultEffectsSpec() },
        label = "heroLanding"
    ) { state ->
        // On a back swipe the page is a card, and the cover stays part of it.
        if (state == EnterExitState.Visible || carried) 1f else 0f
    }
    return remember(landed) { { landed.value } }
}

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
