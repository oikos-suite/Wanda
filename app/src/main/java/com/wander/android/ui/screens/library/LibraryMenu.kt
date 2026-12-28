package com.wander.android.ui.screens.library

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.BubbleChart
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wander.android.R
import com.wander.android.ui.components.WandaMenu

/** The Library's ⋮: how many the [tab] holds, how it is laid out, and bringing playlists in. */
@Composable
internal fun LibraryMenu(
    tab: LibraryTab,
    viewModel: LibraryViewModel,
    browse: LibraryBrowseViewModel,
    onOpenImport: () -> Unit
) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) {
            Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(R.string.common_more_options))
        }
        WandaMenu(expanded = open, onDismissRequest = { open = false }) {
            val views by browse.views.collectAsStateWithLifecycle()
            libraryCount(tab, viewModel, browse)?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                )
            }
            tab.views.forEach { view ->
                MenuEntry(view.icon, stringResource(view.label), isChosen = view == views[tab]) {
                    open = false
                    browse.setView(tab, view)
                }
            }
            MenuEntry(Icons.Rounded.Download, stringResource(R.string.importer_import_playlist), isChosen = null) {
                open = false
                onOpenImport()
            }
        }
    }
}

/** One line of the menu; [isChosen] is null for one that does something rather than being picked. */
@Composable
private fun MenuEntry(icon: ImageVector, label: String, isChosen: Boolean?, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(label) },
        leadingIcon = { Icon(icon, contentDescription = null) },
        trailingIcon = if (isChosen == true) {
            { Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
        } else {
            null
        },
        onClick = onClick,
        modifier = if (isChosen == null) {
            Modifier
        } else {
            Modifier.semantics {
                selected = isChosen
                role = Role.RadioButton
            }
        }
    )
}

@Composable
private fun libraryCount(tab: LibraryTab, viewModel: LibraryViewModel, browse: LibraryBrowseViewModel): String? {
    val (plural, count) = when (tab) {
        LibraryTab.TRACKS -> R.plurals.library_track_count to browse.trackCount.collectAsStateWithLifecycle().value
        LibraryTab.ALBUMS -> R.plurals.library_count_albums to browse.albums.collectAsStateWithLifecycle().value.size
        LibraryTab.ARTISTS -> R.plurals.library_count_artists to browse.artists.collectAsStateWithLifecycle().value.size
        LibraryTab.GENRES -> R.plurals.library_count_genres to browse.genres.collectAsStateWithLifecycle().value.size
        LibraryTab.PLAYLISTS ->
            R.plurals.library_count_playlists to viewModel.playlists.collectAsStateWithLifecycle().value.size
        LibraryTab.PODCASTS -> return null
    }
    return pluralStringResource(plural, count, count).takeIf { count > 0 }
}

private val LibraryView.icon: ImageVector
    get() = when (this) {
        LibraryView.LIST -> Icons.AutoMirrored.Rounded.ViewList
        LibraryView.GRID -> Icons.Rounded.GridView
        LibraryView.MAP -> Icons.Rounded.BubbleChart
    }

@get:StringRes
private val LibraryView.label: Int
    get() = when (this) {
        LibraryView.LIST -> R.string.library_view_list
        LibraryView.GRID -> R.string.library_view_grid
        LibraryView.MAP -> R.string.library_view_map
    }
