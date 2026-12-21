package com.wander.android.ui.navigation

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import com.wander.android.ui.components.BackSwipe
import com.wander.android.ui.components.rememberBackSwipe

/**
 * What the nav graph's transitions are made from: the theme's springs, and whether the back under
 * way is a swipe. The graph's transition lambdas are not composable and can read neither, so the
 * shell reads both once and passes them down.
 */
@Stable
class PageMotion internal constructor(
    internal val scheme: MotionScheme,
    private val swipe: BackSwipe
) {
    /**
     * Whether a finger is taking the page away. The page is then drawn as a card in the finger's
     * hold ([backCard]) and the one beneath simply stands there, so neither gets a transition of
     * its own.
     */
    internal val isSwipingBack: Boolean get() = swipe.isActive
}

@Composable
fun rememberPageMotion(): PageMotion {
    val scheme = MaterialTheme.motionScheme
    val swipe = rememberBackSwipe()
    return remember(scheme, swipe) { PageMotion(scheme, swipe) }
}
