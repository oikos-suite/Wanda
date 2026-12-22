package com.wander.android.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density

/**
 * Text in a piece whose height cannot follow it: the dock, the mini player, a card in a carousel.
 * The phone's text size is respected up to [most] and no further, because past it the second line
 * is sliced through rather than larger. Everything that can grow grows instead (`heightIn`).
 */
@Composable
internal fun FixedHeightText(most: Float = FIXED_HEIGHT_SCALE, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    if (density.fontScale <= most) {
        content()
    } else {
        CompositionLocalProvider(LocalDensity provides Density(density.density, most), content = content)
    }
}

/** Whether the phone's text is so large that two things side by side should go one above the other. */
@Composable
@ReadOnlyComposable
internal fun largeText(): Boolean = LocalDensity.current.fontScale >= LARGE_TEXT_SCALE

private const val FIXED_HEIGHT_SCALE = 1.3f
private const val LARGE_TEXT_SCALE = 1.5f
