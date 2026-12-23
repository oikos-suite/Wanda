package com.wander.android.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color

/**
 * Fills this with [color], easing into a new one as it draws: the app takes a new cover's colours at
 * once, and what the eye follows is the ground they stand on.
 */
@Composable
internal fun Modifier.easingBackground(color: Color): Modifier {
    val eased = animateColorAsState(
        targetValue = color,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "easingBackground"
    )
    return drawBehind { drawRect(eased.value) }
}
