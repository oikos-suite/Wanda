package com.wander.android.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.IntOffset

/**
 * A figure whose digits roll to their new values, each in its own column, instead of the whole
 * number being swapped in one frame. Digits are tabular, so a column keeps its width while it
 * turns and the figure never shuffles sideways; only the digits that changed move, upwards for a
 * digit that grew and downwards for one that shrank, the way a counter wheel does.
 *
 * Columns are matched from the right, so "987" becoming "1 024" turns its units, tens and hundreds
 * and adds a thousands column on the left. The figure is read out whole, never digit by digit.
 */
@Composable
internal fun RollingNumber(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier
) {
    val tabular = style.copy(fontFeatureSettings = "tnum")
    val spatial = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()
    val effects = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    Row(modifier = modifier.clearAndSetSemantics { contentDescription = text }) {
        text.forEachIndexed { index, char ->
            key(text.length - index) {
                AnimatedContent(
                    targetState = char,
                    transitionSpec = { roll(initialState, targetState, spatial, effects) },
                    label = "rollingDigit"
                ) { shown ->
                    Text(text = shown.toString(), style = tabular, color = color)
                }
            }
        }
    }
}

private fun roll(
    from: Char,
    to: Char,
    spatial: FiniteAnimationSpec<IntOffset>,
    effects: FiniteAnimationSpec<Float>
): ContentTransform {
    // Up for a digit that grew, down for one that shrank; anything that is not a digit just fades.
    val direction = if (from.isDigit() && to.isDigit()) (if (to > from) 1 else -1) else 0
    val enter = slideInVertically(spatial) { height -> direction * height } + fadeIn(effects)
    val exit = slideOutVertically(spatial) { height -> -direction * height } + fadeOut(effects)
    return (enter togetherWith exit).using(SizeTransform(clip = true))
}
