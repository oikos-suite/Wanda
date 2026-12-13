package com.wander.android.ui.screens.home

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
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.ui.components.HeaderActions
import com.wander.android.ui.components.MenuAction
import com.wander.android.ui.components.sheetGlow

@Composable
internal fun HomeHeader(
    greeting: String,
    hasSession: Boolean,
    onOpenSessions: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenArtist: (String, String?) -> Unit,
    pastActions: List<CustomAccessibilityAction>,
    glowRise: Dp
) {
    // The menus' soft glow behind the top of Home, starting under the status bar: it belongs to
    // this first item, so it scrolls away with it rather than staying pinned.
    val rise = with(LocalDensity.current) { glowRise.toPx() }
    val scheme = MaterialTheme.colorScheme
    Column(modifier = Modifier.sheetGlow(scheme.background, scheme.primary, RectangleShape) { -rise }) {
        HomeGreetingRow(greeting, hasSession, onOpenSessions, onOpenSettings, pastActions)
        SourceStatusLine()
        ArtistRail(onOpenArtist)
    }
}

@Composable
private fun HomeGreetingRow(
    greeting: String,
    hasSession: Boolean,
    onOpenSessions: () -> Unit,
    onOpenSettings: () -> Unit,
    pastActions: List<CustomAccessibilityAction>
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 16.dp, top = 12.dp)
    ) {
        // The greeting is the header. The app's own name told the user nothing they didn't
        // already know from having opened it. It is also where a screen reader starts, so it
        // carries the steps back in time that sighted users reach by pulling Home down.
        Text(
            text = greeting,
            style = MaterialTheme.typography.headlineLarge,
            modifier = Modifier.weight(1f).semantics { customActions = pastActions }
        )
        // Devices only when there is somewhere to hand off from, so the header stays quiet the
        // rest of the time. No live badge: the button's presence already says a session exists,
        // and the sheet behind it is where "still playing" actually means something.
        val settings = MenuAction(
            Icons.Rounded.Settings,
            stringResource(R.string.nav_settings),
            onClick = onOpenSettings
        )
        val devices = MenuAction(
            Icons.Rounded.Devices,
            stringResource(R.string.home_sessions_other_devices),
            onClick = onOpenSessions
        )
        HeaderActions(if (hasSession) listOf(devices, settings) else listOf(settings))
    }
}
