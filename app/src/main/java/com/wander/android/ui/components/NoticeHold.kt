package com.wander.android.ui.components

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.animate
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** A notice under a finger: how far it has been pulled, and that it is held, so it waits. */
@Stable
internal class NoticeHold(private val scope: CoroutineScope, private val back: AnimationSpec<Float>) {
    private var springingBack: Job? = null

    /** Whether a finger is on it. A held notice does not time out from under the finger. */
    var held by mutableStateOf(false)
        private set

    /** How far it is from its place, up being less than 0. */
    var y by mutableFloatStateOf(0f)
        private set

    fun take() {
        springingBack?.cancel()
        held = true
    }

    /** Up follows the finger; down, where there is nowhere to go, gives a little and resists. */
    fun pull(delta: Float, giveLimit: Float) {
        y = (y + if (y + delta > 0f) delta * DOWN_GIVE else delta).coerceAtMost(giveLimit)
    }

    /** True when the notice was thrown up, or left far enough up, to go; otherwise it springs back. */
    fun letGo(velocity: Float, goesPast: Float, flickSpeed: Float): Boolean {
        held = false
        if (y < -goesPast || velocity < -flickSpeed) return true
        springingBack = scope.launch {
            animate(initialValue = y, targetValue = 0f, initialVelocity = velocity, animationSpec = back) { value, _ ->
                y = value
            }
        }
        return false
    }
}

/** A [NoticeHold] for the notice [key], fresh for each one. */
@Composable
internal fun rememberNoticeHold(key: Any?): NoticeHold {
    val scope = rememberCoroutineScope()
    val back = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    return remember(key) { NoticeHold(scope, back) }
}

/** Lets a finger drag the notice about, and calls [onDismiss] when it is thrown off the top. */
@Composable
internal fun Modifier.noticeHold(hold: NoticeHold, onDismiss: () -> Unit): Modifier {
    val density = LocalDensity.current
    val goesPast = with(density) { GoesPast.toPx() }
    val flickSpeed = with(density) { FlickSpeed.toPx() }
    val giveLimit = with(density) { GiveLimit.toPx() }
    return graphicsLayer { translationY = hold.y }.draggable(
        orientation = Orientation.Vertical,
        state = rememberDraggableState { delta -> hold.pull(delta, giveLimit) },
        onDragStarted = { hold.take() },
        onDragStopped = { velocity -> if (hold.letGo(velocity, goesPast, flickSpeed)) onDismiss() }
    )
}

/** How far up a notice has to be left for it to go, and how fast a flick has to be, a second. */
private val GoesPast = 40.dp
private val FlickSpeed = 400.dp

/** How far down a notice can be pulled, and the share of the finger's movement it gives. */
private val GiveLimit = 18.dp
private const val DOWN_GIVE = 0.3f
