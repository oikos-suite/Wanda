package com.wander.android.ui.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * [actions] joined into one M3 Expressive connected group: a hair apart, round on the group's two
 * outer ends and nearly square where neighbours meet. Pressing one widens it on a spring while its
 * neighbours give way, and its inner corners round off, so the group answers the finger as one.
 * [weights] gives each its share of the width before any press. [trailing] ends the group with a
 * segment of the caller's own, one that holds more than a click, such as a menu anchored to it.
 */
@Composable
internal fun ConnectedGroup(
    actions: List<MenuAction>,
    size: ConnectedSize,
    modifier: Modifier = Modifier,
    weights: List<Float> = actions.map { 1f },
    text: (MenuAction) -> String = { it.label },
    trailing: (@Composable RowScope.() -> Unit)? = null
) {
    Row(horizontalArrangement = Arrangement.spacedBy(ConnectedGap), modifier = modifier.height(size.height)) {
        actions.forEachIndexed { index, action ->
            val ends = Ends(first = index == 0, last = index == actions.lastIndex && trailing == null)
            ConnectedButton(action, text(action), size, weights[index], ends)
        }
        trailing?.invoke(this)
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
    val (container, content) = connectedColors(action)
    // Pressed by a tap or by a finger sliding over it from the long press that opened the menu.
    val interaction = remember { MutableInteractionSource() }
    ConnectedSegment(
        onClick = action.onClick,
        interactionSource = interaction,
        container = container,
        content = content,
        outerCorner = size.outerCorner,
        first = ends.first,
        last = ends.last,
        baseWeight = baseWeight,
        // A caption shorter than the label, or none, still reads the whole label aloud.
        modifier = Modifier
            .menuDragTarget(action.onClick, interaction)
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
                val hero = size == ConnectedSize.HERO || size == ConnectedSize.ROW
                Icon(action.icon, contentDescription = null, modifier = Modifier.size(if (hero) 24.dp else 20.dp))
                // An empty text leaves the icon alone, for a page's narrow segments beside a wide one.
                if (text.isNotEmpty()) {
                    val style = if (hero) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelLarge
                    FittedLabel(text, style, Modifier.padding(start = 8.dp))
                }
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

private val MinLabelSize = 9.sp
