package com.wander.android.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.ui.screens.library.LibraryTab
import com.wander.android.ui.theme.WanderTheme

/**
 * The real dock, alone at the bottom of a plain page, offering what it offers in the app: the
 * Library's sections and Friends' pages when a button is held. The page names the shortcut a
 * finger picked, where the app would open it.
 */
@Composable
internal fun DockShotPage(opened: MutableState<DockShortcut?>) {
    WanderTheme(dynamicColor = false, darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxSize()) {
                Column(Modifier.padding(start = 20.dp, top = 64.dp)) {
                    Text(stringResource(R.string.nav_home), style = MaterialTheme.typography.headlineMedium)
                    opened.value?.let { shortcut ->
                        Text(
                            text = stringResource(shortcut.parent.label) + " · " + stringResource(shortcut.label),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                WanderDock(
                    currentRoute = null,
                    query = "",
                    items = DockItem.Default,
                    onOpenItem = {},
                    onOpenLibrary = {},
                    onQueryChange = {},
                    onListen = {},
                    onSearchFocusChanged = {},
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 32.dp),
                    shortcutsOf = { item -> DockShortcut.of(item, LibraryTab.Default) },
                    onOpenShortcut = { opened.value = it }
                )
            }
        }
    }
}
