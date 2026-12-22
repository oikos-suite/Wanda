package com.wander.android.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** How wide the longest of [labels] is in [style], on one line. */
@Composable
internal fun widestLabel(labels: List<String>, style: TextStyle): Dp {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    return remember(labels, style, density) {
        val widest = labels.maxOf { measurer.measure(it, style, maxLines = 1, softWrap = false).size.width }
        with(density) { widest.toDp() }
    }
}

/**
 * [style] at the size that brings a label [widest] wide in it down to [share], for a row whose labels
 * are all written the same: one drawn smaller than its neighbours looks like a mistake. Never below
 * [SmallestLabel], the size the longest label already has on a small phone with ordinary text.
 */
internal fun Density.sharedLabelStyle(style: TextStyle, widest: Dp, share: Dp): TextStyle {
    if (widest <= share) return style
    // Worked out on the glass, since Android does not enlarge every size by the same factor, and a
    // hair under what divides evenly: the font draws its small sizes a little wider.
    val full = style.fontSize.toDp()
    val fitted = (full * (share / widest) * SMALL_SIZES_RUN_WIDE).coerceAtLeast(SmallestLabel)
    return style.copy(fontSize = fitted.toSp(), letterSpacing = style.letterSpacing * (fitted / full))
}

private val SmallestLabel = 9.dp
private const val SMALL_SIZES_RUN_WIDE = 0.95f
