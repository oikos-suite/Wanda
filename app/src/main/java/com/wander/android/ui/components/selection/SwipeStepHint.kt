package com.wander.android.ui.components.selection

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.wander.android.ui.components.SwipeSide
import com.wander.android.ui.components.rememberPressMorphShape

/**
 * What the pull uncovers: the ground takes the colour of the step reached, and a shaped mark grows
 * into place at the uncovered edge, then changes silhouette when the pull goes on to the second
 * step — so each step reads as a different thing before the finger lets go. Once a step is
 * reached its name floats above the row, where the finger does not cover it.
 *
 * [steps] are the side's looks, nearest first; [step] is 0 short of the first.
 */
@Composable
internal fun BoxScope.SwipeStepHint(side: SwipeSide?, step: Int, progress: Float, steps: List<SwipeStepLook>) {
    if (side == null || steps.isEmpty()) return
    val look = steps[(step - 1).coerceIn(0, steps.lastIndex)]
    val second = steps.getOrNull(1) ?: steps[0]
    val spec = MaterialTheme.motionScheme.fastEffectsSpec<Color>()
    val ground by animateColorAsState(look.container, spec, label = "swipeGround")
    val mark by animateColorAsState(look.content, spec, label = "swipeMark")
    val shape = rememberPressMorphShape(resting = steps[0].shape, pressed = second.shape, isPressed = step >= 2)
    val atStart = side == SwipeSide.START
    Box(
        contentAlignment = if (atStart) Alignment.CenterStart else Alignment.CenterEnd,
        modifier = Modifier
            .fillMaxSize()
            .background(ground.copy(alpha = progress), MaterialTheme.shapes.medium)
            .padding(horizontal = 20.dp)
    ) {
        Surface(
            shape = shape,
            color = mark,
            contentColor = ground,
            modifier = Modifier
                .size(MarkSize)
                .graphicsLayer {
                    val scale = if (step == 0) MARK_START + (1f - MARK_START) * progress else 1f
                    scaleX = scale
                    scaleY = scale
                    alpha = progress
                }
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(look.icon, contentDescription = null, modifier = Modifier.size(22.dp))
            }
        }
    }
    if (step > 0) {
        Text(
            text = look.label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.inverseOnSurface,
            maxLines = 1,
            modifier = Modifier
                .align(if (atStart) Alignment.TopStart else Alignment.TopEnd)
                .padding(horizontal = 16.dp)
                // Above the row rather than in it: under a short pull the uncovered strip is no
                // wider than the mark, and the finger covers the rest.
                .graphicsLayer { translationY = -size.height - LabelGap.toPx() }
                .background(MaterialTheme.colorScheme.inverseSurface, CircleShape)
                .padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

private val MarkSize = 44.dp
private val LabelGap = 2.dp

/** How small the mark starts as the pull begins. */
private const val MARK_START = 0.45f
