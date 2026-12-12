package com.wander.android.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp

/**
 * [actions] joined into one M3 Expressive connected group: a hair apart, round on the group's two
 * outer ends and nearly square where neighbours meet. Pressing one widens it on a spring while its
 * neighbours give way, and its inner corners round off, so the group answers the finger as one.
 * [weights] gives each its share of the width before any press.
 */
@Composable
internal fun ConnectedGroup(
    actions: List<MenuAction>,
    size: ConnectedSize,
    modifier: Modifier = Modifier,
    weights: List<Float> = actions.map { 1f },
    text: (MenuAction) -> String = { it.label }
) {
    Row(horizontalArrangement = Arrangement.spacedBy(ConnectedGap), modifier = modifier.height(size.height)) {
        actions.forEachIndexed { index, action ->
            val ends = Ends(first = index == 0, last = index == actions.lastIndex)
            ConnectedButton(action, text(action), size, weights[index], ends)
        }
    }
}

@Composable
private fun RowScope.ConnectedButton(
    action: MenuAction,
    text: String,
    size: ConnectedSize,
    baseWeight: Float,
    ends: Ends
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val spatial = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    val weight by animateFloatAsState(
        if (pressed) baseWeight * PRESSED_GROWTH else baseWeight,
        spatial,
        label = "segmentWeight"
    )
    val round by animateFloatAsState(if (pressed) 1f else 0f, spatial, label = "segmentRound")
    val start = lerp(if (ends.first) size.outerCorner else InnerCorner, size.outerCorner, round)
    val end = lerp(if (ends.last) size.outerCorner else InnerCorner, size.outerCorner, round)
    val (targetContainer, targetContent) = connectedColors(action)
    val effects = MaterialTheme.motionScheme.defaultEffectsSpec<Color>()
    val container by animateColorAsState(targetContainer, effects, label = "segmentContainer")
    val content by animateColorAsState(targetContent, effects, label = "segmentContent")

    Surface(
        onClick = action.onClick,
        interactionSource = interaction,
        shape = RoundedCornerShape(topStart = start, bottomStart = start, topEnd = end, bottomEnd = end),
        color = container,
        contentColor = content,
        modifier = Modifier
            .weight(weight)
            .fillMaxHeight()
            // Pressed from the moment a finger lands, not after a click's own short delay.
            .instantPress(interaction)
            // A caption shorter than the label still reads the whole label aloud.
            .then(if (text != action.label) Modifier.semantics { contentDescription = action.label } else Modifier)
    ) {
        if (size.stacked) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 6.dp)
            ) {
                Icon(action.icon, contentDescription = null, modifier = Modifier.size(24.dp))
                FittedLabel(text, MaterialTheme.typography.labelMedium, Modifier.padding(top = 6.dp))
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 12.dp)
            ) {
                val hero = size == ConnectedSize.HERO
                Icon(action.icon, contentDescription = null, modifier = Modifier.size(if (hero) 24.dp else 20.dp))
                val style = if (hero) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelLarge
                FittedLabel(text, style, Modifier.padding(start = 8.dp))
            }
        }
    }
}

/**
 * One line, always: a label that does not fit steps its size down instead of wrapping onto a
 * second line the button has no room for, or losing its end.
 */
@Composable
private fun FittedLabel(text: String, style: TextStyle, modifier: Modifier) {
    BasicText(
        text = text,
        style = style.copy(color = LocalContentColor.current),
        maxLines = 1,
        softWrap = false,
        autoSize = TextAutoSize.StepBased(minFontSize = MinLabelSize, maxFontSize = style.fontSize),
        modifier = modifier
    )
}

/**
 * Few colours, each with one meaning: primary for the one action the menu is for, a neutral
 * surface for every other, primaryContainer for a toggle that is on, and the error colour for
 * removing things.
 */
@Composable
private fun connectedColors(action: MenuAction): Pair<Color, Color> {
    val scheme = MaterialTheme.colorScheme
    if (action.selected == true) return scheme.primaryContainer to scheme.onPrimaryContainer
    return when (action.emphasis) {
        ActionEmphasis.PRIMARY -> scheme.primary to scheme.onPrimary
        ActionEmphasis.SECONDARY -> scheme.surfaceContainerHighest to scheme.onSurface
        ActionEmphasis.ICON, ActionEmphasis.TONAL -> scheme.surfaceContainerHigh to scheme.onSurface
        ActionEmphasis.DANGER -> scheme.errorContainer to scheme.onErrorContainer
    }
}

/** Whether a button starts or ends its group, and so has the group's round corners on that side. */
private class Ends(val first: Boolean, val last: Boolean)

/** The gap between neighbours of a connected group. */
private val ConnectedGap = 2.dp

/** The corner where two neighbours meet. */
private val InnerCorner = 8.dp

private val MinLabelSize = 9.sp

/** How much a pressed button takes from its neighbours. */
private const val PRESSED_GROWTH = 1.4f
