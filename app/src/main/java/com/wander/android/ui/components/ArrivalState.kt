package com.wander.android.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.wander.android.ui.theme.LocalReducedMotion
import kotlinx.coroutines.delay

/**
 * When a page's content landed, so the blocks that make it up can rise into place together the
 * moment it does — and only then.
 *
 * A list recomposes its rows as they scroll back into view, and a row that rose every time it
 * reappeared would turn reading into a show. So the rise is tied to the arrival, not to the row:
 * a block composed within [RISE_WINDOW_MS] of it rises, one scrolled to later is simply there.
 */
@Stable
internal class ArrivalState internal constructor() {
    internal var arrivedAt: Long = NOT_YET
        private set

    internal fun markArrived(now: Long) {
        if (arrivedAt == NOT_YET) arrivedAt = now
    }

    internal fun isFresh(now: Long): Boolean = arrivedAt != NOT_YET && now - arrivedAt < RISE_WINDOW_MS
}

/** An [ArrivalState] that notes the first time [arrived] is true. */
@Composable
internal fun rememberArrivalState(arrived: Boolean): ArrivalState {
    val state = remember { ArrivalState() }
    if (arrived) state.markArrived(System.currentTimeMillis())
    return state
}

/**
 * The block rises a short way and settles, [order] steps after the first, on the theme's spatial
 * spring. Paired with the list's own `animateItem()` fade, the content comes up out of where its
 * skeleton was instead of replacing it in one cut.
 */
@Composable
internal fun Modifier.arrivalRise(state: ArrivalState, order: Int): Modifier {
    val fresh = remember(state) { state.isFresh(System.currentTimeMillis()) }
    if (LocalReducedMotion.current || !fresh) return this
    val rise = with(LocalDensity.current) { RiseDistance.toPx() }
    val progress = remember { Animatable(0f) }
    val spec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    LaunchedEffect(progress) {
        delay(order.coerceIn(0, MAX_STAGGERED_ORDER) * STAGGER_STEP_MS)
        progress.animateTo(1f, spec)
    }
    return graphicsLayer { translationY = (1f - progress.value) * rise }
}

private const val NOT_YET = -1L
private const val RISE_WINDOW_MS = 700L
private const val STAGGER_STEP_MS = 45L
private const val MAX_STAGGERED_ORDER = 6
private val RiseDistance = 18.dp
