package com.wander.android.ui.bar

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.wander.android.ui.components.FixedHeightText
import com.wander.android.ui.navigation.DockShortcut
import com.wander.android.ui.theme.within
import kotlin.math.roundToInt

/** What a tap or a hold on the bar's tabs does. */
internal class BarTabCalls(
    val onOpen: (BarTab) -> Unit,
    val shortcutsOf: (BarTab) -> List<DockShortcut>,
    val onOpenShortcut: (DockShortcut) -> Unit
)

/**
 * The bar's tabs with search as the last of them, sharing the row between them. One pill lies under
 * the tab [shownRoute] belongs to, which also says its name, and slides to the next one. While
 * [isSearching] the tabs make way and the field opens over the whole row, as it always is without
 * any [tabs]. [search] is told how far it is open, to read while laying out and drawing.
 */
@Composable
internal fun BarTabs(
    tabs: List<BarTab>,
    shownRoute: String?,
    isSearching: Boolean,
    calls: BarTabCalls,
    modifier: Modifier = Modifier,
    search: @Composable (open: () -> Float) -> Unit
) {
    val slide = MaterialTheme.motionScheme.defaultSpatialSpec<Float>().within(HALF_A_PIXEL)
    val away = animateFloatAsState(if (isSearching || tabs.isEmpty()) 1f else 0f, slide, label = "barTabsAway")
    val amounts = tabs.map { tab ->
        key(tab) { animateFloatAsState(if (tab.route == shownRoute) 1f else 0f, slide, label = "barTab") }
    }
    // A breath of the cover's colour, whatever that is: the ink on it is the bar's own.
    val pill = MaterialTheme.colorScheme.primary.copy(alpha = PILL_ALPHA)
    val open = remember { { away.value.coerceIn(0f, 1f) } }
    FixedHeightText {
        Layout(
            contents = listOf(
                { Box(Modifier.background(pill, CircleShape)) },
                { TabButtons(tabs, shownRoute, amounts, calls) },
                { search(open) }
            ),
            modifier = modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
        ) { (pills, buttons, fields), constraints ->
            val edge = TabSize.roundToPx()
            val cells = cellsOf(buttons.map { it.maxIntrinsicWidth(edge) }, constraints.maxWidth)
            val placed = buttons.mapIndexed { i, button ->
                // A name that fits is given the row to be laid out in, whatever its tab's width is on
                // the way there: a width of its own would have it laid out again every frame.
                val most = if (cells.isTight) cells.widths[i] else constraints.maxWidth
                button.measure(Constraints(cells.widths[i], most, edge, edge))
            }
            val inset = RowInset.roundToPx()
            val fieldStart = lerp(cells.starts.last(), inset, open())
            val field = fields.single().measure(Constraints.fixed(constraints.maxWidth - inset - fieldStart, edge))

            val weights = amounts.map { it.value.coerceAtLeast(0f) }
            val whole = weights.sum()
            fun between(values: List<Int>) =
                (weights.indices.sumOf { (values[it] * weights[it]).toDouble() } / whole).roundToInt()
            val under = pills.single().takeIf { whole > 0f }
                ?.measure(Constraints.fixed(between(cells.widths), edge))
            // Gone by when the field has come half way over them.
            val shown = (1f - open() * 2f).coerceIn(0f, 1f)
            layout(constraints.maxWidth, constraints.maxHeight) {
                val y = (constraints.maxHeight - edge) / 2
                if (shown > 0f) {
                    under?.placeRelativeWithLayer(between(cells.starts), y) { alpha = whole.coerceAtMost(1f) * shown }
                    placed.forEachIndexed { i, button ->
                        button.placeRelativeWithLayer(cells.starts[i], y) { alpha = shown }
                    }
                }
                field.placeRelative(fieldStart, y)
            }
        }
    }
}

/** Where each of the row's cells starts and how wide it is; the last is for search, closed. */
private class Cells(
    val starts: List<Int>,
    val widths: List<Int>,
    /** Some name is longer than there is room for. */
    val isTight: Boolean
)

/** Gives every tab the width it [needed], search a tab's, and each the same share of what is left. */
private fun Density.cellsOf(needed: List<Int>, width: Int): Cells {
    val edge = TabSize.roundToPx()
    val gap = TabGap.roundToPx()
    val room = width - RowInset.roundToPx() * 2 - gap * needed.size
    // A long name in large text gives way before the tabs beside it are too narrow to press.
    val widest = (room - edge * needed.size).coerceAtLeast(edge)
    val kept = (needed + edge).map { it.coerceIn(edge, widest) }
    val share = ((room - kept.sum()) / kept.size).coerceAtLeast(0)
    val widths = kept.map { it + share }
    val starts = widths.runningFold(RowInset.roundToPx()) { start, cell -> start + cell + gap }
    return Cells(starts.dropLast(1), widths, isTight = needed.any { it > widest })
}

@Composable
private fun TabButtons(tabs: List<BarTab>, shownRoute: String?, amounts: List<State<Float>>, calls: BarTabCalls) {
    tabs.forEachIndexed { i, tab ->
        key(tab) {
            BarTabButton(
                tab = tab,
                isSelected = tab.route == shownRoute,
                amount = { amounts[i].value },
                onClick = { calls.onOpen(tab) },
                shortcuts = calls.shortcutsOf(tab),
                onShortcut = calls.onOpenShortcut
            )
        }
    }
}

/** A tab's height and the least it is wide, and the field's height. */
internal val TabSize = 48.dp
private val TabGap = 4.dp
private val RowInset = 4.dp

private const val PILL_ALPHA = 0.18f

/** Of the way from one tab to the next. */
private const val HALF_A_PIXEL = 0.003f
