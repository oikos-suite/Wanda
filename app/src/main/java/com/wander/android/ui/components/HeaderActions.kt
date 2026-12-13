package com.wander.android.ui.components

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * A top-level screen's own buttons beside its title — Home's devices and settings, the Library's
 * search and history — as a small connected group of icons, like the menus' buttons, rather than
 * loose icons floating at the edge. Each segment is a fixed width, so the group sizes to its count.
 */
@Composable
internal fun HeaderActions(actions: List<MenuAction>, modifier: Modifier = Modifier) {
    ConnectedGroup(
        actions = actions,
        size = ConnectedSize.FOOT,
        // Icons alone: each reads its label aloud.
        text = { "" },
        modifier = modifier.width(SegmentWidth * actions.size + ConnectedGap * (actions.size - 1))
    )
}

private val SegmentWidth = 56.dp
