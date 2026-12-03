package com.wander.android.ui.screens.home

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.animate
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Velocity
import com.wander.android.data.model.PastStep

/**
 * The notches of Home's pull, in the order the finger reaches them: a short pull refreshes, as it
 * always has, and every notch past that reaches one step further back in time. [NONE] is a pull
 * too short to do anything when let go.
 */
internal enum class TimeNotch(val step: PastStep?) {
    NONE(null),
    REFRESH(null),
    YESTERDAY(PastStep.YESTERDAY),
    WEEK(PastStep.WEEK),
    MONTH(PastStep.MONTH),
    YEAR(PastStep.YEAR)
}

/**
 * The notch a pull of [pulledDp] has reached: refresh from [FIRST_NOTCH_DP], then nothing new until
 * [PAST_DP], where yesterday starts, and one step further back every [NOTCH_DP] after that. The
 * long stretch of refresh keeps an ordinary pull to refresh from landing on yesterday.
 */
internal fun notchAt(pulledDp: Float): TimeNotch = when {
    pulledDp < FIRST_NOTCH_DP -> TimeNotch.NONE
    pulledDp < PAST_DP -> TimeNotch.REFRESH
    else -> {
        val index = TimeNotch.YESTERDAY.ordinal + ((pulledDp - PAST_DP) / NOTCH_DP).toInt()
        TimeNotch.entries[index.coerceAtMost(TimeNotch.entries.lastIndex)]
    }
}

/**
 * How far Home has been pulled down past its top, and what letting go there does.
 *
 * Fed by nested scroll rather than its own gesture, so the list keeps every touch it had: only the
 * part of a downward drag the list could not use — it was already at the top — moves the page, at
 * [RESISTANCE] of the finger's travel. Dragging back up gives the pull back before the list scrolls.
 * Letting go reports the notch reached to [onRelease] and springs the page back into place.
 */
@Stable
internal class TimePullState(
    private val density: Density,
    private val settle: () -> AnimationSpec<Float>,
    private val onStart: () -> Unit,
    private val onRelease: (TimeNotch) -> Unit
) {
    /** How far the page sits below its rest, in pixels. */
    var offset by mutableFloatStateOf(0f)
        private set

    /**
     * The notch under the finger. Only a drag moves it: while the page springs back after a
     * release it keeps naming the one let go at, rather than counting back down through the rest.
     */
    var notch by mutableStateOf(TimeNotch.NONE)
        private set

    private fun moveTo(px: Float) {
        offset = px
        notch = notchAt(px / density.density)
    }

    val connection = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            if (source != NestedScrollSource.UserInput || offset <= 0f || available.y >= 0f) return Offset.Zero
            val used = maxOf(available.y, -offset)
            moveTo(offset + used)
            return Offset(0f, used)
        }

        override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
            if (source != NestedScrollSource.UserInput || available.y <= 0f) return Offset.Zero
            if (offset == 0f) onStart()
            moveTo((offset + available.y * RESISTANCE).coerceAtMost(MAX_PULL_DP * density.density))
            return Offset(0f, available.y)
        }

        override suspend fun onPreFling(available: Velocity): Velocity {
            if (offset <= 0f) return Velocity.Zero
            onRelease(notch)
            animate(offset, 0f, animationSpec = settle()) { value, _ -> offset = value }
            return available
        }
    }
}

@Composable
internal fun rememberTimePullState(
    settle: AnimationSpec<Float>,
    onStart: () -> Unit,
    onRelease: (TimeNotch) -> Unit
): TimePullState {
    val density = LocalDensity.current
    val spec by rememberUpdatedState(settle)
    val start by rememberUpdatedState(onStart)
    val release by rememberUpdatedState(onRelease)
    return remember(density) { TimePullState(density, { spec }, { start() }, { release(it) }) }
}

/**
 * Where the notches sit, in how far the page has moved: refresh close to where the old
 * pull-to-refresh did, yesterday well past it, and each step after that a little further. With
 * [RESISTANCE], the finger travels about 95 dp to refresh, 250 dp for yesterday and 490 dp for a
 * year ago.
 */
internal const val FIRST_NOTCH_DP = 56f
internal const val PAST_DP = 150f
internal const val NOTCH_DP = 48f

/** How much of the finger's travel moves the page, and how far it can go: past the last notch. */
private const val RESISTANCE = 0.6f
private const val MAX_PULL_DP = 330f
