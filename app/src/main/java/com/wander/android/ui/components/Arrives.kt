package com.wander.android.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.wander.android.ui.theme.LocalReducedMotion
import kotlinx.coroutines.delay

/**
 * A row or card of a list gliding up into place as its page's content lands, the [index]th a beat
 * after the one before it, so the list arrives as one wave from the top.
 *
 * Only a landing makes the wave. A row scrolled into view is simply there: rows that popped in one
 * by one under a moving finger made reading a long list restless. Nor does anything glide while
 * the page itself is moving in, or coming back on a back: that is the motion then, and a cover
 * flying home to its card ([sharedArtwork]) would be chasing a card still on its way up.
 *
 * It all happens in the layer: nothing recomposes or lays out again on the way.
 */
@Composable
internal fun Modifier.arrives(index: Int): Modifier {
    if (LocalReducedMotion.current) return this
    val page = LocalDestinationScope.current?.transition
    val scrolls = LocalScrollNote.current
    val progress = remember {
        val pageMoving = page != null && page.currentState != page.targetState
        Animatable(if (pageMoving || scrolls?.isRecent == true) 1f else 0f)
    }
    val spring = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    LaunchedEffect(progress) {
        if (progress.value == 1f) return@LaunchedEffect
        delay(stagger(index.coerceIn(0, LAST_STAGGERED), STEP_MS))
        progress.animateTo(1f, spring)
    }
    return graphicsLayer {
        val value = progress.value
        alpha = (value / SHOWN_AT).coerceIn(0f, 1f)
        translationY = (1f - value) * Rise.toPx()
        val scale = FROM_SCALE + (1f - FROM_SCALE) * value
        scaleX = scale
        scaleY = scale
    }
}

private const val STEP_MS = 28L

/** Rows past this one arrive with it, so a long page is never waited on. */
private const val LAST_STAGGERED = 9
private const val FROM_SCALE = 0.97f

/** How far up its rise a row is fully there, so it is seen moving rather than fading in place. */
private const val SHOWN_AT = 0.5f
private val Rise = 22.dp
