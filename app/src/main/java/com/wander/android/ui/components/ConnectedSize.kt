package com.wander.android.ui.components

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** The three sizes of connected group a menu uses; see [ConnectedGroup]. */
internal enum class ConnectedSize(val height: Dp, val outerCorner: Dp, val stacked: Boolean) {
    /** The hero pair: tall, label beside the icon. */
    HERO(64.dp, 32.dp, stacked = false),

    /** Quick actions: icon over a short caption. */
    SEGMENT(72.dp, 24.dp, stacked = true),

    /** The foot, where removing sits: lower, label beside the icon. */
    FOOT(52.dp, 26.dp, stacked = false),

    /** A page's own row under its title, a step lower than the hero pair: label beside the icon. */
    ROW(56.dp, 28.dp, stacked = false),

    /** A card's own small row, such as the track a message carries: label beside the icon. */
    COMPACT(40.dp, 20.dp, stacked = false)
}
