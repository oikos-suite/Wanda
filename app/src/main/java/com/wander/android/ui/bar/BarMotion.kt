package com.wander.android.ui.bar

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import com.wander.android.ui.theme.within

/** The tabs' row, and the docked player's above it. */
internal val BarTabsHeight = 64.dp
internal val BarStripHeight = 60.dp

/** How far the bar stands off each side of the window, and at least off its foot. */
internal val BarSideGap = 12.dp
private val LeastGround = 12.dp

/** Between the bar and the keyboard. */
private val OverKeyboard = 8.dp

private val OpenCorner = 32.dp
private val FoldedCorner = BarStripHeight / 2

/**
 * The bar at the foot of the app, on its way between its shapes: the docked player over the tabs,
 * either of them alone, or the player folded to one line. The glass, the tabs and the docked
 * player are three things drawn over one another, so they all take their place from here.
 *
 * Everything changes every frame of a movement: read it while laying out and drawing only.
 */
@Stable
internal class BarMotion(
    fold: State<Float>,
    music: State<Float>,
    present: State<Float>,
    private val navigationBar: () -> Dp,
    private val keyboard: () -> Dp
) {
    /** 0 with the tabs out, 1 with the player's line alone. */
    val fold: Float by fold

    /** How much of the docked player is there. */
    val music: Float by music

    /** How much of the bar is there: a page that takes the whole window has none. */
    val present: Float by present

    val height: Dp get() = lerp(BarTabsHeight, lerp(BarTabsHeight + BarStripHeight, BarStripHeight, fold), music)

    val corner: Dp get() = lerp(OpenCorner, FoldedCorner, fold)

    /** The room left under the bar. A folded one has no field to type in, so no keyboard to clear. */
    val ground: Dp get() = maxOf(stillGround, (keyboard() + OverKeyboard) * (1f - fold))

    /** The room left under the docked player. */
    val stripGround: Dp get() = ground + BarTabsHeight * (1f - fold)

    /** How far down the bar still is while it comes and goes. */
    val sunk: Dp get() = (height + ground) * (1f - present)

    /** How far down the docked player still is while it comes and goes, with the bar and in it. */
    val stripSunk: Dp get() = BarStripHeight * (1f - music) + sunk

    /** What the bar covers of the window's foot, for what stands on it. */
    val covered: Dp get() = stillGround + height * present

    private val stillGround: Dp get() = maxOf(navigationBar(), LeastGround)
}

/** What decides the bar's shape on the page being shown. */
internal data class BarNeeds(
    /** The page keeps the bar at all. */
    val hasChrome: Boolean,
    /** The page is one the tabs go between. */
    val hasTabs: Boolean,
    /** A song is loaded, and its player has not been put away. */
    val hasMusic: Boolean,
    /** The page is being read downwards. */
    val isReading: Boolean
) {
    /** With no music there is nothing to fold to, so the tabs stay. */
    val isFolded: Boolean get() = !hasTabs || (hasMusic && isReading)

    val isPresent: Boolean get() = hasChrome && (hasTabs || hasMusic)

    /** What the bar covers once it is still, with its tabs out where the page has them. */
    fun covers(navigationBar: Dp): Dp = maxOf(navigationBar, LeastGround) +
        (if (isPresent && hasTabs) BarTabsHeight else 0.dp) +
        (if (isPresent && hasMusic) BarStripHeight else 0.dp)
}

@Composable
internal fun rememberBarMotion(needs: BarNeeds): BarMotion {
    val spec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>().within(HALF_A_PIXEL)
    val fold = animateFloatAsState(if (needs.isFolded) 1f else 0f, spec, label = "barFold")
    val music = animateFloatAsState(if (needs.hasMusic) 1f else 0f, spec, label = "barMusic")
    val present = animateFloatAsState(if (needs.isPresent) 1f else 0f, spec, label = "barPresent")
    val density = LocalDensity.current
    val navigationBars = WindowInsets.navigationBars
    val ime = WindowInsets.ime
    return remember(density, navigationBars, ime) {
        BarMotion(
            fold = fold,
            music = music,
            present = present,
            navigationBar = { with(density) { navigationBars.getBottom(this).toDp() } },
            keyboard = { with(density) { ime.getBottom(this).toDp() } }
        )
    }
}

/** Of the longest way any part of the bar goes. */
private const val HALF_A_PIXEL = 0.002f
