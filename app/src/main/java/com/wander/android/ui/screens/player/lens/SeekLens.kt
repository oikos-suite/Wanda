package com.wander.android.ui.screens.player.lens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * The seek bar opened into a lens under a finger. While it is held the player clears out of its way
 * and the track spreads out around the finger; let go, and the song plays from there.
 */
@Stable
internal class SeekLens(
    private val scope: CoroutineScope,
    private val openSpec: AnimationSpec<Float>,
    private val moveSpec: AnimationSpec<Float>
) {
    // Closing ends as the panel is back in place: a bounce there would lift it off the screen's foot.
    private val opened = Animatable(0f).apply { updateBounds(lowerBound = 0f) }
    private val seen = Animatable(0f)
    private val fine = Animatable(1f)

    var isHeld by mutableStateOf(false)
        private set

    /** Where the finger has the playhead, 0 to 1 along the track. */
    var at by mutableFloatStateOf(0f)
        private set

    /** 0 the seek bar, 1 the lens, a little past it as it springs open. Read it while drawing. */
    val open: Float get() = opened.value

    /** Where the lens is looking: on its way to [at]. */
    val focus: Float get() = seen.value

    /** How finely the finger moves the playhead, easing between steps. */
    val fineness: Float get() = fine.value

    val isShown: Boolean by derivedStateOf { isHeld || opened.value > 0f }

    /** Opens from [playing], where the song is, to [at], where the finger came down. */
    fun grab(playing: Float, at: Float) {
        isHeld = true
        this.at = at.coerceIn(0f, 1f)
        scope.launch { opened.animateTo(1f, openSpec) }
        scope.launch {
            seen.snapTo(playing)
            seen.animateTo(this@SeekLens.at, moveSpec)
        }
    }

    /** [by] is how far the finger went, in bars. */
    fun move(by: Float, fineness: Float) {
        at = (at + by / fineness).coerceIn(0f, 1f)
        scope.launch { seen.animateTo(at, moveSpec) }
        if (fine.targetValue != fineness) scope.launch { fine.animateTo(fineness, moveSpec) }
    }

    fun letGo() {
        isHeld = false
        scope.launch { opened.animateTo(0f, openSpec) }
        scope.launch { fine.animateTo(1f, moveSpec) }
    }
}

@Composable
internal fun rememberSeekLens(): SeekLens {
    val scope = rememberCoroutineScope()
    val motion = MaterialTheme.motionScheme
    return remember(scope, motion) { SeekLens(scope, motion.slowSpatialSpec(), motion.fastEffectsSpec()) }
}

/** What stands around the seek bar fades and drops out of its way as it opens into the lens. */
internal fun Modifier.clearsFor(lens: SeekLens, drop: Dp): Modifier = graphicsLayer {
    alpha = (1f - lens.open * CLEARED_BY).coerceAtLeast(0f)
    translationY = lens.open * drop.toPx()
}

private const val CLEARED_BY = 2.5f
