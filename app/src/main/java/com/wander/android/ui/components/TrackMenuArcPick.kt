package com.wander.android.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.geometry.Offset

/**
 * Chooses the shape the held finger is let go on, if it is over one and the arc is still [active],
 * and gives back which one it was. A toggle stays up when tapped, so one chosen this way also calls
 * [onReleasedOnToggle] to close the arc.
 */
@Composable
internal fun rememberReleasePick(
    plan: ArcPlan,
    toWindow: (Offset) -> Offset,
    hitReach: Float,
    items: List<TrackMenuItem>,
    active: () -> Boolean,
    onReleasedOnToggle: () -> Unit
): Int? {
    val anchor = LocalTrackMenuAnchor.current
    val haptics = rememberHaptics()
    var picked by remember(plan) { mutableStateOf<Int?>(null) }
    val currentItems by rememberUpdatedState(items)
    val release by rememberUpdatedState(onReleasedOnToggle)
    LaunchedEffect(anchor, plan) {
        snapshotFlow { anchor?.finger }.collect { finger ->
            if (finger == null || finger.down || !active()) return@collect
            val index = plan.shapeAt(toWindow(finger.at), hitReach) ?: return@collect
            val chosen = currentItems.getOrNull(index) ?: return@collect
            picked = index
            haptics.confirmed()
            chosen.onClick()
            if (chosen.on != null) release()
        }
    }
    return picked
}
