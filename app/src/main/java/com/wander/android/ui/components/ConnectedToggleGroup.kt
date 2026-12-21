package com.wander.android.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wander.android.ui.theme.segmentLabel

/**
 * A single-choice switch drawn as connected toggle buttons: tight inner corners while unchecked,
 * morphing to a full pill and gaining a check when chosen.
 *
 * Every switch on the social and statistics screens is one of these, so choosing between two lists
 * looks and moves the same everywhere.
 *
 * With [equalWidth] the buttons split the row, and their labels share one size that fits the
 * longest of them ([labelFit]). Without it each takes the width of its own content, for a row that
 * may be wider than the screen and is scrolled by its caller — the source filter, whose length
 * depends on how many backends are connected.
 */
@Composable
internal fun <T> ConnectedToggleButtons(
    options: List<T>,
    isChecked: (T) -> Boolean,
    role: Role,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    uncheckedContainer: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    equalWidth: Boolean = true,
    enabled: Boolean = true,
    /**
     * Drawn before the label in place of the check, told whether the option is chosen — for a row
     * whose options carry their own mark, like the sources' badges. It brings its own gap to the
     * label, so a mark that is hidden leaves none behind.
     */
    leadingIcon: (@Composable (option: T, checked: Boolean) -> Unit)? = null
) {
    val labels = options.map { label(it) }
    val style = MaterialTheme.typography.segmentLabel
    val row: @Composable (LabelFit) -> Unit = { fit ->
        Row(
            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
            modifier = if (equalWidth) Modifier.fillMaxWidth() else modifier
        ) {
            options.forEachIndexed { index, option ->
                val checked = isChecked(option)
                ConnectedToggle(
                    checked = checked,
                    onClick = { onSelect(option) },
                    place = index to options.lastIndex,
                    container = uncheckedContainer,
                    enabled = enabled,
                    padding = if (equalWidth) SharedPadding else ScrolledPadding,
                    modifier = (if (equalWidth) Modifier.weight(1f) else Modifier).semantics { this.role = role }
                ) {
                    when {
                        leadingIcon != null -> leadingIcon(option, checked)
                        fit.showsCheck -> ToggleCheck(checked, Modifier.padding(end = CheckGap))
                    }
                    Text(
                        text = labels[index],
                        style = style,
                        fontSize = fit.size,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
    if (equalWidth) {
        BoxWithConstraints(modifier.fillMaxWidth()) { row(labelFit(labels, style, maxWidth)) }
    } else {
        row(LabelFit(style.fontSize, showsCheck = true))
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ConnectedToggle(
    checked: Boolean,
    onClick: () -> Unit,
    place: Pair<Int, Int>,
    container: Color,
    enabled: Boolean,
    padding: Dp,
    modifier: Modifier,
    content: @Composable RowScope.() -> Unit
) {
    val (index, last) = place
    ToggleButton(
        checked = checked,
        onCheckedChange = { onClick() },
        enabled = enabled,
        shapes = when (index) {
            0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
            last -> ButtonGroupDefaults.connectedTrailingButtonShapes()
            else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
        },
        colors = ToggleButtonDefaults.toggleButtonColors(
            containerColor = container,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            checkedContainerColor = MaterialTheme.colorScheme.primary,
            checkedContentColor = MaterialTheme.colorScheme.onPrimary
        ),
        contentPadding = PaddingValues(horizontal = padding),
        modifier = modifier.heightIn(min = 48.dp),
        content = content
    )
}

/** The size every label of a row is written in, and whether there is room for the chosen one's check. */
private class LabelFit(val size: TextUnit, val showsCheck: Boolean)

/**
 * What fits [labels] into equal shares of [width]: full size with room for the check where there is
 * some, full size without it where there is not (the fill and the pill shape already say which one
 * is chosen), and the same smaller size for all of them where even that is too wide. One size for
 * the row, because a chosen label drawn smaller than its neighbours looks like a mistake.
 */
@Composable
private fun labelFit(labels: List<String>, style: TextStyle, width: Dp): LabelFit {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    return remember(labels, style, width, density) {
        with(density) {
            val gaps = ButtonGroupDefaults.ConnectedSpaceBetween * (labels.size - 1)
            val share = ((width - gaps) / labels.size - SharedPadding * 2).toPx()
            val widths = labels.map { measurer.measure(it, style, maxLines = 1, softWrap = false).size.width }
            val widest = widths.max().toFloat()
            val check = (CheckSize + CheckGap).toPx()
            when {
                widest + check <= share -> LabelFit(style.fontSize, showsCheck = true)
                widest <= share -> LabelFit(style.fontSize, showsCheck = false)
                else -> LabelFit(style.fontSize * (share / widest).coerceAtLeast(SMALLEST_LABEL), showsCheck = false)
            }
        }
    }
}

/** One option chosen at a time. */
@Composable
internal fun <T> ConnectedToggleGroup(
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    uncheckedContainer: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    equalWidth: Boolean = true,
    enabled: Boolean = true,
    leadingIcon: (@Composable (option: T, checked: Boolean) -> Unit)? = null
) = ConnectedToggleButtons(
    options, { it == selected }, Role.RadioButton, label, onSelect, modifier,
    uncheckedContainer, equalWidth, enabled, leadingIcon
)

/** The check a chosen toggle grows, animating in and out with the choice. */
@Composable
internal fun ToggleCheck(checked: Boolean, modifier: Modifier = Modifier) {
    AnimatedVisibility(visible = checked) {
        Icon(
            imageVector = Icons.Rounded.Check,
            contentDescription = null,
            modifier = modifier.size(CheckSize)
        )
    }
}

private val CheckSize = 18.dp
private val CheckGap = 6.dp

/** Inside a button that shares the row, where every dp goes to the label, and inside one that does not. */
private val SharedPadding = 8.dp
private val ScrolledPadding = 16.dp

/** Two thirds of the label's size: 10 sp, the smallest text the app sets. */
private const val SMALLEST_LABEL = 0.67f
