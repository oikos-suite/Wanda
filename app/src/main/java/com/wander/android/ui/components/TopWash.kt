package com.wander.android.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/**
 * A soft glow of [color] spreading down from the top of a page, behind everything else on it.
 *
 * It gives a page the colour of what it is about (an album's cover, the song playing) without
 * putting that colour under any text: it is gone by the time the first rows start. It belongs to
 * the top of the page, not of the screen: [scrolled] says how far the page has moved up, and the
 * glow goes up with it. A new colour blends in on the theme's slow effects spring.
 */
@Composable
internal fun Modifier.topWash(color: Color, scrolled: () -> Float): Modifier {
    val background = MaterialTheme.colorScheme.background
    val strength = if (background.luminance() < HALF) DARK_STRENGTH else LIGHT_STRENGTH
    val wash by animateColorAsState(
        targetValue = color.copy(alpha = strength),
        animationSpec = MaterialTheme.motionScheme.slowEffectsSpec(),
        label = "topWash"
    )
    return drawBehind {
        val radius = size.width * REACH
        val shift = scrolled()
        if (shift >= radius) return@drawBehind
        drawRect(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0f to wash,
                    MID_STOP to wash.copy(alpha = wash.alpha * MID_FADE),
                    1f to Color.Transparent
                ),
                center = Offset(size.width / 2f, -radius * LIFT - shift),
                radius = radius
            )
        )
    }
}

/**
 * How far [state]'s page has moved up from its very top, in pixels, for [topWash].
 *
 * Read from the first item while it is on screen; after that, from where the next few items were
 * last seen to start, so the glow keeps moving smoothly as the first item leaves rather than
 * vanishing with it. Past those, the glow is long gone: infinity.
 */
@Composable
internal fun rememberScrollFromTop(state: LazyListState): () -> Float {
    // Where each of the first items starts on the page, as last seen.
    val tops = remember(state) { HashMap<Int, Int>() }
    return remember(state) {
        {
            val visible = state.layoutInfo.visibleItemsInfo
            val scroll = visible.firstOrNull { it.index == 0 }?.let { -it.offset }
                ?: visible.firstNotNullOfOrNull { item -> tops[item.index]?.let { it - item.offset } }
            if (scroll != null) visible.forEach { if (it.index < TRACKED_ITEMS) tops[it.index] = scroll + it.offset }
            scroll?.toFloat() ?: Float.POSITIVE_INFINITY
        }
    }
}

/** Enough leading items to cover the glow's reach on any page that has one. */
private const val TRACKED_ITEMS = 8

/** How far the glow reaches, as a share of the screen's width. */
private const val REACH = 1.15f

/** How far above the top edge its centre sits, as a share of its reach. */
private const val LIFT = 0.08f
private const val MID_STOP = 0.45f
private const val MID_FADE = 0.55f
private const val HALF = 0.5f
private const val DARK_STRENGTH = 0.42f
private const val LIGHT_STRENGTH = 0.28f
