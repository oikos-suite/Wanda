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
import com.wander.android.ui.theme.within

/** The tabs' row, and the docked player's above it. */
internal val BarTabsHeight = 56.dp
internal val BarStripHeight = 56.dp

/** How far the bar stands off each side of the window, and at least off its foot. */
internal val BarSideGap = 12.dp
private val LeastGround = 12.dp

/** Between the bar and the keyboard. */
private val OverKeyboard = 8.dp

/** Round a row's end, whichever of the two is there. */
internal val BarCorner = BarTabsHeight / 2

/**
 * The bar at the foot of the app: the tabs, and the docked player over them while there is music.
 * It is the same on every page and never moves as one is read. The glass, the tabs and the docked
 * player are three things drawn over one another, so they all take their place from here.
 *
 * Everything changes every frame of a movement: read it while laying out and drawing only.
 */
@Stable
internal class BarMotion(
    music: State<Float>,
    present: State<Float>,
    typing: State<Float>,
    private val navigationBar: () -> Dp,
    private val keyboard: () -> Dp
) {
    /** How much of the docked player is there. */
    val music: Float by music

    /** How much of the bar is there: a page that takes the whole window has none. */
    val present: Float by present

    /** How far it has made way for a search: only then is the keyboard its own to clear. */
    private val typing: Float by typing

    val height: Dp get() = BarTabsHeight + BarStripHeight * music

    /** The room left under the bar. */
    val ground: Dp get() = maxOf(stillGround, (keyboard() + OverKeyboard) * typing)

    /** The room left under the docked player. */
    val stripGround: Dp get() = ground + BarTabsHeight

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
    /** A song is loaded, and its player has not been put away. */
    val hasMusic: Boolean,
    /** The bar's own field is being typed in. */
    val isTyping: Boolean
) {
    /** What the bar covers once it is still. */
    fun covers(navigationBar: Dp): Dp = maxOf(navigationBar, LeastGround) +
        (if (hasChrome) BarTabsHeight else 0.dp) +
        (if (hasChrome && hasMusic) BarStripHeight else 0.dp)
}

@Composable
internal fun rememberBarMotion(needs: BarNeeds): BarMotion {
    val spec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>().within(HALF_A_PIXEL)
    val music = animateFloatAsState(if (needs.hasMusic) 1f else 0f, spec, label = "barMusic")
    val present = animateFloatAsState(if (needs.hasChrome) 1f else 0f, spec, label = "barPresent")
    val typing = animateFloatAsState(if (needs.isTyping) 1f else 0f, spec, label = "barTyping")
    val density = LocalDensity.current
    val navigationBars = WindowInsets.navigationBars
    val ime = WindowInsets.ime
    return remember(density, navigationBars, ime) {
        BarMotion(
            music = music,
            present = present,
            typing = typing,
            navigationBar = { with(density) { navigationBars.getBottom(this).toDp() } },
            keyboard = { with(density) { ime.getBottom(this).toDp() } }
        )
    }
}

/** Of the longest way any part of the bar goes. */
private const val HALF_A_PIXEL = 0.002f
