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
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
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
 * The bar's tabs with the search field after them. One pill lies under the tab whose [route] is
 * showing, which also says its name, and slides to the next one. While the field is typed in
 * ([isSearching]) the tabs make way and it takes the whole row.
 */
@Composable
internal fun BarTabs(
    tabs: List<BarTab>,
    route: String?,
    isSearching: Boolean,
    calls: BarTabCalls,
    modifier: Modifier = Modifier,
    search: @Composable () -> Unit
) {
    val motion = MaterialTheme.motionScheme
    val slide = motion.defaultSpatialSpec<Float>().within(HALF_A_PIXEL)
    val away = animateFloatAsState(if (isSearching) 1f else 0f, slide, label = "barTabsAway")
    val amounts = tabs.map { tab ->
        key(tab) { animateFloatAsState(if (tab.route == route) 1f else 0f, slide, label = "barTab") }
    }
    val pill = MaterialTheme.colorScheme.primary
    FixedHeightText {
        Layout(
            contents = listOf(
                { Box(Modifier.background(pill, CircleShape)) },
                { TabButtons(tabs, route, amounts, calls) },
                search
            ),
            modifier = modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
        ) { (pills, buttons, fields), constraints ->
            val gap = TabGap.roundToPx()
            val inset = RowInset.roundToPx()
            val edge = TabSize.roundToPx()
            val here = (1f - away.value).coerceIn(0f, 1f)
            // Gone well before they have been pushed onto one another.
            val shown = ((here - TABS_GONE) / (1f - TABS_GONE)).coerceIn(0f, 1f)
            val room = constraints.maxWidth - inset * 2
            // A long name in large text gives way before the field is too narrow to press.
            val widest = (room - (edge + gap) * buttons.size).coerceAtLeast(edge)
            val placed = buttons.map { it.measure(Constraints(maxWidth = widest, minHeight = edge, maxHeight = edge)) }
            var x = inset.toFloat()
            val starts = placed.map { button -> x.also { x += (button.width + gap) * here } }
            val field = fields.single().measure(
                Constraints.fixed((constraints.maxWidth - inset - x.roundToInt()).coerceAtLeast(0), edge)
            )

            val weights = amounts.map { it.value.coerceAtLeast(0f) }
            val whole = weights.sum()
            fun between(values: List<Float>) = values.zip(weights) { value, weight -> value * weight }.sum() / whole
            val under = pills.single().takeIf { whole > 0f }
                ?.measure(Constraints.fixed(between(placed.map { it.width * here }).roundToInt(), edge))
            layout(constraints.maxWidth, constraints.maxHeight) {
                val y = (constraints.maxHeight - edge) / 2
                if (shown > 0f) {
                    under?.placeRelativeWithLayer(between(starts).roundToInt(), y) {
                        alpha = whole.coerceAtMost(1f) * shown
                    }
                    placed.forEachIndexed { i, button ->
                        button.placeRelativeWithLayer(starts[i].roundToInt(), y) { alpha = shown }
                    }
                }
                field.placeRelative(x.roundToInt(), y)
            }
        }
    }
}

@Composable
private fun TabButtons(tabs: List<BarTab>, route: String?, amounts: List<State<Float>>, calls: BarTabCalls) {
    tabs.forEachIndexed { i, tab ->
        key(tab) {
            BarTabButton(
                tab = tab,
                isSelected = tab.route == route,
                amount = { amounts[i].value },
                onClick = { calls.onOpen(tab) },
                shortcuts = calls.shortcutsOf(tab),
                onShortcut = calls.onOpenShortcut
            )
        }
    }
}

/** Both sides of a tab, and the field's height. */
internal val TabSize = 48.dp
private val TabGap = 4.dp
private val RowInset = 8.dp

/** How much of the tabs' width is left when a search has made them go. */
private const val TABS_GONE = 0.4f

/** Of the way from one tab to the next. */
private const val HALF_A_PIXEL = 0.003f
