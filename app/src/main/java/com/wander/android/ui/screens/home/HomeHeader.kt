package com.wander.android.ui.screens.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.ui.components.HeaderActions
import com.wander.android.ui.components.MenuAction

/**
 * The greeting and, when a source is cut off, the line that says so. With [actionsPinned] the
 * header's buttons are drawn by the card stack instead, which keeps them in reach once the page has
 * scrolled, and only their room is left here. The page's glow is drawn behind the whole screen, not
 * here, so it has no edge where this item ends.
 */
@Composable
internal fun HomeHeader(
    greeting: String,
    actions: List<MenuAction>,
    actionsPinned: Boolean,
    modifier: Modifier = Modifier
) {
    Column(modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = HeaderEnd, top = HeaderTop)
        ) {
            // The greeting is the header. The app's own name told the user nothing they didn't
            // already know from having opened it.
            Text(
                text = greeting,
                style = MaterialTheme.typography.headlineLarge,
                modifier = Modifier.weight(1f)
            )
            Box {
                // Unplaced, the group still takes up exactly the room the pinned one needs.
                HeaderActions(
                    actions = actions,
                    modifier = if (actionsPinned) Modifier.unplaced() else Modifier
                )
            }
        }
        SourceStatusLine()
    }
}

/**
 * Devices only when there is somewhere to hand off from and no card says so already, so the header
 * stays quiet the rest of the time. No live badge: the button's presence already says a session
 * exists, and the sheet behind it is where "still playing" actually means something.
 */
@Composable
internal fun homeActions(
    hasSession: Boolean,
    onOpenSessions: () -> Unit,
    onOpenSettings: () -> Unit
): List<MenuAction> {
    val settings = MenuAction(Icons.Rounded.Settings, stringResource(R.string.nav_settings), onClick = onOpenSettings)
    val devices = MenuAction(
        Icons.Rounded.Devices,
        stringResource(R.string.home_sessions_other_devices),
        onClick = onOpenSessions
    )
    return if (hasSession) listOf(devices, settings) else listOf(settings)
}

private fun Modifier.unplaced(): Modifier = layout { measurable, constraints ->
    val room = measurable.measure(constraints)
    layout(room.width, room.height) {}
}

/** Where the header's buttons sit, shared with the row that pins them. */
internal val HeaderTop = 12.dp
internal val HeaderEnd = 16.dp
