package com.wander.android.ui.screens.library

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.ui.components.FlatChip
import com.wander.android.ui.components.PageInset

/**
 * The one row of chips under the sections: where the list comes from and its order first, each as a
 * chip that opens a menu, then the section's own filters. Changing section fades one set of chips
 * into the next. Absent when a section has nothing to choose, so its list moves up into the room.
 */
@Composable
internal fun LibraryFilterRow(state: LibraryFilterRowState?, actions: LibraryChipActions) {
    val motion = MaterialTheme.motionScheme
    AnimatedContent(
        targetState = state,
        contentKey = { it?.tab },
        transitionSpec = {
            fadeIn(motion.fastEffectsSpec()) togetherWith fadeOut(motion.fastEffectsSpec()) using
                SizeTransform(clip = false) { _, _ -> motion.defaultSpatialSpec() }
        },
        label = "libraryFilters"
    ) { shown ->
        if (shown == null) return@AnimatedContent
        val bySource = shown.tab.bySource && shown.sources.size > 1
        val newPlaylist = actions.onNewPlaylist.takeIf { shown.tab == LibraryTab.PLAYLISTS }
        val isEmpty = listOfNotNull(shown.sort, newPlaylist).isEmpty() && shown.offered.isEmpty()
        if (isEmpty && !bySource) return@AnimatedContent
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = PageInset)
        ) {
            newPlaylist?.let {
                FlatChip(stringResource(R.string.common_new_playlist), selected = false, it, icon = Icons.Rounded.Add)
            }
            if (bySource) LibrarySourceChip(shown.sources, shown.source, actions.onSource)
            shown.sort?.let { sort ->
                LibrarySortMenu(tab = shown.tab, selected = sort, onSelect = { actions.onSort(shown.tab, it) })
            }
            shown.offered.forEach { filter ->
                FlatChip(
                    label = stringResource(filter.label),
                    selected = filter in shown.on,
                    onClick = { actions.onToggle(shown.tab, filter) }
                )
            }
        }
    }
}
