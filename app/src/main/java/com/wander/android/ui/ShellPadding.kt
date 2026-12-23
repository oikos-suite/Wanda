package com.wander.android.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Stable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/**
 * The room a screen leaves around its content: the [window]'s own insets, the rail at its start
 * edge ([railWidth]) and, at its foot, what the dock and the docked player cover.
 *
 * [foot] moves on a spring as the dock and the player come and go, so it is a lambda, read by
 * whatever is being laid out. Handed over as plain values, every step of that spring was a new
 * padding, and composed every page on screen again on every frame of a page change.
 */
@Stable
internal class ShellPadding(
    private val window: PaddingValues,
    private val railWidth: Dp = 0.dp,
    private val foot: () -> Dp
) : PaddingValues {
    override fun calculateLeftPadding(layoutDirection: LayoutDirection): Dp {
        val left = window.calculateLeftPadding(layoutDirection)
        return if (layoutDirection == LayoutDirection.Ltr) maxOf(left, railWidth) else left
    }

    override fun calculateRightPadding(layoutDirection: LayoutDirection): Dp {
        val right = window.calculateRightPadding(layoutDirection)
        return if (layoutDirection == LayoutDirection.Rtl) maxOf(right, railWidth) else right
    }

    override fun calculateTopPadding(): Dp = window.calculateTopPadding()

    override fun calculateBottomPadding(): Dp = window.calculateBottomPadding() + foot()
}
