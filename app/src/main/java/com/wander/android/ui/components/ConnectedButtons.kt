package com.wander.android.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.TextUnit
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
    val row: @Composable (Modifier, TextStyle) -> Unit = { fill, caption ->
        Row(horizontalArrangement = Arrangement.spacedBy(ConnectedGap), modifier = fill.height(size.height)) {
            actions.forEachIndexed { index, action ->
                val ends = Ends(first = index == 0, last = index == actions.lastIndex && trailing == null)
                ConnectedButton(action, text(action), size, weights[index], ends, caption)
            }
            trailing?.invoke(this)
        }
    }
    if (!size.stacked) {
        row(modifier, MaterialTheme.typography.labelMedium)
        return
    }
    // Captions under icons sit side by side in equal segments, so they share one size.
    FixedHeightText {
        BoxWithConstraints(modifier) {
            val style = MaterialTheme.typography.labelMedium
            val share = (maxWidth - ConnectedGap * (actions.size - 1)) / actions.size - CaptionPadding * 2
            val widest = widestLabel(actions.map(text), style)
            row(Modifier.fillMaxWidth(), with(LocalDensity.current) { sharedLabelStyle(style, widest, share) })
        }
    }
}

@Composable
private fun RowScope.ConnectedButton(
    action: MenuAction,
    text: String,
    size: ConnectedSize,
    baseWeight: Float,
    ends: Ends,
    caption: TextStyle
) {
    val (container, content) = connectedColors(action)
    ConnectedSegment(
        onClick = action.onClick,
        container = container,
        content = content,
        outerCorner = size.outerCorner,
        first = ends.first,
        last = ends.last,
        baseWeight = baseWeight,
        // A caption shorter than the label, or none, still reads the whole label aloud.
        modifier = if (text != action.label) Modifier.semantics { contentDescription = action.label } else Modifier
    ) {
        if (size.stacked) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = CaptionPadding)
            ) {
                Icon(action.icon, contentDescription = null, modifier = Modifier.size(24.dp))
                // Still fitted: a pressed neighbour takes some of this segment's width.
                FittedText(text, caption, smallestLabel(), Modifier.padding(top = 6.dp))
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
                    FittedText(text, style, smallestLabel(), Modifier.padding(start = 8.dp))
                }
            }
        }
    }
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

private val CaptionPadding = 6.dp

/** Whether a button starts or ends its group, and so has the group's round corners on that side. */
private class Ends(val first: Boolean, val last: Boolean)

/**
 * How far a segment's label steps down before it is cut: 9 dp on the glass whatever the phone's text
 * size, so a long word in a narrow segment shrinks back to what it is by default, not less.
 */
@Composable
@ReadOnlyComposable
internal fun smallestLabel(): TextUnit = 9.sp / LocalDensity.current.fontScale
