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
import com.wander.android.ui.navigation.DockRowHeight
import com.wander.android.ui.theme.within

/** The docked player's card: its row and the air above and below it. */
internal val BarStripHeight = 64.dp

/** How far the cards stand off the window's sides, and off its foot, the keyboard and each other. */
internal val BarSideGap = 12.dp
internal val BarGap = 5.dp

/**
 * The two cards at the foot of the app: the dock, with search and the user's own buttons, and the
 * docked player over it while there is music. The glass and the docked player are drawn apart, so
 * both take their place from here.
 *
 * Everything changes every frame of a movement: read it while laying out and drawing only.
 */
@Stable
internal class BarMotion(
    music: State<Float>,
    dock: State<Float>,
    present: State<Float>,
    typing: State<Float>,
    private val navigationBar: () -> Dp,
    private val keyboard: () -> Dp
) {
    private val hasMusic by music
    private val hasDock by dock
    private val present by present
    private val typing by typing

    /** How much of the docked player is there. */
    val strip: Float get() = hasMusic * present

    /** How much of the dock is there: it leaves as a page is read, and on the pages under a tab. */
    val dock: Float get() = hasDock * present

    /** The room left under the lowest card. Only the dock's own field has it clear the keyboard. */
    val ground: Dp get() = maxOf(navigationBar(), keyboard() * typing) + BarGap

    /** The room left under the docked player. */
    val stripGround: Dp get() = ground + (DockRowHeight + BarGap) * hasDock

    /** How far down each card still is while it comes and goes. */
    val dockSunk: Dp get() = (DockRowHeight + ground) * (1f - dock)
    val stripSunk: Dp get() = (BarStripHeight + stripGround) * (1f - strip)

    /** What the cards cover of the window's foot, for what stands on them. */
    val covered: Dp
        get() = navigationBar() + BarGap + (DockRowHeight + BarGap * strip) * dock + BarStripHeight * strip
}

/** What decides the cards on the page being shown. */
internal data class BarNeeds(
    /** The page keeps the docked player at all. */
    val hasChrome: Boolean,
    /** The page keeps the dock. */
    val hasDock: Boolean,
    /** The dock has stepped aside for a page being read. */
    val isDockAway: Boolean,
    /** A song is loaded, and its player has not been put away. */
    val hasMusic: Boolean,
    /** The dock's own field is being typed in. */
    val isTyping: Boolean
) {
    /** What the cards cover once still. The dock counts while it is away: the page must not shift. */
    fun covers(navigationBar: Dp): Dp {
        val dock = if (hasDock) DockRowHeight else 0.dp
        val strip = if (hasChrome && hasMusic) BarStripHeight else 0.dp
        val between = if (hasDock && hasMusic) BarGap else 0.dp
        return navigationBar + BarGap + dock + between + strip
    }
}

@Composable
internal fun rememberBarMotion(needs: BarNeeds): BarMotion {
    val spec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>().within(HALF_A_PIXEL)
    val music = animateFloatAsState(if (needs.hasMusic) 1f else 0f, spec, label = "barMusic")
    val dock = animateFloatAsState(if (needs.hasDock && !needs.isDockAway) 1f else 0f, spec, label = "barDock")
    val present = animateFloatAsState(if (needs.hasChrome) 1f else 0f, spec, label = "barPresent")
    val typing = animateFloatAsState(if (needs.isTyping) 1f else 0f, spec, label = "barTyping")
    val density = LocalDensity.current
    val navigationBars = WindowInsets.navigationBars
    val ime = WindowInsets.ime
    return remember(density, navigationBars, ime) {
        BarMotion(
            music = music,
            dock = dock,
            present = present,
            typing = typing,
            navigationBar = { with(density) { navigationBars.getBottom(this).toDp() } },
            keyboard = { with(density) { ime.getBottom(this).toDp() } }
        )
    }
}

/** Of the longest way any card goes. */
private const val HALF_A_PIXEL = 0.002f
