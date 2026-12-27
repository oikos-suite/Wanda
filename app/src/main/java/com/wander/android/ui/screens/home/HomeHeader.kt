package com.wander.android.ui.screens.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.ui.components.PageInset
import com.wander.android.ui.components.PictureButton
import com.wander.android.ui.components.SourceMenu
import com.wander.android.ui.theme.pageTitle

/**
 * The top of Home: the music it opens on with the buttons over its cover, or the [greeting] beside
 * them before anything has been played. Either is followed by the line that says when a source is
 * cut off.
 */
@Composable
internal fun HomeHeader(
    greeting: String,
    lead: HomeLead?,
    hero: HomeHeroActions,
    top: HomeTopActions,
    topInset: Dp
) {
    Column {
        if (lead != null) {
            Box {
                HomeHero(lead, hero)
                HomeButtons(top, Modifier.align(Alignment.TopEnd).padding(top = topInset + 8.dp, end = 16.dp))
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = PageInset, end = 16.dp, top = topInset + 12.dp)
            ) {
                Text(greeting, style = MaterialTheme.typography.pageTitle(greeting), modifier = Modifier.weight(1f))
                HomeButtons(top, isOnPicture = false)
            }
        }
        SourceStatusLine()
    }
}

/** The sources and the way to rearrange Home, a session elsewhere while there is one, and settings. */
@Composable
internal fun HomeButtons(top: HomeTopActions, modifier: Modifier = Modifier, isOnPicture: Boolean = true) {
    var choosing by remember { mutableStateOf(false) }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = modifier) {
        Box {
            PictureButton(
                Icons.Rounded.Tune,
                stringResource(R.string.home_sources_and_shelves),
                isLit = top.source != null,
                isOnPicture = isOnPicture
            ) { choosing = true }
            SourceMenu(
                expanded = choosing,
                // One source is no choice: only the shelves are left to arrange.
                sources = top.sources.takeIf { it.size > 1 }.orEmpty(),
                selected = top.source,
                onDismiss = { choosing = false },
                onSelect = {
                    choosing = false
                    top.onSource(it)
                }
            ) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.settings_customize_home)) },
                    leadingIcon = { Icon(Icons.Rounded.Dashboard, contentDescription = null) },
                    onClick = {
                        choosing = false
                        top.onCustomize()
                    }
                )
            }
        }
        top.onOpenSessions?.let {
            PictureButton(
                Icons.Rounded.Devices,
                stringResource(R.string.home_sessions_other_devices),
                isOnPicture = isOnPicture,
                onClick = it
            )
        }
        PictureButton(
            Icons.Rounded.Settings,
            stringResource(R.string.nav_settings),
            isOnPicture = isOnPicture,
            onClick = top.onOpenSettings
        )
    }
}
