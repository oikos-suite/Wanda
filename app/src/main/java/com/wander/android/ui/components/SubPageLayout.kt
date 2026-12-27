package com.wander.android.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState

/**
 * A pushed page: its [header] (a [SubPageHeader], or whatever stands in for it) and the [content]
 * below. [insets] is the shell's padding: its top clears the status bar, its sides a rail.
 *
 * With frosted glass on, the content runs on under the header, which lays its lifted bar over it as
 * glass, so the rows scrolling away stay visible, blurred, instead of being cut at the header's
 * foot. [content] then gets the header's height as `top`, to pad its list with (see
 * [nestedListInset]) so the first row starts clear of it. With glass off this is the page as it
 * always was, a column, and `top` is zero.
 */
@Composable
internal fun SubPageLayout(
    insets: PaddingValues,
    modifier: Modifier = Modifier,
    header: @Composable ColumnScope.() -> Unit,
    content: @Composable (top: Dp) -> Unit
) {
    val glass = rememberPageGlass()
    if (glass == null) {
        Column(modifier.padding(insets.headerInset())) {
            header()
            content(0.dp)
        }
        return
    }
    val direction = LocalLayoutDirection.current
    SubcomposeLayout(modifier) { constraints ->
        val start = insets.calculateStartPadding(direction).roundToPx()
        val end = insets.calculateEndPadding(direction).roundToPx()
        val statusBar = insets.calculateTopPadding().roundToPx()
        val width = (constraints.maxWidth - start - end).coerceAtLeast(0)
        val height = (constraints.maxHeight - statusBar).coerceAtLeast(0)
        val heads = subcompose(Slot.HEADER) {
            CompositionLocalProvider(LocalHeaderGlass provides glass) { Column(content = header) }
        }.map { it.measure(Constraints(maxWidth = width, maxHeight = height)) }
        val top = heads.maxOfOrNull { it.height } ?: 0
        val body = subcompose(Slot.CONTENT) {
            Box(Modifier.glassSource(glass)) { content(top.toDp()) }
        }.map { it.measure(Constraints(maxWidth = width, maxHeight = height)) }
        layout(constraints.maxWidth, constraints.maxHeight) {
            // Placed last, so drawn last: the header lies over the rows.
            body.forEach { it.place(start, statusBar) }
            heads.forEach { it.place(start, statusBar) }
        }
    }
}

private enum class Slot { HEADER, CONTENT }

/** The page glass a [SubPageHeader] lays its lifted bar in, set by [SubPageLayout]. */
internal val LocalHeaderGlass = staticCompositionLocalOf<HazeState?> { null }

/**
 * A lifted header's frosted bar, drawn [lift] strong: from the header's foot, where a hairline
 * keeps its edge, up under the status bar, as the solid bar does.
 */
@Composable
internal fun BoxScope.HeaderGlassBar(pageGlass: HazeState, lift: () -> Float) {
    val edge = glassEdgeColor()
    val statusBars = WindowInsets.statusBars
    Box(
        Modifier
            .matchParentSize()
            .layout { measurable, constraints ->
                val reach = statusBars.getTop(this)
                val bar = measurable.measure(Constraints.fixed(constraints.maxWidth, constraints.maxHeight + reach))
                layout(constraints.maxWidth, constraints.maxHeight) { bar.place(0, -reach) }
            }
            .glass(pageGlass, MaterialTheme.colorScheme.surfaceContainer, alpha = lift)
            .drawBehind {
                val line = 1.dp.toPx()
                drawRect(
                    color = edge.copy(alpha = edge.alpha * lift()),
                    topLeft = Offset(0f, size.height - line),
                    size = Size(size.width, line)
                )
            }
    )
}
